-- Pharmacy Management System (MySQL 8.0.16+)
-- [FIX] = correction to the original ERD, [UML] = field from the class diagram.

CREATE DATABASE IF NOT EXISTS pharmacy_db CHARACTER SET utf8mb4;
USE pharmacy_db;

CREATE TABLE users (                          -- ERD: USER (reserved word in some databases)
    user_id        INT AUTO_INCREMENT PRIMARY KEY,
    full_name      VARCHAR(100) NOT NULL,
    username       VARCHAR(50)  NOT NULL UNIQUE,
    password_hash  VARCHAR(128) NOT NULL,     -- [FIX] needed for login (salted PBKDF2)
    role           VARCHAR(20)  NOT NULL CHECK (role IN ('ADMINISTRATOR','PHARMACIST','CASHIER')),
    email          VARCHAR(100),                            -- [UML]
    phone          VARCHAR(20),                             -- [UML]
    created_date   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,  -- [UML]
    is_active      BOOLEAN      NOT NULL DEFAULT TRUE
);

CREATE TABLE audit_log (
    log_id        INT AUTO_INCREMENT PRIMARY KEY,
    user_id       INT NULL,                 -- [FIX] NULL = failed login, unknown user
    action        VARCHAR(100) NOT NULL,
    details       TEXT,
    log_datetime  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(user_id)
);

