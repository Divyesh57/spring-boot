package com.parkinglot.service;

import com.parkinglot.enums.PaymentMethod;
import com.parkinglot.model.ParkingTicket;

import java.math.BigDecimal;

/**
 * Abstraction for processing parking fee payments.
 */
public interface PaymentService {
    /**
     * Attempts to process a payment for the given ticket and amount.
     */
    PaymentResult processPayment(ParkingTicket ticket, BigDecimal amount, PaymentMethod method);
}
