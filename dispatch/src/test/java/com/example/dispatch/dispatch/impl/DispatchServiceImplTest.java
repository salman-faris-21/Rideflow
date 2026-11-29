package com.example.dispatch.dispatch.impl;

import com.example.dispatch.dispatch.AttemptStatus;
import com.example.dispatch.dispatch.Dispatch;
import com.example.dispatch.dispatch.DispatchRepository;
import com.example.dispatch.dispatch.DispatchStatus;
import com.example.dispatch.dispatch.attempts.DispatchAttempt;
import com.example.dispatch.dispatch.attempts.DispatchAttemptRepository;
import com.example.dispatch.dispatch.client.DriverClient;
import com.example.dispatch.dispatch.client.RideClient;
import com.example.dispatch.dispatch.dto.DispatchRequestDto;
import com.example.dispatch.dispatch.dto.DispatchResponseDto;
import com.example.dispatch.dispatch.dto.DriverResponseDto;
import com.example.dispatch.dispatch.util.DispatchCreator;
import com.example.dispatch.dispatch.websocket.RideUpdatePublisher;
import com.example.dispatch.dispatch.workflow.WorkflowService;
import com.example.dispatch.dispatch.workflow.WorkflowStatus;
import com.example.dispatch.dispatch.workflow.WorkflowStep;
import feign.FeignException;
import feign.Request;
import feign.RequestTemplate;
import feign.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DispatchServiceImplTest {

    private static final double PICKUP_LATITUDE = 12.9716;
    private static final double PICKUP_LONGITUDE = 77.5946;
    private static final double SEARCH_RADIUS_KM = 5.0;

    @Mock
    private DispatchRepository dispatchRepository;

    @Mock
    private DriverClient driverClient;

    @Mock
    private DispatchAttemptRepository dispatchAttemptRepository;

    @Mock
    private RideClient rideClient;

    @Mock
    private DispatchCreator dispatchCreator;

    @Mock
    private WorkflowService workflowService;

    @Mock
    private RideUpdatePublisher rideUpdatePublisher;

    @InjectMocks
    private DispatchServiceImpl dispatchService;

    private UUID rideId;
    private UUID dispatchId;
    private UUID firstDriverId;
    private UUID secondDriverId;

    @BeforeEach
    void setUp() {
        rideId = UUID.randomUUID();
        dispatchId = UUID.randomUUID();
        firstDriverId = UUID.randomUUID();
        secondDriverId = UUID.randomUUID();
    }

    @Test
    void startDispatchReturnsExistingDispatchWithoutStartingAnotherWorkflow() {
        Dispatch existing = searchingDispatch();
        existing.setAttemptCount(2);
        when(dispatchRepository.findByRideId(rideId)).thenReturn(Optional.of(existing));

        DispatchResponseDto response = dispatchService.startDispatch(request());

        assertThat(response.getDispatchId()).isEqualTo(dispatchId);
        assertThat(response.getRideId()).isEqualTo(rideId);
        assertThat(response.getStatus()).isEqualTo(DispatchStatus.SEARCHING);
        assertThat(response.getAttemptCount()).isEqualTo(2);
        verifyNoInteractions(dispatchCreator, workflowService, driverClient, rideClient);
    }

    @Test
    void startDispatchReservesNearestNewDriverAndCompletesWorkflow() {
        Dispatch dispatch = givenNewDispatch();
        when(dispatchAttemptRepository.findByDispatchId(dispatchId))
                .thenReturn(List.of(offeredAttempt(firstDriverId)));
        when(driverClient.findNearbyDrivers(PICKUP_LONGITUDE, PICKUP_LATITUDE, SEARCH_RADIUS_KM))
                .thenReturn(List.of(firstDriverId.toString(), secondDriverId.toString()));
        when(driverClient.getDriverById(firstDriverId)).thenReturn(driver(firstDriverId));
        when(driverClient.getDriverById(secondDriverId)).thenReturn(driver(secondDriverId));

        DispatchResponseDto response = dispatchService.startDispatch(request());

        assertThat(response.getStatus()).isEqualTo(DispatchStatus.SEARCHING);
        assertThat(response.getAttemptCount()).isEqualTo(1);
        assertThat(dispatch.getAttemptCount()).isEqualTo(1);
        verify(driverClient, never()).reserveDriver(firstDriverId);
        verify(driverClient).reserveDriver(secondDriverId);

        DispatchAttempt attempt = savedAttempt();
        assertThat(attempt.getDispatchId()).isEqualTo(dispatchId);
        assertThat(attempt.getDriverId()).isEqualTo(secondDriverId);
        assertThat(attempt.getStatus()).isEqualTo(AttemptStatus.OFFERED);
        assertThat(attempt.getExpiresAt()).isEqualTo(attempt.getOfferedAt().plusSeconds(30));

        InOrder workflow = inOrder(workflowService);
        workflow.verify(workflowService).createWorkflow(rideId, dispatchId);
        workflow.verify(workflowService).updateCheckpoint(dispatchId, WorkflowStep.DRIVER_SELECTED);
        workflow.verify(workflowService).updateCheckpoint(dispatchId, WorkflowStep.DRIVER_RESERVED);
        workflow.verify(workflowService).updateCheckpoint(dispatchId, WorkflowStep.ATTEMPT_CREATED);
        workflow.verify(workflowService).updateCheckpoint(dispatchId, WorkflowStep.MATCHING_COMPLETED);
        workflow.verify(workflowService).transitionStatus(dispatchId, WorkflowStatus.COMPLETED);
        verify(workflowService, never()).recordFailure(any(), any());
    }

    @Test
    void startDispatchSkipsConflictedDriverAndOffersTheNextOne() {
        Dispatch dispatch = givenNewDispatch();
        when(dispatchAttemptRepository.findByDispatchId(dispatchId)).thenReturn(List.of());
        when(driverClient.findNearbyDrivers(PICKUP_LONGITUDE, PICKUP_LATITUDE, SEARCH_RADIUS_KM))
                .thenReturn(List.of(firstDriverId.toString(), secondDriverId.toString()));
        when(driverClient.getDriverById(firstDriverId)).thenReturn(driver(firstDriverId));
        when(driverClient.getDriverById(secondDriverId)).thenReturn(driver(secondDriverId));
        doThrow(reservationConflict()).when(driverClient).reserveDriver(firstDriverId);

        DispatchResponseDto response = dispatchService.startDispatch(request());

        assertThat(response.getStatus()).isEqualTo(DispatchStatus.SEARCHING);
        assertThat(dispatch.getStatus()).isEqualTo(DispatchStatus.SEARCHING);
        assertThat(savedAttempt().getDriverId()).isEqualTo(secondDriverId);
        verify(driverClient).reserveDriver(secondDriverId);
        verify(rideClient, never()).failRide(any());
        verify(workflowService).transitionStatus(dispatchId, WorkflowStatus.COMPLETED);
    }

    @Test
    void startDispatchFailsWhenEveryNearbyDriverIsAlreadyReserved() {
        Dispatch dispatch = givenNewDispatch();
        when(dispatchAttemptRepository.findByDispatchId(dispatchId)).thenReturn(List.of());
        when(driverClient.findNearbyDrivers(PICKUP_LONGITUDE, PICKUP_LATITUDE, SEARCH_RADIUS_KM))
                .thenReturn(List.of(firstDriverId.toString(), secondDriverId.toString()));
        when(driverClient.getDriverById(firstDriverId)).thenReturn(driver(firstDriverId));
        when(driverClient.getDriverById(secondDriverId)).thenReturn(driver(secondDriverId));
        doThrow(reservationConflict()).when(driverClient).reserveDriver(any());

        DispatchResponseDto response = dispatchService.startDispatch(request());

        assertThat(response.getStatus()).isEqualTo(DispatchStatus.FAILED);
        assertThat(dispatch.getStatus()).isEqualTo(DispatchStatus.FAILED);
        verify(rideClient).failRide(rideId);
        verify(dispatchAttemptRepository, never()).save(any());
        verify(workflowService).recordFailure(dispatchId, "No eligible driver could be reserved");
        verify(workflowService, never()).transitionStatus(any(), any());
    }

    @Test
    void startDispatchRecordsFailureAndRethrowsUnexpectedMatchingError() {
        givenNewDispatch();
        when(driverClient.findNearbyDrivers(PICKUP_LONGITUDE, PICKUP_LATITUDE, SEARCH_RADIUS_KM))
                .thenThrow(new RuntimeException("redis unavailable"));

        assertThatThrownBy(() -> dispatchService.startDispatch(request()))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("redis unavailable");

        verify(workflowService).createWorkflow(rideId, dispatchId);
        verify(workflowService).recordFailure(dispatchId, "redis unavailable");
        verify(rideClient, never()).failRide(any());
    }

    @Test
    void acceptAttemptAssignsDispatchAndRide() {
        Dispatch dispatch = searchingDispatch();
        DispatchAttempt attempt = offeredAttempt(firstDriverId);
        when(dispatchRepository.findById(dispatchId)).thenReturn(Optional.of(dispatch));
        when(dispatchAttemptRepository.findById(attempt.getId())).thenReturn(Optional.of(attempt));

        dispatchService.acceptAttempt(dispatchId, attempt.getId());

        assertThat(attempt.getStatus()).isEqualTo(AttemptStatus.ACCEPTED);
        assertThat(attempt.getRespondedAt()).isNotNull();
        assertThat(dispatch.getStatus()).isEqualTo(DispatchStatus.ASSIGNED);
        assertThat(dispatch.getCompletedAt()).isNotNull();
        verify(dispatchAttemptRepository).save(attempt);
        verify(dispatchRepository).save(dispatch);
        verify(driverClient).markDriverBusy(firstDriverId);
        verify(rideClient).assignRide(rideId);
    }

    @Test
    void acceptAttemptRejectsAttemptFromAnotherDispatch() {
        DispatchAttempt attempt = offeredAttempt(firstDriverId);
        attempt.setDispatchId(UUID.randomUUID());
        when(dispatchRepository.findById(dispatchId)).thenReturn(Optional.of(searchingDispatch()));
        when(dispatchAttemptRepository.findById(attempt.getId())).thenReturn(Optional.of(attempt));

        assertThatThrownBy(() -> dispatchService.acceptAttempt(dispatchId, attempt.getId()))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Attempt does not belong to this dispatch");

        assertThat(attempt.getStatus()).isEqualTo(AttemptStatus.OFFERED);
        verifyNoInteractions(driverClient, rideClient);
        verify(dispatchAttemptRepository, never()).save(any());
    }

    @Test
    void acceptAttemptRejectsAttemptThatIsNoLongerOffered() {
        DispatchAttempt attempt = offeredAttempt(firstDriverId);
        attempt.setStatus(AttemptStatus.EXPIRED);
        when(dispatchRepository.findById(dispatchId)).thenReturn(Optional.of(searchingDispatch()));
        when(dispatchAttemptRepository.findById(attempt.getId())).thenReturn(Optional.of(attempt));

        assertThatThrownBy(() -> dispatchService.acceptAttempt(dispatchId, attempt.getId()))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Attempt is no longer available for acceptance");

        verifyNoInteractions(driverClient, rideClient);
        verify(dispatchRepository, never()).save(any());
    }

    @Test
    void rejectAttemptReleasesDriverAndOffersTheNextCandidate() {
        Dispatch dispatch = searchingDispatch();
        DispatchAttempt rejected = offeredAttempt(firstDriverId);
        when(dispatchRepository.findById(dispatchId)).thenReturn(Optional.of(dispatch));
        when(dispatchAttemptRepository.findById(rejected.getId())).thenReturn(Optional.of(rejected));
        when(dispatchAttemptRepository.findByDispatchId(dispatchId)).thenReturn(List.of(rejected));
        when(driverClient.findNearbyDrivers(PICKUP_LONGITUDE, PICKUP_LATITUDE, SEARCH_RADIUS_KM))
                .thenReturn(List.of(firstDriverId.toString(), secondDriverId.toString()));
        when(driverClient.getDriverById(firstDriverId)).thenReturn(driver(firstDriverId));
        when(driverClient.getDriverById(secondDriverId)).thenReturn(driver(secondDriverId));

        dispatchService.rejectAttempt(dispatchId, rejected.getId());

        assertThat(rejected.getStatus()).isEqualTo(AttemptStatus.REJECTED);
        assertThat(rejected.getRespondedAt()).isNotNull();
        verify(driverClient).releaseDriver(firstDriverId);
        verify(driverClient, never()).reserveDriver(firstDriverId);
        verify(driverClient).reserveDriver(secondDriverId);
        assertThat(offeredAttemptSavedAfterRejection().getDriverId()).isEqualTo(secondDriverId);
        assertThat(dispatch.getAttemptCount()).isEqualTo(1);
        verify(workflowService).transitionStatus(dispatchId, WorkflowStatus.COMPLETED);
    }

    @Test
    void rejectAttemptRejectsAttemptThatIsNoLongerOffered() {
        DispatchAttempt attempt = offeredAttempt(firstDriverId);
        attempt.setStatus(AttemptStatus.ACCEPTED);
        when(dispatchRepository.findById(dispatchId)).thenReturn(Optional.of(searchingDispatch()));
        when(dispatchAttemptRepository.findById(attempt.getId())).thenReturn(Optional.of(attempt));

        assertThatThrownBy(() -> dispatchService.rejectAttempt(dispatchId, attempt.getId()))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Attempt is no longer available for rejection");

        verify(driverClient, never()).releaseDriver(any());
        verify(dispatchAttemptRepository, never()).save(any());
    }

    @Test
    void processExpiredAttemptsReleasesDriverAndRematchesWhenExpiryWins() {
        Dispatch dispatch = searchingDispatch();
        DispatchAttempt expired = offeredAttempt(firstDriverId);
        when(dispatchAttemptRepository.findByStatusAndExpiresAtBefore(eq(AttemptStatus.OFFERED), any()))
                .thenReturn(List.of(expired));
        when(dispatchAttemptRepository.expireAttempt(
                eq(expired.getId()), eq(AttemptStatus.OFFERED), eq(AttemptStatus.EXPIRED), any()))
                .thenReturn(1);
        when(dispatchRepository.findById(dispatchId)).thenReturn(Optional.of(dispatch));
        when(dispatchAttemptRepository.findByDispatchId(dispatchId)).thenReturn(List.of(expired));
        when(driverClient.findNearbyDrivers(PICKUP_LONGITUDE, PICKUP_LATITUDE, SEARCH_RADIUS_KM))
                .thenReturn(List.of(secondDriverId.toString()));
        when(driverClient.getDriverById(secondDriverId)).thenReturn(driver(secondDriverId));

        dispatchService.processExpiredAttempts();

        verify(driverClient).releaseDriver(firstDriverId);
        verify(driverClient).reserveDriver(secondDriverId);
        assertThat(savedAttempt().getDriverId()).isEqualTo(secondDriverId);
        assertThat(dispatch.getStatus()).isEqualTo(DispatchStatus.SEARCHING);
    }

    @Test
    void processExpiredAttemptsDoesNothingWhenAttemptWasAlreadyResolved() {
        DispatchAttempt expired = offeredAttempt(firstDriverId);
        when(dispatchAttemptRepository.findByStatusAndExpiresAtBefore(eq(AttemptStatus.OFFERED), any()))
                .thenReturn(List.of(expired));
        when(dispatchAttemptRepository.expireAttempt(
                eq(expired.getId()), eq(AttemptStatus.OFFERED), eq(AttemptStatus.EXPIRED), any()))
                .thenReturn(0);

        dispatchService.processExpiredAttempts();

        verifyNoInteractions(driverClient, rideClient, dispatchRepository);
    }

    @Test
    void cancelRideReleasesOfferedDriver() {
        Dispatch dispatch = searchingDispatch();
        DispatchAttempt offered = offeredAttempt(firstDriverId);
        when(dispatchRepository.findByRideId(rideId)).thenReturn(Optional.of(dispatch));
        when(dispatchAttemptRepository.findByDispatchIdAndStatus(dispatchId, AttemptStatus.OFFERED))
                .thenReturn(List.of(offered));
        when(dispatchAttemptRepository.findByDispatchIdAndStatus(dispatchId, AttemptStatus.ACCEPTED))
                .thenReturn(List.of());

        dispatchService.cancelRide(rideId);

        assertThat(offered.getStatus()).isEqualTo(AttemptStatus.CANCELLED);
        assertThat(offered.getRespondedAt()).isNotNull();
        assertThat(dispatch.getStatus()).isEqualTo(DispatchStatus.CANCELLED);
        verify(driverClient).releaseDriver(firstDriverId);
        verify(driverClient, never()).markDriverAvailable(any());
        verify(rideClient).cancelRideStatus(rideId);
        verify(dispatchRepository).save(dispatch);
    }

    @Test
    void cancelRideReturnsAcceptedDriverToAvailable() {
        Dispatch dispatch = searchingDispatch();
        dispatch.setStatus(DispatchStatus.ASSIGNED);
        DispatchAttempt accepted = offeredAttempt(firstDriverId);
        accepted.setStatus(AttemptStatus.ACCEPTED);
        when(dispatchRepository.findByRideId(rideId)).thenReturn(Optional.of(dispatch));
        when(dispatchAttemptRepository.findByDispatchIdAndStatus(dispatchId, AttemptStatus.OFFERED))
                .thenReturn(List.of());
        when(dispatchAttemptRepository.findByDispatchIdAndStatus(dispatchId, AttemptStatus.ACCEPTED))
                .thenReturn(List.of(accepted));

        dispatchService.cancelRide(rideId);

        assertThat(accepted.getStatus()).isEqualTo(AttemptStatus.CANCELLED);
        assertThat(dispatch.getStatus()).isEqualTo(DispatchStatus.CANCELLED);
        verify(driverClient).markDriverAvailable(firstDriverId);
        verify(driverClient, never()).releaseDriver(any());
        verify(rideClient).cancelRideStatus(rideId);
    }

    @ParameterizedTest
    @EnumSource(value = DispatchStatus.class, names = {"COMPLETED", "CANCELLED", "FAILED"})
    void cancelRideRejectsTerminalDispatch(DispatchStatus status) {
        Dispatch dispatch = searchingDispatch();
        dispatch.setStatus(status);
        when(dispatchRepository.findByRideId(rideId)).thenReturn(Optional.of(dispatch));

        assertThatThrownBy(() -> dispatchService.cancelRide(rideId))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Dispatch cannot be cancelled");

        verifyNoInteractions(driverClient, rideClient, dispatchAttemptRepository);
        assertThat(dispatch.getStatus()).isEqualTo(status);
    }

    @Test
    void completeRideFinishesAssignedRideAndFreesDriver() {
        Dispatch dispatch = searchingDispatch();
        dispatch.setStatus(DispatchStatus.ASSIGNED);
        DispatchAttempt accepted = offeredAttempt(firstDriverId);
        accepted.setStatus(AttemptStatus.ACCEPTED);
        when(dispatchRepository.findByRideId(rideId)).thenReturn(Optional.of(dispatch));
        when(dispatchAttemptRepository.findByDispatchIdAndStatus(dispatchId, AttemptStatus.ACCEPTED))
                .thenReturn(List.of(accepted));

        dispatchService.completeRide(rideId);

        assertThat(dispatch.getStatus()).isEqualTo(DispatchStatus.COMPLETED);
        verify(rideClient).completeRide(rideId);
        verify(driverClient).markDriverAvailable(firstDriverId);
        verify(dispatchRepository).save(dispatch);
    }

    @Test
    void completeRideRejectsDispatchThatIsNotAssigned() {
        Dispatch dispatch = searchingDispatch();
        when(dispatchRepository.findByRideId(rideId)).thenReturn(Optional.of(dispatch));

        assertThatThrownBy(() -> dispatchService.completeRide(rideId))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Ride is not currently assigned");

        verifyNoInteractions(rideClient, driverClient);
    }

    @Test
    void startRideDelegatesOnlyWhenDispatchIsAssignedAndAccepted() {
        Dispatch dispatch = searchingDispatch();
        dispatch.setStatus(DispatchStatus.ASSIGNED);
        DispatchAttempt accepted = offeredAttempt(firstDriverId);
        accepted.setStatus(AttemptStatus.ACCEPTED);
        when(dispatchRepository.findByRideId(rideId)).thenReturn(Optional.of(dispatch));
        when(dispatchAttemptRepository.findByDispatchIdAndStatus(dispatchId, AttemptStatus.ACCEPTED))
                .thenReturn(List.of(accepted));

        dispatchService.startRide(rideId);

        verify(rideClient).startRide(rideId);
        assertThat(dispatch.getStatus()).isEqualTo(DispatchStatus.ASSIGNED);
    }

    @Test
    void startRideRejectsWhenNoAttemptWasAccepted() {
        Dispatch dispatch = searchingDispatch();
        dispatch.setStatus(DispatchStatus.ASSIGNED);
        when(dispatchRepository.findByRideId(rideId)).thenReturn(Optional.of(dispatch));
        when(dispatchAttemptRepository.findByDispatchIdAndStatus(dispatchId, AttemptStatus.ACCEPTED))
                .thenReturn(List.of());

        assertThatThrownBy(() -> dispatchService.startRide(rideId))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Accepted attempt not found");

        verifyNoInteractions(rideClient, driverClient);
    }

    @ParameterizedTest
    @EnumSource(value = DispatchStatus.class, names = {"SEARCHING", "PENDING"})
    void recoverDispatchRematchesEligibleDispatch(DispatchStatus status) {
        Dispatch dispatch = searchingDispatch();
        dispatch.setStatus(status);
        when(dispatchRepository.findById(dispatchId)).thenReturn(Optional.of(dispatch));
        when(dispatchAttemptRepository.findByDispatchId(dispatchId)).thenReturn(List.of());
        when(driverClient.findNearbyDrivers(PICKUP_LONGITUDE, PICKUP_LATITUDE, SEARCH_RADIUS_KM))
                .thenReturn(List.of(firstDriverId.toString()));
        when(driverClient.getDriverById(firstDriverId)).thenReturn(driver(firstDriverId));

        dispatchService.recoverDispatch(dispatchId);

        verify(driverClient).reserveDriver(firstDriverId);
        assertThat(savedAttempt().getDriverId()).isEqualTo(firstDriverId);
        verify(workflowService).transitionStatus(dispatchId, WorkflowStatus.COMPLETED);
    }

    @ParameterizedTest
    @EnumSource(value = DispatchStatus.class, names = {"ASSIGNED", "COMPLETED", "FAILED", "CANCELLED"})
    void recoverDispatchRejectsIneligibleDispatch(DispatchStatus status) {
        Dispatch dispatch = searchingDispatch();
        dispatch.setStatus(status);
        when(dispatchRepository.findById(dispatchId)).thenReturn(Optional.of(dispatch));

        assertThatThrownBy(() -> dispatchService.recoverDispatch(dispatchId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Dispatch is not eligible for recovery");

        verifyNoInteractions(driverClient, rideClient, workflowService);
    }

    private Dispatch givenNewDispatch() {
        Dispatch dispatch = searchingDispatch();
        when(dispatchRepository.findByRideId(rideId)).thenReturn(Optional.empty());
        when(dispatchCreator.createDispatch(any(DispatchRequestDto.class))).thenReturn(dispatch);
        return dispatch;
    }

    private Dispatch searchingDispatch() {
        return Dispatch.builder()
                .id(dispatchId)
                .rideId(rideId)
                .status(DispatchStatus.SEARCHING)
                .attemptCount(0)
                .pickupLatitude(PICKUP_LATITUDE)
                .pickupLongitude(PICKUP_LONGITUDE)
                .build();
    }

    private DispatchRequestDto request() {
        return new DispatchRequestDto(rideId, PICKUP_LATITUDE, PICKUP_LONGITUDE);
    }

    private DriverResponseDto driver(UUID driverId) {
        DriverResponseDto driver = new DriverResponseDto();
        driver.setId(driverId);
        return driver;
    }

    private DispatchAttempt offeredAttempt(UUID driverId) {
        return DispatchAttempt.builder()
                .id(UUID.randomUUID())
                .dispatchId(dispatchId)
                .driverId(driverId)
                .status(AttemptStatus.OFFERED)
                .build();
    }

    private DispatchAttempt savedAttempt() {
        ArgumentCaptor<DispatchAttempt> captor = ArgumentCaptor.forClass(DispatchAttempt.class);
        verify(dispatchAttemptRepository).save(captor.capture());
        return captor.getValue();
    }

    private DispatchAttempt offeredAttemptSavedAfterRejection() {
        ArgumentCaptor<DispatchAttempt> captor = ArgumentCaptor.forClass(DispatchAttempt.class);
        verify(dispatchAttemptRepository, times(2)).save(captor.capture());
        return captor.getAllValues().stream()
                .filter(attempt -> attempt.getStatus() == AttemptStatus.OFFERED)
                .findFirst()
                .orElseThrow();
    }

    private static FeignException.Conflict reservationConflict() {
        Request request = Request.create(
                Request.HttpMethod.PATCH,
                "/api/drivers/reserve",
                Map.of(),
                new byte[0],
                StandardCharsets.UTF_8,
                new RequestTemplate());
        Response response = Response.builder()
                .status(409)
                .reason("Conflict")
                .request(request)
                .headers(Map.of())
                .body(new byte[0])
                .build();
        return (FeignException.Conflict) FeignException.errorStatus("DriverClient#reserveDriver", response);
    }
}
