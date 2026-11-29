package com.example.driver.driver.mapper;

import com.example.driver.driver.Driver;
import com.example.driver.driver.dto.DriverRequestDto;
import com.example.driver.driver.dto.DriverResponseDto;
import org.springframework.stereotype.Component;

@Component
public class DriverMapper {

    public Driver toEntity(DriverRequestDto dto) {
        Driver driver = new Driver();

        driver.setName(dto.getName());
        driver.setPhone(dto.getPhone());

        return driver;
    }

    public DriverResponseDto toDto(Driver driver) {
        return DriverResponseDto.builder()
                .id(driver.getId())
                .name(driver.getName())
                .phone(driver.getPhone())
                .latitude(driver.getLatitude())
                .longitude(driver.getLongitude())
                .status(driver.getStatus())
                .createdAt(driver.getCreatedAt())
                .updatedAt(driver.getUpdatedAt())
                .build();
    }
}