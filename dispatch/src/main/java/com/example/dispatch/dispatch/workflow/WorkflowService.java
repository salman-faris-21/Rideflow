
package com.example.dispatch.dispatch.workflow;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class WorkflowService {

    private final WorkflowRepository workflowRepository;
    private static final int MAX_RECOVERY_ATTEMPTS = 3;

    @Transactional
    public DispatchWorkflow createWorkflow(UUID rideId, UUID dispatchId) {

        DispatchWorkflow workflow = DispatchWorkflow.builder()
                .rideId(rideId)
                .dispatchId(dispatchId)
                .status(WorkflowStatus.RUNNING)
                .currentStep(WorkflowStep.DISPATCH_CREATED)
                .retryCount(0)
                .startedAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        return workflowRepository.save(workflow);
    }

    @Transactional
    public DispatchWorkflow updateCheckpoint(UUID dispatchId, WorkflowStep step) {

        DispatchWorkflow workflow = workflowRepository.findByDispatchId(dispatchId)
                .orElseThrow(() -> new IllegalStateException(
                        "Workflow not found for dispatch: " + dispatchId));

        workflow.setCurrentStep(step);
        workflow.setUpdatedAt(LocalDateTime.now());

        return workflowRepository.save(workflow);
    }

    @Transactional
    public DispatchWorkflow recordFailure(UUID dispatchId, String failureReason) {

        DispatchWorkflow workflow = workflowRepository.findByDispatchId(dispatchId)
                .orElseThrow(() -> new IllegalStateException(
                        "Workflow not found for dispatch: " + dispatchId));

        workflow.setStatus(WorkflowStatus.FAILED);
        workflow.setFailureReason(failureReason);
        workflow.setUpdatedAt(LocalDateTime.now());

        return workflowRepository.save(workflow);
    }

    @Transactional
    public DispatchWorkflow transitionStatus(UUID dispatchId, WorkflowStatus newStatus) {

        DispatchWorkflow workflow = workflowRepository.findByDispatchId(dispatchId)
                .orElseThrow(() -> new IllegalStateException(
                        "Workflow not found for dispatch: " + dispatchId));

        WorkflowStatus currentStatus = workflow.getStatus();

        boolean validTransition = switch (currentStatus) {
            case RUNNING -> newStatus == WorkflowStatus.COMPLETED
                    || newStatus == WorkflowStatus.FAILED;

            case FAILED -> newStatus == WorkflowStatus.RECOVERY_PENDING;

            case RECOVERY_PENDING -> newStatus == WorkflowStatus.RECOVERING;

            case RECOVERING -> newStatus == WorkflowStatus.COMPLETED
                    || newStatus == WorkflowStatus.FAILED;

            case COMPLETED -> false;
        };

        if (!validTransition) {
            throw new IllegalStateException(
                    "Invalid workflow transition: " + currentStatus + " -> " + newStatus);
        }

        workflow.setStatus(newStatus);
        workflow.setUpdatedAt(LocalDateTime.now());

        if (newStatus == WorkflowStatus.COMPLETED) {
            workflow.setCompletedAt(LocalDateTime.now());
        }

        return workflowRepository.save(workflow);
    }


    private void validateTransition(WorkflowStatus currentStatus,
                                    WorkflowStatus newStatus) {

        boolean validTransition = switch (currentStatus) {
            case RUNNING -> newStatus == WorkflowStatus.COMPLETED
                    || newStatus == WorkflowStatus.FAILED;

            case FAILED -> newStatus == WorkflowStatus.RECOVERY_PENDING;

            case RECOVERY_PENDING -> newStatus == WorkflowStatus.RECOVERING;

            case RECOVERING -> newStatus == WorkflowStatus.COMPLETED
                    || newStatus == WorkflowStatus.FAILED;

            case COMPLETED -> false;
        };

        if (!validTransition) {
            throw new IllegalStateException(
                    "Invalid workflow transition: " + currentStatus + " -> " + newStatus);
        }
    }
    @Transactional
    public DispatchWorkflow scheduleRecovery(UUID dispatchId) {

        if (!isRecoveryEligible(dispatchId)) {
            throw new IllegalStateException(
                    "Workflow is not eligible for recovery: " + dispatchId
            );
        }

        DispatchWorkflow workflow = workflowRepository.findByDispatchId(dispatchId)
                .orElseThrow(() -> new IllegalStateException(
                        "Workflow not found for dispatch: " + dispatchId
                ));

        validateTransition(
                workflow.getStatus(),
                WorkflowStatus.RECOVERY_PENDING
        );

        workflow.setRetryCount(workflow.getRetryCount() + 1);
        workflow.setStatus(WorkflowStatus.RECOVERY_PENDING);
        workflow.setUpdatedAt(LocalDateTime.now());

        return workflowRepository.save(workflow);
    }
    public boolean isRecoveryEligible(UUID dispatchId) {

        DispatchWorkflow workflow = workflowRepository.findByDispatchId(dispatchId)
                .orElseThrow(() -> new IllegalStateException(
                        "Workflow not found for dispatch: " + dispatchId
                ));

        return workflow.getStatus() == WorkflowStatus.FAILED
                && workflow.getRetryCount() < MAX_RECOVERY_ATTEMPTS;
    }




}
