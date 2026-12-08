package com.neuedu.message.config;


import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Knife4j / OpenAPI（Swagger3）接口文档配置类。
 *
 * <p>配置文档标题、版本、联系人，以及全局 JWT 鉴权方案：
 * 前端在文档的 Authorize 弹窗中填入登录返回的 token 后，调试受保护接口时会自动带上 Authorization 请求头。
 */
@Configuration
public class Knife4jConfig {

    /**
     * 注册 OpenAPI 文档对象。
     *
     * @return 包含全局鉴权方案与基础信息的 OpenAPI 配置
     */
    @Bean
    public OpenAPI customOpenAPI() {
        // 鉴权方案名称，必须与 Controller 上 @SecurityRequirement 的 name 保持一致
        String schemeName = "BearerAuth";
        return new OpenAPI()
                // 全局添加安全认证：所有接口默认带上这个认证方案
                .addSecurityItem(new SecurityRequirement().addList(schemeName))
                .components(new Components()
                        .addSecuritySchemes(schemeName,
                                new SecurityScheme()
                                        .name(schemeName)
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                                        .description("这里只填登录接口返回的 token 本身，不要自己加 Bearer 前缀——type=HTTP+scheme=bearer 时 Swagger 会自动帮你拼成 Authorization: Bearer <token>，手写会变成 Bearer Bearer xxx"))
                )
                // 文档基础信息
                .info(new Info()
                        .title("留言审核系统-接口文档")       // 标题
                        .version("v1.0")                    // 版本
                        .description("企业开发规范演示示例：留言审核系统") // 介绍
                        .contact(new Contact().name("Neuedu"))); // 作者、联系人
    }
}
