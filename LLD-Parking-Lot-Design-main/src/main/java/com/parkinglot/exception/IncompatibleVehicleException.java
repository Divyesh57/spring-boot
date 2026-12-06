package com.parkinglot.exception;

/**
 * Thrown when attempting to assign a vehicle to an incompatible spot type.
 */
public class IncompatibleVehicleException extends ParkingLotException {
    public IncompatibleVehicleException(String message) {
        super(message);
    }
}
