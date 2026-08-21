-- ============================================================================
-- migration_014 : 帖子表新增自动热榜分数
-- 说明：每 5 分钟按互动量与发布时间衰减重算，热榜展示最近 24 小时帖子。
-- 执行：已有数据库执行 UP；回滚时先停止 core-service，再执行 DOWN。
-- ============================================================================

-- ===== UP =====
ALTER TABLE `YunYu_compus_core`.`yunyu_compus_core_post`
  ADD COLUMN `hot_score` decimal(18,6) DEFAULT NULL
    COMMENT '自动热榜分数' AFTER `view_count`,
  ADD COLUMN `hot_score_at` bigint DEFAULT NULL
    COMMENT '热榜分数计算时间戳' AFTER `hot_score`,
  ADD INDEX `idx_post_hot_score` (`status`, `created_at`, `hot_score`);

-- ===== DOWN =====
ALTER TABLE `YunYu_compus_core`.`yunyu_compus_core_post`
  DROP INDEX `idx_post_hot_score`,
  DROP COLUMN `hot_score_at`,
  DROP COLUMN `hot_score`;
