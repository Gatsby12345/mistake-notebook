package com.mistakenote.config;

import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * 配置 RestClient 以记录 HTTP 请求和响应详情
 */
@Slf4j
@Configuration
public class RestClientLoggingConfig {

    @Bean
    public RestClientCustomizer loggingRestClientCustomizer() {
        return builder -> builder.requestInterceptor(new LoggingInterceptor());
    }

    /**
     * 记录 HTTP 请求和响应的拦截器
     */
    public static class LoggingInterceptor implements ClientHttpRequestInterceptor {

        @NotNull
        @Override
        public ClientHttpResponse intercept(HttpRequest request, @NotNull byte[] body, @NotNull ClientHttpRequestExecution execution) throws IOException {
            String url = request.getURI().toString();

            // 只拦截发往百度千帆平台的请求
            if (!url.contains("qianfan.baidubce.com") && !url.contains("dashscope.aliyuncs.com")) {
                // 其他请求直接放行，不记录日志
                return execution.execute(request, body);
            }

            // 打印请求信息
            logRequest(request, body);

            long startTime = System.currentTimeMillis();
            ClientHttpResponse response = execution.execute(request, body);
            long duration = System.currentTimeMillis() - startTime;

            // 打印响应信息
            return logResponse(response, duration);
        }

        private void logRequest(HttpRequest request, byte[] body) {
            StringBuilder sb = new StringBuilder();
            sb.append("\n╔══════════════════════════════════════════════════════════════════════════╗\n");
            sb.append("║                        HTTP REQUEST DETAILS                               ║\n");
            sb.append("╚══════════════════════════════════════════════════════════════════════════╝\n");
            sb.append("📍 URL: ").append(request.getURI()).append("\n");
            sb.append("🔧 Method: ").append(request.getMethod()).append("\n");
            sb.append("📋 Headers:\n");

            request.getHeaders().forEach((key, values) -> {
                String value = String.join(", ", values);
                if (key.equalsIgnoreCase(HttpHeaders.AUTHORIZATION)) {
                    value = maskToken(value);
                }
                sb.append("   ").append(key).append(": ").append(value).append("\n");
            });

            if (body.length > 0) {
                String bodyStr = new String(body, StandardCharsets.UTF_8);
                sb.append("📦 Request Body (").append(body.length).append(" bytes):\n");
                sb.append(bodyStr).append("\n");
            }

            sb.append("══════════════════════════════════════════════════════════════════════════════");
            log.info(sb.toString());
        }

        private ClientHttpResponse logResponse(ClientHttpResponse response, long duration) throws IOException {
            StringBuilder sb = new StringBuilder();
            sb.append("\n╔══════════════════════════════════════════════════════════════════════════╗\n");
            sb.append("║                        HTTP RESPONSE DETAILS                              ║\n");
            sb.append("╚══════════════════════════════════════════════════════════════════════════╝\n");
            sb.append("⏱️  Duration: ").append(duration).append("ms\n");
            sb.append("📊 Status: ").append(response.getStatusCode()).append(" ").append(response.getStatusText()).append("\n");
            sb.append("📋 Headers:\n");
            response.getHeaders().forEach((key, values) -> {
                sb.append("   ").append(key).append(": ").append(String.join(", ", values)).append("\n");
            });

            // 读取响应体
            byte[] responseBody = new byte[0];
            response.getBody();
            responseBody = response.getBody().readAllBytes();
            if (responseBody.length > 0) {
                String bodyStr = new String(responseBody, StandardCharsets.UTF_8);
                sb.append("📦 Response Body (").append(responseBody.length).append(" bytes):\n");
                sb.append(bodyStr).append("\n");
            }

            sb.append("══════════════════════════════════════════════════════════════════════════════");
            log.info(sb.toString());

            // 返回包装后的响应，使响应体可以被再次读取
            return new BufferedClientHttpResponse(response, responseBody);
        }

        private String maskToken(String token) {
            if (token == null || token.length() < 15) return "***";
            return token.substring(0, 8) + "***" + token.substring(token.length() - 4);
        }
    }

    /**
         * 包装响应，允许响应体被多次读取
         */
        private record BufferedClientHttpResponse(ClientHttpResponse delegate, byte[] body) implements ClientHttpResponse {

        @NotNull
            @Override
            public InputStream getBody() {
                return new ByteArrayInputStream(body);
            }

            @NotNull
            @Override
            public HttpHeaders getHeaders() {
                return delegate.getHeaders();
            }

            @NotNull
            @Override
            public HttpStatusCode getStatusCode() throws IOException {
                return delegate.getStatusCode();
            }

            @NotNull
            @Override
            public String getStatusText() throws IOException {
                return delegate.getStatusText();
            }

            @Override
            public void close() {
                delegate.close();
            }
        }

}
