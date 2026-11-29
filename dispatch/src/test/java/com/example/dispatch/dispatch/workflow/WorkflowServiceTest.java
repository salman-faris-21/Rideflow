package com.example.dispatch.dispatch.workflow;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WorkflowServiceTest {

    @Mock
    private WorkflowRepository workflowRepository;

    @InjectMocks
    private WorkflowService workflowService;

    private UUID rideId;
    private UUID dispatchId;

    @BeforeEach
    void setUp() {
        rideId = UUID.randomUUID();
        dispatchId = UUID.randomUUID();
    }

    @Test
    void createWorkflowStartsRunningAtDispatchCreated() {
        when(workflowRepository.save(any(DispatchWorkflow.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        DispatchWorkflow workflow = workflowService.createWorkflow(rideId, dispatchId);

        assertThat(workflow.getRideId()).isEqualTo(rideId);
        assertThat(workflow.getDispatchId()).isEqualTo(dispatchId);
        assertThat(workflow.getStatus()).isEqualTo(WorkflowStatus.RUNNING);
        assertThat(workflow.getCurrentStep()).isEqualTo(WorkflowStep.DISPATCH_CREATED);
        assertThat(workflow.getRetryCount()).isZero();
        assertThat(workflow.getStartedAt()).isNotNull();
        assertThat(workflow.getUpdatedAt()).isNotNull();
    }

    @Test
    void updateCheckpointMovesCurrentStep() {
        DispatchWorkflow workflow = failedWorkflow(0);
        workflow.setStatus(WorkflowStatus.RUNNING);
        when(workflowRepository.findByDispatchId(dispatchId)).thenReturn(Optional.of(workflow));
        when(workflowRepository.save(workflow)).thenReturn(workflow);

        DispatchWorkflow updated = workflowService.updateCheckpoint(dispatchId, WorkflowStep.DRIVER_RESERVED);

        assertThat(updated.getCurrentStep()).isEqualTo(WorkflowStep.DRIVER_RESERVED);
        assertThat(updated.getUpdatedAt()).isNotNull();
    }

    @Test
    void recordFailureMarksWorkflowFailedWithReason() {
        DispatchWorkflow workflow = failedWorkflow(0);
        workflow.setStatus(WorkflowStatus.RUNNING);
        when(workflowRepository.findByDispatchId(dispatchId)).thenReturn(Optional.of(workflow));
        when(workflowRepository.save(workflow)).thenReturn(workflow);

        DispatchWorkflow failed = workflowService.recordFailure(dispatchId, "No eligible driver could be reserved");

        assertThat(failed.getStatus()).isEqualTo(WorkflowStatus.FAILED);
        assertThat(failed.getFailureReason()).isEqualTo("No eligible driver could be reserved");
        assertThat(failed.getUpdatedAt()).isNotNull();
    }

    @Test
    void transitionStatusAllowsRunningToCompletedAndStampsCompletion() {
        DispatchWorkflow workflow = failedWorkflow(0);
        workflow.setStatus(WorkflowStatus.RUNNING);
        when(workflowRepository.findByDispatchId(dispatchId)).thenReturn(Optional.of(workflow));
        when(workflowRepository.save(workflow)).thenReturn(workflow);

        DispatchWorkflow completed = workflowService.transitionStatus(dispatchId, WorkflowStatus.COMPLETED);

        assertThat(completed.getStatus()).isEqualTo(WorkflowStatus.COMPLETED);
        assertThat(completed.getCompletedAt()).isNotNull();
    }

    @Test
    void transitionStatusAllowsRecoveryPath() {
        DispatchWorkflow workflow = failedWorkflow(1);
        when(workflowRepository.findByDispatchId(dispatchId)).thenReturn(Optional.of(workflow));
        when(workflowRepository.save(workflow)).thenReturn(workflow);

        workflowService.transitionStatus(dispatchId, WorkflowStatus.RECOVERY_PENDING);
        assertThat(workflow.getStatus()).isEqualTo(WorkflowStatus.RECOVERY_PENDING);

        workflowService.transitionStatus(dispatchId, WorkflowStatus.RECOVERING);
        assertThat(workflow.getStatus()).isEqualTo(WorkflowStatus.RECOVERING);

        workflowService.transitionStatus(dispatchId, WorkflowStatus.FAILED);
        assertThat(workflow.getStatus()).isEqualTo(WorkflowStatus.FAILED);
        assertThat(workflow.getCompletedAt()).isNull();
    }

    @Test
    void transitionStatusRejectsCompletedWorkflow() {
        DispatchWorkflow workflow = failedWorkflow(0);
        workflow.setStatus(WorkflowStatus.COMPLETED);
        when(workflowRepository.findByDispatchId(dispatchId)).thenReturn(Optional.of(workflow));

        assertThatThrownBy(() -> workflowService.transitionStatus(dispatchId, WorkflowStatus.FAILED))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Invalid workflow transition: COMPLETED -> FAILED");

        verify(workflowRepository, never()).save(any());
        assertThat(workflow.getStatus()).isEqualTo(WorkflowStatus.COMPLETED);
    }

    @Test
    void transitionStatusRejectsSkippingRecoveryPending() {
        DispatchWorkflow workflow = failedWorkflow(1);
        when(workflowRepository.findByDispatchId(dispatchId)).thenReturn(Optional.of(workflow));

        assertThatThrownBy(() -> workflowService.transitionStatus(dispatchId, WorkflowStatus.RECOVERING))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Invalid workflow transition: FAILED -> RECOVERING");

        verify(workflowRepository, never()).save(any());
    }

    @Test
    void scheduleRecoveryIncrementsRetryAndMovesFailedWorkflowToPending() {
        DispatchWorkflow workflow = failedWorkflow(2);
        when(workflowRepository.findByDispatchId(dispatchId)).thenReturn(Optional.of(workflow));
        when(workflowRepository.save(workflow)).thenReturn(workflow);

        DispatchWorkflow scheduled = workflowService.scheduleRecovery(dispatchId);

        assertThat(scheduled.getStatus()).isEqualTo(WorkflowStatus.RECOVERY_PENDING);
        assertThat(scheduled.getRetryCount()).isEqualTo(3);
        assertThat(scheduled.getUpdatedAt()).isNotNull();
    }

    @Test
    void scheduleRecoveryRejectsWorkflowThatExhaustedRetries() {
        DispatchWorkflow workflow = failedWorkflow(3);
        when(workflowRepository.findByDispatchId(dispatchId)).thenReturn(Optional.of(workflow));

        assertThatThrownBy(() -> workflowService.scheduleRecovery(dispatchId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Workflow is not eligible for recovery: " + dispatchId);

        verify(workflowRepository, never()).save(any());
        assertThat(workflow.getRetryCount()).isEqualTo(3);
        assertThat(workflow.getStatus()).isEqualTo(WorkflowStatus.FAILED);
    }

    @Test
    void scheduleRecoveryRejectsWorkflowThatIsNotFailed() {
        DispatchWorkflow workflow = failedWorkflow(0);
        workflow.setStatus(WorkflowStatus.RUNNING);
        when(workflowRepository.findByDispatchId(dispatchId)).thenReturn(Optional.of(workflow));

        assertThatThrownBy(() -> workflowService.scheduleRecovery(dispatchId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Workflow is not eligible for recovery: " + dispatchId);

        verify(workflowRepository, never()).save(any());
    }

    @Test
    void missingWorkflowThrows() {
        when(workflowRepository.findByDispatchId(dispatchId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> workflowService.updateCheckpoint(dispatchId, WorkflowStep.DRIVER_SELECTED))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Workflow not found for dispatch: " + dispatchId);
        assertThatThrownBy(() -> workflowService.recordFailure(dispatchId, "failed"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Workflow not found for dispatch: " + dispatchId);
        assertThatThrownBy(() -> workflowService.scheduleRecovery(dispatchId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Workflow not found for dispatch: " + dispatchId);
    }

    private DispatchWorkflow failedWorkflow(int retryCount) {
        return DispatchWorkflow.builder()
                .id(UUID.randomUUID())
                .rideId(rideId)
                .dispatchId(dispatchId)
                .status(WorkflowStatus.FAILED)
                .currentStep(WorkflowStep.DISPATCH_CREATED)
                .retryCount(retryCount)
                .build();
    }
}
