package cc.nanoic.yunanexus.yunagateway.handler;

import cc.nanoic.yunanexus.commoncore.error.ErrorCode;
import cc.nanoic.yunanexus.yunagateway.resolver.SentinelExceptionResolver;
import cc.nanoic.yunanexus.yunagateway.response.GatewayErrorResponse;
import com.alibaba.csp.sentinel.adapter.gateway.sc.callback.BlockRequestHandler;
import org.jspecify.annotations.NullMarked;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerResponse;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Sentinel Gateway 请求拒绝处理器<br/>
 * 为 Sentinel 拦截的请求构造统一错误响应。
 */
@Component
@NullMarked
public final class GatewayBlockRequestHandler
        implements BlockRequestHandler {

    private final SentinelExceptionResolver resolver;
    private final GatewayErrorResponse errorResponse;

    public GatewayBlockRequestHandler(
            SentinelExceptionResolver resolver,
            GatewayErrorResponse errorResponse
    ) {
        this.resolver = resolver;
        this.errorResponse = errorResponse;
    }

    /**
     * 处理 Sentinel 拒绝的请求
     *
     * @param exchange  请求上下文
     * @param exception 原始异常
     * @return 统一错误响应
     */
    @Override
    public Mono<ServerResponse> handleRequest(
            ServerWebExchange exchange,
            Throwable exception
    ) {
        ErrorCode errorCode = resolver.resolve(exchange, exception);

        return errorResponse.build(exchange, errorCode);
    }

}
