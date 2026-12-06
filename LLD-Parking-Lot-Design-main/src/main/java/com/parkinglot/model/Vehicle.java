package com.parkinglot.model;

import com.parkinglot.enums.VehicleType;
import com.parkinglot.exception.InvalidVehicleException;

import java.util.Objects;

/**
 * Abstract base representation of a vehicle entering the parking lot.
 */
public abstract class Vehicle {
    private final String licensePlate;
    private final VehicleType vehicleType;

    protected Vehicle(String licensePlate, VehicleType vehicleType) {
        if (licensePlate == null || licensePlate.isBlank()) {
            throw new InvalidVehicleException("License plate must not be blank.");
        }
        if (vehicleType == null) {
            throw new InvalidVehicleException("Vehicle type must not be null.");
        }
        this.licensePlate = normalizePlate(licensePlate);
        this.vehicleType = vehicleType;
    }

    public static String normalizePlate(String licensePlate) {
        return licensePlate.trim().toUpperCase();
    }

    public String getLicensePlate() {
        return licensePlate;
    }

    public VehicleType getVehicleType() {
        return vehicleType;
    }

    /**
     * Returns a human-readable label describing the concrete vehicle category.
     */
    public abstract String getCategoryDisplayName();

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Vehicle other)) return false;
        return Objects.equals(licensePlate, other.licensePlate);
    }

    @Override
    public int hashCode() {
        return Objects.hash(licensePlate);
    }

    @Override
    public String toString() {
        return getCategoryDisplayName() + "[" + licensePlate + "]";
    }
}
