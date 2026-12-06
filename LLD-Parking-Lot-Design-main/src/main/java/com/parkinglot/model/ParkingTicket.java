package com.parkinglot.model;

import com.parkinglot.enums.TicketStatus;
import com.parkinglot.exception.InvalidTicketException;
import com.parkinglot.exception.InvalidTimestampException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/**
 * Represents a parking ticket issued upon vehicle entry and finalized upon exit.
 */
public class ParkingTicket {
    private final String ticketId;
    private final Vehicle vehicle;
    private final ParkingSpot parkingSpot;
    private final Instant entryTime;
    private Instant exitTime;
    private BigDecimal feePaid;
    private TicketStatus status;

    public ParkingTicket(String ticketId, Vehicle vehicle, ParkingSpot parkingSpot, Instant entryTime) {
        if (ticketId == null || ticketId.isBlank()) {
            throw new IllegalArgumentException("Ticket ID must not be blank.");
        }
        if (vehicle == null) {
            throw new IllegalArgumentException("Vehicle must not be null.");
        }
        if (parkingSpot == null) {
            throw new IllegalArgumentException("Parking spot must not be null.");
        }
        if (entryTime == null) {
            throw new InvalidTimestampException("Entry timestamp must not be null.");
        }
        this.ticketId = ticketId;
        this.vehicle = vehicle;
        this.parkingSpot = parkingSpot;
        this.entryTime = entryTime;
        this.status = TicketStatus.ACTIVE;
    }

    public String getTicketId() {
        return ticketId;
    }

    public Vehicle getVehicle() {
        return vehicle;
    }

    public ParkingSpot getParkingSpot() {
        return parkingSpot;
    }

    public Instant getEntryTime() {
        return entryTime;
    }

    public Instant getExitTime() {
        return exitTime;
    }

    public BigDecimal getFeePaid() {
        return feePaid;
    }

    public TicketStatus getStatus() {
        return status;
    }

    public boolean isActive() {
        return status == TicketStatus.ACTIVE;
    }

    /**
     * Transitions the ticket from ACTIVE to COMPLETED after successful payment.
     */
    public void complete(Instant exitTime, BigDecimal feePaid) {
        if (this.status != TicketStatus.ACTIVE) {
            throw new InvalidTicketException("Ticket " + ticketId + " is already completed.");
        }
        if (exitTime == null || exitTime.isBefore(this.entryTime)) {
            throw new InvalidTimestampException("Exit timestamp cannot be null or before entry timestamp.");
        }
        if (feePaid == null || feePaid.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Fee paid must be non-negative.");
        }
        this.exitTime = exitTime;
        this.feePaid = feePaid;
        this.status = TicketStatus.COMPLETED;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ParkingTicket other)) return false;
        return Objects.equals(ticketId, other.ticketId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(ticketId);
    }

    @Override
    public String toString() {
        return "ParkingTicket{" +
                "ticketId='" + ticketId + '\'' +
                ", vehicle=" + vehicle +
                ", spotId='" + parkingSpot.getSpotId() + '\'' +
                ", entryTime=" + entryTime +
                ", status=" + status +
                '}';
    }
}
