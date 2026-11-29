package com.example.driver.driver.websocket;

import com.example.driver.driver.dto.DriverLocationUpdate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.UUID;

@Component
public class DispatchLocationPublisher {

    private static final Logger log = LoggerFactory.getLogger(DispatchLocationPublisher.class);

    private final RestClient restClient;

    public DispatchLocationPublisher(@Value("${dispatch.service.url:http://localhost:8083}") String dispatchUrl) {
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory();
        requestFactory.setReadTimeout(Duration.ofSeconds(2));
        this.restClient = RestClient.builder()
                .baseUrl(dispatchUrl)
                .requestFactory(requestFactory)
                .build();
    }

    public void publish(UUID driverId, Double latitude, Double longitude) {
        try {
            restClient.post()
                    .uri("/api/dispatches/locations")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new DriverLocationUpdate(driverId, latitude, longitude))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RuntimeException ex) {
            log.warn("Location was stored, but the ride update channel did not accept it: {}", ex.getMessage());
        }
    }
}
