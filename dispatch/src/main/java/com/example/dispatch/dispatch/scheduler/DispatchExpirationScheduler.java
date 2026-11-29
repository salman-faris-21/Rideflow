package com.example.dispatch.dispatch.scheduler;

import com.example.dispatch.dispatch.DispatchService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class DispatchExpirationScheduler {

    private final DispatchService dispatchService;

    public DispatchExpirationScheduler(DispatchService dispatchService) {
        this.dispatchService = dispatchService;
    }

    @Scheduled(fixedRate = 5000)
    public void checkExpiredOffers() {
        dispatchService.processExpiredAttempts();
    }
}