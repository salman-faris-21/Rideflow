package com.example.dispatch.dispatch.workflow;

import com.example.dispatch.dispatch.DispatchService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WorkflowRecoveryWorkerTest {

    @Mock
    private WorkflowRepository workflowRepository;

    @Mock
    private WorkflowService workflowService;

    @Mock
    private DispatchService dispatchService;

    @InjectMocks
    private WorkflowRecoveryWorker worker;

    private UUID workflowId;
    private UUID dispatchId;

    @BeforeEach
    void setUp() {
        workflowId = UUID.randomUUID();
        dispatchId = UUID.randomUUID();
    }

    @Test
    void processPendingWorkflowsSkipsWorkflowAnotherWorkerAlreadyClaimed() {
        when(workflowRepository.findByStatus(WorkflowStatus.RECOVERY_PENDING))
                .thenReturn(List.of(pendingWorkflow()));
        when(workflowRepository.claimWorkflow(
                eq(workflowId),
                eq(WorkflowStatus.RECOVERY_PENDING),
                eq(WorkflowStatus.RECOVERING),
                any()))
                .thenReturn(0);

        worker.processPendingWorkflows();

        verify(dispatchService, never()).recoverDispatch(any());
        verify(workflowService, never()).recordFailure(any(), any());
        verify(workflowService, never()).scheduleRecovery(any());
    }

    @Test
    void processPendingWorkflowsLeavesCompletedRecoveryAlone() {
        when(workflowRepository.findByStatus(WorkflowStatus.RECOVERY_PENDING))
                .thenReturn(List.of(pendingWorkflow()));
        when(workflowRepository.claimWorkflow(
                eq(workflowId),
                eq(WorkflowStatus.RECOVERY_PENDING),
                eq(WorkflowStatus.RECOVERING),
                any()))
                .thenReturn(1);
        when(workflowRepository.findByDispatchId(dispatchId))
                .thenReturn(Optional.of(workflow(WorkflowStatus.COMPLETED)));

        worker.processPendingWorkflows();

        verify(dispatchService).recoverDispatch(dispatchId);
        verify(workflowService, never()).recordFailure(any(), any());
        verify(workflowService, never()).scheduleRecovery(any());
    }

    @Test
    void processPendingWorkflowsSchedulesAnotherRetryWhenRecoveryDoesNotFinish() {
        when(workflowRepository.findByStatus(WorkflowStatus.RECOVERY_PENDING))
                .thenReturn(List.of(pendingWorkflow()));
        when(workflowRepository.claimWorkflow(
                eq(workflowId),
                eq(WorkflowStatus.RECOVERY_PENDING),
                eq(WorkflowStatus.RECOVERING),
                any()))
                .thenReturn(1);
        when(workflowRepository.findByDispatchId(dispatchId))
                .thenReturn(Optional.of(workflow(WorkflowStatus.RECOVERING)));

        worker.processPendingWorkflows();

        verify(dispatchService).recoverDispatch(dispatchId);
        InOrder recovery = inOrder(workflowService);
        recovery.verify(workflowService).recordFailure(
                dispatchId,
                "Recovery did not complete the dispatch workflow");
        recovery.verify(workflowService).scheduleRecovery(dispatchId);
    }

    @Test
    void processPendingWorkflowsSchedulesRetryWhenRecoveryThrows() {
        when(workflowRepository.findByStatus(WorkflowStatus.RECOVERY_PENDING))
                .thenReturn(List.of(pendingWorkflow()));
        when(workflowRepository.claimWorkflow(
                eq(workflowId),
                eq(WorkflowStatus.RECOVERY_PENDING),
                eq(WorkflowStatus.RECOVERING),
                any()))
                .thenReturn(1);
        doThrow(new RuntimeException("driver service unavailable"))
                .when(dispatchService).recoverDispatch(dispatchId);

        worker.processPendingWorkflows();

        InOrder recovery = inOrder(workflowService);
        recovery.verify(workflowService).recordFailure(dispatchId, "driver service unavailable");
        recovery.verify(workflowService).scheduleRecovery(dispatchId);
        verify(workflowRepository, never()).findByDispatchId(any());
    }

    private DispatchWorkflow pendingWorkflow() {
        return workflow(WorkflowStatus.RECOVERY_PENDING);
    }

    private DispatchWorkflow workflow(WorkflowStatus status) {
        return DispatchWorkflow.builder()
                .id(workflowId)
                .dispatchId(dispatchId)
                .rideId(UUID.randomUUID())
                .status(status)
                .retryCount(1)
                .build();
    }
}
