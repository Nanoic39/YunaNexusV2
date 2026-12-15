package cc.nanoic.yunanexus.commonid.segment;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.concurrent.*;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.LongSupplier;

/**
 * 号段双缓冲<br/>
 * 支持固定步长和自适应步长两种模式,
 * 提供并发发号、共享申请任务、异步预取、失败退避及有界等待
 */
public final class SegmentBuffer {

    /**
     * 当前业务模块的号段分配器
     */
    private final SegmentAllocator allocator;

    /**
     * 固定模式的申请步长, 自适应模式的初始步长
     */
    private final long step;

    /**
     * 单次调用允许等待的最大时间, 单位为纳秒
     */
    private final long maxWaitNanos;

    /**
     * 自适应模式运行状态, 固定模式下为 null
     */
    private final SegmentMonitor monitor;

    /**
     * 保护申请任务登记、号段切换及策略状态更新
     */
    private final ReentrantLock stateLock = new ReentrantLock();

    /**
     * 当前正在消费的号段游标
     */
    private volatile SegmentCursor current;

    /**
     * 备用号段及其共享申请任务<br/>
     * 仅在持有状态锁时访问
     */
    private CompletableFuture<SegmentCursor> next;

    /**
     * 创建固定步长号段缓冲区
     *
     * @param allocator   号段分配器
     * @param step        固定步长
     * @param maxWaitTime 最大等待时间
     */
    public SegmentBuffer(SegmentAllocator allocator,
                         long step,
                         Duration maxWaitTime) {
        this(allocator, step, maxWaitTime, null);
    }

    /**
     * 创建自适应号段缓冲区
     *
     * @param allocator   号段分配器
     * @param policy      自适应策略
     * @param maxWaitTime 最大等待时间
     */
    public SegmentBuffer(SegmentAllocator allocator,
                         SegmentPolicy policy,
                         Duration maxWaitTime) {
        this(allocator, policy, maxWaitTime, System::nanoTime);
    }

    /**
     * 创建使用指定采样时钟的自适应号段缓冲区<br/>
     * 供同包测试使用, 请求等待预算仍使用真实单调时钟
     */
    SegmentBuffer(SegmentAllocator allocator,
                  SegmentPolicy policy,
                  Duration maxWaitTime,
                  LongSupplier clock) {
        this(
                allocator,
                Objects.requireNonNull(policy, "号段策略不能为空").initialStep(),
                maxWaitTime,
                new SegmentMonitor(policy, clock)
        );
    }

    /**
     * 初始化缓冲区公共配置
     */
    private SegmentBuffer(SegmentAllocator allocator,
                          long step,
                          Duration maxWaitTime,
                          SegmentMonitor monitor) {
        this.allocator = Objects.requireNonNull(
                allocator, "号段分配器不能为空"
        );

        Objects.requireNonNull(maxWaitTime, "号段等待时间不能为空");

        if (step <= 0) {
            throw new IllegalArgumentException("号段步长必须为正数");
        }

        if (!maxWaitTime.isPositive()) {
            throw new IllegalArgumentException("等待时间必须为正数");
        }

        this.step = step;
        this.monitor = monitor;

        try {
            this.maxWaitNanos = maxWaitTime.toNanos();
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException(
                    "号段等待时间超出纳秒表示范围", exception
            );
        }
    }

    /**
     * 领取一个新的业务 ID<br/>
     * 自适应模式下成功领取后更新运行状态并尝试异步预取
     *
     * @return 当前业务模块内唯一的正整数 ID
     */
    public long nextId() {
        long id = claimId();

        if (monitor != null) {
            monitor.recordIssued();
            maintainBuffer();
        }

        return id;
    }

    /**
     * 从当前号段领取 ID, 耗尽时切换备用号段
     *
     * @return 新领取的业务 ID
     */
    private long claimId() {
        OptionalLong id = tryCurrent();

        if (id.isPresent()) {
            return id.getAsLong();
        }

        long started = System.nanoTime();

        while (true) {
            CompletableFuture<SegmentCursor> task;

            lockState(started);

            try {
                id = tryCurrent();

                if (id.isPresent()) {
                    return id.getAsLong();
                }

                task = loadOrReuse();
            } finally {
                stateLock.unlock();
            }

            SegmentCursor candidate = await(task, started);

            lockState(started);
            try {
                // 该任务已经被其他线程切换, 重新检查当前号段
                if (next != task) {
                    continue;
                }

                long firstId = candidate.tryNextId().orElseThrow(
                        () -> new IllegalStateException(
                                "备用号段没有可用 ID"
                        )
                );

                next = null;
                current = candidate;

                return firstId;
            } finally {
                stateLock.unlock();
            }
        }
    }

    /**
     * 尝试更新采样状态并异步预取备用号段<br/>
     * 已成功领取 ID 的调用无需等待其他线程完成维护操作
     */
    private void maintainBuffer() {
        if (!monitor.shouldSample()
                && currentRemaining() > monitor.prefetchRemaining()) {
            return;
        }

        // 其他线程正在维护或切换时, 由后续领取操作继续检查
        if (!stateLock.tryLock()) {
            return;
        }

        try {
            monitor.sample();

            if (currentRemaining() > monitor.prefetchRemaining()) {
                return;
            }

            if (next != null && !next.isCompletedExceptionally()) {
                return;
            }

            if (!monitor.canRetry()) {
                return;
            }

            // 仅登记异步任务, 当前发号线程无需等待分配完成
            loadOrReuse();
        } finally {
            stateLock.unlock();
        }
    }

    /**
     * 显式预取备用号段并等待申请完成
     */
    public void prefetchNext() {
        long started = System.nanoTime();

        CompletableFuture<SegmentCursor> task;

        lockState(started);
        try {
            task = loadOrReuse();
        } finally {
            stateLock.unlock();
        }

        await(task, started);
    }

