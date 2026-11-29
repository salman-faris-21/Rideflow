package com.example.dispatch.dispatch.dto;

import lombok.Data;

import java.util.UUID;

@Data
public class DriverLocationUpdate {

    private UUID driverId;
    private Double latitude;
    private Double longitude;
}
