-- =====================================================
-- Parking Management System - Database Schema
-- Database: MySQL
-- =====================================================

-- Create the database
CREATE DATABASE IF NOT EXISTS parking_system;
USE parking_system;

-- Drop tables if they exist (for clean re-runs)
DROP TABLE IF EXISTS parking_records;
DROP TABLE IF EXISTS vehicles;
DROP TABLE IF EXISTS parking_slots;
DROP TABLE IF EXISTS users;

-- =====================================================
-- Table: users
-- Stores login credentials and role (admin/user)
-- =====================================================
CREATE TABLE users (
    user_id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(100) NOT NULL,
    role VARCHAR(20) NOT NULL DEFAULT 'user'
);

-- =====================================================
-- Table: parking_slots
-- All physical slots in the parking lot
-- status: Available | Occupied | Reserved
-- =====================================================
CREATE TABLE parking_slots (
    slot_id INT AUTO_INCREMENT PRIMARY KEY,
    slot_number VARCHAR(10) NOT NULL UNIQUE,
    status VARCHAR(20) NOT NULL DEFAULT 'Available'
);

-- =====================================================
-- Table: vehicles
-- Records every vehicle that enters the system
-- =====================================================
CREATE TABLE vehicles (
    vehicle_id INT AUTO_INCREMENT PRIMARY KEY,
    vehicle_number VARCHAR(20) NOT NULL,
    vehicle_type VARCHAR(20) NOT NULL
);

-- =====================================================
-- Table: parking_records
-- Entry/exit history with fee calculation
-- =====================================================
CREATE TABLE parking_records (
    record_id INT AUTO_INCREMENT PRIMARY KEY,
    vehicle_id INT NOT NULL,
    slot_id INT NOT NULL,
    entry_time DATETIME NOT NULL,
    exit_time DATETIME DEFAULT NULL,
    fee DECIMAL(10,2) DEFAULT 0.00,
    FOREIGN KEY (vehicle_id) REFERENCES vehicles(vehicle_id),
    FOREIGN KEY (slot_id) REFERENCES parking_slots(slot_id)
);

-- =====================================================
-- Sample Data
-- =====================================================

-- Default admin + user (plain text passwords for beginner simplicity).
-- In production, hash passwords with BCrypt.
INSERT INTO users (username, password, role) VALUES
('admin', 'admin123', 'admin'),
('pramod', 'pass123', 'user');

-- Create 10 parking slots (S01 to S10)
INSERT INTO parking_slots (slot_number, status) VALUES
('S01', 'Available'),
('S02', 'Available'),
('S03', 'Available'),
('S04', 'Available'),
('S05', 'Available'),
('S06', 'Available'),
('S07', 'Available'),
('S08', 'Available'),
('S09', 'Available'),
('S10', 'Available');
