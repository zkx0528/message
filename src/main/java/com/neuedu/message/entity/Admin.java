package com.neuedu.message.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 管理员实体，对应数据库 admin 表。
 *
 * <p>关于登录与权限：
 * 1、前端提交 Post 请求到 /admin/login，提交账号 + 密码
 * 2、后端校验密码 -> 生成 Token -> 返回给前端
 * 3、前端把 Token 存到 LocalStorage（浏览器缓存中）
 * 4、后续请求在请求头中带 Token（Authorization: Bearer Token）
 * 5、后端拦截器取出 Token -> 校验 Token -> 获取用户信息 -> 进行权限控制，通过则放行，失败则抛出业务异常
 */
@Data
@Schema(description = "管理员登陆")
public class Admin implements Serializable {

    /** 主键 ID，自增 */
    @Schema(description = "主键ID")
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 登录用户名，唯一 */
    @Schema(description = "用户名")
    private String username;

    /** 密码 BCrypt 哈希值（不可逆，不存明文） */
    @Schema(description = "密码哈希")
    private String passwordHash;

    /** 是否启用：0 禁用，1 启用 */
    @Schema(description = "是否启用: 0禁用 1启用")
    private Integer enabled;

    /** 账号创建时间 */
    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}
