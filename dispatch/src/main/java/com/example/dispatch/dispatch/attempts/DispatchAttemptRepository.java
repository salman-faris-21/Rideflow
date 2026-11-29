package com.example.dispatch.dispatch.attempts;

import com.example.dispatch.dispatch.AttemptStatus;
import com.example.dispatch.dispatch.attempts.DispatchAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface DispatchAttemptRepository extends JpaRepository<DispatchAttempt, UUID> {

    List<DispatchAttempt> findByDispatchId(UUID dispatchId);

    List<DispatchAttempt> findByDispatchIdAndStatus(
            UUID dispatchId,
            AttemptStatus status
    );

    List<DispatchAttempt> findByDriverIdAndStatusIn(
            UUID driverId,
            Collection<AttemptStatus> statuses
    );

    List<DispatchAttempt> findByStatusAndExpiresAtBefore(
            AttemptStatus status,
            LocalDateTime time
    );
    @Modifying
    @Query("""
    UPDATE DispatchAttempt a
    SET a.status = :expiredStatus,
        a.respondedAt = :respondedAt
    WHERE a.id = :attemptId
      AND a.status = :offeredStatus
      AND a.expiresAt < :respondedAt
""")
    int expireAttempt(
            UUID attemptId,
            AttemptStatus offeredStatus,
            AttemptStatus expiredStatus,
            LocalDateTime respondedAt
    );
}