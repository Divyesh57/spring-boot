package com.parkinglot.strategy;

import com.parkinglot.model.ParkingFloor;
import com.parkinglot.model.ParkingSpot;
import com.parkinglot.model.Vehicle;

import java.util.List;
import java.util.Optional;

/**
 * Strategy interface for selecting an available compatible parking spot across floors.
 */
public interface ParkingAllocationStrategy {
    /**
     * Finds an available spot compatible with the given vehicle.
     *
     * @param floors  ordered list of floors in the parking lot
     * @param vehicle the incoming vehicle
     * @return an Optional containing the selected ParkingSpot, or empty if lot is full for this vehicle
     */
    Optional<ParkingSpot> allocateSpot(List<ParkingFloor> floors, Vehicle vehicle);

    String getStrategyName();
}
