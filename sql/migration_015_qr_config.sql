USE `YunYu_compus_digital`;
CREATE TABLE IF NOT EXISTS `yunyu_compus_digital_qr_config` (
 `id` bigint NOT NULL AUTO_INCREMENT, `qr_type` varchar(32) NOT NULL, `name` varchar(64) NOT NULL,
 `school_id` bigint DEFAULT NULL, `campus_id` bigint DEFAULT NULL, `qr_image_url` varchar(512) NOT NULL,
 `description` varchar(256) DEFAULT NULL, `sort` int DEFAULT 0, `enabled` tinyint(1) DEFAULT 1,
 `created_at` bigint NOT NULL, `updated_at` bigint DEFAULT NULL, `deleted_at` bigint DEFAULT NULL,
 PRIMARY KEY (`id`), UNIQUE KEY `uk_qr_type_school_campus` (`qr_type`,`school_id`,`campus_id`),
 KEY `idx_qr_type_enabled` (`qr_type`,`enabled`), KEY `idx_school_campus` (`school_id`,`campus_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通用二维码配置表';
