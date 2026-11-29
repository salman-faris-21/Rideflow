package com.example.driver.driver.websocket;

import com.example.driver.driver.DriverService;
import com.example.driver.driver.dto.DriverLocationRequestDto;
import com.example.driver.driver.dto.DriverLocationUpdate;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.util.UUID;

@Controller
@RequiredArgsConstructor
public class DriverLocationWebSocketHandler {

    private final DriverService driverService;
    private final SimpMessagingTemplate messagingTemplate;

    @MessageMapping("/drivers/{driverId}/location")
    public void updateLocation(
            @DestinationVariable UUID driverId,
            DriverLocationRequestDto requestDto) {

        driverService.updateLocation(driverId, requestDto);

        DriverLocationUpdate update = new DriverLocationUpdate(
                driverId,
                requestDto.getLatitude(),
                requestDto.getLongitude()
        );
        messagingTemplate.convertAndSend("/topic/drivers/locations", update);
        messagingTemplate.convertAndSend("/topic/drivers/" + driverId + "/location", update);
    }
}