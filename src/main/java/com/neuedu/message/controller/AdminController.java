package com.neuedu.message.controller;

import com.neuedu.message.common.Result;
import com.neuedu.message.entity.dto.AdminLoginDTO;
import com.neuedu.message.entity.dto.ChangePasswordDTO;
import com.neuedu.message.entity.dto.SmsSendDTO;
import com.neuedu.message.entity.vo.AdminLoginVO;
import com.neuedu.message.service.AdminService;
import com.neuedu.message.service.SmsCodeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.hibernate.validator.constraints.ScriptAssert;
import org.springframework.web.bind.annotation.*;

/**
 * 管理员控制器：登录、发送短信验证码、登出、修改密码。
 *
 * <p>请求路径前缀 {@code /admin}；登录与发送验证码在拦截器白名单中，无需携带 token。
 */
@RestController
@RequestMapping("/admin")
@Tag(name = "01:管理员登陆接口", description = "管理员登陆，获取JWT令牌")
// 名称必须与 Knife4jConfig 里注册的 schemeName 完全一致，否则文档上的小锁/Authorize 对不上
//@SecurityRequirement(name = "BearerAuth")
@RequiredArgsConstructor
public class AdminController {
    private final AdminService adminService;
    /** 请求头中 token 的前缀，固定为 "Bearer "（注意末尾有一个空格） */
    private final String TOKEN_PREFIX = "Bearer ";
    private final SmsCodeService smsCodeService;

    /**
     * 发送短信验证码（无需登录）。
     * 后端生成 6 位验证码存入 Redis，真实环境由短信服务商下发，当前为模拟发送。
     *
     * @param dto 包含手机号的请求体
     * @return 空数据的成功响应
     */
    @PostMapping("/sms/send")
    @Operation(summary = "发送短信验证码", description = "发送短信验证码，前端传入手机号，后端生成6位数字验证码，存入redis中，调用短信服务商发送短信(当前项目中使用模拟数据)")
    @SecurityRequirements // 发送验证码接口无需鉴权
    public Result<Void> sendSmsCode(@Valid @RequestBody SmsSendDTO dto) {
        smsCodeService.sendCode(dto.getPhone());
        return Result.success();
    }

    /**
     * 管理员登录（无需登录）。
     * 校验短信验证码 + 账号密码，通过后签发 JWT 返回。
     *
     * @param dto     登录参数：用户名、密码、手机号、短信验证码
     * @param request 当前 HTTP 请求，用于取客户端 IP 做日志/限流记录
     * @return 包含用户名和 token 的登录结果
     */
    @PostMapping("/login")
    @Operation(summary = "管理员登录", description = "管理员登录，登录成功后返回token，后续请求放在请求头中，token格式为Bearer token")
    @SecurityRequirements // 登陆接口无需鉴权
    public Result<AdminLoginVO> login(@Valid @RequestBody AdminLoginDTO dto, HttpServletRequest request) {
        String ip = request.getRemoteAddr();
        return Result.success(adminService.login(dto, ip));
    }

    /**
     * 登录流程：
     * 前端发送登录请求 -> 检查 redis 是否有 `lock:{username}` key
     * 有锁 -> 直接拒绝，返回剩余锁定秒数
     * 无锁 ->
     *      校验短信验证码
     *          验证码错误 -> 计入失败次数，次数满 5 次，上锁
     *      校验用户名密码
     *      失败 -> fail:{username} 计数+1
     *          计数 < 5 -> 返回还可以尝试多少次
     *          计数 >= 5 -> 设置 lock:{username}，锁定 300 秒，清除失败计数
     *      成功 -> 删除 fail:{username} 计数
     *          生成 token 返回给前端
     *
     * <p>新增：登录时增加短信验证码。
     * 1、登录分为两步：
     * 前端调用接口 -> 传入手机号，后端生成 6 位数字验证码，存入 redis，调用短信服务商发送短信（当前为模拟数据）
     * 2、登录接口：账号 + 密码 + 手机号 + 验证码 4 项全部校验通过后才下发 JWT token；
     * 验证码存在 redis 中，设置 5 分钟过期，一个手机号限流，防止狂刷短信。
     *
     * <p>Redis key 设计：
     * <ul>
     *     <li>{@code sms:code:phone:13800138000}：验证码，TTL=300 秒</li>
     *     <li>{@code sms:send:limit:13800138000}：发送限流 key，TTL=60 秒（一分钟内只能发一次）</li>
     * </ul>
     *
     * @param request 当前 HTTP 请求
     */
    @PostMapping("/logout")
    @Operation(summary = "管理员登出", description = "管理员注销登陆，将当前token加入黑名单，使其失效")
    public Result<Void> logout(HttpServletRequest request) {
        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith(TOKEN_PREFIX)) {
            token = token.substring(TOKEN_PREFIX.length()); // 去掉 "Bearer " 前缀
            adminService.logout(token);
        }
        return Result.success();
    }

    /**
     * 修改密码（需登录）。
     *
     * @param request 当前请求，拦截器已把 adminId 放入请求属性
     * @param dto     旧密码 + 新密码
     * @return 空数据的成功响应
     */
    @PutMapping("/password")
    @Operation(summary = "修改密码", description = "管理员修改密码，需提供旧密码和新密码")
    public Result<Void> changePassword(HttpServletRequest request, @Valid @RequestBody ChangePasswordDTO dto) {
        Long adminId = (Long) request.getAttribute("adminId");
        adminService.changePassword(adminId, dto);
        return Result.success();
    }
}
