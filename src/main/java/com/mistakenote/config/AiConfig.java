package com.mistakenote.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * AI 客户端配置类
 * <p>
 * 配置 Spring AI ChatClient，用于与 AI 服务交互
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Configuration
public class AiConfig {

    /**
     * 创建 ChatClient Bean
     *
     * @param chatClientBuilder ChatClient 构建器
     * @return 配置好的 ChatClient 实例
     */
    @Bean
    public ChatClient chatClient(ChatClient.Builder chatClientBuilder) {
        return chatClientBuilder.build();
    }
}
