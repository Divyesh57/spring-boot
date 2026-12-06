# Parking Lot Management System (LLD)

A clean, object-oriented, thread-safe **Low-Level Design (LLD)** implementation of a multi-floor **Parking Lot Management System** written in **Java 17** using **Maven** and **JUnit 5**.

---

## Project Overview

This project models and implements a console-driven parking facility system capable of managing multiple floors, categorized parking spots, vehicle entry/exit workflows, ticket lifecycle validation, configurable hourly fee calculation, simulated payment processing, and real-time availability/occupancy reporting.

---

## Problem Statement

Design a maintainable and extensible Parking Lot Management System that:
- Matches incoming vehicles (`MOTORCYCLE`, `CAR`, `TRUCK`) to compatible parking spots (`MOTORCYCLE`, `COMPACT`, `LARGE`).
- Prevents double-allocation of spots, duplicate vehicle entries, invalid exits, and duplicate payments.
- Calculates parking charges accurately using `java.time` and externalized pricing rules.
- Supports interchangeable spot allocation strategies without modifying core workflow logic.

---

## Functional Requirements

1. Multi-floor parking lot initialization and dynamic floor/spot registration.
2. Support for multiple vehicle types (`Motorcycle`, `Car`, `Truck`).
3. Support for multiple spot types (`Motorcycle`, `Compact`, `Large`) with compatibility enforcement.
4. Vehicle entry with automated spot allocation and unique ticket issuance (`TKT-XXXX`).
5. Vehicle exit with ticket validation, duration-based fee calculation, and payment settlement.
6. Payment abstraction (`PaymentService`) supporting `CASH`, `CARD`, and `UPI`, plus failure handling.
7. Real-time display of available spots per floor and per spot type.
8. Real-time display of overall occupancy and active parked vehicles.
9. Graceful handling of full parking lots, duplicate vehicle entries, invalid tickets, and failed payments.
10. Safe spot release only after successful payment, preventing duplicate ticket exits.

---

## Non-Functional Requirements

- **Maintainability & Separation of Concerns**: Console I/O (`Main`) is strictly separated from workflow coordination (`ParkingManager`), domain models (`ParkingLot`, `ParkingFloor`, `ParkingSpot`), and pricing/allocation strategies.
- **Extensibility**: New allocation policies, fee calculators, payment gateways, or vehicle categories can be introduced via interfaces without rewriting core classes.
- **Thread Safety**: Concurrent entry and exit operations are protected by a fair `ReentrantLock(true)` in `ParkingLot` and per-ticket in-flight exit guards in `ParkingManager`.
- **Testability**: Time-dependent logic uses an injectable `java.time.Clock`, and dependencies are passed via constructors (no static global state).
- **Clear Error Handling**: Domain-specific runtime exceptions (`ParkingLotFullException`, `DuplicateVehicleException`, `InvalidTicketException`, `PaymentFailedException`, etc.).

---

## Technologies Used

- **Java 17** (`java.time`, `records`, `switch` expressions, `java.util.concurrent.locks`)
- **Apache Maven** (with included Maven Wrapper `mvnw` / `mvnw.cmd`)
- **JUnit 5** (`junit-jupiter` 5.11.4)

---

## Class Descriptions

- **`Vehicle` (`Motorcycle`, `Car`, `Truck`)**: Abstract base class and concrete subclasses encapsulating normalized license plates and polymorphic vehicle labels.
- **`VehicleFactory`**: Factory class that creates concrete `Vehicle` instances from `VehicleType` and license plate input.
- **`ParkingSpot`**: Represents a physical parking space, enforcing occupancy and vehicle-spot compatibility invariants.
- **`ParkingFloor`**: Manages all spots on a floor and tracks available spots by `SpotType` using `EnumMap<SpotType, LinkedHashSet<ParkingSpot>>` for `O(1)` lookup and updates.
- **`ParkingLot`**: Manages ordered floors (`TreeMap<Integer, ParkingFloor>`), active/completed ticket registries, allocation strategy, and thread-safe operations.
- **`ParkingTicket`**: Tracks entry/exit timestamps, assigned spot, fee paid, and enforces `ACTIVE -> COMPLETED` transitions.
- **`PaymentReceipt`**: Immutable record summarizing completed exit and payment details.
- **`FloorOccupancy`**: Immutable snapshot of per-floor total, occupied, and available spot counts.
- **`PricingConfig`**: Loads configurable hourly rates from `src/main/resources/pricing.properties` (or a custom map).
- **`ParkingAllocationStrategy`**: Interface implemented by `NearestAvailableSpotStrategy` and `BestFitSpotStrategy`.
- **`ParkingFeeCalculator`**: Interface implemented by `HourlyParkingFeeCalculator`.
- **`PaymentService`**: Interface implemented by `SimulatedPaymentService`.
- **`ParkingManager`**: Facade/service coordinating entry, fee preview, payment processing, exit completion, and reporting.
- **`Main`**: Console application entry point handling interactive menus and input validation.

