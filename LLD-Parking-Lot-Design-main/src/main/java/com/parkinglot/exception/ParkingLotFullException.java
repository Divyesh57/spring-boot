package com.parkinglot.exception;

/**
 * Thrown when no compatible parking spot is available for an incoming vehicle.
 */
public class ParkingLotFullException extends ParkingLotException {
    public ParkingLotFullException(String message) {
        super(message);
    }
}
