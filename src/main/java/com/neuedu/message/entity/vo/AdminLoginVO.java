package com.neuedu.message.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 登录成功后返回的VO
 */
@Data
@Schema(description = "管理员登录返回VO")
public class AdminLoginVO {
    @Schema(description = "用户名")
    private String username;

    @Schema(description = "JWT令牌")
    private String token;
}