For the full UML diagram, architectural rationale, and High-Level Design (HLD), see:
- [Class Diagram](docs/class-diagram.md)
- [Design Decisions](docs/design-decisions.md)
- [High-Level Design (HLD)](docs/hld/README.md)
- [HLD Relational Database Schema](docs/hld/schema.sql)

---

## High-Level Design (HLD)

A dedicated **High-Level Design (HLD)** extending this LLD into a multi-gate distributed architecture lives in [`docs/hld/README.md`](docs/hld/README.md) alongside the SQL schema in [`docs/hld/schema.sql`](docs/hld/schema.sql). It covers:
- Functional & non-functional requirements and capacity/scale assumptions
- System components (API Gateway, Parking Orchestration, Spot Allocation, Fee Calculator, Payment Service, Display Boards, Redis, PostgreSQL)
- Architecture diagram (`mermaid`), entry/exit sequence flows, ER diagram, and REST API contracts
- Concurrency, payment idempotency, caching, and design trade-offs

You can also run the non-interactive multi-gate HLD flow demo ([`HldMultiGateDemo.java`](src/main/java/com/parkinglot/HldMultiGateDemo.java)) after compiling:
```bash
java -cp target/classes com.parkinglot.HldMultiGateDemo
```

---

## Design Patterns Used

1. **Strategy Pattern**:
   - `ParkingAllocationStrategy` allows switching between `NearestAvailableSpotStrategy` and `BestFitSpotStrategy` at runtime.
   - `ParkingFeeCalculator` decouples fee rules (`HourlyParkingFeeCalculator`) from exit orchestration.
2. **Factory Pattern**:
   - `VehicleFactory` centralizes creation of `Motorcycle`, `Car`, and `Truck` objects.
3. **Singleton Pattern (Evaluated & Intentionally Avoided)**:
   - Making `ParkingLot` a Singleton was rejected because global static state harms unit test isolation and prevents managing multiple independent parking facilities. Explicit constructor-based dependency injection is used instead.

---

## SOLID Principles Applied

- **Single Responsibility Principle (SRP)**: Each class has one focused responsibility (`Main` = UI, `ParkingManager` = workflow orchestration, `ParkingLot` = facility state/locking, `ParkingFloor` = spot indexing, `HourlyParkingFeeCalculator` = fee math).
- **Open/Closed Principle (OCP)**: New allocation strategies or fee calculators can be added by implementing `ParkingAllocationStrategy` or `ParkingFeeCalculator` without modifying existing classes.
- **Liskov Substitution Principle (LSP)**: All `Vehicle` subclasses and `ParkingAllocationStrategy` implementations are cleanly substitutable without breaking invariants.
- **Interface Segregation Principle (ISP)**: Interfaces are minimal and purpose-built (`PaymentService`, `ParkingFeeCalculator`, `ParkingAllocationStrategy`).
- **Dependency Inversion Principle (DIP)**: `ParkingManager` and `ParkingLot` depend on abstractions (`ParkingFeeCalculator`, `PaymentService`, `ParkingAllocationStrategy`, `Clock`) rather than concrete implementations.

---

## Parking Allocation Logic

### Vehicle-to-Spot Compatibility
| Vehicle Type | Compatible Spot Types |
|---|---|
| `MOTORCYCLE` | `MOTORCYCLE`, `COMPACT`, `LARGE` |
| `CAR` | `COMPACT`, `LARGE` |
| `TRUCK` | `LARGE` |

