package com.neuedu.message.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

/**
 * Redis 配置类。
 *
 * <p>默认的 RedisTemplate 使用 JDK 序列化，key 在 redis-cli 里是乱码；
 * 这里改成 key 用字符串、value 用 JSON，便于直接查看和调试。
 */
@Configuration
public class RedisConfig {

    /**
     * 自定义 RedisTemplate：指定连接工厂与序列化方式。
     *
     * @param factory Redis 连接工厂（由 Spring Boot 自动装配）
     * @return key 为字符串、value 为 JSON 的 RedisTemplate
     */
    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory factory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(factory);
        // 设置 key 序列化方式为字符串
        template.setKeySerializer(new StringRedisSerializer());
        // 设置 value 序列化方式为 JSON
        template.setValueSerializer(new GenericJackson2JsonRedisSerializer());
        template.afterPropertiesSet();
        return template;
    }
}
