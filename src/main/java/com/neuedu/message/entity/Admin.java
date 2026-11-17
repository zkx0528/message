package com.neuedu.message.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 关于登录与权限
 * 1、前端提交Post请求到 /admin/login 提交账号+密码
 * 2、后端校验密码 ->生成Token ->返回给前端
 * 3、前端把Token存到LocalStorage(浏览器缓存中)
 * 4、后期请求在请求头中带Token(Authorization: Bearer Token)
 * 5、后端拦截器取出Token ->校验Token ->获取用户信息 ->进行权限控制 通过则放行，失败则抛出业务异常
 */

@Data
@Schema(description = "管理员登陆")
public class Admin implements Serializable {
    @Schema(description = "主键ID")
    @TableId(type = IdType.AUTO)
    private Long id;
    @Schema(description = "用户名")
    private String username;
    @Schema(description = "密码哈希")
    private String passwordHash;
    @Schema(description = "是否启用: 0禁用 1启用")
    private Integer enabled;
    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}
