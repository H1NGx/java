package com.emr.infrastructure.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

@Configuration
@MapperScan("com.emr.infrastructure.mapper")
public class MyBatisPlusConfig {
}
