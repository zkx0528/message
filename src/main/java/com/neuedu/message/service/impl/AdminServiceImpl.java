package com.neuedu.message.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.neuedu.message.entity.Admin;
import com.neuedu.message.entity.dto.AdminLoginDTO;
import com.neuedu.message.entity.dto.ChangePasswordDTO;
import com.neuedu.message.entity.vo.AdminLoginVO;
import com.neuedu.message.mapper.AdminMapper;
import com.neuedu.message.service.AdminService;
import com.neuedu.message.service.SmsCodeService;
import com.neuedu.message.service.TokenBlackListService;
import com.neuedu.message.service.ex.BusinessException;
import com.neuedu.message.util.JwtUtil;
import com.sun.source.tree.YieldTree;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/**
 * 管理员服务实现类。
 *
 * <p>登录流程：查锁定状态 → 校验短信验证码 → 校验账号/启用状态/密码 →
 * 失败计数达阈值则上锁 → 成功清除计数并签发 JWT。
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class AdminServiceImpl implements AdminService {
    private final AdminMapper adminMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwUtil;
    private final TokenBlackListService tokenBlackListService;

    private final RedisTemplate<String, Object> redisTemplate;
    private final SmsCodeService smsCodeService;
    // 定义 redis 的 key 前缀，用于存储登录失败的次数
    private static final String  LOGIN_FAIL_PREFIX = "login:fail:";
    // 定义 redis 的 key 前缀，用于存储登录锁定状态
    private static final String  LOGIN_LOCK_MAX_PREFIX = "login:lock:";
    // 定义登录失败的最大次数
    private static final int MAX_FAIL_ATTEMPTS = 5;
    // 定义登录失败的锁定时间（秒）
    private static final Long LOCK_SECONDS = 300L; // 5分钟
    // 定义登录失败的统计时间窗口（秒）
    private static final Long FAIL_WINDOW_SECONDS = 300L; // 5分钟

    /**
     * 使用 redis 实现防止暴力登录。
     * 业务规则：
     * 1、用户登录失败次数达到 5 次，锁定 5 分钟
     * 2、用户登录成功，登录失败次数清零
     *
     * @param dto 登录参数
     * @param ip  客户端 IP
     * @return 登录成功后的用户名与 token
     */
    @Override
    public AdminLoginVO login(AdminLoginDTO dto, String ip) {

        String username = dto.getUsername();
        String lockKey = LOGIN_LOCK_MAX_PREFIX + username; // 根据前缀+用户名拼接锁定 key
        Boolean locked = redisTemplate.hasKey(lockKey); // 判断 redis 中是否存在该 key
        if(Boolean.TRUE.equals(locked)) { // 如果 key 存在，表示账号已锁定
            Long ttl = redisTemplate.getExpire(lockKey, TimeUnit.SECONDS);
            throw new BusinessException("账号已锁定，请"+ttl+"秒后重试");
        }
        // ============= 新增：校验短信验证码 ==================
        boolean codeOK = smsCodeService.verifyCode(dto.getPhone(), dto.getSmsCode());
        if (!codeOK) {
            // 验证码错误，也算登陆失败，失败次数+1
            String failKey = LOGIN_FAIL_PREFIX + username;
            Long count = redisTemplate.opsForValue().increment(failKey);
            if(count == 1) {
                redisTemplate.expire(failKey, FAIL_WINDOW_SECONDS, TimeUnit.SECONDS);
            }
            if(count >= 5) {
                // 超过 5 次，上锁
                redisTemplate.opsForValue().set(lockKey, "1", LOCK_SECONDS, TimeUnit.SECONDS);
            }
            throw new BusinessException("短信验证码错误");
        }

        // =============== 校验账号密码 ====================
        Admin admin = adminMapper.selectOne(Wrappers.<Admin>lambdaQuery().eq(Admin::getUsername, dto.getUsername()));
        // 判断用户是否为 null、当前用户是否被禁用、密码是否匹配
        if(admin == null || !Integer.valueOf(1).equals(admin.getEnabled()) || !passwordEncoder.matches(dto.getPassword(), admin.getPasswordHash())) {
            // ======= 登陆失败，增加失败次数，达到阈值则锁定 =======
            String failKey = LOGIN_FAIL_PREFIX + username;
            // 获取失败次数
            Long count = redisTemplate.opsForValue().increment(failKey);
            // 如果失败次数为 1，表示这是第一次失败，需要设置过期时间（TTL 只设一次，后续失败不续期）
            if(count != null && count == 1) {
                redisTemplate.expire(failKey, FAIL_WINDOW_SECONDS, TimeUnit.SECONDS);
            }
            // 如果失败次数达到阈值，则锁定账号，同时删除失败次数记录
            // 注意：这里必须是 && 且用 >=，写成 || 会因为 increment 永远返回非 null 而每次都成立，导致第一次失败就锁定
            if(count != null && count >= MAX_FAIL_ATTEMPTS) {
                // 锁定账号，设置锁定时间
                redisTemplate.opsForValue().set(lockKey,"1",LOCK_SECONDS, TimeUnit.SECONDS);
                // 删除失败次数记录
                redisTemplate.delete(failKey);
                log.warn("账号：【{}】连续失败{}次，已锁定{}秒", username, count, LOCK_SECONDS);
                throw new BusinessException("密码错误次数过多，账号已锁定" + LOCK_SECONDS + "秒");
            }
            // 登陆失败，计算剩余可尝试次数
            int remaining = MAX_FAIL_ATTEMPTS - (count != null ? count.intValue() : 0);
            throw new BusinessException("账号或密码错误,剩余尝试次数：" + remaining);
        }
        // ======= 登陆成功，清除失败次数记录 =======
        redisTemplate.delete(LOGIN_FAIL_PREFIX + username);
        AdminLoginVO vo = new AdminLoginVO();
        vo.setToken(jwUtil.generateToken(admin.getId()));
        vo.setUsername(admin.getUsername());
        log.info("登陆成功，admin={}，用户名：{}, ip:{}", admin.getId(),admin.getUsername(), ip);
        return vo;
    }

    /**
     * 管理员登出：取 token 剩余有效期，加入黑名单。
     *
     * @param token JWT token 字符串，注意：不含 Bearer 前缀！
     */
    @Override
    public void logout(String token) {
        // 获取 token 剩余有效期
        Long remainingTime = jwUtil.getRemainingExpriseSeconds(token);

        // 加入黑名单
        tokenBlackListService.blackList(token, remainingTime);
        log.info("登出成功，token已加入黑名单");
    }

    /**
     * 修改密码：先校验旧密码，再把新密码 BCrypt 哈希后更新入库。
     *
     * @param adminId 当前登录的管理员 ID
     * @param dto     旧密码 + 新密码
     */
    @Override
    public void changePassword(Long adminId, ChangePasswordDTO dto) {
        // 1.根据 adminId 查询用户是否存在
        Admin admin = adminMapper.selectById(adminId);
        if(admin == null) {
            throw new BusinessException("管理员不存在");
        }
        if(!passwordEncoder.matches(dto.getOldPassword(), admin.getPasswordHash())) {
            throw new BusinessException("旧密码错误");
        }
        Admin update = new Admin();
        update.setId(adminId);
        update.setPasswordHash(passwordEncoder.encode(dto.getNewPassword()));
        int rows = adminMapper.updateById(update);
        if(rows != 1) {
            throw new BusinessException("修改密码失败");
        }
        log.info("管理员【{}】修改密码成功", admin.getUsername());
    }
}
