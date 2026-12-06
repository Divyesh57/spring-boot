package com.parkinglot.enums;

import java.util.List;

/**
 * Types of parking spots available in the facility, ordered by physical capacity.
 */
public enum SpotType {
    MOTORCYCLE(1),
    COMPACT(2),
    LARGE(3);

    private final int sizeRank;

    SpotType(int sizeRank) {
        this.sizeRank = sizeRank;
    }

    public int getSizeRank() {
        return sizeRank;
    }

    /**
     * Checks whether this spot type can accommodate the given vehicle type.
     *
     * @param vehicleType the vehicle type to evaluate
     * @return true if the vehicle fits in this spot type
     */
    public boolean canAccommodate(VehicleType vehicleType) {
        if (vehicleType == null) {
            return false;
        }
        return switch (vehicleType) {
            case MOTORCYCLE -> true;
            case CAR -> this == COMPACT || this == LARGE;
            case TRUCK -> this == LARGE;
        };
    }

    /**
     * Returns compatible spot types ordered from smallest (best-fit) to largest.
     *
     * @param vehicleType the vehicle type
     * @return immutable ordered list of compatible spot types
     */
    public static List<SpotType> compatibleSpotTypes(VehicleType vehicleType) {
        if (vehicleType == null) {
            return List.of();
        }
        return switch (vehicleType) {
            case MOTORCYCLE -> List.of(MOTORCYCLE, COMPACT, LARGE);
            case CAR -> List.of(COMPACT, LARGE);
            case TRUCK -> List.of(LARGE);
        };
    }
}
