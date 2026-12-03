package com.ioc.day9.parking.service;

import com.ioc.day9.parking.model.*;
import com.ioc.day9.parking.strategy.SpotAssignmentStrategy;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ParkingLot {
    private final String name;
    private final List<ParkingFloor> floors = new ArrayList<>();
    private final Map<String, ParkingTicket> activeTickets = new ConcurrentHashMap<>();
    private final SpotAssignmentStrategy assignmentStrategy;
    private final double hourlyRate;

    public ParkingLot(String name, SpotAssignmentStrategy strategy, double hourlyRate) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Parking lot name is required");
        if (hourlyRate < 0) throw new IllegalArgumentException("Hourly rate cannot be negative");
        this.name = name; this.assignmentStrategy = Objects.requireNonNull(strategy);
        this.hourlyRate = hourlyRate;
    }
    public synchronized void addFloor(ParkingFloor floor) {
        if (floors.stream().anyMatch(f -> f.getFloorNumber() == floor.getFloorNumber()))
            throw new IllegalArgumentException("Duplicate floor number");
        floors.add(floor);
    }
    public synchronized ParkingTicket parkVehicle(Vehicle vehicle) {
        String plate = vehicle.getLicensePlate();
        if (activeTickets.containsKey(plate)) throw new IllegalStateException("Vehicle is already parked");
        ParkingSpot spot = assignmentStrategy.findSpot(floors, vehicle)
            .orElseThrow(() -> new IllegalStateException("No compatible parking spot available"));
        spot.park(vehicle);
        ParkingTicket ticket = new ParkingTicket(vehicle, spot);
        activeTickets.put(plate, ticket);
        return ticket;
    }
    public synchronized double unparkVehicle(String licensePlate) {
        ParkingTicket ticket = activeTickets.remove(licensePlate.trim().toUpperCase());
        if (ticket == null) throw new IllegalArgumentException("No active ticket for vehicle " + licensePlate);
        ticket.close(hourlyRate);
        ticket.getSpot().unpark();
        return ticket.getFee();
    }
    public synchronized Map<String, Long> getAvailability() {
        long motorcycle = floors.stream().flatMap(f -> f.getSpots().stream())
            .filter(ParkingSpot::isAvailable).filter(s -> s.getType().name().equals("MOTORCYCLE")).count();
        long compact = floors.stream().flatMap(f -> f.getSpots().stream())
            .filter(ParkingSpot::isAvailable).filter(s -> s.getType().name().equals("COMPACT")).count();
        long large = floors.stream().flatMap(f -> f.getSpots().stream())
            .filter(ParkingSpot::isAvailable).filter(s -> s.getType().name().equals("LARGE")).count();
        Map<String, Long> result = new LinkedHashMap<>();
        result.put("MOTORCYCLE", motorcycle); result.put("COMPACT", compact); result.put("LARGE", large);
        return result;
    }
    public String getName() { return name; }
    public List<ParkingFloor> getFloors() { return Collections.unmodifiableList(floors); }
    public int getActiveVehicleCount() { return activeTickets.size(); }
}
