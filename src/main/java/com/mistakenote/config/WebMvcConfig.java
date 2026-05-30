package com.mistakenote.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Spring MVC 配置类
 * <p>
 * 配置 Web 层的相关设置，主要包括：
 * - CORS 跨域配置
 * - 静态资源映射（本地文件系统映射）
 * - 图片上传目录的 HTTP 访问路径配置
 * <p>
 * 上传的图片可以通过 /api/questions/upload/ 路径直接访问
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    /**
     * 本地文件上传存储路径
     */
    @Value("${mistake-notebook.storage.local.path:./uploads}")
    private String uploadPath;

    /**
     * 配置 CORS 跨域支持
     * <p>
     * 允许前端访问 SSE 等接口
     *
     * @param registry CORS 注册表
     */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins("*")
                .allowedMethods("GET", "POST", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(false)
                .maxAge(3600);
    }

    /**
     * 配置静态资源处理器
     * <p>
     * 将 /api/questions/upload/ 请求映射到本地文件系统的上传目录，
     * 使得上传的图片可以通过 HTTP 直接访问
     *
     * @param registry 资源处理器注册表
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path path = Paths.get(uploadPath).toAbsolutePath().normalize();
        registry.addResourceHandler("/api/questions/upload/**")
                .addResourceLocations("file:" + path.toString() + "/");
    }
}
