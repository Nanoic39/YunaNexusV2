package cc.nanoic.yunanexus.yunagateway.resolver;

import cc.nanoic.yunanexus.commoncore.error.BusinessException;
import cc.nanoic.yunanexus.commoncore.error.CommonErrorCode;
import cc.nanoic.yunanexus.commoncore.error.ErrorCode;
import cc.nanoic.yunanexus.yunagateway.error.GatewayErrorCode;
import io.netty.handler.timeout.ReadTimeoutException;
import org.jspecify.annotations.NullMarked;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.support.NotFoundException;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.ErrorResponse;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.Exceptions;

import java.net.ConnectException;
import java.net.UnknownHostException;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;

/**
 * Gateway 异常解析器<br/>
 * 业务异常沿用所属模块的错误定义，框架及网络异常根据请求上下文匹配错误定义。
 */
@Component
@NullMarked
public final class GatewayExceptionResolver {

    /**
     * 解析网关请求处理过程中产生的异常
     *
     * @param exchange  请求上下文
     * @param exception 原始异常
     * @return 异常解析结果
     */
    public ResolvedError resolve(
            ServerWebExchange exchange,
            Throwable exception
    ) {
        Throwable cause = unwrap(exception);

        // 严重运行时错误交由底层运行环境处理
        Exceptions.throwIfFatal(cause);

        return switch (cause) {
            case BusinessException businessException ->
                    ResolvedError.of(businessException.getErrorCode());

            case ErrorResponse error ->
                    resolveFrameworkError(exchange, error);

            case ConnectException _, UnknownHostException _ ->
                    ResolvedError.of(GatewayErrorCode.SERVICE_CONNECTION_FAILED);

            case TimeoutException _, ReadTimeoutException _,
                 org.springframework.cloud.gateway.support.TimeoutException _ ->
                    ResolvedError.of(GatewayErrorCode.SERVICE_TIMEOUT);

            default -> ResolvedError.of(CommonErrorCode.ERROR_INTERNAL);
        };
    }

    /**
     * 解析框架异常，保留实际 HTTP 状态和响应头
     *
     * @param exchange 请求上下文
     * @param error    框架错误信息
     * @return 异常解析结果
     */
    private static ResolvedError resolveFrameworkError(
            ServerWebExchange exchange,
            ErrorResponse error
    ) {
        Route route = exchange.getAttribute(
                ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR
        );

        // 负载均衡阶段无可用实例与入口未匹配路由需要分别处理
        if (error instanceof NotFoundException
                && route != null
                && "lb".equalsIgnoreCase(route.getUri().getScheme())) {
            return ResolvedError.of(GatewayErrorCode.SERVICE_UNAVAILABLE);
        }

        ErrorCode errorCode = switch (error.getStatusCode().value()) {
            case 400 -> CommonErrorCode.ERROR_PARAM;
            case 404 -> route == null
                    ? GatewayErrorCode.ROUTE_NOT_FOUND
                    : CommonErrorCode.ERROR_REQUEST;
            case 429 -> CommonErrorCode.ERROR_RATE_LIMIT;
            case 504 -> GatewayErrorCode.SERVICE_TIMEOUT;
            default -> error.getStatusCode().is4xxClientError()
                    ? CommonErrorCode.ERROR_REQUEST
                    : CommonErrorCode.ERROR_INTERNAL;
        };

        return new ResolvedError(
                errorCode,
                error.getStatusCode(),
                error.getHeaders()
        );
    }

    /**
     * 解除 Reactor 和异步任务的异常包装<br/>
     * 遇到业务异常即停止解包，避免底层异常覆盖业务错误定义。
     *
     * @param exception 原始异常
     * @return 解除包装后的异常
     */
    private static Throwable unwrap(Throwable exception) {
        Throwable current = Exceptions.unwrap(exception);

        if (!(current instanceof CompletionException || current instanceof ExecutionException)) {
            return current;
        }

        // 防止异常循环引用
        Set<Throwable> seen = Collections.newSetFromMap(new IdentityHashMap<>());

        while ((current instanceof CompletionException || current instanceof ExecutionException)
                && seen.add(current)) {
            Throwable cause = current.getCause();

            if (cause == null) {
                break;
            }

            current = Exceptions.unwrap(cause);
        }

        return current;
    }

}
