package cc.nanoic.yunanexus.commonweb.handler;


import cc.nanoic.yunanexus.commoncore.error.BusinessException;
import cc.nanoic.yunanexus.commoncore.error.CommonErrorCode;
import cc.nanoic.yunanexus.commoncore.error.ErrorCode;
import cc.nanoic.yunanexus.commoncore.error.ErrorMessage;
import cc.nanoic.yunanexus.commoncore.response.Result;
import cc.nanoic.yunanexus.commoncore.trace.TraceId;
import cc.nanoic.yunanexus.commonspring.context.ServiceInfo;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;

/**
 * 全局 Web 异常处理器<br/>
 * 统一处理业务异常、框架异常及其他未预期异常, 保留 HTTP 响应状态及必要的响应头
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    /**
     * 当前运行服务信息
     */
    private final ServiceInfo serviceInfo;

    public GlobalExceptionHandler(ServiceInfo serviceInfo) {
        this.serviceInfo = serviceInfo;
    }

    /**
     * 全局异常捕获入口<br/>
     * 业务异常直接读取所属模块定义的错误信息，非预期异常统一使用公共内部错误定义
     *
     * @param exception  原始异常
     * @param webRequest 当前请求
     * @return 统一异常响应
     */
    @ExceptionHandler(Exception.class)
    public @Nullable ResponseEntity<Object> handleFailure(Exception exception, WebRequest webRequest) {
        Throwable cause = unwrap(exception);

        // 保留 Spring 框架异常自身携带的 HTTP 响应信息
        if (cause instanceof ErrorResponse errorResponse) {
            return handleExceptionInternal(
                    exception,
                    null,
                    errorResponse.getHeaders(),
                    errorResponse.getStatusCode(),
                    webRequest
            );
        }

        // 判断是否为BusinessException决定ErrorCode获取方式
        ErrorCode errorCode = (cause instanceof BusinessException businessException)
                ? businessException.getErrorCode()
                : CommonErrorCode.ERROR_INTERNAL;

        // 未预期异常统一作为内部异常处理
        return respond(
                exception,
                errorCode,
                errorCode.getMessage(),
                new HttpHeaders(),
                HttpStatusCode.valueOf(errorCode.getHttpStatus()),
                webRequest
        );
    }

    /**
     * 处理 Spring MVC 框架异常<br/>
     * 保留 HTTP 状态和响应头，为异常匹配公共业务状态码
     *
     * @param exception 原始异常
     * @param body 原始响应体
     * @param headers HTTP 响应头
     * @param httpStatusCode HTTP 响应状态
     * @param webRequest 当前请求
     * @return 统一异常响应
     */
    @Override
    @NullMarked
    protected @Nullable ResponseEntity<Object> handleExceptionInternal(
            Exception exception,
            @Nullable Object body,
            HttpHeaders headers,
            HttpStatusCode httpStatusCode,
            WebRequest webRequest
    ) {
        // 根据框架提供的 HTTP 状态匹配通用业务错误定义
        ErrorCode errorCode = switch (httpStatusCode.value()) {
            case 400 -> CommonErrorCode.ERROR_PARAM;
            case 429 -> CommonErrorCode.ERROR_RATE_LIMIT;

            default -> httpStatusCode.is4xxClientError()
                    ? CommonErrorCode.ERROR_REQUEST
                    : CommonErrorCode.ERROR_INTERNAL;
        };

        // 多种 HTTP 请求异常共用业务码时，补充具体的请求失败原因
        String reason = switch (httpStatusCode.value()) {
            // --- 4xx 客户端错误 ---
            case 400 -> "请求参数或格式错误";
            case 401 -> "身份认证失败或未登录";
            case 403 -> "没有权限访问该资源";
            case 404 -> "请求的资源不存在";
            case 405 -> "请求方法不受支持";
            case 408 -> "请求超时";
            case 409 -> "请求资源状态冲突";
            case 413 -> "请求内容过大";
            case 415 -> "请求内容类型不受支持";
            case 422 -> "请求参数语义校验失败";
            case 429 -> "请求过于频繁，触发限流";

            // --- 5xx 服务端错误 ---
            case 500 -> "目标服务内部错误";
            case 502 -> "网关或上游服务响应无效";
            case 503 -> "目标服务暂不可用或过载";
            case 504 -> "网关或上游服务响应超时";

            default -> errorCode.getMessage();
        };

        return respond(
                exception,
                errorCode,
                reason,
                headers,
                httpStatusCode,
                webRequest
        );
    }

    private @Nullable ResponseEntity<Object> respond(
            Exception exception,
            ErrorCode errorCode,
            String reason,
            HttpHeaders httpHeaders,
            HttpStatusCode httpStatusCode,
            WebRequest webRequest
    ) {
        // 获取 Spring MVC 匹配到的请求路由模板
        Object route = webRequest.getAttribute(
                HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE,
                WebRequest.SCOPE_REQUEST
        );

        // 路由匹配阶段发生异常时可能无法取得路由模板
        String location = (route == null) ? "MVC" : route.toString();

        String message = ErrorMessage.formatResponse(
                serviceInfo.name(),
                location,
                reason
        );

        Result<Void> result = Result.failure(errorCode, message);

        // 关联当前请求已有的链路追踪 ID
        Object traceId = webRequest.getAttribute(
                TraceId.ATTRIBUTE,
                WebRequest.SCOPE_REQUEST
        );

        if (traceId instanceof String id && TraceId.isValid(id)) {
            result = result.withTraceId(id);
        }

        // 父类检查响应是否已经提交
        return super.handleExceptionInternal(
                exception,
                result,
                httpHeaders,
                httpStatusCode,
                webRequest
        );
    }

    private static Throwable unwrap(Throwable cause) {
        // 是否属于异步任务包装异常, 如果不是则原样返回
        if (!(cause instanceof CompletionException || cause instanceof ExecutionException)) {
            return cause;
        }

        // 防止异常循环引用
        Set<Throwable> seen = Collections.newSetFromMap(new IdentityHashMap<>());

        // 尝试剥壳寻找真实异常
        // 循环结束条件：
        // 1. 异常类型不是CompletionException或ExecutionException
        // 2. 遇到环状引用(当seen.add(cause)返回false时说明之前已经添加过该异常实例)
        // 3. 无法继续进入更深层
        while (
                (cause instanceof CompletionException || cause instanceof ExecutionException)
                        && seen.add(cause) && cause.getCause() != null
        ) {
            cause = cause.getCause();
        }

        return cause;
    }
}
