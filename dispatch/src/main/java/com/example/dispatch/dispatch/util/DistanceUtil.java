package com.example.dispatch.dispatch.util;

import com.example.dispatch.dispatch.dto.DriverResponseDto;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public class DistanceUtil {

    private static final double EARTH_RADIUS_KM = 6371;

    public static double calculateDistance(
            double lat1, double lon1,
            double lat2, double lon2) {

        double latDistance = Math.toRadians(lat2 - lat1);
        double lonDistance = Math.toRadians(lon2 - lon1);

        double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
                + Math.cos(Math.toRadians(lat1))
                * Math.cos(Math.toRadians(lat2))
                * Math.sin(lonDistance / 2)
                * Math.sin(lonDistance / 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return EARTH_RADIUS_KM * c;
    }
    public static DriverResponseDto findNearestDriver(
            double pickupLatitude,
            double pickupLongitude,
            List<DriverResponseDto> drivers,
            Set<UUID> excludedDriverIds) {

        DriverResponseDto nearestDriver = null;
        double minimumDistance = Double.MAX_VALUE;

        for (DriverResponseDto driver : drivers) {

            // Skip drivers already attempted
            if (excludedDriverIds.contains(driver.getId())) {
                continue;
            }

            // Skip drivers without location
            if (driver.getLatitude() == null
                    || driver.getLongitude() == null) {
                continue;
            }

            double distance = calculateDistance(
                    pickupLatitude,
                    pickupLongitude,
                    driver.getLatitude(),
                    driver.getLongitude()
            );

            if (distance < minimumDistance) {
                minimumDistance = distance;
                nearestDriver = driver;
            }
        }

        return nearestDriver;
    }

}