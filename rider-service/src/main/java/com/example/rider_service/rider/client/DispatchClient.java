package com.example.rider_service.rider.client;

import com.example.rider_service.rider.dto.DispatchRequestDto;
import com.example.rider_service.rider.dto.DispatchResponseDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.UUID;

@FeignClient(name = "dispatch-service", url = "${dispatch.service.url}")
public interface DispatchClient {

    @PostMapping("/api/dispatches/start")
    DispatchResponseDto startDispatch(@RequestBody DispatchRequestDto requestDto);

    @PatchMapping("/api/dispatches/{rideId}/cancel")
    void cancelRide(@PathVariable UUID rideId);
}