package cc.nanoic.yunanexus.commoncore.error;

import lombok.Getter;

import java.io.Serial;
import java.util.Objects;

/**
 * 携带业务错误定义的运行时异常
 */

@Getter
public class BusinessException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用于业务规则校验失败等没有底层异常的场景
     */
    private final ErrorCode errorCode;

    public BusinessException(ErrorCode errorCode) {
        this(errorCode, null);
    }

    /**
     * 将已有异常转换为业务异常，同时保留原始原因
     * @param errorCode 业务错误码
     * @param cause 原始异常, 可为空
     */
    public BusinessException(ErrorCode errorCode, Throwable cause) {
        super(Objects.requireNonNull(errorCode, "errorCode").getMessage(), cause);
        this.errorCode = errorCode;
    }

}
