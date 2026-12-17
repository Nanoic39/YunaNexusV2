package cc.nanoic.yunanexus.yunagateway.filter;

import com.alibaba.csp.sentinel.EntryType;
import com.alibaba.csp.sentinel.adapter.reactor.EntryConfig;
import com.alibaba.csp.sentinel.adapter.reactor.SentinelReactorTransformer;
import org.jspecify.annotations.NullMarked;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

/**
 * Gateway 全局入口限流过滤器<br/>
 * 限流规则由 Sentinel 动态数据源提供<br/>
 * 执行顺序在生成 TraceId 之后，这样即使请求因为全局限流直接被拒绝，仍然会有完整的 TraceId
 */
@Component
@NullMarked
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public final class GlobalRateLimitWebFilter implements WebFilter {

    /**
     * 网关全局入口资源名称
     */
    public static final String RESOURCE_NAME = "gateway-entry";

    /**
     * 入口流量治理适配器
     */
    private final SentinelReactorTransformer<Void> transformer =
            new SentinelReactorTransformer<>(
                    new EntryConfig(RESOURCE_NAME, EntryType.IN)
            );

    /**
     * 对进入网关的请求执行全局入口流量控制
     *
     * @param exchange 请求上下文
     * @param chain    请求过滤器链
     * @return 请求处理结果
     */
    @Override
    public Mono<Void> filter(
            ServerWebExchange exchange,
            WebFilterChain chain
    ) {
        return Mono.defer(() -> chain.filter(exchange))
                .transform(transformer);
    }

}