package com.parkinglot.factory;

import com.parkinglot.enums.VehicleType;
import com.parkinglot.exception.InvalidVehicleException;
import com.parkinglot.model.Car;
import com.parkinglot.model.Motorcycle;
import com.parkinglot.model.Truck;
import com.parkinglot.model.Vehicle;

/**
 * Factory for instantiating concrete Vehicle subtypes based on VehicleType.
 */
public final class VehicleFactory {
    private VehicleFactory() {
        // Utility factory class
    }

    public static Vehicle createVehicle(VehicleType type, String licensePlate) {
        if (type == null) {
            throw new InvalidVehicleException("Vehicle type must not be null.");
        }
        return switch (type) {
            case MOTORCYCLE -> new Motorcycle(licensePlate);
            case CAR -> new Car(licensePlate);
            case TRUCK -> new Truck(licensePlate);
        };
    }
}
