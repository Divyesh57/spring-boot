# Design Decisions — Parking Lot Management System

## 1. Core Class Responsibilities

| Component | Responsibility |
|---|---|
| `Vehicle` (`Motorcycle`, `Car`, `Truck`) | Models the domain hierarchy for incoming vehicles, enforces license plate normalization/validation, and supports polymorphic category behavior. |
| `VehicleFactory` | Centralizes instantiation of `Vehicle` subclasses from a `VehicleType` and license plate so callers do not couple directly to concrete subclasses. |
| `ParkingSpot` | Encapsulates a single physical parking space (`spotId`, `floorNumber`, `spotType`, `parkedVehicle`) and enforces invariants (cannot double-assign, cannot park incompatible vehicles). |
| `ParkingFloor` | Owns the spots on a single floor and maintains `O(1)` availability indices (`EnumMap<SpotType, LinkedHashSet<ParkingSpot>>` and `LinkedHashSet<ParkingSpot>`) alongside floor-level occupancy summaries (`FloorOccupancy`). |
| `ParkingLot` | Owns the facility's floors (`TreeMap<Integer, ParkingFloor>`), active and completed ticket registries, spot allocation coordination, and thread safety via `ReentrantLock`. |
| `ParkingTicket` | Captures entry/exit metadata and enforces valid lifecycle state transitions (`ACTIVE -> COMPLETED`). |
| `PricingConfig` | Externalizes hourly rates per `VehicleType` from `src/main/resources/pricing.properties` (or an injected map for custom/test scenarios). |
| `HourlyParkingFeeCalculator` | Implements `ParkingFeeCalculator` using `java.time.Duration`, rounding partial hours up to the next full hour and rejecting invalid timestamps. |
| `SimulatedPaymentService` | Implements `PaymentService` to decouple workflow orchestration from payment gateway details while supporting failure simulation for testing. |
| `ParkingManager` | Application service / facade that orchestrates the end-to-end entry and exit workflows, preventing concurrent duplicate exits on the same ticket ID and ensuring spots are only released after payment succeeds. |
| `Main` | Thin console UI layer with zero business logic, delegating all domain operations to `ParkingManager`. |

---

## 2. Why Interfaces Are Used

- **`ParkingAllocationStrategy`**: Decouples spot selection policy from `ParkingLot`. New strategies (e.g., VIP/EV priority, load-balanced across floors, or distance-to-elevator scoring) can be added without modifying `ParkingLot`.
- **`ParkingFeeCalculator`**: Decouples billing rules from `ParkingManager`. Alternative calculators (e.g., flat-rate daily pass, peak-hour surge pricing, or weekend discounts) can be swapped in via constructor injection.
- **`PaymentService`**: Decouples payment settlement from exit workflow orchestration. A future production deployment can plug in Stripe/Razorpay/POS hardware adapters without changing `ParkingManager` or `ParkingLot`.

---

## 3. Design Patterns Evaluation

### Implemented Patterns
1. **Strategy Pattern**
   - `ParkingAllocationStrategy` (`NearestAvailableSpotStrategy`, `BestFitSpotStrategy`) enables runtime switching of how spots are selected.
   - `ParkingFeeCalculator` (`HourlyParkingFeeCalculator`) enables interchangeable fee computation rules.
2. **Factory Pattern**
   - `VehicleFactory.createVehicle(VehicleType, String)` encapsulates concrete `Vehicle` subclass creation, keeping UI and service layers clean and open to new vehicle types.

### Evaluated and Intentionally Avoided: Singleton Pattern
- A naive LLD tutorial often makes `ParkingLot` a `Singleton`. We **deliberately avoided Singleton** here for three reasons:
  1. **Testability**: Global static state leaks across unit tests and prevents parallel/isolated test execution.
  2. **Multi-facility support**: Constructor injection allows running multiple independent `ParkingLot` instances in the same JVM.
  3. **Dependency Inversion**: Injecting `ParkingLot`, `ParkingFeeCalculator`, `PaymentService`, and `Clock` into `ParkingManager` makes dependencies explicit and replaceable.

---

## 4. SOLID Principles Applied

- **Single Responsibility Principle (SRP)**: `Main` handles console I/O; `ParkingManager` orchestrates workflows; `ParkingLot` manages facility state & locking; `ParkingFloor` indexes spots; `HourlyParkingFeeCalculator` computes fees; `PricingConfig` manages rate configuration.
- **Open/Closed Principle (OCP)**: Adding a new allocation strategy or pricing calculator only requires implementing `ParkingAllocationStrategy` or `ParkingFeeCalculator` without editing existing workflow code.
- **Liskov Substitution Principle (LSP)**: `Motorcycle`, `Car`, and `Truck` are fully substitutable wherever `Vehicle` is expected; `NearestAvailableSpotStrategy` and `BestFitSpotStrategy` are seamlessly interchangeable behind `ParkingAllocationStrategy`.
- **Interface Segregation Principle (ISP)**: Interfaces are small and focused (`ParkingAllocationStrategy` has 2 methods; `ParkingFeeCalculator` has 2 methods; `PaymentService` has 1 method). Clients are never forced to depend on unused methods.
- **Dependency Inversion Principle (DIP)**: High-level `ParkingManager` depends on abstractions (`ParkingFeeCalculator`, `PaymentService`, `Clock`), and `ParkingLot` depends on `ParkingAllocationStrategy`, rather than concrete implementations.

