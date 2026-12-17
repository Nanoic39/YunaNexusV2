package cc.nanoic.yunanexus.yunagateway.filter;

import cc.nanoic.yunanexus.commoncore.trace.TraceId;
import org.jspecify.annotations.NullMarked;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

/**
 * 请求过滤器<br/>
 * 为请求生成 TraceId 用于追踪调用链路, 支持透传给下级模块
 */
@Component
@NullMarked
@Order(Ordered.HIGHEST_PRECEDENCE)
public final class TraceIdWebFilter implements WebFilter {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String traceId = TraceId.generate();

        exchange.getAttributes().put(TraceId.ATTRIBUTE, traceId);

        ServerHttpRequest request = exchange.getRequest()
                .mutate()
                .headers(headers -> headers.set(TraceId.HEADER, traceId))
                .build();

        exchange.getResponse().beforeCommit(() -> {
            exchange.getResponse()
                    .getHeaders()
                    .set(TraceId.HEADER, traceId);

            return Mono.empty();
        });

        ServerWebExchange mutated = exchange.mutate()
                .request(request)
                .build();

        return chain.filter(mutated)
                .contextWrite(context -> context.put(TraceId.ATTRIBUTE, traceId));
    }

}
