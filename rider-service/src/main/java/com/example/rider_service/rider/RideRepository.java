package com.example.rider_service.rider;


import com.example.rider_service.rider.Ride;
import com.example.rider_service.rider.RideStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RideRepository extends JpaRepository<Ride, UUID> {

    List<Ride> findByRiderIdOrderByRequestedAtDesc(UUID riderId);

    Optional<Ride> findFirstByRiderIdAndStatusInOrderByRequestedAtDesc(
            UUID riderId,
            List<RideStatus> statuses
    );
}