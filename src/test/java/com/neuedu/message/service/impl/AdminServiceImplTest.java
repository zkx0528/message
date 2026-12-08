package com.neuedu.message.service.impl;

import com.neuedu.message.entity.Admin;
import com.neuedu.message.entity.dto.AdminLoginDTO;
import com.neuedu.message.entity.dto.ChangePasswordDTO;
import com.neuedu.message.entity.vo.AdminLoginVO;
import com.neuedu.message.mapper.AdminMapper;
import com.neuedu.message.service.AdminService;
import com.neuedu.message.service.TokenBlackListService;
import com.neuedu.message.util.JwtUtil;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 管理员服务测试类：覆盖登录、登出（加入黑名单）、过期 token 登出、修改密码。
 */
@Slf4j
@SpringBootTest
class AdminServiceImplTest {
    @Autowired
    private AdminService adminService;
    @Autowired
    private TokenBlackListService service;
    @Autowired
    private JwtUtil jwtUtil;
    @Autowired
    private RedisTemplate<String, Object> redisTemplate;


    /**
     * 登录测试：传入用户名、密码、手机号、验证码，断言返回的 VO 与 token 不为空、用户名为 admin。
     */
    @Test
    void login() {
        AdminLoginDTO dto = new AdminLoginDTO();
        dto.setUsername("admin");
        dto.setPassword("123456");
        // 模拟用户输入手机号和验证码
        dto.setPhone("13838001200");
        dto.setSmsCode("123456");

        AdminLoginVO login = adminService.login(dto,"127.0.0.1");
        Assertions.assertNotNull(login);
        Assertions.assertNotNull(login.getToken());
        Assertions.assertEquals("admin", login.getUsername());
        log.info("登录测试成功，用户名：{}，token：{}", login.getUsername(), login.getToken());
    }

    /**
     * 登出测试：先签发一个 token，调用 logout 加入黑名单，再断言黑名单中存在该 token。
     */
    @Test
    void logout() {
        //1. 模拟登录，生成 token（admin=1）
        String token = jwtUtil.generateToken(1L);
        log.info("生成token：{}", token);
        // 2. 调用 logout,将 token 加入黑名单
        adminService.logout(token);
        // 3.校验:判断 token 是否在黑名单中
        boolean isBlackListed = service.isBlackListed(token);
        log.info("token是否在黑名单中：{}", isBlackListed);
        // 4.断言测试
        Assertions.assertTrue(isBlackListed);
        // 5.查看剩余时间
        Long remainingTime = jwtUtil.getRemainingExpriseSeconds(token);
        log.info("token剩余秒数：{}", remainingTime);
    }

    /**
     * 过期 token 登出测试：已过期的 token 不应被写入黑名单，断言黑名单中不存在。
     */
    @Test
    void logoutWithExperiedToken() {
        String token = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxIiwiaWF0IjoxNzk0Mjk4MDQ2LCJleHAiOjE3OTQyOTk4NDZ9.pJLdqc2JjDaNbcaS0tdCtEAB54lErO5oki4CaUAIhPo";
        adminService.logout(token);
        boolean exsit = service.isBlackListed(token);
        Assertions.assertFalse(exsit);
    }

    /**
     * 修改密码测试：校验旧密码后把新密码更新入库。
     */
    @Test
    void updatePassword() {
        Long adminId = 1L;
        ChangePasswordDTO dto = new ChangePasswordDTO();
        dto.setOldPassword("654321");
        dto.setNewPassword("123456");
        adminService.changePassword(adminId, dto);
        log.info("修改密码成功，旧密码：{}，新密码：{}", dto.getOldPassword(), dto.getNewPassword());
    }
}
