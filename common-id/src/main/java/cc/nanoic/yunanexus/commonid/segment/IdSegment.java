package cc.nanoic.yunanexus.commonid.segment;

/**
 * 已分配号段的不可变范围, 采用左开右闭区间<br/>
 * 可用 ID 从 startExclusive + 1 到 endInclusive
 *
 * @param startExclusive 起始边界, 大于或等于 0
 * @param endInclusive   结束边界, 大于起始边界
 */
public record IdSegment(long startExclusive, long endInclusive) {

    /**
     * 校验边界合法性
     *
     * @throws IllegalArgumentException 具体错误信息
     */
    public IdSegment {
        if (startExclusive < 0) {
            throw new IllegalArgumentException(
                    "号段起始边界必须大于或等于 0，当前为：%d"
                            .formatted(startExclusive)
            );
        }
        if (endInclusive <= startExclusive) {
            throw new IllegalArgumentException(
                    "号段结束边界必须大于起始边界, 当前范围为：(%d, %d]"
                            .formatted(startExclusive, endInclusive)
            );
        }
    }

    /**
     * 返回号段范围大小
     * @return 号段范围大小
     */
    public long size() {
        return endInclusive - startExclusive;
    }
}
