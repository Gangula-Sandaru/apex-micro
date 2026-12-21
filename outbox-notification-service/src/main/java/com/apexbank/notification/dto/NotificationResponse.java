package com.apexbank.notification.dto;

import com.apexbank.notification.domain.NotificationChannel;
import com.apexbank.notification.domain.NotificationEventType;
import com.apexbank.notification.domain.NotificationLog;
import com.apexbank.notification.domain.NotificationStatus;

import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(
        UUID notificationId,
        String referenceId,
        String recipientId,
        NotificationChannel channel,
        NotificationEventType eventType,
        String destination,
        String subject,
        String message,
        NotificationStatus status,
        String deliveryDetails,
        Instant dispatchedAt
) {
    public static NotificationResponse from(NotificationLog log) {
        return new NotificationResponse(
                log.getId(),
                log.getReferenceId(),
                log.getRecipientId(),
                log.getChannel(),
                log.getEventType(),
                log.getDestination(),
                log.getSubject(),
                log.getMessage(),
                log.getStatus(),
                log.getDeliveryDetails(),
                log.getDispatchedAt()
        );
    }
}
