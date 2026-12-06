package com.parkinglot.strategy;

import com.parkinglot.model.ParkingTicket;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Strategy abstraction for calculating parking charges.
 */
public interface ParkingFeeCalculator {
    /**
     * Calculates the parking fee for the given ticket up to exitTime.
     */
    BigDecimal calculateFee(ParkingTicket ticket, Instant exitTime);

    /**
     * Computes the number of billable hours between entryTime and exitTime.
     */
    long calculateBilledHours(Instant entryTime, Instant exitTime);
}
