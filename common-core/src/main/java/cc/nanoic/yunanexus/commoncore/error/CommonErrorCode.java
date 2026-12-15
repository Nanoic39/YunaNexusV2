package cc.nanoic.yunanexus.commoncore.error;

import cc.nanoic.yunanexus.commoncore.response.Tips;
import lombok.Getter;

// TODO: 需要确定一套规范的错误码(目前是直接按顺序随手排的)
@Getter
public enum CommonErrorCode implements ErrorCode {

    ERROR_INTERNAL(
            100001,
            500,
            "服务内部发生未预期异常",
            Tips.of("服务异常，请稍后重试")
    ),

    ERROR_REQUEST(
            100010,
            400,
            "通用请求错误",
            Tips.of("请求被丢弃，请检查请求后重试")
    ),

    ERROR_PARAM(
            100011,
            400,
            "请求参数异常",
            Tips.of("参数异常，请检查后重试")
    ),

    ERROR_RATE_LIMIT(
            100020,
            429,
            "请求频率超过限制",
            Tips.of("操作过于频繁，请稍后重试")
    );

    private final int code;
    private final int httpStatus;
    private final String message;
    private final Tips tips;


    CommonErrorCode(int code, int httpStatus, String message, Tips tips) {
        this.code = code;
        this.httpStatus = httpStatus;
        this.message = message;
        this.tips = tips;
    }
}
