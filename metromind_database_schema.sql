-- WARNING: Schema reference only. Do not run this file unchanged
-- against a server that already has MetroMind data or an unrelated
-- schema. It contains CREATE DATABASE and USE metromind.
-- It creates empty tables and does not insert historical records.
-- ============================================================
-- MetroMind Database Schema
-- Database: metromind
-- Purpose : Create all 14 tables and their relationships
-- Engine  : InnoDB
-- Charset : utf8mb4
-- ============================================================

CREATE DATABASE `metromind`
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

USE `metromind`;

-- ------------------------------------------------------------
-- 1. USERS
-- ------------------------------------------------------------
CREATE TABLE `users` (
    `user_id` INT NOT NULL AUTO_INCREMENT,
    `username` VARCHAR(50) NOT NULL,
    `password_hash` VARCHAR(255) NOT NULL,
    `role` ENUM('PASSENGER', 'ADMIN') NOT NULL,
    `created_at` TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`user_id`),
    UNIQUE KEY `username` (`username`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ------------------------------------------------------------
-- 2. STATIONS
-- ------------------------------------------------------------
CREATE TABLE `stations` (
    `station_id` INT NOT NULL AUTO_INCREMENT,
    `station_code` VARCHAR(10) NOT NULL,
    `station_name` VARCHAR(100) NOT NULL,
    `location` VARCHAR(150) DEFAULT NULL,
    `status` ENUM('OPERATIONAL', 'CLOSED', 'MAINTENANCE') DEFAULT 'OPERATIONAL',
    PRIMARY KEY (`station_id`),
    UNIQUE KEY `station_code` (`station_code`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ------------------------------------------------------------
-- 3. ROUTES
-- ------------------------------------------------------------
CREATE TABLE `routes` (
    `route_id` INT NOT NULL AUTO_INCREMENT,
    `route_name` VARCHAR(100) NOT NULL,
    `route_type` ENUM('SHORTEST', 'MIN_INTERCHANGE', 'FASTEST') DEFAULT 'SHORTEST',
    `active` TINYINT(1) DEFAULT '1',
    `created_at` TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`route_id`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ------------------------------------------------------------
-- 4. TRAINS
-- ------------------------------------------------------------
CREATE TABLE `trains` (
    `train_id` INT NOT NULL AUTO_INCREMENT,
    `train_number` VARCHAR(20) NOT NULL,
    `train_name` VARCHAR(100) NOT NULL,
    `capacity` INT NOT NULL,
    `status` ENUM('RUNNING', 'STOPPED', 'DELAYED', 'CANCELLED') DEFAULT 'STOPPED',
    `current_station_id` INT DEFAULT NULL,
    PRIMARY KEY (`train_id`),
    UNIQUE KEY `train_number` (`train_number`),
    KEY `current_station_id` (`current_station_id`),
    CONSTRAINT `trains_ibfk_1`
        FOREIGN KEY (`current_station_id`) REFERENCES `stations` (`station_id`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ------------------------------------------------------------
-- 5. PASSENGERS
-- ------------------------------------------------------------
CREATE TABLE `passengers` (
    `passenger_id` INT NOT NULL AUTO_INCREMENT,
    `user_id` INT NOT NULL,
    `full_name` VARCHAR(100) NOT NULL,
    `email` VARCHAR(100) DEFAULT NULL,
    `phone` VARCHAR(15) DEFAULT NULL,
    `passenger_type` ENUM('REGULAR', 'STUDENT', 'SENIOR') DEFAULT 'REGULAR',
    PRIMARY KEY (`passenger_id`),
    UNIQUE KEY `user_id` (`user_id`),
    UNIQUE KEY `email` (`email`),
    CONSTRAINT `passengers_ibfk_1`
        FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ------------------------------------------------------------
-- 6. JOURNEYS
-- ------------------------------------------------------------
CREATE TABLE `journeys` (
    `journey_id` INT NOT NULL AUTO_INCREMENT,
    `passenger_id` INT NOT NULL,
    `route_id` INT DEFAULT NULL,
    `source_station_id` INT NOT NULL,
    `destination_station_id` INT NOT NULL,
    `journey_status` ENUM('PLANNED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED') DEFAULT 'PLANNED',
    `started_at` DATETIME DEFAULT NULL,
    `completed_at` DATETIME DEFAULT NULL,
    PRIMARY KEY (`journey_id`),
    KEY `passenger_id` (`passenger_id`),
    KEY `route_id` (`route_id`),
    KEY `source_station_id` (`source_station_id`),
    KEY `destination_station_id` (`destination_station_id`),
    CONSTRAINT `journeys_ibfk_1`
        FOREIGN KEY (`passenger_id`) REFERENCES `passengers` (`passenger_id`),
    CONSTRAINT `journeys_ibfk_2`
        FOREIGN KEY (`route_id`) REFERENCES `routes` (`route_id`),
    CONSTRAINT `journeys_ibfk_3`
        FOREIGN KEY (`source_station_id`) REFERENCES `stations` (`station_id`),
    CONSTRAINT `journeys_ibfk_4`
        FOREIGN KEY (`destination_station_id`) REFERENCES `stations` (`station_id`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ------------------------------------------------------------
-- 7. CROWD STATUS
-- ------------------------------------------------------------
CREATE TABLE `crowd_status` (
    `crowd_id` INT NOT NULL AUTO_INCREMENT,
    `station_id` INT NOT NULL,
    `passenger_count` INT NOT NULL DEFAULT '0',
    `crowd_level` ENUM('LOW', 'MEDIUM', 'HIGH') NOT NULL,
    `recorded_at` TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`crowd_id`),
    KEY `station_id` (`station_id`),
    CONSTRAINT `crowd_status_ibfk_1`
        FOREIGN KEY (`station_id`) REFERENCES `stations` (`station_id`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ------------------------------------------------------------
-- 8. EMERGENCIES
-- ------------------------------------------------------------
CREATE TABLE `emergencies` (
    `emergency_id` INT NOT NULL AUTO_INCREMENT,
    `station_id` INT DEFAULT NULL,
    `train_id` INT DEFAULT NULL,
    `reported_by` INT DEFAULT NULL,
    `emergency_level` ENUM('LOW', 'MEDIUM', 'HIGH', 'CRITICAL') NOT NULL,
    `description` VARCHAR(500) NOT NULL,
    `emergency_status` ENUM('REPORTED', 'IN_PROGRESS', 'RESOLVED') DEFAULT 'REPORTED',
    `reported_at` TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
    `resolved_at` DATETIME DEFAULT NULL,
    PRIMARY KEY (`emergency_id`),
    KEY `station_id` (`station_id`),
    KEY `train_id` (`train_id`),
    KEY `reported_by` (`reported_by`),
    CONSTRAINT `emergencies_ibfk_1`
        FOREIGN KEY (`station_id`) REFERENCES `stations` (`station_id`),
    CONSTRAINT `emergencies_ibfk_2`
        FOREIGN KEY (`train_id`) REFERENCES `trains` (`train_id`),
    CONSTRAINT `emergencies_ibfk_3`
        FOREIGN KEY (`reported_by`) REFERENCES `users` (`user_id`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ------------------------------------------------------------
-- 9. MAINTENANCE
-- ------------------------------------------------------------
CREATE TABLE `maintenance` (
    `maintenance_id` INT NOT NULL AUTO_INCREMENT,
    `train_id` INT DEFAULT NULL,
    `station_id` INT DEFAULT NULL,
    `description` VARCHAR(500) NOT NULL,
    `maintenance_status` ENUM('PENDING', 'IN_PROGRESS', 'COMPLETED') DEFAULT 'PENDING',
    `scheduled_at` DATETIME DEFAULT NULL,
    `completed_at` DATETIME DEFAULT NULL,
    PRIMARY KEY (`maintenance_id`),
    KEY `train_id` (`train_id`),
    KEY `station_id` (`station_id`),
    CONSTRAINT `maintenance_ibfk_1`
        FOREIGN KEY (`train_id`) REFERENCES `trains` (`train_id`),
    CONSTRAINT `maintenance_ibfk_2`
        FOREIGN KEY (`station_id`) REFERENCES `stations` (`station_id`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ------------------------------------------------------------
-- 10. METRO CARDS
-- ------------------------------------------------------------
CREATE TABLE `metro_cards` (
    `card_id` INT NOT NULL AUTO_INCREMENT,
    `card_number` VARCHAR(30) NOT NULL,
    `passenger_id` INT NOT NULL,
    `balance` DECIMAL(10,2) NOT NULL DEFAULT '0.00',
    `card_status` ENUM('ACTIVE', 'BLOCKED', 'EXPIRED') DEFAULT 'ACTIVE',
    `issued_at` TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`card_id`),
    UNIQUE KEY `card_number` (`card_number`),
    KEY `passenger_id` (`passenger_id`),
    CONSTRAINT `metro_cards_ibfk_1`
        FOREIGN KEY (`passenger_id`) REFERENCES `passengers` (`passenger_id`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ------------------------------------------------------------
-- 11. ROUTE STATIONS
-- ------------------------------------------------------------
CREATE TABLE `route_stations` (
    `route_id` INT NOT NULL,
    `station_id` INT NOT NULL,
    `stop_order` INT NOT NULL,
    `distance_from_start` DECIMAL(8,2) DEFAULT '0.00',
    PRIMARY KEY (`route_id`, `stop_order`),
    UNIQUE KEY `route_id` (`route_id`, `station_id`),
    KEY `station_id` (`station_id`),
    CONSTRAINT `route_stations_ibfk_1`
        FOREIGN KEY (`route_id`) REFERENCES `routes` (`route_id`),
    CONSTRAINT `route_stations_ibfk_2`
        FOREIGN KEY (`station_id`) REFERENCES `stations` (`station_id`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ------------------------------------------------------------
-- 12. SYSTEM LOGS
-- ------------------------------------------------------------
CREATE TABLE `system_logs` (
    `log_id` BIGINT NOT NULL AUTO_INCREMENT,
    `user_id` INT DEFAULT NULL,
    `event_type` VARCHAR(50) NOT NULL,
    `message` VARCHAR(500) NOT NULL,
    `created_at` TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`log_id`),
    KEY `user_id` (`user_id`),
    CONSTRAINT `system_logs_ibfk_1`
        FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ------------------------------------------------------------
-- 13. TICKETS
-- ------------------------------------------------------------
CREATE TABLE `tickets` (
    `ticket_id` INT NOT NULL AUTO_INCREMENT,
    `ticket_code` VARCHAR(30) NOT NULL,
    `passenger_id` INT NOT NULL,
    `journey_id` INT NOT NULL,
    `fare` DECIMAL(10,2) NOT NULL,
    `ticket_status` ENUM('BOOKED', 'USED', 'CANCELLED') DEFAULT 'BOOKED',
    `booked_at` TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`ticket_id`),
    UNIQUE KEY `ticket_code` (`ticket_code`),
    KEY `passenger_id` (`passenger_id`),
    KEY `journey_id` (`journey_id`),
    CONSTRAINT `tickets_ibfk_1`
        FOREIGN KEY (`passenger_id`) REFERENCES `passengers` (`passenger_id`),
    CONSTRAINT `tickets_ibfk_2`
        FOREIGN KEY (`journey_id`) REFERENCES `journeys` (`journey_id`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ------------------------------------------------------------
-- 14. TRANSACTIONS
-- ------------------------------------------------------------
CREATE TABLE `transactions` (
    `transaction_id` INT NOT NULL AUTO_INCREMENT,
    `card_id` INT DEFAULT NULL,
    `ticket_id` INT DEFAULT NULL,
    `transaction_type` ENUM('RECHARGE', 'FARE_DEDUCTION', 'REFUND') NOT NULL,
    `amount` DECIMAL(10,2) NOT NULL,
    `transaction_time` TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`transaction_id`),
    KEY `card_id` (`card_id`),
    KEY `ticket_id` (`ticket_id`),
    CONSTRAINT `transactions_ibfk_1`
        FOREIGN KEY (`card_id`) REFERENCES `metro_cards` (`card_id`),
    CONSTRAINT `transactions_ibfk_2`
        FOREIGN KEY (`ticket_id`) REFERENCES `tickets` (`ticket_id`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================
-- End of MetroMind database schema
-- Total tables: 14
-- Note: This script recreates table structure only; it does not
--       insert the existing records/data.
-- ============================================================
