package com.neuedu.message.service;

import com.neuedu.message.entity.dto.AdminLoginDTO;
import com.neuedu.message.entity.dto.ChangePasswordDTO;
import com.neuedu.message.entity.vo.AdminLoginVO;

public interface AdminService {
    /**
     * 管理员登录，校验通过后签发JWT
     */
    AdminLoginVO login(AdminLoginDTO dto, String ip);

    /**
     * 管理员注销（登出）
     * 将当前token加入黑名单，使其失效
     * @param token JWT token字符串 注意：不含Bearer前缀！
     */
    void logout(String token);

    /**
     * 修改密码
     * @param adminId 当前登陆的管理员ID（从token中取出）
     * @param dto 修改密码需要的参数
     */
    void changePassword(Long adminId, ChangePasswordDTO dto);

}
