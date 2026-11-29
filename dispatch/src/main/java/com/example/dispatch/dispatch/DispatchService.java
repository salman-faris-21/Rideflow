package com.example.dispatch.dispatch;

import com.example.dispatch.dispatch.dto.DispatchRequestDto;
import com.example.dispatch.dispatch.dto.DispatchResponseDto;
import jakarta.transaction.Transactional;

import java.util.UUID;

public interface DispatchService {

    DispatchResponseDto startDispatch(DispatchRequestDto requestDto);
    void acceptAttempt(UUID dispatchId, UUID attemptId);
    void rejectAttempt(UUID dispatchId, UUID attemptId);
    void processExpiredAttempts();
    void completeRide(UUID rideId);
    void cancelRide(UUID rideId);

    @Transactional
    void startRide(UUID rideId);

    @org.springframework.transaction.annotation.Transactional
    void recoverDispatch(UUID dispatchId);
}