package com.parkinglot.model;

import com.parkinglot.enums.VehicleType;

/**
 * Represents a heavy truck vehicle.
 */
public class Truck extends Vehicle {
    public Truck(String licensePlate) {
        super(licensePlate, VehicleType.TRUCK);
    }

    @Override
    public String getCategoryDisplayName() {
        return "Truck";
    }
}
