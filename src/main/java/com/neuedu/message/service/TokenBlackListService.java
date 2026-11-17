package com.neuedu.message.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.net.FileNameMap;
import java.util.concurrent.TimeUnit;


@Slf4j
@Service
@RequiredArgsConstructor
public class TokenBlackListService {
    // redis依赖
    private final RedisTemplate<String, Object> redisTemplate;
    // 自定义存储的redis key
    private static final String BLACKLIST_PREFIX = "token:blacklist:";

    /**
     * 将token加入黑名单，过期时间为expireSeconds
     * @param token
     * @param expireSeconds 过期时间（秒）与token剩余有效期一致
     */
    public void blackList(String token, Long expireSeconds) {
       if(expireSeconds <= 0) {
           log.warn("token已过期，无需加入黑名单");
           return;
       }
       // 通过自定义的前缀拼接 redis的key
       String key = BLACKLIST_PREFIX + token;
       // 存入redis，value只做标记1，设置过期时间，到期时间
       redisTemplate.opsForValue().set(key, "1", expireSeconds, TimeUnit.SECONDS);
       log.info("token已加入黑名单，过期时间为{}秒", expireSeconds);
    }

    /**
     * 检查token是否在黑名单中
     * @param token
     * @return
     */
    public boolean isBlackListed(String token) {
        // 通过自定义的前缀拼接 redis的key
        String key = BLACKLIST_PREFIX + token;
        // 从redis中获取
        Boolean exists = redisTemplate.hasKey(key);
        log.info("已存在，exists = {}", exists);
        return exists != null && exists;
    }
}
