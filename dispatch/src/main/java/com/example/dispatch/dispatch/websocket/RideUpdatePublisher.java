package com.example.dispatch.dispatch.websocket;

import com.example.dispatch.dispatch.dto.RideUpdate;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RideUpdatePublisher {

    private final SimpMessagingTemplate messagingTemplate;

    public void publish(RideUpdate update) {
        if (update.getRideId() == null) {
            return;
        }
        messagingTemplate.convertAndSend("/topic/rides/" + update.getRideId(), update);
    }
}
