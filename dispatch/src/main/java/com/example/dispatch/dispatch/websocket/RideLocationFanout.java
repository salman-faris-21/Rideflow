package com.example.dispatch.dispatch.websocket;

import com.example.dispatch.dispatch.AttemptStatus;
import com.example.dispatch.dispatch.Dispatch;
import com.example.dispatch.dispatch.DispatchRepository;
import com.example.dispatch.dispatch.DispatchStatus;
import com.example.dispatch.dispatch.attempts.DispatchAttempt;
import com.example.dispatch.dispatch.attempts.DispatchAttemptRepository;
import com.example.dispatch.dispatch.dto.RideTrackingDto;
import com.example.dispatch.dispatch.dto.RideUpdate;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RideLocationFanout {

    private static final EnumSet<DispatchStatus> CLOSED = EnumSet.of(
            DispatchStatus.COMPLETED,
            DispatchStatus.CANCELLED,
            DispatchStatus.FAILED
    );

    private final DispatchRepository dispatchRepository;
    private final DispatchAttemptRepository dispatchAttemptRepository;
    private final RideUpdatePublisher rideUpdatePublisher;

    public void publishLocation(UUID driverId, Double latitude, Double longitude) {
        List<DispatchAttempt> attempts = dispatchAttemptRepository.findByDriverIdAndStatusIn(
                driverId,
                List.of(AttemptStatus.OFFERED, AttemptStatus.ACCEPTED)
        );

        for (DispatchAttempt attempt : attempts) {
            Dispatch dispatch = dispatchRepository.findById(attempt.getDispatchId()).orElse(null);
            if (dispatch == null || CLOSED.contains(dispatch.getStatus())) {
                continue;
            }
            rideUpdatePublisher.publish(new RideUpdate(
                    dispatch.getRideId(),
                    null,
                    driverId,
                    latitude,
                    longitude
            ));
        }
    }

    public RideTrackingDto tracking(UUID rideId) {
        Dispatch dispatch = dispatchRepository.findByRideId(rideId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Dispatch not found"));

        RideTrackingDto dto = new RideTrackingDto();
        dto.setDispatchId(dispatch.getId());
        dto.setRideId(dispatch.getRideId());
        dto.setDispatchStatus(dispatch.getStatus());

        DispatchAttempt current = currentAttempt(dispatch.getId());
        if (current != null) {
            dto.setDriverId(current.getDriverId());
            dto.setAttemptStatus(current.getStatus());
        }
        return dto;
    }

    private DispatchAttempt currentAttempt(UUID dispatchId) {
        List<DispatchAttempt> accepted = dispatchAttemptRepository.findByDispatchIdAndStatus(
                dispatchId, AttemptStatus.ACCEPTED);
        if (!accepted.isEmpty()) {
            return accepted.get(0);
        }
        List<DispatchAttempt> offered = dispatchAttemptRepository.findByDispatchIdAndStatus(
                dispatchId, AttemptStatus.OFFERED);
        if (!offered.isEmpty()) {
            return offered.get(0);
        }
        return null;
    }
}
