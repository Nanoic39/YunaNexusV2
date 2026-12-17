package cc.nanoic.yunanexus.yunagateway.handler;

import cc.nanoic.yunanexus.yunagateway.resolver.GatewayExceptionResolver;
import cc.nanoic.yunanexus.yunagateway.resolver.ResolvedError;
import cc.nanoic.yunanexus.yunagateway.response.GatewayErrorResponse;
import org.jspecify.annotations.NullMarked;
import org.springframework.core.annotation.Order;
import org.springframework.http.codec.HttpMessageWriter;
import org.springframework.http.codec.ServerCodecConfigurer;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerResponse;
import org.springframework.web.reactive.result.view.ViewResolver;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebExceptionHandler;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * Gateway 全局异常处理器<br/>
 * 在 Sentinel 处理拒绝请求后、Spring Boot 默认错误处理器前处理网关异常。
 */
@Component
@NullMarked
@Order(-2)
public final class GatewayExceptionHandler
        implements WebExceptionHandler {

    private final GatewayExceptionResolver resolver;
    private final GatewayErrorResponse errorResponse;
    private final ServerResponse.Context responseContext;

    public GatewayExceptionHandler(
            GatewayExceptionResolver resolver,
            GatewayErrorResponse errorResponse,
            ServerCodecConfigurer codecConfigurer
    ) {
        this.resolver = resolver;
        this.errorResponse = errorResponse;

        // 使用 Spring WebFlux 已配置的响应编码器
        this.responseContext = new ServerResponse.Context() {

            @Override
            public List<HttpMessageWriter<?>> messageWriters() {
                return codecConfigurer.getWriters();
            }

            @Override
            public List<ViewResolver> viewResolvers() {
                return List.of();
            }
        };
    }

    /**
     * Gateway 全局异常捕获入口
     *
     * @param exchange  请求上下文
     * @param exception 原始异常
     * @return HTTP 响应写入结果
     */
    @Override
    public Mono<Void> handle(
            ServerWebExchange exchange,
            Throwable exception
    ) {
        // 已提交的响应无法重新构造，保留原始异常继续传播
        if (exchange.getResponse().isCommitted()) {
            return Mono.error(exception);
        }

        ResolvedError error = resolver.resolve(exchange, exception);

        return errorResponse.build(
                exchange,
                error.errorCode(),
                error.status(),
                error.headers()
        ).flatMap(response -> response.writeTo(exchange, responseContext));
    }

}
