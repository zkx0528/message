-- ============================================================================
SET NAMES utf8mb4;

-- MySQL 容器首次启动（数据卷为空）时，官方镜像按文件名顺序自动执行本目录：
--   01-schema.sql → 02-demo-data.sql
-- 执行库 = MYSQL_DATABASE 指定的 msg（entrypoint 已 USE 好）
-- ⚠️ 改了这个文件必须 docker compose down -v && up -d 才会重跑（生产库不能删！
--    生产请手工执行变更语句，或用 Flyway/Liquibase 管理版本）
-- ============================================================================

-- ---------- 管理员表：对应 entity/Admin.java ----------
-- 列名用 snake_case，MyBatis-Plus 的 map-underscore-to-camel-case 自动映射到
-- Java 的 passwordHash / createTime
CREATE TABLE IF NOT EXISTS `admin` (
                                       `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键ID',
                                       `username`      VARCHAR(50)  NOT NULL COMMENT '登录用户名',
    `password_hash` VARCHAR(100) NOT NULL COMMENT 'BCrypt哈希($2a$10$...)，禁止明文',
    `enabled`       TINYINT      NOT NULL DEFAULT 1 COMMENT '是否启用：1启用 0禁用',
    `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_admin_username` (`username`)
    ) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '管理员表';

-- ---------- 留言表：对应 entity/Message.java ----------
-- deleted 列必须存在：@TableLogic 逻辑删除靠它（0未删 1已删）
-- 列长度与 MessageSubmitDTO 的 @Size 校验保持一致（email 50 / content 500）
CREATE TABLE IF NOT EXISTS `message` (
                                         `id`            BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
                                         `nickname`      VARCHAR(50)   NOT NULL COMMENT '昵称',
    `email`         VARCHAR(50)            DEFAULT NULL COMMENT '邮箱(选填)',
    `content`       VARCHAR(500)  NOT NULL COMMENT '留言内容',
    `status`        TINYINT       NOT NULL DEFAULT 0 COMMENT '审核状态:0待审核 1通过 2驳回',
    `reject_reason` VARCHAR(255)           DEFAULT NULL COMMENT '驳回理由',
    `audit_time`    DATETIME               DEFAULT NULL COMMENT '审核时间',
    `create_time`   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `deleted`       TINYINT       NOT NULL DEFAULT 0 COMMENT '逻辑删除:0未删除 1已删除',
    PRIMARY KEY (`id`),
    -- 列表页两条主查询：按状态+未删除过滤、按创建时间排序。缺索引数据一多就慢
    KEY `idx_msg_status_deleted` (`status`, `deleted`),
    KEY `idx_msg_create_time` (`create_time`)
    ) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '留言表';

-- 说明：管理员记录不在这里插入 —— 密码是 BCrypt 随机盐，写死在 SQL 里既不安全也难维护。
-- 由 AdminBootstrap 读取 ADMIN_BOOTSTRAP_USERNAME/PASSWORD 环境变量在应用启动时创建。