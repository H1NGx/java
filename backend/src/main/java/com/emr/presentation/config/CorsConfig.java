package com.emr.presentation.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

/**
 * 跨域资源共享（CORS）配置类。
 *
 * 在前端分离架构中，前端应用（如 Vue.js / React）通常运行在与后端不同的
 * 域名或端口上（例如前端 localhost:5173，后端 localhost:8080）。
 * 浏览器的同源策略会阻止这种跨域请求，因此需要在后端配置 CORS 规则，
 * 明确允许来自前端域的请求。
 *
 * 该配置类通过注册一个 CorsFilter Bean，对所有匹配 /api/** 路径的请求
 * 设置 CORS 响应头，告知浏览器该跨域请求是合法的。
 */
@Configuration
public class CorsConfig {

    /**
     * 创建 CorsFilter Bean，配置全局跨域策略。
     *
     * 当前配置策略（开发环境宽松配置）：
     * - addAllowedOriginPattern("*")：允许所有来源域名的请求。
     * - addAllowedHeader("*")：允许所有请求头。
     * - addAllowedMethod("*")：允许所有 HTTP 方法（GET、POST、PUT、DELETE、OPTIONS 等）。
     * - setAllowCredentials(true)：允许携带 Cookie 和认证信息。
     * - 路径匹配 /api/**：仅对以 /api/ 开头的接口应用此 CORS 规则。
     *
     * 注意：生产环境下应将 allowedOriginPattern 限制为具体的前端域名，
     * 而非通配符 "*"，以增强安全性。
     *
     * @return 配置好的 CorsFilter 实例
     */
    @Bean
    public CorsFilter corsFilter() {
        // 创建基于 URL 路径的 CORS 配置源
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        CorsConfiguration config = new CorsConfiguration();
        // 允许携带认证信息（Cookie、Authorization 头等）
        config.setAllowCredentials(true);
        // 允许所有来源域名（开发环境，生产环境需限制）
        config.addAllowedOriginPattern("*");
        // 允许所有请求头
        config.addAllowedHeader("*");
        // 允许所有 HTTP 方法
        config.addAllowedMethod("*");
        // 将上述 CORS 配置应用到所有 /api/** 路径
        source.registerCorsConfiguration("/api/**", config);
        return new CorsFilter(source);
    }
}
