package com.example.rider_service.rider;


import com.example.rider_service.rider.dto.RideRequestDto;
import com.example.rider_service.rider.dto.RideResponseDto;

import java.util.List;
import java.util.UUID;

public interface RideService {

    RideResponseDto createRide(RideRequestDto rideRequestDto);

    RideResponseDto getRideById(UUID rideId);

    List<RideResponseDto> getRidesByRiderId(UUID riderId);

    RideResponseDto getActiveRide(UUID riderId);

    RideResponseDto cancelRide(UUID rideId);

    void assignRide(UUID rideId);

    void startRide(UUID rideId);

    void completeRide(UUID rideId);

    void failRide(UUID rideId);

    void cancelRideStatus(UUID rideId);

}