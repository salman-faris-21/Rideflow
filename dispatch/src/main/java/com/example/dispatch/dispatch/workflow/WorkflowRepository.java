
package com.example.dispatch.dispatch.workflow;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WorkflowRepository extends JpaRepository<DispatchWorkflow, UUID> {

    Optional<DispatchWorkflow> findByDispatchId(UUID dispatchId);

    Optional<DispatchWorkflow> findByRideId(UUID rideId);
    List<DispatchWorkflow> findByStatus(WorkflowStatus status);
    @Modifying
    @Query("""
    UPDATE DispatchWorkflow w
    SET w.status = :newStatus,
        w.updatedAt = :updatedAt
    WHERE w.id = :id
      AND w.status = :expectedStatus
""")
    int claimWorkflow(
            @Param("id") UUID id,
            @Param("expectedStatus") WorkflowStatus expectedStatus,
            @Param("newStatus") WorkflowStatus newStatus,
            @Param("updatedAt") LocalDateTime updatedAt
    );
    @Modifying
    @Query("""
    UPDATE DispatchWorkflow w
    SET w.status = :pendingStatus,
        w.retryCount = w.retryCount + 1,
        w.updatedAt = :now
    WHERE w.status = :recoveringStatus
      AND w.updatedAt < :cutoff
      AND w.retryCount < :maxRetries
""")
    int requeueStaleWorkflows(
            @Param("recoveringStatus") WorkflowStatus recoveringStatus,
            @Param("pendingStatus") WorkflowStatus pendingStatus,
            @Param("cutoff") LocalDateTime cutoff,
            @Param("now") LocalDateTime now,
            @Param("maxRetries") int maxRetries
    );
    @Modifying
    @Query("""
    UPDATE DispatchWorkflow w
    SET w.status = :failedStatus,
        w.failureReason = :reason,
        w.updatedAt = :now
    WHERE w.status = :recoveringStatus
      AND w.updatedAt < :cutoff
      AND w.retryCount >= :maxRetries
""")
    int failExhaustedStaleWorkflows(
            @Param("recoveringStatus") WorkflowStatus recoveringStatus,
            @Param("failedStatus") WorkflowStatus failedStatus,
            @Param("cutoff") LocalDateTime cutoff,
            @Param("now") LocalDateTime now,
            @Param("maxRetries") int maxRetries,
            @Param("reason") String reason
    );
}
