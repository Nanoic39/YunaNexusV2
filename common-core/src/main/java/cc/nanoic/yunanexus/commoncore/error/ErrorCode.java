package cc.nanoic.yunanexus.commoncore.error;

import cc.nanoic.yunanexus.commoncore.response.Tips;

/**
 * 错误定义规范<br/>
 * 调用方通过错误码识别错误,
 * message 用于前端控制台输出公开的业务排障信息，
 * 客户端需要展示的内容由 {@link #getTips()} 单独提供。
 */
public interface ErrorCode {

    /**
     * 获取状态码
     * @return 状态码
     */
    int getCode();

    /**
     * 获取业务异常对应的默认 HTTP 响应状态
     * @return HTTP 错误状态码
     */
    int getHttpStatus();

    /**
     * 获取Message
     * @return 消息内容
     */
    String getMessage();

    /**
     * 获取需要提示内容
     * @return 返回 null 表示无需展示提示
     */
    default Tips getTips() {
        return null;
    }

}
