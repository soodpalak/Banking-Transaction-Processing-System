-- Banking Transaction Processing System
-- Database schema for a fresh MySQL installation.

CREATE DATABASE IF NOT EXISTS banking_transaction_system;
USE banking_transaction_system;

-- 1. CUSTOMER
CREATE TABLE `CUSTOMER` (
    `customer_id` BIGINT NOT NULL AUTO_INCREMENT,
    `full_name` VARCHAR(100) NOT NULL,
    `email` VARCHAR(150) NOT NULL,
    `phone` VARCHAR(15) NOT NULL,
    `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
        `password_hash` VARCHAR(255) DEFAULT NULL,
        `activation_code_hash` VARCHAR(255) DEFAULT NULL,
        `activation_code_expires_at` DATETIME DEFAULT NULL,
        `activated_at` DATETIME DEFAULT NULL,
        `activation_attempts` INT NOT NULL DEFAULT '0',
        `transaction_pin_hash` VARCHAR(255) DEFAULT NULL,
        `pin_attempts` INT NOT NULL DEFAULT '0',
        `pin_locked_until` DATETIME DEFAULT NULL,
        `pin_set_at` DATETIME DEFAULT NULL,
    PRIMARY KEY (`customer_id`),
    UNIQUE KEY `uq_customer_email` (`email`),
    UNIQUE KEY `uq_customer_phone` (`phone`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;


-- 2. ACCOUNT
CREATE TABLE `ACCOUNT` (
    `account_id` BIGINT NOT NULL AUTO_INCREMENT,
    `customer_id` BIGINT NOT NULL,
    `account_number` VARCHAR(20) NOT NULL,
    `balance` DECIMAL(19,2) NOT NULL DEFAULT '0.00',
    `status` VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`account_id`),
    UNIQUE KEY `uq_account_number` (`account_number`),
    KEY `idx_account_customer` (`customer_id`),
    CONSTRAINT `fk_account_customer`
        FOREIGN KEY (`customer_id`)
        REFERENCES `CUSTOMER` (`customer_id`)
        ON DELETE RESTRICT
        ON UPDATE CASCADE,
    CONSTRAINT `chk_account_balance`
        CHECK (`balance` >= 0),
    CONSTRAINT `chk_account_status`
        CHECK (`status` IN ('ACTIVE', 'INACTIVE', 'BLOCKED'))
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;


-- 3. ACCOUNT_NUMBER_SEQUENCE
CREATE TABLE `ACCOUNT_NUMBER_SEQUENCE` (
    `sequence_name` VARCHAR(50) NOT NULL,
    `last_number` BIGINT NOT NULL,
    PRIMARY KEY (`sequence_name`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;


-- 4. TRANSACTION
CREATE TABLE `TRANSACTION` (
    `transaction_id` VARCHAR(64) NOT NULL,
    `type` VARCHAR(20) NOT NULL,
    `amount` DECIMAL(19,2) NOT NULL,
    `status` VARCHAR(20) NOT NULL,
    `source_account_id` BIGINT DEFAULT NULL,
    `destination_account_id` BIGINT DEFAULT NULL,
    `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`transaction_id`),
    KEY `idx_transaction_source` (`source_account_id`),
    KEY `idx_transaction_destination` (`destination_account_id`),
    KEY `idx_transaction_status_date` (`status`, `created_at`),
    KEY `idx_transaction_type_date` (`type`, `created_at`),
    CONSTRAINT `fk_transaction_destination`
        FOREIGN KEY (`destination_account_id`)
        REFERENCES `ACCOUNT` (`account_id`),
    CONSTRAINT `fk_transaction_source`
        FOREIGN KEY (`source_account_id`)
        REFERENCES `ACCOUNT` (`account_id`),
  CONSTRAINT `chk_transaction_accounts`
      CHECK (
          `status` = 'FAILED'
          OR
          (
              `type` = 'DEPOSIT'
              AND `source_account_id` IS NULL
              AND `destination_account_id` IS NOT NULL
          )
          OR
          (
              `type` = 'WITHDRAWAL'
              AND `source_account_id` IS NOT NULL
              AND `destination_account_id` IS NULL
          )
          OR
          (
              `type` = 'TRANSFER'
              AND `source_account_id` IS NOT NULL
              AND `destination_account_id` IS NOT NULL
              AND `source_account_id` <> `destination_account_id`
          )
      ),
    CONSTRAINT `chk_transaction_amount`
        CHECK (`status` = 'FAILED' OR `amount` > 0),
    CONSTRAINT `chk_transaction_status`
        CHECK (`status` IN ('SUCCESS', 'FAILED', 'REJECTED')),
    CONSTRAINT `chk_transaction_type`
        CHECK (`type` IN ('DEPOSIT', 'WITHDRAWAL', 'TRANSFER'))
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;


