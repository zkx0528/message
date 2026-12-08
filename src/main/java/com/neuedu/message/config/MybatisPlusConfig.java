package com.neuedu.message.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis-Plus 配置类。
 *
 * <p>注册分页拦截器：配置后才能在 Mapper 中使用 {@code Page} 分页查询，
 * 并自动生成 {@code LIMIT} 分页 SQL。
 */
@Slf4j
@Configuration
public class MybatisPlusConfig {

    public MybatisPlusConfig() {
        log.info("创建配置类：MybatisPlusConfig");
    }

    /**
     * 构建 MyBatis-Plus 拦截器链，加入 MySQL 分页内置拦截器。
     *
     * @return 配置好分页插件的拦截器
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        // 添加分页内置拦截器，指定数据库类型为 MySQL
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        return interceptor;
    }
}
