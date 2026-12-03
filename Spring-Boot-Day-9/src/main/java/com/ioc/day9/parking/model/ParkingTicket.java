package com.ioc.day9.parking.model;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;

public final class ParkingTicket {
    private final String ticketId;
    private final Vehicle vehicle;
    private final ParkingSpot spot;
    private final LocalDateTime entryTime;
    private LocalDateTime exitTime;
    private double fee;

    public ParkingTicket(Vehicle vehicle, ParkingSpot spot) {
        this.ticketId = UUID.randomUUID().toString();
        this.vehicle = vehicle; this.spot = spot; this.entryTime = LocalDateTime.now();
    }
    public void close(double hourlyRate) {
        if (exitTime != null) throw new IllegalStateException("Ticket already closed");
        exitTime = LocalDateTime.now();
        long minutes = Math.max(1, Duration.between(entryTime, exitTime).toMinutes());
        long hours = (minutes + 59) / 60;
        fee = hours * hourlyRate;
    }
    public String getTicketId() { return ticketId; }
    public Vehicle getVehicle() { return vehicle; }
    public ParkingSpot getSpot() { return spot; }
    public LocalDateTime getEntryTime() { return entryTime; }
    public LocalDateTime getExitTime() { return exitTime; }
    public double getFee() { return fee; }
    public boolean isActive() { return exitTime == null; }
}
