package com.ioc.day9.parking.strategy;
import com.ioc.day9.parking.model.ParkingFloor;
import com.ioc.day9.parking.model.ParkingSpot;
import com.ioc.day9.parking.model.Vehicle;
import java.util.List;
import java.util.Optional;

public interface SpotAssignmentStrategy {
    Optional<ParkingSpot> findSpot(List<ParkingFloor> floors, Vehicle vehicle);
}
