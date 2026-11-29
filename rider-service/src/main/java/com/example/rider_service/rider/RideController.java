package com.example.rider_service.rider;


import com.example.rider_service.rider.dto.RideRequestDto;
import com.example.rider_service.rider.dto.RideResponseDto;
import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class RideController {

    private final RideService rideService;

    // Request a new ride
    @PostMapping("/rides")
    public ResponseEntity<RideResponseDto> createRide(
            @RequestBody RideRequestDto rideRequestDto) {

        RideResponseDto ride = rideService.createRide(rideRequestDto);

        return ResponseEntity.status(201).body(ride);
    }

    // Get ride by ID
    @GetMapping("/rides/{rideId}")
    public ResponseEntity<RideResponseDto> getRideById(
            @PathVariable UUID rideId) {

        RideResponseDto ride = rideService.getRideById(rideId);

        return ResponseEntity.ok(ride);
    }

    // Get all rides for a rider
    @GetMapping("/riders/{riderId}/rides")
    public ResponseEntity<List<RideResponseDto>> getRidesByRiderId(
            @PathVariable UUID riderId) {

        List<RideResponseDto> rides =
                rideService.getRidesByRiderId(riderId);

        return ResponseEntity.ok(rides);
    }

    // Get active ride for a rider
    @GetMapping("/riders/{riderId}/rides/active")
    public ResponseEntity<RideResponseDto> getActiveRide(
            @PathVariable UUID riderId) {

        RideResponseDto ride = rideService.getActiveRide(riderId);

        return ResponseEntity.ok(ride);
    }

    // Cancel a ride
    @PatchMapping("/rides/{rideId}/cancel")
    public ResponseEntity<RideResponseDto> cancelRide(
            @PathVariable UUID rideId) {

        RideResponseDto ride = rideService.cancelRide(rideId);

        return ResponseEntity.ok(ride);
    }
    @PatchMapping("/{rideId}/assign")
    public ResponseEntity<Void> assignRide(@PathVariable UUID rideId) {
        rideService.assignRide(rideId);
        return ResponseEntity.noContent().build();
    }
    @PatchMapping("/{rideId}/start")
    public ResponseEntity<Void> startRide(@PathVariable UUID rideId) {
        rideService.startRide(rideId);
        return ResponseEntity.noContent().build();
    }
    @PatchMapping("/{rideId}/complete")
    public ResponseEntity<Void> completeRide(@PathVariable UUID rideId) {
        rideService.completeRide(rideId);
        return ResponseEntity.noContent().build();
    }
    @PatchMapping("/{rideId}/fail")
    public ResponseEntity<Void> failRide(@PathVariable UUID rideId) {
        rideService.failRide(rideId);
        return ResponseEntity.noContent().build();
    }
    @PatchMapping("/{rideId}/cancel-status")
    public ResponseEntity<Void> cancelRideStatus(@PathVariable UUID rideId) {
        rideService.cancelRideStatus(rideId);
        return ResponseEntity.noContent().build();
    }

}