package com.ioc.day9.parking.model;

import java.util.*;

public final class ParkingFloor {
    private final int floorNumber;
    private final List<ParkingSpot> spots = new ArrayList<>();
    public ParkingFloor(int floorNumber) {
        if (floorNumber < 1) throw new IllegalArgumentException("Floor number must be positive");
        this.floorNumber = floorNumber;
    }
    public void addSpot(ParkingSpot spot) {
        if (spot.getFloorNumber() != floorNumber) throw new IllegalArgumentException("Spot belongs to a different floor");
        if (spots.stream().anyMatch(s -> s.getSpotId().equalsIgnoreCase(spot.getSpotId())))
            throw new IllegalArgumentException("Duplicate spot id: " + spot.getSpotId());
        spots.add(spot);
    }
    public Optional<ParkingSpot> findAvailableSpot(Vehicle vehicle) {
        return spots.stream().filter(s -> s.canFit(vehicle)).findFirst();
    }
    public long availableCount() { return spots.stream().filter(ParkingSpot::isAvailable).count(); }
    public int getFloorNumber() { return floorNumber; }
    public List<ParkingSpot> getSpots() { return Collections.unmodifiableList(spots); }
}
