package com.neuedu.message.enums;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;

/**
 * 审核状态枚举类。
 *
 * <p>在项目里直接写 {@code 0}、{@code 1}、{@code 2} 表示待审核、通过、驳回，这叫“魔法数字”，
 * 是《阿里巴巴 Java 开发手册》明确禁止的。企业里的做法是统一放一个枚举类，
 * 所有人只能通过枚举取值，改状态值只改一处。
 */
@Getter
@Schema(description = "留言审核状态枚举")
public enum AuditStatusEnum {
    /** 待审核 */
    WAIT(0, "待审核"),
    /** 审核通过 */
    PASS(1, "通过"),
    /** 审核驳回 */
    REJECT(2, "驳回"),

    /** 短信验证码错误或已过期 */
    SMS_CODE_ERROR(4003, "短息验证码错误或已过期"),
    /** 短信验证码请求过于频繁 */
    SMS_CODE_FREQUENCY(4004, "短息验证码请求过于频繁，请稍后再试");

    /** 状态码（业务标识） */
    private final Integer code;
    /** 状态描述 / 提示消息 */
    private final String message;

    /**
     * 枚举构造方法。
     *
     * @param code    状态码
     * @param message 状态描述
     */
    AuditStatusEnum(Integer code, String message) {
        this.code = code;
        this.message = message;
    }
}
