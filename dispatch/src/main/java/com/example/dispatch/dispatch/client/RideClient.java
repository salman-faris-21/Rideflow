package com.example.dispatch.dispatch.client;


import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.UUID;

@FeignClient(name = "ride-service", url = "${ride.service.url}")

public interface RideClient {

    @PatchMapping("/api/rides/{rideId}/assign")
    void assignRide(@PathVariable UUID rideId);
    @PatchMapping("/api/rides/{rideId}/complete")
    void completeRide(@PathVariable UUID rideId);
    @PatchMapping("/api/rides/{rideId}/fail")
    void failRide(@PathVariable UUID rideId);
    @PatchMapping("/api/rides/{rideId}/cancel-status")
    void cancelRideStatus(@PathVariable UUID rideId);
    @PatchMapping("/api/rides/{rideId}/start")
    void startRide(@PathVariable UUID rideId);


}