---

## 5. Parking Allocation Logic & Time Complexity

### Compatibility Rules
| Vehicle Type | Compatible Spot Types |
|---|---|
| `MOTORCYCLE` | `MOTORCYCLE`, `COMPACT`, `LARGE` |
| `CAR` | `COMPACT`, `LARGE` |
| `TRUCK` | `LARGE` |

### Data Structures & Complexity
Each `ParkingFloor` maintains:
- `EnumMap<SpotType, LinkedHashSet<ParkingSpot>> availableSpotsByType`
- `LinkedHashSet<ParkingSpot> availableSpotsInOrder`

`ParkingLot` maintains:
- `TreeMap<Integer, ParkingFloor> floors` (sorted by floor number)
- `HashMap<String, ParkingTicket> activeTicketsById`
- `HashMap<String, ParkingTicket> activeTicketsByPlate`
- `HashMap<String, ParkingTicket> completedTicketsById`

| Operation | Time Complexity | Notes |
|---|---|---|
| Duplicate vehicle check (`activeTicketsByPlate`) | `O(1)` | Hash lookup on normalized license plate |
| `BestFitSpotStrategy.allocateSpot` | `O(k * F)` -> `O(F)` | `k <= 3` compatible spot types; `O(1)` `LinkedHashSet` head lookup per floor |
| `NearestAvailableSpotStrategy.allocateSpot` | `O(A)` worst-case, `O(1)` typical | Scans only currently available spots in proximity order |
| Spot assignment & availability index update | `O(1)` | `LinkedHashSet.remove` + `HashMap.put` |
| Active ticket lookup (`getActiveTicket`) | `O(1)` | Hash lookup by ticket ID |
| Spot release on exit (`completeExit`) | `O(1)` | Direct spot reference on ticket + `LinkedHashSet.add` |
| Occupancy summary across all floors | `O(F)` | Reads pre-tracked counts per spot type on each floor |

*(Where `F` is the number of floors and `A` is the number of available spots.)*

---

## 6. Fee Calculation & Timestamp Handling

- Hourly rates are externalized in `src/main/resources/pricing.properties` (`MOTORCYCLE=20.00`, `CAR=40.00`, `TRUCK=80.00`) and loaded via `PricingConfig.fromDefaultResource()`.
- Uses `java.time.Instant` and `java.time.Duration` with an injectable `java.time.Clock` for deterministic unit testing.
- Validates that neither `entryTime` nor `exitTime` is `null` and `exitTime` is not before `entryTime` (otherwise throws `InvalidTimestampException`).
- Partial hours are rounded up via integer ceiling division `(seconds + 3599) / 3600`:
  - `0 seconds` -> `0 hours` (`Rs. 0.00`, non-negative)
  - `1 second .. 60 minutes` -> `1 hour`
  - `61 minutes` -> `2 hours`

---

## 7. Thread Safety & Error Handling

- `ParkingLot` protects all structural mutations, spot allocations, duplicate checks, and ticket state transitions with a fair `ReentrantLock(true)`. Two concurrent arrivals can never receive the same `ParkingSpot`.
- `ParkingManager` additionally guards exits per ticket ID using `ConcurrentHashMap.newKeySet()` (`inFlightExits`) so two concurrent exit calls for the same ticket cannot trigger duplicate payments.
- If `PaymentService.processPayment(...)` returns `FAILED`, `ParkingManager` throws `PaymentFailedException` **before** calling `ParkingLot.completeExit(...)`, leaving the spot occupied and the ticket `ACTIVE` for retry.

---

## 8. Future Extensions

1. **Dynamic Pricing Rules**: Add `PeakHourFeeCalculator` or `WeekendFeeCalculator` implementing `ParkingFeeCalculator`.
2. **Reserved / EV Charging Spots**: Extend `SpotType` (e.g., `EV_COMPACT`) and `VehicleType` (e.g., `ELECTRIC_CAR`) while keeping strategy interfaces unchanged.
3. **Multi-Gate Entry/Exit Simulation**: Multiple `EntranceGate` / `ExitGate` threads sharing a single `ParkingManager` instance (already supported by the lock design).
4. **Persistence Layer**: Introduce a `TicketRepository` interface backed by JDBC/PostgreSQL without touching core domain logic.