    /**
     * 获取当前号段剩余数量的瞬时快照
     *
     * @return 当前号段剩余数量, 未初始化时为 0
     */
    public long currentRemaining() {
        SegmentCursor cursor = current;

        return cursor == null ? 0 : cursor.remaining();
    }

    /**
     * 获取已准备完成的备用号段剩余数量
     *
     * @return 备用号段剩余数量, 尚未准备完成时为 0
     */
    public long nextRemaining() {
        stateLock.lock();
        try {
            if (next == null || next.state() != Future.State.SUCCESS) {
                return 0;
            }

            return next.resultNow().remaining();
        } finally {
            stateLock.unlock();
        }
    }

    /**
     * 获取当前建议的下一次申请步长
     *
     * @return 固定步长或动态计算出的建议步长
     */
    public long suggestedStep() {
        return monitor == null ? step : monitor.suggestedStep();
    }

    /**
     * 获取自适应模式下尚未恢复的申请失败原因<br/>
     * 供后续健康检查及统一监控模块读取
     *
     * @return 最近一次尚未恢复的申请失败
     */
    public Optional<Throwable> lastFailure() {
        return monitor == null
                ? Optional.empty()
                : Optional.ofNullable(monitor.lastFailure());
    }

    /**
     * 尝试从当前号段领取 ID
     *
     * @return 领取结果, 当前号段尚未初始化或耗尽时为空
     */
    private OptionalLong tryCurrent() {
        SegmentCursor cursor = current;

        return cursor == null
                ? OptionalLong.empty()
                : cursor.tryNextId();
    }

    /**
     * 复用已有任务或登记新的号段申请任务<br/>
     * 调用方必须持有状态锁
     *
     * @return 共享号段申请任务
     */
    private CompletableFuture<SegmentCursor> loadOrReuse() {
        if (next != null && !next.isCompletedExceptionally()) {
            return next;
        }

        if (monitor != null && !monitor.canRetry()) {
            return CompletableFuture.failedFuture(
                    new IllegalStateException(
                            "号段申请处于失败退避期",
                            monitor.lastFailure()
                    )
            );
        }

        long requestedStep = suggestedStep();

        try {
            next = CompletableFuture.supplyAsync(
                    () -> allocateCursor(requestedStep),
                    Thread::startVirtualThread
            );
        } catch (RuntimeException exception) {
            // 虚拟线程启动失败时保留原因, 避免影响已经领取的 ID
            if (monitor != null) {
                monitor.recordFailure(exception);
            }

            next = CompletableFuture.failedFuture(exception);
        }

        return next;
    }

    /**
     * 申请指定长度的独占号段并创建游标<br/>
     * 分配过程在独立虚拟线程中完成
     *
     * @param requestedStep 本次申请时确定的步长
     * @return 新号段游标
     */
    private SegmentCursor allocateCursor(long requestedStep) {
        SegmentCursor cursor;

        try {
            IdSegment segment = Objects.requireNonNull(
                    allocator.allocate(requestedStep),
                    "号段分配器返回的号段不能为空"
            );

            if (segment.size() != requestedStep) {
                throw new IllegalStateException(
                        "号段长度与申请步长不一致, 申请 %d, 实际 %d"
                                .formatted(requestedStep, segment.size())
                );
            }

            cursor = new SegmentCursor(segment);
        } catch (RuntimeException | Error exception) {
            recordAllocationFailure(exception);
            throw exception;
        }

        if (monitor != null) {
            stateLock.lock();
            try {
                monitor.recordSuccess(requestedStep);
            } finally {
                stateLock.unlock();
            }
        }

        return cursor;
    }

    /**
     * 记录异步分配任务失败原因
     *
     * @param failure 原始失败原因
     */
    private void recordAllocationFailure(Throwable failure) {
        if (monitor == null) {
            return;
        }

        stateLock.lock();
        try {
            monitor.recordFailure(failure);
        } finally {
            stateLock.unlock();
        }
    }

    /**
     * 等待共享申请任务完成<br/>
     * 当前调用超时或中断时保留共享任务
     *
     * @param task    共享申请任务
     * @param started 等待计时起点
     * @return 已准备完成的号段游标
     */
    private SegmentCursor await(CompletableFuture<SegmentCursor> task,
                                long started) {
        try {
            return task.get(
                    remainingBudget(started),
                    TimeUnit.NANOSECONDS
            );
        } catch (TimeoutException exception) {
            throw new IllegalStateException(
                    "等待号段申请完成时超时", exception
            );
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "等待号段申请完成时线程被中断", exception
            );
        } catch (ExecutionException exception) {
            Throwable cause = exception.getCause();

            if (cause instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }

            if (cause instanceof Error error) {
                throw error;
            }

            throw new IllegalStateException("号段申请失败", cause);
        }
    }

    /**
     * 在剩余等待时间内获取状态锁
     *
     * @param started 等待计时起点
     */
    private void lockState(long started) {
        try {
            boolean acquired = stateLock.tryLock(
                    remainingBudget(started),
                    TimeUnit.NANOSECONDS
            );

            if (!acquired) {
                throw new IllegalStateException(
                        "获取号段状态锁超时",
                        new TimeoutException()
                );
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "获取号段状态锁时线程被中断", exception
            );
        }
    }

    /**
     * 计算本次调用剩余等待时间
     *
     * @param started 等待计时起点
     * @return 剩余等待时间, 单位纳秒
     */
    private long remainingBudget(long started) {
        long remaining = maxWaitNanos - (System.nanoTime() - started);

        if (remaining <= 0) {
            throw new IllegalStateException(
                    "号段等待时间已耗尽",
                    new TimeoutException()
            );
        }

        return remaining;
    }
}