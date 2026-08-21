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

-- Existing deployments: add the payment callback base URL and widen encrypted columns.
ALTER TABLE `sysAll_config`
  MODIFY COLUMN `app_secret` text NULL COMMENT '小程序 AppSecret（AES-256-GCM 密文）',
  MODIFY COLUMN `pay_private_key` text NULL COMMENT '商户API私钥（AES-256-GCM 密文）',
  MODIFY COLUMN `pay_public_key` text NULL COMMENT '商户API公钥（AES-256-GCM 密文）',
  MODIFY COLUMN `pay_api_v3_key` text NULL COMMENT 'APIv3 密钥（AES-256-GCM 密文）',
  ADD COLUMN `pay_notify_url` varchar(256) DEFAULT NULL COMMENT '微信支付回调 HTTPS 基址' AFTER `pay_api_v3_key`;
