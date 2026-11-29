package com.example.driver.driver;

import com.example.driver.driver.dto.DriverAvailabilityRequestDto;
import com.example.driver.driver.dto.DriverLocationRequestDto;
import com.example.driver.driver.dto.DriverRequestDto;
import com.example.driver.driver.dto.DriverResponseDto;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/drivers")
@RequiredArgsConstructor
public class DriverController {

    private final DriverService driverService;

    @PostMapping
    public ResponseEntity<DriverResponseDto> registerDriver(
            @RequestBody DriverRequestDto driverRequestDto) {

        DriverResponseDto response =
                driverService.registerDriver(driverRequestDto);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{driverId}")
    public ResponseEntity<DriverResponseDto> getDriverById(
            @PathVariable UUID driverId) {

        DriverResponseDto response =
                driverService.getDriverById(driverId);

        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{driverId}/availability")
    public ResponseEntity<Void> updateAvailability(
            @PathVariable UUID driverId,
            @RequestBody DriverAvailabilityRequestDto requestDto) {

        driverService.updateAvailability(driverId, requestDto);

        return ResponseEntity.noContent().build();
    }
    @PatchMapping("/{driverId}/location")
    public ResponseEntity<Void> updateLocation(
            @PathVariable UUID driverId,
            @RequestBody DriverLocationRequestDto requestDto) {

        driverService.updateLocation(driverId, requestDto);

        return ResponseEntity.noContent().build();
    }
    @GetMapping("/available")
    public ResponseEntity<List<DriverResponseDto>> getAvailableDrivers() {

        return ResponseEntity.ok(driverService.getAvailableDrivers());
    }
    @PatchMapping("/{driverId}/reserve")
    public ResponseEntity<Void> reserveDriver(@PathVariable UUID driverId) {

        boolean reserved = driverService.reserveDriver(driverId);

        if (!reserved) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }

        return ResponseEntity.noContent().build();
    }
    @PatchMapping("/{driverId}/release")
    public ResponseEntity<Void> releaseDriver(@PathVariable UUID driverId) {

        driverService.releaseDriver(driverId);

        return ResponseEntity.noContent().build();
    }
    @PatchMapping("/{driverId}/busy")
    public ResponseEntity<Void> markDriverBusy(@PathVariable UUID driverId) {
        driverService.markDriverBusy(driverId);
        return ResponseEntity.noContent().build();
    }
    @PatchMapping("/{driverId}/available")
    public ResponseEntity<Void> markDriverAvailable(@PathVariable UUID driverId) {
        driverService.markDriverAvailable(driverId);
        return ResponseEntity.noContent().build();
    }

}