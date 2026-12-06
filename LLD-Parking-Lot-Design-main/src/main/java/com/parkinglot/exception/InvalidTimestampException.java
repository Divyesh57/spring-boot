package com.parkinglot.exception;

/**
 * Thrown when entry or exit timestamps are null or chronologically invalid.
 */
public class InvalidTimestampException extends ParkingLotException {
    public InvalidTimestampException(String message) {
        super(message);
    }
}
