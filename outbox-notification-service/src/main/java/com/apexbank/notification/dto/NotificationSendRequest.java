package com.apexbank.notification.dto;

import com.apexbank.notification.domain.NotificationChannel;
import com.apexbank.notification.domain.NotificationEventType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Map;

public record NotificationSendRequest(
        @NotBlank(message = "Reference ID is required")
        @Size(max = 64, message = "Reference ID must not exceed 64 characters")
        String referenceId,

        @NotBlank(message = "Recipient ID is required")
        @Size(max = 64, message = "Recipient ID must not exceed 64 characters")
        String recipientId,

        @NotNull(message = "Notification channel is required")
        NotificationChannel channel,

        @NotNull(message = "Notification event type is required")
        NotificationEventType eventType,

        @NotBlank(message = "Destination is required")
        @Size(max = 255, message = "Destination must not exceed 255 characters")
        String destination,

        @Size(max = 255, message = "Subject must not exceed 255 characters")
        String subject,

        @NotBlank(message = "Message is required")
        String message,

        Map<String, Object> metadata
) {
}
