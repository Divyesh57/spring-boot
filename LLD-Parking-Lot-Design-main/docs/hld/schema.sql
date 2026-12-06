-- High-Level Design (HLD) Relational Schema for Parking Lot Management System
-- Aligns with domain models and enums in com.parkinglot

CREATE TABLE parking_lots (
    lot_id              VARCHAR(64) PRIMARY KEY,
    name                VARCHAR(120) NOT NULL,
    allocation_strategy VARCHAR(32)  NOT NULL DEFAULT 'BEST_FIT',
    created_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE parking_floors (
    floor_id     VARCHAR(64) PRIMARY KEY,
    lot_id       VARCHAR(64) NOT NULL REFERENCES parking_lots(lot_id),
    floor_number INT         NOT NULL,
    CONSTRAINT uq_lot_floor_number UNIQUE (lot_id, floor_number)
);

CREATE TABLE parking_spots (
    spot_id      VARCHAR(64) PRIMARY KEY,
    floor_id     VARCHAR(64) NOT NULL REFERENCES parking_floors(floor_id),
    spot_code    VARCHAR(32) NOT NULL,
    spot_type    VARCHAR(16) NOT NULL CHECK (spot_type IN ('MOTORCYCLE', 'COMPACT', 'LARGE')),
    is_available BOOLEAN     NOT NULL DEFAULT TRUE,
    version      INT         NOT NULL DEFAULT 0,
    CONSTRAINT uq_floor_spot_code UNIQUE (floor_id, spot_code)
);

-- Speeds up allocation queries looking for free spots of a compatible type
CREATE INDEX idx_spots_availability
    ON parking_spots (floor_id, spot_type, is_available);

CREATE TABLE pricing_rules (
    lot_id       VARCHAR(64)    NOT NULL REFERENCES parking_lots(lot_id),
    vehicle_type VARCHAR(16)    NOT NULL CHECK (vehicle_type IN ('MOTORCYCLE', 'CAR', 'TRUCK')),
    hourly_rate  DECIMAL(10, 2) NOT NULL CHECK (hourly_rate >= 0),
    PRIMARY KEY (lot_id, vehicle_type)
);

CREATE TABLE parking_tickets (
    ticket_id     VARCHAR(32)    PRIMARY KEY,
    lot_id        VARCHAR(64)    NOT NULL REFERENCES parking_lots(lot_id),
    spot_id       VARCHAR(64)    NOT NULL REFERENCES parking_spots(spot_id),
    license_plate VARCHAR(32)    NOT NULL,
    vehicle_type  VARCHAR(16)    NOT NULL CHECK (vehicle_type IN ('MOTORCYCLE', 'CAR', 'TRUCK')),
    entry_time    TIMESTAMP      NOT NULL,
    exit_time     TIMESTAMP,
    fee_paid      DECIMAL(10, 2),
    status        VARCHAR(16)    NOT NULL CHECK (status IN ('ACTIVE', 'COMPLETED'))
);

CREATE INDEX idx_tickets_status_plate
    ON parking_tickets (license_plate, status);

-- PostgreSQL partial unique index example to prevent duplicate active entries per plate:
-- CREATE UNIQUE INDEX uq_active_plate ON parking_tickets (license_plate) WHERE status = 'ACTIVE';

CREATE TABLE payment_transactions (
    receipt_id      VARCHAR(32)    PRIMARY KEY,
    ticket_id       VARCHAR(32)    NOT NULL REFERENCES parking_tickets(ticket_id),
    idempotency_key VARCHAR(128)   NOT NULL UNIQUE,
    amount          DECIMAL(10, 2) NOT NULL CHECK (amount >= 0),
    payment_method  VARCHAR(16)    NOT NULL CHECK (payment_method IN ('CASH', 'CARD', 'UPI')),
    status          VARCHAR(16)    NOT NULL CHECK (status IN ('SUCCESS', 'FAILED')),
    processed_at    TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP
);
