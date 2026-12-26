-- =====================================================================
-- 校园二手交易管理系统 · init.sql
-- ---------------------------------------------------------------------
-- 依据：spec-campus-trade.md（2026-12-25 定稿）；17 张表 + 索引 + 演示数据 + 自检 SQL
-- 用法：mysql -uroot -p --default-character-set=utf8mb4 < db/init.sql
--      或 scripts/reset-demo
-- 注意：
--   1. 本脚本会 DROP 并重建 campus_trade 的 17 张表；仅用于开发 / 演示环境。
--   2. 演示账号密码统一为 123456（user.password_hash 为真实 BCrypt 哈希，已校验）。
--   3. 所有演示用户、手机号、邮箱均为虚构数据；商品图 URL 为 /files/demo/ 占位。
--   4. 表数：user, user_certification, wallet, wallet_flow, category, item,
--            item_image, favorite, orders, order_log, refund, review, report,
--            chat_session, chat_message, user_behavior, item_similar = 17
--   5. 资金口径：Σwallet.balance + Σorders.amount(20,30,60,70) = Σwallet_flow(type=1)
-- =====================================================================

SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS `campus_trade`
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;
USE `campus_trade`;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS `item_similar`;
DROP TABLE IF EXISTS `user_behavior`;
DROP TABLE IF EXISTS `chat_message`;
DROP TABLE IF EXISTS `chat_session`;
DROP TABLE IF EXISTS `report`;
DROP TABLE IF EXISTS `review`;
DROP TABLE IF EXISTS `refund`;
DROP TABLE IF EXISTS `order_log`;
DROP TABLE IF EXISTS `orders`;
DROP TABLE IF EXISTS `favorite`;
DROP TABLE IF EXISTS `item_image`;
DROP TABLE IF EXISTS `item`;
DROP TABLE IF EXISTS `category`;
DROP TABLE IF EXISTS `wallet_flow`;
DROP TABLE IF EXISTS `wallet`;
DROP TABLE IF EXISTS `user_certification`;
DROP TABLE IF EXISTS `user`;
SET FOREIGN_KEY_CHECKS = 1;

-- =====================================================================
-- 一、DDL（17 张表）
-- =====================================================================

