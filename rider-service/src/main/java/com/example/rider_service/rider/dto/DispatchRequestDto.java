package com.example.rider_service.rider.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DispatchRequestDto {

    private UUID rideId;
    private Double pickupLatitude;
    private Double pickupLongitude;
}