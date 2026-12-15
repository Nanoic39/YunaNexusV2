package cc.nanoic.yunanexus.commonid.segment;

import java.time.Duration;
import java.util.Objects;

/**
 * 号段自适应分配策略<br/>
 * 每个业务模块可以独立配置号段容量、采样周期、
 * 预取时间预算及失败退避时间
 *
 * @param initialStep  初始申请步长
 * @param minStep      最小申请步长
 * @param maxStep      最大申请步长
 * @param sampleWindow 发号速率采样周期
 * @param coverageTime 期望单个号段覆盖的使用时间
 * @param prefetchTime 预取所需的时间预算
 * @param retryInitial 首次失败后的退避时间
 * @param retryMax     最大退避时间
 */
public record SegmentPolicy(
        long initialStep,
        long minStep,
        long maxStep,
        Duration sampleWindow,
        Duration coverageTime,
        Duration prefetchTime,
        Duration retryInitial,
        Duration retryMax
) {

    public SegmentPolicy {
        if (minStep <= 0 || initialStep < minStep || initialStep > maxStep) {
            throw new IllegalArgumentException("号段步长必须满足 0 < minStep <= initialStep <= maxStep");
        }

        validateDuration(sampleWindow, "采样周期");
        validateDuration(coverageTime, "目标覆盖时间");
        validateDuration(prefetchTime, "预取时间预算");
        validateDuration(retryInitial, "初始退避时间");
        validateDuration(retryMax, "最大退避时间");

        if (retryInitial.compareTo(retryMax) > 0) {
            throw new IllegalArgumentException("初始退避时间不能大于最大退避时间");
        }

        if (prefetchTime.compareTo(coverageTime) >= 0) {
            throw new IllegalArgumentException("预取时间预算必须小于目标覆盖时间");
        }
    }

    /**
     * 校验时间参数及纳秒转换范围
     *
     * @param duration 时间参数
     * @param name     参数名称
     */
    private static void validateDuration(Duration duration, String name) {
        Objects.requireNonNull(duration, name + "不能为空");

        if (!duration.isPositive()) {
            throw new IllegalArgumentException(name + "必须为正数");
        }

        try {
            duration.toNanos();
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException(name + "超出纳秒表示范围", exception);
        }
    }

}
