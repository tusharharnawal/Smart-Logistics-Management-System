-- Smart Logistics Management System - Reference MySQL Schema
-- Note: The Android Studio app uses a mirroring local SQLite database
-- (smart_logistics.db) so it runs offline out of the box on any emulator/device.

CREATE DATABASE IF NOT EXISTS smart_logistics;
USE smart_logistics;

CREATE TABLE warehouses (
    code VARCHAR(10) PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    city VARCHAR(80) NOT NULL,
    capacity INT NOT NULL,
    used_stock INT NOT NULL DEFAULT 0,
    manager_name VARCHAR(100),
    phone VARCHAR(30),
    map_x FLOAT NOT NULL,
    map_y FLOAT NOT NULL
);

CREATE TABLE route_edges (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    from_code VARCHAR(10) NOT NULL,
    to_code VARCHAR(10) NOT NULL,
    distance_km DOUBLE NOT NULL,
    travel_hours DOUBLE NOT NULL,
    traffic_level ENUM('LOW', 'MODERATE', 'HIGH') NOT NULL DEFAULT 'MODERATE',
    FOREIGN KEY (from_code) REFERENCES warehouses(code),
    FOREIGN KEY (to_code) REFERENCES warehouses(code)
);

CREATE TABLE drivers (
    id VARCHAR(20) PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    phone VARCHAR(30),
    vehicle_number VARCHAR(30),
    vehicle_type VARCHAR(50),
    status ENUM('AVAILABLE', 'ON_DELIVERY', 'OFF_DUTY') NOT NULL DEFAULT 'AVAILABLE',
    current_city VARCHAR(10),
    completed_deliveries INT NOT NULL DEFAULT 0
);

CREATE TABLE customers (
    id VARCHAR(20) PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(120),
    phone VARCHAR(30),
    company VARCHAR(120),
    city VARCHAR(80)
);

CREATE TABLE shipments (
    id VARCHAR(20) PRIMARY KEY,
    customer_id VARCHAR(20),
    customer_name VARCHAR(100),
    origin_code VARCHAR(10) NOT NULL,
    destination_code VARCHAR(10) NOT NULL,
    status ENUM('PENDING', 'SCHEDULED', 'IN_TRANSIT', 'OUT_FOR_DELIVERY', 'DELIVERED') NOT NULL DEFAULT 'PENDING',
    priority TINYINT NOT NULL COMMENT '1=CRITICAL, 2=HIGH, 3=MEDIUM, 4=LOW',
    weight_kg DOUBLE NOT NULL,
    distance_km DOUBLE NOT NULL,
    route_path VARCHAR(255),
    driver_id VARCHAR(20),
    driver_name VARCHAR(100),
    description VARCHAR(255),
    deadline_millis BIGINT NOT NULL,
    created_at_millis BIGINT NOT NULL,
    updated_at_millis BIGINT NOT NULL,
    FOREIGN KEY (customer_id) REFERENCES customers(id),
    FOREIGN KEY (origin_code) REFERENCES warehouses(code),
    FOREIGN KEY (destination_code) REFERENCES warehouses(code),
    FOREIGN KEY (driver_id) REFERENCES drivers(id)
);
select * from shipments;

CREATE TABLE shipment_events (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    shipment_id VARCHAR(20) NOT NULL,
    status VARCHAR(40) NOT NULL,
    location VARCHAR(10) NOT NULL,
    note TEXT,
    timestamp_millis BIGINT NOT NULL,
    FOREIGN KEY (shipment_id) REFERENCES shipments(id) ON DELETE CASCADE
);
select * from shipment_events;


-- Sample seed hubs
INSERT INTO warehouses VALUES
('DEL', 'North Central Hub', 'Delhi', 5000, 3920, 'Rajesh Sharma', '+91-98110-10011', 0.45, 0.14),
('JAI', 'Rajputana Depot', 'Jaipur', 2500, 1480, 'Priya Verma', '+91-98290-20022', 0.31, 0.27),
('AMD', 'Gujarat Gateway', 'Ahmedabad', 3600, 2610, 'Karan Patel', '+91-98250-30033', 0.18, 0.42),
('KOL', 'Eastern Port Hub', 'Kolkata', 4200, 3150, 'Ananya Bose', '+91-98300-40044', 0.84, 0.41),
('MUM', 'West Coast Terminal', 'Mumbai', 5500, 4480, 'Vikram Deshmukh', '+91-98200-50055', 0.22, 0.60),
('HYD', 'Deccan Freight Hub', 'Hyderabad', 3800, 2490, 'Suresh Reddy', '+91-98490-60066', 0.50, 0.65),
('BLR', 'Silicon Valley Hub', 'Bengaluru', 4500, 3420, 'Meera Nair', '+91-98450-70077', 0.39, 0.85),
('CHN', 'Coromandel Port', 'Chennai', 4000, 2900, 'Arjun Iyer', '+91-98400-80088', 0.63, 0.83);
