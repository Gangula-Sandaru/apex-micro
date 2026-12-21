package com.apexbank.notification.controller;

import com.apexbank.notification.config.SecurityConfig;
import com.apexbank.notification.domain.NotificationChannel;
import com.apexbank.notification.domain.NotificationEventType;
import com.apexbank.notification.domain.NotificationStatus;
import com.apexbank.notification.dto.NotificationResponse;
import com.apexbank.notification.dto.NotificationSendRequest;
import com.apexbank.notification.exception.GlobalExceptionHandler;
import com.apexbank.notification.exception.NotificationNotFoundException;
import com.apexbank.notification.service.NotificationDispatchService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = NotificationController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class NotificationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private NotificationDispatchService notificationDispatchService;

    @Test
    void sendNotification_validRequest_returnsCreated() throws Exception {
        UUID notificationId = UUID.randomUUID();
        NotificationSendRequest request = new NotificationSendRequest(
                "PAY-1001",
                "CUST-001",
                NotificationChannel.EMAIL,
                NotificationEventType.PAYMENT_RECEIPT,
                "customer@apexbank.com",
                "Payment Receipt",
                "Your payment of LKR 1,500.00 succeeded.",
                Map.of("amount", "1500.00")
        );
        NotificationResponse response = new NotificationResponse(
                notificationId,
                "PAY-1001",
                "CUST-001",
                NotificationChannel.EMAIL,
                NotificationEventType.PAYMENT_RECEIPT,
                "customer@apexbank.com",
                "Payment Receipt",
                "Your payment of LKR 1,500.00 succeeded.",
                NotificationStatus.SENT,
                "Immediate email notification dispatched to customer@apexbank.com for PAYMENT_RECEIPT",
                Instant.now()
        );

        when(notificationDispatchService.sendImmediate(any(NotificationSendRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/v1/notifications/send")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.notificationId").value(notificationId.toString()))
                .andExpect(jsonPath("$.channel").value("EMAIL"))
                .andExpect(jsonPath("$.eventType").value("PAYMENT_RECEIPT"))
                .andExpect(jsonPath("$.status").value("SENT"));
    }

    @Test
    void sendNotification_missingRequiredFields_returnsBadRequest() throws Exception {
        String invalidPayload = """
                {
                  "referenceId": "",
                  "recipientId": "CUST-001",
                  "channel": "EMAIL",
                  "eventType": "LOAN_DECISION",
                  "destination": "",
                  "message": ""
                }
                """;

        mockMvc.perform(post("/api/v1/notifications/send")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").exists());
    }

    @Test
    void getNotification_unknownId_returnsNotFound() throws Exception {
        UUID notificationId = UUID.randomUUID();
        when(notificationDispatchService.getNotification(notificationId))
                .thenThrow(new NotificationNotFoundException(notificationId));

        mockMvc.perform(get("/api/v1/notifications/{notificationId}", notificationId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Notification not found: " + notificationId));
    }
}
