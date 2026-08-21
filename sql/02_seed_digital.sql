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
-- YunYu_compus_digital 初始化种子数据
-- 依赖：先执行 01_schema_digital.sql
-- 幂等：全部使用 INSERT ... ON DUPLICATE KEY UPDATE，可重复执行
--
-- 默认超级管理员：admin / Admin@123456   ← 上线前必须改密（PUT /adminapi/password）
-- 默认运营账号：  operator / Operator@123456
-- ============================================================================

USE `YunYu_compus_digital`;

SET @now := UNIX_TIMESTAMP(NOW(3)) * 1000;

-- ----------------------------------------------------------------------------
-- 内置角色（is_system=1 不可删除、不可禁用）
-- permissions 为前端菜单 key 数组；"*" 表示全部权限
-- 权限点与 Controller @RequirePermission 注解一一对应
-- ----------------------------------------------------------------------------
INSERT INTO `yunyu_compus_digital_admin_role`
  (`role_key`, `role_name`, `description`, `permissions`, `is_system`, `status`, `created_at`, `updated_at`)
VALUES
  ('super_admin', '超级管理员', '拥有全部权限，可管理角色与管理员',
   JSON_ARRAY('*'), 1, 'active', @now, @now),

  ('admin', '系统管理员', '内容与运营全量管理，不可改角色权限',
   JSON_ARRAY('dashboard', 'post:list', 'post:audit', 'comment:list', 'comment:audit',
              'report:list', 'report:handle', 'user:list', 'user:create', 'user:edit',
              'user:delete', 'user:ban', 'user:role',
              'errand:list', 'errand:handle', 'coupon:list', 'coupon:edit',
               'activity:list', 'activity:edit', 'guide:list', 'guide:edit',
               'broadcast:list', 'broadcast:edit',
               'banner:list', 'banner:edit',
               'points:list', 'config:view', 'config:edit', 'log:list',
               'admin:list', 'admin:edit', 'role:list', 'role:edit'),
   1, 'active', @now, @now),

  ('operator', '运营', '营销与内容运营：优惠券/活动/指南/推送',
   JSON_ARRAY('dashboard', 'post:list', 'coupon:list', 'coupon:edit',
              'activity:list', 'activity:edit', 'guide:list', 'guide:edit',
              'push:list', 'push:send'),
   1, 'active', @now, @now),

  ('auditor', '审核员', '只做内容审核与举报处理',
   JSON_ARRAY('dashboard', 'post:list', 'post:audit', 'comment:list', 'comment:audit',
              'report:list', 'report:handle'),
   1, 'active', @now, @now),

  ('campus_admin', '校区管理员', '限定校区范围内的内容与活动管理',
   JSON_ARRAY('dashboard', 'post:list', 'post:audit', 'report:list', 'report:handle',
              'activity:list', 'activity:edit', 'guide:list', 'guide:edit'),
   1, 'active', @now, @now)
ON DUPLICATE KEY UPDATE
  `role_name`   = VALUES(`role_name`),
  `description` = VALUES(`description`),
  `permissions` = VALUES(`permissions`),
  `is_system`   = VALUES(`is_system`),
  `updated_at`  = @now;

-- ----------------------------------------------------------------------------
-- 初始管理员账号（bcrypt cost=10）
-- admin    / Admin@123456    ← 首次登录强制改密（must_change_password=1）
-- operator / Operator@123456 ← 首次登录强制改密（must_change_password=1）
-- ----------------------------------------------------------------------------
INSERT INTO `yunyu_compus_digital_admin_user`
  (`username`, `password_hash`, `display_name`, `role_id`, `status`, `must_change_password`, `created_at`, `updated_at`)
SELECT 'admin',
       '$2a$10$tBXUHuMFMgP3LvZe7euPAuDYVY3b/sFTqSThexLSYErlUY9jgySQe',
       '超级管理员',
       r.id, 'active', 1, @now, @now
FROM `yunyu_compus_digital_admin_role` r
WHERE r.role_key = 'super_admin'
ON DUPLICATE KEY UPDATE `updated_at` = @now;

INSERT INTO `yunyu_compus_digital_admin_user`
  (`username`, `password_hash`, `display_name`, `role_id`, `status`, `must_change_password`, `created_at`, `updated_at`)
SELECT 'operator',
       '$2a$10$w8ohQ4HTa8ZQ5BqKNslzwudIJAGuOjqbVS9R3A0c2eu8riQKKkjwm',
       '运营专员',
       r.id, 'active', 1, @now, @now
FROM `yunyu_compus_digital_admin_role` r
WHERE r.role_key = 'operator'
ON DUPLICATE KEY UPDATE `updated_at` = @now;
