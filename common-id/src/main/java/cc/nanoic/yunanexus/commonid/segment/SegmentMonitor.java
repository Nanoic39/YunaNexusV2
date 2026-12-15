package cc.nanoic.yunanexus.commonid.segment;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongSupplier;

/**
 * 单个号段缓冲区的运行状态监控<br/>
 * 按本地发号速度调整后续步长及预取余量,
 * 并记录分配失败状态和重试时间
 */
final class SegmentMonitor {

    /**
     * 当前实例使用的号段策略
     */
    private final SegmentPolicy policy;

    /**
     * 单调时钟, 支持测试时注入可控时间
     */
    private final LongSupplier clock;

    /**
     * 当前采样窗口内成功领取的 ID 数量
     */
    private final AtomicLong issued = new AtomicLong();

    /**
     * 当前采样窗口的起始时间
     */
    private volatile long windowStarted;

    /**
     * 上一个采样窗口的发号速率, 单位为 ID/纳秒
     */
    private double previousRate;

    /**
     * 是否已经取得首个完整采样窗口
     */
    private boolean sampled;

    /**
     * 最近一次成功申请的号段长度
     */
    private long allocatedStep;

    /**
     * 下一次申请建议使用的步长
     */
    private volatile long suggestedStep;

    /**
     * 当前建议预取余量
     */
    private volatile long prefetchRemaining = 1;

    /**
     * 最近一次分配失败原因
     */
    private volatile Throwable lastFailure;

    /**
     * 最近一次失败发生时间
     */
    private long failedAt;

    /**
     * 当前失败退避时间, 单位为纳秒
     */
    private long retryDelay;

    /**
     * 创建号段运行监控
     *
     * @param policy 号段策略
     * @param clock  单调时钟
     */
    SegmentMonitor(SegmentPolicy policy, LongSupplier clock) {
        this.policy = Objects.requireNonNull(policy, "号段策略不能为空");
        this.clock = Objects.requireNonNull(clock, "单调时钟不能为空");

        this.windowStarted = clock.getAsLong();
        this.allocatedStep = policy.initialStep();
        this.suggestedStep = policy.initialStep();
    }

    /**
     * 记录一次成功发号
     */
    void recordIssued() {
        issued.incrementAndGet();
    }

    /**
     * 判断当前统计窗口是否已经达到采样周期
     *
     * @return 是否需要更新采样结果
     */
    boolean shouldSample() {
        return clock.getAsLong() - windowStarted
                >= policy.sampleWindow().toNanos();
    }

    /**
     * 更新发号速率、动态步长及预取余量<br/>
     * 调用方必须持有缓冲区状态锁
     */
    void sample() {
        long now = clock.getAsLong();
        long elapsed = now - windowStarted;

        if (elapsed < policy.sampleWindow().toNanos()) {
            return;
        }

        long count = issued.getAndSet(0);
        windowStarted = now;

        double rate = (double) count / elapsed;

        if (sampled) {
            updateStep(rate);
        }

        // 最近两个采样窗口取较高速度, 提前应对短期流量增长
        double peakRate = Math.max(rate, previousRate);

        prefetchRemaining = Math.max(
                1L,
                (long) Math.ceil(
                        peakRate * policy.prefetchTime().toNanos()
                )
        );

        previousRate = rate;
        sampled = true;
    }

    /**
     * 根据连续两个采样窗口调整下一次申请步长<br/>
     * 单次调整以最近成功申请的步长为基准,
     * 避免一个号段尚未消费完毕就连续多次翻倍
     *
     * @param rate 当前窗口发号速率
     */
    private void updateStep(double rate) {
        double coverage = policy.coverageTime().toNanos();

        double currentTarget = rate * coverage;
        double previousTarget = previousRate * coverage;

        double lowerTarget = Math.min(currentTarget, previousTarget);
        double upperTarget = Math.max(currentTarget, previousTarget);

        if (lowerTarget >= allocatedStep * 2.0) {
            long doubled = allocatedStep > Long.MAX_VALUE / 2
                    ? Long.MAX_VALUE
                    : allocatedStep * 2;

            suggestedStep = Math.min(policy.maxStep(), doubled);
            return;
        }

        if (upperTarget <= allocatedStep / 2.0) {
            long halved = allocatedStep / 2 + allocatedStep % 2;

            suggestedStep = Math.max(policy.minStep(), halved);
            return;
        }

        // 流量处于稳定区间或两个窗口变化方向不一致
        suggestedStep = allocatedStep;
    }

    /**
     * 记录号段申请成功并恢复正常重试状态<br/>
     * 调用方必须持有缓冲区状态锁
     *
     * @param step 实际申请成功的步长
     */
    void recordSuccess(long step) {
        allocatedStep = step;
        suggestedStep = step;

        retryDelay = 0;
        lastFailure = null;
    }

    /**
     * 记录申请失败, 使用指数退避控制后续重试<br/>
     * 调用方必须持有缓冲区状态锁
     *
     * @param failure 原始失败原因
     */
    void recordFailure(Throwable failure) {
        long maxDelay = policy.retryMax().toNanos();

        if (retryDelay == 0) {
            retryDelay = policy.retryInitial().toNanos();
        } else {
            retryDelay = retryDelay > maxDelay / 2
                    ? maxDelay
                    : retryDelay * 2;
        }

        failedAt = clock.getAsLong();
        lastFailure = Objects.requireNonNull(failure);
    }

    /**
     * 判断当前是否允许重新申请号段<br/>
     * 调用方必须持有缓冲区状态锁
     *
     * @return 是否允许重试
     */
    boolean canRetry() {
        return lastFailure == null
                || clock.getAsLong() - failedAt >= retryDelay;
    }

    /**
     * 获取下一次建议申请的号段长度
     *
     * @return 建议步长
     */
    long suggestedStep() {
        return suggestedStep;
    }

    /**
     * 获取当前预取余量
     *
     * @return 建议预取余量
     */
    long prefetchRemaining() {
        return prefetchRemaining;
    }

    /**
     * 获取最近一次尚未恢复的申请失败原因
     *
     * @return 失败原因, 当前无失败记录时为 null
     */
    Throwable lastFailure() {
        return lastFailure;
    }
}