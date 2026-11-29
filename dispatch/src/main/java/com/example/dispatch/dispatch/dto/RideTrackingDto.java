package com.example.dispatch.dispatch.dto;

import com.example.dispatch.dispatch.AttemptStatus;
import com.example.dispatch.dispatch.DispatchStatus;
import lombok.Data;

import java.util.UUID;

@Data
public class RideTrackingDto {

    private UUID dispatchId;
    private UUID rideId;
    private DispatchStatus dispatchStatus;
    private UUID driverId;
    private AttemptStatus attemptStatus;
}
