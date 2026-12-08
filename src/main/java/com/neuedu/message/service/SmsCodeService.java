package com.neuedu.message.service;

import com.neuedu.message.enums.AuditStatusEnum;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/**
 * 短信验证码服务：生成、存储、校验短信验证码，并做发送限流。
 *
 * <p>Redis key 设计：
 * <ul>
 *     <li>{@code sms:code:phone:{手机号}}：6 位验证码，TTL 5 分钟</li>
 *     <li>{@code sms:send:limit:{手机号}}：发送限流标记，TTL 1 分钟，防止狂刷短信</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SmsCodeService {
    private final RedisTemplate<String, Object> redisTemplate;

    /** 验证码有效期：5 分钟（秒） */
    private static final int CODE_EXPIRE = 300;
    /** 发送限流有效期：1 分钟（秒） */
    private static final int LIMIT_EXPIRE = 60;
    /** 验证码位数 */
    private static final int CODE_LEN = 6;

    /**
     * 发送验证码：先判断是否在 1 分钟内重复发送，通过后生成 6 位验证码存入 Redis。
     *
     * @param phone 手机号
     */
    public void sendCode(String phone) {
        String limitKey = "sms:send:limit:" + phone;
        ValueOperations<String, Object> ops = redisTemplate.opsForValue();
        // 判断是否在频繁发送（限流 key 存在即被限制）
        Boolean hasKey = redisTemplate.hasKey(limitKey);
        if (Boolean.TRUE.equals(hasKey)) {
            throw new RuntimeException(AuditStatusEnum.SMS_CODE_FREQUENCY.getMessage());
        }
        // 生成 6 位验证码
        String code = generateCode();
        String codeKey = "sms:code:phone:" + phone;
        // 验证码写入 Redis，5 分钟过期
        ops.set(codeKey, code, CODE_EXPIRE, TimeUnit.SECONDS);
        // 写入限流标记，1 分钟内不能再次发送
        ops.set(limitKey, "1", LIMIT_EXPIRE, TimeUnit.SECONDS);
        // ==================== 模拟短信发送，真实环境下替换为阿里云/腾讯云 SDK ====================
        log.info("短信发送，手机号：{}，验证码：{}", phone, code);
    }

    /**
     * 校验用户输入的验证码是否正确。
     *
     * @param phone      手机号
     * @param inputCode 前端输入的验证码
     * @return true 校验通过；false 验证码不存在或不匹配。校验成功后会删除 Redis 中的验证码
     */
    public boolean verifyCode(String phone, String inputCode) {
        String codeKey = "sms:code:phone:" + phone;
        String realCode = (String) redisTemplate.opsForValue().get(codeKey);
        // 从 Redis 中获取验证码，如果不存在或者不匹配，则返回 false
        if (realCode == null || !realCode.equals(inputCode)) {
            return false;
        }
        redisTemplate.delete(codeKey); // 验证成功后删除验证码，防止重复使用
        return true;
    }

    /**
     * 生成 6 位数字验证码（不足 6 位前面补 0）。
     *
     * @return 6 位数字字符串
     */
    // 生成6位数字
    private String generateCode() {
        return String.format("%06d", (int) (Math.random() * 1000000));
    }
}
