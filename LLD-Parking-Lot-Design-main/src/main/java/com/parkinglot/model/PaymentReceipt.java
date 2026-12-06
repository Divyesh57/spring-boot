package com.parkinglot.model;

import com.parkinglot.enums.PaymentMethod;
import com.parkinglot.enums.PaymentStatus;
import com.parkinglot.enums.SpotType;
import com.parkinglot.enums.VehicleType;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Immutable payment receipt returned when a vehicle successfully exits the parking lot.
 */
public record PaymentReceipt(
        String receiptId,
        String ticketId,
        String licensePlate,
        VehicleType vehicleType,
        String spotId,
        int floorNumber,
        SpotType spotType,
        Instant entryTime,
        Instant exitTime,
        long billedHours,
        BigDecimal amountPaid,
        PaymentMethod paymentMethod,
        PaymentStatus paymentStatus,
        Instant paymentTime
) {
}
