package com.parkinglot;

import com.parkinglot.enums.SpotType;
import com.parkinglot.enums.VehicleType;
import com.parkinglot.exception.IncompatibleVehicleException;
import com.parkinglot.exception.InvalidVehicleException;
import com.parkinglot.exception.SpotNotAvailableException;
import com.parkinglot.factory.VehicleFactory;
import com.parkinglot.model.ParkingSpot;
import com.parkinglot.model.Vehicle;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ParkingSpotAndCompatibilityTest {

    @Test
    void spotCompatibilityMatrixMatchesVehicleSizes() {
        assertTrue(SpotType.MOTORCYCLE.canAccommodate(VehicleType.MOTORCYCLE));
        assertFalse(SpotType.MOTORCYCLE.canAccommodate(VehicleType.CAR));
        assertFalse(SpotType.MOTORCYCLE.canAccommodate(VehicleType.TRUCK));

        assertTrue(SpotType.COMPACT.canAccommodate(VehicleType.MOTORCYCLE));
        assertTrue(SpotType.COMPACT.canAccommodate(VehicleType.CAR));
        assertFalse(SpotType.COMPACT.canAccommodate(VehicleType.TRUCK));

        assertTrue(SpotType.LARGE.canAccommodate(VehicleType.MOTORCYCLE));
        assertTrue(SpotType.LARGE.canAccommodate(VehicleType.CAR));
        assertTrue(SpotType.LARGE.canAccommodate(VehicleType.TRUCK));
    }

    @Test
    void assigningCarToMotorcycleSpotThrowsIncompatibleVehicleException() {
        ParkingSpot motoSpot = new ParkingSpot("F1-M1", 1, SpotType.MOTORCYCLE);
        Vehicle car = VehicleFactory.createVehicle(VehicleType.CAR, "TN01AB1234");

        assertThrows(IncompatibleVehicleException.class, () -> motoSpot.assignVehicle(car));
        assertTrue(motoSpot.isAvailable());
    }

    @Test
    void assigningTruckToCompactSpotThrowsIncompatibleVehicleException() {
        ParkingSpot compactSpot = new ParkingSpot("F1-C1", 1, SpotType.COMPACT);
        Vehicle truck = VehicleFactory.createVehicle(VehicleType.TRUCK, "TN01TR9999");

        assertThrows(IncompatibleVehicleException.class, () -> compactSpot.assignVehicle(truck));
        assertTrue(compactSpot.isAvailable());
    }

    @Test
    void assigningVehicleToOccupiedSpotThrowsSpotNotAvailableException() {
        ParkingSpot compactSpot = new ParkingSpot("F1-C1", 1, SpotType.COMPACT);
        Vehicle firstCar = VehicleFactory.createVehicle(VehicleType.CAR, "KA01AA1111");
        Vehicle secondCar = VehicleFactory.createVehicle(VehicleType.CAR, "KA01BB2222");

        compactSpot.assignVehicle(firstCar);
        assertFalse(compactSpot.isAvailable());

        assertThrows(SpotNotAvailableException.class, () -> compactSpot.assignVehicle(secondCar));
        assertEquals(firstCar, compactSpot.getParkedVehicle().orElseThrow());
    }

    @Test
    void blankLicensePlateThrowsInvalidVehicleException() {
        assertThrows(InvalidVehicleException.class, () -> VehicleFactory.createVehicle(VehicleType.CAR, "   "));
    }
}
