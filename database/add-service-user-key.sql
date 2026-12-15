-- Run once on an old pet_care_coursework database without this key.
-- The local database was already migrated on 2026-11-18; do not rerun there.
-- If the first query returns rows, remove duplicate assignments before adding the key.
SELECT `Service_id`, `employees_id`, COUNT(*) AS copies
FROM `pet_care_coursework`.`Service_User`
GROUP BY `Service_id`, `employees_id`
HAVING COUNT(*) > 1;

-- One service may have many employees and one employee may serve many services.
-- The same pair must occur only once.
ALTER TABLE `pet_care_coursework`.`Service_User`
ADD PRIMARY KEY (`Service_id`, `employees_id`);

-- Keep the join table tidy when a Service or Employee is deleted.
-- Reservation.service_id still prevents deletion of a booked service.
ALTER TABLE `pet_care_coursework`.`Service_User`
DROP FOREIGN KEY `FK2mtu04c5f3gexyhfumynaeg2w`,
DROP FOREIGN KEY `FK3mkcucrggeeh6t3q8guf00syw`,
ADD CONSTRAINT `fk_service_user_service_cascade`
    FOREIGN KEY (`Service_id`) REFERENCES `Service` (`id`) ON DELETE CASCADE,
ADD CONSTRAINT `fk_service_user_employee_cascade`
    FOREIGN KEY (`employees_id`) REFERENCES `User` (`id`) ON DELETE CASCADE;
