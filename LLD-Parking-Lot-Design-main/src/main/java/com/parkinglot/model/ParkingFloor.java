package com.parkinglot.model;

import com.parkinglot.enums.SpotType;
import com.parkinglot.enums.VehicleType;
import com.parkinglot.exception.SpotNotAvailableException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Represents a single floor in the parking lot containing multiple parking spots.
 * Uses EnumMap + LinkedHashSet per SpotType for O(1) available-spot lookup, insertion, and removal.
 */
public class ParkingFloor {
    private final int floorNumber;
    private final Map<String, ParkingSpot> spotsById;
    private final LinkedHashSet<ParkingSpot> availableSpotsInOrder;
    private final EnumMap<SpotType, LinkedHashSet<ParkingSpot>> availableSpotsByType;
    private final EnumMap<SpotType, Integer> totalCountsByType;

    public ParkingFloor(int floorNumber) {
        if (floorNumber < 1) {
            throw new IllegalArgumentException("Floor number must be >= 1.");
        }
        this.floorNumber = floorNumber;
        this.spotsById = new LinkedHashMap<>();
        this.availableSpotsInOrder = new LinkedHashSet<>();
        this.availableSpotsByType = new EnumMap<>(SpotType.class);
        this.totalCountsByType = new EnumMap<>(SpotType.class);
        for (SpotType type : SpotType.values()) {
            availableSpotsByType.put(type, new LinkedHashSet<>());
            totalCountsByType.put(type, 0);
        }
    }

    public int getFloorNumber() {
        return floorNumber;
    }

    /**
     * Registers a new parking spot onto this floor.
     */
    public void addSpot(ParkingSpot spot) {
        if (spot == null) {
            throw new IllegalArgumentException("Parking spot must not be null.");
        }
        if (spot.getFloorNumber() != this.floorNumber) {
            throw new IllegalArgumentException(
                    "Spot " + spot.getSpotId() + " belongs to floor " + spot.getFloorNumber()
                            + ", expected floor " + this.floorNumber);
        }
        if (spotsById.containsKey(spot.getSpotId())) {
            throw new IllegalArgumentException("Duplicate spot ID on floor " + floorNumber + ": " + spot.getSpotId());
        }

        spotsById.put(spot.getSpotId(), spot);
        totalCountsByType.merge(spot.getSpotType(), 1, Integer::sum);
        if (spot.isAvailable()) {
            availableSpotsInOrder.add(spot);
            availableSpotsByType.get(spot.getSpotType()).add(spot);
        }
    }

    /**
     * Convenience factory method to add a new spot with auto-formatted or explicit spot ID.
     */
    public ParkingSpot addSpot(String spotId, SpotType spotType) {
        ParkingSpot spot = new ParkingSpot(spotId, this.floorNumber, spotType);
        addSpot(spot);
        return spot;
    }

    /**
     * Finds the first available spot of the exact requested SpotType in O(1) time.
     */
    public Optional<ParkingSpot> findFirstAvailableSpot(SpotType spotType) {
        if (spotType == null) {
            return Optional.empty();
        }
        LinkedHashSet<ParkingSpot> spots = availableSpotsByType.get(spotType);
        if (spots == null || spots.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(spots.iterator().next());
    }

    /**
     * Finds the first available spot compatible with the given vehicle type,
     * preserving spot registration (proximity) order.
     */
    public Optional<ParkingSpot> findNearestCompatibleSpot(VehicleType vehicleType) {
        if (vehicleType == null) {
            return Optional.empty();
        }
        for (ParkingSpot spot : availableSpotsInOrder) {
            if (spot.getSpotType().canAccommodate(vehicleType)) {
                return Optional.of(spot);
            }
        }
        return Optional.empty();
    }

    /**
     * Assigns a vehicle to a spot on this floor and updates availability indices in O(1).
     */
    public void assignSpot(ParkingSpot spot, Vehicle vehicle) {
        validateSpotOwnership(spot);
        spot.assignVehicle(vehicle);
        availableSpotsInOrder.remove(spot);
        availableSpotsByType.get(spot.getSpotType()).remove(spot);
    }

    /**
     * Releases a spot on this floor and restores it to availability indices in O(1).
     */
    public Vehicle releaseSpot(ParkingSpot spot) {
        validateSpotOwnership(spot);
        Vehicle released = spot.releaseVehicle();
        availableSpotsInOrder.add(spot);
        availableSpotsByType.get(spot.getSpotType()).add(spot);
        return released;
    }

    private void validateSpotOwnership(ParkingSpot spot) {
        if (spot == null || !spotsById.containsKey(spot.getSpotId())) {
            throw new SpotNotAvailableException("Spot does not belong to floor " + floorNumber + ".");
        }
    }

    public List<ParkingSpot> getAllSpots() {
        return Collections.unmodifiableList(new ArrayList<>(spotsById.values()));
    }

    public int getTotalSpots() {
        return spotsById.size();
    }

    public int getAvailableSpotsCount() {
        return availableSpotsInOrder.size();
    }

    public int getOccupiedSpotsCount() {
        return getTotalSpots() - getAvailableSpotsCount();
    }

    public int getAvailableCount(SpotType spotType) {
        return availableSpotsByType.get(spotType).size();
    }

    public int getTotalCount(SpotType spotType) {
        return totalCountsByType.get(spotType);
    }

    public FloorOccupancy getOccupancySummary() {
        EnumMap<SpotType, Integer> availableMap = new EnumMap<>(SpotType.class);
        EnumMap<SpotType, Integer> totalMap = new EnumMap<>(SpotType.class);
        for (SpotType type : SpotType.values()) {
            availableMap.put(type, getAvailableCount(type));
            totalMap.put(type, getTotalCount(type));
        }
        return new FloorOccupancy(floorNumber, totalMap, availableMap);
    }
}
