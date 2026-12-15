-- Additive migration for the Android REST API. Existing records are retained.
USE `pet_care_coursework`;

CREATE TABLE IF NOT EXISTS `ApiSession` (
  `token_hash` char(64) NOT NULL,
  `user_id` int NOT NULL,
  `expires_at` datetime(6) NOT NULL,
  PRIMARY KEY (`token_hash`),
  KEY `idx_api_session_user` (`user_id`),
  CONSTRAINT `fk_api_session_user` FOREIGN KEY (`user_id`) REFERENCES `User` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

ALTER TABLE `Message`
  ADD COLUMN IF NOT EXISTS `recipient_id` int NULL,
  ADD COLUMN IF NOT EXISTS `targetUser_id` int NULL,
  ADD COLUMN IF NOT EXISTS `targetCompany_id` int NULL,
  ADD COLUMN IF NOT EXISTS `petBehaviorRating` int NULL,
  ADD COLUMN IF NOT EXISTS `reviewSlot` varchar(80) NULL,
  ADD COLUMN IF NOT EXISTS `reviewActive` bit(1) NULL;

-- Existing desktop reviews stay active unless explicitly hidden.
UPDATE `Message` SET `reviewActive` = b'1' WHERE `DTYPE` = 'Review' AND `reviewActive` IS NULL;
UPDATE `Message` m
  JOIN `Reservation` r ON r.id = m.reservation_id
  JOIN `Service` s ON s.id = r.service_id
  JOIN `User` u ON u.id = m.sender_id
  SET m.targetCompany_id = s.company_id
  WHERE m.DTYPE = 'Review' AND u.role = 'CLIENT'
    AND m.targetCompany_id IS NULL AND m.targetUser_id IS NULL;
UPDATE `Message` m
  JOIN `Reservation` r ON r.id = m.reservation_id
  JOIN `User` u ON u.id = m.sender_id
  SET m.targetUser_id = r.client_id
  WHERE m.DTYPE = 'Review' AND u.role = 'EMPLOYEE'
    AND m.targetCompany_id IS NULL AND m.targetUser_id IS NULL;
UPDATE `Message` SET `reviewSlot` = CONCAT(`reservation_id`, ':', `sender_id`)
  WHERE `DTYPE` = 'Review' AND `reservation_id` IS NOT NULL AND `sender_id` IS NOT NULL AND `reviewSlot` IS NULL;
CREATE UNIQUE INDEX IF NOT EXISTS `uq_review_slot` ON `Message` (`reviewSlot`);

SET @ddl = IF((SELECT COUNT(*) FROM information_schema.REFERENTIAL_CONSTRAINTS
  WHERE CONSTRAINT_SCHEMA = DATABASE() AND CONSTRAINT_NAME = 'fk_message_recipient') = 0,
  'ALTER TABLE `Message` ADD CONSTRAINT `fk_message_recipient` FOREIGN KEY (`recipient_id`) REFERENCES `User` (`id`)',
  'DO 0');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.REFERENTIAL_CONSTRAINTS
  WHERE CONSTRAINT_SCHEMA = DATABASE() AND CONSTRAINT_NAME = 'fk_review_target_user') = 0,
  'ALTER TABLE `Message` ADD CONSTRAINT `fk_review_target_user` FOREIGN KEY (`targetUser_id`) REFERENCES `User` (`id`)',
  'DO 0');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.REFERENTIAL_CONSTRAINTS
  WHERE CONSTRAINT_SCHEMA = DATABASE() AND CONSTRAINT_NAME = 'fk_review_target_company') = 0,
  'ALTER TABLE `Message` ADD CONSTRAINT `fk_review_target_company` FOREIGN KEY (`targetCompany_id`) REFERENCES `Company` (`id`)',
  'DO 0');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

ALTER TABLE `Service`
  ADD COLUMN IF NOT EXISTS `serviceType` varchar(80) NULL,
  ADD COLUMN IF NOT EXISTS `allowedSpecies` varchar(255) NULL,
  ADD COLUMN IF NOT EXISTS `allowedSizes` varchar(80) NULL,
  ADD COLUMN IF NOT EXISTS `locationType` varchar(80) NULL;
