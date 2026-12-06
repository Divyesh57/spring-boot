package com.parkinglot;

import com.parkinglot.config.PricingConfig;
import com.parkinglot.enums.PaymentMethod;
import com.parkinglot.enums.PaymentStatus;
import com.parkinglot.enums.SpotType;
import com.parkinglot.enums.VehicleType;
import com.parkinglot.exception.ParkingLotFullException;
import com.parkinglot.model.FloorOccupancy;
import com.parkinglot.model.ParkingLot;
import com.parkinglot.model.ParkingTicket;
import com.parkinglot.model.PaymentReceipt;
import com.parkinglot.service.ParkingManager;
import com.parkinglot.service.SimulatedPaymentService;
import com.parkinglot.strategy.BestFitSpotStrategy;
import com.parkinglot.strategy.HourlyParkingFeeCalculator;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.*;

class HldMultiGateFlowTest {

    @Test
    void multiGateDemoScenarioExercisesEntryDisplayBoardCapacityAndExit() throws Exception {
        MutableClock clock = new MutableClock(Instant.parse("2026-12-04T09:00:00Z"));
        SimulatedPaymentService paymentService = new SimulatedPaymentService(clock);
        ParkingLot parkingLot = new ParkingLot("City Center Smart Parking", new BestFitSpotStrategy());
        ParkingManager manager = new ParkingManager(
                parkingLot,
                new HourlyParkingFeeCalculator(PricingConfig.fromDefaultResource()),
                paymentService,
                clock
        );

        HldMultiGateDemo.configureMultiFloorFacility(manager);

        ExecutorService gates = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ParkingTicket carTicket;
        ParkingTicket truckTicket;
        try {
            Future<ParkingTicket> gateA = gates.submit(() -> {
                ready.countDown();
                start.await();
                return manager.enterVehicle(VehicleType.CAR, "TN09AB1234");
            });
            Future<ParkingTicket> gateB = gates.submit(() -> {
                ready.countDown();
                start.await();
                return manager.enterVehicle(VehicleType.TRUCK, "KA01TR9001");
            });
            ready.await();
            start.countDown();

            carTicket = gateA.get();
            truckTicket = gateB.get();
        } finally {
            gates.shutdown();
        }

        assertNotEquals(carTicket.getParkingSpot().getSpotId(), truckTicket.getParkingSpot().getSpotId());
        assertThrows(ParkingLotFullException.class, () -> manager.enterVehicle(VehicleType.TRUCK, "KA01TR9002"));

        List<FloorOccupancy> board = manager.getOccupancyByFloor();
        assertEquals(2, board.size());
        assertEquals(1, board.get(0).getAvailableSpots());
        assertEquals(0, board.get(0).getAvailableSpots(SpotType.LARGE));

        clock.advance(Duration.ofMinutes(75)); // 2 billed hours -> Rs. 80.00 for CAR
        assertEquals(new BigDecimal("80.00"), manager.calculateCurrentFee(carTicket.getTicketId()));

        PaymentReceipt receipt = manager.exitVehicle(carTicket.getTicketId(), PaymentMethod.UPI);
        assertEquals(PaymentStatus.SUCCESS, receipt.paymentStatus());
        assertEquals(new BigDecimal("80.00"), receipt.amountPaid());
        assertTrue(carTicket.getParkingSpot().isAvailable());
    }

    @Test
    void hldMultiGateDemoMainRunsWithoutErrors() throws Exception {
        assertDoesNotThrow(() -> HldMultiGateDemo.main(new String[0]));
    }
}
