package cc.nanoic.yunanexus.commoncore.error;

import cc.nanoic.yunanexus.commoncore.response.Tips;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 全局通用业务错误<br/>
 * 基础号段：100001～100999<br/>
 * 扩展号段：150000～150999<br/>
 * 本文件中仅维护各模块共享的通用错误，
 * 模块专属错误由对应模块独立定义
 */
@Getter
@RequiredArgsConstructor
public enum CommonErrorCode implements ErrorCode {

    /**
     * 通用内部异常(非预期错误)
     */
    ERROR_INTERNAL(
            100001,
            500,
            "服务内部发生未预期异常",
            Tips.of("服务异常，请稍后重试")
    ),

    /**
     * 通用请求错误
     */
    ERROR_REQUEST(
            100002,
            400,
            "通用请求错误",
            Tips.of("请求被丢弃，请检查请求后重试")
    ),

    /**
     * 通用参数异常
     */
    ERROR_PARAM(
            100003,
            400,
            "请求参数异常",
            Tips.of("参数异常，请检查后重试")
    ),

    /**
     * 通用超速率异常
     */
    ERROR_RATE_LIMIT(
            100004,
            429,
            "请求频率超过限制",
            Tips.of("操作过于频繁，请稍后重试")
    );

    private final int code;
    private final int httpStatus;
    private final String message;
    private final Tips tips;
}
