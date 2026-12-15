package cc.nanoic.yunanexus.commoncore.response;

import cc.nanoic.yunanexus.commoncore.error.ErrorCode;

/**
 * 统一接口响应结构<br/>
 * 状态码用于标识业务执行结果, 客户端根据提示信息决定是否展示及展示方式
 *
 * @param code      状态码
 * @param message   错误信息, 成功时通常为空
 * @param traceId   当前请求链路追踪 ID(用于审计/错误定位)
 * @param tips      面向用户的提示信息
 * @param data      返回数据
 * @param timestamp 响应创建时间，毫秒级时间戳
 * @param <T>       业务响应数据类型
 */
public record Result<T>(
        int code, // 状态码
        String message, // 消息
        String traceId, // 调用链路追踪 ID
        Tips tips, // 面向用户的提示信息
        T data, // 数据
        long timestamp // 数据返回时间戳
) {
    // 成功状态码
    public static final int SUCCESS_CODE = 100000;

    /**
     * 无返回数据操作成功
     *
     * @return 成功响应
     */
    public static Result<Void> success() {
        return success(null, null);
    }

    /**
     * 返回业务数据操作成功
     *
     * @param data 业务数据
     * @param <T>  业务数据类型
     * @return 成功响应
     */
    public static <T> Result<T> success(T data) {
        return success(data, null);
    }

    /**
     * 返回业务数据及提示信息操作成功
     *
     * @param data 业务数据
     * @param tips 用户提示信息
     * @param <T>  业务数据类型
     * @return 成功响应
     */
    public static <T> Result<T> success(T data, Tips tips) {
        return new Result<>(
                SUCCESS_CODE,
                null,
                null,
                tips,
                data,
                System.currentTimeMillis());
    }

    /**
     * 使用默认信息构建失败响应
     *
     * @param errorCode 错误定义
     * @param <T>       业务数据类型
     * @return 失败响应
     */
    public static <T> Result<T> failure(ErrorCode errorCode) {
        return failure(errorCode, errorCode.getMessage());
    }

    /**
     * 使用格式化后的错误信息构建失败响应
     *
     * @param errorCode 错误定义
     * @param message   格式化后的错误信息
     * @param <T>       业务数据类型
     * @return 失败响应
     */
    public static <T> Result<T> failure(
            ErrorCode errorCode,
            String message
    ) {
        return new Result<>(
                errorCode.getCode(),
                message,
                null,
                errorCode.getTips(),
                null,
                System.currentTimeMillis()
        );
    }

    /**
     * 为当前响应添加链路追踪 ID
     *
     * @param traceId 链路追踪 ID
     * @return 携带链路追踪 ID 的新响应
     */
    public Result<T> withTraceId(String traceId) {
        return new Result<>(
                code,
                message,
                traceId,
                tips,
                data,
                timestamp
        );
    }
}
