# Parking Lot Management System — High-Level Design (HLD)

This document presents a student-friendly **High-Level Design (HLD)** for scaling the existing single-node Java 17 [Low-Level Design (LLD)](../../README.md) into a production-ready, multi-gate **Parking Lot Management System**.

While the LLD models in-memory objects (`ParkingLot`, `ParkingFloor`, `ParkingSpot`, `ParkingTicket`, `ParkingManager`) for a single JVM process, this HLD explains how the system operates across **physical entry/exit gates, backend services, caches, databases, and external payment gateways**.

---

## 1. Requirements and Scope

### Functional Requirements
1. **Multi-Facility & Multi-Floor Management**: Support one or more parking facilities, each with multiple floors and typed spots (`MOTORCYCLE`, `COMPACT`, `LARGE`).
2. **Vehicle Entry & Spot Assignment**: Accept incoming vehicles (`MOTORCYCLE`, `CAR`, `TRUCK`), enforce compatibility rules, assign an available spot using a configurable strategy (`Best-Fit` or `Nearest`), and issue a unique ticket (`TKT-XXXX`).
3. **Duplicate Entry & Capacity Protection**: Reject vehicles whose license plate already has an `ACTIVE` ticket, and return a clear `Lot Full` response when no compatible spot exists.
4. **Live Display Boards**: Show available spot counts per floor and per spot type at entrance boards and in an admin dashboard.
5. **Vehicle Exit, Fee Calculation & Payment**: Compute parking charges from entry/exit timestamps and configurable hourly rates, process payment (`CASH`, `CARD`, `UPI`), and release the spot **only after payment succeeds**.
6. **Receipt & Audit History**: Issue a `PaymentReceipt` and retain completed ticket/payment records for auditing and reconciliation.

### Non-Functional Requirements
- **High Availability**: Entry and exit gates must remain responsive (target `99.9%` uptime) because gate downtime causes physical traffic queues.
- **Strong Consistency on Spot Allocation**: Two vehicles entering different gates at the exact same millisecond must **never** be assigned the same `ParkingSpot`.
- **Low Latency**: Gate entry/exit API calls should complete in `< 200 ms` (excluding external payment gateway round-trips).
- **Idempotency & Fault Tolerance**: Network retries at exit gates must not double-charge a customer or double-release a spot.
- **Extensibility**: New pricing policies, spot types (e.g., EV charging), or payment providers can be added without redesigning core workflows.
- **Observability & Security**: Structured logs, gate metrics, encrypted transport (TLS), and authenticated gate/admin APIs.

### Scope & Scale Assumptions (Example Single Commercial Facility / Regional Chain)
- **Scale**: 1–50 parking facilities, up to 10 floors per facility, 500–2,000 spots per facility, 2–8 entry/exit gates per facility.
- **Traffic**: ~10,000–50,000 daily parking sessions across facilities (~5–25 requests/sec peak at rush hour).
- **Out of Scope (for this design)**: License-plate OCR hardware drivers, dynamic surge pricing ML models, and monthly pass billing.

---

## 2. Main System Components and Responsibilities

| Component | HLD Responsibility | Corresponding LLD Class(es) |
|---|---|---|
| **Entry / Exit Gate Terminals & Admin UI** | Thin clients at physical barriers (ticket dispenser/scanner, boom barrier controller) and operator dashboards. | `Main` (console client) |
| **API Gateway** | TLS termination, authentication/API-key checks for gate terminals, rate limiting, and request routing. | *(New infrastructure layer)* |
| **Parking Orchestration Service** | Coordinates end-to-end entry, fee preview, exit settlement, and in-flight exit guards. | `ParkingManager` |
| **Spot Allocation & Availability Engine** | Selects compatible spots (`Best-Fit` or `Nearest`), enforces mutual exclusion on spot assignment, and tracks per-floor counts. | `ParkingLot`, `ParkingFloor`, `ParkingSpot`, `ParkingAllocationStrategy` |
| **Pricing / Fee Service** | Loads per-vehicle hourly rates (`MOTORCYCLE`: ₹20, `CAR`: ₹40, `TRUCK`: ₹80) and calculates duration-based fees with ceiling rounding. | `PricingConfig`, `HourlyParkingFeeCalculator` |
| **Payment Service & Gateway Adapters** | Integrates with `UPI`, `CARD`, and `CASH` terminals using idempotency keys; returns `SUCCESS` or `FAILED`. | `PaymentService`, `SimulatedPaymentService`, `PaymentResult` |
| **Display Board / Event Publisher** | Consumes spot-occupied and spot-released events asynchronously to refresh floor LED boards and occupancy dashboards. | `FloorOccupancy` |
| **Primary Relational DB (PostgreSQL)** | Durable source of truth for lots, floors, spots, active/completed tickets, and payment transactions. | In-memory maps in `ParkingLot` |
| **Cache & Lock Store (Redis)** | Caches per-floor available counts for fast display reads and coordinates short-lived distributed locks / idempotency keys. | `EnumMap` cache + `ReentrantLock` in `ParkingLot` |

