package com.parkinglot.model;

import com.parkinglot.enums.VehicleType;

/**
 * Represents a motorcycle vehicle.
 */
public class Motorcycle extends Vehicle {
    public Motorcycle(String licensePlate) {
        super(licensePlate, VehicleType.MOTORCYCLE);
    }

    @Override
    public String getCategoryDisplayName() {
        return "Motorcycle";
    }
}
