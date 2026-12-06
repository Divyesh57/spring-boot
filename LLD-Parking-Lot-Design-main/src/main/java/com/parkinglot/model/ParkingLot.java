package com.parkinglot.model;

import com.parkinglot.enums.VehicleType;
import com.parkinglot.exception.DuplicateVehicleException;
import com.parkinglot.exception.InvalidTicketException;
import com.parkinglot.exception.InvalidTimestampException;
import com.parkinglot.exception.InvalidVehicleException;
import com.parkinglot.exception.ParkingLotFullException;
import com.parkinglot.strategy.ParkingAllocationStrategy;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Represents the entire parking facility, managing floors, spot allocation,
 * active/completed tickets, and thread-safe state updates.
 */
public class ParkingLot {
    private final String name;
    private final TreeMap<Integer, ParkingFloor> floors;
    private final Map<String, ParkingTicket> activeTicketsById;
    private final Map<String, ParkingTicket> activeTicketsByPlate;
    private final Map<String, ParkingTicket> completedTicketsById;
    private final AtomicLong ticketSequence;
    private final ReentrantLock lock;
    private ParkingAllocationStrategy allocationStrategy;

    public ParkingLot(String name, ParkingAllocationStrategy allocationStrategy) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Parking lot name must not be blank.");
        }
        if (allocationStrategy == null) {
            throw new IllegalArgumentException("Allocation strategy must not be null.");
        }
        this.name = name.trim();
        this.allocationStrategy = allocationStrategy;
        this.floors = new TreeMap<>();
        this.activeTicketsById = new HashMap<>();
        this.activeTicketsByPlate = new HashMap<>();
        this.completedTicketsById = new HashMap<>();
        this.ticketSequence = new AtomicLong(0);
        this.lock = new ReentrantLock(true);
    }

    public String getName() {
        return name;
    }

    public void addFloor(ParkingFloor floor) {
        if (floor == null) {
            throw new IllegalArgumentException("Floor must not be null.");
        }
        lock.lock();
        try {
            if (floors.containsKey(floor.getFloorNumber())) {
                throw new IllegalArgumentException("Floor " + floor.getFloorNumber() + " already exists.");
            }
            floors.put(floor.getFloorNumber(), floor);
        } finally {
            lock.unlock();
        }
    }

    public void addSpotToFloor(int floorNumber, ParkingSpot spot) {
        lock.lock();
        try {
            ParkingFloor floor = floors.get(floorNumber);
            if (floor == null) {
                throw new IllegalArgumentException("Floor " + floorNumber + " does not exist.");
            }
            floor.addSpot(spot);
        } finally {
            lock.unlock();
        }
    }

    public void setAllocationStrategy(ParkingAllocationStrategy allocationStrategy) {
        if (allocationStrategy == null) {
            throw new IllegalArgumentException("Allocation strategy must not be null.");
        }
        lock.lock();
        try {
            this.allocationStrategy = allocationStrategy;
        } finally {
            lock.unlock();
        }
    }

    public ParkingAllocationStrategy getAllocationStrategy() {
        lock.lock();
        try {
            return allocationStrategy;
        } finally {
            lock.unlock();
        }
    }

    /**
     * Atomically validates the vehicle, allocates a compatible spot, and issues an active ticket.
     */
    public ParkingTicket parkVehicle(Vehicle vehicle, Instant entryTime) {
        if (vehicle == null) {
            throw new InvalidVehicleException("Vehicle must not be null.");
        }
        if (entryTime == null) {
            throw new InvalidTimestampException("Entry timestamp must not be null.");
        }
        lock.lock();
        try {
            if (activeTicketsByPlate.containsKey(vehicle.getLicensePlate())) {
                throw new DuplicateVehicleException(
                        "Vehicle with license plate " + vehicle.getLicensePlate() + " is already parked.");
            }

            List<ParkingFloor> orderedFloors = new ArrayList<>(floors.values());
            Optional<ParkingSpot> allocatedSpot = allocationStrategy.allocateSpot(orderedFloors, vehicle);
            if (allocatedSpot.isEmpty()) {
                throw new ParkingLotFullException(
                        "No compatible parking spot available for " + vehicle.getVehicleType() + ".");
            }

            ParkingSpot spot = allocatedSpot.get();
            ParkingFloor floor = floors.get(spot.getFloorNumber());
            floor.assignSpot(spot, vehicle);

            String ticketId = String.format("TKT-%04d", ticketSequence.incrementAndGet());
            ParkingTicket ticket = new ParkingTicket(ticketId, vehicle, spot, entryTime);
            activeTicketsById.put(ticketId, ticket);
            activeTicketsByPlate.put(vehicle.getLicensePlate(), ticket);
            return ticket;
        } finally {
            lock.unlock();
        }
    }

    /**
     * Retrieves and validates that a ticket exists and is currently active.
     */
    public ParkingTicket getActiveTicket(String ticketId) {
        String normalizedId = normalizeTicketId(ticketId);
        lock.lock();
        try {
            ParkingTicket active = activeTicketsById.get(normalizedId);
            if (active != null) {
                return active;
            }
            if (completedTicketsById.containsKey(normalizedId)) {
                throw new InvalidTicketException("Ticket " + normalizedId + " has already been processed for exit.");
            }
            throw new InvalidTicketException("Parking ticket not found: " + normalizedId);
        } finally {
            lock.unlock();
        }
    }

    /**
     * Atomically marks a ticket completed, releases its parking spot, and updates active tracking.
     */
    public ParkingTicket completeExit(String ticketId, Instant exitTime, BigDecimal feePaid) {
        String normalizedId = normalizeTicketId(ticketId);
        lock.lock();
        try {
            ParkingTicket ticket = activeTicketsById.get(normalizedId);
            if (ticket == null) {
                if (completedTicketsById.containsKey(normalizedId)) {
                    throw new InvalidTicketException("Ticket " + normalizedId + " has already been processed for exit.");
                }
                throw new InvalidTicketException("Parking ticket not found: " + normalizedId);
            }

            ticket.complete(exitTime, feePaid);

            ParkingSpot spot = ticket.getParkingSpot();
            ParkingFloor floor = floors.get(spot.getFloorNumber());
            floor.releaseSpot(spot);

            activeTicketsById.remove(normalizedId);
            activeTicketsByPlate.remove(ticket.getVehicle().getLicensePlate());
            completedTicketsById.put(normalizedId, ticket);
            return ticket;
        } finally {
            lock.unlock();
        }
    }

    public List<FloorOccupancy> getOccupancyByFloor() {
        lock.lock();
        try {
            List<FloorOccupancy> summaries = new ArrayList<>(floors.size());
            for (ParkingFloor floor : floors.values()) {
                summaries.add(floor.getOccupancySummary());
            }
            return Collections.unmodifiableList(summaries);
        } finally {
            lock.unlock();
        }
    }

    public List<ParkingTicket> getActiveTickets() {
        lock.lock();
        try {
            return Collections.unmodifiableList(new ArrayList<>(activeTicketsById.values()));
        } finally {
            lock.unlock();
        }
    }

    public int getTotalCapacity() {
        lock.lock();
        try {
            return floors.values().stream().mapToInt(ParkingFloor::getTotalSpots).sum();
        } finally {
            lock.unlock();
        }
    }

    public int getTotalAvailableSpots() {
        lock.lock();
        try {
            return floors.values().stream().mapToInt(ParkingFloor::getAvailableSpotsCount).sum();
        } finally {
            lock.unlock();
        }
    }

    public int getTotalOccupiedSpots() {
        lock.lock();
        try {
            return floors.values().stream().mapToInt(ParkingFloor::getOccupiedSpotsCount).sum();
        } finally {
            lock.unlock();
        }
    }

    public boolean hasAvailableSpotFor(VehicleType vehicleType) {
        if (vehicleType == null) {
            return false;
        }
        lock.lock();
        try {
            for (ParkingFloor floor : floors.values()) {
                if (floor.findNearestCompatibleSpot(vehicleType).isPresent()) {
                    return true;
                }
            }
            return false;
        } finally {
            lock.unlock();
        }
    }

    public int getFloorCount() {
        lock.lock();
        try {
            return floors.size();
        } finally {
            lock.unlock();
        }
    }

    private String normalizeTicketId(String ticketId) {
        if (ticketId == null || ticketId.isBlank()) {
            throw new InvalidTicketException("Ticket ID must not be blank.");
        }
        return ticketId.trim().toUpperCase();
    }
}
