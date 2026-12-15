
/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `pet_care_coursework` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci */;

USE `pet_care_coursework`;
CREATE TABLE `EntityIdCounter` (
  `entity_name` varchar(32) NOT NULL,
  `last_id` int NOT NULL,
  PRIMARY KEY (`entity_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `Address` (
  `id` int(11) NOT NULL,
  `city` varchar(255) DEFAULT NULL,
  `country` varchar(255) DEFAULT NULL,
  `postalCode` varchar(255) DEFAULT NULL,
  `stateOrProvince` varchar(255) DEFAULT NULL,
  `streetAddressLine1` varchar(255) DEFAULT NULL,
  `streetAddressLine2` varchar(255) DEFAULT NULL,
  `company_id` int(11) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FKpbcyvtmjnsgpaqmmf02hq0c0t` (`company_id`),
  CONSTRAINT `FKpbcyvtmjnsgpaqmmf02hq0c0t` FOREIGN KEY (`company_id`) REFERENCES `Company` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `Company` (
  `id` int(11) NOT NULL,
  `active` bit(1) NOT NULL,
  `address` varchar(255) DEFAULT NULL,
  `city` varchar(255) DEFAULT NULL,
  `description` varchar(255) DEFAULT NULL,
  `name` varchar(255) DEFAULT NULL,
  `latitude` double DEFAULT NULL,
  `longitude` double DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_company_city` (`city`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `Incident` (
  `id` int(11) NOT NULL,
  `dateChanged` datetime(6) DEFAULT NULL,
  `incidentMessage` varchar(4000) DEFAULT NULL,
  `incidentStatus` enum('ACCEPTED','CANCELLED','CREATED','RESOLVED') DEFAULT NULL,
  `regDate` datetime(6) DEFAULT NULL,
  `reporter_id` int(11) DEFAULT NULL,
  `reservation_id` int(11) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FKrjvt6ladts63ys5tav1c1u90k` (`reporter_id`),
  KEY `FKrx4kn4jjvmdclr6qonhalw7pm` (`reservation_id`),
  CONSTRAINT `FKrjvt6ladts63ys5tav1c1u90k` FOREIGN KEY (`reporter_id`) REFERENCES `User` (`id`),
  CONSTRAINT `FKrx4kn4jjvmdclr6qonhalw7pm` FOREIGN KEY (`reservation_id`) REFERENCES `Reservation` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `Message` (
  `DTYPE` varchar(31) NOT NULL,
  `id` int(11) NOT NULL,
  `dateCreated` datetime(6) DEFAULT NULL,
  `edited` bit(1) NOT NULL,
  `messageBody` varchar(4000) DEFAULT NULL,
  `messageTitle` varchar(255) DEFAULT NULL,
  `readAt` datetime(6) DEFAULT NULL,
  `rating` int(11) DEFAULT NULL,
  `reservation_id` int(11) DEFAULT NULL,
  `sender_id` int(11) DEFAULT NULL,
  `recipient_id` int(11) DEFAULT NULL,
  `targetUser_id` int(11) DEFAULT NULL,
  `targetCompany_id` int(11) DEFAULT NULL,
  `reviewActive` bit(1) DEFAULT NULL,
  `petBehaviorRating` int(11) DEFAULT NULL,
  `reviewSlot` varchar(80) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK_review_slot` (`reviewSlot`),
  KEY `FKigtk1fyrb6785ktu62yhhqf1c` (`reservation_id`),
  KEY `FKcrnfc5k5lxdfurq3b97o52dnv` (`sender_id`),
  KEY `fk_message_recipient` (`recipient_id`),
  KEY `fk_review_target_user` (`targetUser_id`),
  KEY `fk_review_target_company` (`targetCompany_id`),
  CONSTRAINT `FKcrnfc5k5lxdfurq3b97o52dnv` FOREIGN KEY (`sender_id`) REFERENCES `User` (`id`),
  CONSTRAINT `FKigtk1fyrb6785ktu62yhhqf1c` FOREIGN KEY (`reservation_id`) REFERENCES `Reservation` (`id`),
  CONSTRAINT `fk_message_recipient` FOREIGN KEY (`recipient_id`) REFERENCES `User` (`id`),
  CONSTRAINT `fk_review_target_user` FOREIGN KEY (`targetUser_id`) REFERENCES `User` (`id`),
  CONSTRAINT `fk_review_target_company` FOREIGN KEY (`targetCompany_id`) REFERENCES `Company` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `Pet` (
  `id` int(11) NOT NULL,
  `breed` varchar(255) DEFAULT NULL,
  `description` varchar(255) DEFAULT NULL,
  `name` varchar(255) DEFAULT NULL,
  `photoUrl` varchar(1000) DEFAULT NULL,
  `size` enum('LARGE','MEDIUM','SMALL') DEFAULT NULL,
  `species` enum('BIRD','CAT','DOG','OTHER','RABBIT','REPTILE','RODENT') DEFAULT NULL,
  `owner_id` int(11) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FKfk4syeo66thh4jp13i8dlhp0k` (`owner_id`),
  CONSTRAINT `FKfk4syeo66thh4jp13i8dlhp0k` FOREIGN KEY (`owner_id`) REFERENCES `User` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `Reservation` (
  `id` int(11) NOT NULL,
  `date` varchar(255) DEFAULT NULL,
  `status` enum('CANCELLED','COMPLETED','CONFIRMED','IN_PROGRESS','PENDING','REJECTED') DEFAULT NULL,
  `time` varchar(255) DEFAULT NULL,
  `client_id` int(11) DEFAULT NULL,
  `employee_id` int(11) DEFAULT NULL,
  `pet_id` int(11) DEFAULT NULL,
  `service_id` int(11) DEFAULT NULL,
  `clientHidden` bit(1) NOT NULL DEFAULT b'0',
  `statusReason` varchar(500) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FKem79yg16xvg4n1enxkkpu5ttk` (`client_id`),
  KEY `FKdajaw6t6hgk1q0h44odbsxsof` (`employee_id`),
  KEY `FK8yd69qakyljtnpemob34b2o47` (`pet_id`),
  KEY `FKi9kf3t6nufufjut0qyhylk7qh` (`service_id`),
  KEY `idx_reservation_employee_date_status` (`employee_id`, `date`, `status`),
  CONSTRAINT `FK8yd69qakyljtnpemob34b2o47` FOREIGN KEY (`pet_id`) REFERENCES `Pet` (`id`),
  CONSTRAINT `FKdajaw6t6hgk1q0h44odbsxsof` FOREIGN KEY (`employee_id`) REFERENCES `User` (`id`),
  CONSTRAINT `FKem79yg16xvg4n1enxkkpu5ttk` FOREIGN KEY (`client_id`) REFERENCES `User` (`id`),
  CONSTRAINT `FKi9kf3t6nufufjut0qyhylk7qh` FOREIGN KEY (`service_id`) REFERENCES `Service` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `Service` (
  `id` int(11) NOT NULL,
  `active` bit(1) NOT NULL,
  `description` varchar(255) DEFAULT NULL,
  `durationMinutes` int(11) NOT NULL,
  `name` varchar(255) DEFAULT NULL,
  `price` double NOT NULL,
  `company_id` int(11) DEFAULT NULL,
  `serviceType` varchar(80) DEFAULT NULL,
  `allowedSpecies` varchar(255) DEFAULT NULL,
  `allowedSizes` varchar(80) DEFAULT NULL,
  `locationType` varchar(80) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FK8xpccaejrtwsiyhefldwa0hos` (`company_id`),
  KEY `idx_service_active` (`active`),
  CONSTRAINT `FK8xpccaejrtwsiyhefldwa0hos` FOREIGN KEY (`company_id`) REFERENCES `Company` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `Service_User` (
  `Service_id` int(11) NOT NULL,
  `employees_id` int(11) NOT NULL,
  PRIMARY KEY (`Service_id`, `employees_id`),
  KEY `FK3mkcucrggeeh6t3q8guf00syw` (`employees_id`),
  KEY `FK2mtu04c5f3gexyhfumynaeg2w` (`Service_id`),
  CONSTRAINT `fk_service_user_service_cascade` FOREIGN KEY (`Service_id`) REFERENCES `Service` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_service_user_employee_cascade` FOREIGN KEY (`employees_id`) REFERENCES `User` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `User` (
  `DTYPE` varchar(31) NOT NULL,
  `id` int(11) NOT NULL,
  `blocked` bit(1) NOT NULL,
  `email` varchar(255) DEFAULT NULL,
  `firstName` varchar(255) DEFAULT NULL,
  `lastName` varchar(255) DEFAULT NULL,
  `passwordHash` varchar(255) DEFAULT NULL,
  `phone` varchar(255) DEFAULT NULL,
  `role` enum('ADMIN','CLIENT','COMPANY_OWNER','EMPLOYEE') DEFAULT NULL,
  `username` varchar(255) DEFAULT NULL,
  `active` bit(1) DEFAULT NULL,
  `description` varchar(255) DEFAULT NULL,
  `company_id` int(11) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK_petcare_username` (`username`),
  KEY `FK1w9rdxn4dh1ej5lkpywwbakix` (`company_id`),
  CONSTRAINT `FK1w9rdxn4dh1ej5lkpywwbakix` FOREIGN KEY (`company_id`) REFERENCES `Company` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
CREATE TABLE `WorkSchedule` (
  `id` int(11) NOT NULL,
  `employee_id` int(11) NOT NULL,
  `dayOfWeek` int(11) NOT NULL,
  `workDate` date DEFAULT NULL,
  `startTime` time NOT NULL,
  `endTime` time NOT NULL,
  `capacity` int(11) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_schedule_employee` (`employee_id`),
  CONSTRAINT `fk_schedule_employee` FOREIGN KEY (`employee_id`) REFERENCES `User` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
CREATE TABLE `ScheduleBlock` (
  `id` int(11) NOT NULL,
  `employee_id` int(11) NOT NULL,
  `startAt` datetime(6) NOT NULL,
  `endAt` datetime(6) NOT NULL,
  `reason` varchar(80) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_schedule_block_employee` (`employee_id`),
  CONSTRAINT `fk_block_employee` FOREIGN KEY (`employee_id`) REFERENCES `User` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
CREATE TABLE `CareLog` (
  `id` int(11) NOT NULL,
  `reservation_id` int(11) NOT NULL,
  `employee_id` int(11) NOT NULL,
  `startedAt` datetime(6) DEFAULT NULL,
  `endedAt` datetime(6) DEFAULT NULL,
  `actions` varchar(4000) DEFAULT NULL,
  `distanceKm` double DEFAULT NULL,
  `fed` bit(1) NOT NULL DEFAULT b'0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_care_log_reservation` (`reservation_id`),
  KEY `fk_care_log_employee` (`employee_id`),
  CONSTRAINT `fk_care_log_employee` FOREIGN KEY (`employee_id`) REFERENCES `User` (`id`),
  CONSTRAINT `fk_care_log_reservation` FOREIGN KEY (`reservation_id`) REFERENCES `Reservation` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
CREATE TABLE `CarePhoto` (
  `id` int(11) NOT NULL,
  `careLog_id` int(11) NOT NULL,
  `url` varchar(1000) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `fk_care_photo_log` (`careLog_id`),
  CONSTRAINT `fk_care_photo_log` FOREIGN KEY (`careLog_id`) REFERENCES `CareLog` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
CREATE TABLE `PublicComment` (
  `id` int(11) NOT NULL,
  `company_id` int(11) DEFAULT NULL,
  `provider_id` int(11) DEFAULT NULL,
  `author_id` int(11) NOT NULL,
  `parent_id` int(11) DEFAULT NULL,
  `body` varchar(4000) NOT NULL,
  `createdAt` datetime(6) NOT NULL,
  `editedAt` datetime(6) DEFAULT NULL,
  `deleted` bit(1) NOT NULL DEFAULT b'0',
  PRIMARY KEY (`id`),
  KEY `idx_comment_company` (`company_id`),
  KEY `idx_comment_parent` (`parent_id`),
  KEY `fk_comment_author` (`author_id`),
  CONSTRAINT `fk_comment_author` FOREIGN KEY (`author_id`) REFERENCES `User` (`id`),
  CONSTRAINT `fk_comment_company` FOREIGN KEY (`company_id`) REFERENCES `Company` (`id`),
  CONSTRAINT `fk_comment_provider` FOREIGN KEY (`provider_id`) REFERENCES `User` (`id`),
  CONSTRAINT `ck_comment_profile` CHECK ((`company_id` IS NULL) <> (`provider_id` IS NULL)),
  CONSTRAINT `fk_comment_parent` FOREIGN KEY (`parent_id`) REFERENCES `PublicComment` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
CREATE TABLE `ApiSession` (
  `token_hash` char(64) NOT NULL,
  `user_id` int(11) NOT NULL,
  `expires_at` datetime(6) NOT NULL,
  PRIMARY KEY (`token_hash`),
  KEY `idx_api_session_user` (`user_id`),
  CONSTRAINT `fk_api_session_user` FOREIGN KEY (`user_id`) REFERENCES `User` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
INSERT INTO `EntityIdCounter` (`entity_name`, `last_id`) VALUES
  ('Address', 0), ('CareLog', 0), ('CarePhoto', 0), ('Company', 0), ('Incident', 0),
  ('Message', 0), ('Pet', 0), ('PublicComment', 0), ('Reservation', 0),
  ('ScheduleBlock', 0), ('Service', 0), ('User', 0), ('WorkSchedule', 0);
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;
