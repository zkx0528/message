SET NAMES utf8mb4;

-- 演示数据：让前端首页一进来就有内容可看（生产不要这个文件）
-- status=1 表示审核通过，游客列表 /message/list/pass 才会显示
INSERT INTO `message` (`nickname`, `email`, `content`, `status`, `audit_time`, `deleted`) VALUES
             ('验收同学', 'test@example.com', 'Docker 部署成功，这是一条审核通过的留言。', 1, NOW(), 0),
             ('李同学',   'li@example.com',   '这条还在待审核队列里，用于测试管理员审核流程。', 0, NULL, 0),
             ('王同学',   NULL,               '这条是被驳回的，游客列表不应看到它。', 2, NOW(), 0);

SELECT COUNT(*) AS demo_rows FROM `message`;   -- 自检：期望 3