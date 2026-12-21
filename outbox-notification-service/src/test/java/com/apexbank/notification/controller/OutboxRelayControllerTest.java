package com.apexbank.notification.controller;

import com.apexbank.notification.config.SecurityConfig;
import com.apexbank.notification.dto.OutboxRelayResponse;
import com.apexbank.notification.exception.GlobalExceptionHandler;
import com.apexbank.notification.service.OutboxRelayService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = OutboxRelayController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class OutboxRelayControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OutboxRelayService outboxRelayService;

    @Test
    void relayOutboxEvents_returnsRelaySummary() throws Exception {
        UUID eventId = UUID.randomUUID();
        OutboxRelayResponse response = new OutboxRelayResponse(
                1,
                1,
                0,
                List.of(eventId),
                Instant.parse("2026-12-18T18:15:00Z")
        );

        when(outboxRelayService.relayUnpublishedEvents()).thenReturn(response);

        mockMvc.perform(post("/api/v1/outbox/relay"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalFound").value(1))
                .andExpect(jsonPath("$.processedCount").value(1))
                .andExpect(jsonPath("$.failedCount").value(0))
                .andExpect(jsonPath("$.relayedEventIds[0]").value(eventId.toString()));
    }
}
