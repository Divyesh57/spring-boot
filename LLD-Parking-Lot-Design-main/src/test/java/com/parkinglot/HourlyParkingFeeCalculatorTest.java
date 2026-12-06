package com.parkinglot;

import com.parkinglot.config.PricingConfig;
import com.parkinglot.enums.SpotType;
import com.parkinglot.enums.VehicleType;
import com.parkinglot.exception.InvalidTimestampException;
import com.parkinglot.factory.VehicleFactory;
import com.parkinglot.model.ParkingSpot;
import com.parkinglot.model.ParkingTicket;
import com.parkinglot.strategy.HourlyParkingFeeCalculator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.*;

class HourlyParkingFeeCalculatorTest {

    private HourlyParkingFeeCalculator calculator;
    private Instant entryTime;

    @BeforeEach
    void setUp() {
        PricingConfig config = PricingConfig.fromDefaultResource();
        calculator = new HourlyParkingFeeCalculator(config);
        entryTime = Instant.parse("2026-12-03T10:00:00Z");
    }

    @Test
    void partialHourRoundsUpToNextFullHour() {
        ParkingTicket carTicket = new ParkingTicket(
                "TKT-0001",
                VehicleFactory.createVehicle(VehicleType.CAR, "MH12AB1234"),
                new ParkingSpot("F1-C1", 1, SpotType.COMPACT),
                entryTime
        );

        // 15 minutes -> 1 hour -> Rs. 40.00
        Instant exit15Min = entryTime.plus(15, ChronoUnit.MINUTES);
        assertEquals(new BigDecimal("40.00"), calculator.calculateFee(carTicket, exit15Min));

        // 61 minutes -> 2 hours -> Rs. 80.00
        Instant exit61Min = entryTime.plus(61, ChronoUnit.MINUTES);
        assertEquals(new BigDecimal("80.00"), calculator.calculateFee(carTicket, exit61Min));

        // Exactly 2 hours -> 2 hours -> Rs. 80.00
        Instant exit2Hours = entryTime.plus(2, ChronoUnit.HOURS);
        assertEquals(new BigDecimal("80.00"), calculator.calculateFee(carTicket, exit2Hours));
    }

    @Test
    void calculatesCorrectRatesPerVehicleType() {
        ParkingTicket motoTicket = new ParkingTicket(
                "TKT-0002",
                VehicleFactory.createVehicle(VehicleType.MOTORCYCLE, "MH12MC0001"),
                new ParkingSpot("F1-M1", 1, SpotType.MOTORCYCLE),
                entryTime
        );
        ParkingTicket truckTicket = new ParkingTicket(
                "TKT-0003",
                VehicleFactory.createVehicle(VehicleType.TRUCK, "MH12TR0001"),
                new ParkingSpot("F1-L1", 1, SpotType.LARGE),
                entryTime
        );

        Instant exit3Hours = entryTime.plus(3, ChronoUnit.HOURS);
        assertEquals(new BigDecimal("60.00"), calculator.calculateFee(motoTicket, exit3Hours));
        assertEquals(new BigDecimal("240.00"), calculator.calculateFee(truckTicket, exit3Hours));
    }

    @Test
    void zeroDurationProducesNonNegativeZeroFee() {
        ParkingTicket ticket = new ParkingTicket(
                "TKT-0004",
                VehicleFactory.createVehicle(VehicleType.CAR, "DL01CA0001"),
                new ParkingSpot("F1-C1", 1, SpotType.COMPACT),
                entryTime
        );

        BigDecimal fee = calculator.calculateFee(ticket, entryTime);
        assertEquals(new BigDecimal("0.00"), fee);
        assertTrue(fee.compareTo(BigDecimal.ZERO) >= 0);
    }

    @Test
    void exitBeforeEntryThrowsInvalidTimestampException() {
        ParkingTicket ticket = new ParkingTicket(
                "TKT-0005",
                VehicleFactory.createVehicle(VehicleType.CAR, "DL01CA0002"),
                new ParkingSpot("F1-C1", 1, SpotType.COMPACT),
                entryTime
        );

        Instant invalidExit = entryTime.minus(10, ChronoUnit.MINUTES);
        assertThrows(InvalidTimestampException.class, () -> calculator.calculateFee(ticket, invalidExit));
    }
}
