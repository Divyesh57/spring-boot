package com.ioc.day9.parking.model;

import com.ioc.day9.parking.enums.VehicleType;
import java.util.Objects;

public final class Vehicle {
    private final String licensePlate;
    private final VehicleType type;

    public Vehicle(String licensePlate, VehicleType type) {
        if (licensePlate == null || licensePlate.isBlank())
            throw new IllegalArgumentException("License plate cannot be blank");
        this.licensePlate = licensePlate.trim().toUpperCase();
        this.type = Objects.requireNonNull(type, "Vehicle type is required");
    }
    public String getLicensePlate() { return licensePlate; }
    public VehicleType getType() { return type; }
}
