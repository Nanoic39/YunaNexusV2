package cc.nanoic.yunanexus.commonid.segment;

import java.util.OptionalLong;
import java.util.concurrent.atomic.AtomicLong;

final class SegmentCursor {

    /**
     * 当前号段允许领取的最大 ID
     */
    private final long endInclusive;

    /**
     * 最近一次成功领取的 ID, 初始值为号段的左边界
     */
    private final AtomicLong lastIssued;

    SegmentCursor(IdSegment idSegment) {
        this.endInclusive = idSegment.endInclusive();
        this.lastIssued = new AtomicLong(idSegment.startExclusive());
    }

    /**
     * 尝试领取一个 ID<br/>
     * 先检查上界再递增, 避免 long 溢出
     *
     * @return 成功时返回领取的 ID, 号段耗尽时返回空值
     */
    OptionalLong tryNextId() {
        while (true) {
            long current = lastIssued.get();
            if (current >= endInclusive) {
                return OptionalLong.empty();
            }

            long next = current + 1;
            if (lastIssued.compareAndSet(current, next)) {
                return OptionalLong.of(next);
            }

            // 其他线程已推进游标, 重新读取并检查上界
        }
    }

    /**
     * 获取剩余数量的瞬时快照, 供预取策略参考
     *
     * @return 调用时尚未领取的 ID 数量
     */
    long remaining() {
        return endInclusive - lastIssued.get();
    }
}
