package com.example.driver.driver.geo;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.data.redis.autoconfigure.DataRedisAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        classes = DriverGeoRedisIntegrationTest.RedisOnlyConfig.class,
        properties = {
                "spring.main.web-application-type=none",
                "spring.data.redis.host=localhost",
                "spring.data.redis.port=6379",
                "spring.data.redis.database=15"
        }
)
class DriverGeoRedisIntegrationTest {

    private static final double PICKUP_LONGITUDE = 77.5946;
    private static final double PICKUP_LATITUDE = 12.9716;

    @Autowired
    private DriverGeoService driverGeoService;

    private final String nearDriverId = "it-" + UUID.randomUUID();
    private final String fartherDriverId = "it-" + UUID.randomUUID();
    private final String outsideDriverId = "it-" + UUID.randomUUID();

    @AfterEach
    void removeTestDrivers() {
        driverGeoService.removeDriver(nearDriverId);
        driverGeoService.removeDriver(fartherDriverId);
        driverGeoService.removeDriver(outsideDriverId);
    }

    @Test
    void nearbySearchReturnsAvailableDriversInsideTheRadiusSortedByDistance() {
        driverGeoService.addOrUpdateDriverLocation(nearDriverId, PICKUP_LONGITUDE, 12.9750);
        driverGeoService.addOrUpdateDriverLocation(fartherDriverId, PICKUP_LONGITUDE, 13.0000);
        driverGeoService.addOrUpdateDriverLocation(outsideDriverId, PICKUP_LONGITUDE, 13.0800);

        List<String> nearby = driverGeoService.findNearbyDrivers(
                PICKUP_LONGITUDE, PICKUP_LATITUDE, 5.0);

        assertThat(nearby).containsExactly(nearDriverId, fartherDriverId);

        driverGeoService.removeDriver(nearDriverId);

        assertThat(driverGeoService.findNearbyDrivers(PICKUP_LONGITUDE, PICKUP_LATITUDE, 5.0))
                .containsExactly(fartherDriverId);
    }

    @SpringBootConfiguration
    @Import(DriverGeoService.class)
    @ImportAutoConfiguration(DataRedisAutoConfiguration.class)
    static class RedisOnlyConfig {
    }
}
