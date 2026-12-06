package com.parkinglot.strategy;

import com.parkinglot.enums.SpotType;
import com.parkinglot.model.ParkingFloor;
import com.parkinglot.model.ParkingSpot;
import com.parkinglot.model.Vehicle;

import java.util.List;
import java.util.Optional;

/**
 * Allocates the smallest compatible spot type across floors first (best-fit),
 * preserving larger spots for larger vehicles.
 */
public class BestFitSpotStrategy implements ParkingAllocationStrategy {

    @Override
    public Optional<ParkingSpot> allocateSpot(List<ParkingFloor> floors, Vehicle vehicle) {
        if (floors == null || vehicle == null) {
            return Optional.empty();
        }
        List<SpotType> preferredTypes = SpotType.compatibleSpotTypes(vehicle.getVehicleType());
        for (SpotType spotType : preferredTypes) {
            for (ParkingFloor floor : floors) {
                Optional<ParkingSpot> spot = floor.findFirstAvailableSpot(spotType);
                if (spot.isPresent()) {
                    return spot;
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public String getStrategyName() {
        return "Best-Fit Spot";
    }
}
