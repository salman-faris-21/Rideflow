package com.example.rider_service.rider;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.List;
import java.util.TimeZone;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("it")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class RideRepositoryIntegrationTest {

    static {
        // This JVM reports Asia/Calcutta, which the Postgres JDBC driver rejects.
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
    }

    @Autowired
    private RideRepository rideRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void activeRideQueryReturnsNewestNonTerminalRideForThatRider() {
        UUID riderId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();

        rideRepository.save(ride(riderId, RideStatus.REQUESTED, now.minusHours(3)));
        rideRepository.save(ride(riderId, RideStatus.COMPLETED, now));
        Ride expected = rideRepository.save(ride(riderId, RideStatus.MATCHING, now.minusHours(1)));
        rideRepository.save(ride(UUID.randomUUID(), RideStatus.IN_PROGRESS, now));
        entityManager.flush();

        Ride active = rideRepository.findFirstByRiderIdAndStatusInOrderByRequestedAtDesc(
                riderId,
                List.of(
                        RideStatus.REQUESTED,
                        RideStatus.MATCHING,
                        RideStatus.DRIVER_ASSIGNED,
                        RideStatus.ACCEPTED,
                        RideStatus.IN_PROGRESS
                )
        ).orElseThrow();

        assertThat(active.getId()).isEqualTo(expected.getId());
        assertThat(active.getStatus()).isEqualTo(RideStatus.MATCHING);
    }

    private static Ride ride(UUID riderId, RideStatus status, LocalDateTime requestedAt) {
        Ride ride = new Ride();
        ride.setRiderId(riderId);
        ride.setStatus(status);
        ride.setRequestedAt(requestedAt);
        ride.setUpdatedAt(requestedAt);
        return ride;
    }
}
