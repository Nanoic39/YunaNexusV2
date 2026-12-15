package cc.nanoic.yunanexus.commonid.generator;

import cc.nanoic.yunanexus.commonid.segment.SegmentBuffer;

import java.util.Objects;

public final class SegmentIdGenerator implements IdGenerator {

    /**
     * 号段缓冲区。
     */
    private final SegmentBuffer segmentBuffer;

    /**
     * @param buffer 当前业务模块的号段缓冲区
     */
    public SegmentIdGenerator(SegmentBuffer buffer) {
        this.segmentBuffer = Objects.requireNonNull(buffer, "号段缓冲区不能为空");
    }

    /**
     * 获取一个当前模块内唯一的正整数 ID
     *
     * @return 新的业务 ID
     */
    @Override
    public long nextId() {
        return segmentBuffer.nextId();
    }
}
