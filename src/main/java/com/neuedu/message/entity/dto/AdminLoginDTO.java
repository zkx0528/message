package com.neuedu.message.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 管理员登录 DTO（入参）。
 */
@Data
@Schema(description = "管理员登录DTO")
public class AdminLoginDTO {

    /** 登录用户名 */
    @Schema(description = "用户名", example = "admin")
    @NotBlank(message = "用户名不能为空")
    private String username;

    /** 登录密码（明文传输，HTTPS 保护；入库为哈希） */
    @Schema(description = "密码", example = "123456")
    @NotBlank(message = "密码不能为空")
    private String password;

    /** 绑定手机号，正则校验 11 位 */
    @NotBlank(message = "手机号不能为空")
    // 正则表达式校验手机号格式，要求以1开头，第二位是3-9之间的数字，后面跟随9位数字，总共11位
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    /** 短信验证码（与 SmsCodeService 存入 Redis 的 6 位码比对） */
    @NotBlank(message = "短信验证码不能为空")
    private String smsCode;
}
