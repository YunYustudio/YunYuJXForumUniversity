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

-- 平台公告表（yunyu_compus_digital_notification_broadcast）
-- 对应 docs/通知系统改造方案.md §6 的简化实现：公告标题 / 内容 / 是否启用 / 所属学校 / 所属校区
-- 约定：school_id 与 campus_id 同时为空 = 全局公告，所有用户看到同一内容；
--       school_id 有、campus_id 空 = 定向该校全部校区；
--       school_id、campus_id 都有 = 定向该校该校区。
CREATE TABLE IF NOT EXISTS `yunyu_compus_digital_notification_broadcast` (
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
