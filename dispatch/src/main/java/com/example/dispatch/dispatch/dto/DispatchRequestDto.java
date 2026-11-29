package com.example.dispatch.dispatch.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DispatchRequestDto {

    private UUID rideId;
    private Double pickupLatitude;
    private Double pickupLongitude;
}