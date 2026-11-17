package com.neuedu.message.config;

import com.neuedu.message.interceptor.TokenInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * web配置：注册JWT拦截器
 * 采用【全拦 + 白名单】策略，逐个列举要拦截的路径。不容易漏
 */
@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {
    private final TokenInterceptor tokenInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(tokenInterceptor)
                // 通配符 /** 表示拦截所有请求
                .addPathPatterns("/**")
                // 白名单：不拦截的路径
                .excludePathPatterns(
                        "/admin/login",
                        // 游客白名单：必须以 "/" 开头，否则永远匹配不上，等于没配
                        "/message/submit",
                        // knife4j文档相关
                        "/admin/sms/send",
                        "/doc.html",
                        "/webjars/**",
                        "/v3/api-docs/**",
                        "/swagger-resources/**",
                        // 异常转发路径，不放心会导致异常信息被覆盖成404
                        "/error"
                );
    }
}
