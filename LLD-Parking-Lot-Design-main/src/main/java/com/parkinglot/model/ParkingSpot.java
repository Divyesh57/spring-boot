package com.parkinglot.model;

import com.parkinglot.enums.SpotType;
import com.parkinglot.exception.IncompatibleVehicleException;
import com.parkinglot.exception.InvalidVehicleException;
import com.parkinglot.exception.SpotNotAvailableException;

import java.util.Objects;
import java.util.Optional;

/**
 * Represents a single physical parking space on a parking floor.
 */
public class ParkingSpot {
    private final String spotId;
    private final int floorNumber;
    private final SpotType spotType;
    private Vehicle parkedVehicle;

    public ParkingSpot(String spotId, int floorNumber, SpotType spotType) {
        if (spotId == null || spotId.isBlank()) {
            throw new IllegalArgumentException("Spot ID must not be blank.");
        }
        if (floorNumber < 1) {
            throw new IllegalArgumentException("Floor number must be >= 1.");
        }
        if (spotType == null) {
            throw new IllegalArgumentException("Spot type must not be null.");
        }
        this.spotId = spotId.trim();
        this.floorNumber = floorNumber;
        this.spotType = spotType;
    }

    public String getSpotId() {
        return spotId;
    }

    public int getFloorNumber() {
        return floorNumber;
    }

    public SpotType getSpotType() {
        return spotType;
    }

    public boolean isAvailable() {
        return parkedVehicle == null;
    }

    public Optional<Vehicle> getParkedVehicle() {
        return Optional.ofNullable(parkedVehicle);
    }

    public boolean canFit(Vehicle vehicle) {
        return vehicle != null && spotType.canAccommodate(vehicle.getVehicleType());
    }

    /**
     * Assigns a compatible vehicle to this parking spot if available.
     */
    public void assignVehicle(Vehicle vehicle) {
        if (vehicle == null) {
            throw new InvalidVehicleException("Vehicle must not be null.");
        }
        if (!isAvailable()) {
            throw new SpotNotAvailableException("Parking spot " + spotId + " is already occupied.");
        }
        if (!canFit(vehicle)) {
            throw new IncompatibleVehicleException(
                    "Vehicle " + vehicle + " cannot fit in " + spotType + " spot " + spotId + ".");
        }
        this.parkedVehicle = vehicle;
    }

    /**
     * Releases the currently parked vehicle from this spot.
     *
     * @return the vehicle that was occupying the spot
     */
    public Vehicle releaseVehicle() {
        if (isAvailable()) {
            throw new SpotNotAvailableException("Parking spot " + spotId + " is already empty.");
        }
        Vehicle released = this.parkedVehicle;
        this.parkedVehicle = null;
        return released;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ParkingSpot other)) return false;
        return Objects.equals(spotId, other.spotId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(spotId);
    }

    @Override
    public String toString() {
        return "ParkingSpot{" +
                "spotId='" + spotId + '\'' +
                ", floor=" + floorNumber +
                ", type=" + spotType +
                ", available=" + isAvailable() +
                '}';
    }
}
