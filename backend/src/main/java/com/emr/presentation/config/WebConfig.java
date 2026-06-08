package com.emr.presentation.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Spring MVC Web 配置类。
 *
 * 该类实现了 WebMvcConfigurer 接口，用于自定义 Spring MVC 的默认行为。
 * WebMvcConfigurer 提供了多种回调方法（如 addInterceptors、addResourceHandlers、
 * addCorsMappings 等），允许开发者在不完全覆盖 Spring Boot 自动配置的前提下，
 * 对 MVC 组件进行细粒度的定制。
 *
 * 当前该类为空实现，作为预留的 MVC 配置入口。
 * 后续可以根据业务需求在此添加：
 * - 拦截器配置（如登录验证拦截器）
 * - 静态资源映射
 * - 参数解析器
 * - 消息转换器等
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {
}
