package com.example.dispatch.dispatch.consumer;

import com.example.dispatch.dispatch.DispatchService;
import com.example.dispatch.dispatch.dto.DispatchRequestDto;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class DispatchKafkaConsumer {

    private final DispatchService dispatchService;

    @KafkaListener(
            topics = "ride-requests",
            groupId = "dispatch-service"
    )
    public void consumeRideRequest(DispatchRequestDto requestDto) {

        log.info("Received ride request from Kafka: {}", requestDto.getRideId());

        dispatchService.startDispatch(requestDto);
    }
}