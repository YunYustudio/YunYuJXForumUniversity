-- ============================================================================
-- 【JX蕴宇高校论坛系统】SQL 脚本作者声明
-- ----------------------------------------------------------------------------
-- 开发人员  ：蕴宇
-- 联系 QQ   ：523341786
-- 联系邮箱  ：523341786@qq.com
-- 联系微信  ：Yudeving
-- ----------------------------------------------------------------------------
-- 【创作者专著】本脚本为创作者原创专著，严禁侵权、盗卖！
-- 如若侵犯开发者权益，作者将保留起诉证据，跨省跨国追责。
-- ----------------------------------------------------------------------------
-- 【愿景】这是一款时代化你所能看到的最好的校园论坛商业级别的开源项目，
-- 你再也找不到更好的了。校园论坛小程序源码百分之 88 闭源，这是平凡的你
-- 唯一能找到的、免费的、开源的、公开的、商用级别的、稳定安全、可靠运营的
-- 一款项目了。请珍惜，并爱护作者的辛勤付出成果。
-- ============================================================================

-- ============================================================================
-- YunYu_compus_core 核心库 Schema 建表脚本
-- 依据《JX蕴宇数据库设计文档.md》V2.9 生成（core 23 张表）
-- 规范：BIGINT 毫秒时间戳 / 金额整数分(fen) / 软删除 deleted_at / 审计字段
-- 字符集：utf8mb4 / InnoDB；索引命名 uk_(唯一) / idx_(普通)
-- ============================================================================

CREATE DATABASE IF NOT EXISTS `YunYu_compus_core`
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE `YunYu_compus_core`;

