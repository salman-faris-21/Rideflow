package com.example.dispatch.dispatch.workflow;

import com.example.dispatch.dispatch.DispatchService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
public class WorkflowRecoveryWorker {

    private final WorkflowRepository workflowRepository;
    private final WorkflowService workflowService;
    private final DispatchService dispatchService;

    @Scheduled(fixedRate = 10000)
    public void processPendingWorkflows() {

        List<DispatchWorkflow> pendingWorkflows =
                workflowRepository.findByStatus(
                        WorkflowStatus.RECOVERY_PENDING
                );

        for (DispatchWorkflow workflow : pendingWorkflows) {

            int claimed = workflowRepository.claimWorkflow(
                    workflow.getId(),
                    WorkflowStatus.RECOVERY_PENDING,
                    WorkflowStatus.RECOVERING,
                    LocalDateTime.now()
            );

            if (claimed == 0) {
                continue;
            }

            try {

                dispatchService.recoverDispatch(
                        workflow.getDispatchId()
                );

                DispatchWorkflow updatedWorkflow =
                        workflowRepository.findByDispatchId(
                                workflow.getDispatchId()
                        ).orElseThrow();

                if (updatedWorkflow.getStatus()
                        == WorkflowStatus.RECOVERING) {

                    handleRecoveryFailure(
                            workflow.getDispatchId(),
                            "Recovery did not complete the dispatch workflow"
                    );
                }

            } catch (RuntimeException ex) {

                handleRecoveryFailure(
                        workflow.getDispatchId(),
                        ex.getMessage() != null
                                ? ex.getMessage()
                                : "Recovery execution failed"
                );
            }
        }
    }

    private void handleRecoveryFailure(
            java.util.UUID dispatchId,
            String reason
    ) {

        try {

            workflowService.recordFailure(
                    dispatchId,
                    reason
            );

            workflowService.scheduleRecovery(
                    dispatchId
            );

        } catch (RuntimeException retryEx) {

            System.err.println(
                    "Unable to schedule recovery for dispatch: "
                            + dispatchId
            );
        }
    }

    @Scheduled(fixedRate = 60000)
    public void recoverStaleWorkflows() {

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime cutoff = now.minusMinutes(2);

        int requeued = workflowRepository.requeueStaleWorkflows(
                WorkflowStatus.RECOVERING,
                WorkflowStatus.RECOVERY_PENDING,
                cutoff,
                now,
                3
        );

        int failed = workflowRepository.failExhaustedStaleWorkflows(
                WorkflowStatus.RECOVERING,
                WorkflowStatus.FAILED,
                cutoff,
                now,
                3,
                "Recovery worker timed out and retry limit was exhausted"
        );

        System.out.println(
                "Stale workflows requeued: " + requeued
        );

        System.out.println(
                "Stale workflows permanently failed: " + failed
        );
    }
}