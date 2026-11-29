package com.example.dispatch.dispatch.attempts;

import com.example.dispatch.dispatch.AttemptStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "dispatch_attempts")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DispatchAttempt {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID dispatchId;

    @Column(nullable = false)
    private UUID driverId;

    @Enumerated(EnumType.STRING)
    private AttemptStatus status;

    private LocalDateTime offeredAt;

    private LocalDateTime respondedAt;

    private LocalDateTime expiresAt;
}