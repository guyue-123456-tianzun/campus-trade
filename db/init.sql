-- =====================================================================
-- 校园二手交易管理系统 · init.sql
-- ---------------------------------------------------------------------
-- 依据：数据库实训 PPT（核心 8 张表 + chat_session 辅助表）；9 张表 + 索引 + 演示数据 + 自检 SQL
-- 用法：mysql -uroot -p --default-character-set=utf8mb4 < db/init.sql
--      或 scripts/reset-demo
-- 注意：
--   1. 本脚本会 DROP 并重建 campus_trade 的 9 张表；仅用于开发 / 演示环境。
--   2. 演示账号密码统一为 123456（user.password_hash 为真实 BCrypt 哈希，已校验）。
--   3. 所有演示用户、手机号均为虚构数据。
--   4. 表数：user, category, item, favorite, orders, refund, review,
--            chat_session, chat_message = 9
-- =====================================================================

SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS `campus_trade`
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;
USE `campus_trade`;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS `chat_message`;
DROP TABLE IF EXISTS `chat_session`;
DROP TABLE IF EXISTS `review`;
DROP TABLE IF EXISTS `refund`;
DROP TABLE IF EXISTS `orders`;
DROP TABLE IF EXISTS `favorite`;
DROP TABLE IF EXISTS `item`;
DROP TABLE IF EXISTS `category`;
DROP TABLE IF EXISTS `user`;
SET FOREIGN_KEY_CHECKS = 1;

-- =====================================================================
-- 一、DDL（9 张表）
-- =====================================================================

