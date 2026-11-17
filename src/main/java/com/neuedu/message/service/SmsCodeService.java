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
 * 发送短信验证码
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SmsCodeService {
    private final RedisTemplate<String, Object> redisTemplate;
    private static final int CODE_EXPIRE = 300;// 验证码有效期5分钟
    private static final int  LIMIT_EXPIRE = 60;// 限流有效期1分钟
    private static final int CODE_LEN = 6;// 验证码长度

    /**
     * 发送验证码
     * @param phone
     */
    public void sendCode(String phone) {
        String limitKey = "sms:send:limit:" + phone;
        ValueOperations<String, Object> ops = redisTemplate.opsForValue();
        // 判断是否在频繁发送
        Boolean hasKey = redisTemplate.hasKey(limitKey);
        if(Boolean.TRUE.equals(hasKey)) {
            throw new RuntimeException(AuditStatusEnum.SMS_CODE_FREQUENCY.getMessage());
        }
        // 生成6位验证码
        String code = generateCode();
        String codeKey = "sms:code:phone:" + phone;
        ops.set(codeKey, code, CODE_EXPIRE, TimeUnit.SECONDS);
        ops.set(limitKey,"1",LIMIT_EXPIRE, TimeUnit.SECONDS);
        // =====================模拟短信发送，真实环境下替换为阿里云/腾讯云的SDK====================
        log.info("短信发送，手机号：{}，验证码：{}", phone, code);
    }

    /**
     * 校验验证码
     * @return
     */
    public boolean verifyCode(String phone, String inputCode) {
        String codeKey = "sms:code:phone:" + phone;
        String realCode = (String) redisTemplate.opsForValue().get(codeKey);
        // 从redis中获取验证码，如果不存在或者不匹配，则返回false
        if(realCode == null || !realCode.equals(inputCode)) {
            return false;
        }
        redisTemplate.delete(codeKey);// 验证成功后删除验证码
        return true;
    }

    // 生成6位数字
    private String generateCode() {
        return String.format("%06d", (int) (Math.random() * 1000000));
    }
}
