package com.neuedu.message.config;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.validator.HibernateValidator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Spring Validation 配置类，用于配置全局的验证规则。
 */
@Slf4j
@Configuration
public class ValidationConfiguration {

    public ValidationConfiguration() {
        log.debug("创建配置类：ValodationConfiguration");
    }

    /**
     * 注册全局校验器 Bean。
     *
     * @return 开启快速失败模式的 Validator
     */
    @Bean
    public Validator validator() {
        return Validation.byProvider(HibernateValidator.class)
                .configure()           // 开始配置 Validator
                .failFast(true)        // 快速失败：发现第一个校验错误即停止后续检查，直接返回
                .buildValidatorFactory()
                .getValidator();
    }
}
