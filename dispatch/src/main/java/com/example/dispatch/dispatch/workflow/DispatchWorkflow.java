package com.example.dispatch.dispatch.workflow;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "dispatch_workflows")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DispatchWorkflow {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID rideId;

    @Column(nullable = false)
    private UUID dispatchId;

    @Enumerated(EnumType.STRING)
    private WorkflowStatus status;

    @Enumerated(EnumType.STRING)
    private WorkflowStep currentStep;

    private Integer retryCount;

    private LocalDateTime startedAt;

    private LocalDateTime updatedAt;

    private LocalDateTime completedAt;

    private String failureReason;
}