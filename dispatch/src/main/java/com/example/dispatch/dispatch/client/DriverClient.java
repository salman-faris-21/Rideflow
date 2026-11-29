package com.example.dispatch.dispatch.client;


import com.example.dispatch.dispatch.dto.DriverResponseDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.UUID;

@FeignClient(name = "driver-service", url = "${driver.service.url}")
public interface DriverClient {

    @GetMapping("/api/drivers/available")
    List<DriverResponseDto> getAvailableDrivers();
    @PatchMapping("/api/drivers/{driverId}/reserve")
    void reserveDriver(@PathVariable UUID driverId);
    @PatchMapping("/api/drivers/{driverId}/release")
    void releaseDriver(@PathVariable UUID driverId);
    @PatchMapping("/api/drivers/{driverId}/busy")
    void markDriverBusy(@PathVariable UUID driverId);
    @PatchMapping("/api/drivers/{driverId}/available")
    void markDriverAvailable(@PathVariable UUID driverId);
    @GetMapping("/api/drivers/nearby")
    List<String> findNearbyDrivers(
            @RequestParam("longitude") double longitude,
            @RequestParam("latitude") double latitude,
            @RequestParam("radiusKm") double radiusKm
    );
    @GetMapping("/api/drivers/{id}")
    DriverResponseDto getDriverById(@PathVariable("id") UUID id);

}