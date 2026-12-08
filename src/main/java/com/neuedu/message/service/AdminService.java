package com.neuedu.message.service;

import com.neuedu.message.entity.dto.AdminLoginDTO;
import com.neuedu.message.entity.dto.ChangePasswordDTO;
import com.neuedu.message.entity.vo.AdminLoginVO;

/**
 * 管理员服务层接口：登录、登出、修改密码。
 */
public interface AdminService {
    /**
     * 管理员登录，校验通过后签发 JWT。
     *
     * @param dto 登录参数（用户名、密码、手机号、短信验证码）
     * @param ip  客户端 IP，用于日志记录
     * @return 登录成功后的用户名与 token
     */
    AdminLoginVO login(AdminLoginDTO dto, String ip);

    /**
     * 管理员注销（登出）。
     * 将当前 token 加入黑名单，使其失效。
     *
     * @param token JWT token 字符串，注意：不含 Bearer 前缀！
     */
    void logout(String token);

    /**
     * 修改密码。
     *
     * @param adminId 当前登录的管理员 ID（从 token 中取出）
     * @param dto     修改密码需要的参数（旧密码、新密码）
     */
    void changePassword(Long adminId, ChangePasswordDTO dto);

}
