package com.parkinglot.service;

import com.parkinglot.enums.PaymentMethod;
import com.parkinglot.enums.SpotType;
import com.parkinglot.enums.VehicleType;
import com.parkinglot.exception.InvalidTicketException;
import com.parkinglot.exception.PaymentFailedException;
import com.parkinglot.factory.VehicleFactory;
import com.parkinglot.model.FloorOccupancy;
import com.parkinglot.model.ParkingFloor;
import com.parkinglot.model.ParkingLot;
import com.parkinglot.model.ParkingSpot;
import com.parkinglot.model.ParkingTicket;
import com.parkinglot.model.PaymentReceipt;
import com.parkinglot.model.Vehicle;
import com.parkinglot.strategy.ParkingAllocationStrategy;
import com.parkinglot.strategy.ParkingFeeCalculator;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Coordinates high-level parking workflows (vehicle entry, exit, fee calculation,
 * payment processing, and occupancy reporting) without embedding UI concerns.
 */
public class ParkingManager {
    private final ParkingLot parkingLot;
    private final ParkingFeeCalculator feeCalculator;
    private final PaymentService paymentService;
    private final Clock clock;
    private final Set<String> inFlightExits;
    private final AtomicLong receiptSequence;

    public ParkingManager(
            ParkingLot parkingLot,
            ParkingFeeCalculator feeCalculator,
            PaymentService paymentService) {
        this(parkingLot, feeCalculator, paymentService, Clock.systemDefaultZone());
    }

    public ParkingManager(
            ParkingLot parkingLot,
            ParkingFeeCalculator feeCalculator,
            PaymentService paymentService,
            Clock clock) {
        this.parkingLot = Objects.requireNonNull(parkingLot, "ParkingLot must not be null.");
        this.feeCalculator = Objects.requireNonNull(feeCalculator, "ParkingFeeCalculator must not be null.");
        this.paymentService = Objects.requireNonNull(paymentService, "PaymentService must not be null.");
        this.clock = Objects.requireNonNull(clock, "Clock must not be null.");
        this.inFlightExits = ConcurrentHashMap.newKeySet();
        this.receiptSequence = new AtomicLong(0);
    }

    public void addFloor(int floorNumber) {
        parkingLot.addFloor(new ParkingFloor(floorNumber));
    }

    public void addSpot(int floorNumber, String spotId, SpotType spotType) {
        parkingLot.addSpotToFloor(floorNumber, new ParkingSpot(spotId, floorNumber, spotType));
    }

    public void setAllocationStrategy(ParkingAllocationStrategy strategy) {
        parkingLot.setAllocationStrategy(strategy);
    }

    public ParkingAllocationStrategy getAllocationStrategy() {
        return parkingLot.getAllocationStrategy();
    }

    /**
     * Handles vehicle entry workflow using VehicleFactory and current clock instant.
     */
    public ParkingTicket enterVehicle(VehicleType vehicleType, String licensePlate) {
        Vehicle vehicle = VehicleFactory.createVehicle(vehicleType, licensePlate);
        return enterVehicle(vehicle);
    }

    /**
     * Handles vehicle entry workflow for a pre-constructed Vehicle instance.
     */
    public ParkingTicket enterVehicle(Vehicle vehicle) {
        return parkingLot.parkVehicle(vehicle, clock.instant());
    }

    /**
     * Calculates the current fee for an active ticket without modifying its state.
     */
    public BigDecimal calculateCurrentFee(String ticketId) {
        ParkingTicket ticket = parkingLot.getActiveTicket(ticketId);
        return feeCalculator.calculateFee(ticket, clock.instant());
    }

    /**
     * Handles complete vehicle exit workflow:
     * 1. Validate active ticket
     * 2. Calculate duration and fee
     * 3. Process payment
     * 4. Only on payment success: release spot, mark ticket completed, and return receipt
     */
    public PaymentReceipt exitVehicle(String ticketId, PaymentMethod paymentMethod) {
        if (ticketId == null || ticketId.isBlank()) {
            throw new InvalidTicketException("Ticket ID must not be blank.");
        }
        if (paymentMethod == null) {
            throw new IllegalArgumentException("Payment method must not be null.");
        }

        String normalizedTicketId = ticketId.trim().toUpperCase();
        if (!inFlightExits.add(normalizedTicketId)) {
            throw new InvalidTicketException("Exit is already in progress for ticket " + normalizedTicketId + ".");
        }

        try {
            ParkingTicket ticket = parkingLot.getActiveTicket(normalizedTicketId);
            Instant exitTime = clock.instant();
            long billedHours = feeCalculator.calculateBilledHours(ticket.getEntryTime(), exitTime);
            BigDecimal fee = feeCalculator.calculateFee(ticket, exitTime);

            PaymentResult paymentResult = paymentService.processPayment(ticket, fee, paymentMethod);
            if (paymentResult == null || !paymentResult.isSuccess()) {
                String reason = paymentResult == null ? "Unknown payment error." : paymentResult.message();
                throw new PaymentFailedException(
                        "Payment failed for ticket " + normalizedTicketId + ": " + reason);
            }

            ParkingTicket completedTicket = parkingLot.completeExit(normalizedTicketId, exitTime, fee);
            String receiptId = String.format("RCPT-%04d", receiptSequence.incrementAndGet());

            return new PaymentReceipt(
                    receiptId,
                    completedTicket.getTicketId(),
                    completedTicket.getVehicle().getLicensePlate(),
                    completedTicket.getVehicle().getVehicleType(),
                    completedTicket.getParkingSpot().getSpotId(),
                    completedTicket.getParkingSpot().getFloorNumber(),
                    completedTicket.getParkingSpot().getSpotType(),
                    completedTicket.getEntryTime(),
                    completedTicket.getExitTime(),
                    billedHours,
                    fee,
                    paymentMethod,
                    paymentResult.status(),
                    paymentResult.processedAt()
            );
        } finally {
            inFlightExits.remove(normalizedTicketId);
        }
    }

    public List<FloorOccupancy> getOccupancyByFloor() {
        return parkingLot.getOccupancyByFloor();
    }

    public List<ParkingTicket> getActiveTickets() {
        return parkingLot.getActiveTickets();
    }

    public ParkingLot getParkingLot() {
        return parkingLot;
    }
}