ALTER TABLE `Company`
  ADD COLUMN IF NOT EXISTS `latitude` double NULL,
  ADD COLUMN IF NOT EXISTS `longitude` double NULL;
ALTER TABLE `Reservation`
  ADD COLUMN IF NOT EXISTS `clientHidden` bit(1) NOT NULL DEFAULT b'0';
ALTER TABLE `Pet`
  ADD COLUMN IF NOT EXISTS `photoUrl` varchar(1000) NULL;

CREATE TABLE IF NOT EXISTS `WorkSchedule` (
  `id` int NOT NULL,
  `employee_id` int NOT NULL,
  `dayOfWeek` int NOT NULL,
  `workDate` date DEFAULT NULL,
  `startTime` time NOT NULL,
  `endTime` time NOT NULL,
  `capacity` int NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_schedule_employee` (`employee_id`),
  CONSTRAINT `fk_schedule_employee` FOREIGN KEY (`employee_id`) REFERENCES `User` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
ALTER TABLE `WorkSchedule` MODIFY COLUMN `dayOfWeek` int NOT NULL;
ALTER TABLE `WorkSchedule` ADD COLUMN IF NOT EXISTS `workDate` date DEFAULT NULL;

CREATE TABLE IF NOT EXISTS `ScheduleBlock` (
  `id` int NOT NULL,
  `employee_id` int NOT NULL,
  `startAt` datetime(6) NOT NULL,
  `endAt` datetime(6) NOT NULL,
  `reason` varchar(80) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_schedule_block_employee` (`employee_id`),
  CONSTRAINT `fk_block_employee` FOREIGN KEY (`employee_id`) REFERENCES `User` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `CareLog` (
  `id` int NOT NULL,
  `reservation_id` int NOT NULL,
  `employee_id` int NOT NULL,
  `startedAt` datetime(6) NULL,
  `endedAt` datetime(6) NULL,
  `actions` varchar(4000) NULL,
  `distanceKm` double NULL,
  `fed` bit(1) NOT NULL DEFAULT b'0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_care_log_reservation` (`reservation_id`),
  CONSTRAINT `fk_care_log_reservation` FOREIGN KEY (`reservation_id`) REFERENCES `Reservation` (`id`),
  CONSTRAINT `fk_care_log_employee` FOREIGN KEY (`employee_id`) REFERENCES `User` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `CarePhoto` (
  `id` int NOT NULL,
  `careLog_id` int NOT NULL,
  `url` varchar(1000) NOT NULL,
  PRIMARY KEY (`id`),
  CONSTRAINT `fk_care_photo_log` FOREIGN KEY (`careLog_id`) REFERENCES `CareLog` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `PublicComment` (
  `id` int NOT NULL,
  `company_id` int NOT NULL,
  `author_id` int NOT NULL,
  `parent_id` int NULL,
  `body` varchar(4000) NOT NULL,
  `createdAt` datetime(6) NOT NULL,
  `editedAt` datetime(6) NULL,
  `deleted` bit(1) NOT NULL DEFAULT b'0',
  PRIMARY KEY (`id`),
  KEY `idx_comment_company` (`company_id`),
  KEY `idx_comment_parent` (`parent_id`),
  CONSTRAINT `fk_comment_company` FOREIGN KEY (`company_id`) REFERENCES `Company` (`id`),
  CONSTRAINT `fk_comment_author` FOREIGN KEY (`author_id`) REFERENCES `User` (`id`),
  CONSTRAINT `fk_comment_parent` FOREIGN KEY (`parent_id`) REFERENCES `PublicComment` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT IGNORE INTO `EntityIdCounter` (`entity_name`, `last_id`) VALUES
  ('WorkSchedule', 0), ('ScheduleBlock', 0), ('CareLog', 0), ('CarePhoto', 0), ('PublicComment', 0);
