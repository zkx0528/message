package com.neuedu.message;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Spring Boot 上下文加载测试：验证应用能否正常启动、容器能否装配。
 */
@SpringBootTest
class MessageApplicationTests {

    /**
     * 上下文加载用例：方法体为空，只要 Spring 容器启动不抛异常即通过。
     */
    @Test
    void contextLoads() {
    }

}
