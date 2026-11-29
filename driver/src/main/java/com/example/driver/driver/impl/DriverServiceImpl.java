package com.example.driver.driver.impl;

import com.example.driver.driver.Driver;
import com.example.driver.driver.DriverRepository;
import com.example.driver.driver.DriverService;
import com.example.driver.driver.DriverStatus;
import com.example.driver.driver.dto.DriverAvailabilityRequestDto;
import com.example.driver.driver.dto.DriverLocationRequestDto;
import com.example.driver.driver.dto.DriverRequestDto;
import com.example.driver.driver.dto.DriverResponseDto;
import com.example.driver.driver.geo.DriverGeoService;
import com.example.driver.driver.mapper.DriverMapper;
import com.example.driver.driver.websocket.DispatchLocationPublisher;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DriverServiceImpl implements DriverService {

    private final DriverRepository driverRepository;
    private final DriverMapper driverMapper;
    private final DriverGeoService driverGeoService;
    private final DispatchLocationPublisher dispatchLocationPublisher;

    @Override
    public DriverResponseDto registerDriver(
            DriverRequestDto driverRequestDto) {

        Driver driver = driverMapper.toEntity(driverRequestDto);

        driver.setStatus(DriverStatus.OFFLINE);
        driver.setCreatedAt(LocalDateTime.now());
        driver.setUpdatedAt(LocalDateTime.now());

        Driver savedDriver = driverRepository.save(driver);

        return driverMapper.toDto(savedDriver);
    }

    @Override
    public DriverResponseDto getDriverById(UUID driverId) {

        Driver driver = driverRepository.findById(driverId)
                .orElseThrow(() ->
                        new RuntimeException("Driver not found"));

        return driverMapper.toDto(driver);
    }

    @Override
    public void updateAvailability(
            UUID driverId,
            DriverAvailabilityRequestDto requestDto) {

        Driver driver = driverRepository.findById(driverId)
                .orElseThrow(() ->
                        new RuntimeException("Driver not found"));

        DriverStatus requestedStatus = requestDto.getStatus();

        if (requestedStatus != DriverStatus.AVAILABLE
                && requestedStatus != DriverStatus.OFFLINE) {

            throw new RuntimeException("Invalid availability status");
        }

        driver.setStatus(requestedStatus);
        driver.setUpdatedAt(LocalDateTime.now());

        driverRepository.save(driver);

        if (requestedStatus == DriverStatus.AVAILABLE) {

            driverGeoService.addOrUpdateDriverLocation(
                    driver.getId().toString(),
                    driver.getLongitude(),
                    driver.getLatitude()
            );

        } else {

            driverGeoService.removeDriver(
                    driver.getId().toString()
            );
        }
    }

    @Override
    public void updateLocation(
            UUID driverId,
            DriverLocationRequestDto requestDto) {

        Driver driver = driverRepository.findById(driverId)
                .orElseThrow(() ->
                        new RuntimeException("Driver not found"));

        driver.setLatitude(requestDto.getLatitude());
        driver.setLongitude(requestDto.getLongitude());
        driver.setUpdatedAt(LocalDateTime.now());

        // Update latest location in Redis
        driverGeoService.updateLatestLocation(
                driverId.toString(),
                requestDto.getLatitude(),
                requestDto.getLongitude()
        );

        // Update available-driver GEO index only if AVAILABLE
        if (driver.getStatus() == DriverStatus.AVAILABLE) {

            driverGeoService.addOrUpdateDriverLocation(
                    driverId.toString(),
                    requestDto.getLongitude(),
                    requestDto.getLatitude()
            );
        }

        dispatchLocationPublisher.publish(
                driverId,
                requestDto.getLatitude(),
                requestDto.getLongitude()
        );
    }

    @Override
    public List<DriverResponseDto> getAvailableDrivers() {

        return driverRepository.findByStatus(DriverStatus.AVAILABLE)
                .stream()
                .map(driverMapper::toDto)
                .toList();
    }

    @Override
    @Transactional
    public boolean reserveDriver(UUID driverId) {

        int updatedRows = driverRepository.reserveDriver(
                driverId,
                DriverStatus.AVAILABLE,
                DriverStatus.RESERVED,
                LocalDateTime.now()
        );

        if (updatedRows == 1) {

            driverGeoService.removeDriver(
                    driverId.toString()
            );

            return true;
        }

        return false;
    }

    @Override
    @Transactional
    public void releaseDriver(UUID driverId) {

        Driver driver = driverRepository.findById(driverId)
                .orElseThrow(() ->
                        new RuntimeException("Driver not found"));

        if (driver.getStatus() != DriverStatus.RESERVED) {
            throw new RuntimeException(
                    "Driver is not currently reserved");
        }

        driver.setStatus(DriverStatus.AVAILABLE);
        driver.setUpdatedAt(LocalDateTime.now());

        driverRepository.save(driver);

        driverGeoService.addOrUpdateDriverLocation(
                driver.getId().toString(),
                driver.getLongitude(),
                driver.getLatitude()
        );
    }

    @Override
    @Transactional
    public void markDriverBusy(UUID driverId) {

        int updated = driverRepository.markDriverBusy(
                driverId,
                DriverStatus.RESERVED,
                DriverStatus.BUSY,
                LocalDateTime.now()
        );

        if (updated == 0) {
            throw new RuntimeException(
                    "Driver is not currently reserved");
        }
    }

    @Override
    @Transactional
    public void markDriverAvailable(UUID driverId) {

        int updated = driverRepository.markDriverAvailable(
                driverId,
                DriverStatus.BUSY,
                DriverStatus.AVAILABLE,
                LocalDateTime.now()
        );

        if (updated == 0) {
            throw new RuntimeException(
                    "Driver is not currently busy");
        }

        Driver driver = driverRepository.findById(driverId)
                .orElseThrow(() ->
                        new RuntimeException("Driver not found"));

        driverGeoService.addOrUpdateDriverLocation(
                driver.getId().toString(),
                driver.getLongitude(),
                driver.getLatitude()
        );
    }
}