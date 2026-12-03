package com.ioc.day9.parking.model;

import com.ioc.day9.parking.enums.SpotType;
import com.ioc.day9.parking.enums.VehicleType;

public final class ParkingSpot {
    private final String spotId;
    private final int floorNumber;
    private final SpotType type;
    private Vehicle parkedVehicle;

    public ParkingSpot(String spotId, int floorNumber, SpotType type) {
        if (spotId == null || spotId.isBlank()) throw new IllegalArgumentException("Spot id is required");
        if (floorNumber < 1) throw new IllegalArgumentException("Floor number must be positive");
        this.spotId = spotId;
        this.floorNumber = floorNumber;
        this.type = type;
    }
    public synchronized boolean canFit(Vehicle vehicle) {
        if (parkedVehicle != null) return false;
        return switch (vehicle.getType()) {
            case MOTORCYCLE -> true;
            case CAR -> type == SpotType.COMPACT || type == SpotType.LARGE;
            case TRUCK -> type == SpotType.LARGE;
        };
    }
    public synchronized void park(Vehicle vehicle) {
        if (!canFit(vehicle)) throw new IllegalStateException("Spot " + spotId + " is occupied or incompatible");
        parkedVehicle = vehicle;
    }
    public synchronized void unpark() {
        if (parkedVehicle == null) throw new IllegalStateException("Spot is already empty");
        parkedVehicle = null;
    }
    public synchronized boolean isAvailable() { return parkedVehicle == null; }
    public String getSpotId() { return spotId; }
    public int getFloorNumber() { return floorNumber; }
    public SpotType getType() { return type; }
    public synchronized Vehicle getParkedVehicle() { return parkedVehicle; }
}