-- 1. user
CREATE TABLE `user` (
    `id`            BIGINT       NOT NULL AUTO_INCREMENT,
    `student_no`    VARCHAR(20)  NOT NULL COMMENT '学号 / 登录账号',
    `password_hash` VARCHAR(100) NOT NULL COMMENT 'BCrypt 哈希',
    `nickname`      VARCHAR(30)  NOT NULL DEFAULT '' COMMENT '昵称',
    `phone`         VARCHAR(20)  DEFAULT NULL COMMENT '手机号（演示为虚构）',
    `cert_status`   TINYINT      NOT NULL DEFAULT 0 COMMENT '0 未认证 / 1 审核中 / 2 已认证 / 3 驳回',
    `role`          TINYINT      NOT NULL DEFAULT 0 COMMENT '0 学生 / 1 管理员',
    `status`        TINYINT      NOT NULL DEFAULT 0 COMMENT '0 正常 / 1 禁用 / 2 限制发布',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_student_no` (`student_no`),
    KEY `idx_status` (`status`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户';

-- 5. category（两级）
CREATE TABLE `category` (
    `id`         BIGINT      NOT NULL AUTO_INCREMENT,
    `parent_id`  BIGINT      NOT NULL DEFAULT 0 COMMENT '0 表示一级分类',
    `name`       VARCHAR(30) NOT NULL,
    `sort`       INT         NOT NULL DEFAULT 0,
    `status`     TINYINT     NOT NULL DEFAULT 1 COMMENT '1 启用 / 0 停用',
    PRIMARY KEY (`id`),
    KEY `idx_parent` (`parent_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '商品分类';

-- 6. item
CREATE TABLE `item` (
    `id`               BIGINT        NOT NULL AUTO_INCREMENT,
    `seller_id`        BIGINT        NOT NULL,
    `category_id`      BIGINT        NOT NULL,
    `title`            VARCHAR(60)   NOT NULL,
    `description`      TEXT          DEFAULT NULL,
    `price`            DECIMAL(10,2) NOT NULL,
    `original_price`   DECIMAL(10,2) DEFAULT NULL,
    `item_condition`   TINYINT       NOT NULL DEFAULT 9 COMMENT '成色 1-10（10 全新）；避开保留字 condition',
    `status`           TINYINT       NOT NULL DEFAULT 0 COMMENT '0 待审核 / 1 在售 / 2 已锁定 / 3 已售出 / 4 已下架 / 5 审核驳回 / 6 已删除',
    `version`          INT           NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_status_cat` (`status`, `category_id`),
    KEY `idx_seller` (`seller_id`, `status`),
    KEY `idx_price` (`price`),
    FULLTEXT KEY `idx_ft` (`title`, `description`) WITH PARSER ngram
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '商品主表';

-- 8. favorite
CREATE TABLE `favorite` (
    `id`         BIGINT   NOT NULL AUTO_INCREMENT,
    `user_id`    BIGINT   NOT NULL,
    `item_id`    BIGINT   NOT NULL,
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_item` (`user_id`, `item_id`),
    KEY `idx_item` (`item_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '收藏';

-- 9. orders
CREATE TABLE `orders` (
    `id`            BIGINT        NOT NULL AUTO_INCREMENT,
    `order_no`      VARCHAR(32)   NOT NULL COMMENT 'yyyyMMddHHmmss + 买家ID后4位 + 4位随机 = 22 位',
    `item_id`       BIGINT        NOT NULL,
    `buyer_id`      BIGINT        NOT NULL,
    `seller_id`     BIGINT        NOT NULL,
    `amount`        DECIMAL(10,2) NOT NULL,
    `status`        TINYINT       NOT NULL DEFAULT 10 COMMENT '10 待付款 / 20 待交付 / 30 待确认 / 40 已完成 / 60 退款中 / 70 仲裁中 / 80 已退款 / 90 已取消',
    `pickup_code`   VARCHAR(10)   DEFAULT NULL COMMENT '6 位取货码（仅卖家详情可见）',
    `active_flag`   TINYINT       DEFAULT NULL COMMENT '1 进行中 / NULL 已结束（配合 uk_item_active 防同商品双活单）',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_order_no` (`order_no`),
    UNIQUE KEY `uk_item_active` (`item_id`, `active_flag`),
    KEY `idx_buyer` (`buyer_id`, `status`),
    KEY `idx_seller` (`seller_id`, `status`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '订单主表';

-- 11. refund
CREATE TABLE `refund` (
    `id`            BIGINT        NOT NULL AUTO_INCREMENT,
    `order_id`      BIGINT        NOT NULL,
    `applicant_id`  BIGINT        NOT NULL,
    `from_status`   TINYINT       NOT NULL COMMENT '申请前订单状态 20 / 30（仲裁支持卖家时回到此状态）',
    `reason`        VARCHAR(200)  NOT NULL,
    `status`        TINYINT       NOT NULL DEFAULT 0 COMMENT '0 待处理 / 1 已同意 / 2 已拒绝 / 3 仲裁退款 / 4 仲裁驳回',
    `handler_id`    BIGINT        DEFAULT NULL,
    `active_flag`   TINYINT       DEFAULT NULL COMMENT '1 处理中 / NULL 已结束（同单仅一个进行中退款）',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_refund_active` (`order_id`, `active_flag`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '退款 / 仲裁单';

-- 12. review
CREATE TABLE `review` (
    `id`           BIGINT       NOT NULL AUTO_INCREMENT,
    `order_id`     BIGINT       NOT NULL,
    `from_user_id` BIGINT       NOT NULL,
    `to_user_id`   BIGINT       NOT NULL,
    `score`        TINYINT      NOT NULL COMMENT '1-5 星',
    `tags`         JSON         DEFAULT NULL,
    `content`      VARCHAR(500) DEFAULT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_order_from` (`order_id`, `from_user_id`),
    KEY `idx_to_user` (`to_user_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '双向评价';

-- 14. chat_session（约定 user_a < user_b；item_id 不可空，默认 0）
CREATE TABLE `chat_session` (
    `id`         BIGINT       NOT NULL AUTO_INCREMENT,
    `user_a`     BIGINT       NOT NULL,
    `user_b`     BIGINT       NOT NULL,
    `item_id`    BIGINT       NOT NULL DEFAULT 0,
    `last_msg`   VARCHAR(200) DEFAULT NULL,
    `last_time`  DATETIME     DEFAULT NULL,
    `unread_a`   INT          NOT NULL DEFAULT 0 COMMENT 'user_a 的未读数',
    `unread_b`   INT          NOT NULL DEFAULT 0 COMMENT 'user_b 的未读数',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_users_item` (`user_a`, `user_b`, `item_id`),
    KEY `idx_b` (`user_b`, `last_time`),
    KEY `idx_a` (`user_a`, `last_time`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '聊天会话';

-- 15. chat_message（status 仅 0 已发送 / 2 已读）
CREATE TABLE `chat_message` (
    `id`            BIGINT        NOT NULL AUTO_INCREMENT,
    `session_id`    BIGINT        NOT NULL,
    `from_user`     BIGINT        NOT NULL,
    `to_user`       BIGINT        NOT NULL,
    `type`          TINYINT       NOT NULL DEFAULT 1 COMMENT '1 文本 / 2 图片(占位不实现) / 3 商品卡片 / 4 订单卡片 / 5 系统',
    `content`       VARCHAR(2000) NOT NULL,
    `client_msg_id` VARCHAR(64)   NOT NULL COMMENT '客户端生成，唯一索引做幂等去重',
    `status`        TINYINT       NOT NULL DEFAULT 0 COMMENT '0 已发送 / 2 已读',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_client_msg` (`client_msg_id`),
    KEY `idx_session` (`session_id`, `id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '聊天消息';

-- =====================================================================
-- 二、演示数据
-- =====================================================================

-- ---------- category（6 个一级 + 7 个二级 = 13 条） ----------
INSERT INTO `category` (`id`, `parent_id`, `name`, `sort`, `status`) VALUES
(1, 0, '教材书籍', 1, 1),
(2, 0, '数码电子', 2, 1),
(3, 0, '生活用品', 3, 1),
(4, 0, '运动器材', 4, 1),
(5, 0, '美妆个护', 5, 1),
(6, 0, '其他', 6, 1),
(7, 1, '公共课教材', 1, 1),
(8, 1, '专业教材', 2, 1),
(9, 2, '手机数码', 1, 1),
(10, 2, '电脑外设', 2, 1),
(11, 3, '宿舍日用', 1, 1),
(12, 4, '运动健身', 1, 1),
(13, 5, '个护美妆', 1, 1);

-- ---------- user（6 个；密码统一 123456） ----------
INSERT INTO `user` (`id`, `student_no`, `password_hash`, `nickname`, `phone`, `cert_status`, `role`, `status`) VALUES
(1, 'admin', '$2a$10$OwDVrWcyKOXnFr/ZSNyyueCA9jIeu1h3ES8z1Ei18YiImCtQ5I4B2', '平台管理员', '13800000001', 2, 1, 0),
(2, '2021001', '$2a$10$OwDVrWcyKOXnFr/ZSNyyueCA9jIeu1h3ES8z1Ei18YiImCtQ5I4B2', '陈晓', '13800000002', 2, 0, 0),
(3, '2021002', '$2a$10$OwDVrWcyKOXnFr/ZSNyyueCA9jIeu1h3ES8z1Ei18YiImCtQ5I4B2', '李明', '13800000003', 2, 0, 0),
(4, '2021003', '$2a$10$OwDVrWcyKOXnFr/ZSNyyueCA9jIeu1h3ES8z1Ei18YiImCtQ5I4B2', '王思远', '13800000004', 0, 0, 0),
(5, '2021004', '$2a$10$OwDVrWcyKOXnFr/ZSNyyueCA9jIeu1h3ES8z1Ei18YiImCtQ5I4B2', '赵雪', '13800000005', 2, 0, 0),
(6, '2021005', '$2a$10$OwDVrWcyKOXnFr/ZSNyyueCA9jIeu1h3ES8z1Ei18YiImCtQ5I4B2', '刘洋', '13800000006', 2, 0, 1);

-- ---------- item（37 条：覆盖 status 0/1/2/3/4/5/6 与 off_shelf_source 1/2/3） ----------
INSERT INTO `item` (`id`, `seller_id`, `category_id`, `title`, `description`, `price`, `original_price`, `item_condition`, `status`, `version`) VALUES
-- 已锁定（2）：对应订单 1/2/5
(101, 3, 7,  '高等数学 第七版 上册 同济大学 有笔记不影响看', '大一用过的教材，重点章节有铅笔笔记，无缺页。', 45.00, 58.00, 8, 2, 1),
(102, 2, 10, '罗技 M720 无线鼠标 静音 九成新', '自用一年，按键灵敏，送一节 5 号电池。', 68.00, 129.00, 9, 2, 1),
(105, 3, 7,  '大学物理 上册 马文蔚 第七版', '有少量铅笔划线，不影响阅读。', 30.00, 39.80, 8, 2, 1),
(103, 3, 7,  '线性代数 同济第六版 附习题册', '两本一起出，习题册没写过。', 35.00, 42.00, 9, 3, 1),
(104, 5, 11, '宿舍折叠收纳柜 三层 实木纹', '毕业出，组装简单，六成新。', 88.00, 159.00, 7, 3, 1),
(106, 2, 8,  '计算机组成原理 唐朔飞 第2版 有划线', '期末复习全靠它，重点都标好了。', 26.00, 46.50, 7, 3, 1),
(109, 2, 8,  '数据结构题解与实验指导 C语言版', '考研 408 配套用书。', 22.00, 29.80, 8, 3, 1),
(107, 5, 9,  '小米手环 8 标准版 黑色 几乎全新', '抽奖中的，只拆封配对过一次。', 52.00, 249.00, 9, 1, 1),
(108, 3, 7,  '四六级真题全套 2020-2024 含听力', '真题没做过，答案完整。', 40.00, 65.00, 9, 1, 1),
(110, 2, 7,  '概率论与数理统计 浙大第四版 附答案', '笔记干净，答案册单独装订。', 25.00, 36.00, 8, 1, 0),
(111, 3, 9,  'AirPods 2 代 二手 续航正常 送保护套', '换新了出旧的，两只耳机续航都正常。', 199.00, 999.00, 7, 1, 0),
(112, 5, 11, '宿舍折叠小桌板 可升降 九成新', '床上用，桌腿稳，送笔槽。', 39.00, 79.00, 9, 1, 0),
(113, 2, 12, '李宁跳绳 计数款 几乎没用过', '买来只跳了两次。', 15.00, 39.00, 9, 1, 0),
(114, 3, 10, '机械键盘 87 键 红轴 带灯', '手感很好，键帽无打油，送拔键器。', 120.00, 299.00, 8, 1, 0),
(115, 5, 13, '珂润润浸保湿乳液 剩八成 专柜入手', '日期到 2028 年，介意勿拍。', 45.00, 128.00, 8, 1, 0),
(116, 2, 12, '尤克里里 23 寸 入门 送调音器', '音准正常，配琴袋和调音器。', 110.00, 268.00, 8, 1, 0),
(117, 3, 8,  '计算机网络 谢希仁 第八版', '自用一学期，书角轻微磨损。', 32.00, 49.00, 7, 1, 0),
(118, 5, 6,  '宜家台灯 暖光 可调角度', '搬家出，灯泡完好。', 28.00, 69.00, 8, 1, 0),
(119, 2, 12, '羽毛球拍 双拍 已换新手胶', '适合新手，拍线 22 磅。', 55.00, 139.00, 7, 1, 0),
(120, 3, 9,  'Kindle Paperwhite 4 8G 带保护壳', '屏幕无划痕，电池正常，带原装线。', 380.00, 998.00, 7, 1, 0),
(121, 5, 7,  '考研英语一 黄皮书 全套 含笔记', '2025 版，笔记详细。', 60.00, 120.00, 7, 1, 0),
(122, 2, 10, '显示器支架 单臂 气弹簧', '支持 17-27 寸，承重 7kg。', 85.00, 159.00, 8, 1, 0),
(123, 3, 11, '宿舍收纳箱 三件套 可折叠', '搬家必入，无异味。', 30.00, 59.00, 9, 1, 0),
(124, 5, 8,  '操作系统概念 恐龙书 第九版', '英文版，有少量中文批注。', 48.00, 79.00, 8, 1, 0),
(125, 2, 12, '瑜伽垫 加厚防滑 送绑带', '用过几次，已清洁消毒。', 20.00, 45.00, 9, 1, 0),
(126, 3, 6,  '吉他变调夹 + 拨片套装', '买重了，全新未用。', 9.90, 25.00, 9, 1, 0),
(127, 5, 9,  '小米充电宝 20000mAh 22.5W', '容量足，支持快充，送数据线。', 65.00, 149.00, 8, 1, 0),
(128, 2, 7,  '英语口语话题卡 雅思口语 Part2', '全新未拆。', 18.00, 35.00, 8, 1, 0),
(129, 3, 10, '蓝牙音箱 便携防水 九九新', '音质不错，送 Type-C 充电线。', 79.00, 169.00, 9, 0, 0),
(130, 5, 13, '防晒霜 安耐晒 小金瓶 全新未拆', '专柜购入，有小票。', 118.00, 168.00, 10, 0, 0),
(131, 2, 6,  '蓝牙自拍杆 三脚架 全新', '活动奖品，用不上。', 25.00, 49.00, 10, 0, 0),
(132, 3, 9,  '二手手机 华为 P30 有磕碰', '功能正常，边框有磕碰，无账号锁。', 450.00, 1999.00, 6, 5, 0),
(133, 5, 11, '电煮锅 宿舍小功率', '500W 小功率，不跳闸。', 45.00, 89.00, 8, 4, 0),
(134, 3, 12, '哑铃 5kg 一对', '铸铁包胶，无锈。', 60.00, 120.00, 7, 4, 0),
(135, 2, 8,  '算法导论 第三版 影印版', '内容完整。', 55.00, 128.00, 7, 4, 0),
(136, 5, 11, '加湿器 小型 USB 静音 宿舍可用', 'USB 供电，出雾量可调。', 22.00, 49.00, 8, 4, 0),
(137, 3, 6,  '旧台历 2024 年', '已删除示例。', 5.00, 19.90, 6, 6, 0),
(138, 2, 7,  '高等数学 同济第七版 下册 教材 笔记工整', '大一高数下册教材，重点公式有标注，附课后题答案。', 30.00, 45.00, 9, 1, 0);

-- ---------- favorite ----------
INSERT INTO `favorite` (`user_id`, `item_id`, `created_at`) VALUES
(2, 110, DATE_SUB(NOW(), INTERVAL 2 DAY)),
(2, 112, DATE_SUB(NOW(), INTERVAL 1 DAY)),
(2, 128, DATE_SUB(NOW(), INTERVAL 1 DAY)),
(3, 111, DATE_SUB(NOW(), INTERVAL 3 HOUR)),
(3, 114, DATE_SUB(NOW(), INTERVAL 6 DAY)),
(3, 120, DATE_SUB(NOW(), INTERVAL 3 DAY)),
(5, 121, DATE_SUB(NOW(), INTERVAL 3 DAY)),
(5, 124, DATE_SUB(NOW(), INTERVAL 2 DAY)),
(5, 127, DATE_SUB(NOW(), INTERVAL 1 DAY));

-- ---------- orders（10 单，覆盖 8 种状态：10/20/30/40/60/70/80/90） ----------
INSERT INTO `orders` (`id`, `order_no`, `item_id`, `buyer_id`, `seller_id`, `amount`, `status`, `pickup_code`, `active_flag`) VALUES
-- 1: 10 待付款（买家 陈晓 2 → 卖家 李明 3）
(1, '2026122509153000020137', 101, 2, 3, 45.00, 10, NULL, 1),
(2, '2026122420300000030221', 102, 3, 2, 68.00, 20, NULL, 1),
(3, '2026122109000000050413', 103, 5, 3, 35.00, 30, '483920', 1),
(4, '2026121908300000020688', 104, 2, 5, 88.00, 40, '271946', NULL),
(5, '2026122510000000020531', 105, 2, 3, 30.00, 60, NULL, 1),
(6, '2026122208000000050620', 106, 5, 2, 26.00, 70, '605318', 1),
(7, '2026122407000000030752', 107, 3, 5, 52.00, 80, NULL, NULL),
(8, '2026122400000000020840', 108, 2, 3, 40.00, 90, NULL, NULL),
(9, '2026121812000000030922', 109, 3, 2, 22.00, 40, '930417', NULL),
(10, '2026122318000000031022', 136, 3, 5, 22.00, 80, '318552', NULL);

-- ---------- refund（from_status 记录申请前状态；active_flag：1 处理中 / NULL 已结束 —— 卖家拒绝后进入仲裁，仍保持 1 直到裁决） ----------
INSERT INTO `refund` (`id`, `order_id`, `applicant_id`, `from_status`, `reason`, `status`, `handler_id`, `active_flag`) VALUES
(1, 5, 2, 20, '临时不需要了，卖家还没交货', 0, NULL, 1),
(2, 6, 5, 30, '书内页缺了 10 页，与描述不符', 2, 2, 1),
(3, 7, 3, 20, '约好面交时间卖家一直没来', 1, 5, NULL),
(4, 10, 3, 30, '拿到后发现加湿器不出雾，货不对板', 1, 5, NULL);

-- ---------- review（双向互评） ----------
INSERT INTO `review` (`order_id`, `from_user_id`, `to_user_id`, `score`, `tags`, `content`) VALUES
(4, 2, 5, 5, '["描述一致","人很好"]', '收纳柜保养得很好，还送了一套贴纸，人很好说话！'),
(4, 5, 2, 5, '["爽快","守时"]', '买家很爽快，准时到约定地点。'),
(9, 3, 2, 5, '["书籍干净"]', '书比照片还新，谢谢学长！'),
(9, 2, 3, 4, '["准时"]', '准时到达，交易顺利。');

-- ---------- chat_session（约定 user_a < user_b；item_id NOT NULL DEFAULT 0；未读非 0 用于演示） ----------
INSERT INTO `chat_session` (`id`, `user_a`, `user_b`, `item_id`, `last_msg`, `last_time`, `unread_a`, `unread_b`) VALUES
(1, 2, 3, 110, '同学这本概率论还在吗？', DATE_SUB(NOW(), INTERVAL 10 MINUTE), 0, 1),
(2, 2, 5, 104, '好的，明天下午三点一食堂门口见', DATE_SUB(NOW(), INTERVAL 1 DAY), 0, 0),
(3, 3, 5, 111, '可以便宜 10 块吗？', DATE_SUB(NOW(), INTERVAL 2 HOUR), 0, 2),
(4, 2, 5, 112, '小桌板还在，欢迎来看', DATE_SUB(NOW(), INTERVAL 30 MINUTE), 1, 0);

-- ---------- chat_message（status 仅 0 已发送 / 2 已读；未读数与上方会话一致） ----------
INSERT INTO `chat_message` (`id`, `session_id`, `from_user`, `to_user`, `type`, `content`, `client_msg_id`, `status`) VALUES
(1, 1, 2, 3, 1, '同学这本概率论还在吗？', 'demo-s1-0001', 0),
(2, 2, 2, 5, 1, '收纳柜还在吗？周末方便看货吗？', 'demo-s2-0001', 2),
(3, 2, 5, 2, 1, '在的，周日下午都行', 'demo-s2-0002', 2),
(4, 2, 2, 5, 1, '好的，明天下午三点一食堂门口见', 'demo-s2-0003', 2),
(5, 3, 3, 5, 3, '{"itemId":111,"title":"AirPods 2 代 二手 续航正常 送保护套","price":"199.00","status":1}', 'demo-s3-0001', 0),
(6, 3, 3, 5, 1, '可以便宜 10 块吗？', 'demo-s3-0002', 0),
(7, 4, 2, 5, 1, '小桌板还在吗？', 'demo-s4-0001', 2),
(8, 4, 5, 2, 1, '小桌板还在，欢迎来看', 'demo-s4-0002', 0);

-- =====================================================================
-- 三、自检 SQL（所有 pass 列应为 1；实际运行见 scripts/reset-demo 输出）
-- =====================================================================

SELECT '01_table_count' AS check_name,
       COUNT(*) AS actual,
       9 AS expected,
       COUNT(*) = 9 AS pass
FROM information_schema.tables
WHERE table_schema = DATABASE();

SELECT '02_order_status_kinds' AS check_name,
       COUNT(DISTINCT status) AS actual,
       8 AS expected,
       COUNT(DISTINCT status) = 8 AS pass,
       GROUP_CONCAT(DISTINCT status ORDER BY status) AS statuses
FROM orders;

SELECT '03_active_order_unique' AS check_name,
       COUNT(*) AS duplicates,
       COUNT(*) = 0 AS pass
FROM (SELECT item_id FROM orders WHERE active_flag = 1 GROUP BY item_id HAVING COUNT(*) > 1) t;

SELECT '04_item_status_coverage' AS check_name,
       COUNT(DISTINCT status) AS actual,
       7 AS expected,
       COUNT(DISTINCT status) = 7 AS pass,
       GROUP_CONCAT(DISTINCT status ORDER BY status) AS statuses
FROM item;

SELECT '05_removed_tables' AS check_name,
       COUNT(*) AS actual,
       0 AS expected,
       COUNT(*) = 0 AS pass
FROM information_schema.tables
WHERE table_schema = DATABASE()
  AND table_name IN ('user_certification','wallet','wallet_flow','item_image','order_log','report','user_behavior','item_similar');

SELECT '06_removed_columns' AS check_name,
       COUNT(*) AS actual,
       0 AS expected,
       COUNT(*) = 0 AS pass
FROM information_schema.columns
WHERE table_schema = DATABASE()
  AND ((table_name = 'user' AND column_name IN ('avatar','email','campus','college','last_login_at','created_at','updated_at'))
    OR (table_name = 'category' AND column_name IN ('created_at','updated_at'))
    OR (table_name = 'item' AND column_name IN ('campus','cover_url','trade_mode','audit_remark','off_shelf_source','view_count','fav_count','created_at','updated_at'))
    OR (table_name = 'favorite' AND column_name = 'updated_at')
    OR (table_name = 'orders' AND column_name IN ('item_cover','item_title','close_deadline','pay_time','deliver_time','confirm_time','cancel_time','cancel_reason','version','created_at','updated_at'))
    OR (table_name = 'refund' AND column_name IN ('images','reject_reason','result','created_at','updated_at'))
    OR (table_name = 'review' AND column_name IN ('images','created_at','updated_at'))
    OR (table_name = 'chat_session' AND column_name IN ('created_at','updated_at'))
    OR (table_name = 'chat_message' AND column_name IN ('is_recalled','created_at','updated_at')));

SELECT '07_demo_counts' AS check_name,
       (SELECT COUNT(*) FROM user) AS users,
       (SELECT COUNT(*) FROM item) AS items,
       (SELECT COUNT(*) FROM orders) AS orders,
       (SELECT COUNT(*) FROM chat_message) AS messages;

SELECT '08_unread_sessions' AS check_name,
       COUNT(*) AS actual,
       COUNT(*) >= 1 AS pass
FROM chat_session
WHERE unread_a + unread_b > 0;
