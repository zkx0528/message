package com.neuedu.message.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * 需求：密码应该做“不可逆加密”后存入数据库，因此使用带随机盐值的慢哈希算法，当前使用：BCrypt。
 * 初始化时调用 {@code encode} 方法保存哈希，登录时使用 {@code matches} 方法验证密码，
 * 注意不能使用 {@code equals} 方法比较明文和哈希，也不需要解密，登录请求仍然通过 HTTPS 传输。
 *
 * <p>BCrypt 密码配置类：【密码哈希与初始管理员】
 *
 * <p>关于 BCrypt：
 * BCrypt 是一个密码哈希函数，用于密码存储和验证。它使用 Blowfish 哈希算法，并添加了随机盐值，以防止彩虹表攻击。
 * BCrypt 的哈希过程包括生成随机盐值、将密码和盐值拼接、进行多次迭代的哈希计算，并返回哈希结果。
 * BCrypt 的 {@code matches} 方法用于验证密码是否匹配哈希，它会重新计算哈希并进行比较。
 * BCrypt 的 {@code encode} 方法用于生成密码的哈希，它会生成随机盐值并进行哈希计算。
 * 除此之外，BCrypt 是单向哈希：只能加密不能解密！
 * 自带随机盐值（Salt），每一次同一个明文密码，加密出来字符串不一样；故意算得慢，暴力破解难度高。
 *
 * <p>注意：不能用来加密 JWT，JWT 是签名。
 * 简单理解：JWT 是签名（告诉后端我是谁），BCrypt 是加密（数据库里不存明文密码）。
 */
@Configuration
@Slf4j
public class PasswordConfig {

    public PasswordConfig() {
        log.info("创建了：PasswordConfig配置类");
    }

    /**
     * 注册密码编码器 Bean，供 Service 层注入使用。
     *
     * @return BCrypt 编码器（自带随机盐、单向哈希）
     */
    @Bean
    public PasswordEncoder PasswordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
