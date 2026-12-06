package com.parkinglot.exception;

/**
 * Thrown when vehicle input data (license plate or type) is null or malformed.
 */
public class InvalidVehicleException extends ParkingLotException {
    public InvalidVehicleException(String message) {
        super(message);
    }
}
