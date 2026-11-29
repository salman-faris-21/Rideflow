package com.example.driver.driver.dto;


import com.example.driver.driver.DriverStatus;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
public class DriverResponseDto {

    private UUID id;

    private String name;

    private String phone;

    private Double latitude;

    private Double longitude;

    private DriverStatus status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}