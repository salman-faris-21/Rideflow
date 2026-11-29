package com.example.driver.driver.dto;

import com.example.driver.driver.DriverStatus;
import lombok.Data;

@Data
public class DriverAvailabilityRequestDto {
    private DriverStatus status;
}