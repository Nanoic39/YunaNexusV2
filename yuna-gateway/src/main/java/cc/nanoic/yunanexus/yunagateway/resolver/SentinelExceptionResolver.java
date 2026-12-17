package cc.nanoic.yunanexus.yunagateway.resolver;

import cc.nanoic.yunanexus.commoncore.error.CommonErrorCode;
import cc.nanoic.yunanexus.commoncore.error.ErrorCode;
import cc.nanoic.yunanexus.yunagateway.error.GatewayErrorCode;
import cc.nanoic.yunanexus.yunagateway.filter.GlobalRateLimitWebFilter;
import com.alibaba.csp.sentinel.adapter.gateway.common.api.GatewayApiDefinitionManager;
import com.alibaba.csp.sentinel.slots.block.AbstractRule;
import com.alibaba.csp.sentinel.slots.block.BlockException;
import com.alibaba.csp.sentinel.slots.block.authority.AuthorityException;
import com.alibaba.csp.sentinel.slots.block.degrade.DegradeException;
import com.alibaba.csp.sentinel.slots.block.flow.FlowException;
import com.alibaba.csp.sentinel.slots.block.flow.param.ParamFlowException;
import com.alibaba.csp.sentinel.slots.system.SystemBlockException;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/**
 * Sentinel 异常解析器<br/>
 * 根据请求被拒绝的原因及受限资源匹配业务错误定义。
 */
@Component
@NullMarked
public final class SentinelExceptionResolver {

    /**
     * 查找异常链中的 Sentinel 拒绝异常
     *
     * @param exchange  请求上下文
     * @param exception 原始异常
     * @return 对应的业务错误定义
     */
    public ErrorCode resolve(
            ServerWebExchange exchange,
            Throwable exception
    ) {
        Set<Throwable> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        Throwable current = exception;

        while (seen.add(current)) {
            if (current instanceof BlockException blockException) {
                return classify(exchange, blockException);
            }

            Throwable cause = current.getCause();

            if (cause == null) {
                break;
            }

            current = cause;
        }

        return GatewayErrorCode.TRAFFIC_BLOCKED;
    }

    /**
     * 根据 Sentinel 异常类型区分流量治理规则
     *
     * @param exchange  请求上下文
     * @param exception Sentinel 拒绝异常
     * @return 对应的业务错误定义
     */
    private static ErrorCode classify(
            ServerWebExchange exchange,
            BlockException exception
    ) {
        return switch (exception) {
            case DegradeException _ -> GatewayErrorCode.SERVICE_DEGRADED;
            case SystemBlockException _ -> GatewayErrorCode.SYSTEM_PROTECTED;
            case AuthorityException _ -> GatewayErrorCode.ACCESS_BLOCKED;

            case ParamFlowException flow ->
                    resolveRateLimit(exchange, flow.getResourceName());

            case FlowException flow -> {
                AbstractRule rule = flow.getRule();
                yield resolveRateLimit(exchange, rule == null ? null : rule.getResource());
            }

            default -> GatewayErrorCode.TRAFFIC_BLOCKED;
        };
    }

    /**
     * 识别路由限流<br/>
     * 仅当受限资源与当前路由 ID 一致时使用路由限流错误码。
     *
     * @param exchange 请求上下文
     * @param resource 受限资源名称
     * @return 对应的限流错误定义
     */
    private static ErrorCode resolveRateLimit(
            ServerWebExchange exchange,
            @Nullable String resource
    ) {
        if (resource == null || resource.isBlank()) {
            return CommonErrorCode.ERROR_RATE_LIMIT;
        }

        // 全局入口限流
        if (GlobalRateLimitWebFilter.RESOURCE_NAME.equals(resource)) {
            return GatewayErrorCode.GLOBAL_RATE_LIMIT;
        }

        // 网关路由限流
        Route route = exchange.getAttribute(
                ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR
        );

        if (route != null && route.getId().equals(resource)) {
            return GatewayErrorCode.ROUTE_RATE_LIMIT;
        }

        // API 分组限流
        if (GatewayApiDefinitionManager.getApiDefinition(resource) != null) {
            return GatewayErrorCode.API_GROUP_RATE_LIMIT;
        }

        return CommonErrorCode.ERROR_RATE_LIMIT;
    }

}
