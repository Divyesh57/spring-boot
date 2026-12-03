package com.ioc.day9.parking;

import com.ioc.day9.parking.enums.*;
import com.ioc.day9.parking.model.*;
import com.ioc.day9.parking.service.ParkingLot;
import com.ioc.day9.parking.strategy.FirstAvailableSpotStrategy;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ParkingLotTest {
    private ParkingLot createLot() {
        ParkingLot lot = new ParkingLot("Test Lot", new FirstAvailableSpotStrategy(), 20);
        ParkingFloor floor = new ParkingFloor(1);
        floor.addSpot(new ParkingSpot("M1", 1, SpotType.MOTORCYCLE));
        floor.addSpot(new ParkingSpot("C1", 1, SpotType.COMPACT));
        floor.addSpot(new ParkingSpot("L1", 1, SpotType.LARGE));
        lot.addFloor(floor);
        return lot;
    }
    @Test void parksCarInCompatibleSpotAndCreatesTicket() {
        ParkingLot lot = createLot();
        ParkingTicket ticket = lot.parkVehicle(new Vehicle("tn01aa1234", VehicleType.CAR));
        assertEquals("C1", ticket.getSpot().getSpotId());
        assertTrue(ticket.isActive());
        assertEquals(1, lot.getActiveVehicleCount());
    }
    @Test void rejectsDuplicateVehicleEntry() {
        ParkingLot lot = createLot();
        lot.parkVehicle(new Vehicle("TN01AA1234", VehicleType.CAR));
        assertThrows(IllegalStateException.class,
            () -> lot.parkVehicle(new Vehicle("tn01aa1234", VehicleType.CAR)));
    }
    @Test void releasesSpotOnExit() {
        ParkingLot lot = createLot();
        lot.parkVehicle(new Vehicle("TN01AA1234", VehicleType.CAR));
        lot.unparkVehicle("tn01aa1234");
        assertEquals(0, lot.getActiveVehicleCount());
        assertEquals(1L, lot.getAvailability().get("COMPACT"));
    }
    @Test void rejectsWhenNoCompatibleSpotExists() {
        ParkingLot lot = new ParkingLot("Empty", new FirstAvailableSpotStrategy(), 10);
        assertThrows(IllegalStateException.class,
            () -> lot.parkVehicle(new Vehicle("TN01AA1234", VehicleType.TRUCK)));
    }
}
