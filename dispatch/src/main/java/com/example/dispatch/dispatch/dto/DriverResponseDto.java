package com.example.dispatch.dispatch.dto;



import lombok.AllArgsConstructor;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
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