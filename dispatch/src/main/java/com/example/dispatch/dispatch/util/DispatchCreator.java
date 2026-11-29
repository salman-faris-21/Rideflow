package com.example.dispatch.dispatch.util;

import com.example.dispatch.dispatch.Dispatch;
import com.example.dispatch.dispatch.DispatchRepository;
import com.example.dispatch.dispatch.DispatchStatus;
import com.example.dispatch.dispatch.dto.DispatchRequestDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class DispatchCreator {

    private final DispatchRepository dispatchRepository;

    @Transactional
    public Dispatch createDispatch(DispatchRequestDto requestDto) {

        Dispatch dispatch = new Dispatch();

        dispatch.setRideId(requestDto.getRideId());
        dispatch.setPickupLatitude(requestDto.getPickupLatitude());
        dispatch.setPickupLongitude(requestDto.getPickupLongitude());

        dispatch.setStatus(DispatchStatus.SEARCHING);
        dispatch.setAttemptCount(0);
        dispatch.setStartedAt(LocalDateTime.now());

        return dispatchRepository.saveAndFlush(dispatch);
    }
}