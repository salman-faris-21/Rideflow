package com.example.driver.geo;

import com.example.driver.driver.geo.DriverGeoService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/drivers")
@RequiredArgsConstructor
public class DriverGeoController {

    private final DriverGeoService driverGeoService;

    @GetMapping("/nearby")
    public List<String> findNearbyDrivers(
            @RequestParam double longitude,
            @RequestParam double latitude,
            @RequestParam double radiusKm
    ) {
        return driverGeoService.findNearbyDrivers(
                longitude,
                latitude,
                radiusKm
        );
    }
}