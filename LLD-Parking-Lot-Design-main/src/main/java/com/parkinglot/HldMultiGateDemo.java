package com.parkinglot;

import com.parkinglot.config.PricingConfig;
import com.parkinglot.enums.PaymentMethod;
import com.parkinglot.enums.SpotType;
import com.parkinglot.enums.VehicleType;
import com.parkinglot.exception.ParkingLotFullException;
import com.parkinglot.exception.PaymentFailedException;
import com.parkinglot.model.FloorOccupancy;
import com.parkinglot.model.ParkingLot;
import com.parkinglot.model.ParkingTicket;
import com.parkinglot.model.PaymentReceipt;
import com.parkinglot.service.ParkingManager;
import com.parkinglot.service.SimulatedPaymentService;
import com.parkinglot.strategy.BestFitSpotStrategy;
import com.parkinglot.strategy.HourlyParkingFeeCalculator;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Runnable High-Level Design (HLD) demonstration showing how multiple entry/exit gates,
 * a live display board, fee calculation, and payment gateway settlement interact through
 * the existing {@link ParkingManager} facade.
 */
public class HldMultiGateDemo {

    public static void main(String[] args) throws InterruptedException, ExecutionException {
        DemoClock clock = new DemoClock(Instant.parse("2026-12-04T09:00:00Z"));
        SimulatedPaymentService paymentService = new SimulatedPaymentService(clock);
        ParkingLot parkingLot = new ParkingLot("City Center Smart Parking", new BestFitSpotStrategy());
        ParkingManager manager = new ParkingManager(
                parkingLot,
                new HourlyParkingFeeCalculator(PricingConfig.fromDefaultResource()),
                paymentService,
                clock
        );

        configureMultiFloorFacility(manager);

        System.out.println("=== HLD MULTI-GATE PARKING FLOW DEMO ===");
        printDisplayBoard("Initial Display Board", manager.getOccupancyByFloor());

        // Simulate two physical entry gates admitting vehicles concurrently
        ExecutorService gates = Executors.newFixedThreadPool(2);
        try {
            Future<ParkingTicket> gateATicket = gates.submit(admit("Entry-Gate-A", manager, VehicleType.CAR, "TN09AB1234"));
            Future<ParkingTicket> gateBTicket = gates.submit(admit("Entry-Gate-B", manager, VehicleType.TRUCK, "KA01TR9001"));

            ParkingTicket carTicket = gateATicket.get();
            ParkingTicket truckTicket = gateBTicket.get();

            // Attempt to admit another truck when LARGE spot is already occupied
            try {
                manager.enterVehicle(VehicleType.TRUCK, "KA01TR9002");
            } catch (ParkingLotFullException ex) {
                System.out.println("[Entry-Gate-A] Rejected KA01TR9002 -> " + ex.getMessage());
            }

            printDisplayBoard("After Concurrent Gate Entries", manager.getOccupancyByFloor());

            // Advance simulated time by 1h 35m (billed as 2 hours) before exit
            clock.advance(Duration.ofMinutes(95));

            // Simulate Exit Gate: fee preview -> payment failure -> retry -> spot release
            BigDecimal estimatedFee = manager.calculateCurrentFee(carTicket.getTicketId());
            System.out.println("[Exit-Gate-1] Preview fee for " + carTicket.getTicketId() + ": Rs. " + estimatedFee);

            paymentService.setSimulateFailure(true);
            try {
                manager.exitVehicle(carTicket.getTicketId(), PaymentMethod.UPI);
            } catch (PaymentFailedException ex) {
                System.out.println("[Exit-Gate-1] Payment failed (spot retained): " + ex.getMessage());
            }

            paymentService.setSimulateFailure(false);
            PaymentReceipt carReceipt = manager.exitVehicle(carTicket.getTicketId(), PaymentMethod.UPI);
            System.out.println("[Exit-Gate-1] Paid Rs. " + carReceipt.amountPaid()
                    + " via " + carReceipt.paymentMethod()
                    + " | Released spot: " + carReceipt.spotId()
                    + " | Receipt: " + carReceipt.receiptId());

            PaymentReceipt truckReceipt = manager.exitVehicle(truckTicket.getTicketId(), PaymentMethod.CARD);
            System.out.println("[Exit-Gate-2] Paid Rs. " + truckReceipt.amountPaid()
                    + " via " + truckReceipt.paymentMethod()
                    + " | Released spot: " + truckReceipt.spotId()
                    + " | Receipt: " + truckReceipt.receiptId());
        } finally {
            gates.shutdown();
        }

        printDisplayBoard("Final Display Board", manager.getOccupancyByFloor());
    }

    static void configureMultiFloorFacility(ParkingManager manager) {
        manager.addFloor(1);
        manager.addSpot(1, "F1-M1", SpotType.MOTORCYCLE);
        manager.addSpot(1, "F1-C1", SpotType.COMPACT);
        manager.addSpot(1, "F1-L1", SpotType.LARGE);

        manager.addFloor(2);
        manager.addSpot(2, "F2-M1", SpotType.MOTORCYCLE);
        manager.addSpot(2, "F2-C1", SpotType.COMPACT);
    }

    private static Callable<ParkingTicket> admit(
            String gateName,
            ParkingManager manager,
            VehicleType vehicleType,
            String plate) {
        return () -> {
            ParkingTicket ticket = manager.enterVehicle(vehicleType, plate);
            System.out.println("[" + gateName + "] Issued " + ticket.getTicketId()
                    + " for " + ticket.getVehicle().getLicensePlate()
                    + " -> Spot " + ticket.getParkingSpot().getSpotId());
            return ticket;
        };
    }

    private static void printDisplayBoard(String heading, List<FloorOccupancy> floors) {
        System.out.println("\n--- " + heading + " ---");
        for (FloorOccupancy floor : floors) {
            System.out.printf("Floor %d: %d/%d available (M:%d, C:%d, L:%d)%n",
                    floor.getFloorNumber(),
                    floor.getAvailableSpots(),
                    floor.getTotalSpots(),
                    floor.getAvailableSpots(SpotType.MOTORCYCLE),
                    floor.getAvailableSpots(SpotType.COMPACT),
                    floor.getAvailableSpots(SpotType.LARGE));
        }
        System.out.println();
    }

    private static final class DemoClock extends Clock {
        private final AtomicReference<Instant> current;

        private DemoClock(Instant initial) {
            this.current = new AtomicReference<>(initial);
        }

        private void advance(Duration duration) {
            current.updateAndGet(instant -> instant.plus(duration));
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return current.get();
        }
    }
}
