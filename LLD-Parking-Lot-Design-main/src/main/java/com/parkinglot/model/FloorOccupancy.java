package com.parkinglot.model;

import com.parkinglot.enums.SpotType;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * Immutable snapshot of availability and occupancy metrics for a single parking floor.
 */
public class FloorOccupancy {
    private final int floorNumber;
    private final Map<SpotType, Integer> totalByType;
    private final Map<SpotType, Integer> availableByType;

    public FloorOccupancy(
            int floorNumber,
            Map<SpotType, Integer> totalByType,
            Map<SpotType, Integer> availableByType) {
        this.floorNumber = floorNumber;
        this.totalByType = Collections.unmodifiableMap(new EnumMap<>(totalByType));
        this.availableByType = Collections.unmodifiableMap(new EnumMap<>(availableByType));
    }

    public int getFloorNumber() {
        return floorNumber;
    }

    public int getTotalSpots(SpotType spotType) {
        return totalByType.getOrDefault(spotType, 0);
    }

    public int getAvailableSpots(SpotType spotType) {
        return availableByType.getOrDefault(spotType, 0);
    }

    public int getOccupiedSpots(SpotType spotType) {
        return getTotalSpots(spotType) - getAvailableSpots(spotType);
    }

    public int getTotalSpots() {
        return totalByType.values().stream().mapToInt(Integer::intValue).sum();
    }

    public int getAvailableSpots() {
        return availableByType.values().stream().mapToInt(Integer::intValue).sum();
    }

    public int getOccupiedSpots() {
        return getTotalSpots() - getAvailableSpots();
    }
}
