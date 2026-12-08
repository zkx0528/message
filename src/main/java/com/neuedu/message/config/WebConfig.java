package com.neuedu.message.config;

import com.neuedu.message.interceptor.TokenInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC 配置：注册 JWT 拦截器。
 *
 * <p>采用【全拦 + 白名单】策略，逐个列举要拦截的路径，不容易漏掉受保护接口。
 */
@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {

    private final TokenInterceptor tokenInterceptor;

    /**
     * 注册拦截器并配置拦截/放行路径。
     *
     * @param registry 拦截器注册表
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(tokenInterceptor)
                // 通配符 /** 表示拦截所有请求
                .addPathPatterns("/**")
                // 白名单：不拦截的路径
                .excludePathPatterns(
                        "/admin/login",                 // 管理员登录
                        // 游客白名单：必须以 "/" 开头，否则永远匹配不上，等于没配
                        "/message/submit",              // 游客提交留言
                        "/message/list/pass",           // 游客查看已通过留言（分页）
                        // knife4j 文档相关
                        "/admin/sms/send",
                        "/doc.html",
                        "/webjars/**",
                        "/v3/api-docs/**",
                        "/swagger-resources/**",
                        "/favicon.ico",                 // 浏览器每次新开页面都会请求，不放行会刷"未登录"日志
                        // 异常转发路径，不放行会导致异常信息被覆盖成 404
                        "/actuator/health",
                        "/actuator/health/**",
                        "/error"
                );
    }
}
