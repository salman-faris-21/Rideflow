package com.example.dispatch.dispatch;

import com.example.dispatch.dispatch.DispatchStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "dispatches")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Dispatch {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private UUID rideId;

    @Enumerated(EnumType.STRING)
    private DispatchStatus status;

    private Integer attemptCount;

    private LocalDateTime startedAt;

    private LocalDateTime completedAt;

    private Double pickupLatitude;
    private Double pickupLongitude;

}