-- 1. user
CREATE TABLE `user` (
    `id`            BIGINT       NOT NULL AUTO_INCREMENT,
    `student_no`    VARCHAR(20)  NOT NULL COMMENT '学号 / 登录账号',
    `password_hash` VARCHAR(100) NOT NULL COMMENT 'BCrypt 哈希',
    `nickname`      VARCHAR(30)  NOT NULL DEFAULT '' COMMENT '昵称',
    `avatar`        VARCHAR(255) DEFAULT NULL COMMENT '头像 URL',
    `phone`         VARCHAR(20)  DEFAULT NULL COMMENT '手机号（演示为虚构）',
    `email`         VARCHAR(100) DEFAULT NULL COMMENT '校园邮箱',
    `campus`        VARCHAR(30)  DEFAULT NULL COMMENT '校区',
    `college`       VARCHAR(50)  DEFAULT NULL COMMENT '学院',
    `cert_status`   TINYINT      NOT NULL DEFAULT 0 COMMENT '0 未认证 / 1 审核中 / 2 已认证 / 3 驳回',
    `role`          TINYINT      NOT NULL DEFAULT 0 COMMENT '0 学生 / 1 管理员',
    `status`        TINYINT      NOT NULL DEFAULT 0 COMMENT '0 正常 / 1 禁用 / 2 限制发布',
    `last_login_at` DATETIME     DEFAULT NULL,
    `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_student_no` (`student_no`),
    KEY `idx_status` (`status`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户';

-- 2. user_certification
CREATE TABLE `user_certification` (
    `id`         BIGINT       NOT NULL AUTO_INCREMENT,
    `user_id`    BIGINT       NOT NULL,
    `student_no` VARCHAR(20)  NOT NULL,
    `email`      VARCHAR(100) NOT NULL,
    `status`     TINYINT      NOT NULL DEFAULT 0 COMMENT '0 待审核 / 1 通过 / 2 驳回',
    `submit_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `audit_at`   DATETIME     DEFAULT NULL,
    `remark`     VARCHAR(200) DEFAULT NULL,
    `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_user` (`user_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '学号认证记录';

-- 3. wallet（无 frozen 字段：订单即托管账本）
CREATE TABLE `wallet` (
    `id`         BIGINT        NOT NULL AUTO_INCREMENT,
    `user_id`    BIGINT        NOT NULL,
    `balance`    DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    `version`    INT           NOT NULL DEFAULT 0,
    `created_at` DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_id` (`user_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '钱包';

-- 4. wallet_flow（只增不改，永不删除）
CREATE TABLE `wallet_flow` (
    `id`            BIGINT        NOT NULL AUTO_INCREMENT,
    `user_id`       BIGINT        NOT NULL,
    `order_id`      BIGINT        DEFAULT NULL,
    `type`          TINYINT       NOT NULL COMMENT '1 充值 / 2 支付冻结 / 3 结算收入 / 4 退款 / 5 平台手续费(占位不实现)',
    `amount`        DECIMAL(10,2) NOT NULL COMMENT '带符号金额',
    `balance_after` DECIMAL(10,2) NOT NULL COMMENT '变动后余额快照（由 SELECT ... FOR UPDATE 当前读得到）',
    `remark`        VARCHAR(100)  DEFAULT NULL,
    `created_at`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`, `id`),
    KEY `idx_order` (`order_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '资金流水';

-- 5. category（两级）
CREATE TABLE `category` (
    `id`         BIGINT      NOT NULL AUTO_INCREMENT,
    `parent_id`  BIGINT      NOT NULL DEFAULT 0 COMMENT '0 表示一级分类',
    `name`       VARCHAR(30) NOT NULL,
    `sort`       INT         NOT NULL DEFAULT 0,
    `status`     TINYINT     NOT NULL DEFAULT 1 COMMENT '1 启用 / 0 停用',
    `created_at` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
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
    `campus`           VARCHAR(30)   NOT NULL DEFAULT '东校区',
    `cover_url`        VARCHAR(255)  DEFAULT NULL,
    `status`           TINYINT       NOT NULL DEFAULT 0 COMMENT '0 待审核 / 1 在售 / 2 已锁定 / 3 已售出 / 4 已下架 / 5 审核驳回 / 6 已删除',
    `audit_remark`     VARCHAR(200)  DEFAULT NULL,
    `off_shelf_source` TINYINT       DEFAULT NULL COMMENT '1 卖家下架 / 2 管理员强制或举报自动 / 3 交付后退款',
    `view_count`       INT           NOT NULL DEFAULT 0,
    `fav_count`        INT           NOT NULL DEFAULT 0,
    `version`          INT           NOT NULL DEFAULT 0,
    `created_at`       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_status_campus_cat` (`status`, `campus`, `category_id`, `created_at`),
    KEY `idx_seller` (`seller_id`, `status`),
    KEY `idx_price` (`price`),
    FULLTEXT KEY `idx_ft` (`title`, `description`) WITH PARSER ngram
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '商品主表';

-- 7. item_image
CREATE TABLE `item_image` (
    `id`         BIGINT       NOT NULL AUTO_INCREMENT,
    `item_id`    BIGINT       NOT NULL,
    `url`        VARCHAR(255) NOT NULL,
    `sort`       INT          NOT NULL DEFAULT 0,
    `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_item` (`item_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '商品图片（最多 9 张）';

-- 8. favorite
CREATE TABLE `favorite` (
    `id`         BIGINT   NOT NULL AUTO_INCREMENT,
    `user_id`    BIGINT   NOT NULL,
    `item_id`    BIGINT   NOT NULL,
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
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
    `item_title`    VARCHAR(60)   NOT NULL COMMENT '下单时快照',
    `item_cover`    VARCHAR(255)  DEFAULT NULL COMMENT '下单时快照',
    `amount`        DECIMAL(10,2) NOT NULL,
    `status`        TINYINT       NOT NULL DEFAULT 10 COMMENT '10 待付款 / 20 待交付 / 30 待确认 / 40 已完成 / 60 退款中 / 70 仲裁中 / 80 已退款 / 90 已取消',
    `pickup_code`   VARCHAR(10)   DEFAULT NULL COMMENT '6 位取货码（仅卖家详情可见）',
    `active_flag`   TINYINT       DEFAULT NULL COMMENT '1 进行中 / NULL 已结束（配合 uk_item_active 防同商品双活单）',
    `close_deadline` DATETIME     DEFAULT NULL COMMENT '待付款超时时间（下单 +30 分钟）',
    `pay_time`      DATETIME      DEFAULT NULL,
    `deliver_time`  DATETIME      DEFAULT NULL,
    `confirm_time`  DATETIME      DEFAULT NULL,
    `cancel_time`   DATETIME      DEFAULT NULL,
    `cancel_reason` VARCHAR(100)  DEFAULT NULL,
    `version`       INT           NOT NULL DEFAULT 0,
    `created_at`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_order_no` (`order_no`),
    UNIQUE KEY `uk_item_active` (`item_id`, `active_flag`),
    KEY `idx_buyer` (`buyer_id`, `status`),
    KEY `idx_seller` (`seller_id`, `status`),
    KEY `idx_status_deadline` (`status`, `close_deadline`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '订单主表';

-- 10. order_log
CREATE TABLE `order_log` (
    `id`            BIGINT       NOT NULL AUTO_INCREMENT,
    `order_id`      BIGINT       NOT NULL,
    `from_status`   TINYINT      DEFAULT NULL COMMENT 'NULL 表示创建',
    `to_status`     TINYINT      NOT NULL,
    `operator_id`   BIGINT       DEFAULT NULL COMMENT '系统操作时为 NULL',
    `operator_role` TINYINT      NOT NULL DEFAULT 0 COMMENT '0 买家 / 1 卖家 / 2 管理员 / 3 系统',
    `remark`        VARCHAR(200) DEFAULT NULL,
    `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_order` (`order_id`, `id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '订单状态流水';

-- 11. refund
CREATE TABLE `refund` (
    `id`            BIGINT        NOT NULL AUTO_INCREMENT,
    `order_id`      BIGINT        NOT NULL,
    `applicant_id`  BIGINT        NOT NULL,
    `from_status`   TINYINT       NOT NULL COMMENT '申请前订单状态 20 / 30（仲裁支持卖家时回到此状态）',
    `reason`        VARCHAR(200)  NOT NULL,
    `images`        JSON          DEFAULT NULL,
    `status`        TINYINT       NOT NULL DEFAULT 0 COMMENT '0 待处理 / 1 已同意 / 2 已拒绝 / 3 仲裁退款 / 4 仲裁驳回',
    `reject_reason` VARCHAR(200)  DEFAULT NULL,
    `handler_id`    BIGINT        DEFAULT NULL,
    `result`        VARCHAR(200)  DEFAULT NULL,
    `active_flag`   TINYINT       DEFAULT NULL COMMENT '1 处理中 / NULL 已结束（同单仅一个进行中退款）',
    `created_at`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_refund_active` (`order_id`, `active_flag`),
    KEY `idx_order` (`order_id`)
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
    `images`       JSON         DEFAULT NULL,
    `created_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_order_from` (`order_id`, `from_user_id`),
    KEY `idx_to_user` (`to_user_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '双向评价';

-- 13. report
CREATE TABLE `report` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT,
    `target_type` TINYINT      NOT NULL COMMENT '1 商品 / 2 用户 / 3 评价',
    `target_id`   BIGINT       NOT NULL,
    `reporter_id` BIGINT       NOT NULL,
    `reason`      TINYINT      NOT NULL COMMENT '1 虚假描述 / 2 违禁品 / 3 价格欺诈 / 4 骚扰 / 5 其他',
    `detail`      VARCHAR(500) DEFAULT NULL,
    `images`      JSON         DEFAULT NULL,
    `status`      TINYINT      NOT NULL DEFAULT 0 COMMENT '0 待处理 / 1 成立 / 2 不成立',
    `result`      VARCHAR(200) DEFAULT NULL,
    `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_target_reporter` (`target_type`, `target_id`, `reporter_id`),
    KEY `idx_target` (`target_type`, `target_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '举报';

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
    `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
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
    `is_recalled`   TINYINT       NOT NULL DEFAULT 0 COMMENT '预留，不实现',
    `created_at`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_client_msg` (`client_msg_id`),
    KEY `idx_session` (`session_id`, `id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '聊天消息';

-- 16. user_behavior
CREATE TABLE `user_behavior` (
    `id`         BIGINT   NOT NULL AUTO_INCREMENT,
    `user_id`    BIGINT   NOT NULL,
    `item_id`    BIGINT   NOT NULL,
    `type`       TINYINT  NOT NULL COMMENT '1 浏览 / 2 收藏 / 3 下单',
    `weight`     TINYINT  NOT NULL DEFAULT 1 COMMENT '浏览 1 / 收藏 3 / 下单 5',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_user_time` (`user_id`, `created_at`),
    KEY `idx_item` (`item_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户行为（推荐输入）';

-- 17. item_similar（ItemCF 离线产物）
CREATE TABLE `item_similar` (
    `id`         BIGINT       NOT NULL AUTO_INCREMENT,
    `item_id`    BIGINT       NOT NULL,
    `similar_id` BIGINT       NOT NULL,
    `score`      DECIMAL(6,4) NOT NULL,
    `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_item_similar` (`item_id`, `similar_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'ItemCF 相似度矩阵（离线生成）';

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
INSERT INTO `user` (`id`, `student_no`, `password_hash`, `nickname`, `avatar`, `phone`, `email`, `campus`, `college`, `cert_status`, `role`, `status`, `last_login_at`, `created_at`, `updated_at`) VALUES
(1, 'admin', '$2a$10$OwDVrWcyKOXnFr/ZSNyyueCA9jIeu1h3ES8z1Ei18YiImCtQ5I4B2', '平台管理员', '/files/demo/avatars/1.png', '13800000001', 'admin@campus.example.edu.cn', '东校区', '信息中心', 2, 1, 0, DATE_SUB(NOW(), INTERVAL 1 HOUR), DATE_SUB(NOW(), INTERVAL 60 DAY), NOW()),
(2, '2021001', '$2a$10$OwDVrWcyKOXnFr/ZSNyyueCA9jIeu1h3ES8z1Ei18YiImCtQ5I4B2', '陈晓', '/files/demo/avatars/2.png', '13800000002', '2021001@stu.campus.example.edu.cn', '东校区', '计算机学院', 2, 0, 0, DATE_SUB(NOW(), INTERVAL 2 HOUR), DATE_SUB(NOW(), INTERVAL 50 DAY), NOW()),
(3, '2021002', '$2a$10$OwDVrWcyKOXnFr/ZSNyyueCA9jIeu1h3ES8z1Ei18YiImCtQ5I4B2', '李明', '/files/demo/avatars/3.png', '13800000003', '2021002@stu.campus.example.edu.cn', '东校区', '计算机学院', 2, 0, 0, DATE_SUB(NOW(), INTERVAL 3 HOUR), DATE_SUB(NOW(), INTERVAL 48 DAY), NOW()),
(4, '2021003', '$2a$10$OwDVrWcyKOXnFr/ZSNyyueCA9jIeu1h3ES8z1Ei18YiImCtQ5I4B2', '王思远', '/files/demo/avatars/4.png', '13800000004', '2021003@stu.campus.example.edu.cn', '西校区', '数学学院', 0, 0, 0, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 45 DAY), NOW()),
(5, '2021004', '$2a$10$OwDVrWcyKOXnFr/ZSNyyueCA9jIeu1h3ES8z1Ei18YiImCtQ5I4B2', '赵雪', '/files/demo/avatars/5.png', '13800000005', '2021004@stu.campus.example.edu.cn', '西校区', '外国语学院', 2, 0, 0, DATE_SUB(NOW(), INTERVAL 5 HOUR), DATE_SUB(NOW(), INTERVAL 44 DAY), NOW()),
(6, '2021005', '$2a$10$OwDVrWcyKOXnFr/ZSNyyueCA9jIeu1h3ES8z1Ei18YiImCtQ5I4B2', '刘洋', '/files/demo/avatars/6.png', '13800000006', '2021005@stu.campus.example.edu.cn', '东校区', '经济学院', 2, 0, 1, DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 42 DAY), NOW());

-- ---------- user_certification（2/3/5/6 已认证；4 未认证，用于演示 20004；1 管理员无需认证） ----------
INSERT INTO `user_certification` (`user_id`, `student_no`, `email`, `status`, `submit_at`, `audit_at`, `remark`, `created_at`, `updated_at`) VALUES
(2, '2021001', '2021001@stu.campus.example.edu.cn', 1, DATE_SUB(NOW(), INTERVAL 49 DAY), DATE_SUB(NOW(), INTERVAL 49 DAY), 'L1 学号规则 + L2 校园邮箱验证码通过', DATE_SUB(NOW(), INTERVAL 49 DAY), DATE_SUB(NOW(), INTERVAL 49 DAY)),
(3, '2021002', '2021002@stu.campus.example.edu.cn', 1, DATE_SUB(NOW(), INTERVAL 47 DAY), DATE_SUB(NOW(), INTERVAL 47 DAY), 'L1 学号规则 + L2 校园邮箱验证码通过', DATE_SUB(NOW(), INTERVAL 47 DAY), DATE_SUB(NOW(), INTERVAL 47 DAY)),
(5, '2021004', '2021004@stu.campus.example.edu.cn', 1, DATE_SUB(NOW(), INTERVAL 43 DAY), DATE_SUB(NOW(), INTERVAL 43 DAY), 'L1 学号规则 + L2 校园邮箱验证码通过', DATE_SUB(NOW(), INTERVAL 43 DAY), DATE_SUB(NOW(), INTERVAL 43 DAY)),
(6, '2021005', '2021005@stu.campus.example.edu.cn', 1, DATE_SUB(NOW(), INTERVAL 41 DAY), DATE_SUB(NOW(), INTERVAL 41 DAY), 'L1 学号规则 + L2 校园邮箱验证码通过', DATE_SUB(NOW(), INTERVAL 41 DAY), DATE_SUB(NOW(), INTERVAL 41 DAY));

-- ---------- wallet（无 frozen；余额与最后一条流水 balance_after 一致） ----------
INSERT INTO `wallet` (`user_id`, `balance`, `version`, `created_at`, `updated_at`) VALUES
(1, 0.00, 0, DATE_SUB(NOW(), INTERVAL 60 DAY), DATE_SUB(NOW(), INTERVAL 60 DAY)),
(2, 204.00, 4, DATE_SUB(NOW(), INTERVAL 50 DAY), DATE_SUB(NOW(), INTERVAL 5 HOUR)),
(3, 110.00, 7, DATE_SUB(NOW(), INTERVAL 48 DAY), DATE_SUB(NOW(), INTERVAL 24 HOUR)),
(4, 100.00, 1, DATE_SUB(NOW(), INTERVAL 45 DAY), DATE_SUB(NOW(), INTERVAL 10 DAY)),
(5, 327.00, 4, DATE_SUB(NOW(), INTERVAL 44 DAY), DATE_SUB(NOW(), INTERVAL 72 HOUR)),
(6, 0.00, 0, DATE_SUB(NOW(), INTERVAL 42 DAY), DATE_SUB(NOW(), INTERVAL 42 DAY));

-- ---------- wallet_flow（16 条；id 顺序即账本顺序） ----------
INSERT INTO `wallet_flow` (`id`, `user_id`, `order_id`, `type`, `amount`, `balance_after`, `remark`, `created_at`, `updated_at`) VALUES
(1,  2, NULL, 1,  300.00, 300.00, '模拟充值', DATE_SUB(NOW(), INTERVAL 240 HOUR), DATE_SUB(NOW(), INTERVAL 240 HOUR)),
(2,  3, NULL, 1,  200.00, 200.00, '模拟充值', DATE_SUB(NOW(), INTERVAL 240 HOUR), DATE_SUB(NOW(), INTERVAL 240 HOUR)),
(3,  5, NULL, 1,  300.00, 300.00, '模拟充值', DATE_SUB(NOW(), INTERVAL 240 HOUR), DATE_SUB(NOW(), INTERVAL 240 HOUR)),
(4,  4, NULL, 1,  100.00, 100.00, '模拟充值', DATE_SUB(NOW(), INTERVAL 240 HOUR), DATE_SUB(NOW(), INTERVAL 240 HOUR)),
(5,  3, 9,    2,  -22.00, 178.00, '支付订单 #9（资金托管）', DATE_SUB(NOW(), INTERVAL 178 HOUR), DATE_SUB(NOW(), INTERVAL 178 HOUR)),
(6,  2, 9,    3,   22.00, 322.00, '订单 #9 结算收入', DATE_SUB(NOW(), INTERVAL 160 HOUR), DATE_SUB(NOW(), INTERVAL 160 HOUR)),
(7,  2, 4,    2,  -88.00, 234.00, '支付订单 #4（资金托管）', DATE_SUB(NOW(), INTERVAL 154 HOUR), DATE_SUB(NOW(), INTERVAL 154 HOUR)),
(8,  5, 4,    3,   88.00, 388.00, '订单 #4 结算收入', DATE_SUB(NOW(), INTERVAL 140 HOUR), DATE_SUB(NOW(), INTERVAL 140 HOUR)),
(9,  5, 3,    2,  -35.00, 353.00, '支付订单 #3（资金托管）', DATE_SUB(NOW(), INTERVAL 119 HOUR), DATE_SUB(NOW(), INTERVAL 119 HOUR)),
(10, 3, 2,    2,  -68.00, 110.00, '支付订单 #2（资金托管）', DATE_SUB(NOW(), INTERVAL 96 HOUR), DATE_SUB(NOW(), INTERVAL 96 HOUR)),
(11, 5, 6,    2,  -26.00, 327.00, '支付订单 #6（资金托管）', DATE_SUB(NOW(), INTERVAL 72 HOUR), DATE_SUB(NOW(), INTERVAL 72 HOUR)),
(12, 3, 10,   2,  -22.00, 88.00, '支付订单 #10（资金托管）', DATE_SUB(NOW(), INTERVAL 48 HOUR), DATE_SUB(NOW(), INTERVAL 48 HOUR)),
(13, 3, 10,   4,   22.00, 110.00, '订单 #10 退款（原路退回）', DATE_SUB(NOW(), INTERVAL 42 HOUR), DATE_SUB(NOW(), INTERVAL 42 HOUR)),
(14, 3, 7,    2,  -52.00, 58.00, '支付订单 #7（资金托管）', DATE_SUB(NOW(), INTERVAL 30 HOUR), DATE_SUB(NOW(), INTERVAL 30 HOUR)),
(15, 3, 7,    4,   52.00, 110.00, '订单 #7 退款（原路退回）', DATE_SUB(NOW(), INTERVAL 24 HOUR), DATE_SUB(NOW(), INTERVAL 24 HOUR)),
(16, 2, 5,    2,  -30.00, 204.00, '支付订单 #5（资金托管）', DATE_SUB(NOW(), INTERVAL 5 HOUR), DATE_SUB(NOW(), INTERVAL 5 HOUR));

-- ---------- item（37 条：覆盖 status 0/1/2/3/4/5/6 与 off_shelf_source 1/2/3） ----------
INSERT INTO `item` (`id`, `seller_id`, `category_id`, `title`, `description`, `price`, `original_price`, `item_condition`, `campus`, `cover_url`, `status`, `audit_remark`, `off_shelf_source`, `view_count`, `fav_count`, `version`, `created_at`, `updated_at`) VALUES
-- 已锁定（2）：对应订单 1/2/5
(101, 3, 7,  '高等数学 第七版 上册 同济大学 有笔记不影响看', '大一用过的教材，重点章节有铅笔笔记，无缺页。', 45.00, 58.00, 8, '东校区', '/files/demo/items/101.jpg', 2, NULL, NULL, 156, 12, 1, DATE_SUB(NOW(), INTERVAL 20 DAY), DATE_SUB(NOW(), INTERVAL 6 MINUTE)),
(102, 2, 10, '罗技 M720 无线鼠标 静音 九成新', '自用一年，按键灵敏，送一节 5 号电池。', 68.00, 129.00, 9, '东校区', '/files/demo/items/102.jpg', 2, NULL, NULL, 98, 9, 1, DATE_SUB(NOW(), INTERVAL 12 DAY), DATE_SUB(NOW(), INTERVAL 96 HOUR)),
(105, 3, 7,  '大学物理 上册 马文蔚 第七版', '有少量铅笔划线，不影响阅读。', 30.00, 39.80, 8, '东校区', '/files/demo/items/105.jpg', 2, NULL, NULL, 88, 6, 1, DATE_SUB(NOW(), INTERVAL 14 DAY), DATE_SUB(NOW(), INTERVAL 5 HOUR)),
-- 已售出（3）：对应订单 3/4/6/9
(103, 3, 7,  '线性代数 同济第六版 附习题册', '两本一起出，习题册没写过。', 35.00, 42.00, 9, '东校区', '/files/demo/items/103.jpg', 3, NULL, NULL, 210, 18, 1, DATE_SUB(NOW(), INTERVAL 16 DAY), DATE_SUB(NOW(), INTERVAL 3 HOUR)),
(104, 5, 11, '宿舍折叠收纳柜 三层 实木纹', '毕业出，组装简单，六成新。', 88.00, 159.00, 7, '西校区', '/files/demo/items/104.jpg', 3, NULL, NULL, 132, 8, 1, DATE_SUB(NOW(), INTERVAL 18 DAY), DATE_SUB(NOW(), INTERVAL 140 HOUR)),
(106, 2, 8,  '计算机组成原理 唐朔飞 第2版 有划线', '期末复习全靠它，重点都标好了。', 26.00, 46.50, 7, '东校区', '/files/demo/items/106.jpg', 3, NULL, NULL, 132, 9, 1, DATE_SUB(NOW(), INTERVAL 18 DAY), DATE_SUB(NOW(), INTERVAL 8 HOUR)),
(109, 2, 8,  '数据结构题解与实验指导 C语言版', '考研 408 配套用书。', 22.00, 29.80, 8, '东校区', '/files/demo/items/109.jpg', 3, NULL, NULL, 120, 8, 1, DATE_SUB(NOW(), INTERVAL 19 DAY), DATE_SUB(NOW(), INTERVAL 160 HOUR)),
-- 在售（1）：107/108 为退款/取消后释放；110-128 为新增在售
(107, 5, 9,  '小米手环 8 标准版 黑色 几乎全新', '抽奖中的，只拆封配对过一次。', 52.00, 249.00, 9, '西校区', '/files/demo/items/107.jpg', 1, NULL, NULL, 140, 11, 1, DATE_SUB(NOW(), INTERVAL 10 DAY), DATE_SUB(NOW(), INTERVAL 24 HOUR)),
(108, 3, 7,  '四六级真题全套 2020-2024 含听力', '真题没做过，答案完整。', 40.00, 65.00, 9, '东校区', '/files/demo/items/108.jpg', 1, NULL, NULL, 190, 22, 1, DATE_SUB(NOW(), INTERVAL 13 DAY), DATE_SUB(NOW(), INTERVAL 1770 MINUTE)),
(110, 2, 7,  '概率论与数理统计 浙大第四版 附答案', '笔记干净，答案册单独装订。', 25.00, 36.00, 8, '东校区', '/files/demo/items/110.jpg', 1, NULL, NULL, 70, 5, 0, DATE_SUB(NOW(), INTERVAL 9 DAY), DATE_SUB(NOW(), INTERVAL 9 DAY)),
(111, 3, 9,  'AirPods 2 代 二手 续航正常 送保护套', '换新了出旧的，两只耳机续航都正常。', 199.00, 999.00, 7, '东校区', '/files/demo/items/111.jpg', 1, NULL, NULL, 260, 20, 0, DATE_SUB(NOW(), INTERVAL 8 DAY), DATE_SUB(NOW(), INTERVAL 8 DAY)),
(112, 5, 11, '宿舍折叠小桌板 可升降 九成新', '床上用，桌腿稳，送笔槽。', 39.00, 79.00, 9, '西校区', '/files/demo/items/112.jpg', 1, NULL, NULL, 95, 7, 0, DATE_SUB(NOW(), INTERVAL 7 DAY), DATE_SUB(NOW(), INTERVAL 7 DAY)),
(113, 2, 12, '李宁跳绳 计数款 几乎没用过', '买来只跳了两次。', 15.00, 39.00, 9, '东校区', '/files/demo/items/113.jpg', 1, NULL, NULL, 60, 3, 0, DATE_SUB(NOW(), INTERVAL 7 DAY), DATE_SUB(NOW(), INTERVAL 7 DAY)),
(114, 3, 10, '机械键盘 87 键 红轴 带灯', '手感很好，键帽无打油，送拔键器。', 120.00, 299.00, 8, '东校区', '/files/demo/items/114.jpg', 1, NULL, NULL, 180, 14, 0, DATE_SUB(NOW(), INTERVAL 6 DAY), DATE_SUB(NOW(), INTERVAL 6 DAY)),
(115, 5, 13, '珂润润浸保湿乳液 剩八成 专柜入手', '日期到 2028 年，介意勿拍。', 45.00, 128.00, 8, '西校区', '/files/demo/items/115.jpg', 1, NULL, NULL, 80, 9, 0, DATE_SUB(NOW(), INTERVAL 6 DAY), DATE_SUB(NOW(), INTERVAL 6 DAY)),
(116, 2, 12, '尤克里里 23 寸 入门 送调音器', '音准正常，配琴袋和调音器。', 110.00, 268.00, 8, '东校区', '/files/demo/items/116.jpg', 1, NULL, NULL, 110, 8, 0, DATE_SUB(NOW(), INTERVAL 5 DAY), DATE_SUB(NOW(), INTERVAL 5 DAY)),
(117, 3, 8,  '计算机网络 谢希仁 第八版', '自用一学期，书角轻微磨损。', 32.00, 49.00, 7, '东校区', '/files/demo/items/117.jpg', 1, NULL, NULL, 90, 6, 0, DATE_SUB(NOW(), INTERVAL 5 DAY), DATE_SUB(NOW(), INTERVAL 5 DAY)),
(118, 5, 6,  '宜家台灯 暖光 可调角度', '搬家出，灯泡完好。', 28.00, 69.00, 8, '西校区', '/files/demo/items/118.jpg', 1, NULL, NULL, 65, 4, 0, DATE_SUB(NOW(), INTERVAL 4 DAY), DATE_SUB(NOW(), INTERVAL 4 DAY)),
(119, 2, 12, '羽毛球拍 双拍 已换新手胶', '适合新手，拍线 22 磅。', 55.00, 139.00, 7, '东校区', '/files/demo/items/119.jpg', 1, NULL, NULL, 75, 5, 0, DATE_SUB(NOW(), INTERVAL 4 DAY), DATE_SUB(NOW(), INTERVAL 4 DAY)),
(120, 3, 9,  'Kindle Paperwhite 4 8G 带保护壳', '屏幕无划痕，电池正常，带原装线。', 380.00, 998.00, 7, '东校区', '/files/demo/items/120.jpg', 1, NULL, NULL, 230, 25, 0, DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY)),
(121, 5, 7,  '考研英语一 黄皮书 全套 含笔记', '2025 版，笔记详细。', 60.00, 120.00, 7, '西校区', '/files/demo/items/121.jpg', 1, NULL, NULL, 100, 12, 0, DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY)),
(122, 2, 10, '显示器支架 单臂 气弹簧', '支持 17-27 寸，承重 7kg。', 85.00, 159.00, 8, '东校区', '/files/demo/items/122.jpg', 1, NULL, NULL, 55, 4, 0, DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY)),
(123, 3, 11, '宿舍收纳箱 三件套 可折叠', '搬家必入，无异味。', 30.00, 59.00, 9, '东校区', '/files/demo/items/123.jpg', 1, NULL, NULL, 45, 2, 0, DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY)),
(124, 5, 8,  '操作系统概念 恐龙书 第九版', '英文版，有少量中文批注。', 48.00, 79.00, 8, '西校区', '/files/demo/items/124.jpg', 1, NULL, NULL, 70, 6, 0, DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY)),
(125, 2, 12, '瑜伽垫 加厚防滑 送绑带', '用过几次，已清洁消毒。', 20.00, 45.00, 9, '东校区', '/files/demo/items/125.jpg', 1, NULL, NULL, 40, 2, 0, DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY)),
(126, 3, 6,  '吉他变调夹 + 拨片套装', '买重了，全新未用。', 9.90, 25.00, 9, '东校区', '/files/demo/items/126.jpg', 1, NULL, NULL, 35, 1, 0, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)),
(127, 5, 9,  '小米充电宝 20000mAh 22.5W', '容量足，支持快充，送数据线。', 65.00, 149.00, 8, '西校区', '/files/demo/items/127.jpg', 1, NULL, NULL, 130, 10, 0, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)),
(128, 2, 7,  '英语口语话题卡 雅思口语 Part2', '全新未拆。', 18.00, 35.00, 8, '东校区', '/files/demo/items/128.jpg', 1, NULL, NULL, 30, 2, 0, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)),
-- 待审核（0）
(129, 3, 10, '蓝牙音箱 便携防水 九九新', '音质不错，送 Type-C 充电线。', 79.00, 169.00, 9, '东校区', '/files/demo/items/129.jpg', 0, NULL, NULL, 0, 0, 0, DATE_SUB(NOW(), INTERVAL 2 HOUR), DATE_SUB(NOW(), INTERVAL 2 HOUR)),
(130, 5, 13, '防晒霜 安耐晒 小金瓶 全新未拆', '专柜购入，有小票。', 118.00, 168.00, 10, '西校区', '/files/demo/items/130.jpg', 0, NULL, NULL, 0, 0, 0, DATE_SUB(NOW(), INTERVAL 3 HOUR), DATE_SUB(NOW(), INTERVAL 3 HOUR)),
(131, 2, 6,  '蓝牙自拍杆 三脚架 全新', '活动奖品，用不上。', 25.00, 49.00, 10, '东校区', '/files/demo/items/131.jpg', 0, NULL, NULL, 0, 0, 0, DATE_SUB(NOW(), INTERVAL 1 HOUR), DATE_SUB(NOW(), INTERVAL 1 HOUR)),
-- 审核驳回（5）
(132, 3, 9,  '二手手机 华为 P30 有磕碰', '功能正常，边框有磕碰，无账号锁。', 450.00, 1999.00, 6, '东校区', '/files/demo/items/132.jpg', 5, '请补充实物实拍图，并确认无账号锁后再提交', NULL, 0, 0, 0, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)),
-- 已下架（4）：source 1 卖家下架 / 2 管理员或举报 / 3 交付后退款
(133, 5, 11, '电煮锅 宿舍小功率', '500W 小功率，不跳闸。', 45.00, 89.00, 8, '西校区', '/files/demo/items/133.jpg', 4, NULL, 1, 50, 4, 0, DATE_SUB(NOW(), INTERVAL 6 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY)),
(134, 3, 12, '哑铃 5kg 一对', '铸铁包胶，无锈。', 60.00, 120.00, 7, '东校区', '/files/demo/items/134.jpg', 4, '疑似违规器械，已强制下架', 2, 40, 3, 0, DATE_SUB(NOW(), INTERVAL 5 DAY), DATE_SUB(NOW(), INTERVAL 4 DAY)),
(135, 2, 8,  '算法导论 第三版 影印版', '内容完整。', 55.00, 128.00, 7, '东校区', '/files/demo/items/135.jpg', 4, '累计 3 个用户举报，系统自动下架，待管理员复核', 2, 90, 5, 0, DATE_SUB(NOW(), INTERVAL 7 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY)),
(136, 5, 11, '加湿器 小型 USB 静音 宿舍可用', 'USB 供电，出雾量可调。', 22.00, 49.00, 8, '西校区', '/files/demo/items/136.jpg', 4, '交付后退款，货物待卖家确认后手动上架', 3, 60, 3, 0, DATE_SUB(NOW(), INTERVAL 4 DAY), DATE_SUB(NOW(), INTERVAL 41 HOUR)),
-- 已删除（6，逻辑删除）
(137, 3, 6,  '旧台历 2024 年', '已删除示例。', 5.00, 19.90, 6, '东校区', '/files/demo/items/137.jpg', 6, NULL, NULL, 3, 0, 0, DATE_SUB(NOW(), INTERVAL 11 DAY), DATE_SUB(NOW(), INTERVAL 10 DAY)),
-- 在售教材（供全文检索 / 同义词 / 高亮演示：搜「数学」「高数」「高等数学」均可命中）
(138, 2, 7,  '高等数学 同济第七版 下册 教材 笔记工整', '大一高数下册教材，重点公式有标注，附课后题答案。', 30.00, 45.00, 9, '东校区', '/files/demo/items/138.jpg', 1, NULL, NULL, 88, 7, 0, DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY));

-- ---------- item_image ----------
INSERT INTO `item_image` (`item_id`, `url`, `sort`) VALUES
(101, '/files/demo/items/101-1.jpg', 0), (101, '/files/demo/items/101-2.jpg', 1),
(102, '/files/demo/items/102-1.jpg', 0), (102, '/files/demo/items/102-2.jpg', 1),
(103, '/files/demo/items/103-1.jpg', 0), (103, '/files/demo/items/103-2.jpg', 1),
(104, '/files/demo/items/104-1.jpg', 0), (104, '/files/demo/items/104-2.jpg', 1),
(105, '/files/demo/items/105-1.jpg', 0),
(106, '/files/demo/items/106-1.jpg', 0), (106, '/files/demo/items/106-2.jpg', 1),
(107, '/files/demo/items/107-1.jpg', 0), (107, '/files/demo/items/107-2.jpg', 1),
(108, '/files/demo/items/108-1.jpg', 0),
(109, '/files/demo/items/109-1.jpg', 0),
(110, '/files/demo/items/110-1.jpg', 0), (110, '/files/demo/items/110-2.jpg', 1),
(111, '/files/demo/items/111-1.jpg', 0), (111, '/files/demo/items/111-2.jpg', 1),
(112, '/files/demo/items/112-1.jpg', 0),
(113, '/files/demo/items/113-1.jpg', 0),
(114, '/files/demo/items/114-1.jpg', 0), (114, '/files/demo/items/114-2.jpg', 1),
(115, '/files/demo/items/115-1.jpg', 0),
(116, '/files/demo/items/116-1.jpg', 0),
(120, '/files/demo/items/120-1.jpg', 0),
(121, '/files/demo/items/121-1.jpg', 0),
(129, '/files/demo/items/129-1.jpg', 0),
(130, '/files/demo/items/130-1.jpg', 0),
(131, '/files/demo/items/131-1.jpg', 0),
(132, '/files/demo/items/132-1.jpg', 0);

-- ---------- favorite ----------
INSERT INTO `favorite` (`user_id`, `item_id`, `created_at`, `updated_at`) VALUES
(2, 110, DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY)),
(2, 112, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)),
(2, 128, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)),
(3, 111, DATE_SUB(NOW(), INTERVAL 3 HOUR), DATE_SUB(NOW(), INTERVAL 3 HOUR)),
(3, 114, DATE_SUB(NOW(), INTERVAL 6 DAY), DATE_SUB(NOW(), INTERVAL 6 DAY)),
(3, 120, DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY)),
(5, 121, DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY)),
(5, 124, DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY)),
(5, 127, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY));

-- ---------- orders（10 单，覆盖 8 种状态：10/20/30/40/60/70/80/90） ----------
INSERT INTO `orders` (`id`, `order_no`, `item_id`, `buyer_id`, `seller_id`, `item_title`, `item_cover`, `amount`, `status`, `pickup_code`, `active_flag`, `close_deadline`, `pay_time`, `deliver_time`, `confirm_time`, `cancel_time`, `cancel_reason`, `version`, `created_at`, `updated_at`) VALUES
-- 1: 10 待付款（买家 陈晓 2 → 卖家 李明 3）
(1, '2026122509153000020137', 101, 2, 3, '高等数学 第七版 上册 同济大学 有笔记不影响看', '/files/demo/items/101.jpg', 45.00, 10, NULL, 1,
 DATE_ADD(NOW(), INTERVAL 30 MINUTE), NULL, NULL, NULL, NULL, NULL, 0, DATE_SUB(NOW(), INTERVAL 6 MINUTE), DATE_SUB(NOW(), INTERVAL 6 MINUTE)),
-- 2: 20 待交付（李明 3 → 陈晓 2）
(2, '2026122420300000030221', 102, 3, 2, '罗技 M720 无线鼠标 静音 九成新', '/files/demo/items/102.jpg', 68.00, 20, NULL, 1,
 DATE_SUB(NOW(), INTERVAL 5850 MINUTE), DATE_SUB(NOW(), INTERVAL 96 HOUR), NULL, NULL, NULL, NULL, 1, DATE_SUB(NOW(), INTERVAL 98 HOUR), DATE_SUB(NOW(), INTERVAL 96 HOUR)),
-- 3: 30 待确认（赵雪 5 → 李明 3）
(3, '2026122109000000050413', 103, 5, 3, '线性代数 同济第六版 附习题册', '/files/demo/items/103.jpg', 35.00, 30, '483920', 1,
 DATE_SUB(NOW(), INTERVAL 7290 MINUTE), DATE_SUB(NOW(), INTERVAL 119 HOUR), DATE_SUB(NOW(), INTERVAL 3 HOUR), NULL, NULL, NULL, 2, DATE_SUB(NOW(), INTERVAL 122 HOUR), DATE_SUB(NOW(), INTERVAL 3 HOUR)),
-- 4: 40 已完成（陈晓 2 → 赵雪 5）
(4, '2026121908300000020688', 104, 2, 5, '宿舍折叠收纳柜 三层 实木纹', '/files/demo/items/104.jpg', 88.00, 40, '271946', NULL,
 DATE_SUB(NOW(), INTERVAL 9330 MINUTE), DATE_SUB(NOW(), INTERVAL 154 HOUR), DATE_SUB(NOW(), INTERVAL 150 HOUR), DATE_SUB(NOW(), INTERVAL 140 HOUR), NULL, NULL, 3, DATE_SUB(NOW(), INTERVAL 156 HOUR), DATE_SUB(NOW(), INTERVAL 140 HOUR)),
-- 5: 60 退款中（来源 20；陈晓 2 → 李明 3）
(5, '2026122510000000020531', 105, 2, 3, '大学物理 上册 马文蔚 第七版', '/files/demo/items/105.jpg', 30.00, 60, NULL, 1,
 DATE_SUB(NOW(), INTERVAL 390 MINUTE), DATE_SUB(NOW(), INTERVAL 5 HOUR), NULL, NULL, NULL, NULL, 1, DATE_SUB(NOW(), INTERVAL 7 HOUR), DATE_SUB(NOW(), INTERVAL 1 HOUR)),
-- 6: 70 仲裁中（来源 30；赵雪 5 → 陈晓 2）
(6, '2026122208000000050620', 106, 5, 2, '计算机组成原理 唐朔飞 第2版 有划线', '/files/demo/items/106.jpg', 26.00, 70, '605318', 1,
 DATE_SUB(NOW(), INTERVAL 4530 MINUTE), DATE_SUB(NOW(), INTERVAL 72 HOUR), DATE_SUB(NOW(), INTERVAL 8 HOUR), NULL, NULL, NULL, 1, DATE_SUB(NOW(), INTERVAL 76 HOUR), DATE_SUB(NOW(), INTERVAL 4 HOUR)),
-- 7: 80 已退款（来源 20；李明 3 → 赵雪 5；商品 107 已回到在售）
(7, '2026122407000000030752', 107, 3, 5, '小米手环 8 标准版 黑色 几乎全新', '/files/demo/items/107.jpg', 52.00, 80, NULL, NULL,
 DATE_SUB(NOW(), INTERVAL 2010 MINUTE), DATE_SUB(NOW(), INTERVAL 30 HOUR), NULL, NULL, DATE_SUB(NOW(), INTERVAL 24 HOUR), '买家申请退款，卖家同意（未交付）', 2, DATE_SUB(NOW(), INTERVAL 34 HOUR), DATE_SUB(NOW(), INTERVAL 24 HOUR)),
-- 8: 90 已取消（超时未付款；陈晓 2 → 李明 3；商品 108 已释放回在售）
(8, '2026122400000000020840', 108, 2, 3, '四六级真题全套 2020-2024 含听力', '/files/demo/items/108.jpg', 40.00, 90, NULL, NULL,
 DATE_SUB(NOW(), INTERVAL 1770 MINUTE), NULL, NULL, NULL, DATE_SUB(NOW(), INTERVAL 1770 MINUTE), '超时未付款，系统自动关闭', 0, DATE_SUB(NOW(), INTERVAL 30 HOUR), DATE_SUB(NOW(), INTERVAL 1770 MINUTE)),
-- 9: 40 已完成（李明 3 → 陈晓 2）
(9, '2026121812000000030922', 109, 3, 2, '数据结构题解与实验指导 C语言版', '/files/demo/items/109.jpg', 22.00, 40, '930417', NULL,
 DATE_SUB(NOW(), INTERVAL 10890 MINUTE), DATE_SUB(NOW(), INTERVAL 178 HOUR), DATE_SUB(NOW(), INTERVAL 170 HOUR), DATE_SUB(NOW(), INTERVAL 160 HOUR), NULL, NULL, 3, DATE_SUB(NOW(), INTERVAL 182 HOUR), DATE_SUB(NOW(), INTERVAL 160 HOUR)),
-- 10: 80 已退款（来源 30；李明 3 → 赵雪 5；商品 136 已置为已下架 source=3）
(10, '2026122318000000031022', 136, 3, 5, '加湿器 小型 USB 静音 宿舍可用', '/files/demo/items/136.jpg', 22.00, 80, '318552', NULL,
 DATE_SUB(NOW(), INTERVAL 3090 MINUTE), DATE_SUB(NOW(), INTERVAL 48 HOUR), DATE_SUB(NOW(), INTERVAL 44 HOUR), NULL, DATE_SUB(NOW(), INTERVAL 41 HOUR), '买家申请退款，卖家同意（交付后）', 3, DATE_SUB(NOW(), INTERVAL 52 HOUR), DATE_SUB(NOW(), INTERVAL 41 HOUR));

-- ---------- order_log（状态流转时间轴；operator_role：0 买家 / 1 卖家 / 2 管理员 / 3 系统） ----------
INSERT INTO `order_log` (`order_id`, `from_status`, `to_status`, `operator_id`, `operator_role`, `remark`, `created_at`, `updated_at`) VALUES
(1, NULL, 10, 2, 0, '买家创建订单，商品已锁定', DATE_SUB(NOW(), INTERVAL 6 MINUTE), DATE_SUB(NOW(), INTERVAL 6 MINUTE)),

(2, NULL, 10, 3, 0, '买家创建订单', DATE_SUB(NOW(), INTERVAL 98 HOUR), DATE_SUB(NOW(), INTERVAL 98 HOUR)),
(2, 10, 20, 3, 0, '买家余额支付成功，资金托管', DATE_SUB(NOW(), INTERVAL 96 HOUR), DATE_SUB(NOW(), INTERVAL 96 HOUR)),

(3, NULL, 10, 5, 0, '买家创建订单', DATE_SUB(NOW(), INTERVAL 122 HOUR), DATE_SUB(NOW(), INTERVAL 122 HOUR)),
(3, 10, 20, 5, 0, '买家余额支付成功，资金托管', DATE_SUB(NOW(), INTERVAL 119 HOUR), DATE_SUB(NOW(), INTERVAL 119 HOUR)),
(3, 20, 20, 3, 1, '卖家生成取货码', DATE_SUB(NOW(), INTERVAL 110 HOUR), DATE_SUB(NOW(), INTERVAL 110 HOUR)),
(3, 20, 30, 5, 0, '买家核验取货码成功，货已交接', DATE_SUB(NOW(), INTERVAL 3 HOUR), DATE_SUB(NOW(), INTERVAL 3 HOUR)),

(4, NULL, 10, 2, 0, '买家创建订单', DATE_SUB(NOW(), INTERVAL 156 HOUR), DATE_SUB(NOW(), INTERVAL 156 HOUR)),
(4, 10, 20, 2, 0, '买家余额支付成功，资金托管', DATE_SUB(NOW(), INTERVAL 154 HOUR), DATE_SUB(NOW(), INTERVAL 154 HOUR)),
(4, 20, 20, 5, 1, '卖家生成取货码', DATE_SUB(NOW(), INTERVAL 152 HOUR), DATE_SUB(NOW(), INTERVAL 152 HOUR)),
(4, 20, 30, 2, 0, '买家核验取货码成功，货已交接', DATE_SUB(NOW(), INTERVAL 150 HOUR), DATE_SUB(NOW(), INTERVAL 150 HOUR)),
(4, 30, 40, 2, 0, '买家确认收货，资金结算给卖家', DATE_SUB(NOW(), INTERVAL 140 HOUR), DATE_SUB(NOW(), INTERVAL 140 HOUR)),

(5, NULL, 10, 2, 0, '买家创建订单', DATE_SUB(NOW(), INTERVAL 7 HOUR), DATE_SUB(NOW(), INTERVAL 7 HOUR)),
(5, 10, 20, 2, 0, '买家余额支付成功，资金托管', DATE_SUB(NOW(), INTERVAL 5 HOUR), DATE_SUB(NOW(), INTERVAL 5 HOUR)),
(5, 20, 60, 2, 0, '买家申请退款：临时不需要了', DATE_SUB(NOW(), INTERVAL 1 HOUR), DATE_SUB(NOW(), INTERVAL 1 HOUR)),

(6, NULL, 10, 5, 0, '买家创建订单', DATE_SUB(NOW(), INTERVAL 76 HOUR), DATE_SUB(NOW(), INTERVAL 76 HOUR)),
(6, 10, 20, 5, 0, '买家余额支付成功，资金托管', DATE_SUB(NOW(), INTERVAL 72 HOUR), DATE_SUB(NOW(), INTERVAL 72 HOUR)),
(6, 20, 20, 2, 1, '卖家生成取货码', DATE_SUB(NOW(), INTERVAL 70 HOUR), DATE_SUB(NOW(), INTERVAL 70 HOUR)),
(6, 20, 30, 5, 0, '买家核验取货码成功，货已交接', DATE_SUB(NOW(), INTERVAL 8 HOUR), DATE_SUB(NOW(), INTERVAL 8 HOUR)),
(6, 30, 60, 5, 0, '买家申请退款：书内页缺页', DATE_SUB(NOW(), INTERVAL 6 HOUR), DATE_SUB(NOW(), INTERVAL 6 HOUR)),
(6, 60, 70, 2, 1, '卖家拒绝退款，升级平台仲裁', DATE_SUB(NOW(), INTERVAL 4 HOUR), DATE_SUB(NOW(), INTERVAL 4 HOUR)),

(7, NULL, 10, 3, 0, '买家创建订单', DATE_SUB(NOW(), INTERVAL 34 HOUR), DATE_SUB(NOW(), INTERVAL 34 HOUR)),
(7, 10, 20, 3, 0, '买家余额支付成功，资金托管', DATE_SUB(NOW(), INTERVAL 30 HOUR), DATE_SUB(NOW(), INTERVAL 30 HOUR)),
(7, 20, 60, 3, 0, '买家申请退款：约好面交卖家未到场', DATE_SUB(NOW(), INTERVAL 25 HOUR), DATE_SUB(NOW(), INTERVAL 25 HOUR)),
(7, 60, 80, 5, 1, '卖家同意退款，资金原路退回', DATE_SUB(NOW(), INTERVAL 24 HOUR), DATE_SUB(NOW(), INTERVAL 24 HOUR)),

(8, NULL, 10, 2, 0, '买家创建订单', DATE_SUB(NOW(), INTERVAL 30 HOUR), DATE_SUB(NOW(), INTERVAL 30 HOUR)),
(8, 10, 90, NULL, 3, '超时未付款，系统自动关闭订单', DATE_SUB(NOW(), INTERVAL 1770 MINUTE), DATE_SUB(NOW(), INTERVAL 1770 MINUTE)),

(9, NULL, 10, 3, 0, '买家创建订单', DATE_SUB(NOW(), INTERVAL 182 HOUR), DATE_SUB(NOW(), INTERVAL 182 HOUR)),
(9, 10, 20, 3, 0, '买家余额支付成功，资金托管', DATE_SUB(NOW(), INTERVAL 178 HOUR), DATE_SUB(NOW(), INTERVAL 178 HOUR)),
(9, 20, 20, 2, 1, '卖家生成取货码', DATE_SUB(NOW(), INTERVAL 172 HOUR), DATE_SUB(NOW(), INTERVAL 172 HOUR)),
(9, 20, 30, 3, 0, '买家核验取货码成功，货已交接', DATE_SUB(NOW(), INTERVAL 170 HOUR), DATE_SUB(NOW(), INTERVAL 170 HOUR)),
(9, 30, 40, 3, 0, '买家确认收货，资金结算给卖家', DATE_SUB(NOW(), INTERVAL 160 HOUR), DATE_SUB(NOW(), INTERVAL 160 HOUR)),

(10, NULL, 10, 3, 0, '买家创建订单', DATE_SUB(NOW(), INTERVAL 52 HOUR), DATE_SUB(NOW(), INTERVAL 52 HOUR)),
(10, 10, 20, 3, 0, '买家余额支付成功，资金托管', DATE_SUB(NOW(), INTERVAL 48 HOUR), DATE_SUB(NOW(), INTERVAL 48 HOUR)),
(10, 20, 20, 5, 1, '卖家生成取货码', DATE_SUB(NOW(), INTERVAL 46 HOUR), DATE_SUB(NOW(), INTERVAL 46 HOUR)),
(10, 20, 30, 3, 0, '买家核验取货码成功，货已交接', DATE_SUB(NOW(), INTERVAL 44 HOUR), DATE_SUB(NOW(), INTERVAL 44 HOUR)),
(10, 30, 60, 3, 0, '买家申请退款：货不对板', DATE_SUB(NOW(), INTERVAL 42 HOUR), DATE_SUB(NOW(), INTERVAL 42 HOUR)),
(10, 60, 80, 5, 1, '卖家同意退款，商品已置为已下架', DATE_SUB(NOW(), INTERVAL 41 HOUR), DATE_SUB(NOW(), INTERVAL 41 HOUR));

-- ---------- refund（from_status 记录申请前状态；active_flag：1 处理中 / NULL 已结束 —— 卖家拒绝后进入仲裁，仍保持 1 直到裁决） ----------
INSERT INTO `refund` (`id`, `order_id`, `applicant_id`, `from_status`, `reason`, `images`, `status`, `reject_reason`, `handler_id`, `result`, `active_flag`, `created_at`, `updated_at`) VALUES
(1, 5, 2, 20, '临时不需要了，卖家还没交货', NULL, 0, NULL, NULL, NULL, 1, DATE_SUB(NOW(), INTERVAL 1 HOUR), DATE_SUB(NOW(), INTERVAL 1 HOUR)),
(2, 6, 5, 30, '书内页缺了 10 页，与描述不符', '["/files/demo/refunds/6-1.jpg"]', 2, '书是我自用那本，交付前已拍照确认，拒绝退款', 2, NULL, 1, DATE_SUB(NOW(), INTERVAL 6 HOUR), DATE_SUB(NOW(), INTERVAL 4 HOUR)),
(3, 7, 3, 20, '约好面交时间卖家一直没来', NULL, 1, NULL, 5, '同意退款，原路退回', NULL, DATE_SUB(NOW(), INTERVAL 25 HOUR), DATE_SUB(NOW(), INTERVAL 24 HOUR)),
(4, 10, 3, 30, '拿到后发现加湿器不出雾，货不对板', '["/files/demo/refunds/10-1.jpg"]', 1, NULL, 5, '同意退款，商品已置为已下架', NULL, DATE_SUB(NOW(), INTERVAL 42 HOUR), DATE_SUB(NOW(), INTERVAL 41 HOUR));

-- ---------- review（双向互评） ----------
INSERT INTO `review` (`order_id`, `from_user_id`, `to_user_id`, `score`, `tags`, `content`, `images`, `created_at`, `updated_at`) VALUES
(4, 2, 5, 5, '["描述一致","人很好"]', '收纳柜保养得很好，还送了一套贴纸，人很好说话！', NULL, DATE_SUB(NOW(), INTERVAL 139 HOUR), DATE_SUB(NOW(), INTERVAL 139 HOUR)),
(4, 5, 2, 5, '["爽快","守时"]', '买家很爽快，准时到约定地点。', NULL, DATE_SUB(NOW(), INTERVAL 139 HOUR), DATE_SUB(NOW(), INTERVAL 139 HOUR)),
(9, 3, 2, 5, '["书籍干净"]', '书比照片还新，谢谢学长！', NULL, DATE_SUB(NOW(), INTERVAL 159 HOUR), DATE_SUB(NOW(), INTERVAL 159 HOUR)),
(9, 2, 3, 4, '["准时"]', '准时到达，交易顺利。', NULL, DATE_SUB(NOW(), INTERVAL 159 HOUR), DATE_SUB(NOW(), INTERVAL 159 HOUR));

-- ---------- report（135 被 3 个不同用户举报 → 自动下架 source=2） ----------
INSERT INTO `report` (`id`, `target_type`, `target_id`, `reporter_id`, `reason`, `detail`, `images`, `status`, `result`, `created_at`, `updated_at`) VALUES
(1, 1, 135, 3, 1, '描述写正版，收到的像是影印版', NULL, 1, '举报成立，商品已自动下架并转管理员复核', DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY)),
(2, 1, 135, 5, 5, '影印版质量差，希望核实', NULL, 1, '举报成立，商品已自动下架', DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY)),
(3, 1, 135, 4, 1, '疑似盗版', NULL, 1, '举报成立，商品已自动下架', DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY)),
(4, 1, 134, 2, 2, '宿舍里放哑铃有安全隐患', NULL, 1, '管理员已强制下架', DATE_SUB(NOW(), INTERVAL 4 DAY), DATE_SUB(NOW(), INTERVAL 4 DAY)),
(5, 1, 129, 5, 1, '图片看起来像网图，请核实', NULL, 0, NULL, DATE_SUB(NOW(), INTERVAL 1 HOUR), DATE_SUB(NOW(), INTERVAL 1 HOUR));

-- ---------- chat_session（约定 user_a < user_b；item_id NOT NULL DEFAULT 0；未读非 0 用于演示） ----------
INSERT INTO `chat_session` (`id`, `user_a`, `user_b`, `item_id`, `last_msg`, `last_time`, `unread_a`, `unread_b`, `created_at`, `updated_at`) VALUES
(1, 2, 3, 110, '同学这本概率论还在吗？', DATE_SUB(NOW(), INTERVAL 10 MINUTE), 0, 1, DATE_SUB(NOW(), INTERVAL 10 MINUTE), DATE_SUB(NOW(), INTERVAL 10 MINUTE)),
(2, 2, 5, 104, '好的，明天下午三点一食堂门口见', DATE_SUB(NOW(), INTERVAL 1 DAY), 0, 0, DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)),
(3, 3, 5, 111, '可以便宜 10 块吗？', DATE_SUB(NOW(), INTERVAL 2 HOUR), 0, 2, DATE_SUB(NOW(), INTERVAL 3 HOUR), DATE_SUB(NOW(), INTERVAL 2 HOUR)),
(4, 2, 5, 112, '小桌板还在，欢迎来看', DATE_SUB(NOW(), INTERVAL 30 MINUTE), 1, 0, DATE_SUB(NOW(), INTERVAL 40 MINUTE), DATE_SUB(NOW(), INTERVAL 30 MINUTE));

-- ---------- chat_message（status 仅 0 已发送 / 2 已读；未读数与上方会话一致） ----------
INSERT INTO `chat_message` (`id`, `session_id`, `from_user`, `to_user`, `type`, `content`, `client_msg_id`, `status`, `is_recalled`, `created_at`, `updated_at`) VALUES
(1, 1, 2, 3, 1, '同学这本概率论还在吗？', 'demo-s1-0001', 0, 0, DATE_SUB(NOW(), INTERVAL 10 MINUTE), DATE_SUB(NOW(), INTERVAL 10 MINUTE)),
(2, 2, 2, 5, 1, '收纳柜还在吗？周末方便看货吗？', 'demo-s2-0001', 2, 0, DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY)),
(3, 2, 5, 2, 1, '在的，周日下午都行', 'demo-s2-0002', 2, 0, DATE_SUB(NOW(), INTERVAL 30 HOUR), DATE_SUB(NOW(), INTERVAL 30 HOUR)),
(4, 2, 2, 5, 1, '好的，明天下午三点一食堂门口见', 'demo-s2-0003', 2, 0, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)),
(5, 3, 3, 5, 3, '{"itemId":111,"title":"AirPods 2 代 二手 续航正常 送保护套","cover":"/files/demo/items/111.jpg","price":"199.00","status":1}', 'demo-s3-0001', 0, 0, DATE_SUB(NOW(), INTERVAL 3 HOUR), DATE_SUB(NOW(), INTERVAL 3 HOUR)),
(6, 3, 3, 5, 1, '可以便宜 10 块吗？', 'demo-s3-0002', 0, 0, DATE_SUB(NOW(), INTERVAL 2 HOUR), DATE_SUB(NOW(), INTERVAL 2 HOUR)),
(7, 4, 2, 5, 1, '小桌板还在吗？', 'demo-s4-0001', 2, 0, DATE_SUB(NOW(), INTERVAL 40 MINUTE), DATE_SUB(NOW(), INTERVAL 40 MINUTE)),
(8, 4, 5, 2, 1, '小桌板还在，欢迎来看', 'demo-s4-0002', 0, 0, DATE_SUB(NOW(), INTERVAL 30 MINUTE), DATE_SUB(NOW(), INTERVAL 30 MINUTE));

-- ---------- user_behavior（权重：浏览 1 / 收藏 3 / 下单 5） ----------
INSERT INTO `user_behavior` (`user_id`, `item_id`, `type`, `weight`, `created_at`, `updated_at`) VALUES
(2, 110, 1, 1, DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY)),
(2, 110, 2, 3, DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY)),
(2, 112, 1, 1, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)),
(2, 112, 2, 3, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)),
(2, 128, 1, 1, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)),
(2, 128, 2, 3, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)),
(2, 101, 3, 5, DATE_SUB(NOW(), INTERVAL 6 MINUTE), DATE_SUB(NOW(), INTERVAL 6 MINUTE)),
(3, 111, 1, 1, DATE_SUB(NOW(), INTERVAL 3 HOUR), DATE_SUB(NOW(), INTERVAL 3 HOUR)),
(3, 114, 2, 3, DATE_SUB(NOW(), INTERVAL 6 DAY), DATE_SUB(NOW(), INTERVAL 6 DAY)),
(3, 102, 3, 5, DATE_SUB(NOW(), INTERVAL 99 HOUR), DATE_SUB(NOW(), INTERVAL 99 HOUR)),
(3, 109, 3, 5, DATE_SUB(NOW(), INTERVAL 183 HOUR), DATE_SUB(NOW(), INTERVAL 183 HOUR)),
(5, 106, 3, 5, DATE_SUB(NOW(), INTERVAL 77 HOUR), DATE_SUB(NOW(), INTERVAL 77 HOUR)),
(5, 121, 2, 3, DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY)),
(5, 124, 2, 3, DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY)),
(5, 127, 2, 3, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY));

-- ---------- item_similar（ItemCF 离线产物示例） ----------
INSERT INTO `item_similar` (`item_id`, `similar_id`, `score`, `created_at`, `updated_at`) VALUES
(110, 103, 0.8120, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)),
(103, 110, 0.8120, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)),
(110, 121, 0.7345, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)),
(121, 110, 0.7345, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)),
(111, 120, 0.6902, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)),
(120, 111, 0.6902, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)),
(114, 102, 0.6550, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)),
(102, 114, 0.6550, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)),
(113, 125, 0.6010, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)),
(125, 113, 0.6010, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY));

-- =====================================================================
-- 三、自检 SQL（所有 pass 列应为 1；实际运行见 scripts/reset-demo 输出）
-- =====================================================================

SELECT '01_table_count' AS check_name,
       COUNT(*) AS actual,
       17 AS expected,
       COUNT(*) = 17 AS pass
FROM information_schema.tables
WHERE table_schema = DATABASE();

SELECT '02_reconcile' AS check_name,
       ROUND((SELECT COALESCE(SUM(balance), 0) FROM wallet)
           + (SELECT COALESCE(SUM(amount), 0) FROM orders WHERE status IN (20, 30, 60, 70)), 2) AS actual,
       ROUND((SELECT COALESCE(SUM(amount), 0) FROM wallet_flow WHERE type = 1), 2) AS expected,
       ABS((SELECT COALESCE(SUM(balance), 0) FROM wallet)
         + (SELECT COALESCE(SUM(amount), 0) FROM orders WHERE status IN (20, 30, 60, 70))
         - (SELECT COALESCE(SUM(amount), 0) FROM wallet_flow WHERE type = 1)) < 0.005 AS pass;

SELECT '03_order_status_kinds' AS check_name,
       COUNT(DISTINCT status) AS actual,
       8 AS expected,
       COUNT(DISTINCT status) = 8 AS pass,
       GROUP_CONCAT(DISTINCT status ORDER BY status) AS statuses
FROM orders;

SELECT '04_balance_equals_last_flow' AS check_name,
       COUNT(*) AS mismatches,
       COUNT(*) = 0 AS pass
FROM wallet w
         JOIN wallet_flow f
              ON f.user_id = w.user_id
                  AND f.id = (SELECT MAX(id) FROM wallet_flow WHERE user_id = w.user_id)
WHERE w.balance <> f.balance_after;

SELECT '05_flow_chain' AS check_name,
       COUNT(*) AS mismatches,
       COUNT(*) = 0 AS pass
FROM wallet_flow f
         LEFT JOIN wallet_flow p
                   ON p.user_id = f.user_id
                       AND p.id = (SELECT MAX(id) FROM wallet_flow WHERE user_id = f.user_id AND id < f.id)
WHERE f.balance_after <> COALESCE(p.balance_after, 0) + f.amount;

SELECT '06_active_order_unique' AS check_name,
       COUNT(*) AS duplicates,
       COUNT(*) = 0 AS pass
FROM (SELECT item_id FROM orders WHERE active_flag = 1 GROUP BY item_id HAVING COUNT(*) > 1) t;

SELECT '07_removed_objects' AS check_name,
       (SELECT COUNT(*)
        FROM information_schema.tables
        WHERE table_schema = DATABASE() AND table_name IN ('buy_request', 'notice'))
           + (SELECT COUNT(*)
              FROM information_schema.columns
              WHERE table_schema = DATABASE()
                AND ((table_name = 'wallet' AND column_name = 'frozen')
                  OR (table_name = 'user' AND column_name = 'credit_score')
                  OR (table_name = 'item' AND column_name = 'expire_at'))) AS actual,
       0 AS expected,
       ((SELECT COUNT(*)
         FROM information_schema.tables
         WHERE table_schema = DATABASE() AND table_name IN ('buy_request', 'notice'))
           + (SELECT COUNT(*)
              FROM information_schema.columns
              WHERE table_schema = DATABASE()
                AND ((table_name = 'wallet' AND column_name = 'frozen')
                  OR (table_name = 'user' AND column_name = 'credit_score')
                  OR (table_name = 'item' AND column_name = 'expire_at')))) = 0 AS pass;

SELECT '08_demo_counts' AS check_name,
       (SELECT COUNT(*) FROM user) AS users,
       (SELECT COUNT(*) FROM item) AS items,
       (SELECT COUNT(*) FROM orders) AS orders,
       (SELECT COUNT(*) FROM order_log) AS order_logs,
       (SELECT COUNT(*) FROM chat_message) AS messages;

SELECT '09_unread_sessions' AS check_name,
       COUNT(*) AS actual,
       COUNT(*) >= 1 AS pass
FROM chat_session
WHERE unread_a + unread_b > 0;

SELECT '10_item_status_coverage' AS check_name,
       COUNT(DISTINCT status) AS actual,
       7 AS expected,
       COUNT(DISTINCT status) = 7 AS pass,
       GROUP_CONCAT(DISTINCT status ORDER BY status) AS statuses
FROM item;
