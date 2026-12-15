-- Run once on an existing pet_care_coursework database before starting either application.
-- This preserves existing IDs and starts each counter after the largest saved ID.
CREATE TABLE IF NOT EXISTS `pet_care_coursework`.`EntityIdCounter` (
  `entity_name` varchar(32) NOT NULL,
  `last_id` int NOT NULL,
  PRIMARY KEY (`entity_name`)
) ENGINE=InnoDB;

INSERT INTO `pet_care_coursework`.`EntityIdCounter` (`entity_name`, `last_id`) VALUES
  ('Address', (SELECT COALESCE(MAX(`id`), 0) FROM `pet_care_coursework`.`Address`)),
  ('Company', (SELECT COALESCE(MAX(`id`), 0) FROM `pet_care_coursework`.`Company`)),
  ('Incident', (SELECT COALESCE(MAX(`id`), 0) FROM `pet_care_coursework`.`Incident`)),
  ('Message', (SELECT COALESCE(MAX(`id`), 0) FROM `pet_care_coursework`.`Message`)),
  ('Pet', (SELECT COALESCE(MAX(`id`), 0) FROM `pet_care_coursework`.`Pet`)),
  ('Reservation', (SELECT COALESCE(MAX(`id`), 0) FROM `pet_care_coursework`.`Reservation`)),
  ('Service', (SELECT COALESCE(MAX(`id`), 0) FROM `pet_care_coursework`.`Service`)),
  ('User', (SELECT COALESCE(MAX(`id`), 0) FROM `pet_care_coursework`.`User`))
ON DUPLICATE KEY UPDATE `last_id` = GREATEST(`last_id`, VALUES(`last_id`));
