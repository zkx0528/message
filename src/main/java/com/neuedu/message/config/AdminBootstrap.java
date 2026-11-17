package com.neuedu.message.config;

import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.neuedu.message.entity.Admin;
import com.neuedu.message.mapper.AdminMapper;
import com.sun.jdi.event.StepEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * AdminBootstrap：管理员初始化器
 * 当Admin表为空时，初始化器才会读取`ADMIN_BOOTSTRAP_USERNAME`和`ADMIN_BOOTSTRAP_PASSWORD`环境变量中的值
 * 并将密码哈希后保存到Admin表中。已有管理员时不会覆盖账号或密码，空表又未配置环境变量时会明确启动失败。
 */
@Component
@RequiredArgsConstructor
// ApplicationRunner接口表示该类是一个运行器，在Spring Boot应用启动时执行run方法
// 用途：在项目启动之后，做初始化数据、预热资源等任务
public class AdminBootstrap implements ApplicationRunner {
    private final AdminMapper adminMapper;
    private final PasswordEncoder passwordEncoder;
    @Value("${admin.bootstrap.username:}")
    private String username;

    @Value("${admin.bootstrap.password:}")
    private String password;
    @Override
    public void run(ApplicationArguments args) throws Exception {
        if(adminMapper.selectCount(null) > 0) {
            return;
        }
        if(StringUtils.isBlank(username) || StringUtils.isBlank(password)) {
            throw new IllegalArgumentException("admin表为空，请配置`ADMIN_BOOTSTRAP_USERNAME`和`ADMIN_BOOTSTRAP_PASSWORD`");
        }
        Admin admin = new Admin();
        admin.setUsername(username.trim());
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setEnabled(1);
        if(adminMapper.insert(admin) != 1) {
            throw new IllegalArgumentException("初始化管理员失败");
        }
    }
}
