-- Synthetic records for the disposable CI database used by PetCareApiIntegrationTest.
USE `pet_care_coursework`;

INSERT INTO `Company` (`id`, `active`, `name`, `city`, `address`, `latitude`, `longitude`)
VALUES (1, b'1', 'Pet Care Test Company', 'Vilnius', 'Test address', 54.6872, 25.2797);

INSERT INTO `User` (`DTYPE`, `id`, `blocked`, `firstName`, `lastName`, `role`, `username`, `passwordHash`, `active`, `company_id`)
VALUES
  ('Employee', 1, b'0', 'Test', 'Employee', 'EMPLOYEE', 'lab2_darbuotojas_01',
   'pbkdf2-sha256$600000$FuWxChVlJKEGLzAW9FPhCw==$qjj73ynBS+uaKMekWSeEnauPnHAggdiu7Bg6nYcIVXA=', b'1', 1),
  ('Client', 2, b'0', 'Test', 'Client', 'CLIENT', 'klientas',
   'pbkdf2-sha256$600000$Bw3x8THNnSRdnHIKEuqm4A==$MWFWjIGeRjcfhauLHBs+caTmE5+OpTKjVeYxeCelwFI=', NULL, NULL);

INSERT INTO `Pet` (`id`, `name`, `size`, `species`, `owner_id`)
VALUES (1, 'Test dog', 'SMALL', 'DOG', 2);

INSERT INTO `Service` (`id`, `active`, `name`, `durationMinutes`, `price`, `company_id`, `serviceType`)
VALUES (1, b'1', 'Test dog walk', 30, 12.50, 1, 'WALKING');

INSERT INTO `Service_User` (`Service_id`, `employees_id`) VALUES (1, 1);

UPDATE `EntityIdCounter` SET `last_id` = 1 WHERE `entity_name` IN ('Company', 'Pet', 'Service');
UPDATE `EntityIdCounter` SET `last_id` = 2 WHERE `entity_name` = 'User';
