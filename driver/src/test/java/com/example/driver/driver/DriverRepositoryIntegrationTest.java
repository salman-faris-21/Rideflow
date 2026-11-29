package com.example.driver.driver;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.TimeZone;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("it")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class DriverRepositoryIntegrationTest {

    static {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
    }

    @Autowired
    private DriverRepository driverRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void reserveDriverUpdatesOnlyAnAvailableDriver() {
        Driver available = save(DriverStatus.AVAILABLE);
        Driver busy = save(DriverStatus.BUSY);
        entityManager.flush();
        entityManager.clear();

        LocalDateTime now = LocalDateTime.now();
        assertThat(driverRepository.reserveDriver(
                available.getId(), DriverStatus.AVAILABLE, DriverStatus.RESERVED, now))
                .isEqualTo(1);
        assertThat(driverRepository.reserveDriver(
                available.getId(), DriverStatus.AVAILABLE, DriverStatus.RESERVED, now))
                .isZero();
        assertThat(driverRepository.reserveDriver(
                busy.getId(), DriverStatus.AVAILABLE, DriverStatus.RESERVED, now))
                .isZero();

        entityManager.clear();
        assertThat(driverRepository.findById(available.getId()).orElseThrow().getStatus())
                .isEqualTo(DriverStatus.RESERVED);
        assertThat(driverRepository.findById(busy.getId()).orElseThrow().getStatus())
                .isEqualTo(DriverStatus.BUSY);
    }

    @Test
    void busyAndAvailableUpdatesFollowReservedThenBusy() {
        Driver driver = save(DriverStatus.AVAILABLE);
        entityManager.flush();
        entityManager.clear();
        LocalDateTime now = LocalDateTime.now();

        assertThat(driverRepository.markDriverBusy(
                driver.getId(), DriverStatus.RESERVED, DriverStatus.BUSY, now))
                .isZero();

        driverRepository.reserveDriver(
                driver.getId(), DriverStatus.AVAILABLE, DriverStatus.RESERVED, now);
        assertThat(driverRepository.markDriverBusy(
                driver.getId(), DriverStatus.RESERVED, DriverStatus.BUSY, now))
                .isEqualTo(1);
        assertThat(driverRepository.markDriverAvailable(
                driver.getId(), DriverStatus.BUSY, DriverStatus.AVAILABLE, now))
                .isEqualTo(1);
        assertThat(driverRepository.markDriverAvailable(
                driver.getId(), DriverStatus.BUSY, DriverStatus.AVAILABLE, now))
                .isZero();

        entityManager.clear();
        assertThat(driverRepository.findById(driver.getId()).orElseThrow().getStatus())
                .isEqualTo(DriverStatus.AVAILABLE);
    }

    private Driver save(DriverStatus status) {
        return driverRepository.save(Driver.builder()
                .name("integration-driver")
                .phone("555")
                .latitude(12.97)
                .longitude(77.59)
                .status(status)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build());
    }
}
