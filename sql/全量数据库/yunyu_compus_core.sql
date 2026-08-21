/*
 Navicat Premium Data Transfer

 Source Server         : 111.XX1.21.XXXX
 Source Server Type    : MySQL
 Source Server Version : 80029
 Source Host           : 111.231.21.103:3306
 Source Schema         : yunyu_compus_core

 Target Server Type    : MySQL
 Target Server Version : 80029
 File Encoding         : 65001

 Date: 21/08/2026 18:31:50
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- Table structure for yunyu_compus_core_board
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_core_board`;
CREATE TABLE `yunyu_compus_core_board`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `title` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '板块标题',
  `description` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '板块描述',
  `board_key` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '板块标识key',
  `icon` varchar(256) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '图标URL',
  `color` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '主题色',
  `cover` varchar(256) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '封面URL',
  `sort` int(0) NULL DEFAULT 0 COMMENT '排序',
  `enabled` tinyint(1) NULL DEFAULT 1 COMMENT '是否启用',
  `created_at` bigint(0) NOT NULL COMMENT '创建时间',
  `updated_at` bigint(0) NOT NULL COMMENT '更新时间',
  `deleted_at` bigint(0) NULL DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_board_key`(`board_key`) USING BTREE,
  INDEX `idx_sort`(`sort`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 7 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '板块表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of yunyu_compus_core_board
-- ----------------------------
INSERT INTO `yunyu_compus_core_board` VALUES (1, '新鲜事', '分享校园里的新消息与日常见闻', 'fresh_news', 'fresh-news.svg', '#2B7A8F', '', 10, 1, 1787218650709, 1787218983743, NULL);
INSERT INTO `yunyu_compus_core_board` VALUES (2, '吐槽产品', '交流产品体验、建议与改进意见', 'product_feedback', 'product-feedback.svg', '#D97706', NULL, 20, 1, 1787218650709, 1787218650709, NULL);
INSERT INTO `yunyu_compus_core_board` VALUES (3, '失物招领', '发布失物信息，帮助物品回到主人身边', 'lost_and_found', 'lost-and-found.svg', '#2563EB', NULL, 30, 1, 1787218650709, 1787218650709, NULL);
INSERT INTO `yunyu_compus_core_board` VALUES (4, '二手交易', '校内闲置物品发布与交易交流', 'secondhand_market', 'secondhand-market.svg', '#059669', NULL, 40, 1, 1787218650709, 1787218650709, NULL);
INSERT INTO `yunyu_compus_core_board` VALUES (5, '表白墙', '记录心意、感谢与校园里的温暖瞬间', 'confession_wall', 'confession-wall.svg', '#DB2777', '', 50, 1, 1787218650709, 1787219003355, NULL);
INSERT INTO `yunyu_compus_core_board` VALUES (6, '打听求助', '面向同学发布问题、求助与经验咨询', 'help_and_advice', 'help-and-advice.svg', '#7C3AED', '', 60, 1, 1787218650709, 1787219002790, NULL);

-- ----------------------------
-- Table structure for yunyu_compus_core_campus
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_core_campus`;
CREATE TABLE `yunyu_compus_core_campus`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `school_id` bigint(0) NOT NULL COMMENT '学校ID（外键）',
  `name` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '校区名称',
  `location` varchar(256) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '地理位置',
  `latitude` decimal(10, 7) NULL DEFAULT NULL COMMENT '纬度(gcj02)',
  `longitude` decimal(10, 7) NULL DEFAULT NULL COMMENT '经度(gcj02)',
  `runner_service_qr` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '跑腿客服二维码',
  `sort` int(0) NULL DEFAULT 0 COMMENT '排序',
  `enabled` tinyint(1) NULL DEFAULT 1 COMMENT '是否启用',
  `created_at` bigint(0) NOT NULL COMMENT '创建时间',
  `updated_at` bigint(0) NOT NULL COMMENT '更新时间',
  `deleted_at` bigint(0) NULL DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_school_name`(`school_id`, `name`) USING BTREE,
  INDEX `idx_school_id`(`school_id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 5 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '校区表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of yunyu_compus_core_campus
-- ----------------------------
INSERT INTO `yunyu_compus_core_campus` VALUES (1, 2, '前湖校区（主校区）', '江西省南昌市红谷滩区学府大道999号', NULL, NULL, NULL, 1, 1, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_campus` VALUES (2, 2, '青山湖校区', '江西省南昌市青山湖区南京东路235号', NULL, NULL, NULL, 2, 1, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_campus` VALUES (3, 2, '东湖校区', '江西省南昌市东湖区八一大道461号', NULL, NULL, NULL, 3, 1, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_campus` VALUES (4, 2, '鄱阳湖校区', '江西省九江市共青城市南湖大道465号', NULL, NULL, NULL, 4, 1, 1787236258000, 1787236258000, NULL);

-- ----------------------------
-- Table structure for yunyu_compus_core_college
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_core_college`;
CREATE TABLE `yunyu_compus_core_college`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `school_id` bigint(0) NOT NULL COMMENT '学校ID',
  `name` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '院系名称',
  `sort` int(0) NULL DEFAULT 0 COMMENT '排序',
  `created_at` bigint(0) NOT NULL COMMENT '创建时间',
  `updated_at` bigint(0) NOT NULL COMMENT '更新时间',
  `deleted_at` bigint(0) NULL DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_college_name`(`school_id`, `name`) USING BTREE,
  INDEX `idx_school_id`(`school_id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 22 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '院系表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of yunyu_compus_core_college
-- ----------------------------
INSERT INTO `yunyu_compus_core_college` VALUES (1, 2, '人文学院', 1, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_college` VALUES (2, 2, '新闻与传播学院', 2, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_college` VALUES (3, 2, '外国语学院', 3, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_college` VALUES (4, 2, '艺术学院', 4, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_college` VALUES (5, 2, '建筑与设计学院', 5, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_college` VALUES (6, 2, '法学院', 6, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_college` VALUES (7, 2, '公共政策与管理学院', 7, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_college` VALUES (8, 2, '经济管理学院', 8, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_college` VALUES (9, 2, '旅游学院', 9, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_college` VALUES (10, 2, '体育学院', 10, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_college` VALUES (11, 2, '物理与材料学院', 11, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_college` VALUES (12, 2, '化学化工学院', 12, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_college` VALUES (13, 2, '生命科学学院', 13, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_college` VALUES (14, 2, '食品学院', 14, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_college` VALUES (15, 2, '资源与环境学院', 15, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_college` VALUES (16, 2, '先进制造学院', 16, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_college` VALUES (17, 2, '工程建设学院', 17, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_college` VALUES (18, 2, '信息工程学院', 18, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_college` VALUES (19, 2, '数学与计算机学院', 19, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_college` VALUES (20, 2, '软件学院', 20, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_college` VALUES (21, 2, '江西医学院', 21, 1787236258000, 1787236258000, NULL);

-- ----------------------------
-- Table structure for yunyu_compus_core_comment
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_core_comment`;
CREATE TABLE `yunyu_compus_core_comment`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `post_id` bigint(0) NOT NULL COMMENT '帖子ID',
  `parent_id` bigint(0) NULL DEFAULT NULL COMMENT '父评论ID',
  `root_id` bigint(0) NULL DEFAULT NULL COMMENT '根评论ID',
  `reply_to_user_id` bigint(0) NULL DEFAULT NULL COMMENT '回复用户ID',
  `author_id` bigint(0) NOT NULL COMMENT '作者用户ID',
  `content` varchar(1024) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '评论内容',
  `like_count` int(0) NULL DEFAULT 0 COMMENT '点赞数',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'active' COMMENT '状态：active/deleted',
  `audit_status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'pass' COMMENT '内容安全状态',
  `moderated_by` bigint(0) NULL DEFAULT NULL COMMENT '管理员处理人ID',
  `moderation_reason` varchar(256) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '处理原因',
  `source_system` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'miniapp' COMMENT '来源系统',
  `created_at` bigint(0) NOT NULL COMMENT '创建时间',
  `updated_at` bigint(0) NOT NULL COMMENT '更新时间',
  `deleted_at` bigint(0) NULL DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_post_status`(`post_id`, `status`) USING BTREE,
  INDEX `idx_root_id`(`root_id`) USING BTREE,
  INDEX `idx_author_created`(`author_id`, `created_at`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '评论表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of yunyu_compus_core_comment
-- ----------------------------
INSERT INTO `yunyu_compus_core_comment` VALUES (1, 3, NULL, NULL, NULL, 12, '中转站还是好用的', 0, 'active', 'pass', NULL, NULL, 'miniapp', 1787307039462, 1787307039462, NULL);
INSERT INTO `yunyu_compus_core_comment` VALUES (2, 3, 1, 1, 12, 12, '还行', 0, 'active', 'pass', NULL, NULL, 'miniapp', 1787307303448, 1787307303448, NULL);

-- ----------------------------
-- Table structure for yunyu_compus_core_comment_like
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_core_comment_like`;
CREATE TABLE `yunyu_compus_core_comment_like`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `comment_id` bigint(0) NOT NULL COMMENT '评论ID',
  `post_id` bigint(0) NOT NULL COMMENT '帖子ID',
  `user_id` bigint(0) NOT NULL COMMENT '用户ID',
  `created_at` bigint(0) NOT NULL COMMENT '点赞时间',
  `deleted_at` bigint(0) NULL DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_comment_user`(`comment_id`, `user_id`) USING BTREE,
  INDEX `idx_post_id`(`post_id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '评论点赞表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for yunyu_compus_core_content_filter_rule
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_core_content_filter_rule`;
CREATE TABLE `yunyu_compus_core_content_filter_rule`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '规则名称（中文命名，如\"防广告引流关键词\"）',
  `rule_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'keyword' COMMENT '规则类型：keyword-关键词匹配, regex-正则匹配',
  `pattern` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '匹配模式（关键词/前缀/正则内容，按 rule_type 解释）',
  `action` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'block' COMMENT '处理动作：block-拦截, replace-替换, review-标记待审',
  `mask_text` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '替换文本（action=replace 时生效）',
  `scope` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'all' COMMENT '应用范围：post-帖子, comment-评论, all-全部',
  `enabled` tinyint(1) NULL DEFAULT 1 COMMENT '是否启用',
  `hit_count` int(0) NULL DEFAULT 0 COMMENT '命中次数统计',
  `sort_order` int(0) NULL DEFAULT 100 COMMENT '优先级（越小越高）',
  `created_at` bigint(0) NOT NULL COMMENT '创建时间',
  `updated_at` bigint(0) NOT NULL COMMENT '更新时间',
  `deleted_at` bigint(0) NULL DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_enabled_sort`(`enabled`, `sort_order`) USING BTREE,
  INDEX `idx_scope`(`scope`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 4 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '内容过滤规则表（UGC 关键词过滤引擎）' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of yunyu_compus_core_content_filter_rule
-- ----------------------------
INSERT INTO `yunyu_compus_core_content_filter_rule` VALUES (1, '防广告引流-联系方式', 'regex', '(微信|vx|VX|QQ|企鹅)?[：: ]?[0-9]{5,11}', 'block', NULL, 'all', 1, 0, 10, 1787122680872, 1787122680872, NULL);
INSERT INTO `yunyu_compus_core_content_filter_rule` VALUES (2, '防广告引流-网址', 'regex', '(https?://|www\\.)[a-zA-Z0-9._~:/?#\\[\\]@!$&\'()*+,;=%-]+', 'block', NULL, 'all', 1, 0, 20, 1787122680872, 1787122680872, NULL);
INSERT INTO `yunyu_compus_core_content_filter_rule` VALUES (3, '防违规词-人身攻击', 'keyword', '傻逼', 'replace', '**', 'comment', 1, 0, 30, 1787122680872, 1787122680872, NULL);

-- ----------------------------
-- Table structure for yunyu_compus_core_errand_order
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_core_errand_order`;
CREATE TABLE `yunyu_compus_core_errand_order`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_no` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '订单编号（业务唯一）',
  `title` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '任务标题',
  `type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '跑腿类型：FETCH=代取 / SEND=代送 / HELP=代办',
  `price_fen` int(0) NOT NULL COMMENT '赏金(分)',
  `commission_fen` int(0) NULL DEFAULT 0 COMMENT '平台手续费(分)',
  `total_pay_fen` int(0) NULL DEFAULT NULL COMMENT '发单人实付(分)=price+commission',
  `pickup` varchar(256) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '取件地点',
  `delivery` varchar(256) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '送达地点',
  `pickup_latitude` decimal(10, 7) NULL DEFAULT NULL COMMENT '取件纬度(gcj02)',
  `pickup_longitude` decimal(10, 7) NULL DEFAULT NULL COMMENT '取件经度(gcj02)',
  `delivery_latitude` decimal(10, 7) NULL DEFAULT NULL COMMENT '送达纬度(gcj02)',
  `delivery_longitude` decimal(10, 7) NULL DEFAULT NULL COMMENT '送达经度(gcj02)',
  `detail` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '任务详情',
  `school_id` bigint(0) NOT NULL COMMENT '学校ID',
  `campus_id` bigint(0) NULL DEFAULT NULL COMMENT '校区ID',
  `publisher_id` bigint(0) NOT NULL COMMENT '发布人用户ID',
  `publisher_name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '发布人昵称（冗余快照）',
  `runner_id` bigint(0) NULL DEFAULT NULL COMMENT '接单人用户ID',
  `runner_name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '接单人昵称（冗余快照）',
  `status` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '状态：pending_payment/waiting_runner/accepted/in_progress/waiting_confirm/transfer_processing/completed/cancelled',
  `cancel_reason` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '取消原因',
  `created_at` bigint(0) NOT NULL COMMENT '创建时间',
  `deadline_at` bigint(0) NULL DEFAULT NULL COMMENT '接单截止时间',
  `paid_at` bigint(0) NULL DEFAULT NULL COMMENT '支付时间',
  `accepted_at` bigint(0) NULL DEFAULT NULL COMMENT '接单时间',
  `delivered_at` bigint(0) NULL DEFAULT NULL COMMENT '送达时间',
  `confirmed_at` bigint(0) NULL DEFAULT NULL COMMENT '确认时间',
  `settled_at` bigint(0) NULL DEFAULT NULL COMMENT '结算时间',
  `updated_at` bigint(0) NOT NULL COMMENT '更新时间',
  `deleted_at` bigint(0) NULL DEFAULT NULL COMMENT '软删除时间',
  `payment_status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'pending' COMMENT '支付状态：pending/success/refunded',
  `payment_out_trade_no` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '商户订单号',
  `payment_transaction_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '微信支付交易号',
  `transfer_status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'none' COMMENT '转账状态：none/ACCEPTED/SUCCESS/FAILED/CANCELLED',
  `transfer_out_bill_no` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '转账商户单号',
  `transfer_bill_no` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '转账微信单号',
  `transfer_fail_reason` varchar(256) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '转账失败原因',
  `refund_status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'none' COMMENT '退款状态：none/pending/SUCCESS/CLOSED/ABNORMAL',
  `refund_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '微信退款单号',
  `out_refund_no` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '商户退款单号（out_refund_no）',
  `refund_fen` int(0) NULL DEFAULT NULL COMMENT '退款金额(分)',
  `refund_reason` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '退款原因',
  `refund_fail_reason` varchar(256) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '退款失败/异常原因',
  `refund_success_at` bigint(0) NULL DEFAULT NULL COMMENT '退款成功时间',
  `runner_compensation_fen` int(0) NULL DEFAULT NULL COMMENT '跑腿员违约金补偿(分)',
  `cancel_penalty_pct` int(0) NULL DEFAULT NULL COMMENT '取消违约金比例(%)',
  `cancel_free_secs` int(0) NULL DEFAULT NULL COMMENT '免费取消时限(秒)',
  `complete_timeout_mins` int(0) NULL DEFAULT NULL COMMENT '完成超时上限(分钟)',
  `delivery_radius_meters` int(0) NULL DEFAULT NULL COMMENT '配送范围(米)',
  `coupon_id` bigint(0) NULL DEFAULT NULL COMMENT '使用优惠券ID',
  `finish_remark` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '完成备注',
  `finish_images` json NULL COMMENT '完成凭证图片',
  `rating` tinyint(0) NULL DEFAULT NULL COMMENT '评价评分(1-5)',
  `review_content` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '评价内容',
  `reviewed_at` bigint(0) NULL DEFAULT NULL COMMENT '评价时间',
  `source_system` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'miniapp' COMMENT '来源系统',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_order_no`(`order_no`) USING BTREE,
  INDEX `idx_school_campus_status`(`school_id`, `campus_id`, `status`) USING BTREE,
  INDEX `idx_publisher`(`publisher_id`, `created_at`) USING BTREE,
  INDEX `idx_runner`(`runner_id`, `created_at`) USING BTREE,
  INDEX `idx_payment_out_trade_no`(`payment_out_trade_no`) USING BTREE,
  INDEX `idx_transfer_out_bill_no`(`transfer_out_bill_no`) USING BTREE,
  INDEX `idx_deadline_status`(`deadline_at`, `status`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '跑腿订单表（核心交易表）' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for yunyu_compus_core_errand_review
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_core_errand_review`;
CREATE TABLE `yunyu_compus_core_errand_review`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_id` bigint(0) NOT NULL COMMENT '订单ID（每订单一条）',
  `publisher_id` bigint(0) NOT NULL COMMENT '评价人用户ID',
  `runner_id` bigint(0) NOT NULL COMMENT '被评价跑腿员ID',
  `overall_rating` tinyint(0) NOT NULL COMMENT '综合评分（数值 1-5，应用层校验范围）',
  `speed_rating` tinyint(0) NULL DEFAULT NULL COMMENT '速度评分（数值 1-5）',
  `attitude_rating` tinyint(0) NULL DEFAULT NULL COMMENT '态度评分（数值 1-5）',
  `integrity_rating` tinyint(0) NULL DEFAULT NULL COMMENT '物品完好评分（数值 1-5）',
  `content` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '评价内容',
  `images` json NULL COMMENT '评价图片',
  `anonymous` tinyint(1) NULL DEFAULT 1 COMMENT '是否匿名',
  `runner_reply` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '跑腿员回复',
  `runner_replied_at` bigint(0) NULL DEFAULT NULL COMMENT '回复时间',
  `audit_status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'pass' COMMENT '内容安全状态',
  `created_at` bigint(0) NOT NULL COMMENT '创建时间',
  `updated_at` bigint(0) NOT NULL COMMENT '更新时间',
  `deleted_at` bigint(0) NULL DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_order_id`(`order_id`) USING BTREE,
  INDEX `idx_runner_id`(`runner_id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '跑腿评价表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for yunyu_compus_core_major
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_core_major`;
CREATE TABLE `yunyu_compus_core_major`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `college_id` bigint(0) NOT NULL COMMENT '院系ID',
  `name` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '专业名称',
  `sort` int(0) NULL DEFAULT 0 COMMENT '排序',
  `created_at` bigint(0) NOT NULL COMMENT '创建时间',
  `updated_at` bigint(0) NOT NULL COMMENT '更新时间',
  `deleted_at` bigint(0) NULL DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_college_name`(`college_id`, `name`) USING BTREE,
  INDEX `idx_college_id`(`college_id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 138 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '专业表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of yunyu_compus_core_major
-- ----------------------------
INSERT INTO `yunyu_compus_core_major` VALUES (1, 1, '哲学', 1, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (2, 1, '汉语言文学', 2, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (3, 1, '汉语国际教育', 3, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (4, 1, '历史学', 4, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (5, 1, '档案学', 5, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (6, 2, '新闻学', 1, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (7, 2, '广播电视学', 2, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (8, 2, '广告学', 3, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (9, 2, '播音与主持艺术', 4, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (10, 2, '戏剧影视文学', 5, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (11, 2, '广播电视编导', 6, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (12, 3, '英语', 1, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (13, 3, '俄语', 2, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (14, 3, '德语', 3, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (15, 3, '法语', 4, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (16, 3, '日语', 5, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (17, 3, '西班牙语', 6, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (18, 3, '翻译', 7, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (19, 4, '音乐学', 1, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (20, 4, '舞蹈学', 2, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (21, 4, '表演', 3, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (22, 4, '绘画', 4, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (23, 4, '动画', 5, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (24, 5, '工业设计', 1, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (25, 5, '环境设计', 2, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (26, 5, '建筑学（五年制）', 3, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (27, 5, '城乡规划（五年制）', 4, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (28, 5, '视觉传达设计', 5, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (29, 5, '产品设计', 6, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (30, 5, '服装与服饰设计', 7, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (31, 5, '艺术设计学', 8, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (32, 5, '工程管理', 9, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (33, 6, '法学', 1, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (34, 6, '知识产权', 2, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (35, 7, '社会学', 1, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (36, 7, '行政管理', 2, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (37, 7, '人力资源管理', 3, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (38, 7, '应用心理学', 4, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (39, 7, '管理科学', 5, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (40, 7, '电子商务', 6, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (41, 7, '信息管理与信息系统', 7, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (42, 7, '社会工作', 8, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (43, 7, '公共事业管理', 9, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (44, 7, '公共关系学', 10, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (45, 7, '劳动与社会保障', 11, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (46, 7, '物流管理', 12, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (47, 8, '经济学', 1, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (48, 8, '金融学', 2, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (49, 8, '工商管理', 3, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (50, 8, '会计学', 4, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (51, 8, '工业工程', 5, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (52, 8, '数字经济', 6, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (53, 8, '经济统计学', 7, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (54, 8, '国际经济与贸易', 8, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (55, 8, '国际商务', 9, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (56, 8, '市场营销', 10, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (57, 8, '财务管理', 11, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (58, 9, '旅游管理', 1, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (59, 9, '会展经济与管理', 2, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (60, 9, '文化产业管理', 3, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (61, 10, '体育教育', 1, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (62, 10, '运动训练', 2, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (63, 10, '教育学', 3, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (64, 11, '物理学', 1, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (65, 11, '应用物理学', 2, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (66, 11, '材料科学与工程', 3, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (67, 11, '高分子材料与工程', 4, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (68, 11, '光电信息科学与工程', 5, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (69, 11, '材料物理', 6, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (70, 11, '新能源材料与器件', 7, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (71, 12, '化学', 1, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (72, 12, '应用化学', 2, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (73, 12, '化学工程与工艺', 3, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (74, 12, '制药工程', 4, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (75, 13, '生物科学', 1, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (76, 13, '生物技术', 2, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (77, 13, '生态学', 3, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (78, 13, '水产养殖学', 4, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (79, 14, '食品科学与工程', 1, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (80, 14, '食品质量与安全', 2, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (81, 14, '生物工程', 3, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (82, 14, '食品营养与健康', 4, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (83, 15, '过程装备与控制工程', 1, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (84, 15, '环境工程', 2, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (85, 15, '给排水科学与工程', 3, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (86, 15, '资源循环科学与工程', 4, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (87, 15, '环境科学与工程', 5, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (88, 15, '环境科学', 6, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (89, 15, '安全工程', 7, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (90, 16, '机械设计制造及其自动化', 1, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (91, 16, '材料成型及控制工程', 2, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (92, 16, '能源与动力工程', 3, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (93, 16, '智能制造工程', 4, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (94, 16, '测控技术与仪器', 5, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (95, 16, '车辆工程', 6, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (96, 17, '土木工程', 1, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (97, 17, '建筑环境与能源应用工程', 2, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (98, 17, '水利水电工程', 3, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (99, 17, '工程力学', 4, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (100, 17, '智能建造', 5, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (101, 18, '电气工程及其自动化', 1, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (102, 18, '电子信息工程', 2, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (103, 18, '通信工程', 3, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (104, 18, '自动化', 4, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (105, 18, '人工智能', 5, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (106, 18, '生物医学工程', 6, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (107, 19, '计算机科学与技术', 1, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (108, 19, '数据科学与大数据技术', 2, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (109, 19, '数学与应用数学', 3, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (110, 19, '信息与计算科学', 4, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (111, 19, '金融数学', 5, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (112, 19, '物联网工程', 6, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (113, 19, '网络工程', 7, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (114, 19, '数字媒体技术', 8, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (115, 20, '软件工程', 1, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (116, 20, '网络空间安全', 2, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (117, 20, '信息安全', 3, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (118, 21, '基础医学（五年）', 1, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (119, 21, '临床医学（五年）', 2, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (120, 21, '麻醉学（五年）', 3, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (121, 21, '医学影像学（五年）', 4, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (122, 21, '眼视光医学（五年）', 5, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (123, 21, '口腔医学（五年）', 6, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (124, 21, '预防医学（五年）', 7, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (125, 21, '药学', 8, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (126, 21, '医学检验技术', 9, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (127, 21, '护理学', 10, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (128, 21, '康复治疗学', 11, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (129, 21, '临床药学（五年）', 12, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (130, 21, '智能医学工程', 13, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (131, 21, '老年医学与健康', 14, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (132, 21, '儿科学（五年）', 15, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (133, 21, '医学影像技术', 16, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (134, 21, '眼视光学', 17, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (135, 21, '卫生检验与检疫', 18, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (136, 21, '临床医学精准医学方向（五年）', 19, 1787236258000, 1787236258000, NULL);
INSERT INTO `yunyu_compus_core_major` VALUES (137, 21, '生物医药数据科学', 20, 1787236258000, 1787236258000, NULL);

-- ----------------------------
-- Table structure for yunyu_compus_core_payment_order
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_core_payment_order`;
CREATE TABLE `yunyu_compus_core_payment_order`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `payment_no` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '支付单内部号（业务侧展示用，yf+雪花）',
  `out_trade_no` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '微信商户订单号（全局唯一，1:1 绑定一笔支付）',
  `business_type` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '业务类型：errand-跑腿, member-会员, recharge-充值, mall-商城',
  `business_id` bigint(0) NULL DEFAULT NULL COMMENT '业务单ID（如 errand_order.id）',
  `payer_user_id` bigint(0) NULL DEFAULT NULL COMMENT '支付人用户ID',
  `payer_openid` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '支付人 openid',
  `channel` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'wechat' COMMENT '支付通道：wechat',
  `amount_fen` int(0) NOT NULL COMMENT '订单金额（分）',
  `currency` varchar(8) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'CNY' COMMENT '币种',
  `description` varchar(127) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '商品描述',
  `attach` varchar(256) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '附加数据（回传，存 businessType:businessId）',
  `status` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'created' COMMENT '支付单状态：created-已创建, paying-下单成功待支付, paid-已支付, closed-已关闭, refunding-退款中, refunded-已退款',
  `transaction_id` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '微信支付流水号',
  `paid_at` bigint(0) NULL DEFAULT NULL COMMENT '支付成功时间',
  `expire_at` bigint(0) NULL DEFAULT NULL COMMENT '订单失效时间（超时未付自动关单）',
  `refunded_fen` int(0) NULL DEFAULT 0 COMMENT '已退款金额（分，累计）',
  `last_error` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '最近一次通道错误（排查用）',
  `created_at` bigint(0) NOT NULL COMMENT '创建时间',
  `updated_at` bigint(0) NOT NULL COMMENT '更新时间',
  `deleted_at` bigint(0) NULL DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_out_trade_no`(`out_trade_no`) USING BTREE,
  UNIQUE INDEX `uk_payment_no`(`payment_no`) USING BTREE,
  INDEX `idx_business`(`business_type`, `business_id`) USING BTREE,
  INDEX `idx_payer`(`payer_user_id`, `created_at`) USING BTREE,
  INDEX `idx_status_created`(`status`, `created_at`) USING BTREE,
  INDEX `idx_transaction_id`(`transaction_id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '统一支付单（支付中心台账）' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for yunyu_compus_core_payment_refund
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_core_payment_refund`;
CREATE TABLE `yunyu_compus_core_payment_refund`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `refund_no` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '退款单内部号（业务侧展示用）',
  `payment_order_id` bigint(0) NOT NULL COMMENT '关联支付单 id',
  `out_trade_no` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '原支付商户订单号',
  `out_refund_no` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '微信商户退款单号（全局唯一）',
  `business_type` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '业务类型（冗余，便于统计）',
  `business_id` bigint(0) NULL DEFAULT NULL COMMENT '业务单ID',
  `user_id` bigint(0) NULL DEFAULT NULL COMMENT '退款用户ID',
  `total_fen` int(0) NOT NULL COMMENT '原订单金额（分，微信强校验）',
  `refund_fen` int(0) NOT NULL COMMENT '本次退款金额（分）',
  `reason` varchar(80) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '退款原因',
  `status` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'processing' COMMENT '退款状态：processing-退款中, success-成功, closed-已关闭, abnormal-异常',
  `refund_id` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '微信退款单号',
  `success_at` bigint(0) NULL DEFAULT NULL COMMENT '退款成功时间',
  `fail_reason` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '失败原因',
  `created_at` bigint(0) NOT NULL COMMENT '创建时间',
  `updated_at` bigint(0) NOT NULL COMMENT '更新时间',
  `deleted_at` bigint(0) NULL DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_out_refund_no`(`out_refund_no`) USING BTREE,
  UNIQUE INDEX `uk_refund_no`(`refund_no`) USING BTREE,
  INDEX `idx_payment_order`(`payment_order_id`) USING BTREE,
  INDEX `idx_out_trade`(`out_trade_no`) USING BTREE,
  INDEX `idx_status_created`(`status`, `created_at`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '退款单台账' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for yunyu_compus_core_payment_transfer
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_core_payment_transfer`;
CREATE TABLE `yunyu_compus_core_payment_transfer`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `transfer_no` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '转账单内部号（业务侧展示用）',
  `out_bill_no` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '微信商户转账单号（全局唯一）',
  `business_type` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '业务类型（如 errand）',
  `business_id` bigint(0) NULL DEFAULT NULL COMMENT '业务单ID（如 errand_order.id）',
  `payer_user_id` bigint(0) NULL DEFAULT NULL COMMENT '平台商户号（固定）',
  `payee_user_id` bigint(0) NULL DEFAULT NULL COMMENT '收款人用户ID',
  `payee_openid` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '收款人 openid',
  `amount_fen` int(0) NOT NULL COMMENT '转账金额（分）',
  `remark` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '转账备注（用户可见）',
  `scene_id` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '转账场景 ID',
  `status` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'accepted' COMMENT '转账状态：accepted-已受理, processing-转账中, waiting_user_confirm-待用户确认, success-成功, failed-失败, cancelled-已撤销',
  `transfer_bill_no` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '微信转账单号',
  `package_info` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '跳转用户确认收款页的封装信息（前端 wx.requestMerchantTransfer 使用）',
  `fail_reason` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '失败原因',
  `success_at` bigint(0) NULL DEFAULT NULL COMMENT '转账成功时间',
  `created_at` bigint(0) NOT NULL COMMENT '创建时间',
  `updated_at` bigint(0) NOT NULL COMMENT '更新时间',
  `deleted_at` bigint(0) NULL DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_out_bill_no`(`out_bill_no`) USING BTREE,
  UNIQUE INDEX `uk_transfer_no`(`transfer_no`) USING BTREE,
  INDEX `idx_business`(`business_type`, `business_id`) USING BTREE,
  INDEX `idx_payee`(`payee_user_id`, `created_at`) USING BTREE,
  INDEX `idx_status_created`(`status`, `created_at`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '商家转账台账' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for yunyu_compus_core_post
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_core_post`;
CREATE TABLE `yunyu_compus_core_post`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `board_id` bigint(0) NULL DEFAULT NULL COMMENT '板块ID',
  `author_id` bigint(0) NOT NULL COMMENT '作者用户ID',
  `school_id` bigint(0) NULL DEFAULT NULL COMMENT '学校ID',
  `campus_id` bigint(0) NULL DEFAULT NULL COMMENT '校区ID',
  `title` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '标题',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '内容',
  `images` json NULL COMMENT '图片列表JSON数组',
  `contact_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '联系方式类型：qq/wechat/phone/custom',
  `contact_value` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '联系方式内容',
  `like_count` int(0) NULL DEFAULT 0 COMMENT '点赞数',
  `comment_count` int(0) NULL DEFAULT 0 COMMENT '评论数',
  `view_count` int(0) NULL DEFAULT 0 COMMENT '浏览数',
  `hot_score` decimal(18, 6) NULL DEFAULT NULL COMMENT '自动热榜分数',
  `hot_score_at` bigint(0) NULL DEFAULT NULL COMMENT '热榜分数计算时间戳',
  `last_comment_at` bigint(0) NULL DEFAULT NULL COMMENT '最后评论时间',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'published' COMMENT '状态：published/pending/blocked/deleted',
  `pinned` tinyint(1) NULL DEFAULT 0 COMMENT '是否置顶',
  `featured` tinyint(1) NULL DEFAULT 0 COMMENT '是否精选',
  `trending` tinyint(1) NULL DEFAULT 0 COMMENT '是否上热门',
  `trending_at` bigint(0) NULL DEFAULT NULL COMMENT '上热门时间戳（24h收益窗口）',
  `audit_status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'pass' COMMENT '内容安全状态：pass/pending/blocked/review',
  `audit_detail` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '安全审核详情JSON',
  `wecom_pushed` tinyint(1) NULL DEFAULT 0 COMMENT '企微推送是否已推送',
  `wecom_pushed_at` bigint(0) NULL DEFAULT NULL COMMENT '企微推送时间',
  `moderated_by` bigint(0) NULL DEFAULT NULL COMMENT '管理员处理人ID',
  `moderation_reason` varchar(256) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '处理原因',
  `moderated_at` bigint(0) NULL DEFAULT NULL COMMENT '处理时间',
  `source_system` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'miniapp' COMMENT '来源系统',
  `created_at` bigint(0) NOT NULL COMMENT '创建时间',
  `updated_at` bigint(0) NOT NULL COMMENT '更新时间',
  `deleted_at` bigint(0) NULL DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_school_campus_status`(`school_id`, `campus_id`, `status`) USING BTREE,
  INDEX `idx_board_status`(`board_id`, `status`) USING BTREE,
  INDEX `idx_author_created`(`author_id`, `created_at`) USING BTREE,
  INDEX `idx_wecom_pushed`(`wecom_pushed`, `created_at`) USING BTREE,
  INDEX `idx_trending`(`trending`, `trending_at`) USING BTREE,
  INDEX `idx_post_hot_score`(`status`, `created_at`, `hot_score`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 3 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '帖子表（核心业务）' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of yunyu_compus_core_post
-- ----------------------------
INSERT INTO `yunyu_compus_core_post` VALUES (1, 1, 12, 2, 1, '论坛热榜升级：24小时自动计算，热门内容实时更新', '为了让优质内容更快被大家看到，论坛热榜现已升级为自动计算模式。系统每5分钟根据帖子最近24小时内的点赞、评论和浏览数据计算热度，同时加入时间衰减机制：互动越活跃，排名越靠前；随着发布时间增长，旧帖会自然下降，新内容也有机会上榜。\n热榜不再依赖人工设置，将更加及时、客观地反映校园里正在发生的热门话题。', '[]', NULL, NULL, 0, 0, 13, 0.426483, 1787308200006, NULL, 'published', 0, 0, 0, NULL, 'pass', NULL, 1, 1787280360082, NULL, NULL, NULL, 'miniapp', 1787280271205, 1787308200007, NULL);
INSERT INTO `yunyu_compus_core_post` VALUES (2, 1, 12, 2, 1, '论坛UGC自动安全审查功能', '作为一个面向高校师生的 UGC 论坛，内容生产是生命线，但安全与体验才是护城河。这段时间我们把论坛最核心的 UGC 链路整体打磨了一遍，从\"发出去\"到\"被看见\"，每一环都有讲究。\n\n一、内容安全：UGC 的红线，一条都不能碰\n\n发帖文本和上传图片，都会先过微信内容安全检测（文本 + 图片双通道），再叠加本地敏感词过滤引擎兜底，命中即拦截、进入审核，绝不入库。后台还提供一键开关，测试环境没有类目资质时可直接临时关闭检测，不影响联调进度——上线时再打开，安全与效率两不误。\n\n二、统一上传：一条链路，六道关卡\n\n所有图片上传走同一条安全链路：大小校验 → 魔数识别真实格式 → 扩展名白名单 → 微信安全检测 → 文件名清洗 → 本地/COS 存储。批量上传中途失败自动回滚已传文件，绝不留下\"半截\"脏数据。管理端上传复用同一套流程，只是跳过微信检测，保证全站规范一致。\n\n三、互动体系：让好内容被看见\n\n点赞、收藏、评论（含楼中楼）、评论点赞，全套互动闭环都接上了真实接口。收藏页、最近浏览、我的发布、我的点赞，个人中心的数据全部来自后端真实数据，不再是 mock 占位。\n\n四、自动热榜：热度不靠', '[]', 'qq', '2254013571', 0, 0, 15, 0.551188, 1787308200006, NULL, 'published', 0, 0, 0, NULL, 'pass', NULL, 1, 1787282880056, NULL, NULL, NULL, 'miniapp', 1787282829065, 1787308200015, NULL);
INSERT INTO `yunyu_compus_core_post` VALUES (3, 6, 12, 2, 1, 'AI编程求低价token', '最近编程把白嫖的平台都撸了一遍，现在找不到好用的大模型可以用了', '[]', 'wechat', '19870569575', 1, 2, 20, 8.916733, 1787308200006, 1787307303448, 'published', 0, 0, 0, NULL, 'pass', NULL, 1, 1787305560097, NULL, NULL, NULL, 'miniapp', 1787305445465, 1787308200023, NULL);

-- ----------------------------
-- Table structure for yunyu_compus_core_post_favorite
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_core_post_favorite`;
CREATE TABLE `yunyu_compus_core_post_favorite`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `post_id` bigint(0) NOT NULL COMMENT '帖子ID',
  `user_id` bigint(0) NOT NULL COMMENT '用户ID',
  `created_at` bigint(0) NOT NULL COMMENT '收藏时间',
  `deleted_at` bigint(0) NULL DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_user_post`(`user_id`, `post_id`) USING BTREE,
  INDEX `idx_post_id`(`post_id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '帖子收藏表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of yunyu_compus_core_post_favorite
-- ----------------------------
INSERT INTO `yunyu_compus_core_post_favorite` VALUES (1, 3, 12, 1787306524133, NULL);

-- ----------------------------
-- Table structure for yunyu_compus_core_post_like
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_core_post_like`;
CREATE TABLE `yunyu_compus_core_post_like`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `post_id` bigint(0) NOT NULL COMMENT '帖子ID',
  `user_id` bigint(0) NOT NULL COMMENT '用户ID',
  `created_at` bigint(0) NOT NULL COMMENT '点赞时间',
  `deleted_at` bigint(0) NULL DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_post_user`(`post_id`, `user_id`) USING BTREE,
  INDEX `idx_user_created`(`user_id`, `created_at`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '帖子点赞表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of yunyu_compus_core_post_like
-- ----------------------------
INSERT INTO `yunyu_compus_core_post_like` VALUES (2, 3, 12, 1787306523005, NULL);

-- ----------------------------
-- Table structure for yunyu_compus_core_report
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_core_report`;
CREATE TABLE `yunyu_compus_core_report`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `reporter_id` bigint(0) NOT NULL COMMENT '举报人用户ID',
  `target_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '举报对象类型：post-帖子, comment-评论',
  `target_id` bigint(0) NOT NULL COMMENT '举报对象ID（帖子ID或评论ID）',
  `reason` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '举报原因编码：spam-垃圾广告, porn-色情, illegal-违法违规, abuse-人身攻击, other-其他',
  `description` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '举报补充说明',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'pending' COMMENT '状态：pending-待处理, processing-处理中, resolved-已处理, rejected-已驳回',
  `handled_by` bigint(0) NULL DEFAULT NULL COMMENT '处理人管理员ID',
  `handled_at` bigint(0) NULL DEFAULT NULL COMMENT '处理时间',
  `handle_note` varchar(256) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '处理备注',
  `created_at` bigint(0) NOT NULL COMMENT '创建时间',
  `updated_at` bigint(0) NOT NULL COMMENT '更新时间',
  `deleted_at` bigint(0) NULL DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_target`(`target_type`, `target_id`) USING BTREE,
  INDEX `idx_status_created`(`status`, `created_at`) USING BTREE,
  INDEX `idx_reporter`(`reporter_id`, `created_at`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '举报表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for yunyu_compus_core_runner_identity
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_core_runner_identity`;
CREATE TABLE `yunyu_compus_core_runner_identity`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` bigint(0) NOT NULL COMMENT '用户ID（一人一行）',
  `id_card_hmac` char(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '身份证HMAC-SHA256（不可逆）',
  `id_card_last4` char(4) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '身份证后4位',
  `verified_name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '已核验姓名',
  `provider` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'tencent_cloud' COMMENT '核验服务商',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '状态：active/revoked',
  `consent_version` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '同意协议版本',
  `consented_at` bigint(0) NOT NULL COMMENT '同意时间',
  `verified_at` bigint(0) NOT NULL COMMENT '核验时间',
  `created_at` bigint(0) NOT NULL COMMENT '创建时间',
  `updated_at` bigint(0) NOT NULL COMMENT '更新时间',
  `deleted_at` bigint(0) NULL DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_identity_user`(`user_id`) USING BTREE,
  UNIQUE INDEX `uk_identity_hmac`(`id_card_hmac`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '跑腿员实名绑定表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for yunyu_compus_core_runner_profile
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_core_runner_profile`;
CREATE TABLE `yunyu_compus_core_runner_profile`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` bigint(0) NOT NULL COMMENT '用户ID（一人一行）',
  `certify_status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'none' COMMENT '认证状态：none/submitted/approved/rejected/deactivated',
  `school_id` bigint(0) NULL DEFAULT NULL COMMENT '认证学校ID',
  `campus_id` bigint(0) NULL DEFAULT NULL COMMENT '认证校区ID',
  `student_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '学号',
  `realname_status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'none' COMMENT '实名状态：none/submitted/approved/rejected',
  `identity_name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '实名姓名（核验后）',
  `identity_id_last4` varchar(8) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '身份证后4位（脱敏）',
  `total_orders` int(0) NULL DEFAULT 0 COMMENT '累计接单数',
  `total_completed` int(0) NULL DEFAULT 0 COMMENT '累计完成数',
  `total_cancelled` int(0) NULL DEFAULT 0 COMMENT '累计取消数',
  `reject_reason` varchar(256) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '驳回原因',
  `certified_at` bigint(0) NULL DEFAULT NULL COMMENT '认证通过时间',
  `version` int(0) NULL DEFAULT 0 COMMENT '乐观锁',
  `created_at` bigint(0) NOT NULL COMMENT '创建时间',
  `updated_at` bigint(0) NOT NULL COMMENT '更新时间',
  `deleted_at` bigint(0) NULL DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_user_id`(`user_id`) USING BTREE,
  INDEX `idx_certify_status`(`certify_status`, `realname_status`) USING BTREE,
  INDEX `idx_school_campus`(`school_id`, `campus_id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '跑腿员档案表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for yunyu_compus_core_school
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_core_school`;
CREATE TABLE `yunyu_compus_core_school`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '学校名称',
  `code` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '学校编码',
  `sort` int(0) NULL DEFAULT 0 COMMENT '排序',
  `enabled` tinyint(1) NULL DEFAULT 1 COMMENT '是否启用',
  `created_at` bigint(0) NOT NULL COMMENT '创建时间',
  `updated_at` bigint(0) NOT NULL COMMENT '更新时间',
  `deleted_at` bigint(0) NULL DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_name`(`name`) USING BTREE,
  UNIQUE INDEX `uk_code`(`code`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 3 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '学校表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of yunyu_compus_core_school
-- ----------------------------
INSERT INTO `yunyu_compus_core_school` VALUES (1, '南京大学', NULL, 0, 1, 1787234841131, 1787234841131, NULL);
INSERT INTO `yunyu_compus_core_school` VALUES (2, '南昌大学', 'NCU', 1, 1, 1787236258000, 1787236258000, NULL);

-- ----------------------------
-- Table structure for yunyu_compus_core_user
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_core_user`;
CREATE TABLE `yunyu_compus_core_user`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `open_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '微信 OpenID（唯一）',
  `union_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '微信 UnionID',
  `nickname` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '昵称（默认分配匿名昵称）',
  `avatar` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '头像 URL',
  `phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '手机号（跑腿联系用）',
  `gender` varchar(8) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '性别 male/female',
  `role` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'user' COMMENT '角色：user/campus_admin',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'active' COMMENT '状态：active/disabled/banned',
  `last_login_at` bigint(0) NULL DEFAULT NULL COMMENT '最后登录时间',
  `source_system` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'miniapp' COMMENT '来源系统',
  `created_at` bigint(0) NOT NULL COMMENT '创建时间',
  `updated_at` bigint(0) NOT NULL COMMENT '更新时间',
  `deleted_at` bigint(0) NULL DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_open_id`(`open_id`) USING BTREE,
  INDEX `idx_status`(`status`) USING BTREE,
  INDEX `idx_created_at`(`created_at`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 13 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '用户主表（唯一用户源）' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of yunyu_compus_core_user
-- ----------------------------
INSERT INTO `yunyu_compus_core_user` VALUES (12, 'oBL805XZh89gIqo-JicSQC_A-D_4', NULL, '破镜中', 'wxfile://tmp_75dce68fb52ecf57a15b1589327dac3bbdf1d16420b2b44312e57365f60436fb.jpeg', NULL, 'male', 'user', 'active', 1787307892089, 'miniapp', 1787301402775, 1787307892089, NULL);

-- ----------------------------
-- Table structure for yunyu_compus_core_user_block
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_core_user_block`;
CREATE TABLE `yunyu_compus_core_user_block`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `blocker_id` bigint(0) NOT NULL COMMENT '拉黑者用户ID',
  `blocked_id` bigint(0) NOT NULL COMMENT '被拉黑者用户ID',
  `created_at` bigint(0) NOT NULL COMMENT '拉黑时间',
  `deleted_at` bigint(0) NULL DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_blocker_blocked`(`blocker_id`, `blocked_id`) USING BTREE,
  INDEX `idx_blocked_id`(`blocked_id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '拉黑关系表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for yunyu_compus_core_user_follow
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_core_user_follow`;
CREATE TABLE `yunyu_compus_core_user_follow`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `follower_id` bigint(0) NOT NULL COMMENT '关注者用户ID',
  `following_id` bigint(0) NOT NULL COMMENT '被关注者用户ID',
  `created_at` bigint(0) NOT NULL COMMENT '关注时间',
  `deleted_at` bigint(0) NULL DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_follower_following`(`follower_id`, `following_id`) USING BTREE,
  INDEX `idx_following_id`(`following_id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '关注关系表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for yunyu_compus_core_user_profile
-- ----------------------------
DROP TABLE IF EXISTS `yunyu_compus_core_user_profile`;
CREATE TABLE `yunyu_compus_core_user_profile`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` bigint(0) NOT NULL COMMENT '用户ID（1:1）',
  `school_id` bigint(0) NULL DEFAULT NULL COMMENT '学校ID',
  `campus_id` bigint(0) NULL DEFAULT NULL COMMENT '校区ID',
  `college_id` bigint(0) NULL DEFAULT NULL COMMENT '院系ID',
  `major_id` bigint(0) NULL DEFAULT NULL COMMENT '专业ID',
  `student_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '学号',
  `class_name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '班级',
  `education` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '学历',
  `enroll_year` varchar(8) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '入学年份',
  `grade` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '年级',
  `bio` varchar(256) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '个人简介',
  `campus_switch_free_used` tinyint(1) NULL DEFAULT 0 COMMENT '免费切换校区是否已用',
  `created_at` bigint(0) NOT NULL COMMENT '创建时间',
  `updated_at` bigint(0) NOT NULL COMMENT '更新时间',
  `deleted_at` bigint(0) NULL DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_user_id`(`user_id`) USING BTREE,
  INDEX `idx_school_campus`(`school_id`, `campus_id`) USING BTREE,
  INDEX `idx_student_id`(`student_id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 13 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '用户扩展资料表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of yunyu_compus_core_user_profile
-- ----------------------------
INSERT INTO `yunyu_compus_core_user_profile` VALUES (1, 1, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 0, 1787107167184, 1787107167184, NULL);
INSERT INTO `yunyu_compus_core_user_profile` VALUES (2, 2, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 0, 1787114993948, 1787114993948, NULL);
INSERT INTO `yunyu_compus_core_user_profile` VALUES (3, 3, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 0, 1787136074962, 1787136074962, NULL);
INSERT INTO `yunyu_compus_core_user_profile` VALUES (4, 4, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 0, 1787220154227, 1787220154227, NULL);
INSERT INTO `yunyu_compus_core_user_profile` VALUES (5, 5, 2, 1, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 1, 1787237611959, 1787237611959, NULL);
INSERT INTO `yunyu_compus_core_user_profile` VALUES (6, 6, 2, 1, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 0, 1787238599708, 1787238599708, NULL);
INSERT INTO `yunyu_compus_core_user_profile` VALUES (7, 7, 2, 1, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 0, 1787238868191, 1787238868191, NULL);
INSERT INTO `yunyu_compus_core_user_profile` VALUES (8, 8, 2, 1, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 0, 1787238885953, 1787238885953, NULL);
INSERT INTO `yunyu_compus_core_user_profile` VALUES (9, 9, 2, 1, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'JX蕴宇论坛开源了', 0, 1787280230488, 1787280230488, NULL);
INSERT INTO `yunyu_compus_core_user_profile` VALUES (10, 10, 2, 1, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'JX蕴宇论坛开源了', 0, 1787298647527, 1787298647527, NULL);
INSERT INTO `yunyu_compus_core_user_profile` VALUES (11, 11, 2, 1, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 0, 1787300129336, 1787300129336, NULL);
INSERT INTO `yunyu_compus_core_user_profile` VALUES (12, 12, 2, 1, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'JX蕴宇论坛开源了', 0, 1787301402788, 1787301402788, NULL);

SET FOREIGN_KEY_CHECKS = 1;
