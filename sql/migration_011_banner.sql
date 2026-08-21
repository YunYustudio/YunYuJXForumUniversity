-- 为已有环境补齐首页运营轮播图表及其管理权限。
-- 可重复执行：表创建用 IF NOT EXISTS；权限仅在不存在时追加。
USE `YunYu_compus_digital`;

CREATE TABLE IF NOT EXISTS `yunyu_compus_digital_banner` (
  `id`         bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `title`      varchar(64)  NOT NULL COMMENT '轮播标题',
  `image_url`  varchar(512) NOT NULL COMMENT '轮播图地址',
  `link_url`   varchar(512) DEFAULT NULL COMMENT '点击跳转链接（可选）',
  `link_type`  varchar(16)  DEFAULT 'none' COMMENT '跳转类型：none无跳转/page小程序页面/post帖子详情/external外链',
  `sort`       int          DEFAULT 0 COMMENT '排序，越大越靠前',
  `enabled`    tinyint(1)   DEFAULT 1 COMMENT '是否启用：1启用/0停用，仅启用项进C端轮播',
  `created_at` bigint       NOT NULL COMMENT '创建时间',
  `updated_at` bigint       NOT NULL COMMENT '更新时间',
  `deleted_at` bigint       DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`),
  KEY `idx_enabled_sort` (`enabled`, `sort`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='首页运营轮播图表';

UPDATE `yunyu_compus_digital_admin_role`
SET `permissions` = JSON_ARRAY_APPEND(`permissions`, '$', 'banner:list'),
    `updated_at` = UNIX_TIMESTAMP(NOW(3)) * 1000
WHERE `role_key` = 'admin'
  AND `deleted_at` IS NULL
  AND JSON_CONTAINS(`permissions`, JSON_QUOTE('banner:list')) = 0;

UPDATE `yunyu_compus_digital_admin_role`
SET `permissions` = JSON_ARRAY_APPEND(`permissions`, '$', 'banner:edit'),
    `updated_at` = UNIX_TIMESTAMP(NOW(3)) * 1000
WHERE `role_key` = 'admin'
  AND `deleted_at` IS NULL
  AND JSON_CONTAINS(`permissions`, JSON_QUOTE('banner:edit')) = 0;

SELECT `role_key`, `permissions`
FROM `yunyu_compus_digital_admin_role`
WHERE `role_key` = 'admin' AND `deleted_at` IS NULL;