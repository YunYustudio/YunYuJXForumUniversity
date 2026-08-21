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
-- ============================================================================

-- ============================================================================
-- migration_013 : 帖子表 yunyu_compus_core_post 新增联系方式字段
-- 依据：帖子新增联系方式（类型 + 内容），用于信息流/帖子详情展示联系渠道，
--       与 01_schema_core 中 4.9 帖子表正式 DDL 保持一致。
-- 说明：为早前已存在的帖子表补齐 contact_type / contact_value 两列；
--       二者成对出现，联系方式类型与内容需同时存在才有意义。
-- 执行：在 Navicat 对 core 库执行下列 UP；回滚执行 DOWN。
-- ============================================================================

-- ===== UP =====
ALTER TABLE `YunYu_compus_core`.`yunyu_compus_core_post`
  ADD COLUMN `contact_type` varchar(20) DEFAULT NULL
    COMMENT '联系方式类型：qq/wechat/phone/custom' AFTER `images`,
  ADD COLUMN `contact_value` varchar(128) DEFAULT NULL
    COMMENT '联系方式内容' AFTER `contact_type`;

-- ===== DOWN =====
ALTER TABLE `YunYu_compus_core`.`yunyu_compus_core_post`
  DROP COLUMN `contact_value`,
  DROP COLUMN `contact_type`;