---

## 3. High-Level Architecture Diagram

```mermaid
flowchart TB
    subgraph Clients["Clients & Gate Hardware"]
        EG["Entry Gate Terminal\n(Ticket Printer + Barrier)"]
        XG["Exit Gate Terminal\n(Scanner + POS + Barrier)"]
        AD["Admin / Operator Portal"]
        DB["Floor LED Display Boards"]
    end

    GW["API Gateway\n(Auth, TLS, Rate Limiting)"]

    subgraph Core["Parking Backend Services"]
        PM["Parking Orchestration Service\n(ParkingManager)"]
        AL["Spot Allocation Engine\n(Best-Fit / Nearest)"]
        FE["Fee Calculator Service\n(PricingConfig + Rules)"]
        PS["Payment Service\n(Idempotent Settlement)"]
    end

    subgraph Data["Data & Messaging Layer"]
        RD[("Redis Cache\n(Availability Counts & Locks)")]
        PG[("PostgreSQL Primary\n(Spots, Tickets, Payments)")]
        PGR[("PostgreSQL Read Replica\n(Reporting & Analytics)")]
        MQ[["Event Bus / Queue\n(Spot & Payment Events)"]]
    end

    PGW["External Payment Gateways\n(Card / UPI / Cash POS)"]

    EG --> GW
    XG --> GW
    AD --> GW

    GW --> PM
    PM --> AL
    PM --> FE
    PM --> PS

    AL <--> RD
    AL <--> PG
    FE --> PG
    PS <--> RD
    PS <--> PG
    PS --> PGW

    PM --> MQ
    MQ --> DB
    MQ --> PGR
    AD --> PGR
```

---

## 4. Core Request Flows

### 4.1 Vehicle Entry & Spot Assignment

1. A vehicle arrives at an Entry Gate; the operator or automated kiosk selects/reads `vehicleType` and `licensePlate`.
2. `Entry Gate` calls `POST /api/v1/lots/{lotId}/entries`.
3. `Parking Orchestration Service` validates the request and checks that the normalized `licensePlate` does not already have an `ACTIVE` ticket.
4. `Spot Allocation Engine` runs inside a database transaction (or distributed lock on `{lotId, spotType}`) to find the first compatible free spot (`MOTORCYCLE -> COMPACT -> LARGE` for Best-Fit, or nearest floor order).
   - If **no compatible spot** is free, return `409 Conflict` (`PARKING_LOT_FULL`) and keep the barrier closed.
5. The selected spot is marked `OCCUPIED` (`is_available = false`), a new `ACTIVE` row is inserted into `parking_tickets` (`TKT-XXXX`, `entry_time = NOW()`), and the transaction commits.
6. Redis floor availability counts are updated and a `SpotOccupiedEvent` is published to refresh the floor display board.
7. The gate receives the ticket payload and opens the entry barrier.

```mermaid
sequenceDiagram
    autonumber
    actor Driver
    participant Gate as Entry Gate Terminal
    participant API as Parking Service
    participant DB as PostgreSQL + Redis
    participant Board as Display Board

    Driver->>Gate: Arrives (CAR, TN09AB1234)
    Gate->>API: POST /api/v1/lots/{lotId}/entries
    API->>DB: Check active ticket for plate
    alt Duplicate active plate
        DB-->>API: Active ticket found
        API-->>Gate: 409 DuplicateVehicleException
    else Not currently parked
        API->>DB: BEGIN TX + SELECT compatible free spot FOR UPDATE SKIP LOCKED
        alt No compatible spot free
            DB-->>API: 0 rows
            API-->>Gate: 409 ParkingLotFullException
        else Spot F1-C1 allocated
            API->>DB: Mark F1-C1 occupied + INSERT ticket (ACTIVE) + COMMIT
            API-->>Board: Publish SpotOccupiedEvent (async)
            API-->>Gate: 201 Created (TKT-0001, F1-C1, entryTime)
            Gate-->>Driver: Print ticket & open barrier
        end
    end
```

### 4.2 Vehicle Exit, Fee Calculation, Payment & Spot Release

