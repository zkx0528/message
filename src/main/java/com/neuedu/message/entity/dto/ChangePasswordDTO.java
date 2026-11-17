package com.neuedu.message.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 暴力登录与修改密码
 * 暴力登录：攻击者使用脚本，循环大量账号+密码，尝试撞库破解。
 * 解决方案：
 *      Redis记录登录失败次数，短时间内多次失败->锁定，禁止登录一段时间
 *      核心规则：可以自定
 * 1. 按账号
 * 限制登录次数，超过次数锁定账号
 * 限制登录时间，超过时间锁定账号
 * 2. 按IP(防止脚本批量扫账号)
 * 限制登录次数，超过次数锁定IP
 * 限制登录时间，超过时间锁定IP
 */
@Data
@Schema(description = "修改密码DTO")
public class ChangePasswordDTO {
    @NotBlank(message = "旧密码不能为空")
    @Schema(description = "旧密码", example = "oldPassword123")
    private String oldPassword;

    @NotBlank(message = "新密码不能为空")
    @Size(min = 6, max = 20, message = "新密码长度必须在6到20个字符之间")
    @Schema(description = "新密码", example = "newPassword123")
    private String newPassword;
}
