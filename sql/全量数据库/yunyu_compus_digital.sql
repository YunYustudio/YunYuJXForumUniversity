/*
 Navicat Premium Data Transfer

 Source Server         : PC本地环境
 Source Server Type    : MySQL
 Source Server Version : 80046
 Source Host           : localhost:3306
 Source Schema         : yunyu_compus_digital

 Target Server Type    : MySQL
 Target Server Version : 80046
 File Encoding         : 65001

 Date: 21/08/2026 14:55:36
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- Table structure for sysall_config
-- ----------------------------
DROP TABLE IF EXISTS `sysall_config`;
CREATE TABLE `sysall_config`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `storage_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'local' COMMENT '存储类型：local/cos',
  `local_path` varchar(256) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '本地磁盘存储路径（local 模式必填）',
  `cos_secret_id` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '腾讯云COS SecretId（cos 模式必填）',
  `cos_secret_key` varchar(256) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '腾讯云COS SecretKey（cos 模式必填）',
  `cos_bucket` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT 'COS Bucket 名称',
  `cos_region` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT 'COS 地域（如 ap-guangzhou）',
  `cos_domain` varchar(256) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT 'COS 访问域名/链接',
  `image_compress_enabled` tinyint(1) NULL DEFAULT 1 COMMENT '图片压缩开关（0关/1开）',
  `image_compress_quality` int(0) NULL DEFAULT 80 COMMENT '图片压缩质量（1-100）',
  `app_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '小程序 AppID',
  `app_secret` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '小程序 AppSecret（AES-256-GCM 密文）',
  `pay_mch_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '微信支付商户号',
  `pay_private_key` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '商户API私钥（AES-256-GCM 密文）',
  `pay_public_key` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '商户API公钥（AES-256-GCM 密文）',
  `pay_cert_id` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '商户证书ID（证书序列号）',
  `pay_api_v3_key` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT 'APIv3 密钥（AES-256-GCM 密文）',
  `pay_notify_url` varchar(256) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '微信支付回调 HTTPS 基址',
  `pay_refund_notify_url` varchar(256) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '微信退款回调完整 HTTPS 地址',
  `errand_commission_enabled` tinyint(1) NULL DEFAULT 1 COMMENT '跑腿平台手续费开关（1开/0关）；关闭后发布跑腿无手续费，发单人与骑手全款直付，平台仅中转担保',
  `errand_commission_rate` int(0) NULL DEFAULT 5 COMMENT '跑腿平台手续费率（百分比）',
  `errand_coupon_waiver_enabled` tinyint(1) NULL DEFAULT 0 COMMENT '跑腿优惠券免手续费开关',
  `maintenance_status` tinyint(1) NULL DEFAULT 0 COMMENT '系统维护状态（0正常/1维护中）',
  `maintenance_notice` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '维护公告',
  `brand_name` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '小程序品牌名称',
  `logo_url` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '小程序 Logo 图标地址（图片 URL 或标识）',
  `ugc_text_check_enabled` tinyint(1) NULL DEFAULT 1 COMMENT '内容安全：文本检测开关（1开/0关，默认开）',
  `ugc_image_check_enabled` tinyint(1) NULL DEFAULT 1 COMMENT '内容安全：图片检测开关（1开/0关，默认开）',
  `created_at` bigint(0) NOT NULL COMMENT '创建时间',
  `updated_at` bigint(0) NOT NULL COMMENT '更新时间',
  `deleted_at` bigint(0) NULL DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 2 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '系统配置表（单例一行）' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of sysall_config
-- ----------------------------
INSERT INTO `sysall_config` VALUES (1, 'local', '', NULL, NULL, '', '', '', 1, 80, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 1, 5, 0, 0, '', NULL, '', 0, 0, 1787059217804, 1787281505648, NULL);

-- ----------------------------
-- Table structure for yunyu_compus_digital_activity
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_digital_activity`;
CREATE TABLE `yunyu_compus_digital_activity`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `title` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '活动标题',
  `subtitle` varchar(256) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '副标题',
  `cover_url` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '封面图',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '活动详情（富文本）',
  `activity_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'normal' COMMENT '类型：normal/checkin/vote/lottery',
  `start_time` bigint(0) NULL DEFAULT NULL COMMENT '开始时间',
  `end_time` bigint(0) NULL DEFAULT NULL COMMENT '结束时间',
  `location` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '地点',
  `max_participants` int(0) NULL DEFAULT 0 COMMENT '最大人数（0=不限）',
  `current_participants` int(0) NULL DEFAULT 0 COMMENT '当前人数',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'draft' COMMENT '状态：draft/published/ongoing/ended/cancelled',
  `reward_points` int(0) NULL DEFAULT 0 COMMENT '参与奖励积分',
  `school_id` bigint(0) NULL DEFAULT NULL COMMENT '学校ID（空=全局）',
  `sort` int(0) NULL DEFAULT 0 COMMENT '排序',
  `enabled` tinyint(1) NULL DEFAULT 1 COMMENT '是否启用',
  `created_at` bigint(0) NOT NULL COMMENT '创建时间',
  `updated_at` bigint(0) NOT NULL COMMENT '更新时间',
  `deleted_at` bigint(0) NULL DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_status_sort`(`status`, `sort`) USING BTREE,
  INDEX `idx_school_id`(`school_id`) USING BTREE,
  INDEX `idx_start_time`(`start_time`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '活动表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for yunyu_compus_digital_activity_participant
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_digital_activity_participant`;
CREATE TABLE `yunyu_compus_digital_activity_participant`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `activity_id` bigint(0) NOT NULL COMMENT '活动ID',
  `user_id` bigint(0) NOT NULL COMMENT '用户ID',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'joined' COMMENT '状态：joined/cancelled',
  `joined_at` bigint(0) NOT NULL COMMENT '参与时间',
  `created_at` bigint(0) NOT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_activity_user`(`activity_id`, `user_id`) USING BTREE,
  INDEX `idx_user_id`(`user_id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '活动参与表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for yunyu_compus_digital_admin_role
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_digital_admin_role`;
CREATE TABLE `yunyu_compus_digital_admin_role`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `role_key` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '角色标识',
  `role_name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '角色名称',
  `description` varchar(256) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '描述',
  `permissions` json NOT NULL COMMENT '权限菜单key数组',
  `is_system` tinyint(1) NULL DEFAULT 0 COMMENT '是否内置（不可删）',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'active' COMMENT '状态',
  `created_at` bigint(0) NOT NULL COMMENT '创建时间',
  `updated_at` bigint(0) NOT NULL COMMENT '更新时间',
  `deleted_at` bigint(0) NULL DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_role_key`(`role_key`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 6 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '角色权限表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of yunyu_compus_digital_admin_role
-- ----------------------------
INSERT INTO `yunyu_compus_digital_admin_role` VALUES (1, 'super_admin', '超级管理员', '拥有全部权限，可管理角色与管理员', '[\"*\"]', 1, 'active', 1787020678442, 1787020678442, NULL);
INSERT INTO `yunyu_compus_digital_admin_role` VALUES (2, 'admin', '系统管理员', '内容与运营全量管理，不可改角色权限', '[\"dashboard\", \"post:list\", \"post:audit\", \"comment:list\", \"comment:audit\", \"report:list\", \"report:handle\", \"user:list\", \"user:ban\", \"user:role\", \"errand:list\", \"errand:handle\", \"coupon:list\", \"coupon:edit\", \"activity:list\", \"activity:edit\", \"guide:list\", \"guide:edit\", \"broadcast:list\", \"broadcast:edit\", \"points:list\", \"config:view\", \"config:edit\", \"log:list\", \"admin:list\", \"admin:edit\", \"role:list\", \"role:edit\", \"banner:list\", \"banner:edit\"]', 1, 'active', 1787020678442, 1787225483151, NULL);
INSERT INTO `yunyu_compus_digital_admin_role` VALUES (3, 'operator', '运营', '营销与内容运营：优惠券/活动/指南/推送', '[\"dashboard\", \"post:list\", \"coupon:list\", \"coupon:edit\", \"activity:list\", \"activity:edit\", \"guide:list\", \"guide:edit\", \"push:list\", \"push:send\"]', 1, 'active', 1787020678442, 1787020678442, NULL);
INSERT INTO `yunyu_compus_digital_admin_role` VALUES (4, 'auditor', '审核员', '只做内容审核与举报处理', '[\"dashboard\", \"post:list\", \"post:audit\", \"comment:list\", \"comment:audit\", \"report:list\", \"report:handle\"]', 1, 'active', 1787020678442, 1787020678442, NULL);
INSERT INTO `yunyu_compus_digital_admin_role` VALUES (5, 'campus_admin', '校区管理员', '限定校区范围内的内容与活动管理', '[\"dashboard\", \"post:list\", \"post:audit\", \"report:list\", \"report:handle\", \"activity:list\", \"activity:edit\", \"guide:list\", \"guide:edit\"]', 1, 'active', 1787020678442, 1787020678442, NULL);

-- ----------------------------
-- Table structure for yunyu_compus_digital_admin_user
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_digital_admin_user`;
CREATE TABLE `yunyu_compus_digital_admin_user`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `username` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '用户名',
  `password_hash` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '密码哈希（bcrypt）',
  `display_name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '显示名',
  `role_id` bigint(0) NOT NULL COMMENT '角色ID',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'active' COMMENT '状态：active/disabled',
  `must_change_password` tinyint(1) NULL DEFAULT 0 COMMENT '是否需要强制改密（种子管理员=1）',
  `last_login_at` bigint(0) NULL DEFAULT NULL COMMENT '最后登录',
  `created_at` bigint(0) NOT NULL COMMENT '创建时间',
  `updated_at` bigint(0) NOT NULL COMMENT '更新时间',
  `deleted_at` bigint(0) NULL DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_username`(`username`) USING BTREE,
  INDEX `idx_role_id`(`role_id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 3 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '管理员表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of yunyu_compus_digital_admin_user
-- ----------------------------
INSERT INTO `yunyu_compus_digital_admin_user` VALUES (1, 'admin', '$2a$10$50Xe8hk.NMq9YBFClS3Ur.ImZIn47ve4w0jH3zHAhBgBluFquPzqu', '超级管理员', 1, 'active', 0, 1787288766151, 1787020678442, 1787288766151, NULL);
INSERT INTO `yunyu_compus_digital_admin_user` VALUES (2, 'operator', '$2a$10$w8ohQ4HTa8ZQ5BqKNslzwudIJAGuOjqbVS9R3A0c2eu8riQKKkjwm', '运营专员', 3, 'active', 1, NULL, 1787020678442, 1787020678442, NULL);

-- ----------------------------
-- Table structure for yunyu_compus_digital_banner
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_digital_banner`;
CREATE TABLE `yunyu_compus_digital_banner`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `title` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '轮播标题',
  `image_url` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '轮播图地址',
  `link_url` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '点击跳转链接（可选）',
  `link_type` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'none' COMMENT '跳转类型：none无跳转/page小程序页面/post帖子详情/external外链',
  `sort` int(0) NULL DEFAULT 0 COMMENT '排序，越大越靠前',
  `enabled` tinyint(1) NULL DEFAULT 1 COMMENT '是否启用：1启用/0停用，仅启用项进C端轮播',
  `created_at` bigint(0) NOT NULL COMMENT '创建时间',
  `updated_at` bigint(0) NOT NULL COMMENT '更新时间',
  `deleted_at` bigint(0) NULL DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_enabled_sort`(`enabled`, `sort`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 2 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '首页运营轮播图表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of yunyu_compus_digital_banner
-- ----------------------------
INSERT INTO `yunyu_compus_digital_banner` VALUES (1, '南大论坛开放了', '/uploads/2026/08/nan南大_20260820193209_fed16d1b.png', '/pages/hot-list/hot-list', 'page', 0, 1, 1787225537156, 1787225537156, NULL);
INSERT INTO `yunyu_compus_digital_banner` VALUES (2, '跑腿功能上线了', '/uploads/2026/08/校园跑腿_20260820193237_6c3c78c2.png', '/pages/errand/errand', 'page', 0, 1, 1787225562384, 1787225562384, NULL);

-- ----------------------------
-- Table structure for yunyu_compus_digital_campus_guide
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_digital_campus_guide`;
CREATE TABLE `yunyu_compus_digital_campus_guide`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `school_id` bigint(0) NOT NULL COMMENT '学校ID',
  `campus_id` bigint(0) NULL DEFAULT NULL COMMENT '校区ID',
  `module_key` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '模块：scenery/report/calendar/teaching/dorm/canteen',
  `title` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '内容标题',
  `summary` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '摘要',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '正文（富文本）',
  `cover_url` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '封面图',
  `images` json NULL COMMENT '详情图片',
  `source` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '信息来源',
  `checked_at` bigint(0) NULL DEFAULT NULL COMMENT '最后核对日期',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'draft' COMMENT '状态：draft/published/disabled',
  `sort` int(0) NULL DEFAULT 0 COMMENT '排序',
  `created_at` bigint(0) NOT NULL COMMENT '创建时间',
  `updated_at` bigint(0) NOT NULL COMMENT '更新时间',
  `deleted_at` bigint(0) NULL DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_school_module`(`school_id`, `campus_id`, `module_key`, `status`) USING BTREE,
  INDEX `idx_school_id`(`school_id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '校园指南内容表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for yunyu_compus_digital_coupon_template
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_digital_coupon_template`;
CREATE TABLE `yunyu_compus_digital_coupon_template`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '券名称',
  `coupon_type` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '类型：fixed-满减/percent-折扣/free-免单',
  `discount_fen` int(0) NULL DEFAULT NULL COMMENT '优惠金额(分)',
  `discount_pct` int(0) NULL DEFAULT NULL COMMENT '折扣比例(%)',
  `min_order_fen` int(0) NULL DEFAULT 0 COMMENT '最低订单金额(分)',
  `max_discount_fen` int(0) NULL DEFAULT NULL COMMENT '最大优惠(分)',
  `total_count` int(0) NULL DEFAULT 0 COMMENT '发放总量（0=不限）',
  `claimed_count` int(0) NULL DEFAULT 0 COMMENT '已领取',
  `used_count` int(0) NULL DEFAULT 0 COMMENT '已使用',
  `per_user_limit` int(0) NULL DEFAULT 1 COMMENT '每人限领',
  `points_required` int(0) NULL DEFAULT 100 COMMENT '兑换所需积分',
  `scope` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'errand' COMMENT '范围：errand/all',
  `start_time` bigint(0) NULL DEFAULT NULL COMMENT '生效时间',
  `end_time` bigint(0) NULL DEFAULT NULL COMMENT '失效时间',
  `status` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'active' COMMENT '状态：active/paused/ended',
  `description` varchar(256) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '使用说明',
  `created_at` bigint(0) NOT NULL COMMENT '创建时间',
  `updated_at` bigint(0) NOT NULL COMMENT '更新时间',
  `deleted_at` bigint(0) NULL DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_status_time`(`status`, `start_time`, `end_time`) USING BTREE,
  INDEX `idx_scope`(`scope`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '优惠券模板表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for yunyu_compus_digital_notification
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_digital_notification`;
CREATE TABLE `yunyu_compus_digital_notification`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `receiver_id` bigint(0) NOT NULL COMMENT '接收用户ID',
  `notify_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '类型：like/comment/reply/system/campus_change/report/post_moderated/post_rejected/post_recalled/comment_deleted',
  `title` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '标题',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '内容',
  `related_post_id` bigint(0) NULL DEFAULT NULL COMMENT '相关帖子ID',
  `related_comment_id` bigint(0) NULL DEFAULT NULL COMMENT '相关评论ID',
  `related_report_id` bigint(0) NULL DEFAULT NULL COMMENT '相关举报ID',
  `actor_id` bigint(0) NULL DEFAULT NULL COMMENT '操作人ID（点赞/评论/处理人/管理员）',
  `actor_name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '操作人昵称（文案点名用）',
  `biz_key` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '业务幂等键，如 post_liked:{postId}:{actorId}',
  `is_read` tinyint(1) NULL DEFAULT 0 COMMENT '是否已读',
  `read_at` bigint(0) NULL DEFAULT NULL COMMENT '阅读时间',
  `created_at` bigint(0) NOT NULL COMMENT '创建时间',
  `deleted_at` bigint(0) NULL DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_receiver_biz`(`receiver_id`, `biz_key`) USING BTREE,
  INDEX `idx_receiver_read`(`receiver_id`, `is_read`, `created_at`) USING BTREE,
  INDEX `idx_created_at`(`created_at`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '站内通知表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for yunyu_compus_digital_notification_broadcast
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_digital_notification_broadcast`;
CREATE TABLE `yunyu_compus_digital_notification_broadcast`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `title` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '公告标题',
  `content` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '公告内容（长文本）',
  `enabled` tinyint(1) NULL DEFAULT 1 COMMENT '是否启用：1启用 0停用',
  `school_id` bigint(0) NULL DEFAULT NULL COMMENT '所属学校ID，空=全局公告',
  `campus_id` bigint(0) NULL DEFAULT NULL COMMENT '所属校区ID，空=不限定校区（配合school_id可定向该校全部校区）',
  `created_at` bigint(0) NOT NULL COMMENT '创建时间',
  `updated_at` bigint(0) NULL DEFAULT NULL COMMENT '更新时间',
  `deleted_at` bigint(0) NULL DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_school_campus`(`school_id`, `campus_id`) USING BTREE,
  INDEX `idx_enabled`(`enabled`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 2 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '平台公告表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of yunyu_compus_digital_notification_broadcast
-- ----------------------------
INSERT INTO `yunyu_compus_digital_notification_broadcast` VALUES (1, '南大论坛开放了', '请大家文明发帖，理性发言，欢迎共建良好的校园论坛氛围。', 1, NULL, NULL, 1787272847100, 1787272847100, NULL);

-- ----------------------------
-- Table structure for yunyu_compus_digital_notification_dlq
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_digital_notification_dlq`;
CREATE TABLE `yunyu_compus_digital_notification_dlq`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `channel` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '原频道/stream',
  `payload` json NULL COMMENT '原始事件体',
  `error_msg` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '失败原因',
  `retry_count` int(0) NULL DEFAULT 0 COMMENT '已重试次数',
  `created_at` bigint(0) NOT NULL COMMENT '入队时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_channel`(`channel`, `created_at`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '通知死信表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for yunyu_compus_digital_points_account
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_digital_points_account`;
CREATE TABLE `yunyu_compus_digital_points_account`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` bigint(0) NOT NULL COMMENT '用户ID（一人一行）',
  `total_earned` int(0) NULL DEFAULT 0 COMMENT '累计获得',
  `total_spent` int(0) NULL DEFAULT 0 COMMENT '累计消耗',
  `balance` int(0) NULL DEFAULT 0 COMMENT '当前余额',
  `frozen` int(0) NULL DEFAULT 0 COMMENT '冻结积分（兑换中）',
  `version` int(0) NULL DEFAULT 0 COMMENT '乐观锁',
  `source_system` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'miniapp' COMMENT '来源系统',
  `created_at` bigint(0) NOT NULL COMMENT '创建时间',
  `updated_at` bigint(0) NOT NULL COMMENT '更新时间',
  `deleted_at` bigint(0) NULL DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_user_id`(`user_id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '积分账户表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for yunyu_compus_digital_points_record
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_digital_points_record`;
CREATE TABLE `yunyu_compus_digital_points_record`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` bigint(0) NOT NULL COMMENT '用户ID',
  `type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '类型：earn/spend/freeze/unfreeze/expire/admin_adjust',
  `source` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '来源：checkin/post/comment/exchange_coupon/reward等',
  `amount` int(0) NOT NULL COMMENT '变动量（正增负减）',
  `balance_after` int(0) NOT NULL COMMENT '变动后余额',
  `description` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '描述',
  `ref_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '关联业务ID',
  `expiry_time` bigint(0) NULL DEFAULT NULL COMMENT '到期时间（null=永不过期）',
  `expired` tinyint(1) NULL DEFAULT 0 COMMENT '是否已过期',
  `created_at` bigint(0) NOT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_user_created`(`user_id`, `created_at`) USING BTREE,
  INDEX `idx_source`(`source`) USING BTREE,
  INDEX `idx_expiry`(`expired`, `expiry_time`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '积分明细表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for yunyu_compus_digital_qr_config
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_digital_qr_config`;
CREATE TABLE `yunyu_compus_digital_qr_config`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT,
  `qr_type` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `school_id` bigint(0) NULL DEFAULT NULL,
  `campus_id` bigint(0) NULL DEFAULT NULL,
  `qr_image_url` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `description` varchar(256) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `sort` int(0) NULL DEFAULT 0,
  `enabled` tinyint(1) NULL DEFAULT 1,
  `created_at` bigint(0) NOT NULL,
  `updated_at` bigint(0) NULL DEFAULT NULL,
  `deleted_at` bigint(0) NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_qr_type_school_campus`(`qr_type`, `school_id`, `campus_id`) USING BTREE,
  INDEX `idx_qr_type_enabled`(`qr_type`, `enabled`) USING BTREE,
  INDEX `idx_school_campus`(`school_id`, `campus_id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '通用二维码配置表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of yunyu_compus_digital_qr_config
-- ----------------------------
INSERT INTO `yunyu_compus_digital_qr_config` VALUES (1, 'forum_group', '南昌大学论坛群', 2, 1, '/uploads/2026/08/yunyuLogo_compressed_20260821125619_580465c9.png', '加群获取更多资讯吧', 0, 1, 1787288191720, 1787288191720, NULL);

-- ----------------------------
-- Table structure for yunyu_compus_digital_subscribe_template
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_digital_subscribe_template`;
CREATE TABLE `yunyu_compus_digital_subscribe_template`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `sub_type` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '业务类型标识',
  `template_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '微信模板ID',
  `title` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '模板标题',
  `description` varchar(256) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '说明',
  `enabled` tinyint(1) NULL DEFAULT 1 COMMENT '是否启用',
  `created_at` bigint(0) NOT NULL COMMENT '创建时间',
  `updated_at` bigint(0) NOT NULL COMMENT '更新时间',
  `deleted_at` bigint(0) NULL DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_sub_type`(`sub_type`) USING BTREE,
  UNIQUE INDEX `uk_template_id`(`template_id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '订阅消息模板表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for yunyu_compus_digital_system_operation_log
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_digital_system_operation_log`;
CREATE TABLE `yunyu_compus_digital_system_operation_log`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `module` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'other' COMMENT '模块',
  `action` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'other' COMMENT '操作类型',
  `description` varchar(256) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '描述',
  `target_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '目标ID',
  `request_method` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '请求方法',
  `request_path` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '请求路径',
  `request_params` json NULL COMMENT '请求参数（脱敏）',
  `response_code` int(0) NULL DEFAULT NULL COMMENT '响应码',
  `operator_id` bigint(0) NULL DEFAULT NULL COMMENT '操作人ID',
  `operator_name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '操作人',
  `client_ip` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '客户端IP',
  `duration` bigint(0) NULL DEFAULT NULL COMMENT '耗时(ms)',
  `created_at` bigint(0) NOT NULL COMMENT '操作时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_module_created`(`module`, `created_at`) USING BTREE,
  INDEX `idx_operator`(`operator_id`, `created_at`) USING BTREE,
  INDEX `idx_target_id`(`target_id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 39 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '系统操作日志表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of yunyu_compus_digital_system_operation_log
-- ----------------------------
INSERT INTO `yunyu_compus_digital_system_operation_log` VALUES (1, 'admin', 'login', '管理员登录', NULL, 'POST', '/api/admin/login', '[{\"password\": \"***\", \"username\": \"admin\"}]', 1, NULL, NULL, '0:0:0:0:0:0:0:1', 152, 1787143656822);
INSERT INTO `yunyu_compus_digital_system_operation_log` VALUES (2, 'admin', 'login', '管理员登录', NULL, 'POST', '/api/admin/login', '[{\"password\": \"***\", \"username\": \"admin\"}]', 1, NULL, NULL, '127.0.0.1', 102, 1787143733366);
INSERT INTO `yunyu_compus_digital_system_operation_log` VALUES (3, 'admin', 'login', '管理员登录', NULL, 'POST', '/api/admin/login', '[{\"password\": \"***\", \"username\": \"admin\"}]', 1, NULL, NULL, '127.0.0.1', 179, 1787149689432);
INSERT INTO `yunyu_compus_digital_system_operation_log` VALUES (4, 'admin', 'login', '管理员登录', NULL, 'POST', '/api/admin/login', '[{\"password\": \"***\", \"username\": \"admin\"}]', 1, NULL, NULL, '127.0.0.1', 128, 1787149696545);
INSERT INTO `yunyu_compus_digital_system_operation_log` VALUES (5, 'admin', 'login', '管理员登录', NULL, 'POST', '/api/admin/login', '[{\"password\": \"***\", \"username\": \"admin\"}]', 1, NULL, NULL, '127.0.0.1', 135, 1787149701257);
INSERT INTO `yunyu_compus_digital_system_operation_log` VALUES (6, 'admin', 'login', '管理员登录', NULL, 'POST', '/api/admin/login', '[{\"password\": \"***\", \"username\": \"admin\"}]', 1, NULL, NULL, '127.0.0.1', 325, 1787149715634);
INSERT INTO `yunyu_compus_digital_system_operation_log` VALUES (7, 'admin', 'login', '管理员登录', NULL, 'POST', '/api/admin/login', '[{\"password\": \"***\", \"username\": \"admin\"}]', 0, NULL, NULL, '127.0.0.1', 572, 1787149800185);
INSERT INTO `yunyu_compus_digital_system_operation_log` VALUES (8, 'admin', 'login', '管理员登录', NULL, 'POST', '/api/admin/login', '[{\"password\": \"***\", \"username\": \"admin\"}]', 0, NULL, NULL, '127.0.0.1', 100, 1787149817720);
INSERT INTO `yunyu_compus_digital_system_operation_log` VALUES (9, 'admin', 'login', '管理员登录', NULL, 'POST', '/api/admin/login', '[{\"password\": \"***\", \"username\": \"admin\"}]', 0, NULL, NULL, '127.0.0.1', 542, 1787151360328);
INSERT INTO `yunyu_compus_digital_system_operation_log` VALUES (10, 'admin', 'login', '管理员登录', NULL, 'POST', '/api/admin/login', '[{\"password\": \"***\", \"username\": \"admin\"}]', 0, NULL, NULL, '127.0.0.1', 124, 1787151364673);
INSERT INTO `yunyu_compus_digital_system_operation_log` VALUES (11, 'admin', 'login', '管理员登录', NULL, 'POST', '/api/admin/login', '[{\"password\": \"***\", \"username\": \"admin\"}]', 0, NULL, NULL, '127.0.0.1', 104, 1787151371809);
INSERT INTO `yunyu_compus_digital_system_operation_log` VALUES (12, 'admin', 'login', '管理员登录', NULL, 'POST', '/api/admin/login', '[{\"password\": \"***\", \"username\": \"admin\"}]', 1, 1, 'admin', '127.0.0.1', 231, 1787151579490);
INSERT INTO `yunyu_compus_digital_system_operation_log` VALUES (13, 'admin', 'login', '管理员登录', NULL, 'POST', '/api/admin/login', '[{\"password\": \"***\", \"username\": \"admin\"}]', 0, NULL, NULL, '127.0.0.1', 128, 1787151591934);
INSERT INTO `yunyu_compus_digital_system_operation_log` VALUES (14, 'admin', 'login', '管理员登录', NULL, 'POST', '/api/admin/login', '[{\"password\": \"***\", \"username\": \"admin\"}]', 0, NULL, NULL, '127.0.0.1', 235, 1787151866179);
INSERT INTO `yunyu_compus_digital_system_operation_log` VALUES (15, 'admin', 'login', '管理员登录', NULL, 'POST', '/api/admin/login', '[{\"password\": \"***\", \"username\": \"admin\"}]', 0, NULL, NULL, '127.0.0.1', 96, 1787151889596);
INSERT INTO `yunyu_compus_digital_system_operation_log` VALUES (16, 'admin', 'update', '修改本人密码', NULL, 'PUT', '/api/admin/password', '[1, {\"newPassword\": \"***\", \"oldPassword\": \"***\"}]', 0, 1, 'admin', '127.0.0.1', 169, 1787152149690);
INSERT INTO `yunyu_compus_digital_system_operation_log` VALUES (17, 'admin', 'login', '管理员登录', NULL, 'POST', '/api/admin/login', '[{\"password\": \"***\", \"username\": \"admin\"}]', 0, NULL, NULL, '127.0.0.1', 94, 1787152155624);
INSERT INTO `yunyu_compus_digital_system_operation_log` VALUES (18, 'admin', 'login', '管理员登录', NULL, 'POST', '/api/admin/login', '[{\"password\": \"***\", \"username\": \"admin\"}]', 0, NULL, NULL, '127.0.0.1', 315, 1787160239321);
INSERT INTO `yunyu_compus_digital_system_operation_log` VALUES (19, 'admin', 'login', '管理员登录', NULL, 'POST', '/api/admin/login', '[{\"password\": \"***\", \"username\": \"admin\"}]', 0, NULL, NULL, '127.0.0.1', 138, 1787162423970);
INSERT INTO `yunyu_compus_digital_system_operation_log` VALUES (20, 'admin', 'login', '管理员登录', NULL, 'POST', '/api/admin/login', '[{\"password\": \"***\", \"username\": \"admin\"}]', 0, NULL, NULL, '127.0.0.1', 130, 1787185527229);
INSERT INTO `yunyu_compus_digital_system_operation_log` VALUES (21, 'admin', 'login', '管理员登录', NULL, 'POST', '/api/admin/login', '[{\"password\": \"***\", \"username\": \"admin\"}]', 0, NULL, NULL, '127.0.0.1', 254, 1787197372931);
INSERT INTO `yunyu_compus_digital_system_operation_log` VALUES (22, 'admin', 'login', '管理员登录', NULL, 'POST', '/api/admin/login', '[{\"password\": \"***\", \"username\": \"admin\"}]', 0, NULL, NULL, '127.0.0.1', 143, 1787205411515);
INSERT INTO `yunyu_compus_digital_system_operation_log` VALUES (23, 'admin', 'login', '管理员登录', NULL, 'POST', '/api/admin/login', '[{\"password\": \"***\", \"username\": \"admin\"}]', 0, NULL, NULL, '127.0.0.1', 302, 1787211088912);
INSERT INTO `yunyu_compus_digital_system_operation_log` VALUES (24, 'admin', 'login', '管理员登录', NULL, 'POST', '/api/admin/login', '[{\"password\": \"***\", \"username\": \"admin\"}]', 0, NULL, NULL, '127.0.0.1', 354, 1787218747847);
INSERT INTO `yunyu_compus_digital_system_operation_log` VALUES (25, 'admin', 'login', '管理员登录', NULL, 'POST', '/api/admin/login', '[{\"password\": \"***\", \"username\": \"admin\"}]', 0, NULL, NULL, '127.0.0.1', 100, 1787221699398);
INSERT INTO `yunyu_compus_digital_system_operation_log` VALUES (26, 'banner', 'create', '新建轮播图', NULL, 'POST', '/api/admin/banner', '[{\"sort\": 0, \"title\": \"南大\", \"enabled\": true, \"linkUrl\": \"\", \"imageUrl\": \"/uploads/2026/08/nan南大_20260820191437_88cb1028.png\", \"linkType\": \"none\"}]', 1, 1, 'admin', '127.0.0.1', 30, 1787224515042);
INSERT INTO `yunyu_compus_digital_system_operation_log` VALUES (27, 'banner', 'create', '新建轮播图', NULL, 'POST', '/api/admin/banner', '[{\"sort\": 0, \"title\": \"南大\", \"enabled\": true, \"linkUrl\": \"\", \"imageUrl\": \"/uploads/2026/08/nan南大_20260820191437_88cb1028.png\", \"linkType\": \"none\"}]', 1, 1, 'admin', '127.0.0.1', 7, 1787224518095);
INSERT INTO `yunyu_compus_digital_system_operation_log` VALUES (28, 'banner', 'create', '新建轮播图', NULL, 'POST', '/api/admin/banner', '[{\"sort\": 0, \"title\": \"南大\", \"enabled\": true, \"linkUrl\": \"\", \"imageUrl\": \"/uploads/2026/08/nan南大_20260820191437_88cb1028.png\", \"linkType\": \"none\"}]', 1, 1, 'admin', '127.0.0.1', 4, 1787224529172);
INSERT INTO `yunyu_compus_digital_system_operation_log` VALUES (29, 'banner', 'create', '新建轮播图', NULL, 'POST', '/api/admin/banner', '[{\"sort\": 0, \"title\": \"南大论坛开放了\", \"enabled\": true, \"linkUrl\": \"/pages/hot-list/hot-list\", \"imageUrl\": \"/uploads/2026/08/nan南大_20260820193209_fed16d1b.png\", \"linkType\": \"page\"}]', 0, 1, 'admin', '127.0.0.1', 14, 1787225537168);
INSERT INTO `yunyu_compus_digital_system_operation_log` VALUES (30, 'banner', 'create', '新建轮播图', NULL, 'POST', '/api/admin/banner', '[{\"sort\": 0, \"title\": \"跑腿功能上线了\", \"enabled\": true, \"linkUrl\": \"/pages/errand/errand\", \"imageUrl\": \"/uploads/2026/08/校园跑腿_20260820193237_6c3c78c2.png\", \"linkType\": \"page\"}]', 0, 1, 'admin', '127.0.0.1', 9, 1787225562391);
INSERT INTO `yunyu_compus_digital_system_operation_log` VALUES (31, 'admin', 'login', '管理员登录', NULL, 'POST', '/api/admin/login', '[{\"password\": \"***\", \"username\": \"admin\"}]', 0, NULL, NULL, '127.0.0.1', 260, 1787233916046);
INSERT INTO `yunyu_compus_digital_system_operation_log` VALUES (32, 'admin', 'login', '管理员登录', NULL, 'POST', '/api/admin/login', '[{\"password\": \"***\", \"username\": \"admin\"}]', 0, NULL, NULL, '127.0.0.1', 695, 1787272574425);
INSERT INTO `yunyu_compus_digital_system_operation_log` VALUES (33, 'broadcast', 'create', '新建公告', NULL, 'POST', '/api/admin/notifications/broadcast', '[1, {\"title\": \"南大论坛开放了\", \"content\": \"请大家文明发帖，理性发言，欢迎共建良好的校园论坛氛围。\", \"enabled\": true}]', 0, 1, 'admin', '127.0.0.1', 8, 1787272847107);
INSERT INTO `yunyu_compus_digital_system_operation_log` VALUES (34, 'admin', 'login', '管理员登录', NULL, 'POST', '/api/admin/login', '[{\"password\": \"***\", \"username\": \"admin\"}]', 0, NULL, NULL, '127.0.0.1', 241, 1787280944828);
INSERT INTO `yunyu_compus_digital_system_operation_log` VALUES (35, 'sysconfig', 'update', '维护系统配置', NULL, 'PUT', '/api/admin/config', '[{\"appId\": \"\", \"logoUrl\": \"\", \"payMchId\": \"\", \"brandName\": \"\", \"cosBucket\": \"\", \"cosDomain\": \"\", \"cosRegion\": \"\", \"localPath\": \"\", \"payCertId\": \"\", \"storageType\": \"local\", \"payNotifyUrl\": \"\", \"maintenanceNotice\": \"\", \"maintenanceStatus\": false, \"payRefundNotifyUrl\": \"\", \"ugcTextCheckEnabled\": false, \"errandCommissionRate\": 5, \"imageCompressEnabled\": true, \"imageCompressQuality\": 80, \"ugcImageCheckEnabled\": false, \"errandCommissionEnabled\": true, \"errandCouponWaiverEnabled\": false}]', 0, 1, 'admin', '127.0.0.1', 26, 1787281505679);
INSERT INTO `yunyu_compus_digital_system_operation_log` VALUES (36, 'admin', 'login', '管理员登录', NULL, 'POST', '/api/admin/login', '[{\"password\": \"***\", \"username\": \"admin\"}]', 0, NULL, NULL, '127.0.0.1', 150, 1787288162199);
INSERT INTO `yunyu_compus_digital_system_operation_log` VALUES (37, 'qr-config', 'create', 'create', NULL, 'POST', '/api/admin/qr-config', '[{\"name\": \"南昌大学论坛群\", \"sort\": 0, \"qrType\": \"forum_group\", \"enabled\": true, \"campusId\": 1, \"schoolId\": 2, \"qrImageUrl\": \"/uploads/2026/08/yunyuLogo_compressed_20260821125619_580465c9.png\", \"description\": \"加群获取更多资讯吧\"}]', 0, 1, 'admin', '127.0.0.1', 9, 1787288191731);
INSERT INTO `yunyu_compus_digital_system_operation_log` VALUES (38, 'admin', 'login', '管理员登录', NULL, 'POST', '/api/admin/login', '[{\"password\": \"***\", \"username\": \"admin\"}]', 0, NULL, NULL, '127.0.0.1', 118, 1787288766186);

-- ----------------------------
-- Table structure for yunyu_compus_digital_user_checkin
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_digital_user_checkin`;
CREATE TABLE `yunyu_compus_digital_user_checkin`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` bigint(0) NOT NULL COMMENT '用户ID',
  `checkin_date` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '签到日期(yyyy-MM-dd)',
  `streak_days` int(0) NULL DEFAULT 1 COMMENT '连续天数',
  `created_at` bigint(0) NOT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_user_date`(`user_id`, `checkin_date`) USING BTREE,
  INDEX `idx_user_id`(`user_id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '签到表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for yunyu_compus_digital_user_coupon
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_digital_user_coupon`;
CREATE TABLE `yunyu_compus_digital_user_coupon`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` bigint(0) NOT NULL COMMENT '用户ID',
  `template_id` bigint(0) NOT NULL COMMENT '模板ID',
  `status` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'available' COMMENT '状态：available/used/expired',
  `order_id` bigint(0) NULL DEFAULT NULL COMMENT '使用订单ID',
  `received_at` bigint(0) NULL DEFAULT NULL COMMENT '领取时间',
  `used_at` bigint(0) NULL DEFAULT NULL COMMENT '使用时间',
  `expired_at` bigint(0) NULL DEFAULT NULL COMMENT '过期时间',
  `created_at` bigint(0) NOT NULL COMMENT '创建时间',
  `updated_at` bigint(0) NOT NULL COMMENT '更新时间',
  `deleted_at` bigint(0) NULL DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_user_status`(`user_id`, `status`) USING BTREE,
  INDEX `idx_template_id`(`template_id`) USING BTREE,
  INDEX `idx_expired_at`(`expired_at`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '用户优惠券表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for yunyu_compus_digital_user_subscribe_log
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_digital_user_subscribe_log`;
CREATE TABLE `yunyu_compus_digital_user_subscribe_log`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` bigint(0) NOT NULL COMMENT '用户ID',
  `sub_type` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '订阅类型',
  `template_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '模板ID',
  `payload` json NULL COMMENT '推送数据',
  `send_status` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'pending' COMMENT '状态：pending/success/failed/rejected',
  `errcode` int(0) NULL DEFAULT NULL COMMENT '微信错误码',
  `errmsg` varchar(256) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '微信错误信息',
  `sent_at` bigint(0) NULL DEFAULT NULL COMMENT '发送时间',
  `created_at` bigint(0) NOT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_user_subtype`(`user_id`, `sub_type`, `created_at`) USING BTREE,
  INDEX `idx_send_status`(`send_status`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '订阅消息发送日志表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for yunyu_compus_digital_wecom_push_group_binding
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_digital_wecom_push_group_binding`;
CREATE TABLE `yunyu_compus_digital_wecom_push_group_binding`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `channel` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'wecom_pusher' COMMENT '推送渠道',
  `chat_id` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '群名称/群ID',
  `school_id` bigint(0) NOT NULL COMMENT '学校ID',
  `campus_id` bigint(0) NOT NULL COMMENT '校区ID',
  `enabled` tinyint(1) NULL DEFAULT 1 COMMENT '是否启用',
  `push_from_at` bigint(0) NOT NULL COMMENT '仅推送此时间后创建的帖子（水印）',
  `created_at` bigint(0) NOT NULL COMMENT '创建时间',
  `updated_at` bigint(0) NOT NULL COMMENT '更新时间',
  `deleted_at` bigint(0) NULL DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_channel_chat_scope`(`channel`, `chat_id`, `school_id`, `campus_id`) USING BTREE,
  INDEX `idx_scope_enabled`(`channel`, `school_id`, `campus_id`, `enabled`) USING BTREE,
  INDEX `idx_push_from_at`(`push_from_at`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '企微推送群绑定表（水印）' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for yunyu_compus_digital_wecom_push_log
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_digital_wecom_push_log`;
CREATE TABLE `yunyu_compus_digital_wecom_push_log`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `channel` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '渠道：wecom_pusher（机器人渠道已下线，保留历史取值）',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '状态：success/failed/error',
  `post_id` bigint(0) NULL DEFAULT NULL COMMENT '帖子ID',
  `chat_id` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '群聊ID',
  `title` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '帖子标题',
  `error_message` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '错误信息',
  `request_data` json NULL COMMENT '请求数据',
  `response_data` json NULL COMMENT '响应数据',
  `created_at` bigint(0) NOT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_channel_chat_post_status`(`channel`, `chat_id`, `post_id`, `status`) USING BTREE,
  INDEX `idx_post_id`(`post_id`) USING BTREE,
  INDEX `idx_status`(`status`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '企业微信推送日志表' ROW_FORMAT = Dynamic;

SET FOREIGN_KEY_CHECKS = 1;
