package com.example.driver.driver.scheduler;

import com.example.driver.driver.DriverRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class DriverLocationSyncScheduler {

    private static final String LOCATION_KEY = "drivers:locations";

    private final StringRedisTemplate redisTemplate;
    private final DriverRepository driverRepository;

    @Scheduled(fixedRate = 30000)
    @Transactional
    public void syncDriverLocations() {

        Set<String> driverIds = redisTemplate.opsForZSet()
                .range(LOCATION_KEY, 0, -1);

        if (driverIds == null || driverIds.isEmpty()) {
            return;
        }

        for (String driverId : driverIds) {

            List<Point> locations = redisTemplate.opsForGeo()
                    .position(LOCATION_KEY, driverId);

            if (locations == null || locations.isEmpty()
                    || locations.get(0) == null) {
                continue;
            }

            Point point = locations.get(0);

            driverRepository.updateLocation(
                    UUID.fromString(driverId),
                    point.getY(), // Latitude
                    point.getX(), // Longitude
                    LocalDateTime.now()
            );
        }

        System.out.println("Driver locations synced to PostgreSQL");
    }
}