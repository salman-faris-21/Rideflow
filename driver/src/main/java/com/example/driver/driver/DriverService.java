package com.example.driver.driver;

import com.example.driver.driver.dto.DriverAvailabilityRequestDto;
import com.example.driver.driver.dto.DriverLocationRequestDto;
import com.example.driver.driver.dto.DriverRequestDto;
import com.example.driver.driver.dto.DriverResponseDto;

import java.util.List;
import java.util.UUID;

public interface DriverService {

    DriverResponseDto registerDriver(DriverRequestDto driverRequestDto);

    DriverResponseDto getDriverById(UUID driverId);

    void updateAvailability(UUID driverId, DriverAvailabilityRequestDto requestDto);
    void updateLocation(UUID driverId, DriverLocationRequestDto requestDto);
    List<DriverResponseDto> getAvailableDrivers();

    boolean reserveDriver(UUID driverId);

    void releaseDriver(UUID driverId);
    void markDriverBusy(UUID driverId);
    void markDriverAvailable(UUID driverId);



}