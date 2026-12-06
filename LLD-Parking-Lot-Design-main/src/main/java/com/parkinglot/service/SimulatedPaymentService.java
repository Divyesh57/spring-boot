package com.parkinglot.service;

import com.parkinglot.enums.PaymentMethod;
import com.parkinglot.enums.PaymentStatus;
import com.parkinglot.model.ParkingTicket;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Simulated payment processor suitable for an LLD console application.
 * Supports configurable success/failure mode for testing and demonstrations.
 */
public class SimulatedPaymentService implements PaymentService {
    private final Clock clock;
    private final AtomicLong transactionCounter = new AtomicLong(0);
    private volatile boolean simulateFailure = false;

    public SimulatedPaymentService() {
        this(Clock.systemDefaultZone());
    }

    public SimulatedPaymentService(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "Clock must not be null.");
    }

    public void setSimulateFailure(boolean simulateFailure) {
        this.simulateFailure = simulateFailure;
    }

    @Override
    public PaymentResult processPayment(ParkingTicket ticket, BigDecimal amount, PaymentMethod method) {
        if (ticket == null || method == null || amount == null || amount.compareTo(BigDecimal.ZERO) < 0) {
            return new PaymentResult(
                    PaymentStatus.FAILED,
                    null,
                    clock.instant(),
                    "Invalid payment parameters."
            );
        }
        if (simulateFailure) {
            return new PaymentResult(
                    PaymentStatus.FAILED,
                    null,
                    clock.instant(),
                    "Payment declined by simulated gateway."
            );
        }
        String txnId = String.format("TXN-%06d", transactionCounter.incrementAndGet());
        return new PaymentResult(
                PaymentStatus.SUCCESS,
                txnId,
                clock.instant(),
                "Payment approved via " + method
        );
    }
}
