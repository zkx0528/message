package com.neuedu.message.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 发送验证码DTO
 */
@Data
@Schema(description = "发送验证码DTO")
public class SmsSendDTO {
    @NotBlank(message = "手机号不能为空")
    // 正则表达式校验手机号格式，要求以1开头，第二位是3-9之间的数字，后面跟随9位数字，总共11位
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    @Schema(description = "手机号", example = "13800138000")
    private String phone;
}
