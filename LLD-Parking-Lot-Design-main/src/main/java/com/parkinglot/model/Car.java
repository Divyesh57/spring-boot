package com.parkinglot.model;

import com.parkinglot.enums.VehicleType;

/**
 * Represents a standard four-wheeler car.
 */
public class Car extends Vehicle {
    public Car(String licensePlate) {
        super(licensePlate, VehicleType.CAR);
    }

    @Override
    public String getCategoryDisplayName() {
        return "Car";
    }
}
