package com.parkinglot;

import com.parkinglot.config.PricingConfig;
import com.parkinglot.enums.PaymentMethod;
import com.parkinglot.enums.PaymentStatus;
import com.parkinglot.enums.SpotType;
import com.parkinglot.enums.TicketStatus;
import com.parkinglot.enums.VehicleType;
import com.parkinglot.exception.DuplicateVehicleException;
import com.parkinglot.exception.InvalidTicketException;
import com.parkinglot.exception.ParkingLotFullException;
import com.parkinglot.exception.PaymentFailedException;
import com.parkinglot.model.ParkingLot;
import com.parkinglot.model.ParkingTicket;
import com.parkinglot.model.PaymentReceipt;
import com.parkinglot.service.ParkingManager;
import com.parkinglot.service.SimulatedPaymentService;
import com.parkinglot.strategy.BestFitSpotStrategy;
import com.parkinglot.strategy.HourlyParkingFeeCalculator;
import com.parkinglot.strategy.NearestAvailableSpotStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.*;

class ParkingManagerWorkflowTest {

    private MutableClock clock;
    private SimulatedPaymentService paymentService;
    private ParkingLot parkingLot;
    private ParkingManager manager;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(Instant.parse("2026-12-03T09:00:00Z"));
        paymentService = new SimulatedPaymentService(clock);
        parkingLot = new ParkingLot("Test Plaza", new BestFitSpotStrategy());
        manager = new ParkingManager(
                parkingLot,
                new HourlyParkingFeeCalculator(PricingConfig.fromDefaultResource()),
                paymentService,
                clock
        );

