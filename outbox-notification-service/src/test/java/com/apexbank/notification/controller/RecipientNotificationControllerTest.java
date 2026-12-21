package com.apexbank.notification.controller;

import com.apexbank.notification.config.SecurityConfig;
import com.apexbank.notification.domain.NotificationChannel;
import com.apexbank.notification.domain.NotificationEventType;
import com.apexbank.notification.domain.NotificationStatus;
import com.apexbank.notification.dto.NotificationResponse;
import com.apexbank.notification.exception.GlobalExceptionHandler;
import com.apexbank.notification.service.NotificationDispatchService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = RecipientNotificationController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class RecipientNotificationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private NotificationDispatchService notificationDispatchService;

    @Test
    void getNotificationsByRecipient_returnsHistoryList() throws Exception {
        UUID firstId = UUID.randomUUID();
        UUID secondId = UUID.randomUUID();
        List<NotificationResponse> history = List.of(
                new NotificationResponse(
                        secondId,
                        "LOAN-2002",
                        "CUST-001",
                        NotificationChannel.SMS,
                        NotificationEventType.LOAN_DECISION,
                        "+94771234567",
                        "Loan Approved",
                        "Your micro-loan has been approved.",
                        NotificationStatus.SENT,
                        "Immediate SMS notification dispatched to +94771234567 for LOAN_DECISION",
                        Instant.parse("2026-12-18T10:15:00Z")
                ),
                new NotificationResponse(
                        firstId,
                        "PAY-1001",
                        "CUST-001",
                        NotificationChannel.EMAIL,
                        NotificationEventType.PAYMENT_RECEIPT,
                        "customer@apexbank.com",
                        "Payment Receipt",
                        "Your payment of LKR 1,500.00 succeeded.",
                        NotificationStatus.SENT,
                        "Immediate email notification dispatched to customer@apexbank.com for PAYMENT_RECEIPT",
                        Instant.parse("2026-12-18T09:00:00Z")
                )
        );

        when(notificationDispatchService.getNotificationsByRecipient("CUST-001")).thenReturn(history);

        mockMvc.perform(get("/api/v1/notifications/recipient/{recipientId}", "CUST-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].notificationId").value(secondId.toString()))
                .andExpect(jsonPath("$[0].recipientId").value("CUST-001"))
                .andExpect(jsonPath("$[0].channel").value("SMS"))
                .andExpect(jsonPath("$[0].status").value("SENT"))
                .andExpect(jsonPath("$[1].notificationId").value(firstId.toString()))
                .andExpect(jsonPath("$[1].eventType").value("PAYMENT_RECEIPT"));
    }

    @Test
    void getNotificationsByRecipient_blankRecipientId_returnsBadRequest() throws Exception {
        when(notificationDispatchService.getNotificationsByRecipient("   "))
                .thenThrow(new IllegalArgumentException("Recipient ID must not be blank"));

        mockMvc.perform(get("/api/v1/notifications/recipient/{recipientId}", "   "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Recipient ID must not be blank"));
    }
}
