package com.ioc.day9.parking.strategy;
import com.ioc.day9.parking.model.*;
import java.util.List;
import java.util.Optional;

public class FirstAvailableSpotStrategy implements SpotAssignmentStrategy {
    @Override public Optional<ParkingSpot> findSpot(List<ParkingFloor> floors, Vehicle vehicle) {
        return floors.stream().sorted((a,b) -> Integer.compare(a.getFloorNumber(), b.getFloorNumber()))
            .map(floor -> floor.findAvailableSpot(vehicle)).filter(Optional::isPresent)
            .map(Optional::get).findFirst();
    }
}
