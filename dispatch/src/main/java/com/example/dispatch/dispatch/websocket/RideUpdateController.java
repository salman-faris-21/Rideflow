package com.example.dispatch.dispatch.websocket;

import com.example.dispatch.dispatch.dto.DriverLocationUpdate;
import com.example.dispatch.dispatch.dto.RideTrackingDto;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/dispatches")
@RequiredArgsConstructor
public class RideUpdateController {

    private final RideLocationFanout rideLocationFanout;

    @GetMapping("/rides/{rideId}")
    public RideTrackingDto tracking(@PathVariable UUID rideId) {
        return rideLocationFanout.tracking(rideId);
    }

    @PostMapping("/locations")
    public ResponseEntity<Void> location(@RequestBody DriverLocationUpdate update) {
        rideLocationFanout.publishLocation(update.getDriverId(), update.getLatitude(), update.getLongitude());
        return ResponseEntity.accepted().build();
    }
}
