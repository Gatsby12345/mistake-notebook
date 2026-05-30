package com.mistakenote.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/**
 * RestClient 配置类
 * <p>
 * 配置 HTTP 客户端 RestClient，用于调用外部 API
 * - 使用 Apache HttpClient 5 作为底层实现
 * - 支持 UTF-8 编码
 * - 集成请求/响应日志记录
 *
 * @author mistake-note
 * @version 1.0.0
 * @see RestClientLoggingConfig
 */
@Configuration
public class RestClientConfig {

    /**
     * 创建 RestClient.Builder Bean
     * <p>
     * 使用 Spring Boot 自动配置的 RestClient.Builder，
     * 会自动应用 RestClientLoggingConfig 中定义的 customizer
     *
     * @param builder Spring Boot 自动注入的 RestClient.Builder
     * @return 配置好的 RestClient 实例
     */
    @Bean
    public RestClient restClient(RestClient.Builder builder) {
        return builder.build();
    }
}
