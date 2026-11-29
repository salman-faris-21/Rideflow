package com.example.rider_service.rider.dto;


import com.example.rider_service.rider.RideStatus;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
public class RideResponseDto {

    private UUID id;
    private UUID riderId;;

    private double pickupLatitude;
    private double pickupLongitude;
    private String pickupAddress;

    private double destinationLatitude;
    private double destinationLongitude;
    private String destinationAddress;

    private RideStatus status;

    private LocalDateTime requestedAt;
    private LocalDateTime updatedAt;
}