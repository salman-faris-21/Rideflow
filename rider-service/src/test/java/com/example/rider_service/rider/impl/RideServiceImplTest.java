package com.example.rider_service.rider.impl;

import com.example.rider_service.rider.Ride;
import com.example.rider_service.rider.RideRepository;
import com.example.rider_service.rider.RideStatus;
import com.example.rider_service.rider.client.DispatchClient;
import com.example.rider_service.rider.dto.DispatchRequestDto;
import com.example.rider_service.rider.dto.RideRequestDto;
import com.example.rider_service.rider.dto.RideResponseDto;
import com.example.rider_service.rider.mapper.RideMapper;
import com.example.rider_service.rider.service.RideEventProducer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RideServiceImplTest {

    @Mock
    private RideRepository rideRepository;

    @Mock
    private RideMapper rideMapper;

    @Mock
    private DispatchClient dispatchClient;

    @Mock
    private RideEventProducer rideEventProducer;

    @InjectMocks
    private RideServiceImpl rideService;

    @Test
    void createRidePersistsRequestedRideAndPublishesEvent() {
        UUID rideId = UUID.randomUUID();
        RideRequestDto request = new RideRequestDto();
        request.setRiderId(UUID.randomUUID());

        Ride mapped = new Ride();
        DispatchRequestDto dispatchRequest = new DispatchRequestDto();
        RideResponseDto response = new RideResponseDto();
        response.setId(rideId);
        response.setStatus(RideStatus.REQUESTED);

        when(rideMapper.toEntity(request)).thenReturn(mapped);
        when(rideRepository.save(mapped)).thenAnswer(invocation -> {
            Ride saved = invocation.getArgument(0);
            saved.setId(rideId);
            return saved;
        });
        when(rideMapper.toDispatchDto(mapped)).thenReturn(dispatchRequest);
        when(rideMapper.toDto(mapped)).thenReturn(response);

        RideResponseDto result = rideService.createRide(request);

        assertThat(result).isSameAs(response);
        assertThat(mapped.getStatus()).isEqualTo(RideStatus.REQUESTED);
        assertThat(mapped.getRequestedAt()).isNotNull();
        assertThat(mapped.getUpdatedAt()).isNotNull();
        verify(rideEventProducer).publishRideRequested(rideId, dispatchRequest);
        verifyNoInteractions(dispatchClient);
    }

    @ParameterizedTest
    @EnumSource(value = RideStatus.class, names = {"COMPLETED", "CANCELLED", "FAILED"})
    void cancelRideRejectsTerminalStatus(RideStatus status) {
        UUID rideId = UUID.randomUUID();
        Ride ride = ride(rideId, status);
        when(rideRepository.findById(rideId)).thenReturn(Optional.of(ride));

        assertThatThrownBy(() -> rideService.cancelRide(rideId))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Ride cannot be cancelled");

        verifyNoInteractions(dispatchClient);
        assertThat(ride.getStatus()).isEqualTo(status);
    }

    @Test
    void cancelRideDelegatesToDispatchAndReturnsReloadedRide() {
        UUID rideId = UUID.randomUUID();
        Ride original = ride(rideId, RideStatus.MATCHING);
        Ride reloaded = ride(rideId, RideStatus.CANCELLED);
        RideResponseDto response = new RideResponseDto();
        response.setStatus(RideStatus.CANCELLED);

        when(rideRepository.findById(rideId)).thenReturn(Optional.of(original), Optional.of(reloaded));
        when(rideMapper.toDto(reloaded)).thenReturn(response);

        RideResponseDto result = rideService.cancelRide(rideId);

        assertThat(result.getStatus()).isEqualTo(RideStatus.CANCELLED);
        assertThat(original.getStatus()).isEqualTo(RideStatus.MATCHING);
        verify(dispatchClient).cancelRide(rideId);
        verify(rideRepository, never()).save(any());
    }

    @ParameterizedTest
    @EnumSource(value = RideStatus.class, names = {"COMPLETED", "CANCELLED", "FAILED"})
    void cancelRideStatusRejectsTerminalStatus(RideStatus status) {
        UUID rideId = UUID.randomUUID();
        Ride ride = ride(rideId, status);
        when(rideRepository.findById(rideId)).thenReturn(Optional.of(ride));

        assertThatThrownBy(() -> rideService.cancelRideStatus(rideId))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Ride cannot be cancelled");

        verify(rideRepository, never()).save(any());
        assertThat(ride.getStatus()).isEqualTo(status);
    }

    @Test
    void cancelRideStatusMarksRideCancelled() {
        UUID rideId = UUID.randomUUID();
        Ride ride = ride(rideId, RideStatus.DRIVER_ASSIGNED);
        when(rideRepository.findById(rideId)).thenReturn(Optional.of(ride));

        rideService.cancelRideStatus(rideId);

        assertThat(ride.getStatus()).isEqualTo(RideStatus.CANCELLED);
        assertThat(ride.getCancelledAt()).isNotNull();
        assertThat(ride.getCancellationReason()).isEqualTo("Cancelled by rider");
        assertThat(ride.getUpdatedAt()).isNotNull();
        verify(rideRepository).save(ride);
    }

    @Test
    void assignRideMovesMatchingRideToDriverAssigned() {
        UUID rideId = UUID.randomUUID();
        Ride ride = ride(rideId, RideStatus.MATCHING);
        when(rideRepository.findById(rideId)).thenReturn(Optional.of(ride));

        rideService.assignRide(rideId);

        assertThat(ride.getStatus()).isEqualTo(RideStatus.DRIVER_ASSIGNED);
        assertThat(ride.getUpdatedAt()).isNotNull();
        verify(rideRepository).save(ride);
    }

    @ParameterizedTest
    @EnumSource(value = RideStatus.class, names = {"REQUESTED", "DRIVER_ASSIGNED", "IN_PROGRESS"})
    void assignRideRejectsStatusOtherThanMatching(RideStatus status) {
        UUID rideId = UUID.randomUUID();
        Ride ride = ride(rideId, status);
        when(rideRepository.findById(rideId)).thenReturn(Optional.of(ride));

        assertThatThrownBy(() -> rideService.assignRide(rideId))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Ride is not in matching state");

        verify(rideRepository, never()).save(any());
        assertThat(ride.getStatus()).isEqualTo(status);
    }

    @Test
    void startRideMovesAssignedRideToInProgress() {
        UUID rideId = UUID.randomUUID();
        Ride ride = ride(rideId, RideStatus.DRIVER_ASSIGNED);
        when(rideRepository.findById(rideId)).thenReturn(Optional.of(ride));

        rideService.startRide(rideId);

        assertThat(ride.getStatus()).isEqualTo(RideStatus.IN_PROGRESS);
        verify(rideRepository).save(ride);
    }

    @Test
    void startRideRejectsRideThatIsNotAssigned() {
        UUID rideId = UUID.randomUUID();
        Ride ride = ride(rideId, RideStatus.MATCHING);
        when(rideRepository.findById(rideId)).thenReturn(Optional.of(ride));

        assertThatThrownBy(() -> rideService.startRide(rideId))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Ride cannot be started in its current state");

        verify(rideRepository, never()).save(any());
    }

    @Test
    void completeRideMovesInProgressRideToCompleted() {
        UUID rideId = UUID.randomUUID();
        Ride ride = ride(rideId, RideStatus.IN_PROGRESS);
        when(rideRepository.findById(rideId)).thenReturn(Optional.of(ride));

        rideService.completeRide(rideId);

        assertThat(ride.getStatus()).isEqualTo(RideStatus.COMPLETED);
        verify(rideRepository).save(ride);
    }

    @Test
    void completeRideRejectsRideThatIsNotInProgress() {
        UUID rideId = UUID.randomUUID();
        Ride ride = ride(rideId, RideStatus.DRIVER_ASSIGNED);
        when(rideRepository.findById(rideId)).thenReturn(Optional.of(ride));

        assertThatThrownBy(() -> rideService.completeRide(rideId))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Ride cannot be completed in its current state");

        verify(rideRepository, never()).save(any());
    }

    @Test
    void failRideMovesMatchingRideToFailed() {
        UUID rideId = UUID.randomUUID();
        Ride ride = ride(rideId, RideStatus.MATCHING);
        when(rideRepository.findById(rideId)).thenReturn(Optional.of(ride));

        rideService.failRide(rideId);

        assertThat(ride.getStatus()).isEqualTo(RideStatus.FAILED);
        verify(rideRepository).save(ride);
    }

    @Test
    void failRideRejectsRideThatIsNotMatching() {
        UUID rideId = UUID.randomUUID();
        Ride ride = ride(rideId, RideStatus.REQUESTED);
        when(rideRepository.findById(rideId)).thenReturn(Optional.of(ride));

        assertThatThrownBy(() -> rideService.failRide(rideId))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Ride is not in MATCHING state");

        verify(rideRepository, never()).save(any());
    }

    @Test
    void getRideByIdThrowsWhenRideIsMissing() {
        UUID rideId = UUID.randomUUID();
        when(rideRepository.findById(rideId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> rideService.getRideById(rideId))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Ride not found");
    }

    @Test
    void getActiveRideQueriesActiveStatusesAndThrowsWhenNoneExist() {
        UUID riderId = UUID.randomUUID();
        when(rideRepository.findFirstByRiderIdAndStatusInOrderByRequestedAtDesc(eq(riderId), any()))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> rideService.getActiveRide(riderId))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("No active ride found");

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<RideStatus>> statuses = ArgumentCaptor.forClass(List.class);
        verify(rideRepository).findFirstByRiderIdAndStatusInOrderByRequestedAtDesc(eq(riderId), statuses.capture());
        assertThat(statuses.getValue()).containsExactly(
                RideStatus.REQUESTED,
                RideStatus.MATCHING,
                RideStatus.DRIVER_ASSIGNED,
                RideStatus.ACCEPTED,
                RideStatus.IN_PROGRESS
        );
    }

    @Test
    void transitionsThrowWhenRideIsMissing() {
        UUID rideId = UUID.randomUUID();
        when(rideRepository.findById(rideId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> rideService.cancelRide(rideId))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Ride not found");
        assertThatThrownBy(() -> rideService.assignRide(rideId))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Ride not found");
        assertThatThrownBy(() -> rideService.startRide(rideId))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Ride not found");
        assertThatThrownBy(() -> rideService.completeRide(rideId))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Ride not found");
        assertThatThrownBy(() -> rideService.failRide(rideId))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Ride not found");
        assertThatThrownBy(() -> rideService.cancelRideStatus(rideId))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Ride not found");
    }

    private static Ride ride(UUID rideId, RideStatus status) {
        Ride ride = new Ride();
        ride.setId(rideId);
        ride.setStatus(status);
        return ride;
    }
}
