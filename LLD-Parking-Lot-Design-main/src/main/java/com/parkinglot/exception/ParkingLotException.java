package com.parkinglot.exception;

/**
 * Base runtime exception for domain and workflow errors in the parking lot system.
 */
public class ParkingLotException extends RuntimeException {
    public ParkingLotException(String message) {
        super(message);
    }

    public ParkingLotException(String message, Throwable cause) {
        super(message, cause);
    }
}
