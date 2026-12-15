-- Run after schema.sql and rest-api-extension.sql, or once on an existing database.
-- Preserve existing data. Verify it first; invalid rows cause the migration to fail.
USE `pet_care_coursework`;

ALTER TABLE `User`
  MODIFY COLUMN `username` varchar(255) NOT NULL,
  MODIFY COLUMN `passwordHash` varchar(255) NOT NULL,
  MODIFY COLUMN `role` enum('ADMIN','CLIENT','COMPANY_OWNER','EMPLOYEE') NOT NULL;

ALTER TABLE `Reservation`
  ADD COLUMN IF NOT EXISTS `statusReason` varchar(500) DEFAULT NULL,
  MODIFY COLUMN `date` varchar(255) NOT NULL,
  MODIFY COLUMN `time` varchar(255) NOT NULL,
  MODIFY COLUMN `status` enum('CANCELLED','COMPLETED','CONFIRMED','IN_PROGRESS','PENDING','REJECTED') NOT NULL,
  MODIFY COLUMN `client_id` int(11) NOT NULL,
  MODIFY COLUMN `employee_id` int(11) NOT NULL,
  MODIFY COLUMN `pet_id` int(11) NOT NULL,
  MODIFY COLUMN `service_id` int(11) NOT NULL;

ALTER TABLE `Message`
  ADD COLUMN IF NOT EXISTS `reviewIdentity` varchar(80)
    GENERATED ALWAYS AS (CASE WHEN `DTYPE` = 'Review'
      THEN CONCAT(`reservation_id`, ':', `sender_id`) ELSE NULL END) PERSISTENT;
CREATE UNIQUE INDEX IF NOT EXISTS `uq_review_identity` ON `Message` (`reviewIdentity`);

ALTER TABLE `Service`
  ADD CONSTRAINT IF NOT EXISTS `ck_service_values`
    CHECK (`price` >= 0 AND `durationMinutes` > 0);
ALTER TABLE `Reservation`
  ADD CONSTRAINT IF NOT EXISTS `ck_reservation_date_time`
    CHECK (`date` REGEXP '^[0-9]{4}-(0[1-9]|1[0-2])-(0[1-9]|[12][0-9]|3[01])$'
      AND CAST(SUBSTRING(`date`, 9, 2) AS UNSIGNED)
        <= DAY(LAST_DAY(CONCAT(SUBSTRING(`date`, 1, 7), '-01')))
      AND `time` REGEXP '^([01][0-9]|2[0-3]):[0-5][0-9]$');
ALTER TABLE `Message`
  ADD CONSTRAINT IF NOT EXISTS `ck_message_participants`
    CHECK (`reservation_id` IS NOT NULL AND `sender_id` IS NOT NULL);
ALTER TABLE `Message`
  ADD CONSTRAINT IF NOT EXISTS `ck_review_fields`
    CHECK (`DTYPE` <> 'Review' OR
      (`rating` BETWEEN 1 AND 5 AND `reviewActive` IS NOT NULL
       AND (`targetUser_id` IS NULL) <> (`targetCompany_id` IS NULL)
       AND (`petBehaviorRating` IS NULL OR `petBehaviorRating` BETWEEN 1 AND 5)));
ALTER TABLE `WorkSchedule`
  DROP CONSTRAINT IF EXISTS `ck_work_schedule_values`,
  ADD CONSTRAINT `ck_work_schedule_values`
    CHECK (`dayOfWeek` BETWEEN 1 AND 7 AND (`startTime` < `endTime` OR `endTime` = '00:00:00') AND `capacity` > 0);
ALTER TABLE `WorkSchedule`
  ADD CONSTRAINT IF NOT EXISTS `ck_work_schedule_date`
    CHECK (`workDate` IS NULL OR `dayOfWeek` = WEEKDAY(`workDate`) + 1);
ALTER TABLE `ScheduleBlock`
  ADD CONSTRAINT IF NOT EXISTS `ck_schedule_block_interval`
    CHECK (`startAt` < `endAt`);
ALTER TABLE `CareLog`
  ADD CONSTRAINT IF NOT EXISTS `ck_care_log_values`
    CHECK ((`distanceKm` IS NULL OR `distanceKm` >= 0)
      AND (`startedAt` IS NULL OR `endedAt` IS NULL OR `startedAt` <= `endedAt`));

ALTER TABLE PublicComment
  MODIFY COLUMN company_id int NULL,
  ADD COLUMN IF NOT EXISTS provider_id int NULL,
  ADD CONSTRAINT IF NOT EXISTS ck_comment_profile CHECK ((company_id IS NULL) <> (provider_id IS NULL));
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.REFERENTIAL_CONSTRAINTS
  WHERE CONSTRAINT_SCHEMA = DATABASE() AND TABLE_NAME = 'PublicComment' AND CONSTRAINT_NAME = 'fk_comment_provider') = 0,
  'ALTER TABLE PublicComment ADD CONSTRAINT fk_comment_provider FOREIGN KEY (provider_id) REFERENCES User (id)', 'DO 0');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
