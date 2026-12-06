package com.parkinglot.strategy;

import com.parkinglot.model.ParkingFloor;
import com.parkinglot.model.ParkingSpot;
import com.parkinglot.model.Vehicle;

import java.util.List;
import java.util.Optional;

/**
 * Allocates the first available compatible parking spot starting from the lowest floor
 * and earliest registered spot on that floor.
 */
public class NearestAvailableSpotStrategy implements ParkingAllocationStrategy {

    @Override
    public Optional<ParkingSpot> allocateSpot(List<ParkingFloor> floors, Vehicle vehicle) {
        if (floors == null || vehicle == null) {
            return Optional.empty();
        }
        for (ParkingFloor floor : floors) {
            Optional<ParkingSpot> spot = floor.findNearestCompatibleSpot(vehicle.getVehicleType());
            if (spot.isPresent()) {
                return spot;
            }
        }
        return Optional.empty();
    }

    @Override
    public String getStrategyName() {
        return "Nearest Available Spot";
    }
}
