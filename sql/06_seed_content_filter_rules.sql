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

-- 微信内容安全不可用时的本地兜底规则。可重复执行，不覆盖后台运营调整。
SET @now_ms = UNIX_TIMESTAMP(NOW(3)) * 1000;

INSERT INTO `yunyu_compus_core_content_filter_rule`
(`name`, `rule_type`, `pattern`, `action`, `mask_text`, `scope`, `enabled`, `hit_count`, `sort_order`, `created_at`, `updated_at`)
SELECT '防广告引流-联系方式', 'regex', '(微信|vx|VX|QQ|企鹅)?[：: ]?[0-9]{5,11}', 'block', NULL, 'all', 1, 0, 10, @now_ms, @now_ms
WHERE NOT EXISTS (
    SELECT 1 FROM `yunyu_compus_core_content_filter_rule`
    WHERE `name` = '防广告引流-联系方式' AND `deleted_at` IS NULL
);

INSERT INTO `yunyu_compus_core_content_filter_rule`
(`name`, `rule_type`, `pattern`, `action`, `mask_text`, `scope`, `enabled`, `hit_count`, `sort_order`, `created_at`, `updated_at`)
SELECT '防广告引流-网址', 'regex', '(https?://|www\\.)[a-zA-Z0-9._~:/?#\\[\\]@!$&''()*+,;=%-]+', 'block', NULL, 'all', 1, 0, 20, @now_ms, @now_ms
WHERE NOT EXISTS (
    SELECT 1 FROM `yunyu_compus_core_content_filter_rule`
    WHERE `name` = '防广告引流-网址' AND `deleted_at` IS NULL
);

INSERT INTO `yunyu_compus_core_content_filter_rule`
(`name`, `rule_type`, `pattern`, `action`, `mask_text`, `scope`, `enabled`, `hit_count`, `sort_order`, `created_at`, `updated_at`)
SELECT '防违规词-人身攻击', 'keyword', '傻逼', 'replace', '**', 'comment', 1, 0, 30, @now_ms, @now_ms
WHERE NOT EXISTS (
    SELECT 1 FROM `yunyu_compus_core_content_filter_rule`
    WHERE `name` = '防违规词-人身攻击' AND `deleted_at` IS NULL
);
