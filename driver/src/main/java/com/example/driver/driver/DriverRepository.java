package com.example.driver.driver;


import com.example.driver.driver.Driver;
import com.example.driver.driver.DriverStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface DriverRepository extends JpaRepository<Driver, UUID> {

    List<Driver> findByStatus(DriverStatus status);
    @Modifying
    @Query("""
    UPDATE Driver d
    SET d.status = :reservedStatus,
        d.updatedAt = :updatedAt
    WHERE d.id = :driverId
      AND d.status = :availableStatus
""")
    int reserveDriver(
            UUID driverId,
            DriverStatus availableStatus,
            DriverStatus reservedStatus,
            LocalDateTime updatedAt
    );
    @Modifying
    @Query("""
    UPDATE Driver d
    SET d.status = :busyStatus,
        d.updatedAt = :updatedAt
    WHERE d.id = :driverId
      AND d.status = :reservedStatus
""")
    int markDriverBusy(
            UUID driverId,
            DriverStatus reservedStatus,
            DriverStatus busyStatus,
            LocalDateTime updatedAt
    );
    @Modifying
    @Query("""
    UPDATE Driver d
    SET d.status = :availableStatus,
        d.updatedAt = :updatedAt
    WHERE d.id = :driverId
      AND d.status = :busyStatus
""")
    int markDriverAvailable(
            UUID driverId,
            DriverStatus busyStatus,
            DriverStatus availableStatus,
            LocalDateTime updatedAt
    );
    @Modifying
    @Query("UPDATE Driver d SET d.latitude = :latitude, d.longitude = :longitude, d.updatedAt = :updatedAt WHERE d.id = :id")
    void updateLocation(
            @Param("id") UUID id,
            @Param("latitude") Double latitude,
            @Param("longitude") Double longitude,
            @Param("updatedAt") LocalDateTime updatedAt
    );
}