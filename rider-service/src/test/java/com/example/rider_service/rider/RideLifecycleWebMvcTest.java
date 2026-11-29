package com.example.rider_service.rider;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RideController.class)
class RideLifecycleWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RideService rideService;

    @ParameterizedTest
    @ValueSource(strings = {"assign", "start", "complete", "fail", "cancel-status"})
    void lifecycleCommandsAreExposedUnderApiAndRideId(String action) throws Exception {
        UUID rideId = UUID.randomUUID();

        mockMvc.perform(patch("/api/{rideId}/{action}", rideId, action))
                .andExpect(status().isNoContent());

        switch (action) {
            case "assign" -> verify(rideService).assignRide(rideId);
            case "start" -> verify(rideService).startRide(rideId);
            case "complete" -> verify(rideService).completeRide(rideId);
            case "fail" -> verify(rideService).failRide(rideId);
            case "cancel-status" -> verify(rideService).cancelRideStatus(rideId);
            default -> throw new IllegalArgumentException(action);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"assign", "start", "complete", "fail", "cancel-status"})
    void ridePrefixedLifecyclePathsAreNotMapped(String action) throws Exception {
        UUID rideId = UUID.randomUUID();

        mockMvc.perform(patch("/api/rides/{rideId}/{action}", rideId, action))
                .andExpect(status().isNotFound());

        verifyNoInteractions(rideService);
    }

    @Test
    void riderCancelUsesTheRidesCollectionPath() throws Exception {
        UUID rideId = UUID.randomUUID();

        mockMvc.perform(patch("/api/rides/{rideId}/cancel", rideId))
                .andExpect(status().isOk());

        verify(rideService).cancelRide(rideId);
    }
}
