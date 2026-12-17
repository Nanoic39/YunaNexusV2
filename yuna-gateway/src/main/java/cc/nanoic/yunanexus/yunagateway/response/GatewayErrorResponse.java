package cc.nanoic.yunanexus.yunagateway.response;

import cc.nanoic.yunanexus.commoncore.error.ErrorCode;
import cc.nanoic.yunanexus.commoncore.error.ErrorMessage;
import cc.nanoic.yunanexus.commoncore.response.Result;
import cc.nanoic.yunanexus.commoncore.trace.TraceId;
import cc.nanoic.yunanexus.commonspring.context.ServiceInfo;
import org.jspecify.annotations.NullMarked;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerResponse;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * 错误响应构造器
 */
@Component
@NullMarked
public final class GatewayErrorResponse {
    private final ServiceInfo serviceInfo;

    public GatewayErrorResponse(ServiceInfo serviceInfo) {
        this.serviceInfo = serviceInfo;
    }

    /**
     * 使用错误定义中的默认 HTTP 状态构造响应
     *
     * @param exchange  请求上下文
     * @param errorCode 错误定义
     * @return 统一错误响应
     */
    public Mono<ServerResponse> build(
            ServerWebExchange exchange,
            ErrorCode errorCode
    ) {
        return build(
                exchange,
                errorCode,
                HttpStatusCode.valueOf(errorCode.getHttpStatus()),
                new HttpHeaders()
        );
    }

    /**
     * 使用指定 HTTP 状态和响应头构造响应
     *
     * @param exchange  请求上下文
     * @param errorCode 错误定义
     * @param status    HTTP状态
     * @param headers   要保留的头
     * @return 统一错误响应
     */
    public Mono<ServerResponse> build(
            ServerWebExchange exchange,
            ErrorCode errorCode,
            HttpStatusCode status,
            HttpHeaders headers
    ) {
        Route route = exchange.getAttribute(
                ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR
        );

        // 路由匹配前发生异常时可能无法取得路由信息
        String location = route == null
                ? "Gateway"
                : route.getId();

        String message = ErrorMessage.formatResponse(
                serviceInfo.name(),
                location,
                errorCode.getMessage()
        );

        // 优先使用入口过滤器生成的追踪标识
        String traceId = TraceId.resolve(
                exchange.getAttribute(TraceId.ATTRIBUTE)
        );

        exchange.getAttributes().put(TraceId.ATTRIBUTE, traceId);

        Result<Void> result = Result.<Void>failure(errorCode, message)
                .withTraceId(traceId);

        return ServerResponse.status(status)
                .headers(responseHeaders -> {
                    responseHeaders.putAll(headers);

                    // 响应体已重新构造，原响应长度不再适用
                    responseHeaders.remove(HttpHeaders.CONTENT_LENGTH);
                    responseHeaders.remove(HttpHeaders.TRANSFER_ENCODING);
                    responseHeaders.set(TraceId.HEADER, traceId);
                })
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(result);
    }
}
