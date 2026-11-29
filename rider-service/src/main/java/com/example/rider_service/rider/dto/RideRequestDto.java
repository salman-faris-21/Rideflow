package com.example.rider_service.rider.dto;

import lombok.Data;

import java.util.UUID;

@Data
public class RideRequestDto {

    private UUID riderId;;

    private double pickupLatitude;
    private double pickupLongitude;
    private String pickupAddress;

    private double destinationLatitude;
    private double destinationLongitude;
    private String destinationAddress;
}