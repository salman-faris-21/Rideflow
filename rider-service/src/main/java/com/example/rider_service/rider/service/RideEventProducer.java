package com.example.rider_service.rider.service;

import com.example.rider_service.rider.dto.DispatchRequestDto;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class RideEventProducer {

    private static final String TOPIC = "ride-requests";

    private final KafkaTemplate<String, DispatchRequestDto> kafkaTemplate;

    public RideEventProducer(KafkaTemplate<String, DispatchRequestDto> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publishRideRequested(UUID rideId, DispatchRequestDto request) {
        kafkaTemplate.send(TOPIC, rideId.toString(), request);
    }
}