-- 5. FAILED_TRANSACTION
CREATE TABLE `FAILED_TRANSACTION` (
    `failure_id` BIGINT NOT NULL AUTO_INCREMENT,
    `transaction_id` VARCHAR(64) NOT NULL,
    `error_category` VARCHAR(50) NOT NULL,
    `reason` VARCHAR(500) NOT NULL,
    `failed_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `http_status` INT NOT NULL DEFAULT '400',
    `response_message` VARCHAR(500) NOT NULL DEFAULT 'Transaction failed',
    `attempted_source_account_id` BIGINT DEFAULT NULL,
    `attempted_destination_account_id` BIGINT DEFAULT NULL,
    PRIMARY KEY (`failure_id`),
    UNIQUE KEY `uq_failed_transaction` (`transaction_id`),
    KEY `idx_failure_category_date` (`error_category`, `failed_at`),
    CONSTRAINT `fk_failed_transaction`
        FOREIGN KEY (`transaction_id`)
        REFERENCES `TRANSACTION` (`transaction_id`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;


-- 6. TRANSACTION_AUDIT
CREATE TABLE `TRANSACTION_AUDIT` (
    `audit_id` BIGINT NOT NULL AUTO_INCREMENT,
    `transaction_id` VARCHAR(64) NOT NULL,
    `event_type` VARCHAR(50) NOT NULL,
    `event_timestamp` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `thread_name` VARCHAR(100) NOT NULL,
    `duration_ms` BIGINT DEFAULT NULL,
    `details` VARCHAR(500) DEFAULT NULL,
    PRIMARY KEY (`audit_id`),
    KEY `idx_audit_transaction_time` (`transaction_id`, `event_timestamp`),
    CONSTRAINT `fk_audit_transaction`
        FOREIGN KEY (`transaction_id`)
        REFERENCES `TRANSACTION` (`transaction_id`),
    CONSTRAINT `chk_audit_duration`
        CHECK (`duration_ms` IS NULL OR `duration_ms` >= 0)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;



-- 7. BENEFICIARY
CREATE TABLE `BENEFICIARY` (
    `beneficiary_id` BIGINT NOT NULL AUTO_INCREMENT,
    `owner_account_id` BIGINT NOT NULL,
    `beneficiary_account_id` BIGINT NOT NULL,
    `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (`beneficiary_id`),

    UNIQUE KEY `uk_owner_beneficiary_account`
        (`owner_account_id`, `beneficiary_account_id`),

    KEY `idx_beneficiary_target` (`beneficiary_account_id`),

    CONSTRAINT `fk_beneficiary_owner`
        FOREIGN KEY (`owner_account_id`)
        REFERENCES `ACCOUNT` (`account_id`)
        ON DELETE CASCADE,

    CONSTRAINT `fk_beneficiary_account`
        FOREIGN KEY (`beneficiary_account_id`)
        REFERENCES `ACCOUNT` (`account_id`)
        ON DELETE CASCADE,

    CONSTRAINT `chk_beneficiary_not_self`
        CHECK (`owner_account_id` <> `beneficiary_account_id`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;
