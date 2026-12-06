package com.parkinglot.strategy;

import com.parkinglot.config.PricingConfig;
import com.parkinglot.exception.InvalidTimestampException;
import com.parkinglot.model.ParkingTicket;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;

/**
 * Calculates hourly parking charges using configurable per-vehicle-type rates,
 * rounding any partial hour up to the next full hour.
 */
public class HourlyParkingFeeCalculator implements ParkingFeeCalculator {
    private static final long SECONDS_PER_HOUR = 3600L;
    private final PricingConfig pricingConfig;

    public HourlyParkingFeeCalculator(PricingConfig pricingConfig) {
        if (pricingConfig == null) {
            throw new IllegalArgumentException("PricingConfig must not be null.");
        }
        this.pricingConfig = pricingConfig;
    }

    @Override
    public BigDecimal calculateFee(ParkingTicket ticket, Instant exitTime) {
        if (ticket == null) {
            throw new IllegalArgumentException("Parking ticket must not be null.");
        }
        long billedHours = calculateBilledHours(ticket.getEntryTime(), exitTime);
        BigDecimal hourlyRate = pricingConfig.getHourlyRate(ticket.getVehicle().getVehicleType());
        BigDecimal total = hourlyRate.multiply(BigDecimal.valueOf(billedHours)).setScale(2, RoundingMode.HALF_UP);
        return total.max(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
    }

    @Override
    public long calculateBilledHours(Instant entryTime, Instant exitTime) {
        if (entryTime == null || exitTime == null) {
            throw new InvalidTimestampException("Entry and exit timestamps must not be null.");
        }
        if (exitTime.isBefore(entryTime)) {
            throw new InvalidTimestampException("Exit timestamp cannot be before entry timestamp.");
        }
        long seconds = Duration.between(entryTime, exitTime).getSeconds();
        if (seconds == 0) {
            return 0L;
        }
        // Integer ceiling division: rounds any partial hour up to the next full hour
        return (seconds + SECONDS_PER_HOUR - 1) / SECONDS_PER_HOUR;
    }

    public PricingConfig getPricingConfig() {
        return pricingConfig;
    }
}
