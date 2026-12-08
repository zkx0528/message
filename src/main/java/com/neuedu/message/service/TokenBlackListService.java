package com.neuedu.message.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.net.FileNameMap;
import java.util.concurrent.TimeUnit;


/**
 * Token 黑名单服务。
 *
 * <p>JWT 本身签发后无法主动作废，登出时把 token 存入 Redis 黑名单，
 * 拦截器每次请求都会检查；黑名单 key 的过期时间与 token 剩余有效期一致，到期自动清理。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TokenBlackListService {
    // redis 依赖
    private final RedisTemplate<String, Object> redisTemplate;
    // 自定义存储的 redis key 前缀
    private static final String BLACKLIST_PREFIX = "token:blacklist:";

    /**
     * 将 token 加入黑名单，过期时间为 expireSeconds。
     *
     * @param token         JWT token 字符串（不含 Bearer 前缀）
     * @param expireSeconds 过期时间（秒），与 token 剩余有效期一致
     */
    public void blackList(String token, Long expireSeconds) {
       if(expireSeconds <= 0) {
           log.warn("token已过期，无需加入黑名单");
           return;
       }
       // 通过自定义的前缀拼接 redis 的 key
       String key = BLACKLIST_PREFIX + token;
       // 存入 redis，value 只做标记 1，设置过期时间，到期自动删除
       redisTemplate.opsForValue().set(key, "1", expireSeconds, TimeUnit.SECONDS);
       log.info("token已加入黑名单，过期时间为{}秒", expireSeconds);
    }

    /**
     * 检查 token 是否在黑名单中。
     *
     * @param token JWT token 字符串（不含 Bearer 前缀）
     * @return true 表示已在黑名单（已注销），应拒绝访问
     */
    public boolean isBlackListed(String token) {
        // 通过自定义的前缀拼接 redis 的 key
        String key = BLACKLIST_PREFIX + token;
        // 从 redis 中查询 key 是否存在
        Boolean exists = redisTemplate.hasKey(key);
        log.info("已存在，exists = {}", exists);
        return exists != null && exists;
    }
}
