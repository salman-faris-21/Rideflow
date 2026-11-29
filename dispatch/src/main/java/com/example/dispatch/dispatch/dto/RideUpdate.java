package com.example.dispatch.dispatch.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RideUpdate {

    private UUID rideId;
    private String rideStatus;
    private UUID driverId;
    private Double latitude;
    private Double longitude;
}