        manager.addFloor(1);
        manager.addSpot(1, "F1-M1", SpotType.MOTORCYCLE);
        manager.addSpot(1, "F1-C1", SpotType.COMPACT);
        manager.addSpot(1, "F1-L1", SpotType.LARGE);
    }

    @Test
    void successfulVehicleEntryAllocatesSpotAndIssuesActiveTicket() {
        ParkingTicket ticket = manager.enterVehicle(VehicleType.CAR, "tn09ab1234");

        assertNotNull(ticket.getTicketId());
        assertEquals(TicketStatus.ACTIVE, ticket.getStatus());
        assertEquals("TN09AB1234", ticket.getVehicle().getLicensePlate());
        assertEquals("F1-C1", ticket.getParkingSpot().getSpotId());
        assertFalse(ticket.getParkingSpot().isAvailable());
        assertEquals(1, parkingLot.getTotalOccupiedSpots());
        assertEquals(2, parkingLot.getTotalAvailableSpots());
    }

    @Test
    void parkingLotFullThrowsParkingLotFullException() {
        manager.enterVehicle(VehicleType.TRUCK, "TRUCK-1");

        // F1-L1 is now occupied; F1-M1 and F1-C1 cannot fit a truck
        assertThrows(ParkingLotFullException.class,
                () -> manager.enterVehicle(VehicleType.TRUCK, "TRUCK-2"));
    }

    @Test
    void duplicateVehicleEntryIsPrevented() {
        manager.enterVehicle(VehicleType.CAR, "KA01AB9999");

        assertThrows(DuplicateVehicleException.class,
                () -> manager.enterVehicle(VehicleType.CAR, "ka01ab9999"));
    }

    @Test
    void successfulExitCalculatesFeeProcessesPaymentReleasesSpotAndReturnsReceipt() {
        ParkingTicket ticket = manager.enterVehicle(VehicleType.CAR, "KA01XY1234");
        clock.advance(Duration.ofMinutes(95)); // 1h 35m -> billed as 2 hours -> Rs. 80.00

        PaymentReceipt receipt = manager.exitVehicle(ticket.getTicketId(), PaymentMethod.UPI);

        assertEquals(ticket.getTicketId(), receipt.ticketId());
        assertEquals(2L, receipt.billedHours());
        assertEquals(new BigDecimal("80.00"), receipt.amountPaid());
        assertEquals(PaymentStatus.SUCCESS, receipt.paymentStatus());
        assertEquals(TicketStatus.COMPLETED, ticket.getStatus());
        assertTrue(ticket.getParkingSpot().isAvailable());
        assertEquals(0, parkingLot.getTotalOccupiedSpots());
        assertEquals(3, parkingLot.getTotalAvailableSpots());
    }

    @Test
    void spotIsReusableAfterSuccessfulExit() {
        ParkingTicket firstTicket = manager.enterVehicle(VehicleType.TRUCK, "TR-100");
        assertThrows(ParkingLotFullException.class, () -> manager.enterVehicle(VehicleType.TRUCK, "TR-200"));

        clock.advance(Duration.ofHours(1));
        manager.exitVehicle(firstTicket.getTicketId(), PaymentMethod.CARD);

        ParkingTicket secondTicket = manager.enterVehicle(VehicleType.TRUCK, "TR-200");
        assertEquals("F1-L1", secondTicket.getParkingSpot().getSpotId());
    }

    @Test
    void invalidTicketThrowsInvalidTicketException() {
        assertThrows(InvalidTicketException.class,
                () -> manager.exitVehicle("TKT-9999", PaymentMethod.CASH));
        assertThrows(InvalidTicketException.class,
                () -> manager.exitVehicle("  ", PaymentMethod.CASH));
    }

    @Test
    void paymentFailureDoesNotReleaseSpotOrCompleteTicket() {
        ParkingTicket ticket = manager.enterVehicle(VehicleType.MOTORCYCLE, "MC-101");
        clock.advance(Duration.ofMinutes(30));

        paymentService.setSimulateFailure(true);
        assertThrows(PaymentFailedException.class,
                () -> manager.exitVehicle(ticket.getTicketId(), PaymentMethod.CARD));

        // Spot remains occupied and ticket remains active
        assertEquals(TicketStatus.ACTIVE, ticket.getStatus());
        assertFalse(ticket.getParkingSpot().isAvailable());
        assertEquals(1, parkingLot.getTotalOccupiedSpots());

        // Retry after payment gateway recovers
        paymentService.setSimulateFailure(false);
        PaymentReceipt receipt = manager.exitVehicle(ticket.getTicketId(), PaymentMethod.CASH);
        assertEquals(new BigDecimal("20.00"), receipt.amountPaid());
        assertEquals(TicketStatus.COMPLETED, ticket.getStatus());
        assertTrue(ticket.getParkingSpot().isAvailable());
    }

    @Test
    void duplicateExitWithSameTicketIsRejected() {
        ParkingTicket ticket = manager.enterVehicle(VehicleType.CAR, "CAR-777");
        clock.advance(Duration.ofHours(1));

        manager.exitVehicle(ticket.getTicketId(), PaymentMethod.CASH);
        assertThrows(InvalidTicketException.class,
                () -> manager.exitVehicle(ticket.getTicketId(), PaymentMethod.CASH));
    }

    @Test
    void switchingAllocationStrategyChangesSpotSelectionBehavior() {
        manager.addFloor(2);
        manager.addSpot(2, "F2-C1", SpotType.COMPACT);

        // Occupy F1-C1 first so Floor 1 only has F1-L1 for cars
        manager.enterVehicle(VehicleType.CAR, "CAR-1");

        // With BestFitSpotStrategy, next car prefers F2-C1 (COMPACT) over F1-L1 (LARGE)
        ParkingTicket bestFitTicket = manager.enterVehicle(VehicleType.CAR, "CAR-2");
        assertEquals("F2-C1", bestFitTicket.getParkingSpot().getSpotId());

        // Exit CAR-2 and switch to NearestAvailableSpotStrategy
        clock.advance(Duration.ofMinutes(15));
        manager.exitVehicle(bestFitTicket.getTicketId(), PaymentMethod.UPI);
        manager.setAllocationStrategy(new NearestAvailableSpotStrategy());

        // With NearestAvailableSpotStrategy, car takes F1-L1 (lowest floor) before F2-C1
        ParkingTicket nearestTicket = manager.enterVehicle(VehicleType.CAR, "CAR-3");
        assertEquals("F1-L1", nearestTicket.getParkingSpot().getSpotId());
    }

    @Test
    void concurrentVehicleEntriesNeverDoubleAllocateSpots() throws Exception {
        int threads = 8;
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<ParkingTicket>> futures = new ArrayList<>();

        for (int i = 0; i < threads; i++) {
            final int index = i;
            futures.add(executor.submit(() -> {
                ready.countDown();
                start.await();
                return manager.enterVehicle(VehicleType.MOTORCYCLE, "BIKE-" + index);
            }));
        }

        ready.await();
        start.countDown();

        int successes = 0;
        int fullRejections = 0;
        for (Future<ParkingTicket> future : futures) {
            try {
                ParkingTicket ticket = future.get();
                assertNotNull(ticket);
                successes++;
            } catch (Exception e) {
                assertTrue(e.getCause() instanceof ParkingLotFullException,
                        "Unexpected exception: " + e.getCause());
                fullRejections++;
            }
        }
        executor.shutdown();

        // Only 3 spots exist in total (F1-M1, F1-C1, F1-L1)
        assertEquals(3, successes);
        assertEquals(5, fullRejections);
        assertEquals(3, parkingLot.getTotalOccupiedSpots());
    }
}
