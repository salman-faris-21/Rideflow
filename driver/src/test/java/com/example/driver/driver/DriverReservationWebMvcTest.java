package com.example.driver.driver;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DriverController.class)
class DriverReservationWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DriverService driverService;

    @Test
    void reserveDriverReturnsNoContentWhenReservationSucceeds() throws Exception {
        UUID driverId = UUID.randomUUID();
        when(driverService.reserveDriver(driverId)).thenReturn(true);

        mockMvc.perform(patch("/api/drivers/{driverId}/reserve", driverId))
                .andExpect(status().isNoContent());
    }

    @Test
    void reserveDriverReturnsConflictWhenDriverIsNotAvailable() throws Exception {
        UUID driverId = UUID.randomUUID();
        when(driverService.reserveDriver(driverId)).thenReturn(false);

        mockMvc.perform(patch("/api/drivers/{driverId}/reserve", driverId))
                .andExpect(status().isConflict());
    }
}
