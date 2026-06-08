package com.emr.infrastructure.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis-Plus 配置类。
 *
 * 该配置类主要完成以下工作：
 * 1. 通过 @MapperScan 注解指定 Mapper 接口的扫描路径，
 *    使得 com.emr.infrastructure.mapper 包下的所有 Mapper 接口
 *    无需在每个接口上单独添加 @Mapper 注解即可被 Spring 容器管理。
 * 2. 通过 @Configuration 注解将该类标记为 Spring 配置类，
 *    在应用启动时由 Spring 容器自动加载。
 *
 * MyBatis-Plus 是 MyBatis 的增强工具，提供了分页插件、逻辑删除、
 * 自动填充等开箱即用的功能，本项目的持久层全部基于 MyBatis-Plus 构建。
 */
@Configuration
@MapperScan("com.emr.infrastructure.mapper")
public class MyBatisPlusConfig {
}
