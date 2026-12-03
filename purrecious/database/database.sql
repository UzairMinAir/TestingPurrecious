-- Purrecious & Pawsome - Pet Boarding and Grooming System
-- Import this file in phpMyAdmin (or: mysql -u root < database.sql)

CREATE DATABASE IF NOT EXISTS pet_booking_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE pet_booking_db;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS booking, payment, schedule, grooming, boarding, service, pet, outlet, staff, customer;
SET FOREIGN_KEY_CHECKS = 1;

CREATE TABLE customer (
  customerID       INT AUTO_INCREMENT PRIMARY KEY,
  customerAddress  VARCHAR(255) NULL,
  customerName     VARCHAR(100) NOT NULL,
  customerEmail    VARCHAR(150) NOT NULL UNIQUE,
  customerPassword VARCHAR(255) NOT NULL,
  customerPhone    VARCHAR(30)  NOT NULL
) ENGINE=InnoDB;

CREATE TABLE staff (
  staffID       INT AUTO_INCREMENT PRIMARY KEY,
  position      VARCHAR(80)  NOT NULL,
  accessLevel   VARCHAR(50)  NOT NULL DEFAULT 'Staff',      -- 'Admin' or 'Staff'
  staffName     VARCHAR(100) NOT NULL,
  staffEmail    VARCHAR(150) NOT NULL UNIQUE,               -- added: used for login
  staffPassword VARCHAR(255) NOT NULL,
  staffPhone    VARCHAR(30)  NOT NULL,
  supervisorID  INT NULL,
  FOREIGN KEY (supervisorID) REFERENCES staff(staffID) ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE TABLE outlet (
  outletID      INT AUTO_INCREMENT PRIMARY KEY,
  outletName    VARCHAR(120) NOT NULL,
  outletAddress VARCHAR(255) NOT NULL,
  outletPhone   VARCHAR(30)  NOT NULL,
  outletEmail   VARCHAR(150) NOT NULL
) ENGINE=InnoDB;

CREATE TABLE pet (
  petID             INT AUTO_INCREMENT PRIMARY KEY,
  petName           VARCHAR(100) NOT NULL,
  breed             VARCHAR(100) NOT NULL,
  age               INT NOT NULL DEFAULT 0,
  weight            DECIMAL(6,2) NOT NULL DEFAULT 0,
  notes             TEXT NULL,
  vaccinationStatus VARCHAR(30) NOT NULL DEFAULT 'Up to date',  -- added: shown in storyboard
  customerID        INT NOT NULL,
  FOREIGN KEY (customerID) REFERENCES customer(customerID) ON DELETE CASCADE
) ENGINE=InnoDB;

-- Service is the parent of Boarding / Grooming (specialisation in ERD)
CREATE TABLE service (
  serviceID   INT AUTO_INCREMENT PRIMARY KEY,
  serviceName VARCHAR(120) NOT NULL,
  serviceType VARCHAR(20)  NOT NULL,                        -- 'Boarding' or 'Grooming'
  price       DECIMAL(10,2) NOT NULL,                       -- per night (Boarding) / per session (Grooming)
  serviceDesc TEXT NULL,
  staffID     INT NULL,
  outletID    INT NULL,                                     -- NULL = available at every outlet
  FOREIGN KEY (staffID)  REFERENCES staff(staffID)   ON DELETE SET NULL,
  FOREIGN KEY (outletID) REFERENCES outlet(outletID) ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE TABLE boarding (
  serviceID    INT PRIMARY KEY,
  boardingType VARCHAR(80) NOT NULL,
  roomType     VARCHAR(80) NOT NULL,
  FOREIGN KEY (serviceID) REFERENCES service(serviceID) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE grooming (
  serviceID      INT PRIMARY KEY,
  groomingType   VARCHAR(80) NOT NULL,
  serviceDetails TEXT NULL,
  FOREIGN KEY (serviceID) REFERENCES service(serviceID) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE schedule (
  scheduleID    INT AUTO_INCREMENT PRIMARY KEY,
  scheduleDate  DATE NOT NULL,                              -- added: storyboard shows a date per schedule
  startTime     TIME NOT NULL,
  endTime       TIME NOT NULL,
  totalSlot     INT NOT NULL DEFAULT 5,                     -- added: storyboard shows "3/5"
  availableSlot INT NOT NULL DEFAULT 5,
  outletID      INT NOT NULL,
  FOREIGN KEY (outletID) REFERENCES outlet(outletID) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE payment (
  paymentID     INT AUTO_INCREMENT PRIMARY KEY,
  amount        DECIMAL(10,2) NOT NULL,
  paymentMethod VARCHAR(50) NULL,
  paymentDate   DATETIME NULL,
  paymentStatus VARCHAR(50) NOT NULL DEFAULT 'Pending'
) ENGINE=InnoDB AUTO_INCREMENT=101;

CREATE TABLE booking (
  bookingID       INT AUTO_INCREMENT PRIMARY KEY,
  bookingDate     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  appointmentDate DATETIME NOT NULL,
  checkInDate     DATE NOT NULL,                            -- added: per-booking dates
  checkOutDate    DATE NULL,                                -- NULL for grooming
  totalAmount     DECIMAL(10,2) NOT NULL,
  bookingStatus   VARCHAR(50) NOT NULL DEFAULT 'Pending',   -- Pending / Confirmed / Completed / Cancelled
  petID           INT NOT NULL,
  serviceID       INT NOT NULL,
  paymentID       INT NOT NULL UNIQUE,
  scheduleID      INT NOT NULL,
  staffID         INT NULL,                                 -- staff handling the booking
  FOREIGN KEY (petID)      REFERENCES pet(petID),
  FOREIGN KEY (serviceID)  REFERENCES service(serviceID),
  FOREIGN KEY (paymentID)  REFERENCES payment(paymentID),
  FOREIGN KEY (scheduleID) REFERENCES schedule(scheduleID),
  FOREIGN KEY (staffID)    REFERENCES staff(staffID) ON DELETE SET NULL
) ENGINE=InnoDB AUTO_INCREMENT=101;

-- ------------------------------------------------------------------
-- SAMPLE DATA   (staff password: staff123 | customer password: customer123)
-- ------------------------------------------------------------------
INSERT INTO staff (staffID, position, accessLevel, staffName, staffEmail, staffPassword, staffPhone, supervisorID) VALUES
(1,'Operations Manager','Admin','Nurul Izzati','staff@purrecious.com','$2a$12$qyYeQ9Q0RsYHz9IpVFhhn.I1zOUU9LkFWAK/fuynX4tDukcsLz0sG','012-3456789',NULL),
(2,'Senior Groomer','Staff','Amir Hakim','amir@purrecious.com','$2a$12$qyYeQ9Q0RsYHz9IpVFhhn.I1zOUU9LkFWAK/fuynX4tDukcsLz0sG','013-9876543',1);

INSERT INTO customer (customerID, customerAddress, customerName, customerEmail, customerPassword, customerPhone) VALUES
(1,'12, Jalan Melati 3, 75450 Ayer Keroh, Melaka','Muhammad Uzair','customer@demo.com','$2a$12$Vo6p.9ZCvTt2o.YqLYZp2e6i4jT3713gNnhuBfYlsB/SFNz/KsU/G','012-3456789'),
(2,'8, Jalan Kenanga, 75050 Melaka','Sarah Abdullah','sarah@demo.com','$2a$12$Vo6p.9ZCvTt2o.YqLYZp2e6i4jT3713gNnhuBfYlsB/SFNz/KsU/G','011-2233445'),
(3,'33, Taman Bukit Baru, 75150 Melaka','Raj Kumar','raj@demo.com','$2a$12$Vo6p.9ZCvTt2o.YqLYZp2e6i4jT3713gNnhuBfYlsB/SFNz/KsU/G','016-7788990');

INSERT INTO outlet (outletID, outletName, outletAddress, outletPhone, outletEmail) VALUES
(1,'Ayer Keroh Branch','17, Jalan Takh 15, Taman Ayer Keroh Heights, 75450 Ayer Keroh, Melaka','06-232 1234','ayerkeroh@purrecious.com'),
(2,'Plaza Semabok Branch','45, Jln PS1, Plaza Semabok, 75050 Melaka','06-232 5678','semabok@purrecious.com');

INSERT INTO pet (petID, petName, breed, age, weight, notes, vaccinationStatus, customerID) VALUES
(1,'Miko','Persian',2,4.20,'Sensitive to loud noises','Up to date',1),
(2,'Luna','Scottish Fold',3,3.80,'','Up to date',1),
(3,'Oreo','DSH',4,5.10,'Needs medication twice a day','Overdue',2),
(4,'Mochi','Munchkin',1,2.90,'','Up to date',2),
(5,'Tiger','Bengal',2,5.50,'Very active','Up to date',3);

INSERT INTO service (serviceID, serviceName, serviceType, price, serviceDesc, staffID, outletID) VALUES
(1,'Studio Room','Boarding',50.00,'Cosy individual room for solo cats with daily care and 24/7 monitoring.',1,NULL),
(2,'Suite Room','Boarding',80.00,'Spacious room with premium bedding, toys and extra daily playtime.',1,NULL),
(3,'Queening Suite Room','Boarding',120.00,'Luxury suite with private play area and live camera - the royal experience.',1,NULL),
(4,'Basic Grooming','Grooming',60.00,'Bath, blow dry, brushing and nail trim.',2,NULL),
(5,'Premium Grooming','Grooming',90.00,'Full groom with haircut, ear cleaning, teeth brushing and nail trim.',2,NULL),
(6,'Special Treatments','Grooming',120.00,'Medicated bath, de-matting and spa treatment for cats with special needs.',2,NULL);

INSERT INTO boarding (serviceID, boardingType, roomType) VALUES (1,'Standard','Studio'),(2,'Premium','Suite'),(3,'Luxury','Queening Suite');
INSERT INTO grooming (serviceID, groomingType, serviceDetails) VALUES
(4,'Basic','Bath, blow dry, brushing, nail trim'),
(5,'Premium','Bath, haircut, ear cleaning, teeth brushing, nail trim'),
(6,'Special','Medicated bath, de-matting, spa treatment');

INSERT INTO schedule (scheduleID, scheduleDate, startTime, endTime, totalSlot, availableSlot, outletID) VALUES
(1, CURDATE(),                  '09:00','12:00',5,3,1),
(2, CURDATE(),                  '13:00','17:00',5,1,1),
(3, CURDATE(),                  '09:00','12:00',5,4,2),
(4, CURDATE() + INTERVAL 1 DAY, '09:00','12:00',5,5,2),
(5, CURDATE() + INTERVAL 1 DAY, '13:00','17:00',5,2,1),
(6, CURDATE() + INTERVAL 3 DAY, '09:00','12:00',5,4,1),
(7, CURDATE() + INTERVAL 4 DAY, '09:00','12:00',5,5,2),
(8, CURDATE() + INTERVAL 5 DAY, '09:00','12:00',5,5,1),
(9, CURDATE() - INTERVAL 5 DAY, '09:00','12:00',5,4,2);

INSERT INTO payment (paymentID, amount, paymentMethod, paymentDate, paymentStatus) VALUES
(101,160.00,'Online Banking',NOW() - INTERVAL 1 DAY,'Paid'),
(102, 90.00,"E-Wallet (Touch 'n Go)",NOW() - INTERVAL 1 DAY,'Paid'),
(103,100.00,NULL,NULL,'Pending'),
(104, 60.00,'Debit / Credit Card',NOW() - INTERVAL 6 DAY,'Paid');

INSERT INTO booking (bookingID, bookingDate, appointmentDate, checkInDate, checkOutDate, totalAmount, bookingStatus, petID, serviceID, paymentID, scheduleID, staffID) VALUES
(101, NOW() - INTERVAL 1 DAY, CONCAT(CURDATE() + INTERVAL 3 DAY,' 09:00:00'), CURDATE() + INTERVAL 3 DAY, CURDATE() + INTERVAL 5 DAY, 160.00,'Confirmed',1,2,101,6,1),
(102, NOW() - INTERVAL 1 DAY, CONCAT(CURDATE(),' 09:00:00'), CURDATE(), NULL, 90.00,'Confirmed',2,5,102,3,2),
(103, NOW(),                  CONCAT(CURDATE(),' 09:00:00'), CURDATE(), CURDATE() + INTERVAL 2 DAY, 100.00,'Pending',3,1,103,1,NULL),
(104, NOW() - INTERVAL 6 DAY, CONCAT(CURDATE() - INTERVAL 5 DAY,' 09:00:00'), CURDATE() - INTERVAL 5 DAY, NULL, 60.00,'Completed',2,4,104,9,2);
