package com.example.rider_service.rider.impl;

import com.example.rider_service.rider.Ride;
import com.example.rider_service.rider.RideRepository;
import com.example.rider_service.rider.RideService;
import com.example.rider_service.rider.RideStatus;

import com.example.rider_service.rider.client.DispatchClient;
import com.example.rider_service.rider.dto.DispatchRequestDto;
import com.example.rider_service.rider.dto.RideRequestDto;


import com.example.rider_service.rider.dto.RideResponseDto;
import com.example.rider_service.rider.mapper.RideMapper;
import com.example.rider_service.rider.service.RideEventProducer;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RideServiceImpl implements RideService {

    private final RideRepository rideRepository;
    private final RideMapper rideMapper;
    private final DispatchClient dispatchClient;
    private final RideEventProducer rideEventProducer;


    @Override
    public RideResponseDto createRide(RideRequestDto rideRequestDto) {

        Ride ride = rideMapper.toEntity(rideRequestDto);

        ride.setStatus(RideStatus.REQUESTED);
        ride.setRequestedAt(LocalDateTime.now());
        ride.setUpdatedAt(LocalDateTime.now());

        Ride savedRide = rideRepository.save(ride);

        DispatchRequestDto dispatchRequestDto = rideMapper.toDispatchDto(savedRide);

        rideEventProducer.publishRideRequested(savedRide.getId(), dispatchRequestDto);

        return rideMapper.toDto(savedRide);
    }

    @Override
    public RideResponseDto getRideById(UUID rideId) {

        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() -> new RuntimeException("Ride not found"));

        return rideMapper.toDto(ride);
    }

    @Override
    public List<RideResponseDto> getRidesByRiderId(UUID riderId) {

        return rideRepository.findByRiderIdOrderByRequestedAtDesc(riderId)
                .stream()
                .map(rideMapper::toDto)
                .toList();
    }

    @Override
    public RideResponseDto getActiveRide(UUID riderId) {

        List<RideStatus> activeStatuses = List.of(
                RideStatus.REQUESTED,
                RideStatus.MATCHING,
                RideStatus.DRIVER_ASSIGNED,
                RideStatus.ACCEPTED,
                RideStatus.IN_PROGRESS
        );

        Ride ride = rideRepository
                .findFirstByRiderIdAndStatusInOrderByRequestedAtDesc(
                        riderId, activeStatuses
                )
                .orElseThrow(() -> new RuntimeException("No active ride found"));

        return rideMapper.toDto(ride);
    }

    @Override
    public RideResponseDto cancelRide(UUID rideId) {

        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() -> new RuntimeException("Ride not found"));

        if (ride.getStatus() == RideStatus.COMPLETED
                || ride.getStatus() == RideStatus.CANCELLED
                || ride.getStatus() == RideStatus.FAILED) {
            throw new RuntimeException("Ride cannot be cancelled");
        }

        // Delegate cancellation orchestration to Dispatch Service
        dispatchClient.cancelRide(rideId);

        // Fetch the updated ride after Dispatch Service completes cancellation
        Ride updatedRide = rideRepository.findById(rideId)
                .orElseThrow(() -> new RuntimeException("Ride not found"));

        return rideMapper.toDto(updatedRide);
    }
    @Override
    @Transactional
    public void assignRide(UUID rideId) {
        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() -> new RuntimeException("Ride not found"));

        if (ride.getStatus() != RideStatus.MATCHING) {
            throw new RuntimeException("Ride is not in matching state");
        }

        ride.setStatus(RideStatus.DRIVER_ASSIGNED);
        ride.setUpdatedAt(LocalDateTime.now());

        rideRepository.save(ride);
    }
    @Override
    @Transactional
    public void startRide(UUID rideId) {
        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() -> new RuntimeException("Ride not found"));

        if (ride.getStatus() != RideStatus.DRIVER_ASSIGNED) {
            throw new RuntimeException("Ride cannot be started in its current state");
        }

        ride.setStatus(RideStatus.IN_PROGRESS);
        ride.setUpdatedAt(LocalDateTime.now());

        rideRepository.save(ride);
    }
    @Override
    @Transactional
    public void completeRide(UUID rideId) {
        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() -> new RuntimeException("Ride not found"));

        if (ride.getStatus() != RideStatus.IN_PROGRESS) {
            throw new RuntimeException("Ride cannot be completed in its current state");
        }

        ride.setStatus(RideStatus.COMPLETED);
        ride.setUpdatedAt(LocalDateTime.now());

        rideRepository.save(ride);
    }
    @Override
    @Transactional
    public void failRide(UUID rideId) {
        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() -> new RuntimeException("Ride not found"));

        if (ride.getStatus() != RideStatus.MATCHING) {
            throw new RuntimeException("Ride is not in MATCHING state");
        }

        ride.setStatus(RideStatus.FAILED);
        rideRepository.save(ride);
    }
    @Override
    @Transactional
    public void cancelRideStatus(UUID rideId) {

        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() -> new RuntimeException("Ride not found"));

        if (ride.getStatus() == RideStatus.COMPLETED
                || ride.getStatus() == RideStatus.CANCELLED
                || ride.getStatus() == RideStatus.FAILED) {
            throw new RuntimeException("Ride cannot be cancelled");
        }

        ride.setStatus(RideStatus.CANCELLED);
        ride.setCancelledAt(LocalDateTime.now());
        ride.setCancellationReason("Cancelled by rider");
        ride.setUpdatedAt(LocalDateTime.now());

        rideRepository.save(ride);
    }

}