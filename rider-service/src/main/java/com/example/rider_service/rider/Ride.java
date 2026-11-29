package com.example.rider_service.rider;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "rides")
@Data
public class Ride {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID riderId;

    private double pickupLatitude;
    private double pickupLongitude;
    private String pickupAddress;

    private double destinationLatitude;
    private double destinationLongitude;
    private String destinationAddress;

    @Enumerated(EnumType.STRING)
    private RideStatus status;

    private LocalDateTime requestedAt;
    private LocalDateTime updatedAt;

    private LocalDateTime cancelledAt;
    private String cancellationReason;

    @Version
    private Long version;

    // JPA requires a no-args constructor
    public Ride() {
    }
}