### Allocation Strategies
- **`NearestAvailableSpotStrategy`**: Scans floors in ascending order and allocates the first compatible available spot registered on the earliest floor.
- **`BestFitSpotStrategy`**: Searches compatible spot types from smallest to largest (`MOTORCYCLE -> COMPACT -> LARGE`) across floors to preserve large spots for larger vehicles.

### Time Complexity
| Operation | Complexity | Mechanism |
|---|---|---|
| Duplicate vehicle check | `O(1)` | `HashMap<String, ParkingTicket>` keyed by normalized plate |
| Spot lookup (`BestFitSpotStrategy`) | `O(k * F)` = `O(F)` | `k <= 3` spot types; `O(1)` `LinkedHashSet` peek per floor |
| Spot lookup (`NearestAvailableSpotStrategy`) | `O(A)` worst-case, `O(1)` typical | Iterates only currently available spots in order |
| Spot assignment & release | `O(1)` | `LinkedHashSet.remove` / `add` + `HashMap` updates |
| Active ticket validation | `O(1)` | `HashMap<String, ParkingTicket>` lookup |

*(where `F` = number of floors, `A` = number of available spots)*

---

## Fee Calculation Rules

Rates are configured externally in [`src/main/resources/pricing.properties`](src/main/resources/pricing.properties):

| Vehicle Type | Hourly Rate |
|---|---|
| `MOTORCYCLE` | ₹20.00 / hour |
| `CAR` | ₹40.00 / hour |
| `TRUCK` | ₹80.00 / hour |

### Billing Rules
- Duration is computed using `java.time.Duration.between(entryTime, exitTime)`.
- Partial hours are rounded **up** to the next full hour via integer ceiling division: `(seconds + 3599) / 3600` (e.g., 15 minutes -> 1 hour; 61 minutes -> 2 hours; 0 seconds -> 0 hours / ₹0.00).
- Fees are guaranteed non-negative.
- Null timestamps or `exitTime` before `entryTime` throw `InvalidTimestampException`.

---

## Project Structure

```text
LLD-Parking-Lot-Design/
├── .mvn/
│   └── wrapper/
│       └── maven-wrapper.properties
├── docs/
│   ├── hld/
│   │   ├── README.md
│   │   └── schema.sql
│   ├── class-diagram.md
│   └── design-decisions.md
├── src/
│   ├── main/
│   │   ├── java/com/parkinglot/
│   │   │   ├── config/PricingConfig.java
│   │   │   ├── enums/
│   │   │   ├── exception/
│   │   │   ├── factory/VehicleFactory.java
│   │   │   ├── model/
│   │   │   ├── service/
│   │   │   ├── strategy/
│   │   │   ├── HldMultiGateDemo.java
│   │   │   └── Main.java
│   │   └── resources/
│   │       └── pricing.properties
│   └── test/
│       └── java/com/parkinglot/
│           ├── HldMultiGateFlowTest.java
│           ├── HourlyParkingFeeCalculatorTest.java
│           ├── MutableClock.java
│           ├── ParkingAllocationStrategyTest.java
│           ├── ParkingManagerWorkflowTest.java
│           └── ParkingSpotAndCompatibilityTest.java
├── .gitignore
├── mvnw
├── mvnw.cmd
├── pom.xml
└── README.md
```

---

## How to Compile and Run

### Prerequisites
- **Java 17** or newer
- **Maven 3.8+** (or use the included `./mvnw` / `mvnw.cmd` wrapper)

### Compile and Package
```bash
# Using Maven Wrapper (Windows)
.\mvnw.cmd clean package

# Using Maven Wrapper (Linux/macOS)
./mvnw clean package

# Or using system Maven
mvn clean package
```

### Run the Console Application
```bash
java -jar target/parking-lot-lld-1.0.0.jar
```

---

## Example Usage