1. At the Exit Gate, the ticket (`TKT-0001`) is scanned (`GET /api/v1/tickets/{ticketId}/fee`) to preview the current fee.
2. Driver chooses a payment method (`CASH`, `CARD`, or `UPI`) and the gate sends `POST /api/v1/tickets/{ticketId}/exit` with an `Idempotency-Key`.
3. `Parking Orchestration Service` checks the in-flight/idempotency guard so two concurrent requests for the same ticket cannot double-charge.
4. It verifies the ticket is `ACTIVE`, records `exitTime`, and calls `Fee Calculator Service`:
   - `billedHours = ceil((exitTime - entryTime) / 3600s)` (minimum `0` hours if `0s`).
   - `amount = billedHours * hourlyRate(vehicleType)`.
5. `Payment Service` calls the payment gateway:
   - If **payment fails** (`FAILED`): log the failed `payment_transactions` row, return `402 Payment Required` (`PaymentFailedException`), and **do not release the spot or complete the ticket** so the driver can retry.
   - If **payment succeeds** (`SUCCESS`): inside a single DB transaction, mark the ticket `COMPLETED` (`exit_time`, `fee_paid`), release the `ParkingSpot` (`is_available = true`), and insert the `SUCCESS` payment record.
6. A `SpotReleasedEvent` refreshes the display board, and the exit gate receives the `PaymentReceipt` (`RCPT-XXXX`) and opens the exit barrier.

```mermaid
sequenceDiagram
    autonumber
    actor Driver
    participant Gate as Exit Gate Terminal
    participant API as Parking Service
    participant Fee as Fee Calculator
    participant Pay as Payment Gateway
    participant DB as PostgreSQL

    Driver->>Gate: Scans ticket TKT-0001
    Gate->>API: POST /api/v1/tickets/TKT-0001/exit (UPI, Idempotency-Key)
    API->>DB: Fetch ACTIVE ticket & acquire exit guard
    API->>Fee: calculateFee(entryTime, exitTime, CAR)
    Fee-->>API: billedHours=2, amount=Rs. 80.00
    API->>Pay: Charge Rs. 80.00 via UPI
    alt Payment FAILED
        Pay-->>API: FAILED
        API->>DB: Record FAILED transaction (spot stays OCCUPIED)
        API-->>Gate: 402 PaymentFailedException (retry allowed)
    else Payment SUCCESS
        Pay-->>API: SUCCESS (txnId)
        API->>DB: BEGIN TX -> Mark ticket COMPLETED + Release spot + Insert payment + COMMIT
        API-->>Gate: 200 OK (PaymentReceipt RCPT-0001)
        Gate-->>Driver: Print receipt & open barrier
    end
```

---

## 5. Data Model and Database Design

The relational schema (full DDL in [`schema.sql`](schema.sql)) maps directly to the LLD domain model:

```mermaid
erDiagram
    PARKING_LOTS ||--o{ PARKING_FLOORS : has
    PARKING_LOTS ||--o{ PRICING_RULES : configures
    PARKING_FLOORS ||--o{ PARKING_SPOTS : contains
    PARKING_SPOTS ||--o{ PARKING_TICKETS : hosts
    PARKING_TICKETS ||--o{ PAYMENT_TRANSACTIONS : settles

    PARKING_LOTS {
        varchar lot_id PK
        varchar name
        varchar allocation_strategy
        timestamp created_at
    }

    PARKING_FLOORS {
        varchar floor_id PK
        varchar lot_id FK
        int floor_number
    }

    PARKING_SPOTS {
        varchar spot_id PK
        varchar floor_id FK
        varchar spot_code
        varchar spot_type
        boolean is_available
        int version
    }

    PRICING_RULES {
        varchar lot_id FK
        varchar vehicle_type
        decimal hourly_rate
    }

    PARKING_TICKETS {
        varchar ticket_id PK
        varchar spot_id FK
        varchar license_plate
        varchar vehicle_type
        timestamp entry_time
        timestamp exit_time
        decimal fee_paid
        varchar status
    }

    PAYMENT_TRANSACTIONS {
        varchar receipt_id PK
        varchar ticket_id FK
        varchar idempotency_key UK
        decimal amount
        varchar payment_method
        varchar status
        timestamp processed_at
    }
```

### Key Indexing & Integrity Rules
- **Prevent duplicate active parking**: A unique partial index on `parking_tickets(license_plate) WHERE status = 'ACTIVE'` guarantees a vehicle cannot hold two active tickets simultaneously.
- **Fast compatible spot lookup**: Composite index on `parking_spots(floor_id, spot_type, is_available)` lets the allocation query find free spots without scanning occupied spots.
- **Payment idempotency**: Unique constraint on `payment_transactions(idempotency_key)` prevents double-charging when a gate terminal retries after a timeout.

---

## 6. Key APIs and Component Interfaces

