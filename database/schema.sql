-- Milk Collection & Payment Management System
-- Schema, seed data, and the reference queries used by the DAO layer.

CREATE DATABASE IF NOT EXISTS milkapp;
USE milkapp;

DROP TABLE IF EXISTS milk_collection;
DROP TABLE IF EXISTS users;
DROP TABLE IF EXISTS fat_rate;
DROP TABLE IF EXISTS customer;

CREATE TABLE customer (
    customer_id  INT AUTO_INCREMENT PRIMARY KEY,
    name         VARCHAR(100) NOT NULL,
    phone        VARCHAR(20)  NOT NULL,
    village      VARCHAR(100),
    created_at   TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE fat_rate (
    fat   DECIMAL(4,1) PRIMARY KEY,
    rate  DECIMAL(8,2) NOT NULL
);

CREATE TABLE users (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    username      VARCHAR(50) UNIQUE NOT NULL,
    password_hash VARCHAR(64) NOT NULL,
    role          ENUM('ADMIN','CUSTOMER') NOT NULL,
    customer_id   INT NULL,
    CONSTRAINT fk_users_customer FOREIGN KEY (customer_id) REFERENCES customer(customer_id)
);

CREATE TABLE milk_collection (
    collection_id INT AUTO_INCREMENT PRIMARY KEY,
    customer_id   INT NOT NULL,
    entry_date    DATE NOT NULL,
    shift         ENUM('MORNING','EVENING') NOT NULL,
    milk_qty      DECIMAL(6,2) NOT NULL,
    fat           DECIMAL(4,1) NOT NULL,
    rate          DECIMAL(8,2) NOT NULL,
    amount        DECIMAL(10,2) NOT NULL,
    CONSTRAINT fk_milk_customer FOREIGN KEY (customer_id) REFERENCES customer(customer_id),
    CONSTRAINT uq_customer_day_shift UNIQUE (customer_id, entry_date, shift)
);

-- Seed: sample fat/rate slabs (admin can add/edit more via the Fat Rate screen)
INSERT INTO fat_rate (fat, rate) VALUES
    (5.0, 40.00),
    (6.0, 45.00),
    (7.0, 50.00),
    (8.0, 55.00);

-- Seed: default admin login -> username admin, password admin123
-- Password hash below is SHA-256("admin123"); change it after first login.
INSERT INTO users (username, password_hash, role, customer_id) VALUES
    ('admin', '240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9', 'ADMIN', NULL);

-- ============================================================
-- Reference queries (mirrors the DAO layer in src/main/java)
-- ============================================================

-- Add a customer
-- INSERT INTO customer (name, phone, village) VALUES (?, ?, ?);

-- Record a milk entry (rate is looked up from fat_rate by the DAO before this insert)
-- INSERT INTO milk_collection (customer_id, entry_date, shift, milk_qty, fat, rate, amount)
-- VALUES (?, ?, ?, ?, ?, ?, ?)
-- ON DUPLICATE KEY UPDATE milk_qty = ?, fat = ?, rate = ?, amount = ?;

-- Monthly bill total for a customer
-- SELECT SUM(amount) AS total_amount, SUM(milk_qty) AS total_milk
-- FROM milk_collection
-- WHERE customer_id = ? AND MONTH(entry_date) = ? AND YEAR(entry_date) = ?;

-- Day-wise breakdown for a customer's month (used for the bill detail table)
-- SELECT entry_date, shift, milk_qty, fat, rate, amount
-- FROM milk_collection
-- WHERE customer_id = ? AND MONTH(entry_date) = ? AND YEAR(entry_date) = ?
-- ORDER BY entry_date, shift;

-- Full history for a customer (any month)
-- SELECT * FROM milk_collection WHERE customer_id = ? ORDER BY entry_date DESC;

-- Search customers by name/phone (admin milk-entry search box)
-- SELECT * FROM customer WHERE name LIKE CONCAT('%', ?, '%') OR phone LIKE CONCAT('%', ?, '%');