1. Initialize the parking lot with a name, allocation strategy (`Best-Fit` or `Nearest`), number of floors, and spots per type.
2. Enter vehicles via option `3` (`Vehicle Entry`) to receive a ticket ID such as `TKT-0001`.
3. Inspect free spots via option `5` or detailed occupancy/active tickets via option `6`.
4. Exit a vehicle via option `4` using its ticket ID (`TKT-0001`), review the calculated fee, select a payment method (`CASH`, `CARD`, or `UPI`), and receive a `PaymentReceipt`.
5. Optionally test payment failure handling via option `8` (`Toggle Simulated Payment Failure`) or swap allocation strategies via option `7`.

---

## Sample Console Output

```text
=========================================
   PARKING LOT MANAGEMENT SYSTEM (LLD)   
=========================================

--- Initialize Parking Lot ---
Enter parking lot name [default: Central Plaza Parking]: Metro Parking Hub
Select Allocation Strategy:
  1. Nearest Available Spot
  2. Best-Fit Spot (preserves larger spots)
Choice [1-2]: 2
Enter initial number of floors to configure: 1
Configuring Floor 1:
  Number of MOTORCYCLE spots: 2
  Number of COMPACT spots: 2
  Number of LARGE spots: 1

Initialized 'Metro Parking Hub' with 1 floor(s) and 5 total spots.
Configured Hourly Rates:
  - MOTORCYCLE: Rs. 20.00/hr (partial hours rounded up)
  - CAR: Rs. 40.00/hr (partial hours rounded up)
  - TRUCK: Rs. 80.00/hr (partial hours rounded up)

Select an option: 3
Select Vehicle Type: 1. MOTORCYCLE  2. CAR  3. TRUCK
Choice [1-3]: 2
Enter vehicle license plate: TN09AB1234

--- PARKING TICKET ISSUED ---
Ticket ID    : TKT-0001
Vehicle      : Car[TN09AB1234]
Assigned Spot: F1-C1 (Floor 1, COMPACT)
Entry Time   : 2026-12-03 21:14:23
-----------------------------

Select an option: 5

--- PARKING AVAILABILITY ---
Floor 1 -> Total Free: 4/5 | MOTORCYCLE: 2 | COMPACT: 1 | LARGE: 1

Select an option: 6

--- PARKING LOT OCCUPANCY ---
Total Capacity  : 5
Occupied Spots  : 1
Available Spots : 4
  Floor 1: 1 occupied / 5 total

Active Tickets (1):
  TKT-0001 | Car[TN09AB1234] | Spot: F1-C1 (F1) | Entered: 2026-12-03 21:14:23

Select an option: 4
Enter parking ticket ID (e.g., TKT-0001): TKT-0001
Calculated Parking Fee: Rs. 40.00
Select Payment Method: 1. CASH  2. CARD  3. UPI
Choice [1-3]: 3

--- PAYMENT RECEIPT ---
Receipt ID    : RCPT-0001
Ticket ID     : TKT-0001
Vehicle       : CAR [TN09AB1234]
Released Spot : F1-C1 (Floor 1)
Entry Time    : 2026-12-03 21:14:23
Exit Time     : 2026-12-03 21:14:25
Billed Hours  : 1 hr(s)
Amount Paid   : Rs. 40.00 via UPI
Status        : SUCCESS
-----------------------
```

---

## Testing Instructions

Run the complete JUnit 5 test suite using Maven:

```bash
# Windows
.\mvnw.cmd clean test

# Linux / macOS
./mvnw clean test

# Or with system Maven
mvn clean test
```

The test suite covers:
- Vehicle-to-spot compatibility and rejection of incompatible vehicles
- Spot double-assignment prevention and vehicle validation
- Configurable hourly fee calculation, partial-hour ceiling rounding, zero duration, and invalid timestamps
- `NearestAvailableSpotStrategy` vs `BestFitSpotStrategy` and runtime strategy switching
- Complete entry/exit workflow, lot full handling, duplicate vehicle prevention, invalid ticket handling, payment failure rollback behavior, spot reuse after exit, duplicate exit prevention, and concurrent thread-safe entry stress testing

---

## Future Improvements

- Add dynamic/tiered pricing strategies (weekend rates, peak-hour surcharges, grace periods).
- Support EV charging spots and pre-reserved parking passes.
- Persist tickets and receipts via a repository abstraction backed by a relational database.
- Expose metrics for average occupancy and revenue reporting.
