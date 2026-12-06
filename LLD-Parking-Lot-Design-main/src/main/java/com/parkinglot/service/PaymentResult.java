package com.parkinglot.service;

import com.parkinglot.enums.PaymentStatus;

import java.time.Instant;

/**
 * Immutable result of a payment processing attempt.
 */
public record PaymentResult(
        PaymentStatus status,
        String transactionId,
        Instant processedAt,
        String message
) {
    public boolean isSuccess() {
        return status == PaymentStatus.SUCCESS;
    }
}
