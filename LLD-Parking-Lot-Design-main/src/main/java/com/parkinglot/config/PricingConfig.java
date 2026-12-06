package com.parkinglot.config;

import com.parkinglot.enums.VehicleType;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Properties;

/**
 * Holds configurable hourly parking rates per VehicleType.
 * Loads defaults from classpath pricing.properties or accepts custom rate maps.
 */
public class PricingConfig {
    private static final String DEFAULT_RESOURCE = "/pricing.properties";
    private final Map<VehicleType, BigDecimal> hourlyRates;

    public PricingConfig(Map<VehicleType, BigDecimal> hourlyRates) {
        if (hourlyRates == null || hourlyRates.isEmpty()) {
            throw new IllegalArgumentException("Hourly rates map must not be null or empty.");
        }
        EnumMap<VehicleType, BigDecimal> validated = new EnumMap<>(VehicleType.class);
        for (VehicleType type : VehicleType.values()) {
            BigDecimal rate = hourlyRates.get(type);
            if (rate == null || rate.compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException("Hourly rate for " + type + " must be non-null and >= 0.");
            }
            validated.put(type, rate);
        }
        this.hourlyRates = Collections.unmodifiableMap(validated);
    }

    /**
     * Loads pricing configuration from pricing.properties on the classpath.
     */
    public static PricingConfig fromDefaultResource() {
        Properties props = new Properties();
        try (InputStream in = PricingConfig.class.getResourceAsStream(DEFAULT_RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("Pricing configuration resource not found: " + DEFAULT_RESOURCE);
            }
            props.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load pricing configuration from " + DEFAULT_RESOURCE, e);
        }

        EnumMap<VehicleType, BigDecimal> rates = new EnumMap<>(VehicleType.class);
        for (VehicleType type : VehicleType.values()) {
            String key = "rate." + type.name();
            String value = props.getProperty(key);
            if (value == null || value.isBlank()) {
                throw new IllegalStateException("Missing property '" + key + "' in " + DEFAULT_RESOURCE);
            }
            rates.put(type, new BigDecimal(value.trim()));
        }
        return new PricingConfig(rates);
    }

    public BigDecimal getHourlyRate(VehicleType vehicleType) {
        if (vehicleType == null) {
            throw new IllegalArgumentException("Vehicle type must not be null.");
        }
        BigDecimal rate = hourlyRates.get(vehicleType);
        if (rate == null) {
            throw new IllegalStateException("No hourly rate configured for " + vehicleType);
        }
        return rate;
    }

    public Map<VehicleType, BigDecimal> getAllRates() {
        return hourlyRates;
    }
}
