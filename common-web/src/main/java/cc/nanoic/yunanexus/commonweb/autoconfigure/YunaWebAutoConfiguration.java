package cc.nanoic.yunanexus.commonweb.autoconfigure;

import cc.nanoic.yunanexus.commonspring.context.ServiceInfo;
import cc.nanoic.yunanexus.commonweb.filter.TraceIdFilter;
import cc.nanoic.yunanexus.commonweb.handler.GlobalExceptionHandler;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.web.servlet.DispatcherServlet;

/**
 * YunaNexus Web 公共基础能力自动装配<br/>
 * 用于在 Spring MVC 应用中初始化公共 Web 组件
 *
 * @see GlobalExceptionHandler
 */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnClass(DispatcherServlet.class)
public class YunaWebAutoConfiguration {

    /**
     * 注册全局异常处理器
     *
     * @param serviceInfo 当前运行服务的基础信息
     * @return 全局异常处理器
     */
    @Bean
    @ConditionalOnMissingBean
    public GlobalExceptionHandler globalExceptionHandler(ServiceInfo serviceInfo) {
        return new GlobalExceptionHandler(serviceInfo);
    }

    /**
     * 注册请求追踪过滤器
     *
     * @return 请求追踪过滤器
     */
    @Bean
    @ConditionalOnMissingBean
    public TraceIdFilter traceIdFilter() {
        return new TraceIdFilter();
    }

}
