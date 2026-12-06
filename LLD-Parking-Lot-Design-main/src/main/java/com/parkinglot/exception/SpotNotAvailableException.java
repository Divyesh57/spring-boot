package com.parkinglot.exception;

/**
 * Thrown when attempting to assign a vehicle to an already occupied parking spot.
 */
public class SpotNotAvailableException extends ParkingLotException {
    public SpotNotAvailableException(String message) {
        super(message);
    }
}
