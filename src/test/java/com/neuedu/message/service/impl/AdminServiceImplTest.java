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

    @Test
    void logout() {
        //1. 模拟登录，生成token（admin=1）
        String token = jwtUtil.generateToken(1L);
        log.info("生成token：{}", token);
        // 2. 调用logout,将token加入黑名单
        adminService.logout(token);
        // 3.校验:判断token是否在黑名单中
        boolean isBlackListed = service.isBlackListed(token);
        log.info("token是否在黑名单中：{}", isBlackListed);
        // 4.断言测试
        Assertions.assertTrue(isBlackListed);
        // 5.查看剩余时间
        Long remainingTime = jwtUtil.getRemainingExpriseSeconds(token);
        log.info("token剩余秒数：{}", remainingTime);
    }

    @Test
    void logoutWithExperiedToken() {
        String token = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxIiwiaWF0IjoxNzk0Mjk4MDQ2LCJleHAiOjE3OTQyOTk4NDZ9.pJLdqc2JjDaNbcaS0tdCtEAB54lErO5oki4CaUAIhPo";
        adminService.logout(token);
        boolean exsit = service.isBlackListed(token);
        Assertions.assertFalse(exsit);
    }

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