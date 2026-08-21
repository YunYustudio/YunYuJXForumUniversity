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
-- YunYu_compus_digital 扩展库 Schema 建表脚本
-- 依据《JX蕴宇数据库设计文档.md》V2.4 生成（digital 19 张表）
-- 规范：BIGINT 毫秒时间戳 / 金额整数分(fen) / 软删除 deleted_at / 审计字段
-- 字符集：utf8mb4 / InnoDB；索引命名 uk_(唯一) / idx_(普通)
-- 微信推送域（6.1-6.4）独立成章管理
-- ============================================================================

CREATE DATABASE IF NOT EXISTS `YunYu_compus_digital`
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE `YunYu_compus_digital`;

-- ============================================================================
-- 5.1 yunyu_compus_digital_points_account — 积分账户表
-- 用户积分总账，一人一条，乐观锁防并发
-- ============================================================================
DROP TABLE IF EXISTS `yunyu_compus_digital_points_account`;
CREATE TABLE `yunyu_compus_digital_points_account` (
  `id`            bigint      NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`       bigint      NOT NULL COMMENT '用户ID（一人一行）',
  `total_earned`  int         DEFAULT 0 COMMENT '累计获得',
  `total_spent`   int         DEFAULT 0 COMMENT '累计消耗',
  `balance`       int         DEFAULT 0 COMMENT '当前余额',
  `frozen`        int         DEFAULT 0 COMMENT '冻结积分（兑换中）',
  `version`       int         DEFAULT 0 COMMENT '乐观锁',
  `source_system` varchar(20) DEFAULT 'miniapp' COMMENT '来源系统',
  `created_at`    bigint      NOT NULL COMMENT '创建时间',
  `updated_at`    bigint      NOT NULL COMMENT '更新时间',
  `deleted_at`    bigint      DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='积分账户表';

-- ============================================================================
-- 5.2 yunyu_compus_digital_points_record — 积分明细表
-- 流水表（只追加），记录每笔积分变动
-- ============================================================================
DROP TABLE IF EXISTS `yunyu_compus_digital_points_record`;
CREATE TABLE `yunyu_compus_digital_points_record` (
  `id`            bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`       bigint       NOT NULL COMMENT '用户ID',
  `type`          varchar(20)  NOT NULL COMMENT '类型：earn/spend/freeze/unfreeze/expire/admin_adjust',
  `source`        varchar(40)  NOT NULL COMMENT '来源：checkin/post/comment/exchange_coupon/reward等',
  `amount`        int          NOT NULL COMMENT '变动量（正增负减）',
  `balance_after` int          NOT NULL COMMENT '变动后余额',
  `description`   varchar(255) DEFAULT NULL COMMENT '描述',
  `ref_id`        varchar(64)  DEFAULT NULL COMMENT '关联业务ID',
  `expiry_time`   bigint       DEFAULT NULL COMMENT '到期时间（null=永不过期）',
  `expired`       tinyint(1)   DEFAULT 0 COMMENT '是否已过期',
  `created_at`    bigint       NOT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_user_created` (`user_id`, `created_at`),
  KEY `idx_source` (`source`),
  KEY `idx_expiry` (`expired`, `expiry_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='积分明细表';

-- ============================================================================
-- 5.3 yunyu_compus_digital_coupon_template — 优惠券模板表
-- ============================================================================
DROP TABLE IF EXISTS `yunyu_compus_digital_coupon_template`;
CREATE TABLE `yunyu_compus_digital_coupon_template` (
  `id`               bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name`             varchar(64)  NOT NULL COMMENT '券名称',
  `coupon_type`      varchar(16)  NOT NULL COMMENT '类型：fixed-满减/percent-折扣/free-免单',
  `discount_fen`     int          DEFAULT NULL COMMENT '优惠金额(分)',
  `discount_pct`     int          DEFAULT NULL COMMENT '折扣比例(%)',
  `min_order_fen`    int          DEFAULT 0 COMMENT '最低订单金额(分)',
  `max_discount_fen` int          DEFAULT NULL COMMENT '最大优惠(分)',
  `total_count`      int          DEFAULT 0 COMMENT '发放总量（0=不限）',
  `claimed_count`    int          DEFAULT 0 COMMENT '已领取',
  `used_count`       int          DEFAULT 0 COMMENT '已使用',
  `per_user_limit`   int          DEFAULT 1 COMMENT '每人限领',
  `points_required`  int          DEFAULT 100 COMMENT '兑换所需积分',
  `scope`            varchar(16)  DEFAULT 'errand' COMMENT '范围：errand/all',
  `start_time`       bigint       DEFAULT NULL COMMENT '生效时间',
  `end_time`         bigint       DEFAULT NULL COMMENT '失效时间',
  `status`           varchar(16)  DEFAULT 'active' COMMENT '状态：active/paused/ended',
  `description`      varchar(256) DEFAULT NULL COMMENT '使用说明',
  `created_at`       bigint       NOT NULL COMMENT '创建时间',
  `updated_at`       bigint       NOT NULL COMMENT '更新时间',
  `deleted_at`       bigint       DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`),
  KEY `idx_status_time` (`status`, `start_time`, `end_time`),
  KEY `idx_scope` (`scope`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='优惠券模板表';

-- ============================================================================
-- 5.4 yunyu_compus_digital_user_coupon — 用户优惠券表
-- ============================================================================
DROP TABLE IF EXISTS `yunyu_compus_digital_user_coupon`;
CREATE TABLE `yunyu_compus_digital_user_coupon` (
  `id`          bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`     bigint       NOT NULL COMMENT '用户ID',
  `template_id` bigint       NOT NULL COMMENT '模板ID',
  `status`      varchar(16)  DEFAULT 'available' COMMENT '状态：available/used/expired',
  `order_id`    bigint       DEFAULT NULL COMMENT '使用订单ID',
  `received_at` bigint       DEFAULT NULL COMMENT '领取时间',
  `used_at`     bigint       DEFAULT NULL COMMENT '使用时间',
  `expired_at`  bigint       DEFAULT NULL COMMENT '过期时间',
  `created_at`  bigint       NOT NULL COMMENT '创建时间',
  `updated_at`  bigint       NOT NULL COMMENT '更新时间',
  `deleted_at`  bigint       DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`),
  KEY `idx_user_status` (`user_id`, `status`),
  KEY `idx_template_id` (`template_id`),
  KEY `idx_expired_at` (`expired_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户优惠券表';

-- ============================================================================
-- 5.5 yunyu_compus_digital_user_checkin — 签到表
-- 流水表（只追加），每人每天一条
-- ============================================================================
DROP TABLE IF EXISTS `yunyu_compus_digital_user_checkin`;
CREATE TABLE `yunyu_compus_digital_user_checkin` (
  `id`           bigint      NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`      bigint      NOT NULL COMMENT '用户ID',
  `checkin_date` varchar(10) NOT NULL COMMENT '签到日期(yyyy-MM-dd)',
  `streak_days`  int         DEFAULT 1 COMMENT '连续天数',
  `created_at`   bigint      NOT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_date` (`user_id`, `checkin_date`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='签到表';

-- ============================================================================
-- 5.6 yunyu_compus_digital_activity — 活动表
-- ============================================================================
DROP TABLE IF EXISTS `yunyu_compus_digital_activity`;
CREATE TABLE `yunyu_compus_digital_activity` (
  `id`                    bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `title`                 varchar(128) NOT NULL COMMENT '活动标题',
  `subtitle`              varchar(256) DEFAULT NULL COMMENT '副标题',
  `cover_url`             varchar(512) DEFAULT NULL COMMENT '封面图',
  `content`               text         COMMENT '活动详情（富文本）',
  `activity_type`         varchar(20)  DEFAULT 'normal' COMMENT '类型：normal/checkin/vote/lottery',
  `start_time`            bigint       DEFAULT NULL COMMENT '开始时间',
  `end_time`              bigint       DEFAULT NULL COMMENT '结束时间',
  `location`              varchar(128) DEFAULT NULL COMMENT '地点',
  `max_participants`      int          DEFAULT 0 COMMENT '最大人数（0=不限）',
  `current_participants`  int          DEFAULT 0 COMMENT '当前人数',
  `status`                varchar(20)  DEFAULT 'draft' COMMENT '状态：draft/published/ongoing/ended/cancelled',
  `reward_points`         int          DEFAULT 0 COMMENT '参与奖励积分',
  `school_id`             bigint       DEFAULT NULL COMMENT '学校ID（空=全局）',
  `sort`                  int          DEFAULT 0 COMMENT '排序',
  `enabled`               tinyint(1)   DEFAULT 1 COMMENT '是否启用',
  `created_at`            bigint       NOT NULL COMMENT '创建时间',
  `updated_at`            bigint       NOT NULL COMMENT '更新时间',
  `deleted_at`            bigint       DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`),
  KEY `idx_status_sort` (`status`, `sort`),
  KEY `idx_school_id` (`school_id`),
  KEY `idx_start_time` (`start_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='活动表';

-- ============================================================================
-- 5.7 yunyu_compus_digital_activity_participant — 活动参与表
-- ============================================================================
DROP TABLE IF EXISTS `yunyu_compus_digital_activity_participant`;
CREATE TABLE `yunyu_compus_digital_activity_participant` (
  `id`          bigint      NOT NULL AUTO_INCREMENT COMMENT '主键',
  `activity_id` bigint      NOT NULL COMMENT '活动ID',
  `user_id`     bigint      NOT NULL COMMENT '用户ID',
  `status`      varchar(20) DEFAULT 'joined' COMMENT '状态：joined/cancelled',
  `joined_at`   bigint      NOT NULL COMMENT '参与时间',
  `created_at`  bigint      NOT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_activity_user` (`activity_id`, `user_id`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='活动参与表';

-- ============================================================================
-- 5.8 yunyu_compus_digital_notification — 站内通知表
-- ============================================================================
DROP TABLE IF EXISTS `yunyu_compus_digital_notification`;
CREATE TABLE `yunyu_compus_digital_notification` (
  `id`                  bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `receiver_id`         bigint       NOT NULL COMMENT '接收用户ID',
  `notify_type`         varchar(20)  NOT NULL COMMENT '类型：like/comment/reply/system/campus_change/report/post_moderated/post_rejected/post_recalled/comment_deleted',
  `title`               varchar(128) DEFAULT NULL COMMENT '标题',
  `content`             text         COMMENT '内容',
  `related_post_id`     bigint       DEFAULT NULL COMMENT '相关帖子ID',
  `related_comment_id`  bigint       DEFAULT NULL COMMENT '相关评论ID',
  `related_report_id`   bigint       DEFAULT NULL COMMENT '相关举报ID',
  `actor_id`            bigint       DEFAULT NULL COMMENT '操作人ID（点赞/评论/处理人/管理员）',
  `actor_name`          varchar(64)  DEFAULT NULL COMMENT '操作人昵称（文案点名用）',
  `biz_key`             varchar(64)  DEFAULT NULL COMMENT '业务幂等键，如 post_liked:{postId}:{actorId}',
  `is_read`             tinyint(1)   DEFAULT 0 COMMENT '是否已读',
  `read_at`             bigint       DEFAULT NULL COMMENT '阅读时间',
  `created_at`          bigint       NOT NULL COMMENT '创建时间',
  `deleted_at`          bigint       DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_receiver_biz` (`receiver_id`, `biz_key`),
  KEY `idx_receiver_read` (`receiver_id`, `is_read`, `created_at`),
  KEY `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='站内通知表';
-- 说明：biz_key 为 NULL 时 MySQL 唯一索引不判等，历史行/无幂等键的通知不受约束；
--       新通知一律带 biz_key，靠 uk_receiver_biz 兜底"同一动作只发一条"（比 Redis SET NX 更稳，跨重启/跨实例）。

-- ============================================================================
-- 5.8.1 yunyu_compus_digital_notification_dlq — 通知死信表
-- Streams 消费重投超过上限的消息归档到此，由定时任务重放 / 人工排查
-- ============================================================================
DROP TABLE IF EXISTS `yunyu_compus_digital_notification_dlq`;
CREATE TABLE `yunyu_compus_digital_notification_dlq` (
  `id`          bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `channel`     varchar(64)  NOT NULL COMMENT '原频道/stream',
  `payload`     json         DEFAULT NULL COMMENT '原始事件体',
  `error_msg`   varchar(512) DEFAULT NULL COMMENT '失败原因',
  `retry_count` int          DEFAULT 0 COMMENT '已重试次数',
  `created_at`  bigint       NOT NULL COMMENT '入队时间',
  PRIMARY KEY (`id`),
  KEY `idx_channel` (`channel`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='通知死信表';

-- ============================================================================
-- 5.8.2 yunyu_compus_digital_notification_broadcast — 平台公告表
-- 运营后台发布平台公告；school_id/campus_id 同时为空 = 全局公告，所有用户看到同一内容
-- school_id 有、campus_id 空 = 定向该校全部校区；两者都有 = 定向该校该校区
-- 注意：公告内容读取与列表合并逻辑由后端按需实现，本表仅负责存储公告本体
-- ============================================================================
DROP TABLE IF EXISTS `yunyu_compus_digital_notification_broadcast`;
CREATE TABLE `yunyu_compus_digital_notification_broadcast` (
  `id`          bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `title`       varchar(255) NOT NULL COMMENT '公告标题',
  `content`     longtext     COMMENT '公告内容（长文本）',
  `enabled`     tinyint(1)   DEFAULT 1 COMMENT '是否启用：1启用 0停用',
  `school_id`   bigint       DEFAULT NULL COMMENT '所属学校ID，空=全局公告',
  `campus_id`   bigint       DEFAULT NULL COMMENT '所属校区ID，空=不限定校区（配合school_id可定向该校全部校区）',
  `created_at`  bigint       NOT NULL COMMENT '创建时间',
  `updated_at`  bigint       DEFAULT NULL COMMENT '更新时间',
  `deleted_at`  bigint       DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`),
  KEY `idx_school_campus` (`school_id`, `campus_id`),
  KEY `idx_enabled` (`enabled`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='平台公告表';

-- ============================================================================
-- 5.9 yunyu_compus_digital_campus_guide — 校园指南内容表
-- 按学校+校区+模块配置校园指南
-- ============================================================================
DROP TABLE IF EXISTS `yunyu_compus_digital_campus_guide`;
CREATE TABLE `yunyu_compus_digital_campus_guide` (
  `id`          bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `school_id`   bigint       NOT NULL COMMENT '学校ID',
  `campus_id`   bigint       DEFAULT NULL COMMENT '校区ID',
  `module_key`  varchar(32)  NOT NULL COMMENT '模块：scenery/report/calendar/teaching/dorm/canteen',
  `title`       varchar(128) DEFAULT NULL COMMENT '内容标题',
  `summary`     varchar(512) DEFAULT NULL COMMENT '摘要',
  `content`     text         COMMENT '正文（富文本）',
  `cover_url`   varchar(512) DEFAULT NULL COMMENT '封面图',
  `images`      json         DEFAULT NULL COMMENT '详情图片',
  `source`      varchar(128) DEFAULT NULL COMMENT '信息来源',
  `checked_at`  bigint       DEFAULT NULL COMMENT '最后核对日期',
  `status`      varchar(20)  DEFAULT 'draft' COMMENT '状态：draft/published/disabled',
  `sort`        int          DEFAULT 0 COMMENT '排序',
  `created_at`  bigint       NOT NULL COMMENT '创建时间',
  `updated_at`  bigint       NOT NULL COMMENT '更新时间',
  `deleted_at`  bigint       DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`),
  KEY `idx_school_module` (`school_id`, `campus_id`, `module_key`, `status`),
  KEY `idx_school_id` (`school_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='校园指南内容表';

-- ============================================================================
-- 5.9.1 yunyu_compus_digital_banner — 首页运营轮播图
-- 实例级配置；仅内容向素材，无运营内容时首页整层隐藏
-- ============================================================================
DROP TABLE IF EXISTS `yunyu_compus_digital_banner`;
CREATE TABLE `yunyu_compus_digital_banner` (
  `id`         bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `title`      varchar(64)  NOT NULL COMMENT '轮播标题',
  `image_url`  varchar(512) NOT NULL COMMENT '轮播图地址',
  `link_url`   varchar(512) DEFAULT NULL COMMENT '点击跳转链接（可选）',
  `link_type`  varchar(16)  DEFAULT 'none' COMMENT '跳转类型：none无跳转/page小程序页面/post帖子详情/external外链',
  `sort`       int          DEFAULT 0 COMMENT '排序，越大越靠前',
  `enabled`    tinyint(1)   DEFAULT 1 COMMENT '是否启用：1启用/0停用，仅启用项进C端轮播',
  `created_at` bigint       NOT NULL COMMENT '创建时间',
  `updated_at` bigint       NOT NULL COMMENT '更新时间',
  `deleted_at` bigint       DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`),
  KEY `idx_enabled_sort` (`enabled`, `sort`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='首页运营轮播图表';

-- ============================================================================
-- 5.10 sysAll_config — 系统配置表
-- 系统全部配置单表（单例一行）：存储（本地/COS）、图片压缩、微信支付凭据、系统维护
-- 业务约定保留此表名，不套 yunyu 前缀
-- ============================================================================
DROP TABLE IF EXISTS `sysAll_config`;
CREATE TABLE `sysAll_config` (
  `id`                       bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `storage_type`             varchar(20)  DEFAULT 'local' COMMENT '存储类型：local/cos',
  `local_path`               varchar(256) DEFAULT NULL COMMENT '本地磁盘存储路径（local 模式必填）',
  `cos_secret_id`            varchar(128) DEFAULT NULL COMMENT '腾讯云COS SecretId（cos 模式必填）',
  `cos_secret_key`           varchar(256) DEFAULT NULL COMMENT '腾讯云COS SecretKey（cos 模式必填）',
  `cos_bucket`               varchar(128) DEFAULT NULL COMMENT 'COS Bucket 名称',
  `cos_region`               varchar(64)  DEFAULT NULL COMMENT 'COS 地域（如 ap-guangzhou）',
  `cos_domain`               varchar(256) DEFAULT NULL COMMENT 'COS 访问域名/链接',
  `image_compress_enabled`   tinyint(1)   DEFAULT 1 COMMENT '图片压缩开关（0关/1开）',
  `image_compress_quality`   int          DEFAULT 80 COMMENT '图片压缩质量（1-100）',
  `app_id`                   varchar(64)  DEFAULT NULL COMMENT '小程序 AppID',
  `app_secret`               text         COMMENT '小程序 AppSecret（AES-256-GCM 密文）',
  `pay_mch_id`               varchar(32)  DEFAULT NULL COMMENT '微信支付商户号',
  `pay_private_key`          text         COMMENT '商户API私钥（AES-256-GCM 密文）',
  `pay_public_key`           text         COMMENT '商户API公钥（AES-256-GCM 密文）',
  `pay_cert_id`              varchar(128) DEFAULT NULL COMMENT '商户证书ID（证书序列号）',
  `pay_api_v3_key`           text         COMMENT 'APIv3 密钥（AES-256-GCM 密文）',
  `pay_notify_url`           varchar(256) DEFAULT NULL COMMENT '微信支付回调 HTTPS 基址',
  `pay_refund_notify_url`    varchar(256) DEFAULT NULL COMMENT '微信退款回调完整 HTTPS 地址',
  `errand_commission_enabled` tinyint(1)   DEFAULT 1 COMMENT '跑腿平台手续费开关（1开/0关）；关闭后发布跑腿无手续费，发单人与骑手全款直付，平台仅中转担保',
  `errand_commission_rate`   int          DEFAULT 5 COMMENT '跑腿平台手续费率（百分比，下单时按价格比例收取）',
  `errand_coupon_waiver_enabled` tinyint(1) DEFAULT 0 COMMENT '跑腿优惠券免手续费开关（1开/0关，默认关，防任意 couponId 绕过平台手续费）',
  `ugc_text_check_enabled` tinyint(1) DEFAULT 1 COMMENT 'UGC 文本微信安全检测开关（1开/0关）',
  `ugc_image_check_enabled` tinyint(1) DEFAULT 1 COMMENT 'UGC 图片微信安全检测开关（1开/0关）',
  `maintenance_status`       tinyint(1)   DEFAULT 0 COMMENT '系统维护状态（0正常/1维护中）',
  `maintenance_notice`       varchar(512) DEFAULT NULL COMMENT '维护公告',
  `brand_name`              varchar(128) DEFAULT NULL COMMENT '小程序品牌名称',
  `logo_url`                varchar(512) DEFAULT NULL COMMENT '小程序 Logo 图标地址（图片 URL 或标识）',
  `created_at`               bigint       NOT NULL COMMENT '创建时间',
  `updated_at`               bigint       NOT NULL COMMENT '更新时间',
  `deleted_at`               bigint       DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统配置表（单例一行）';

-- ============================================================================
-- 5.11 yunyu_compus_digital_admin_user — 管理员表
-- ============================================================================
DROP TABLE IF EXISTS `yunyu_compus_digital_admin_user`;
CREATE TABLE `yunyu_compus_digital_admin_user` (
  `id`             bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `username`       varchar(64)  NOT NULL COMMENT '用户名',
  `password_hash`  varchar(128) NOT NULL COMMENT '密码哈希（bcrypt）',
  `display_name`   varchar(64)  DEFAULT NULL COMMENT '显示名',
  `role_id`        bigint       NOT NULL COMMENT '角色ID',
  `status`         varchar(20)  DEFAULT 'active' COMMENT '状态：active/disabled',
  `must_change_password` tinyint(1) DEFAULT 0 COMMENT '是否需要强制改密（种子管理员=1）',
  `last_login_at`  bigint       DEFAULT NULL COMMENT '最后登录',
  `created_at`     bigint       NOT NULL COMMENT '创建时间',
  `updated_at`     bigint       NOT NULL COMMENT '更新时间',
  `deleted_at`     bigint       DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`),
  KEY `idx_role_id` (`role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='管理员表';

-- ============================================================================
-- 5.12 yunyu_compus_digital_admin_role — 角色权限表
-- ============================================================================
DROP TABLE IF EXISTS `yunyu_compus_digital_admin_role`;
CREATE TABLE `yunyu_compus_digital_admin_role` (
  `id`          bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `role_key`    varchar(32)  NOT NULL COMMENT '角色标识',
  `role_name`   varchar(64)  NOT NULL COMMENT '角色名称',
  `description` varchar(256) DEFAULT '' COMMENT '描述',
  `permissions` json         NOT NULL COMMENT '权限菜单key数组',
  `is_system`   tinyint(1)   DEFAULT 0 COMMENT '是否内置（不可删）',
  `status`      varchar(20)  DEFAULT 'active' COMMENT '状态',
  `created_at`  bigint       NOT NULL COMMENT '创建时间',
  `updated_at`  bigint       NOT NULL COMMENT '更新时间',
  `deleted_at`  bigint       DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_key` (`role_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色权限表';

-- ============================================================================
-- 5.13 yunyu_compus_digital_system_operation_log — 系统操作日志表
-- AOP 自动采集管理员操作，审计留痕（只追加，不软删）
-- ============================================================================
DROP TABLE IF EXISTS `yunyu_compus_digital_system_operation_log`;
CREATE TABLE `yunyu_compus_digital_system_operation_log` (
  `id`              bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `module`          varchar(64)  DEFAULT 'other' COMMENT '模块',
  `action`          varchar(32)  DEFAULT 'other' COMMENT '操作类型',
  `description`     varchar(256) DEFAULT NULL COMMENT '描述',
  `target_id`       varchar(64)  DEFAULT NULL COMMENT '目标ID',
  `request_method`  varchar(10)  NOT NULL COMMENT '请求方法',
  `request_path`    varchar(512) NOT NULL COMMENT '请求路径',
  `request_params`  json         DEFAULT NULL COMMENT '请求参数（脱敏）',
  `response_code`   int          DEFAULT NULL COMMENT '响应码',
  `operator_id`     bigint       DEFAULT NULL COMMENT '操作人ID',
  `operator_name`   varchar(64)  DEFAULT NULL COMMENT '操作人',
  `client_ip`       varchar(64)  DEFAULT NULL COMMENT '客户端IP',
  `duration`        bigint       DEFAULT NULL COMMENT '耗时(ms)',
  `created_at`      bigint       NOT NULL COMMENT '操作时间',
  PRIMARY KEY (`id`),
  KEY `idx_module_created` (`module`, `created_at`),
  KEY `idx_operator` (`operator_id`, `created_at`),
  KEY `idx_target_id` (`target_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统操作日志表';

-- ============================================================================
-- 第六章 微信推送域（独立管理）
-- ============================================================================

-- ============================================================================
-- 6.1 yunyu_compus_digital_subscribe_template — 订阅消息模板表
-- ============================================================================
DROP TABLE IF EXISTS `yunyu_compus_digital_subscribe_template`;
CREATE TABLE `yunyu_compus_digital_subscribe_template` (
  `id`          bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `sub_type`    varchar(40)  NOT NULL COMMENT '业务类型标识',
  `template_id` varchar(64)  NOT NULL COMMENT '微信模板ID',
  `title`       varchar(128) DEFAULT NULL COMMENT '模板标题',
  `description` varchar(256) DEFAULT NULL COMMENT '说明',
  `enabled`     tinyint(1)   DEFAULT 1 COMMENT '是否启用',
  `created_at`  bigint       NOT NULL COMMENT '创建时间',
  `updated_at`  bigint       NOT NULL COMMENT '更新时间',
  `deleted_at`  bigint       DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sub_type` (`sub_type`),
  UNIQUE KEY `uk_template_id` (`template_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='订阅消息模板表';

-- ============================================================================
-- 6.2 yunyu_compus_digital_user_subscribe_log — 订阅消息发送日志表
-- 流水表（只追加）
-- ============================================================================
DROP TABLE IF EXISTS `yunyu_compus_digital_user_subscribe_log`;
CREATE TABLE `yunyu_compus_digital_user_subscribe_log` (
  `id`          bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`     bigint       NOT NULL COMMENT '用户ID',
  `sub_type`    varchar(40)  NOT NULL COMMENT '订阅类型',
  `template_id` varchar(64)  NOT NULL COMMENT '模板ID',
  `payload`     json         DEFAULT NULL COMMENT '推送数据',
  `send_status` varchar(16)  DEFAULT 'pending' COMMENT '状态：pending/success/failed/rejected',
  `errcode`     int          DEFAULT NULL COMMENT '微信错误码',
  `errmsg`      varchar(256) DEFAULT NULL COMMENT '微信错误信息',
  `sent_at`     bigint       DEFAULT NULL COMMENT '发送时间',
  `created_at`  bigint       NOT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_user_subtype` (`user_id`, `sub_type`, `created_at`),
  KEY `idx_send_status` (`send_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='订阅消息发送日志表';

-- ============================================================================
-- 6.3 yunyu_compus_digital_wecom_push_log — 企业微信推送日志表
-- 流水表（只追加），发送成功/失败/结果不确定隔离记录
-- ============================================================================
DROP TABLE IF EXISTS `yunyu_compus_digital_wecom_push_log`;
CREATE TABLE `yunyu_compus_digital_wecom_push_log` (
  `id`            bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `channel`       varchar(20)  NOT NULL COMMENT '渠道：wecom_pusher（机器人渠道已下线，保留历史取值）',
  `status`        varchar(20)  NOT NULL COMMENT '状态：success/failed/error',
  `post_id`       bigint       DEFAULT NULL COMMENT '帖子ID',
  `chat_id`       varchar(128) DEFAULT NULL COMMENT '群聊ID',
  `title`         varchar(128) DEFAULT NULL COMMENT '帖子标题',
  `error_message` varchar(512) DEFAULT NULL COMMENT '错误信息',
  `request_data`  json         DEFAULT NULL COMMENT '请求数据',
  `response_data` json         DEFAULT NULL COMMENT '响应数据',
  `created_at`    bigint       NOT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_channel_chat_post_status` (`channel`, `chat_id`, `post_id`, `status`),
  KEY `idx_post_id` (`post_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='企业微信推送日志表';

-- ============================================================================
-- 6.4 yunyu_compus_digital_wecom_push_group_binding — 企微推送群绑定表（水印）
-- 记录每个群聊的推送绑定关系与时间水印，新群不重推旧帖
-- ============================================================================
DROP TABLE IF EXISTS `yunyu_compus_digital_wecom_push_group_binding`;
CREATE TABLE `yunyu_compus_digital_wecom_push_group_binding` (
  `id`            bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `channel`       varchar(20)  DEFAULT 'wecom_pusher' COMMENT '推送渠道',
  `chat_id`       varchar(128) NOT NULL COMMENT '群名称/群ID',
  `school_id`     bigint       NOT NULL COMMENT '学校ID',
  `campus_id`     bigint       NOT NULL COMMENT '校区ID',
  `enabled`       tinyint(1)   DEFAULT 1 COMMENT '是否启用',
  `push_from_at`  bigint       NOT NULL COMMENT '仅推送此时间后创建的帖子（水印）',
  `created_at`    bigint       NOT NULL COMMENT '创建时间',
  `updated_at`    bigint       NOT NULL COMMENT '更新时间',
  `deleted_at`    bigint       DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_channel_chat_scope` (`channel`, `chat_id`, `school_id`, `campus_id`),
  KEY `idx_scope_enabled` (`channel`, `school_id`, `campus_id`, `enabled`),
  KEY `idx_push_from_at` (`push_from_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='企微推送群绑定表（水印）';
