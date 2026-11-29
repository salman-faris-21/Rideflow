package com.example.dispatch.dispatch;

import com.example.dispatch.dispatch.attempts.DispatchAttempt;
import com.example.dispatch.dispatch.attempts.DispatchAttemptRepository;
import com.example.dispatch.dispatch.workflow.DispatchWorkflow;
import com.example.dispatch.dispatch.workflow.WorkflowRepository;
import com.example.dispatch.dispatch.workflow.WorkflowStatus;
import com.example.dispatch.dispatch.workflow.WorkflowStep;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.TimeZone;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("it")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class DispatchPersistenceIntegrationTest {

    static {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
    }

    @Autowired
    private DispatchAttemptRepository dispatchAttemptRepository;

    @Autowired
    private WorkflowRepository workflowRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void expireAttemptUpdatesOnlyAnOfferedAttemptPastItsDeadline() {
        LocalDateTime now = LocalDateTime.now();
        DispatchAttempt expired = attempt(AttemptStatus.OFFERED, now.minusSeconds(31));
        DispatchAttempt stillOpen = attempt(AttemptStatus.OFFERED, now.plusSeconds(30));
        DispatchAttempt rejected = attempt(AttemptStatus.REJECTED, now.minusMinutes(1));
        entityManager.flush();
        entityManager.clear();

        assertThat(dispatchAttemptRepository.expireAttempt(
                expired.getId(), AttemptStatus.OFFERED, AttemptStatus.EXPIRED, now))
                .isEqualTo(1);
        assertThat(dispatchAttemptRepository.expireAttempt(
                expired.getId(), AttemptStatus.OFFERED, AttemptStatus.EXPIRED, now))
                .isZero();
        assertThat(dispatchAttemptRepository.expireAttempt(
                stillOpen.getId(), AttemptStatus.OFFERED, AttemptStatus.EXPIRED, now))
                .isZero();
        assertThat(dispatchAttemptRepository.expireAttempt(
                rejected.getId(), AttemptStatus.OFFERED, AttemptStatus.EXPIRED, now))
                .isZero();

        entityManager.clear();
        assertThat(dispatchAttemptRepository.findById(expired.getId()).orElseThrow().getStatus())
                .isEqualTo(AttemptStatus.EXPIRED);
        assertThat(dispatchAttemptRepository.findById(stillOpen.getId()).orElseThrow().getStatus())
                .isEqualTo(AttemptStatus.OFFERED);
        assertThat(dispatchAttemptRepository.findById(rejected.getId()).orElseThrow().getStatus())
                .isEqualTo(AttemptStatus.REJECTED);
    }

    @Test
    void claimWorkflowSucceedsOnceFromRecoveryPending() {
        DispatchWorkflow workflow = workflow(WorkflowStatus.RECOVERY_PENDING, 1, LocalDateTime.now());
        entityManager.flush();
        entityManager.clear();

        assertThat(workflowRepository.claimWorkflow(
                workflow.getId(),
                WorkflowStatus.RECOVERY_PENDING,
                WorkflowStatus.RECOVERING,
                LocalDateTime.now()))
                .isEqualTo(1);
        assertThat(workflowRepository.claimWorkflow(
                workflow.getId(),
                WorkflowStatus.RECOVERY_PENDING,
                WorkflowStatus.RECOVERING,
                LocalDateTime.now()))
                .isZero();

        entityManager.clear();
        assertThat(workflowRepository.findById(workflow.getId()).orElseThrow().getStatus())
                .isEqualTo(WorkflowStatus.RECOVERING);
    }

    @Test
    void staleRecoveryIsRequeuedUntilTheRetryLimitThenFailed() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime cutoff = now.minusMinutes(2);
        DispatchWorkflow retryable = workflow(WorkflowStatus.RECOVERING, 1, now.minusMinutes(5));
        DispatchWorkflow exhausted = workflow(WorkflowStatus.RECOVERING, 3, now.minusMinutes(5));
        DispatchWorkflow fresh = workflow(WorkflowStatus.RECOVERING, 0, now);
        entityManager.flush();
        entityManager.clear();

        assertThat(workflowRepository.requeueStaleWorkflows(
                WorkflowStatus.RECOVERING,
                WorkflowStatus.RECOVERY_PENDING,
                cutoff,
                now,
                3))
                .isEqualTo(1);
        assertThat(workflowRepository.failExhaustedStaleWorkflows(
                WorkflowStatus.RECOVERING,
                WorkflowStatus.FAILED,
                cutoff,
                now,
                3,
                "Recovery worker timed out and retry limit was exhausted"))
                .isEqualTo(1);

        entityManager.clear();
        DispatchWorkflow requeued = workflowRepository.findById(retryable.getId()).orElseThrow();
        assertThat(requeued.getStatus()).isEqualTo(WorkflowStatus.RECOVERY_PENDING);
        assertThat(requeued.getRetryCount()).isEqualTo(2);

        DispatchWorkflow failed = workflowRepository.findById(exhausted.getId()).orElseThrow();
        assertThat(failed.getStatus()).isEqualTo(WorkflowStatus.FAILED);
        assertThat(failed.getFailureReason())
                .isEqualTo("Recovery worker timed out and retry limit was exhausted");

        assertThat(workflowRepository.findById(fresh.getId()).orElseThrow().getStatus())
                .isEqualTo(WorkflowStatus.RECOVERING);
    }

    private DispatchAttempt attempt(AttemptStatus status, LocalDateTime expiresAt) {
        return dispatchAttemptRepository.save(DispatchAttempt.builder()
                .dispatchId(UUID.randomUUID())
                .driverId(UUID.randomUUID())
                .status(status)
                .offeredAt(expiresAt.minusSeconds(30))
                .expiresAt(expiresAt)
                .build());
    }

    private DispatchWorkflow workflow(WorkflowStatus status, int retryCount, LocalDateTime updatedAt) {
        return workflowRepository.save(DispatchWorkflow.builder()
                .rideId(UUID.randomUUID())
                .dispatchId(UUID.randomUUID())
                .status(status)
                .currentStep(WorkflowStep.DISPATCH_CREATED)
                .retryCount(retryCount)
                .startedAt(updatedAt)
                .updatedAt(updatedAt)
                .build());
    }
}
