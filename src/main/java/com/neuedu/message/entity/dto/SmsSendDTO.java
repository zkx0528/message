package com.neuedu.message.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 发送短信验证码 DTO（入参）。
 */
@Data
@Schema(description = "发送验证码DTO")
public class SmsSendDTO {

    /** 手机号，正则校验：1 开头，第二位 3~9，后跟 9 位数字，共 11 位 */
    @NotBlank(message = "手机号不能为空")
    // 正则表达式校验手机号格式，要求以 1 开头，第二位是 3-9 之间的数字，后面跟随 9 位数字，总共 11 位
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    @Schema(description = "手机号", example = "13800138000")
    private String phone;
}
