package com.ioc.day9.parking;

import com.ioc.day9.parking.enums.*;
import com.ioc.day9.parking.model.*;
import com.ioc.day9.parking.service.ParkingLot;
import com.ioc.day9.parking.strategy.FirstAvailableSpotStrategy;

public class ParkingLotApplication {
    public static void main(String[] args) {
        ParkingLot lot = new ParkingLot("IOC Training Parking", new FirstAvailableSpotStrategy(), 30.0);
        ParkingFloor floor1 = new ParkingFloor(1);
        floor1.addSpot(new ParkingSpot("M1", 1, SpotType.MOTORCYCLE));
        floor1.addSpot(new ParkingSpot("C1", 1, SpotType.COMPACT));
        floor1.addSpot(new ParkingSpot("L1", 1, SpotType.LARGE));
        lot.addFloor(floor1);

        Vehicle car = new Vehicle("TN38AB1234", VehicleType.CAR);
        ParkingTicket ticket = lot.parkVehicle(car);
        System.out.println("Vehicle parked successfully!");
        System.out.println("Ticket: " + ticket.getTicketId());
        System.out.println("Vehicle: " + ticket.getVehicle().getLicensePlate());
        System.out.println("Spot: " + ticket.getSpot().getSpotId() + " | Floor: " + ticket.getSpot().getFloorNumber());
        System.out.println("Availability: " + lot.getAvailability());
        System.out.println("Demo complete. Call unparkVehicle(licensePlate) to exit and calculate fee.");
    }
}
