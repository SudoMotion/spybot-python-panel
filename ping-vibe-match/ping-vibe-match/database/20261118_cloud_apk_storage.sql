-- ==============================================================================
-- Cloud APK Storage & Auto Download System - Database Migration
-- Compatible with MySQL 5.7+ / MySQL 8.0+ / MariaDB 10.3+
-- ==============================================================================

SET FOREIGN_KEY_CHECKS = 0;

-- --------------------------------------------------------
-- Table structure for `cloud_apks`
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS `cloud_apks` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `app_id` varchar(64) NOT NULL DEFAULT 'vibematch',
  `app_name` varchar(128) NOT NULL DEFAULT 'VibeMatch',
  `package_name` varchar(191) NOT NULL DEFAULT 'com.vibematch.app',
  `version_name` varchar(64) NOT NULL DEFAULT '1.0.0',
  `version_code` int(11) NOT NULL DEFAULT 1,
  `original_filename` varchar(255) NOT NULL,
  `stored_filename` varchar(255) NOT NULL,
  `storage_driver` varchar(32) NOT NULL DEFAULT 'cloudflare_r2',
  `storage_path` varchar(500) NOT NULL,
  `file_size` bigint(20) NOT NULL DEFAULT 0,
  `sha256_hash` varchar(64) NOT NULL,
  `md5_hash` varchar(32) DEFAULT NULL,
  `is_published` tinyint(1) NOT NULL DEFAULT 0,
  `download_count` int(11) NOT NULL DEFAULT 0,
  `release_notes` text DEFAULT NULL,
  `min_android_version` varchar(32) DEFAULT '5.0',
  `uploaded_by` varchar(64) DEFAULT 'Admin',
  `published_at` datetime DEFAULT NULL,
  `created_at` timestamp NULL DEFAULT current_timestamp(),
  `updated_at` timestamp NULL DEFAULT current_timestamp() ON UPDATE current_timestamp(),
  PRIMARY KEY (`id`),
  KEY `idx_app_id` (`app_id`),
  KEY `idx_is_published` (`is_published`),
  KEY `idx_sha256` (`sha256_hash`),
  KEY `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------
-- Table structure for `cloud_storage_settings`
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS `cloud_storage_settings` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `driver` varchar(32) NOT NULL DEFAULT 'cloudflare_r2',
  `endpoint` varchar(255) DEFAULT '',
  `bucket` varchar(128) DEFAULT '',
  `region` varchar(64) DEFAULT 'auto',
  `access_key` varchar(255) DEFAULT '',
  `secret_key` varchar(255) DEFAULT '',
  `public_url` varchar(255) DEFAULT '',
  `use_custom_domain` tinyint(1) NOT NULL DEFAULT 0,
  `custom_domain` varchar(255) DEFAULT '',
  `is_active` tinyint(1) NOT NULL DEFAULT 1,
  `created_at` timestamp NULL DEFAULT current_timestamp(),
  `updated_at` timestamp NULL DEFAULT current_timestamp() ON UPDATE current_timestamp(),
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------
-- Update `landing_domains` to support active_apk_id if needed
-- --------------------------------------------------------
SET @colExists = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'landing_domains' AND COLUMN_NAME = 'active_apk_id');
SET @alterStmt = IF(@colExists = 0, 'ALTER TABLE `landing_domains` ADD COLUMN `active_apk_id` INT(11) DEFAULT NULL AFTER `apk_source`', 'SELECT 1');
PREPARE stmt FROM @alterStmt;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- --------------------------------------------------------
-- Seed Initial VibeMatch APK Record if none exists
-- --------------------------------------------------------
INSERT INTO `cloud_apks` (`id`, `app_id`, `app_name`, `package_name`, `version_name`, `version_code`, `original_filename`, `stored_filename`, `storage_driver`, `storage_path`, `file_size`, `sha256_hash`, `md5_hash`, `is_published`, `download_count`, `release_notes`, `published_at`)
SELECT 1, 'vibematch', 'VibeMatch', 'com.vibematch.app', '1.0.0', 1, 'VibeMatch.apk', 'VibeMatch.apk', 'local', 'server_web/app/VibeMatch.apk', 10922275, '5f9c792e934efabdf929d745baaa0d5d96020bc0deed6adfd0e82c3d7e0c9fb0', '3734dbba9d95bfa6736f2d0c56ca1661', 1, 0, 'Initial Production Release Build', NOW()
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `cloud_apks` WHERE `id` = 1);

SET FOREIGN_KEY_CHECKS = 1;
