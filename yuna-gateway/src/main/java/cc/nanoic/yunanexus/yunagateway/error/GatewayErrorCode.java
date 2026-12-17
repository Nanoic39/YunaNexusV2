package cc.nanoic.yunanexus.yunagateway.error;

import cc.nanoic.yunanexus.commoncore.error.ErrorCode;
import cc.nanoic.yunanexus.commoncore.response.Tips;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Gateway 业务错误<br/>
 * 基础号段：101000～101999<br/>
 * 扩展号段：151000～151999
 */
@Getter
@RequiredArgsConstructor
public enum GatewayErrorCode implements ErrorCode {

    /**
     * 请求未匹配到网关路由
     */
    ROUTE_NOT_FOUND(
            101000,
            404,
            "请求未匹配到可用路由",
            Tips.of("请求的资源不存在")
    ),

    /**
     * 服务发现未找到可用实例
     */
    SERVICE_UNAVAILABLE(
            101001,
            503,
            "目标服务无可用实例",
            Tips.of("服务暂不可用，请稍后再试")
    ),

    /**
     * 无法建立目标服务连接
     */
    SERVICE_CONNECTION_FAILED(
            101002,
            502,
            "目标服务连接失败",
            Tips.of("服务连接异常，请稍后重试")
    ),
    /**
     * 等待目标服务响应超时
     */
    SERVICE_TIMEOUT(
            101003,
            504,
            "目标服务响应超时",
            Tips.of("服务响应超时，请稍后重试")
    ),

    /**
     * 网关路由触发流量控制
     */
    ROUTE_RATE_LIMIT(
            101004,
            429,
            "网关路由请求频率超过限制",
            Tips.of("请求过于频繁，请稍后重试")
    ),

    /**
     * 目标资源触发熔断降级
     */
    SERVICE_DEGRADED(
            101005,
            503,
            "目标服务触发熔断降级",
            Tips.of("服务暂不可用，请稍后重试")
    ),

    /**
     * 网关触发系统自适应保护
     */
    SYSTEM_PROTECTED(
            101006,
            503,
            "网关触发系统保护",
            Tips.of("系统繁忙，请稍后重试")
    ),

    /**
     * 请求未通过流量治理访问规则
     */
    ACCESS_BLOCKED(
            101007,
            403,
            "请求被网关访问规则拒绝",
            Tips.of("当前请求不允许访问")
    ),

    /**
     * 其他流量治理规则拒绝请求
     */
    TRAFFIC_BLOCKED(
            101008,
            503,
            "请求被流量治理规则拒绝",
            Tips.of("服务暂不可用，请稍后重试")
    ),

    /**
     * API 分组请求频率超过限制
     */
    API_GROUP_RATE_LIMIT(
            101009,
                    429,
                    "API 分组请求频率超过限制",
            Tips.of("请求过于频繁，请稍后重试")
    ),

    /**
     * 网关全局入口请求频率超过限制
     */
    GLOBAL_RATE_LIMIT(
            101010,
                    429,
                    "网关入口请求频率超过限制",
            Tips.of("系统繁忙，请稍后重试")
    );

    private final int code;
    private final int httpStatus;
    private final String message;
    private final Tips tips;

}
