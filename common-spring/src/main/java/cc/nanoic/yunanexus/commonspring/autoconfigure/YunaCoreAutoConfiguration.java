package cc.nanoic.yunanexus.commonspring.autoconfigure;

import cc.nanoic.yunanexus.commonspring.context.ServiceInfo;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;

/**
 * YunaNexus Spring 公共基础能力自动装配<br/>
 * 初始化应用运行期间共享的基础组件, 各独立服务通过依赖注入获取信息
 *
 * @see ServiceInfo
 */
@AutoConfiguration
public class YunaCoreAutoConfiguration {

    /**
     * Spring Boot 应用名称配置键
     */
    private static final String APPLICATION_NAME = "spring.application.name";

    /**
     * 从当前应用环境中获取并初始化服务信息
     * @param environment 应用配置环境
     * @return 当前服务信息
     * @throws IllegalStateException 服务名称配置缺失或为空
     */
    @Bean
    public ServiceInfo serviceInfo(Environment environment) {
        // 获取配置
        String name = environment.getProperty(APPLICATION_NAME);

        // 信息校验
        if (name == null || name.isBlank()) {
            throw new IllegalStateException(
                    "必要配置项 %s 缺失或为空".formatted(
                            APPLICATION_NAME
                    )
            );
        }

        return new ServiceInfo(name);
    }

}
