package com.neuedu.message.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 修改密码 DTO（入参）。
 *
 * <p>暴力登录与修改密码：
 * 暴力登录指攻击者使用脚本，循环大量账号 + 密码尝试撞库破解。
 * 解决方案：Redis 记录登录失败次数，短时间内多次失败 -> 锁定，禁止登录一段时间。
 * 核心规则可按账号或按 IP 限制：
 * <ul>
 *     <li>按账号：限制登录次数/时间，超过则锁定账号</li>
 *     <li>按 IP（防止脚本批量扫账号）：限制登录次数/时间，超过则锁定 IP</li>
 * </ul>
 */
@Data
@Schema(description = "修改密码DTO")
public class ChangePasswordDTO {

    /** 原密码（明文，用于和库里的哈希比对） */
    @NotBlank(message = "旧密码不能为空")
    @Schema(description = "旧密码", example = "oldPassword123")
    private String oldPassword;

    /** 新密码，长度 6~20 位 */
    @NotBlank(message = "新密码不能为空")
    @Size(min = 6, max = 20, message = "新密码长度必须在6到20个字符之间")
    @Schema(description = "新密码", example = "newPassword123")
    private String newPassword;
}
