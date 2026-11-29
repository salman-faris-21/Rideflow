package com.example.dispatch.dispatch;

import com.example.dispatch.dispatch.dto.DispatchRequestDto;
import com.example.dispatch.dispatch.dto.DispatchResponseDto;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/dispatches")
@RequiredArgsConstructor
public class DispatchController {

    private final DispatchService dispatchService;

    @PostMapping("/start")
    public ResponseEntity<DispatchResponseDto> startDispatch(
            @RequestBody DispatchRequestDto requestDto) {

        DispatchResponseDto response = dispatchService.startDispatch(requestDto);

        return ResponseEntity.ok(response);
    }
    @PostMapping("/{dispatchId}/attempts/{attemptId}/accept")
    public ResponseEntity<Void> acceptAttempt(
            @PathVariable UUID dispatchId,
            @PathVariable UUID attemptId) {

        dispatchService.acceptAttempt(dispatchId, attemptId);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{dispatchId}/attempts/{attemptId}/reject")
    public ResponseEntity<Void> rejectAttempt(
            @PathVariable UUID dispatchId,
            @PathVariable UUID attemptId) {

        dispatchService.rejectAttempt(dispatchId, attemptId);
        return ResponseEntity.ok().build();
    }
    @PatchMapping("/{rideId}/complete")
    public ResponseEntity<Void> completeRide(@PathVariable UUID rideId) {
        dispatchService.completeRide(rideId);
        return ResponseEntity.noContent().build();
    }
    @PatchMapping("/{rideId}/cancel")
    public ResponseEntity<Void> cancelRide(@PathVariable UUID rideId) {
        dispatchService.cancelRide(rideId);
        return ResponseEntity.noContent().build();
    }
    @PatchMapping("/{rideId}/start")
    public ResponseEntity<Void> startRide(@PathVariable UUID rideId) {
        dispatchService.startRide(rideId);
        return ResponseEntity.noContent().build();
    }
}