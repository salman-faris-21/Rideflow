package com.example.driver.driver.geo;

import lombok.RequiredArgsConstructor;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.GeoResult;
import org.springframework.data.geo.GeoResults;
import org.springframework.data.geo.Metrics;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DriverGeoService {

    private static final String GEO_KEY = "drivers:geo:available";
    private static final String LOCATION_KEY = "drivers:locations";

    private final StringRedisTemplate redisTemplate;

    public void addOrUpdateDriverLocation(
            String driverId,
            double longitude,
            double latitude
    ) {
        redisTemplate.opsForGeo().add(
                GEO_KEY,
                new Point(longitude, latitude),
                driverId
        );
    }

    public void updateLatestLocation(
            String driverId,
            double latitude,
            double longitude
    ) {
        redisTemplate.opsForGeo().add(
                LOCATION_KEY,
                new Point(longitude, latitude),
                driverId
        );
    }

    public void removeDriver(String driverId) {
        redisTemplate.opsForZSet().remove(
                GEO_KEY,
                driverId
        );
    }

    public List<String> findNearbyDrivers(
            double longitude,
            double latitude,
            double radiusKm
    ) {
        GeoResults<RedisGeoCommands.GeoLocation<String>> results =
                redisTemplate.opsForGeo().radius(
                        GEO_KEY,
                        new org.springframework.data.geo.Circle(
                                new Point(longitude, latitude),
                                new Distance(radiusKm, Metrics.KILOMETERS)
                        ),
                        RedisGeoCommands.GeoRadiusCommandArgs
                                .newGeoRadiusArgs()
                                .includeDistance()
                                .sortAscending()
                                .limit(50)
                );

        if (results == null) {
            return List.of();
        }

        return results.getContent()
                .stream()
                .map(GeoResult::getContent)
                .map(RedisGeoCommands.GeoLocation::getName)
                .toList();
    }
}