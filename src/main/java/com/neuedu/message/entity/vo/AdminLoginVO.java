package com.neuedu.message.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 登录成功后返回的 VO（出参）。
 */
@Data
@Schema(description = "管理员登录返回VO")
public class AdminLoginVO {

    /** 登录用户名 */
    @Schema(description = "用户名")
    private String username;

    /** 后端签发的 JWT 令牌，后续请求放在 Authorization 请求头中 */
    @Schema(description = "JWT令牌")
    private String token;
}
