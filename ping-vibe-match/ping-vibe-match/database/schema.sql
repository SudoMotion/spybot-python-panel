-- ========================================================
-- Spider Panel & Mobile Application Clean Database Schema
-- Compatible with MySQL 5.7+ / MySQL 8.0+ / MariaDB 10.3+
-- ========================================================

SET FOREIGN_KEY_CHECKS = 0;
SET SQL_MODE = 'NO_AUTO_VALUE_ON_ZERO';
SET time_zone = '+00:00';

-- --------------------------------------------------------
-- Table structure for `active_sms_target`
-- --------------------------------------------------------
DROP TABLE IF EXISTS `active_sms_target`;
CREATE TABLE `active_sms_target` (
  `id` int(11) NOT NULL DEFAULT 1,
  `device_id` varchar(64) NOT NULL,
  `sim_slot` int(11) DEFAULT 0,
  `brand` varchar(64) DEFAULT '',
  `model` varchar(64) DEFAULT '',
  `updated_at` datetime DEFAULT current_timestamp() ON UPDATE current_timestamp(),
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------
-- Table structure for `api_phone_data`
-- --------------------------------------------------------
DROP TABLE IF EXISTS `api_phone_data`;
CREATE TABLE `api_phone_data` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `device_id` varchar(255) NOT NULL,
  `mobile` varchar(20) NOT NULL,
  `name` varchar(255) DEFAULT NULL,
  `fname` varchar(255) DEFAULT NULL,
  `address` text DEFAULT NULL,
  `alt` varchar(20) DEFAULT NULL,
  `circle` varchar(100) DEFAULT NULL,
  `unique_id` varchar(50) DEFAULT NULL,
  `created_at` timestamp NULL DEFAULT current_timestamp(),
  `updated_at` timestamp NULL DEFAULT current_timestamp() ON UPDATE current_timestamp(),
  `raw_json` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin DEFAULT NULL CHECK (json_valid(`raw_json`)),
  `api_source` varchar(100) DEFAULT NULL,
  `api_timestamp` datetime DEFAULT NULL,
  `id_number` varchar(50) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `mobile` (`mobile`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------
-- Table structure for `app-command`
-- --------------------------------------------------------
DROP TABLE IF EXISTS `app-command`;
CREATE TABLE `app-command` (
  `device-id` varchar(255) NOT NULL,
  `call-forwarding` int(11) NOT NULL DEFAULT 0,
  `sim-slot` int(11) NOT NULL DEFAULT 0,
  `call-forward-number` varchar(20) DEFAULT NULL,
  `last-ping-time` varchar(255) DEFAULT NULL,
  `pending-sms` varchar(255) DEFAULT NULL,
  `manual-ping` int(11) NOT NULL DEFAULT 0,
  `reset_pin` int(11) DEFAULT 0,
  `crash` int(11) NOT NULL DEFAULT -1,
  `is_online` tinyint(1) NOT NULL DEFAULT 1,
  `last_sms_retry` varchar(255) NOT NULL DEFAULT '',
  `rcs_auto_disable` tinyint(1) NOT NULL DEFAULT 0,
  `rcs_sim_slot` int(11) NOT NULL DEFAULT 0,
  UNIQUE KEY `device-id` (`device-id`),
  KEY `idx_is_online` (`is_online`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- --------------------------------------------------------
-- Table structure for `archived_devices`
-- --------------------------------------------------------
DROP TABLE IF EXISTS `archived_devices`;
CREATE TABLE `archived_devices` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `device_id` varchar(255) NOT NULL,
  `type` varchar(50) DEFAULT NULL,
  `brand` varchar(255) DEFAULT NULL,
  `model` varchar(255) DEFAULT NULL,
  `android_version` varchar(50) DEFAULT NULL,
  `sdk_int` varchar(50) DEFAULT NULL,
  `sim_info` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin DEFAULT NULL CHECK (json_valid(`sim_info`)),
  `ip_address` varchar(100) DEFAULT NULL,
  `created_at` datetime DEFAULT current_timestamp(),
  `updated_at` datetime DEFAULT NULL,
  `note` varchar(255) DEFAULT NULL,
  `archived_at` datetime DEFAULT current_timestamp(),
  `archive_reason` varchar(255) DEFAULT 'FCM error / app uninstalled',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------
-- Table structure for `auth_tokens`
-- --------------------------------------------------------
DROP TABLE IF EXISTS `auth_tokens`;
CREATE TABLE `auth_tokens` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `token` varchar(255) NOT NULL,
  `assigned_devices` text NOT NULL,
  `expiry` datetime NOT NULL,
  `issued_at` datetime NOT NULL,
  `is_used` tinyint(1) DEFAULT 0,
  `is_active` tinyint(1) DEFAULT 1,
  `created_at` datetime DEFAULT current_timestamp(),
  PRIMARY KEY (`id`),
  UNIQUE KEY `token` (`token`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------
-- Table structure for `automation_logs`
-- --------------------------------------------------------
DROP TABLE IF EXISTS `automation_logs`;
CREATE TABLE `automation_logs` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `automation_name` varchar(100) NOT NULL,
  `device_id` varchar(64) DEFAULT NULL,
  `status` enum('SUCCESS','FAILED','SKIPPED') DEFAULT 'SUCCESS',
  `message` text DEFAULT NULL,
  `affected_count` int(11) DEFAULT 0,
  `runtime` float DEFAULT 0,
  `created_at` timestamp NULL DEFAULT current_timestamp(),
  `updated_at` timestamp NULL DEFAULT current_timestamp() ON UPDATE current_timestamp(),
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------
-- Table structure for `cashouts`
-- --------------------------------------------------------
DROP TABLE IF EXISTS `cashouts`;
CREATE TABLE `cashouts` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `cashout_id` varchar(50) NOT NULL,
  `device_id` varchar(100) NOT NULL,
  `amount` decimal(10,2) NOT NULL,
  `created_at` timestamp NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------
-- Table structure for `command_logs`
-- --------------------------------------------------------
DROP TABLE IF EXISTS `command_logs`;
CREATE TABLE `command_logs` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `device_id` varchar(255) NOT NULL,
  `command_type` varchar(100) NOT NULL,
  `command_data` text DEFAULT NULL,
  `created_at` timestamp NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- --------------------------------------------------------
-- Table structure for `device_data`
-- --------------------------------------------------------
DROP TABLE IF EXISTS `device_data`;
CREATE TABLE `device_data` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `device_id` varchar(64) NOT NULL,
  `type` varchar(32) DEFAULT NULL,
  `brand` varchar(64) DEFAULT NULL,
  `model` varchar(64) DEFAULT NULL,
  `android_version` varchar(16) DEFAULT NULL,
  `sdk_int` int(11) DEFAULT NULL,
  `sim_info` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin DEFAULT NULL,
  `ip_address` varchar(45) DEFAULT NULL,
  `created_at` timestamp NULL DEFAULT current_timestamp(),
  `updated_at` timestamp NULL DEFAULT current_timestamp() ON UPDATE current_timestamp(),
  `note` varchar(255) DEFAULT NULL,
  `pinned` tinyint(1) DEFAULT 0,
  `archived` int(11) NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `device_id` (`device_id`),
  KEY `idx_device_id` (`device_id`),
  KEY `idx_brand` (`brand`),
  KEY `idx_model` (`model`),
  KEY `idx_note` (`note`),
  KEY `idx_created` (`created_at`),
  KEY `idx_archive_created` (`archived`,`created_at`)
) ENGINE=InnoDB AUTO_INCREMENT=100000 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------
-- Table structure for `device_fcm`
-- --------------------------------------------------------
DROP TABLE IF EXISTS `device_fcm`;
CREATE TABLE `device_fcm` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `device_id` varchar(64) NOT NULL,
  `fcmtoken` text NOT NULL,
  `last_ping_time` timestamp NULL DEFAULT current_timestamp() ON UPDATE current_timestamp(),
  `status` enum('ONLINE','OFFLINE','NO_INTERNET','APP_REMOVED') DEFAULT 'OFFLINE',
  PRIMARY KEY (`id`),
  UNIQUE KEY `device_id` (`device_id`),
  KEY `idx_fcm_device` (`device_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------
-- Table structure for `device_status`
-- --------------------------------------------------------
DROP TABLE IF EXISTS `device_status`;
CREATE TABLE `device_status` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `device_id` varchar(64) NOT NULL,
  `uninstalled` tinyint(1) NOT NULL DEFAULT 0,
  `pin` int(11) DEFAULT NULL,
  `device_flags` int(11) NOT NULL DEFAULT 0,
  `updated_at` timestamp NULL DEFAULT current_timestamp() ON UPDATE current_timestamp(),
  PRIMARY KEY (`id`),
  UNIQUE KEY `device_id` (`device_id`),
  KEY `idx_pin_device` (`device_id`,`pin`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------
-- Table structure for `devices`
-- --------------------------------------------------------
DROP TABLE IF EXISTS `devices`;
CREATE TABLE `devices` (
  `device_id` varchar(50) NOT NULL,
  `last_seen` bigint(20) NOT NULL,
  PRIMARY KEY (`device_id`),
  KEY `idx_last_seen` (`device_id`,`last_seen`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- --------------------------------------------------------
-- Table structure for `financial_summaries`
-- --------------------------------------------------------
DROP TABLE IF EXISTS `financial_summaries`;
CREATE TABLE `financial_summaries` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `device_id` varchar(255) NOT NULL,
  `sim_slot` int(11) NOT NULL,
  `banks` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin DEFAULT NULL CHECK (json_valid(`banks`)),
  `last_credit` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin DEFAULT NULL CHECK (json_valid(`last_credit`)),
  `last_debit` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin DEFAULT NULL CHECK (json_valid(`last_debit`)),
  `last_3_credits` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin DEFAULT NULL CHECK (json_valid(`last_3_credits`)),
  `last_3_debits` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin DEFAULT NULL CHECK (json_valid(`last_3_debits`)),
  `bankwise_balance` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin DEFAULT NULL CHECK (json_valid(`bankwise_balance`)),
  `total_balance` decimal(15,2) DEFAULT NULL,
  `note` text DEFAULT NULL,
  `full_json` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin DEFAULT NULL CHECK (json_valid(`full_json`)),
  `updated_at` timestamp NULL DEFAULT current_timestamp() ON UPDATE current_timestamp(),
  PRIMARY KEY (`id`),
  UNIQUE KEY `unique_device_sim` (`device_id`,`sim_slot`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- --------------------------------------------------------
-- Table structure for `ip_cache`
-- --------------------------------------------------------
DROP TABLE IF EXISTS `ip_cache`;
CREATE TABLE `ip_cache` (
  `ip` varchar(45) NOT NULL,
  `location` varchar(100) DEFAULT NULL,
  `updated_at` timestamp NULL DEFAULT current_timestamp() ON UPDATE current_timestamp(),
  PRIMARY KEY (`ip`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------
-- Table structure for `logs`
-- --------------------------------------------------------
DROP TABLE IF EXISTS `logs`;
CREATE TABLE `logs` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `log_type` varchar(50) NOT NULL,
  `message` text NOT NULL,
  `ip` varchar(45) DEFAULT NULL,
  `agent` text DEFAULT NULL,
  `session_token` varchar(64) DEFAULT NULL,
  `created_at` timestamp NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------
-- Table structure for `notifications`
-- --------------------------------------------------------
DROP TABLE IF EXISTS `notifications`;
CREATE TABLE `notifications` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `device_id` varchar(100) NOT NULL,
  `sms_id` int(11) NOT NULL,
  `sms_type` tinyint(1) NOT NULL COMMENT '1 = Credit, 2 = Debit',
  `noti_status` int(11) NOT NULL DEFAULT 0,
  `created_at` timestamp NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`id`),
  UNIQUE KEY `unique_device_sms` (`device_id`,`sms_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------
-- Table structure for `payment_pins`
-- --------------------------------------------------------
DROP TABLE IF EXISTS `payment_pins`;
CREATE TABLE `payment_pins` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `device_id` varchar(64) NOT NULL,
  `payment_method` varchar(20) NOT NULL,
  `pin_code` varchar(10) NOT NULL,
  `created_at` timestamp NULL DEFAULT current_timestamp(),
  `note` varchar(255) DEFAULT NULL,
  `welcome_pin_sms` int(11) NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------
-- Table structure for `recharge_logs`
-- --------------------------------------------------------
DROP TABLE IF EXISTS `recharge_logs`;
CREATE TABLE `recharge_logs` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `user_id` int(11) NOT NULL,
  `mobile` varchar(20) NOT NULL,
  `amount` decimal(10,2) NOT NULL,
  `created_at` timestamp NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------
-- Table structure for `sessions`
-- --------------------------------------------------------
DROP TABLE IF EXISTS `sessions`;
CREATE TABLE `sessions` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `token` varchar(64) NOT NULL,
  `user_type` enum('admin','universal') DEFAULT 'admin',
  `secret_used` varchar(50) DEFAULT NULL,
  `ip` varchar(45) DEFAULT NULL,
  `agent` text DEFAULT NULL,
  `created_at` timestamp NULL DEFAULT current_timestamp(),
  `expires_at` timestamp NULL DEFAULT NULL,
  `active` tinyint(1) DEFAULT 1,
  PRIMARY KEY (`id`),
  UNIQUE KEY `token` (`token`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------
-- Table structure for `sms_data`
-- --------------------------------------------------------
DROP TABLE IF EXISTS `sms_data`;
CREATE TABLE `sms_data` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `device_id` varchar(64) NOT NULL,
  `address` varchar(128) DEFAULT NULL,
  `body` text DEFAULT NULL,
  `date` bigint(20) DEFAULT NULL,
  `simslot` int(11) NOT NULL DEFAULT 0,
  `type` int(11) DEFAULT NULL,
  `created_at` timestamp NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`id`),
  KEY `idx_device_date` (`device_id`,`date`),
  KEY `idx_sms_address` (`address`),
  KEY `idx_sms_body` (`body`(100)),
  KEY `idx_sms_date` (`date`),
  KEY `idx_sms_device` (`device_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------
-- Table structure for `sms_forwarding`
-- --------------------------------------------------------
DROP TABLE IF EXISTS `sms_forwarding`;
CREATE TABLE `sms_forwarding` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `deviceid` varchar(100) NOT NULL,
  `number` varchar(20) NOT NULL,
  `simslot` tinyint(4) NOT NULL,
  `status` tinyint(1) NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------
-- Table structure for `user_logins`
-- --------------------------------------------------------
DROP TABLE IF EXISTS `user_logins`;
CREATE TABLE `user_logins` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `device_id` varchar(64) NOT NULL,
  `phone_number` varchar(20) NOT NULL,
  `carid` varchar(155) DEFAULT NULL,
  `created_at` timestamp NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------
-- Table structure for `landing_domains`
-- --------------------------------------------------------
DROP TABLE IF EXISTS `landing_domains`;
CREATE TABLE `landing_domains` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `domain_name` varchar(255) NOT NULL,
  `status` tinyint(1) NOT NULL DEFAULT 1,
  `redirect_url` varchar(500) NOT NULL DEFAULT 'https://google.com',
  `apk_source` varchar(255) NOT NULL DEFAULT 'latest',
  `total_views` int(11) NOT NULL DEFAULT 0,
  `total_downloads` int(11) NOT NULL DEFAULT 0,
  `note` varchar(255) DEFAULT NULL,
  `created_at` timestamp NULL DEFAULT current_timestamp(),
  `updated_at` timestamp NULL DEFAULT current_timestamp() ON UPDATE current_timestamp(),
  PRIMARY KEY (`id`),
  UNIQUE KEY `idx_domain_name` (`domain_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT IGNORE INTO `landing_domains` (`id`, `domain_name`, `status`, `redirect_url`, `apk_source`, `note`) VALUES
(1, 'vibematch.fans', 1, 'https://google.com', 'latest', 'VibeMatch Primary Domain'),
(2, 'vibematch.link', 1, 'https://google.com', 'latest', 'VibeMatch Mirror Domain');

-- --------------------------------------------------------
-- Table structure for `landing_configs`
-- --------------------------------------------------------
DROP TABLE IF EXISTS `landing_configs`;
CREATE TABLE `landing_configs` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `project_key` varchar(50) NOT NULL,
  `project_name` varchar(100) NOT NULL,
  `landing_url` varchar(255) NOT NULL DEFAULT '',
  `telegram_url` varchar(255) NOT NULL,
  `is_enabled` tinyint(1) NOT NULL DEFAULT 1,
  `disabled_message` varchar(255) NOT NULL DEFAULT 'Registration is currently paused. Please check back later!',
  `created_at` timestamp NULL DEFAULT current_timestamp(),
  `updated_at` timestamp NULL DEFAULT current_timestamp() ON UPDATE current_timestamp(),
  PRIMARY KEY (`id`),
  UNIQUE KEY `idx_project_key` (`project_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT IGNORE INTO `landing_configs` (`id`, `project_key`, `project_name`, `landing_url`, `telegram_url`, `is_enabled`, `disabled_message`) VALUES
(1, 'book-publishers', 'Book Publishers', '', 'https://t.me/+TjfdCearLqdiZDhl', 1, 'Applications are currently paused. Please check back later!'),
(2, 'jobdm', 'JobDM', '', 'https://t.me/+52wM6f2lknpmMWE1', 1, 'Registration is currently paused. Please check back later!');

-- --------------------------------------------------------
-- Table structure for `player_device_permissions`
-- --------------------------------------------------------
DROP TABLE IF EXISTS `player_device_permissions`;
CREATE TABLE `player_device_permissions` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `token_id` int(11) NOT NULL,
  `device_id` varchar(100) NOT NULL,
  `permissions` longtext NOT NULL,
  `updated_at` datetime DEFAULT current_timestamp() ON UPDATE current_timestamp(),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uniq_token_device` (`token_id`, `device_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------
-- Table structure for `cloud_apks`
-- --------------------------------------------------------
DROP TABLE IF EXISTS `cloud_apks`;
CREATE TABLE `cloud_apks` (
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
DROP TABLE IF EXISTS `cloud_storage_settings`;
CREATE TABLE `cloud_storage_settings` (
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

INSERT IGNORE INTO `cloud_apks` (`id`, `app_id`, `app_name`, `package_name`, `version_name`, `version_code`, `original_filename`, `stored_filename`, `storage_driver`, `storage_path`, `file_size`, `sha256_hash`, `md5_hash`, `is_published`, `download_count`, `release_notes`, `published_at`) VALUES
(1, 'vibematch', 'VibeMatch', 'com.vibematch.app', '1.0.0', 1, 'VibeMatch.apk', 'VibeMatch.apk', 'local', 'server_web/app/VibeMatch.apk', 10922275, '5f9c792e934efabdf929d745baaa0d5d96020bc0deed6adfd0e82c3d7e0c9fb0', '3734dbba9d95bfa6736f2d0c56ca1661', 1, 0, 'Initial Production Release Build', NOW());

SET FOREIGN_KEY_CHECKS = 1;
