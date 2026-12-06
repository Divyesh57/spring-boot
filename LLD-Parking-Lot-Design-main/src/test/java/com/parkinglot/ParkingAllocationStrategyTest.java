package com.parkinglot;

import com.parkinglot.enums.SpotType;
import com.parkinglot.enums.VehicleType;
import com.parkinglot.factory.VehicleFactory;
import com.parkinglot.model.ParkingFloor;
import com.parkinglot.model.ParkingSpot;
import com.parkinglot.model.Vehicle;
import com.parkinglot.strategy.BestFitSpotStrategy;
import com.parkinglot.strategy.NearestAvailableSpotStrategy;
import com.parkinglot.strategy.ParkingAllocationStrategy;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class ParkingAllocationStrategyTest {

    @Test
    void nearestStrategySelectsEarliestCompatibleSpotOnLowestFloor() {
        ParkingFloor floor1 = new ParkingFloor(1);
        floor1.addSpot("F1-L1", SpotType.LARGE);
        floor1.addSpot("F1-M1", SpotType.MOTORCYCLE);

        ParkingFloor floor2 = new ParkingFloor(2);
        floor2.addSpot("F2-M1", SpotType.MOTORCYCLE);

        ParkingAllocationStrategy strategy = new NearestAvailableSpotStrategy();
        Vehicle motorcycle = VehicleFactory.createVehicle(VehicleType.MOTORCYCLE, "KA05MN1000");

        Optional<ParkingSpot> chosen = strategy.allocateSpot(List.of(floor1, floor2), motorcycle);
        assertTrue(chosen.isPresent());
        // Nearest strategy picks F1-L1 because it is registered first on Floor 1
        assertEquals("F1-L1", chosen.get().getSpotId());
    }

    @Test
    void bestFitStrategyPreservesLargeSpotsAndSelectsSmallestCompatibleSpot() {
        ParkingFloor floor1 = new ParkingFloor(1);
        floor1.addSpot("F1-L1", SpotType.LARGE);

        ParkingFloor floor2 = new ParkingFloor(2);
        floor2.addSpot("F2-M1", SpotType.MOTORCYCLE);

        ParkingAllocationStrategy strategy = new BestFitSpotStrategy();
        Vehicle motorcycle = VehicleFactory.createVehicle(VehicleType.MOTORCYCLE, "KA05MN2000");

        Optional<ParkingSpot> chosen = strategy.allocateSpot(List.of(floor1, floor2), motorcycle);
        assertTrue(chosen.isPresent());
        // Best-fit prefers MOTORCYCLE spot (F2-M1) over LARGE spot (F1-L1)
        assertEquals("F2-M1", chosen.get().getSpotId());
    }

    @Test
    void bestFitFallsBackToLargerCompatibleSpotWhenExactSpotIsUnavailable() {
        ParkingFloor floor1 = new ParkingFloor(1);
        floor1.addSpot("F1-L1", SpotType.LARGE);

        ParkingAllocationStrategy strategy = new BestFitSpotStrategy();
        Vehicle car = VehicleFactory.createVehicle(VehicleType.CAR, "KA05CA3000");

        Optional<ParkingSpot> chosen = strategy.allocateSpot(List.of(floor1), car);
        assertTrue(chosen.isPresent());
        assertEquals("F1-L1", chosen.get().getSpotId());
    }
}
