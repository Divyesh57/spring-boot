package com.parkinglot.exception;

/**
 * Thrown when a ticket ID is missing, unknown, or already completed.
 */
public class InvalidTicketException extends ParkingLotException {
    public InvalidTicketException(String message) {
        super(message);
    }
}