CREATE TABLE category (
    category_id    INT AUTO_INCREMENT PRIMARY KEY,
    category_name  VARCHAR(100) NOT NULL UNIQUE,
    description    VARCHAR(255),                -- [UML]
    is_active      BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE supplier (
    supplier_id    INT AUTO_INCREMENT PRIMARY KEY,
    supplier_name  VARCHAR(100) NOT NULL,
    contact_person VARCHAR(100),                -- [UML]
    address        VARCHAR(255),                -- [UML]
    phone          VARCHAR(20),
    email          VARCHAR(100),
    is_active      BOOLEAN NOT NULL DEFAULT TRUE    -- [FIX] soft delete
);

CREATE TABLE customer (
    customer_id  INT AUTO_INCREMENT PRIMARY KEY,
    full_name    VARCHAR(100) NOT NULL,
    phone        VARCHAR(20),
    dob          DATE,
    address      VARCHAR(255),                      -- [UML]
    registered_date DATE NOT NULL DEFAULT (CURRENT_DATE),  -- [UML]
    is_active    BOOLEAN NOT NULL DEFAULT TRUE      -- [FIX] soft delete
);

CREATE TABLE medicine (
    medicine_id            INT AUTO_INCREMENT PRIMARY KEY,
    category_id            INT NOT NULL,
    medicine_code          VARCHAR(30)  NOT NULL UNIQUE,
    brand_name             VARCHAR(100) NOT NULL,
    generic_name           VARCHAR(100) NOT NULL,
    strength               VARCHAR(30),             -- [UML]
    manufacturer           VARCHAR(100),            -- [UML]
    unit_price             DECIMAL(10,2) NOT NULL CHECK (unit_price >= 0),
    reorder_level          INT NOT NULL DEFAULT 0 CHECK (reorder_level >= 0),
    requires_prescription  BOOLEAN NOT NULL DEFAULT FALSE,   -- [FIX] Rx rule
    is_active              BOOLEAN NOT NULL DEFAULT TRUE,    -- [FIX] soft delete
    -- [FIX] Tablet / Syrup / Injection subclasses, stored in one table
    form                   VARCHAR(10) NOT NULL CHECK (form IN ('TABLET','SYRUP','INJECTION','CAPSULE','CREAM','DROP','INHALER')),
    mg_per_tablet          INT,
    coating_type           VARCHAR(50),
    volume_ml              INT,
    concentration          VARCHAR(50),
    dosage_ml              DECIMAL(6,2),
    route                  VARCHAR(50),
    FOREIGN KEY (category_id) REFERENCES category(category_id)
);

CREATE TABLE purchase_order (
    po_id        INT AUTO_INCREMENT PRIMARY KEY,
    supplier_id  INT NOT NULL,                      -- Places
    created_by   INT NOT NULL,                      -- Creates
    order_date   DATE NOT NULL,
    expected_date DATE,                             -- [UML]
    total_cost   DECIMAL(12,2) NOT NULL DEFAULT 0 CHECK (total_cost >= 0),  -- [UML]
    status       VARCHAR(20) NOT NULL DEFAULT 'PENDING'
                 CHECK (status IN ('PENDING','RECEIVED','CANCELLED')),
    FOREIGN KEY (supplier_id) REFERENCES supplier(supplier_id),
    FOREIGN KEY (created_by)  REFERENCES users(user_id)
);

CREATE TABLE purchase_order_item (                  -- Contains (M:N)
    po_item_id        INT AUTO_INCREMENT PRIMARY KEY,  -- [UML]
    po_id             INT NOT NULL,
    medicine_id       INT NOT NULL,
    quantity_ordered  INT NOT NULL CHECK (quantity_ordered > 0),  -- [FIX]
    unit_cost         DECIMAL(10,2) NOT NULL CHECK (unit_cost >= 0),  -- [FIX]
    UNIQUE (po_id, medicine_id),
    FOREIGN KEY (po_id)       REFERENCES purchase_order(po_id),
    FOREIGN KEY (medicine_id) REFERENCES medicine(medicine_id)
);

CREATE TABLE stock_batch (
    batch_id            INT AUTO_INCREMENT PRIMARY KEY,
    medicine_id         INT NOT NULL,               -- Has_Batch
    supplier_id         INT NOT NULL,               -- Supplies
    batch_number        VARCHAR(50) NOT NULL,
    expiry_date         DATE NOT NULL,
    quantity_received   INT NOT NULL CHECK (quantity_received > 0),        -- [UML]
    cost_price          DECIMAL(10,2) NOT NULL CHECK (cost_price >= 0),    -- [UML]
    total_cost          DECIMAL(12,2) AS (quantity_received * cost_price) STORED,  -- calculated
    received_date       DATE NOT NULL DEFAULT (CURRENT_DATE),              -- [UML]
    quantity_remaining  INT NOT NULL CHECK (quantity_remaining >= 0),
    status              VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
                        CHECK (status IN ('ACTIVE','DEPLETED','EXPIRED','DAMAGED')),
    UNIQUE (medicine_id, batch_number),
    UNIQUE (batch_id, medicine_id),
    CHECK (quantity_remaining <= quantity_received),
    INDEX idx_fefo (medicine_id, status, expiry_date),
    FOREIGN KEY (medicine_id) REFERENCES medicine(medicine_id),
    FOREIGN KEY (supplier_id) REFERENCES supplier(supplier_id)
);

CREATE TABLE prescription (
    prescription_id    INT AUTO_INCREMENT PRIMARY KEY,
    customer_id        INT NOT NULL,                -- Brings
    registered_by      INT NOT NULL,                -- Handles
    verified_by        INT NULL,                    -- [FIX] pharmacist who verified/rejected
    doctor_name        VARCHAR(100) NOT NULL,
    doctor_reg_no      VARCHAR(30),                 -- [UML]
    prescription_date  DATE NOT NULL,
    status             VARCHAR(20) NOT NULL DEFAULT 'PENDING'
                       CHECK (status IN ('PENDING','VERIFIED','REJECTED','DISPENSED')),
    rejection_reason   VARCHAR(255),                -- [UML]
    FOREIGN KEY (customer_id)   REFERENCES customer(customer_id),
    FOREIGN KEY (registered_by) REFERENCES users(user_id),
    FOREIGN KEY (verified_by)   REFERENCES users(user_id)
);

CREATE TABLE prescription_item (                    -- Prescribes (M:N)
    item_id              INT AUTO_INCREMENT PRIMARY KEY,  -- [UML]
    prescription_id      INT NOT NULL,
    medicine_id          INT NOT NULL,
    quantity             INT NOT NULL CHECK (quantity > 0),  -- [FIX]
    dosage_instructions  VARCHAR(255),                       -- [FIX]
    UNIQUE (prescription_id, medicine_id),
    FOREIGN KEY (prescription_id) REFERENCES prescription(prescription_id),
    FOREIGN KEY (medicine_id)     REFERENCES medicine(medicine_id)
);

CREATE TABLE sale (
    sale_id          INT AUTO_INCREMENT PRIMARY KEY,
    cashier_id       INT NOT NULL,                  -- Processes
    customer_id      INT NULL,                      -- Makes (NULL = walk-in)
    prescription_id  INT NULL UNIQUE,               -- Fulfilled_By (1:1)
    sale_datetime    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    subtotal         DECIMAL(12,2) NOT NULL CHECK (subtotal >= 0),             -- [UML]
    discount         DECIMAL(12,2) NOT NULL DEFAULT 0 CHECK (discount >= 0),   -- [UML]
    total            DECIMAL(12,2) NOT NULL CHECK (total >= 0),
    payment_method   VARCHAR(10) NOT NULL CHECK (payment_method IN ('CASH','CARD')),
    status           VARCHAR(20) NOT NULL DEFAULT 'COMPLETED',
    CHECK (total = subtotal - discount),
    FOREIGN KEY (cashier_id)      REFERENCES users(user_id),
    FOREIGN KEY (customer_id)     REFERENCES customer(customer_id),
    FOREIGN KEY (prescription_id) REFERENCES prescription(prescription_id)
);

-- [FIX] Includes is M:N, not 1:N (one batch is sold across many sales)
CREATE TABLE sale_item (
    sale_item_id  INT AUTO_INCREMENT PRIMARY KEY,
    sale_id       INT NOT NULL,
    medicine_id   INT NOT NULL,
    batch_id      INT NOT NULL,
    quantity      INT NOT NULL CHECK (quantity > 0),
    unit_price    DECIMAL(10,2) NOT NULL CHECK (unit_price >= 0),  -- price at time of sale
    line_total    DECIMAL(12,2) AS (quantity * unit_price) STORED,  -- [UML] calculated
    UNIQUE (sale_id, batch_id),
    UNIQUE (sale_item_id, sale_id),
    FOREIGN KEY (sale_id) REFERENCES sale(sale_id),
    FOREIGN KEY (batch_id, medicine_id) REFERENCES stock_batch(batch_id, medicine_id)
);

CREATE TABLE sales_return (                         -- ERD: RETURN (reserved word)
    return_id      INT AUTO_INCREMENT PRIMARY KEY,
    sale_id        INT NOT NULL,                    -- Has_Return
    sale_item_id   INT NOT NULL,                    -- [FIX] which item came back
    quantity       INT NOT NULL CHECK (quantity > 0),
    reason         VARCHAR(255) NOT NULL,
    return_date    DATE NOT NULL DEFAULT (CURRENT_DATE),   -- [UML]
    requested_by   INT NOT NULL,                           -- [UML]
    approved_by    INT NULL,                               -- [UML]
    restocked      BOOLEAN NOT NULL DEFAULT FALSE,         -- [UML]
    refund_amount  DECIMAL(10,2) NOT NULL CHECK (refund_amount >= 0),
    status         VARCHAR(20) NOT NULL DEFAULT 'PENDING'
                   CHECK (status IN ('PENDING','APPROVED','REJECTED')),
    FOREIGN KEY (sale_id) REFERENCES sale(sale_id),
    FOREIGN KEY (requested_by) REFERENCES users(user_id),
    FOREIGN KEY (approved_by)  REFERENCES users(user_id),
    FOREIGN KEY (sale_item_id, sale_id) REFERENCES sale_item(sale_item_id, sale_id)
);
