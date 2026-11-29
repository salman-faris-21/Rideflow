package com.example.dispatch.dispatch.impl;

import com.example.dispatch.dispatch.*;
import com.example.dispatch.dispatch.attempts.DispatchAttempt;
import com.example.dispatch.dispatch.attempts.DispatchAttemptRepository;
import com.example.dispatch.dispatch.dto.DispatchRequestDto;
import com.example.dispatch.dispatch.dto.DispatchResponseDto;
import com.example.dispatch.dispatch.dto.DriverResponseDto;
import com.example.dispatch.dispatch.client.DriverClient;
import com.example.dispatch.dispatch.util.DispatchCreator;
import com.example.dispatch.dispatch.util.DistanceUtil;

import com.example.dispatch.dispatch.workflow.WorkflowService;
import com.example.dispatch.dispatch.workflow.WorkflowStatus;
import com.example.dispatch.dispatch.workflow.WorkflowStep;
import feign.FeignException;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

import com.example.dispatch.dispatch.client.RideClient;
import com.example.dispatch.dispatch.dto.RideUpdate;
import com.example.dispatch.dispatch.websocket.RideUpdatePublisher;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DispatchServiceImpl implements DispatchService {

    private final DispatchRepository dispatchRepository;
    private final DriverClient driverClient;
    private final DispatchAttemptRepository dispatchAttemptRepository;
    private final RideClient rideClient;
    private final DispatchCreator dispatchCreator;
    private final WorkflowService workflowService;
    private final RideUpdatePublisher rideUpdatePublisher;


    @Override
    public DispatchResponseDto startDispatch(DispatchRequestDto requestDto) {

        // 1. Idempotency check
        Optional<Dispatch> existingDispatch =
                dispatchRepository.findByRideId(requestDto.getRideId());

        if (existingDispatch.isPresent()) {
            return mapToResponse(existingDispatch.get());
        }

        // 2. Create Dispatch
        Dispatch dispatch = dispatchCreator.createDispatch(requestDto);

        // 3. Create Workflow record
        workflowService.createWorkflow(
                dispatch.getRideId(),
                dispatch.getId()
        );

        try {

            findAndReserveDriver(dispatch);

            // No driver was successfully matched
            if (dispatch.getStatus() == DispatchStatus.FAILED) {

                workflowService.recordFailure(
                        dispatch.getId(),
                        "No eligible driver could be reserved"
                );
            }

            return mapToResponse(dispatch);

        } catch (RuntimeException ex) {

            workflowService.recordFailure(
                    dispatch.getId(),
                    ex.getMessage() != null
                            ? ex.getMessage()
                            : "Unexpected dispatch failure"
            );

            throw ex;
        }
    }


    private DriverResponseDto findNearestDriver(
            double pickupLatitude,
            double pickupLongitude,
            List<DriverResponseDto> drivers,
            Set<UUID> excludedDriverIds) {

        return DistanceUtil.findNearestDriver(
                pickupLatitude,
                pickupLongitude,
                drivers,
                excludedDriverIds
        );
    }

    private void reserveDriver(DriverResponseDto driver) {

        driverClient.reserveDriver(driver.getId());
    }

    private void createAttempt(Dispatch dispatch, DriverResponseDto driver) {
        LocalDateTime now = LocalDateTime.now();

        DispatchAttempt attempt = DispatchAttempt.builder()
                .dispatchId(dispatch.getId())
                .driverId(driver.getId())
                .status(AttemptStatus.OFFERED)
                .offeredAt(now)
                .expiresAt(now.plusSeconds(30))
                .build();

        dispatchAttemptRepository.save(attempt);
    }

    private void incrementAttemptCount(Dispatch dispatch) {

        dispatch.setAttemptCount(
                dispatch.getAttemptCount() + 1
        );

        dispatchRepository.save(dispatch);
    }

    private void markDispatchFailed(Dispatch dispatch) {
        dispatch.setStatus(DispatchStatus.FAILED);
        dispatchRepository.save(dispatch);

        rideClient.failRide(dispatch.getRideId());
        rideUpdatePublisher.publish(new RideUpdate(
                dispatch.getRideId(), "FAILED", null, null, null));
    }
    @Override
    @Transactional
    public void acceptAttempt(UUID dispatchId, UUID attemptId) {

        Dispatch dispatch = dispatchRepository.findById(dispatchId)
                .orElseThrow(() -> new RuntimeException("Dispatch not found"));

        DispatchAttempt attempt = dispatchAttemptRepository.findById(attemptId)
                .orElseThrow(() -> new RuntimeException("Dispatch attempt not found"));

        if (!attempt.getDispatchId().equals(dispatchId)) {
            throw new RuntimeException("Attempt does not belong to this dispatch");
        }

        if (attempt.getStatus() != AttemptStatus.OFFERED) {
            throw new RuntimeException("Attempt is no longer available for acceptance");
        }

        attempt.setStatus(AttemptStatus.ACCEPTED);
        attempt.setRespondedAt(LocalDateTime.now());

        dispatch.setStatus(DispatchStatus.ASSIGNED);
        dispatch.setCompletedAt(LocalDateTime.now());

        dispatchAttemptRepository.save(attempt);
        dispatchRepository.save(dispatch);
        driverClient.markDriverBusy(attempt.getDriverId());
        rideClient.assignRide(dispatch.getRideId());
        rideUpdatePublisher.publish(new RideUpdate(
                dispatch.getRideId(), "DRIVER_ASSIGNED", attempt.getDriverId(), null, null));
    }

    @Override
    @Transactional
    public void rejectAttempt(UUID dispatchId, UUID attemptId) {

        Dispatch dispatch = dispatchRepository.findById(dispatchId)
                .orElseThrow(() -> new RuntimeException("Dispatch not found"));

        DispatchAttempt attempt = dispatchAttemptRepository.findById(attemptId)
                .orElseThrow(() -> new RuntimeException("Dispatch attempt not found"));

        if (!attempt.getDispatchId().equals(dispatchId)) {
            throw new RuntimeException("Attempt does not belong to this dispatch");
        }

        if (attempt.getStatus() != AttemptStatus.OFFERED) {
            throw new RuntimeException("Attempt is no longer available for rejection");
        }

        attempt.setStatus(AttemptStatus.REJECTED);
        attempt.setRespondedAt(LocalDateTime.now());

        dispatchAttemptRepository.save(attempt);

        driverClient.releaseDriver(attempt.getDriverId());

        findAndReserveDriver(dispatch);
    }
    private void findAndReserveDriver(Dispatch dispatch) {

        Set<UUID> excludedDriverIds = new HashSet<>();

        List<DispatchAttempt> previousAttempts =
                dispatchAttemptRepository.findByDispatchId(dispatch.getId());

        for (DispatchAttempt attempt : previousAttempts) {
            excludedDriverIds.add(attempt.getDriverId());
        }

        // Retrieve nearby drivers from Redis GEO, already sorted by distance
        List<String> nearbyDriverIds =
                driverClient.findNearbyDrivers(
                        dispatch.getPickupLongitude(),
                        dispatch.getPickupLatitude(),
                        5.0
                );

        List<DriverResponseDto> drivers = nearbyDriverIds.stream()
                .map(driverId -> driverClient.getDriverById(UUID.fromString(driverId)))
                .toList();

        // Iterate directly through the GEO-sorted candidates
        for (DriverResponseDto nearestDriver : drivers) {

            if (excludedDriverIds.contains(nearestDriver.getId())) {
                continue;
            }

            try {

                // Checkpoint 1: Driver selected
                workflowService.updateCheckpoint(
                        dispatch.getId(),
                        WorkflowStep.DRIVER_SELECTED
                );

                // Reserve the driver
                driverClient.reserveDriver(nearestDriver.getId());

                // Checkpoint 2: Driver successfully reserved
                workflowService.updateCheckpoint(
                        dispatch.getId(),
                        WorkflowStep.DRIVER_RESERVED
                );

                // Create dispatch attempt
                createAttempt(dispatch, nearestDriver);
                incrementAttemptCount(dispatch);

                // Checkpoint 3: Attempt created
                workflowService.updateCheckpoint(
                        dispatch.getId(),
                        WorkflowStep.ATTEMPT_CREATED
                );

                // Checkpoint 4: Initial matching execution completed
                workflowService.updateCheckpoint(
                        dispatch.getId(),
                        WorkflowStep.MATCHING_COMPLETED
                );

                workflowService.transitionStatus(
                        dispatch.getId(),
                        WorkflowStatus.COMPLETED
                );

                return;

            } catch (FeignException.Conflict e) {

                excludedDriverIds.add(nearestDriver.getId());
            }
        }

        markDispatchFailed(dispatch);
    }
    @Override
    public void processExpiredAttempts() {

        List<DispatchAttempt> expiredAttempts =
                dispatchAttemptRepository.findByStatusAndExpiresAtBefore(
                        AttemptStatus.OFFERED,
                        LocalDateTime.now()
                );

        for (DispatchAttempt attempt : expiredAttempts) {

            LocalDateTime now = LocalDateTime.now();

            int updated = dispatchAttemptRepository.expireAttempt(
                    attempt.getId(),
                    AttemptStatus.OFFERED,
                    AttemptStatus.EXPIRED,
                    now
            );

            if (updated == 0) {
                continue;
            }

            driverClient.releaseDriver(attempt.getDriverId());

            Dispatch dispatch = dispatchRepository.findById(attempt.getDispatchId())
                    .orElseThrow(() -> new RuntimeException("Dispatch not found"));

            findAndReserveDriver(dispatch);
        }
    }
    @Transactional
    @Override
    public void completeRide(UUID rideId) {

        Dispatch dispatch = dispatchRepository.findByRideId(rideId)
                .orElseThrow(() -> new RuntimeException("Dispatch not found"));

        if (dispatch.getStatus() != DispatchStatus.ASSIGNED) {
            throw new RuntimeException("Ride is not currently assigned");
        }

        DispatchAttempt attempt = dispatchAttemptRepository
                .findByDispatchIdAndStatus(dispatch.getId(), AttemptStatus.ACCEPTED)
                .stream()
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Accepted attempt not found"));

        rideClient.completeRide(rideId);

        driverClient.markDriverAvailable(attempt.getDriverId());
        rideUpdatePublisher.publish(new RideUpdate(
                rideId, "COMPLETED", attempt.getDriverId(), null, null));

        dispatch.setStatus(DispatchStatus.COMPLETED);

        dispatchRepository.save(dispatch);
    }
    @Transactional
    @Override
    public void cancelRide(UUID rideId) {

        Dispatch dispatch = dispatchRepository.findByRideId(rideId)
                .orElseThrow(() -> new RuntimeException("Dispatch not found"));

        if (dispatch.getStatus() == DispatchStatus.COMPLETED
                || dispatch.getStatus() == DispatchStatus.CANCELLED
                || dispatch.getStatus() == DispatchStatus.FAILED) {
            throw new RuntimeException("Dispatch cannot be cancelled");
        }

        LocalDateTime now = LocalDateTime.now();

        // Find active attempts
        List<DispatchAttempt> activeAttempts = new ArrayList<>();

        activeAttempts.addAll(
                dispatchAttemptRepository.findByDispatchIdAndStatus(
                        dispatch.getId(), AttemptStatus.OFFERED));

        activeAttempts.addAll(
                dispatchAttemptRepository.findByDispatchIdAndStatus(
                        dispatch.getId(), AttemptStatus.ACCEPTED));

        // Cancel active attempts and release drivers
        for (DispatchAttempt attempt : activeAttempts) {

            if (attempt.getStatus() == AttemptStatus.OFFERED) {
                driverClient.releaseDriver(attempt.getDriverId());
            } else if (attempt.getStatus() == AttemptStatus.ACCEPTED) {
                driverClient.markDriverAvailable(attempt.getDriverId());
            }

            attempt.setStatus(AttemptStatus.CANCELLED);
            attempt.setRespondedAt(now);

            dispatchAttemptRepository.save(attempt);
        }

        // Update Ride Service
        rideClient.cancelRideStatus(rideId);
        rideUpdatePublisher.publish(new RideUpdate(
                rideId, "CANCELLED", null, null, null));

        // Update Dispatch
        dispatch.setStatus(DispatchStatus.CANCELLED);

        dispatchRepository.save(dispatch);
    }
    @Transactional
    @Override
    public void startRide(UUID rideId) {

        Dispatch dispatch = dispatchRepository.findByRideId(rideId)
                .orElseThrow(() -> new RuntimeException("Dispatch not found"));

        if (dispatch.getStatus() != DispatchStatus.ASSIGNED) {
            throw new RuntimeException("Ride is not currently assigned");
        }

        DispatchAttempt acceptedAttempt = dispatchAttemptRepository
                .findByDispatchIdAndStatus(dispatch.getId(), AttemptStatus.ACCEPTED)
                .stream()
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Accepted attempt not found"));

        // Delegate the actual ride state transition to Ride Service
        rideClient.startRide(rideId);
        rideUpdatePublisher.publish(new RideUpdate(
                rideId, "IN_PROGRESS", acceptedAttempt.getDriverId(), null, null));
    }
    private DispatchResponseDto mapToResponse(Dispatch dispatch) {
        return DispatchResponseDto.builder()
                .dispatchId(dispatch.getId())
                .rideId(dispatch.getRideId())
                .status(dispatch.getStatus())
                .attemptCount(dispatch.getAttemptCount())
                .startedAt(dispatch.getStartedAt())
                .completedAt(dispatch.getCompletedAt())
                .build();
    }
    @Override
    @Transactional
    public void recoverDispatch(UUID dispatchId) {

        Dispatch dispatch = dispatchRepository.findById(dispatchId)
                .orElseThrow(() -> new RuntimeException("Dispatch not found"));

        if (dispatch.getStatus() != DispatchStatus.SEARCHING
                && dispatch.getStatus() != DispatchStatus.PENDING) {

            throw new IllegalStateException(
                    "Dispatch is not eligible for recovery"
            );
        }

        findAndReserveDriver(dispatch);
    }

}