package com.example.rider_service.rider.mapper;

import com.example.rider_service.rider.Ride;
import com.example.rider_service.rider.dto.DispatchRequestDto;
import com.example.rider_service.rider.dto.RideRequestDto;
import com.example.rider_service.rider.dto.RideResponseDto;
import org.springframework.stereotype.Component;

@Component
public class RideMapper {

    public Ride toEntity(RideRequestDto dto) {
        Ride ride = new Ride();

        ride.setRiderId(dto.getRiderId());

        ride.setPickupLatitude(dto.getPickupLatitude());
        ride.setPickupLongitude(dto.getPickupLongitude());
        ride.setPickupAddress(dto.getPickupAddress());

        ride.setDestinationLatitude(dto.getDestinationLatitude());
        ride.setDestinationLongitude(dto.getDestinationLongitude());
        ride.setDestinationAddress(dto.getDestinationAddress());

        return ride;
    }

    public RideResponseDto toDto(Ride ride) {
        RideResponseDto dto = new RideResponseDto();

        dto.setId(ride.getId());
        dto.setRiderId(ride.getRiderId());

        dto.setPickupLatitude(ride.getPickupLatitude());
        dto.setPickupLongitude(ride.getPickupLongitude());
        dto.setPickupAddress(ride.getPickupAddress());

        dto.setDestinationLatitude(ride.getDestinationLatitude());
        dto.setDestinationLongitude(ride.getDestinationLongitude());
        dto.setDestinationAddress(ride.getDestinationAddress());

        dto.setStatus(ride.getStatus());

        dto.setRequestedAt(ride.getRequestedAt());
        dto.setUpdatedAt(ride.getUpdatedAt());

        return dto;
    }
    public DispatchRequestDto toDispatchDto(Ride ride) {
        DispatchRequestDto dto = new DispatchRequestDto();

        dto.setRideId(ride.getId());
        dto.setPickupLatitude(ride.getPickupLatitude());
        dto.setPickupLongitude(ride.getPickupLongitude());

        return dto;
    }
}