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
 * AdminBootstrap：管理员初始化器。
 *
 * <p>当 admin 表为空时，初始化器才会读取 {@code ADMIN_BOOTSTRAP_USERNAME} 和
 * {@code ADMIN_BOOTSTRAP_PASSWORD} 环境变量中的值，并将密码哈希后保存到 admin 表；
 * 已有管理员时不会覆盖账号或密码，空表又未配置环境变量时会明确启动失败。
 */
@Component
@RequiredArgsConstructor
// ApplicationRunner 接口表示该类是一个运行器，在 Spring Boot 应用启动完成后执行 run 方法
// 用途：在项目启动之后，做初始化数据、预热资源等任务
public class AdminBootstrap implements ApplicationRunner {

    private final AdminMapper adminMapper;
    private final PasswordEncoder passwordEncoder;

    /** 初始管理员用户名，来自配置 admin.bootstrap.username，默认取环境变量 */
    @Value("${admin.bootstrap.username:}")
    private String username;

    /** 初始管理员明文密码，来自配置 admin.bootstrap.password，只在首次建号时使用 */
    @Value("${admin.bootstrap.password:}")
    private String password;

    /**
     * 启动后执行：判断 admin 表是否为空，为空则创建初始管理员。
     *
     * @param args 应用启动参数（本类未使用）
     */
    @Override
    public void run(ApplicationArguments args) throws Exception {
        // 已有管理员：直接返回，不覆盖现有账号密码
        if (adminMapper.selectCount(null) > 0) {
            return;
        }
        // 空表但未配置用户名/密码：明确报错，避免建出空密码账号
        if (StringUtils.isBlank(username) || StringUtils.isBlank(password)) {
            throw new IllegalArgumentException("admin表为空，请配置`ADMIN_BOOTSTRAP_USERNAME`和`ADMIN_BOOTSTRAP_PASSWORD`");
        }
        Admin admin = new Admin();
        admin.setUsername(username.trim());
        // 密码使用 BCrypt 哈希后入库，不存明文
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setEnabled(1);
        if (adminMapper.insert(admin) != 1) {
            throw new IllegalArgumentException("初始化管理员失败");
        }
    }
}
