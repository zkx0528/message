package com.neuedu.message;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 留言审核系统 —— Spring Boot 启动类（项目入口）。
 *
 * <p>职责：
 * <ul>
 *     <li>{@link SpringBootApplication}：开启 Spring Boot 自动配置、组件扫描（扫描当前包及子包）。</li>
 *     <li>{@link MapperScan}：扫描指定包下的 MyBatis-Plus Mapper 接口，
 *         为每个 Mapper 生成代理 Bean 并注册到 Spring 容器，Service 中即可直接 @Autowired 注入。</li>
 * </ul>
 *
 * <p>启动流程：运行 main 方法 → 创建 Spring 容器 → 自动装配数据源/Redis/拦截器等 → 启动内嵌 Tomcat 监听 8080。
 */
@MapperScan("com.neuedu.message.mapper")
@SpringBootApplication
public class MessageApplication {

    /**
     * Java 程序入口方法。
     *
     * @param args 命令行启动参数（可在运行配置中传入，例如 --server.port=8081 覆盖端口）
     */
    public static void main(String[] args) {
        // 启动 Spring 应用上下文，参数为启动类本身和命令行参数
        SpringApplication.run(MessageApplication.class, args);
    }


}
