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
-- migration_002_notification_upgrade.sql
-- 通知系统企业级改造（《docs/通知系统改造方案.md》§9）增量脚本
-- 适用：已按 01_schema_digital.sql 建过库的存量环境（不会丢数据）
-- 库：YunYu_compus_digital
-- 说明：公告广播（notification_broadcast / user_broadcast_seen）本期不实施，故不包含。
-- ============================================================================

USE `YunYu_compus_digital`;

-- ---------------------------------------------------------------------------
-- 9.1 notification 表：加操作人字段 + 幂等键 + 唯一索引
-- ---------------------------------------------------------------------------
ALTER TABLE `yunyu_compus_digital_notification`
  ADD COLUMN `actor_id`   bigint      DEFAULT NULL COMMENT '操作人ID（点赞/评论/处理人/管理员）' AFTER `related_report_id`,
  ADD COLUMN `actor_name` varchar(64) DEFAULT NULL COMMENT '操作人昵称（文案点名用）' AFTER `actor_id`,
  ADD COLUMN `biz_key`    varchar(64) DEFAULT NULL COMMENT '业务幂等键，如 post_liked:{postId}:{actorId}' AFTER `actor_name`;

ALTER TABLE `yunyu_compus_digital_notification`
  ADD UNIQUE KEY `uk_receiver_biz` (`receiver_id`, `biz_key`);
-- 历史行 biz_key 为 NULL，MySQL 唯一索引对 NULL 不判等，故不影响旧数据；新通知一律带 biz_key。

-- notify_type 取值扩展（varchar(20) 足够，无需 DDL，仅注释同步）：
--   like / comment / reply / report / system / campus_change
--   + post_moderated / post_rejected / post_recalled / comment_deleted
ALTER TABLE `yunyu_compus_digital_notification`
  MODIFY COLUMN `notify_type` varchar(20) NOT NULL
  COMMENT '类型：like/comment/reply/system/campus_change/report/post_moderated/post_rejected/post_recalled/comment_deleted';

-- ---------------------------------------------------------------------------
-- 9.2 通知死信表（Streams 重投超限归档 + 定时重放池）
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `yunyu_compus_digital_notification_dlq` (
  `id`          bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `channel`     varchar(64)  NOT NULL COMMENT '原频道/stream',
  `payload`     json         DEFAULT NULL COMMENT '原始事件体',
  `error_msg`   varchar(512) DEFAULT NULL COMMENT '失败原因',
  `retry_count` int          DEFAULT 0 COMMENT '已重试次数',
  `created_at`  bigint       NOT NULL COMMENT '入队时间',
  PRIMARY KEY (`id`),
  KEY `idx_channel` (`channel`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='通知死信表';

-- ---------------------------------------------------------------------------
-- 回退（如需）
-- ---------------------------------------------------------------------------
-- ALTER TABLE `yunyu_compus_digital_notification` DROP INDEX `uk_receiver_biz`;
-- ALTER TABLE `yunyu_compus_digital_notification`
--   DROP COLUMN `biz_key`, DROP COLUMN `actor_name`, DROP COLUMN `actor_id`;
-- DROP TABLE IF EXISTS `yunyu_compus_digital_notification_dlq`;
