package com.apexbank.notification;

import com.apexbank.notification.domain.NotificationChannel;
import com.apexbank.notification.domain.NotificationEventType;
import com.apexbank.notification.dto.NotificationSendRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NotificationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void sendAndFetchRecipientHistory_endToEnd_succeeds() throws Exception {
        NotificationSendRequest request = new NotificationSendRequest(
                "456",
                "123",
                NotificationChannel.EMAIL,
                NotificationEventType.PAYMENT_RECEIPT,
                "customer@apexbank.com",
                null,
                "Your payment of LKR 1,500.00 was completed.",
                null
        );

        mockMvc.perform(post("/api/v1/notifications/send")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.referenceId").value("456"))
                .andExpect(jsonPath("$.recipientId").value("123"))
                .andExpect(jsonPath("$.status").value("SENT"));

        mockMvc.perform(get("/api/v1/notifications/recipient/{recipientId}", "123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].recipientId").value("123"));
    }
}
