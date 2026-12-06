package com.parkinglot.exception;

/**
 * Thrown when attempting to park a vehicle whose license plate is already active in the lot.
 */
public class DuplicateVehicleException extends ParkingLotException {
    public DuplicateVehicleException(String message) {
        super(message);
    }
}