-- ============================================================================
-- 4.1 yunyu_compus_core_user — 用户主表
-- 唯一用户源，微信登录用户核心信息
-- ============================================================================
DROP TABLE IF EXISTS `yunyu_compus_core_user`;
CREATE TABLE `yunyu_compus_core_user` (
  `id`              bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `open_id`         varchar(64)  NOT NULL COMMENT '微信 OpenID（唯一）',
  `union_id`        varchar(64)  DEFAULT NULL COMMENT '微信 UnionID',
  `nickname`        varchar(64)  DEFAULT NULL COMMENT '昵称（默认分配匿名昵称）',
  `avatar`          varchar(512) DEFAULT NULL COMMENT '头像 URL',
  `phone`           varchar(20)  DEFAULT NULL COMMENT '手机号（跑腿联系用）',
  `gender`          varchar(8)   DEFAULT NULL COMMENT '性别 male/female',
  `role`            varchar(20)  DEFAULT 'user' COMMENT '角色：user/campus_admin',
  `status`          varchar(20)  DEFAULT 'active' COMMENT '状态：active/disabled/banned',
  `last_login_at`   bigint       DEFAULT NULL COMMENT '最后登录时间',
  `source_system`   varchar(20)  DEFAULT 'miniapp' COMMENT '来源系统',
  `created_at`      bigint       NOT NULL COMMENT '创建时间',
  `updated_at`      bigint       NOT NULL COMMENT '更新时间',
  `deleted_at`      bigint       DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_open_id` (`open_id`),
  KEY `idx_status` (`status`),
  KEY `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户主表（唯一用户源）';

-- ============================================================================
-- 4.2 yunyu_compus_core_user_profile — 用户扩展资料表
-- 用户学校/校区/院系/专业等教育信息（与用户表 1:1，拆分降低主表宽度）
-- ============================================================================
DROP TABLE IF EXISTS `yunyu_compus_core_user_profile`;
CREATE TABLE `yunyu_compus_core_user_profile` (
  `id`                      bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`                 bigint       NOT NULL COMMENT '用户ID（1:1）',
  `school_id`               bigint       DEFAULT NULL COMMENT '学校ID',
  `campus_id`               bigint       DEFAULT NULL COMMENT '校区ID',
  `college_id`              bigint       DEFAULT NULL COMMENT '院系ID',
  `major_id`                bigint       DEFAULT NULL COMMENT '专业ID',
  `student_id`              varchar(64)  DEFAULT NULL COMMENT '学号',
  `class_name`              varchar(64)  DEFAULT NULL COMMENT '班级',
  `education`               varchar(32)  DEFAULT NULL COMMENT '学历',
  `enroll_year`             varchar(8)   DEFAULT NULL COMMENT '入学年份',
  `grade`                   varchar(32)  DEFAULT NULL COMMENT '年级',
  `bio`                     varchar(256) DEFAULT NULL COMMENT '个人简介',
  `campus_switch_free_used` tinyint(1)   DEFAULT 0 COMMENT '免费切换校区是否已用',
  `created_at`              bigint       NOT NULL COMMENT '创建时间',
  `updated_at`              bigint       NOT NULL COMMENT '更新时间',
  `deleted_at`              bigint       DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_id` (`user_id`),
  KEY `idx_school_campus` (`school_id`, `campus_id`),
  KEY `idx_student_id` (`student_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户扩展资料表';

-- ============================================================================
-- 4.3 yunyu_compus_core_school — 学校表
-- ============================================================================
DROP TABLE IF EXISTS `yunyu_compus_core_school`;
CREATE TABLE `yunyu_compus_core_school` (
  `id`         bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name`       varchar(128) NOT NULL COMMENT '学校名称',
  `code`       varchar(32)  DEFAULT NULL COMMENT '学校编码',
  `sort`       int          DEFAULT 0 COMMENT '排序',
  `enabled`    tinyint(1)   DEFAULT 1 COMMENT '是否启用',
  `created_at` bigint       NOT NULL COMMENT '创建时间',
  `updated_at` bigint       NOT NULL COMMENT '更新时间',
  `deleted_at` bigint       DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_name` (`name`),
  UNIQUE KEY `uk_code` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='学校表';

-- ============================================================================
-- 4.4 yunyu_compus_core_campus — 校区表
-- ============================================================================
DROP TABLE IF EXISTS `yunyu_compus_core_campus`;
CREATE TABLE `yunyu_compus_core_campus` (
  `id`                  bigint        NOT NULL AUTO_INCREMENT COMMENT '主键',
  `school_id`           bigint        NOT NULL COMMENT '学校ID（外键）',
  `name`                varchar(128)  NOT NULL COMMENT '校区名称',
  `location`            varchar(256)  DEFAULT NULL COMMENT '地理位置',
  `latitude`            decimal(10,7) DEFAULT NULL COMMENT '纬度(gcj02)',
  `longitude`           decimal(10,7) DEFAULT NULL COMMENT '经度(gcj02)',
  `runner_service_qr`   varchar(512)  DEFAULT NULL COMMENT '跑腿客服二维码',
  `sort`                int           DEFAULT 0 COMMENT '排序',
  `enabled`             tinyint(1)    DEFAULT 1 COMMENT '是否启用',
  `created_at`          bigint        NOT NULL COMMENT '创建时间',
  `updated_at`          bigint        NOT NULL COMMENT '更新时间',
  `deleted_at`          bigint        DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_school_name` (`school_id`, `name`),
  KEY `idx_school_id` (`school_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='校区表';

-- ============================================================================
-- 4.5 yunyu_compus_core_college — 院系表
-- ============================================================================
DROP TABLE IF EXISTS `yunyu_compus_core_college`;
CREATE TABLE `yunyu_compus_core_college` (
  `id`         bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `school_id`  bigint       NOT NULL COMMENT '学校ID',
  `name`       varchar(128) NOT NULL COMMENT '院系名称',
  `sort`       int          DEFAULT 0 COMMENT '排序',
  `created_at` bigint       NOT NULL COMMENT '创建时间',
  `updated_at` bigint       NOT NULL COMMENT '更新时间',
  `deleted_at` bigint       DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`),
  KEY `idx_school_id` (`school_id`),
  UNIQUE KEY `uk_college_name` (`school_id`, `name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='院系表';

-- ============================================================================
-- 4.6 yunyu_compus_core_major — 专业表
-- ============================================================================
DROP TABLE IF EXISTS `yunyu_compus_core_major`;
CREATE TABLE `yunyu_compus_core_major` (
  `id`         bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `college_id` bigint       NOT NULL COMMENT '院系ID',
  `name`       varchar(128) NOT NULL COMMENT '专业名称',
  `sort`       int          DEFAULT 0 COMMENT '排序',
  `created_at` bigint       NOT NULL COMMENT '创建时间',
  `updated_at` bigint       NOT NULL COMMENT '更新时间',
  `deleted_at` bigint       DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`),
  KEY `idx_college_id` (`college_id`),
  UNIQUE KEY `uk_college_name` (`college_id`, `name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='专业表';

-- ============================================================================
-- 4.7 yunyu_compus_core_user_follow — 关注关系表
-- 软删+唯一约束：取消关注物理删除，避免撞唯一索引
-- ============================================================================
DROP TABLE IF EXISTS `yunyu_compus_core_user_follow`;
CREATE TABLE `yunyu_compus_core_user_follow` (
  `id`           bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `follower_id`  bigint NOT NULL COMMENT '关注者用户ID',
  `following_id` bigint NOT NULL COMMENT '被关注者用户ID',
  `created_at`   bigint NOT NULL COMMENT '关注时间',
  `deleted_at`   bigint DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_follower_following` (`follower_id`, `following_id`),
  KEY `idx_following_id` (`following_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='关注关系表';

-- ============================================================================
-- 4.8 yunyu_compus_core_user_block — 拉黑关系表
-- 软删+唯一约束：取消拉黑物理删除，避免撞唯一索引
-- ============================================================================
DROP TABLE IF EXISTS `yunyu_compus_core_user_block`;
CREATE TABLE `yunyu_compus_core_user_block` (
  `id`         bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `blocker_id` bigint NOT NULL COMMENT '拉黑者用户ID',
  `blocked_id` bigint NOT NULL COMMENT '被拉黑者用户ID',
  `created_at` bigint NOT NULL COMMENT '拉黑时间',
  `deleted_at` bigint DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_blocker_blocked` (`blocker_id`, `blocked_id`),
  KEY `idx_blocked_id` (`blocked_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='拉黑关系表';

-- ============================================================================
-- 4.9 yunyu_compus_core_post — 帖子表（核心业务）
-- 论坛核心内容表，信息流/推荐/审核/推送主链路
-- ============================================================================
DROP TABLE IF EXISTS `yunyu_compus_core_post`;
CREATE TABLE `yunyu_compus_core_post` (
  `id`                bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `board_id`          bigint       DEFAULT NULL COMMENT '板块ID',
  `author_id`         bigint       NOT NULL COMMENT '作者用户ID',
  `school_id`         bigint       DEFAULT NULL COMMENT '学校ID',
  `campus_id`         bigint       DEFAULT NULL COMMENT '校区ID',
  `title`             varchar(128) NOT NULL COMMENT '标题',
  `content`           text         COMMENT '内容',
  `images`            json         DEFAULT NULL COMMENT '图片列表JSON数组',
  `contact_type`      varchar(20)  DEFAULT NULL COMMENT '联系方式类型：qq/wechat/phone/custom',
  `contact_value`     varchar(128) DEFAULT NULL COMMENT '联系方式内容',
  `like_count`        int          DEFAULT 0 COMMENT '点赞数',
  `comment_count`     int          DEFAULT 0 COMMENT '评论数',
  `view_count`        int          DEFAULT 0 COMMENT '浏览数',
  `hot_score`         decimal(18,6) DEFAULT NULL COMMENT '自动热榜分数',
  `hot_score_at`      bigint       DEFAULT NULL COMMENT '热榜分数计算时间戳',
  `last_comment_at`   bigint       DEFAULT NULL COMMENT '最后评论时间',
  `status`            varchar(20)  DEFAULT 'published' COMMENT '状态：published/pending/blocked/deleted',
  `pinned`            tinyint(1)   DEFAULT 0 COMMENT '是否置顶',
  `featured`          tinyint(1)   DEFAULT 0 COMMENT '是否精选',
  `trending`          tinyint(1)   DEFAULT 0 COMMENT '是否上热门',
  `trending_at`       bigint       DEFAULT NULL COMMENT '上热门时间戳（24h收益窗口）',
  `audit_status`      varchar(20)  DEFAULT 'pass' COMMENT '内容安全状态：pass/pending/blocked/review',
  `audit_detail`      varchar(512) DEFAULT NULL COMMENT '安全审核详情JSON',
  `wecom_pushed`      tinyint(1)   DEFAULT 0 COMMENT '企微推送是否已推送',
  `wecom_pushed_at`   bigint       DEFAULT NULL COMMENT '企微推送时间',
  `moderated_by`      bigint       DEFAULT NULL COMMENT '管理员处理人ID',
  `moderation_reason` varchar(256) DEFAULT NULL COMMENT '处理原因',
  `moderated_at`      bigint       DEFAULT NULL COMMENT '处理时间',
  `source_system`     varchar(20)  DEFAULT 'miniapp' COMMENT '来源系统',
  `created_at`        bigint       NOT NULL COMMENT '创建时间',
  `updated_at`        bigint       NOT NULL COMMENT '更新时间',
  `deleted_at`        bigint       DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`),
  KEY `idx_school_campus_status` (`school_id`, `campus_id`, `status`),
  KEY `idx_board_status` (`board_id`, `status`),
  KEY `idx_author_created` (`author_id`, `created_at`),
  KEY `idx_wecom_pushed` (`wecom_pushed`, `created_at`),
  KEY `idx_trending` (`trending`, `trending_at`),
  KEY `idx_post_hot_score` (`status`, `created_at`, `hot_score`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='帖子表（核心业务）';

-- ============================================================================
-- 4.10 yunyu_compus_core_comment — 评论表
-- 帖子评论，支持楼中楼
-- ============================================================================
DROP TABLE IF EXISTS `yunyu_compus_core_comment`;
CREATE TABLE `yunyu_compus_core_comment` (
  `id`                bigint        NOT NULL AUTO_INCREMENT COMMENT '主键',
  `post_id`           bigint        NOT NULL COMMENT '帖子ID',
  `parent_id`         bigint        DEFAULT NULL COMMENT '父评论ID',
  `root_id`           bigint        DEFAULT NULL COMMENT '根评论ID',
  `reply_to_user_id`  bigint        DEFAULT NULL COMMENT '回复用户ID',
  `author_id`         bigint        NOT NULL COMMENT '作者用户ID',
  `content`           varchar(1024) NOT NULL COMMENT '评论内容',
  `like_count`        int           DEFAULT 0 COMMENT '点赞数',
  `status`            varchar(20)   DEFAULT 'active' COMMENT '状态：active/deleted',
  `audit_status`      varchar(20)   DEFAULT 'pass' COMMENT '内容安全状态',
  `moderated_by`      bigint        DEFAULT NULL COMMENT '管理员处理人ID',
  `moderation_reason` varchar(256)  DEFAULT NULL COMMENT '处理原因',
  `source_system`     varchar(20)   DEFAULT 'miniapp' COMMENT '来源系统',
  `created_at`        bigint        NOT NULL COMMENT '创建时间',
  `updated_at`        bigint        NOT NULL COMMENT '更新时间',
  `deleted_at`        bigint        DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`),
  KEY `idx_post_status` (`post_id`, `status`),
  KEY `idx_root_id` (`root_id`),
  KEY `idx_author_created` (`author_id`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='评论表';

-- ============================================================================
-- 4.11 yunyu_compus_core_post_like — 帖子点赞表
-- 软删+唯一约束：取消点赞物理删除
-- ============================================================================
DROP TABLE IF EXISTS `yunyu_compus_core_post_like`;
CREATE TABLE `yunyu_compus_core_post_like` (
  `id`         bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `post_id`    bigint NOT NULL COMMENT '帖子ID',
  `user_id`    bigint NOT NULL COMMENT '用户ID',
  `created_at` bigint NOT NULL COMMENT '点赞时间',
  `deleted_at` bigint DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_post_user` (`post_id`, `user_id`),
  KEY `idx_user_created` (`user_id`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='帖子点赞表';

-- ============================================================================
-- 4.12 yunyu_compus_core_post_favorite — 帖子收藏表
-- 软删+唯一约束：取消收藏物理删除
-- ============================================================================
DROP TABLE IF EXISTS `yunyu_compus_core_post_favorite`;
CREATE TABLE `yunyu_compus_core_post_favorite` (
  `id`         bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `post_id`    bigint NOT NULL COMMENT '帖子ID',
  `user_id`    bigint NOT NULL COMMENT '用户ID',
  `created_at` bigint NOT NULL COMMENT '收藏时间',
  `deleted_at` bigint DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_post` (`user_id`, `post_id`),
  KEY `idx_post_id` (`post_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='帖子收藏表';

-- ============================================================================
-- 4.13 yunyu_compus_core_comment_like — 评论点赞表
-- 软删+唯一约束：取消点赞物理删除
-- ============================================================================
DROP TABLE IF EXISTS `yunyu_compus_core_comment_like`;
CREATE TABLE `yunyu_compus_core_comment_like` (
  `id`         bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `comment_id` bigint NOT NULL COMMENT '评论ID',
  `post_id`    bigint NOT NULL COMMENT '帖子ID',
  `user_id`    bigint NOT NULL COMMENT '用户ID',
  `created_at` bigint NOT NULL COMMENT '点赞时间',
  `deleted_at` bigint DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_comment_user` (`comment_id`, `user_id`),
  KEY `idx_post_id` (`post_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='评论点赞表';

-- ============================================================================
-- 4.14 yunyu_compus_core_board — 板块表
-- ============================================================================
DROP TABLE IF EXISTS `yunyu_compus_core_board`;
CREATE TABLE `yunyu_compus_core_board` (
  `id`          bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `title`       varchar(64)  NOT NULL COMMENT '板块标题',
  `description` varchar(255) DEFAULT NULL COMMENT '板块描述',
  `board_key`   varchar(32)  NOT NULL COMMENT '板块标识key',
  `icon`        varchar(256) DEFAULT NULL COMMENT '图标URL',
  `color`       varchar(20)  DEFAULT NULL COMMENT '主题色',
  `cover`       varchar(256) DEFAULT NULL COMMENT '封面URL',
  `sort`        int          DEFAULT 0 COMMENT '排序',
  `enabled`     tinyint(1)   DEFAULT 1 COMMENT '是否启用',
  `created_at`  bigint       NOT NULL COMMENT '创建时间',
  `updated_at`  bigint       NOT NULL COMMENT '更新时间',
  `deleted_at`  bigint       DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_board_key` (`board_key`),
  KEY `idx_sort` (`sort`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='板块表';

-- ============================================================================
-- 4.15 yunyu_compus_core_content_filter_rule — 内容过滤规则表（UGC 关键词过滤引擎）
-- 拦截违规引流、广告；匹配方式支持关键词（keyword）/前缀（prefix）/正则（regex）
-- ============================================================================
DROP TABLE IF EXISTS `yunyu_compus_core_content_filter_rule`;
CREATE TABLE `yunyu_compus_core_content_filter_rule` (
  `id`          bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name`        varchar(100) NOT NULL COMMENT '规则名称（中文命名，如"防广告引流关键词"）',
  `rule_type`   varchar(20)  DEFAULT 'keyword' COMMENT '规则类型：keyword-关键词匹配, regex-正则匹配',
  `pattern`     varchar(500) NOT NULL COMMENT '匹配模式（关键词/前缀/正则内容，按 rule_type 解释）',
  `action`      varchar(20)  DEFAULT 'block' COMMENT '处理动作：block-拦截, replace-替换, review-标记待审',
  `mask_text`   varchar(100) DEFAULT NULL COMMENT '替换文本（action=replace 时生效）',
  `scope`       varchar(20)  DEFAULT 'all' COMMENT '应用范围：post-帖子, comment-评论, all-全部',
  `enabled`     tinyint(1)   DEFAULT 1 COMMENT '是否启用',
  `hit_count`   int          DEFAULT 0 COMMENT '命中次数统计',
  `sort_order`  int          DEFAULT 100 COMMENT '优先级（越小越高）',
  `created_at`  bigint       NOT NULL COMMENT '创建时间',
  `updated_at`  bigint       NOT NULL COMMENT '更新时间',
  `deleted_at`  bigint       DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`),
  KEY `idx_enabled_sort` (`enabled`, `sort_order`),
  KEY `idx_scope` (`scope`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='内容过滤规则表（UGC 关键词过滤引擎）';

-- ============================================================================
-- 4.16 yunyu_compus_core_errand_order — 跑腿订单表（核心交易表）
-- 跑腿互助核心交易表，全生命周期含支付/转账/退款/评价
-- ============================================================================
DROP TABLE IF EXISTS `yunyu_compus_core_errand_order`;
CREATE TABLE `yunyu_compus_core_errand_order` (
  `id`                       bigint        NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_no`                 varchar(64)   NOT NULL COMMENT '订单编号（业务唯一）',
  `title`                    varchar(128)  NOT NULL COMMENT '任务标题',
  `type`                     varchar(20)   NOT NULL COMMENT '跑腿类型：FETCH=代取 / SEND=代送 / HELP=代办',
  `price_fen`                int           NOT NULL COMMENT '赏金(分)',
  `commission_fen`           int           DEFAULT 0 COMMENT '平台手续费(分)',
  `total_pay_fen`            int           DEFAULT NULL COMMENT '发单人实付(分)=price+commission',
  `pickup`                   varchar(256)  NOT NULL COMMENT '取件地点',
  `delivery`                 varchar(256)  NOT NULL COMMENT '送达地点',
  `pickup_latitude`          decimal(10,7) DEFAULT NULL COMMENT '取件纬度(gcj02)',
  `pickup_longitude`         decimal(10,7) DEFAULT NULL COMMENT '取件经度(gcj02)',
  `delivery_latitude`        decimal(10,7) DEFAULT NULL COMMENT '送达纬度(gcj02)',
  `delivery_longitude`       decimal(10,7) DEFAULT NULL COMMENT '送达经度(gcj02)',
  `detail`                   varchar(512)  DEFAULT NULL COMMENT '任务详情',
  `school_id`                bigint        NOT NULL COMMENT '学校ID',
  `campus_id`                bigint        DEFAULT NULL COMMENT '校区ID',
  `publisher_id`             bigint        NOT NULL COMMENT '发布人用户ID',
  `publisher_name`           varchar(64)   DEFAULT NULL COMMENT '发布人昵称（冗余快照）',
  `runner_id`                bigint        DEFAULT NULL COMMENT '接单人用户ID',
  `runner_name`              varchar(64)   DEFAULT NULL COMMENT '接单人昵称（冗余快照）',
  `status`                   varchar(30)   NOT NULL COMMENT '状态：pending_payment/waiting_runner/accepted/in_progress/waiting_confirm/transfer_processing/completed/cancelled',
  `cancel_reason`            varchar(128)  DEFAULT NULL COMMENT '取消原因',
  `created_at`               bigint        NOT NULL COMMENT '创建时间',
  `deadline_at`              bigint        DEFAULT NULL COMMENT '接单截止时间',
  `paid_at`                  bigint        DEFAULT NULL COMMENT '支付时间',
  `accepted_at`              bigint        DEFAULT NULL COMMENT '接单时间',
  `delivered_at`             bigint        DEFAULT NULL COMMENT '送达时间',
  `confirmed_at`             bigint        DEFAULT NULL COMMENT '确认时间',
  `settled_at`               bigint        DEFAULT NULL COMMENT '结算时间',
  `updated_at`               bigint        NOT NULL COMMENT '更新时间',
  `deleted_at`               bigint        DEFAULT NULL COMMENT '软删除时间',
  `payment_status`           varchar(20)   DEFAULT 'pending' COMMENT '支付状态：pending/success/refunded',
  `payment_out_trade_no`     varchar(64)   DEFAULT NULL COMMENT '商户订单号',
  `payment_transaction_id`   varchar(64)   DEFAULT NULL COMMENT '微信支付交易号',
  `transfer_status`          varchar(20)   DEFAULT 'none' COMMENT '转账状态：none/ACCEPTED/SUCCESS/FAILED/CANCELLED',
  `transfer_out_bill_no`     varchar(64)   DEFAULT NULL COMMENT '转账商户单号',
  `transfer_bill_no`         varchar(64)   DEFAULT NULL COMMENT '转账微信单号',
  `transfer_fail_reason`     varchar(256)  DEFAULT NULL COMMENT '转账失败原因',
  `refund_status`            varchar(20)   DEFAULT 'none' COMMENT '退款状态：none/pending/SUCCESS/CLOSED/ABNORMAL',
  `refund_id`                varchar(64)   DEFAULT NULL COMMENT '微信退款单号',
  `out_refund_no`           varchar(64)   DEFAULT NULL COMMENT '商户退款单号（out_refund_no）',
  `refund_fen`               int           DEFAULT NULL COMMENT '退款金额(分)',
  `refund_reason`            varchar(128)  DEFAULT NULL COMMENT '退款原因',
  `refund_fail_reason`       varchar(256)  DEFAULT NULL COMMENT '退款失败/异常原因',
  `refund_success_at`        bigint        DEFAULT NULL COMMENT '退款成功时间',
  `runner_compensation_fen`  int           DEFAULT NULL COMMENT '跑腿员违约金补偿(分)',
  `cancel_penalty_pct`       int           DEFAULT NULL COMMENT '取消违约金比例(%)',
  `cancel_free_secs`         int           DEFAULT NULL COMMENT '免费取消时限(秒)',
  `complete_timeout_mins`    int           DEFAULT NULL COMMENT '完成超时上限(分钟)',
  `delivery_radius_meters`   int           DEFAULT NULL COMMENT '配送范围(米)',
  `coupon_id`                bigint        DEFAULT NULL COMMENT '使用优惠券ID',
  `finish_remark`            varchar(512)  DEFAULT NULL COMMENT '完成备注',
  `finish_images`            json          DEFAULT NULL COMMENT '完成凭证图片',
  `rating`                   tinyint       DEFAULT NULL COMMENT '评价评分(1-5)',
  `review_content`           varchar(500)  DEFAULT NULL COMMENT '评价内容',
  `reviewed_at`              bigint        DEFAULT NULL COMMENT '评价时间',
  `source_system`            varchar(20)   DEFAULT 'miniapp' COMMENT '来源系统',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  KEY `idx_school_campus_status` (`school_id`, `campus_id`, `status`),
  KEY `idx_publisher` (`publisher_id`, `created_at`),
  KEY `idx_runner` (`runner_id`, `created_at`),
  KEY `idx_payment_out_trade_no` (`payment_out_trade_no`),
  KEY `idx_transfer_out_bill_no` (`transfer_out_bill_no`),
  KEY `idx_deadline_status` (`deadline_at`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='跑腿订单表（核心交易表）';

-- ============================================================================
-- 4.17 yunyu_compus_core_errand_review — 跑腿评价表
-- 独立评价表，多维度评分 + 安全审核
-- ============================================================================
DROP TABLE IF EXISTS `yunyu_compus_core_errand_review`;
CREATE TABLE `yunyu_compus_core_errand_review` (
  `id`                  bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_id`            bigint       NOT NULL COMMENT '订单ID（每订单一条）',
  `publisher_id`        bigint       NOT NULL COMMENT '评价人用户ID',
  `runner_id`           bigint       NOT NULL COMMENT '被评价跑腿员ID',
  `overall_rating`      tinyint      NOT NULL COMMENT '综合评分（数值 1-5，应用层校验范围）',
  `speed_rating`        tinyint      DEFAULT NULL COMMENT '速度评分（数值 1-5）',
  `attitude_rating`     tinyint      DEFAULT NULL COMMENT '态度评分（数值 1-5）',
  `integrity_rating`    tinyint      DEFAULT NULL COMMENT '物品完好评分（数值 1-5）',
  `content`             varchar(500) DEFAULT NULL COMMENT '评价内容',
  `images`              json         DEFAULT NULL COMMENT '评价图片',
  `anonymous`           tinyint(1)   DEFAULT 1 COMMENT '是否匿名',
  `runner_reply`        varchar(500) DEFAULT NULL COMMENT '跑腿员回复',
  `runner_replied_at`   bigint       DEFAULT NULL COMMENT '回复时间',
  `audit_status`        varchar(20)  DEFAULT 'pass' COMMENT '内容安全状态',
  `created_at`          bigint       NOT NULL COMMENT '创建时间',
  `updated_at`          bigint       NOT NULL COMMENT '更新时间',
  `deleted_at`          bigint       DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_id` (`order_id`),
  KEY `idx_runner_id` (`runner_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='跑腿评价表';

-- ============================================================================
-- 4.18 yunyu_compus_core_runner_profile — 跑腿员档案表
-- 一人一行，认证状态 + 接单统计
-- ============================================================================
DROP TABLE IF EXISTS `yunyu_compus_core_runner_profile`;
CREATE TABLE `yunyu_compus_core_runner_profile` (
  `id`                      bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`                 bigint       NOT NULL COMMENT '用户ID（一人一行）',
  `certify_status`          varchar(20)  DEFAULT 'none' COMMENT '认证状态：none/submitted/approved/rejected/deactivated',
  `school_id`               bigint       DEFAULT NULL COMMENT '认证学校ID',
  `campus_id`               bigint       DEFAULT NULL COMMENT '认证校区ID',
  `student_id`              varchar(64)  DEFAULT NULL COMMENT '学号',
  `realname_status`         varchar(20)  DEFAULT 'none' COMMENT '实名状态：none/submitted/approved/rejected',
  `identity_name`           varchar(64)  DEFAULT NULL COMMENT '实名姓名（核验后）',
  `identity_id_last4`       varchar(8)   DEFAULT NULL COMMENT '身份证后4位（脱敏）',
  `total_orders`            int          DEFAULT 0 COMMENT '累计接单数',
  `total_completed`         int          DEFAULT 0 COMMENT '累计完成数',
  `total_cancelled`         int          DEFAULT 0 COMMENT '累计取消数',
  `reject_reason`           varchar(256) DEFAULT NULL COMMENT '驳回原因',
  `certified_at`            bigint       DEFAULT NULL COMMENT '认证通过时间',
  `version`                 int          DEFAULT 0 COMMENT '乐观锁',
  `created_at`              bigint       NOT NULL COMMENT '创建时间',
  `updated_at`              bigint       NOT NULL COMMENT '更新时间',
  `deleted_at`              bigint       DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_id` (`user_id`),
  KEY `idx_certify_status` (`certify_status`, `realname_status`),
  KEY `idx_school_campus` (`school_id`, `campus_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='跑腿员档案表';

-- ============================================================================
-- 4.19 yunyu_compus_core_runner_identity — 跑腿员实名绑定表
-- 身份证 HMAC 不可逆绑定，一人一行，防一证多号（合规）
-- ============================================================================
DROP TABLE IF EXISTS `yunyu_compus_core_runner_identity`;
CREATE TABLE `yunyu_compus_core_runner_identity` (
  `id`              bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`         bigint       NOT NULL COMMENT '用户ID（一人一行）',
  `id_card_hmac`    char(64)     NOT NULL COMMENT '身份证HMAC-SHA256（不可逆）',
  `id_card_last4`   char(4)      NOT NULL COMMENT '身份证后4位',
  `verified_name`   varchar(64)  NOT NULL COMMENT '已核验姓名',
  `provider`        varchar(32)  DEFAULT 'tencent_cloud' COMMENT '核验服务商',
  `status`          varchar(20)  NOT NULL COMMENT '状态：active/revoked',
  `consent_version` varchar(32)  NOT NULL COMMENT '同意协议版本',
  `consented_at`    bigint       NOT NULL COMMENT '同意时间',
  `verified_at`     bigint       NOT NULL COMMENT '核验时间',
  `created_at`      bigint       NOT NULL COMMENT '创建时间',
  `updated_at`      bigint       NOT NULL COMMENT '更新时间',
  `deleted_at`      bigint       DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_identity_user` (`user_id`),
  UNIQUE KEY `uk_identity_hmac` (`id_card_hmac`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='跑腿员实名绑定表';

-- ============================================================================
-- 4.20 yunyu_compus_core_report — 举报表
-- 内容安全举报（帖子/评论），后台审核处理；notification.related_report_id 指向本表
-- 遵循项目"零外键"约定，target_id 引用由应用层校验
-- ============================================================================
DROP TABLE IF EXISTS `yunyu_compus_core_report`;
CREATE TABLE `yunyu_compus_core_report` (
  `id`          bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `reporter_id` bigint       NOT NULL COMMENT '举报人用户ID',
  `target_type` varchar(20)  NOT NULL COMMENT '举报对象类型：post-帖子, comment-评论',
  `target_id`   bigint       NOT NULL COMMENT '举报对象ID（帖子ID或评论ID）',
  `reason`      varchar(40)  NOT NULL COMMENT '举报原因编码：spam-垃圾广告, porn-色情, illegal-违法违规, abuse-人身攻击, other-其他',
  `description` varchar(512) DEFAULT NULL COMMENT '举报补充说明',
  `status`      varchar(20)  NOT NULL DEFAULT 'pending' COMMENT '状态：pending-待处理, processing-处理中, resolved-已处理, rejected-已驳回',
  `handled_by`  bigint       DEFAULT NULL COMMENT '处理人管理员ID',
  `handled_at`  bigint       DEFAULT NULL COMMENT '处理时间',
  `handle_note` varchar(256) DEFAULT NULL COMMENT '处理备注',
  `created_at`  bigint       NOT NULL COMMENT '创建时间',
  `updated_at`  bigint       NOT NULL COMMENT '更新时间',
  `deleted_at`  bigint       DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`),
  KEY `idx_target` (`target_type`, `target_id`),
  KEY `idx_status_created` (`status`, `created_at`),
  KEY `idx_reporter` (`reporter_id`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='举报表';

-- ============================================================================
-- 4.21 yunyu_compus_core_payment_order — 统一支付单（支付中心核心台账）
-- 所有"收钱"动作（跑腿下单、会员充值、商城下单…）都先落一条支付单，
-- 业务侧只持有 business_type+business_id 即可反查，与微信 out_trade_no 1:1 绑定。
-- 金额一律整数分(fen)；状态机 closed(终态) / paid / refunding / refunded。
-- ============================================================================
DROP TABLE IF EXISTS `yunyu_compus_core_payment_order`;
CREATE TABLE `yunyu_compus_core_payment_order` (
  `id`                  bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `payment_no`          varchar(40)  NOT NULL COMMENT '支付单内部号（业务侧展示用，yf+雪花）',
  `out_trade_no`        varchar(32)  NOT NULL COMMENT '微信商户订单号（全局唯一，1:1 绑定一笔支付）',
  `business_type`       varchar(32)  NOT NULL COMMENT '业务类型：errand-跑腿, member-会员, recharge-充值, mall-商城',
  `business_id`         bigint       DEFAULT NULL COMMENT '业务单ID（如 errand_order.id）',
  `payer_user_id`       bigint       DEFAULT NULL COMMENT '支付人用户ID',
  `payer_openid`        varchar(64)  DEFAULT NULL COMMENT '支付人 openid',
  `channel`             varchar(16)  NOT NULL DEFAULT 'wechat' COMMENT '支付通道：wechat',
  `amount_fen`          int          NOT NULL COMMENT '订单金额（分）',
  `currency`            varchar(8)   NOT NULL DEFAULT 'CNY' COMMENT '币种',
  `description`         varchar(127) DEFAULT NULL COMMENT '商品描述',
  `attach`              varchar(256) DEFAULT NULL COMMENT '附加数据（回传，存 businessType:businessId）',
  `status`              varchar(16)  NOT NULL DEFAULT 'created' COMMENT '支付单状态：created-已创建, paying-下单成功待支付, paid-已支付, closed-已关闭, refunding-退款中, refunded-已退款',
  `transaction_id`      varchar(40)  DEFAULT NULL COMMENT '微信支付流水号',
  `paid_at`             bigint       DEFAULT NULL COMMENT '支付成功时间',
  `expire_at`           bigint       DEFAULT NULL COMMENT '订单失效时间（超时未付自动关单）',
  `refunded_fen`        int          DEFAULT 0 COMMENT '已退款金额（分，累计）',
  `last_error`          varchar(512) DEFAULT NULL COMMENT '最近一次通道错误（排查用）',
  `created_at`          bigint       NOT NULL COMMENT '创建时间',
  `updated_at`          bigint       NOT NULL COMMENT '更新时间',
  `deleted_at`          bigint       DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_out_trade_no` (`out_trade_no`),
  UNIQUE KEY `uk_payment_no` (`payment_no`),
  KEY `idx_business` (`business_type`, `business_id`),
  KEY `idx_payer` (`payer_user_id`, `created_at`),
  KEY `idx_status_created` (`status`, `created_at`),
  KEY `idx_transaction_id` (`transaction_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='统一支付单（支付中心台账）';

-- ============================================================================
-- 4.22 yunyu_compus_core_payment_refund — 退款单台账
-- 一笔支付单可多次退款（部分退）。out_refund_no 全局唯一。
-- ============================================================================
DROP TABLE IF EXISTS `yunyu_compus_core_payment_refund`;
CREATE TABLE `yunyu_compus_core_payment_refund` (
  `id`            bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `refund_no`     varchar(40)  NOT NULL COMMENT '退款单内部号（业务侧展示用）',
  `payment_order_id` bigint    NOT NULL COMMENT '关联支付单 id',
  `out_trade_no`  varchar(32)  NOT NULL COMMENT '原支付商户订单号',
  `out_refund_no` varchar(64)  NOT NULL COMMENT '微信商户退款单号（全局唯一）',
  `business_type` varchar(32)  NOT NULL COMMENT '业务类型（冗余，便于统计）',
  `business_id`   bigint       DEFAULT NULL COMMENT '业务单ID',
  `user_id`       bigint       DEFAULT NULL COMMENT '退款用户ID',
  `total_fen`     int          NOT NULL COMMENT '原订单金额（分，微信强校验）',
  `refund_fen`    int          NOT NULL COMMENT '本次退款金额（分）',
  `reason`        varchar(80)  DEFAULT NULL COMMENT '退款原因',
  `status`        varchar(16)  NOT NULL DEFAULT 'processing' COMMENT '退款状态：processing-退款中, success-成功, closed-已关闭, abnormal-异常',
  `refund_id`     varchar(40)  DEFAULT NULL COMMENT '微信退款单号',
  `success_at`    bigint       DEFAULT NULL COMMENT '退款成功时间',
  `fail_reason`   varchar(512) DEFAULT NULL COMMENT '失败原因',
  `created_at`    bigint       NOT NULL COMMENT '创建时间',
  `updated_at`    bigint       NOT NULL COMMENT '更新时间',
  `deleted_at`    bigint       DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_out_refund_no` (`out_refund_no`),
  UNIQUE KEY `uk_refund_no` (`refund_no`),
  KEY `idx_payment_order` (`payment_order_id`),
  KEY `idx_out_trade` (`out_trade_no`),
  KEY `idx_status_created` (`status`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='退款单台账';

-- ============================================================================
-- 4.23 yunyu_compus_core_payment_transfer — 商家转账台账
-- 跑腿赏金等"平台→用户"的打款。out_bill_no 全局唯一。
-- package_info 持久化：前端在用户确认收款时透传给 wx.requestMerchantTransfer。
-- ============================================================================
DROP TABLE IF EXISTS `yunyu_compus_core_payment_transfer`;
CREATE TABLE `yunyu_compus_core_payment_transfer` (
  `id`            bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `transfer_no`   varchar(40)  NOT NULL COMMENT '转账单内部号（业务侧展示用）',
  `out_bill_no`   varchar(32)  NOT NULL COMMENT '微信商户转账单号（全局唯一）',
  `business_type` varchar(32)  NOT NULL COMMENT '业务类型（如 errand）',
  `business_id`   bigint       DEFAULT NULL COMMENT '业务单ID（如 errand_order.id）',
  `payer_user_id` bigint       DEFAULT NULL COMMENT '平台商户号（固定）',
  `payee_user_id` bigint       DEFAULT NULL COMMENT '收款人用户ID',
  `payee_openid`  varchar(64)  DEFAULT NULL COMMENT '收款人 openid',
  `amount_fen`    int          NOT NULL COMMENT '转账金额（分）',
  `remark`        varchar(32)  DEFAULT NULL COMMENT '转账备注（用户可见）',
  `scene_id`      varchar(16)  DEFAULT NULL COMMENT '转账场景 ID',
  `status`        varchar(16)  NOT NULL DEFAULT 'accepted' COMMENT '转账状态：accepted-已受理, processing-转账中, waiting_user_confirm-待用户确认, success-成功, failed-失败, cancelled-已撤销',
  `transfer_bill_no` varchar(40) DEFAULT NULL COMMENT '微信转账单号',
  `package_info`  varchar(512) DEFAULT NULL COMMENT '跳转用户确认收款页的封装信息（前端 wx.requestMerchantTransfer 使用）',
  `fail_reason`   varchar(512) DEFAULT NULL COMMENT '失败原因',
  `success_at`    bigint       DEFAULT NULL COMMENT '转账成功时间',
  `created_at`    bigint       NOT NULL COMMENT '创建时间',
  `updated_at`    bigint       NOT NULL COMMENT '更新时间',
  `deleted_at`    bigint       DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_out_bill_no` (`out_bill_no`),
  UNIQUE KEY `uk_transfer_no` (`transfer_no`),
  KEY `idx_business` (`business_type`, `business_id`),
  KEY `idx_payee` (`payee_user_id`, `created_at`),
  KEY `idx_status_created` (`status`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商家转账台账';