### External REST Endpoints (Gate & Admin APIs)

| Endpoint | Method | Purpose | Success / Key Error Codes |
|---|---|---|---|
| `/api/v1/lots/{lotId}/entries` | `POST` | Admit vehicle, allocate spot, issue ticket | `201 Created`, `400 InvalidVehicle`, `409 LotFull / DuplicateVehicle` |
| `/api/v1/tickets/{ticketId}/fee` | `GET` | Preview current duration and fee before payment | `200 OK`, `404 InvalidTicket` |
| `/api/v1/tickets/{ticketId}/exit` | `POST` | Process payment, release spot, return receipt | `200 OK`, `402 PaymentFailed`, `404 InvalidTicket`, `409 ExitInProgress` |
| `/api/v1/lots/{lotId}/availability` | `GET` | Free spot counts by floor and `SpotType` | `200 OK` |
| `/api/v1/lots/{lotId}/occupancy` | `GET` | Facility capacity summary and active tickets | `200 OK` |

#### Sample Entry Request & Response
```json
// POST /api/v1/lots/central-plaza/entries
{
  "vehicleType": "CAR",
  "licensePlate": "TN09AB1234"
}

// 201 Created
{
  "ticketId": "TKT-0001",
  "licensePlate": "TN09AB1234",
  "vehicleType": "CAR",
  "spotId": "F1-C1",
  "floorNumber": 1,
  "spotType": "COMPACT",
  "status": "ACTIVE",
  "entryTime": "2026-12-04T09:00:00Z"
}
```

#### Sample Exit Request & Response
```json
// POST /api/v1/tickets/TKT-0001/exit
// Header: Idempotency-Key: exit-TKT-0001-attempt-1
{
  "paymentMethod": "UPI"
}

// 200 OK
{
  "receiptId": "RCPT-0001",
  "ticketId": "TKT-0001",
  "spotId": "F1-C1",
  "billedHours": 2,
  "amountPaid": 80.00,
  "paymentMethod": "UPI",
  "paymentStatus": "SUCCESS",
  "paymentTime": "2026-12-04T10:35:00Z"
}
```

### Internal Java Service Interfaces (Preserved from LLD)
- `ParkingAllocationStrategy`: `Optional<ParkingSpot> allocateSpot(List<ParkingFloor> floors, Vehicle vehicle)`
- `ParkingFeeCalculator`: `BigDecimal calculateFee(ParkingTicket ticket, Instant exitTime)` & `long calculateBilledHours(Instant entryTime, Instant exitTime)`
- `PaymentService`: `PaymentResult processPayment(ParkingTicket ticket, BigDecimal amount, PaymentMethod paymentMethod)`
- `ParkingManager`: Application facade exposing `enterVehicle`, `calculateCurrentFee`, `exitVehicle`, `getOccupancyByFloor`, and `getActiveTickets`.

---

## 7. Important Design Choices and Assumptions

1. **Row-Level Locking vs. Single-JVM `ReentrantLock`**:
   - The existing Java LLD uses a fair `ReentrantLock(true)` inside `ParkingLot` (suitable for a single application instance with multiple gate threads, demonstrated in [`HldMultiGateDemo.java`](../../src/main/java/com/parkinglot/HldMultiGateDemo.java)).
   - When deployed across multiple stateless backend instances behind a load balancer, the HLD replaces the in-memory lock with a database transaction (`SELECT ... FOR UPDATE SKIP LOCKED`) or optimistic locking (`version` column) so concurrent gates never collide or double-allocate a spot.
2. **Release Spot Only After Confirmed Payment**:
   - Even if an external payment gateway is slow or fails, the ticket stays `ACTIVE` and the spot stays `OCCUPIED`. This guarantees revenue integrity and lets the exit operator retry payment cleanly.
3. **Database as Source of Truth, Redis for Fast Reads**:
   - Floor display boards and availability dashboards read from Redis (updated asynchronously via events and periodically reconciled against PostgreSQL), keeping gate writes fast without sacrificing durability.
4. **Simple, Transparent Pricing Assumption**:
   - Hourly rates are externalized per facility/vehicle type (`MOTORCYCLE`: ₹20/hr, `CAR`: ₹40/hr, `TRUCK`: ₹80/hr), and partial hours are rounded up (`(seconds + 3599) / 3600`). Zero-second durations bill `0` hours (`₹0.00`).
5. **No Over-Engineering for Current Scale**:
   - For 1–50 facilities, a modular monolith (matching the clean package separation in `com.parkinglot`) backed by one PostgreSQL primary + read replica handles peak load comfortably; services can be split out independently later if payment or analytics traffic grows separately.
