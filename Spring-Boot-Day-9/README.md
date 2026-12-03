# Spring-Boot-Day-9 — Parking Lot LLD

A Java 21 Maven console project implementing a Parking Lot low-level design. This is intentionally a domain-model/LLD exercise (not a REST application).

> The supplied GitHub folder URL could not be opened by the browser tool, so this implementation is based on the stated Parking Lot LLD task and common core requirements. It is not a verified copy of the reference repository's source or exact package structure.

## Features
- Multiple parking floors and parking spots.
- Vehicle types: `MOTORCYCLE`, `CAR`, `TRUCK`.
- Spot types: `MOTORCYCLE`, `COMPACT`, `LARGE`.
- Compatibility-based automatic spot assignment.
- Ticket generation with entry time.
- Exit operation, hourly fee calculation (rounded up to the next hour).
- Availability counts by spot type.
- Duplicate vehicle-entry prevention and full-lot handling.
- Pluggable `SpotAssignmentStrategy`.
- Synchronized parking operations to avoid concurrent double allocation.
- JUnit tests for core flows.

## LLD concepts
- Encapsulation: `ParkingSpot` controls its own park/unpark state.
- Single responsibility: vehicle, spot, floor, ticket, lot and strategy have separate roles.
- Strategy pattern: `SpotAssignmentStrategy` can be replaced without changing `ParkingLot`.
- Enum types: avoid fragile string-based vehicle and spot types.
- Composition: ParkingLot contains floors; floors contain spots.

## Compatibility rules
- Motorcycle can use any spot.
- Car can use COMPACT or LARGE.
- Truck can use LARGE only.

## Run using your repository Maven wrapper
From `D:\Ioc-Training-main`:

```powershell
& ".\mvnw.cmd" -f ".\Spring-Boot-Day-9\pom.xml" clean test
& ".\mvnw.cmd" -f ".\Spring-Boot-Day-9\pom.xml" exec:java
```

Or open this folder in VS Code and run with Maven installed:

```powershell
mvn test
mvn exec:java
```

Requires Java 21. No database or external service is required.

## Main classes
- `ParkingLot`: coordinates floors, parking, tickets and exits.
- `ParkingFloor`: owns the spots on one floor.
- `ParkingSpot`: validates compatibility and occupancy.
- `Vehicle`: immutable registration details.
- `ParkingTicket`: records entry/exit and fee.
- `FirstAvailableSpotStrategy`: selects the first compatible free spot.

## Extend it
Add entry/exit gate classes, payment modes, reservation support, persistence, or a REST API as separate layers after the core LLD is understood.
