package com.emr;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 电子病历系统（EMR - Electronic Medical Record）Spring Boot 启动类。
 *
 * 该类是整个后端应用的入口点，通过 main 方法启动内嵌的 Tomcat 服务器，
 * 并自动完成 Spring 容器的初始化、组件扫描、依赖注入和自动配置。
 *
 * @SpringBootApplication 注解是一个组合注解，等价于同时使用了以下三个注解：
 * - @SpringBootConfiguration：标识该类为 Spring Boot 配置类。
 * - @EnableAutoConfiguration：启用 Spring Boot 的自动配置机制，
 *   根据 classpath 中的依赖自动配置数据源、Redis、 MVC 等组件。
 * - @ComponentScan：启用组件扫描，自动扫描 com.emr 包及其子包下的
 *   所有 Spring 组件（@Controller、@Service、@Repository、@Component 等），
 *   并将其注册到 Spring 容器中。
 *
 * 启动流程：
 * 1. JVM 调用 main 方法。
 * 2. SpringApplication.run() 启动 Spring Boot 应用。
 * 3. Spring 自动扫描并初始化所有组件。
 * 4. 内嵌 Tomcat 启动并监听配置的端口（默认 8080）。
 * 5. 应用就绪，等待处理 HTTP 请求。
 */
@SpringBootApplication
public class EmrApplication {

    /**
     * 应用主入口方法。
     *
     * @param args 命令行参数，可在启动时传入配置参数（如 --server.port=9090）
     */
    public static void main(String[] args) {
        SpringApplication.run(EmrApplication.class, args);
    }
}
