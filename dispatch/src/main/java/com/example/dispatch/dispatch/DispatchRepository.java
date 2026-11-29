package com.example.dispatch.dispatch;

import com.example.dispatch.dispatch.Dispatch;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface DispatchRepository extends JpaRepository<Dispatch, UUID> {

    Optional<Dispatch> findByRideId(UUID rideId);
    boolean existsByRideId(UUID rideId);
}