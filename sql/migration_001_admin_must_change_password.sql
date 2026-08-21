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

-- ============================================================
-- 增量迁移：管理员表增加 must_change_password 列 + 权限点补全
-- 适用于已执行过【旧版】01_schema_digital.sql + 02_seed_digital.sql 的历史库升级环境；
-- 新环境直接执行基础脚本（01_schema_digital.sql + 02_seed_digital.sql）即可，无需本迁移
-- 幂等：可重复执行
-- ============================================================

USE `YunYu_compus_digital`;

-- 1. 增加 must_change_password 列（若不存在）
SET @col_exists := (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'yunyu_compus_digital_admin_user'
    AND COLUMN_NAME = 'must_change_password'
);
SET @ddl := IF(@col_exists = 0,
  'ALTER TABLE `yunyu_compus_digital_admin_user` ADD COLUMN `must_change_password` tinyint(1) DEFAULT 0 COMMENT ''是否需要强制改密（种子管理员=1）'' AFTER `status`',
  'SELECT ''must_change_password column already exists'' AS msg');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2. 种子管理员标记强制改密
UPDATE `yunyu_compus_digital_admin_user`
SET `must_change_password` = 1
WHERE `username` IN ('admin', 'operator')
  AND `deleted_at` IS NULL;

-- 3. 补全 admin 角色权限（与 02_seed_digital.sql 的 admin 权限集对齐：含 user:role / broadcast:list / broadcast:edit）
UPDATE `yunyu_compus_digital_admin_role`
SET `permissions` = JSON_ARRAY('dashboard', 'post:list', 'post:audit', 'comment:list', 'comment:audit',
                                'report:list', 'report:handle', 'user:list', 'user:ban', 'user:role',
                                'errand:list', 'errand:handle', 'coupon:list', 'coupon:edit',
                                'activity:list', 'activity:edit', 'guide:list', 'guide:edit',
                                'broadcast:list', 'broadcast:edit',
                                'points:list', 'config:view', 'config:edit', 'log:list',
                                'admin:list', 'admin:edit'),
    `updated_at` = UNIX_TIMESTAMP(NOW(3)) * 1000
WHERE `role_key` = 'admin'
  AND `deleted_at` IS NULL;

SELECT 'Migration 001 completed' AS msg;
