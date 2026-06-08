package com.emr.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import org.springframework.session.data.redis.config.annotation.web.http.EnableRedisHttpSession;

/**
 * Redis 配置类。
 *
 * 该配置类完成以下核心工作：
 * 1. 启用 Redis 作为 Spring Session 的存储后端（通过 @EnableRedisHttpSession 注解），
 *    设置会话最大不活动时间为 1800 秒（30 分钟），超时后会话自动失效。
 *    这意味着用户的登录状态由 Redis 集中管理，支持分布式部署时的会话共享。
 *
 * 2. 自定义 RedisTemplate 的序列化策略（通过 redisTemplate Bean）：
 *    - Key 序列化器：StringRedisSerializer，保证 Redis 中的 Key 以可读字符串形式存储。
 *    - Value 序列化器：GenericJackson2JsonRedisSerializer，将 Java 对象序列化为 JSON 格式存储，
 *      相比默认的 JDK 序列化器，JSON 格式具有更好的可读性和跨语言兼容性。
 *    - HashKey / HashValue 序列化器：同理，分别使用字符串和 JSON 序列化方式。
 *
 * 使用场景：本系统使用 Redis 存储用户登录会话、验证码、缓存数据等。
 */
@Configuration
@EnableRedisHttpSession(maxInactiveIntervalInSeconds = 1800)
public class RedisConfig {

    /**
     * 创建并配置 RedisTemplate Bean。
     *
     * RedisTemplate 是 Spring Data Redis 提供的核心操作类，
     * 用于执行 Redis 的各种数据操作（如 set、get、delete 等）。
     * 此处自定义了序列化器，确保存入 Redis 的 Key 和 Value
     * 均为可读的字符串/JSON 格式，而非 JDK 默认的二进制序列化格式。
     *
     * @param factory Redis 连接工厂，由 Spring Boot 自动注入
     * @return 配置好的 RedisTemplate 实例
     */
    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory factory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        // 设置 Redis 连接工厂
        template.setConnectionFactory(factory);
        // Key 使用字符串序列化器，保证 Key 的可读性
        template.setKeySerializer(new StringRedisSerializer());
        // Value 使用 JSON 序列化器，将对象序列化为 JSON 字符串存储
        template.setValueSerializer(new GenericJackson2JsonRedisSerializer());
        // Hash 结构的 Key 也使用字符串序列化
        template.setHashKeySerializer(new StringRedisSerializer());
        // Hash 结构的 Value 也使用 JSON 序列化
        template.setHashValueSerializer(new GenericJackson2JsonRedisSerializer());
        return template;
    }
}
