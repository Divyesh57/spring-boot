# Parking Lot Management System — Class Diagram

The Mermaid diagram below models the implemented classes, interfaces, enums, relationships, and multiplicities in `com.parkinglot`.

```mermaid
classDiagram
    class VehicleType {
        <<enumeration>>
        MOTORCYCLE
        CAR
        TRUCK
    }

    class SpotType {
        <<enumeration>>
        MOTORCYCLE
        COMPACT
        LARGE
        +canAccommodate(VehicleType) boolean
        +compatibleSpotTypes(VehicleType) List~SpotType~
    }

    class TicketStatus {
        <<enumeration>>
        ACTIVE
        COMPLETED
    }

    class PaymentMethod {
        <<enumeration>>
        CASH
        CARD
        UPI
    }

    class PaymentStatus {
        <<enumeration>>
        SUCCESS
        FAILED
    }

    class Vehicle {
        <<abstract>>
        -String licensePlate
        -VehicleType vehicleType
        +getLicensePlate() String
        +getVehicleType() VehicleType
        +getCategoryDisplayName()* String
    }

    class Motorcycle {
        +getCategoryDisplayName() String
    }

    class Car {
        +getCategoryDisplayName() String
    }

    class Truck {
        +getCategoryDisplayName() String
    }

    class VehicleFactory {
        <<utility>>
        +createVehicle(VehicleType, String)$ Vehicle
    }

    class ParkingSpot {
        -String spotId
        -int floorNumber
        -SpotType spotType
        -Vehicle parkedVehicle
        +isAvailable() boolean
        +canFit(Vehicle) boolean
        +assignVehicle(Vehicle) void
        +releaseVehicle() Vehicle
    }

    class ParkingFloor {
        -int floorNumber
        -Map~String, ParkingSpot~ spotsById
        -LinkedHashSet~ParkingSpot~ availableSpotsInOrder
        -EnumMap~SpotType, LinkedHashSet~ParkingSpot~~ availableSpotsByType
        +addSpot(ParkingSpot) void
        +findFirstAvailableSpot(SpotType) Optional~ParkingSpot~
        +findNearestCompatibleSpot(VehicleType) Optional~ParkingSpot~
        +assignSpot(ParkingSpot, Vehicle) void
        +releaseSpot(ParkingSpot) Vehicle
        +getOccupancySummary() FloorOccupancy
    }

    class FloorOccupancy {
        -int floorNumber
        -Map~SpotType, Integer~ totalByType
        -Map~SpotType, Integer~ availableByType
    }

    class ParkingTicket {
        -String ticketId
        -Vehicle vehicle
        -ParkingSpot parkingSpot
        -Instant entryTime
        -Instant exitTime
        -BigDecimal feePaid
        -TicketStatus status
        +isActive() boolean
        +complete(Instant, BigDecimal) void
    }

    class PaymentReceipt {
        <<record>>
        +String receiptId
        +String ticketId
        +String licensePlate
        +VehicleType vehicleType
        +String spotId
        +int floorNumber
        +SpotType spotType
        +Instant entryTime
        +Instant exitTime
        +long billedHours
        +BigDecimal amountPaid
        +PaymentMethod paymentMethod
        +PaymentStatus paymentStatus
        +Instant paymentTime
    }

    class ParkingLot {
        -String name
        -TreeMap~Integer, ParkingFloor~ floors
        -Map~String, ParkingTicket~ activeTicketsById
        -Map~String, ParkingTicket~ activeTicketsByPlate
        -Map~String, ParkingTicket~ completedTicketsById
        -ReentrantLock lock
        -ParkingAllocationStrategy allocationStrategy
        +addFloor(ParkingFloor) void
        +addSpotToFloor(int, ParkingSpot) void
        +setAllocationStrategy(ParkingAllocationStrategy) void
        +parkVehicle(Vehicle, Instant) ParkingTicket
        +getActiveTicket(String) ParkingTicket
        +completeExit(String, Instant, BigDecimal) ParkingTicket
        +getOccupancyByFloor() List~FloorOccupancy~
    }

    class ParkingAllocationStrategy {
        <<interface>>
        +allocateSpot(List~ParkingFloor~, Vehicle) Optional~ParkingSpot~
        +getStrategyName() String
    }

    class NearestAvailableSpotStrategy {
        +allocateSpot(List~ParkingFloor~, Vehicle) Optional~ParkingSpot~
        +getStrategyName() String
    }

    class BestFitSpotStrategy {
        +allocateSpot(List~ParkingFloor~, Vehicle) Optional~ParkingSpot~
        +getStrategyName() String
    }

    class PricingConfig {
        -Map~VehicleType, BigDecimal~ hourlyRates
        +fromDefaultResource()$ PricingConfig
        +getHourlyRate(VehicleType) BigDecimal
    }

    class ParkingFeeCalculator {
        <<interface>>
        +calculateFee(ParkingTicket, Instant) BigDecimal
        +calculateBilledHours(Instant, Instant) long
    }

    class HourlyParkingFeeCalculator {
        -PricingConfig pricingConfig
        +calculateFee(ParkingTicket, Instant) BigDecimal
        +calculateBilledHours(Instant, Instant) long
    }

    class PaymentResult {
        <<record>>
        +PaymentStatus status
        +String transactionId
        +Instant processedAt
        +String message
        +isSuccess() boolean
    }

    class PaymentService {
        <<interface>>
        +processPayment(ParkingTicket, BigDecimal, PaymentMethod) PaymentResult
    }

    class SimulatedPaymentService {
        -Clock clock
        -boolean simulateFailure
        +setSimulateFailure(boolean) void
        +processPayment(ParkingTicket, BigDecimal, PaymentMethod) PaymentResult
    }

    class ParkingManager {
        -ParkingLot parkingLot
        -ParkingFeeCalculator feeCalculator
        -PaymentService paymentService
        -Clock clock
        -Set~String~ inFlightExits
        +enterVehicle(VehicleType, String) ParkingTicket
        +exitVehicle(String, PaymentMethod) PaymentReceipt
        +calculateCurrentFee(String) BigDecimal
        +getOccupancyByFloor() List~FloorOccupancy~
    }

    class Main {
        -Scanner scanner
        -ParkingManager parkingManager
        +main(String[])$ void
        +run() void
    }

    Vehicle <|-- Motorcycle
    Vehicle <|-- Car
    Vehicle <|-- Truck
    Vehicle --> "1" VehicleType
    VehicleFactory ..> Vehicle : creates

    ParkingSpot --> "1" SpotType
    ParkingSpot o-- "0..1" Vehicle : parks

    ParkingFloor "1" *-- "*" ParkingSpot : contains
    ParkingFloor ..> FloorOccupancy : produces

    ParkingLot "1" *-- "*" ParkingFloor : manages
    ParkingLot "1" o-- "*" ParkingTicket : tracks
    ParkingLot --> "1" ParkingAllocationStrategy : uses

    ParkingTicket --> "1" Vehicle
    ParkingTicket --> "1" ParkingSpot
    ParkingTicket --> "1" TicketStatus

    ParkingAllocationStrategy <|.. NearestAvailableSpotStrategy
    ParkingAllocationStrategy <|.. BestFitSpotStrategy

    ParkingFeeCalculator <|.. HourlyParkingFeeCalculator
    HourlyParkingFeeCalculator --> "1" PricingConfig : reads

    PaymentService <|.. SimulatedPaymentService
    PaymentService ..> PaymentResult : returns
    PaymentService ..> PaymentMethod : accepts

    ParkingManager --> "1" ParkingLot : coordinates
    ParkingManager --> "1" ParkingFeeCalculator : delegates
    ParkingManager --> "1" PaymentService : delegates
    ParkingManager ..> VehicleFactory : uses
    ParkingManager ..> PaymentReceipt : generates

    Main --> "1" ParkingManager : interacts with
```
