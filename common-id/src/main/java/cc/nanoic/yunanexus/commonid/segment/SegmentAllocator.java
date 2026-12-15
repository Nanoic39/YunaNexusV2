package cc.nanoic.yunanexus.commonid.segment;

public interface SegmentAllocator {

    /**
     * 申请指定步长号段<br/>
     * 实现必须在独立事务提交成功后才能交付号段,
     * 提交结果无法确认时, 必须抛出异常并放弃本次结果,
     * 外层业务事务回滚时, 已提交的号段仍归本次申请所有
     *
     * @param step 步长, 正整数
     * @return 已提交且由调用方独占的指定步长号段
     * @throws IllegalArgumentException step 小于或等于 0
     * @throws IllegalStateException    剩余 ID 数量不足以分配完整号段
     */
    IdSegment allocate(long step);
}
