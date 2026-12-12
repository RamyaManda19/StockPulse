-- ==========================================================
-- StockPulse Inventory Management System - MySQL Schema
-- ==========================================================

CREATE DATABASE IF NOT EXISTS stockpulse
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE stockpulse;

-- ----------------------------------------------------------
-- Table 1: products
-- ----------------------------------------------------------
CREATE TABLE IF NOT EXISTS products (
    id INT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(150) NOT NULL,
    sku VARCHAR(50) NOT NULL UNIQUE,
    category VARCHAR(100) NOT NULL DEFAULT 'General',
    description TEXT,
    price DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    quantity INT NOT NULL DEFAULT 0,
    threshold INT NOT NULL DEFAULT 10,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT chk_products_price CHECK (price >= 0),
    CONSTRAINT chk_products_quantity CHECK (quantity >= 0),
    CONSTRAINT chk_products_threshold CHECK (threshold >= 0),
    INDEX idx_products_name (name),
    INDEX idx_products_category (category),
    INDEX idx_products_quantity (quantity)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------
-- Table 2: notifications
-- ----------------------------------------------------------
CREATE TABLE IF NOT EXISTS notifications (
    id INT PRIMARY KEY AUTO_INCREMENT,
    product_id INT NOT NULL,
    message VARCHAR(255) NOT NULL,
    notification_type VARCHAR(30) NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notifications_product
        FOREIGN KEY (product_id) REFERENCES products(id)
        ON DELETE CASCADE,
    CONSTRAINT chk_notification_type CHECK (notification_type IN ('LOW_STOCK', 'OUT_OF_STOCK')),
    INDEX idx_notifications_product_id (product_id),
    INDEX idx_notifications_is_read (is_read),
    INDEX idx_notifications_type (notification_type),
    INDEX idx_notifications_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------
-- Table 3: stock_movements
-- ----------------------------------------------------------
CREATE TABLE IF NOT EXISTS stock_movements (
    id INT PRIMARY KEY AUTO_INCREMENT,
    product_id INT NOT NULL,
    movement_type VARCHAR(10) NOT NULL,
    quantity INT NOT NULL,
    previous_quantity INT NOT NULL,
    new_quantity INT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_stock_movements_product
        FOREIGN KEY (product_id) REFERENCES products(id)
        ON DELETE CASCADE,
    CONSTRAINT chk_movement_type CHECK (movement_type IN ('IN', 'OUT')),
    CONSTRAINT chk_movement_qty CHECK (quantity > 0),
    CONSTRAINT chk_movement_prev_qty CHECK (previous_quantity >= 0),
    CONSTRAINT chk_movement_new_qty CHECK (new_quantity >= 0),
    INDEX idx_movements_product_id (product_id),
    INDEX idx_movements_type (movement_type),
    INDEX idx_movements_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------
-- Sample Seed Data (Idempotent insert using INSERT IGNORE)
-- ----------------------------------------------------------
INSERT IGNORE INTO products (id, name, sku, category, description, price, quantity, threshold) VALUES
(1, 'ThinkPad X1 Carbon Gen 12', 'SP-ELEC-001', 'Electronics', '14-inch business ultrabook with Intel Core Ultra 7 and 32GB RAM', 1499.00, 22, 8),
(2, 'Logitech MX Master 3S', 'SP-ACC-002', 'Accessories', 'Ergonomic wireless performance mouse with MagSpeed scroll wheel', 99.99, 5, 10),
(3, 'Keychron K2 Pro Mechanical', 'SP-ACC-003', 'Accessories', 'Wireless QMK/VIA mechanical keyboard with hot-swappable switches', 119.00, 0, 10),
(4, 'Dell UltraSharp 27 4K Monitor', 'SP-ELEC-004', 'Electronics', '27-inch IPS Black panel USB-C hub monitor', 579.50, 14, 5),
(5, 'Samsung 990 PRO 2TB NVMe', 'SP-STR-005', 'Storage', 'PCIe 4.0 M.2 internal solid state drive', 169.99, 6, 8),
(6, 'Ubiquiti UniFi 6 Pro AP', 'SP-NET-006', 'Networking', 'Dual-band WiFi 6 enterprise ceiling access point', 159.00, 18, 6),
(7, 'Anker 7-in-1 USB-C Hub', 'SP-ACC-007', 'Accessories', '4K HDMI, 100W PD, SD/microSD card reader adapter', 39.99, 0, 12),
(8, 'Brother HL-L2350DW Laser', 'SP-OFF-008', 'Office Equipment', 'Compact monochrome laser printer with wireless networking', 149.00, 11, 4);

INSERT IGNORE INTO stock_movements (id, product_id, movement_type, quantity, previous_quantity, new_quantity) VALUES
(1, 1, 'IN', 22, 0, 22),
(2, 2, 'IN', 15, 0, 15),
(3, 2, 'OUT', 10, 15, 5),
(4, 3, 'IN', 10, 0, 10),
(5, 3, 'OUT', 10, 10, 0),
(6, 4, 'IN', 14, 0, 14),
(7, 5, 'IN', 12, 0, 12),
(8, 5, 'OUT', 6, 12, 6),
(9, 6, 'IN', 18, 0, 18),
(10, 7, 'IN', 8, 0, 8),
(11, 7, 'OUT', 8, 8, 0),
(12, 8, 'IN', 11, 0, 11);

INSERT IGNORE INTO notifications (id, product_id, message, notification_type, is_read) VALUES
(1, 2, 'Warning! Logitech MX Master 3S stock is running low. Available quantity: 5. Threshold: 10.', 'LOW_STOCK', FALSE),
(2, 3, 'Alert! Keychron K2 Pro Mechanical is out of stock. Please restock immediately.', 'OUT_OF_STOCK', FALSE),
(3, 5, 'Warning! Samsung 990 PRO 2TB NVMe stock is running low. Available quantity: 6. Threshold: 8.', 'LOW_STOCK', FALSE),
(4, 7, 'Alert! Anker 7-in-1 USB-C Hub is out of stock. Please restock immediately.', 'OUT_OF_STOCK', TRUE);
