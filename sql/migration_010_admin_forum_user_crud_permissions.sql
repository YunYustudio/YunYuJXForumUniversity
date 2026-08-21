-- 为已有环境补齐系统管理员的论坛用户增删改权限。
-- 可重复执行：每个权限仅在不存在时追加。
USE `YunYu_compus_digital`;

UPDATE `yunyu_compus_digital_admin_role`
SET `permissions` = JSON_ARRAY_APPEND(`permissions`, '$', 'user:create'),
    `updated_at` = UNIX_TIMESTAMP(NOW(3)) * 1000
WHERE `role_key` = 'admin'
  AND `deleted_at` IS NULL
  AND JSON_CONTAINS(`permissions`, JSON_QUOTE('user:create')) = 0;

UPDATE `yunyu_compus_digital_admin_role`
SET `permissions` = JSON_ARRAY_APPEND(`permissions`, '$', 'user:edit'),
    `updated_at` = UNIX_TIMESTAMP(NOW(3)) * 1000
WHERE `role_key` = 'admin'
  AND `deleted_at` IS NULL
  AND JSON_CONTAINS(`permissions`, JSON_QUOTE('user:edit')) = 0;

UPDATE `yunyu_compus_digital_admin_role`
SET `permissions` = JSON_ARRAY_APPEND(`permissions`, '$', 'user:delete'),
    `updated_at` = UNIX_TIMESTAMP(NOW(3)) * 1000
WHERE `role_key` = 'admin'
  AND `deleted_at` IS NULL
  AND JSON_CONTAINS(`permissions`, JSON_QUOTE('user:delete')) = 0;

SELECT `role_key`, `permissions`
FROM `yunyu_compus_digital_admin_role`
WHERE `role_key` = 'admin' AND `deleted_at` IS NULL;
