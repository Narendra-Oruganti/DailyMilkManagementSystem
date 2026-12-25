-- Safe additive migration for payment tracking.
-- This migration does not drop, truncate, or rewrite existing customer,
-- user, milk_collection, or fat_rate data.
-- Review and back up the database before applying in a production environment.

USE milkapp;

CREATE TABLE IF NOT EXISTS payment (
    payment_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id INT NOT NULL,
    payment_date DATE NOT NULL,
    amount DECIMAL(10,2) NOT NULL,
    payment_method ENUM('CASH','UPI','BANK_TRANSFER') NOT NULL,
    reference_note VARCHAR(255) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_payment_customer
        FOREIGN KEY (customer_id) REFERENCES customer(customer_id),
    CONSTRAINT chk_payment_amount CHECK (amount > 0),
    INDEX idx_payment_customer_date (customer_id, payment_date)
) ENGINE=InnoDB;
