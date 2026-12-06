package com.parkinglot.exception;

/**
 * Thrown when payment processing fails during vehicle exit.
 */
public class PaymentFailedException extends ParkingLotException {
    public PaymentFailedException(String message) {
        super(message);
    }
}
