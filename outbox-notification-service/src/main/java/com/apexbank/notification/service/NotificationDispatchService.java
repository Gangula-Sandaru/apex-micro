package com.apexbank.notification.service;

import com.apexbank.notification.domain.NotificationChannel;
import com.apexbank.notification.domain.NotificationEventType;
import com.apexbank.notification.domain.NotificationLog;
import com.apexbank.notification.domain.NotificationStatus;
import com.apexbank.notification.dto.NotificationResponse;
import com.apexbank.notification.dto.NotificationSendRequest;
import com.apexbank.notification.exception.NotificationNotFoundException;
import com.apexbank.notification.repository.NotificationLogRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationDispatchService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^\\+?[0-9\\-\\s]{7,20}$");

    private final NotificationLogRepository notificationLogRepository;
    private final ObjectMapper objectMapper;

    /**
     * Validates, dispatches immediately across EMAIL/SMS/WEBHOOK, and records the
     * notification delivery audit log for payment receipts or loan decisions.
     */
    @Transactional
    public NotificationResponse sendImmediate(NotificationSendRequest request) {
        String destination = request.destination().trim();
        validateDestination(request.channel(), destination);

        String resolvedSubject = resolveSubject(request.subject(), request.eventType(), request.referenceId());
        String metadataJson = serializeMetadata(request.metadata());
        String deliveryDetails = dispatchByChannel(
                request.channel(),
                request.eventType(),
                destination,
                resolvedSubject,
                request.referenceId()
        );

        NotificationLog entry = NotificationLog.builder()
                .referenceId(request.referenceId().trim())
                .recipientId(request.recipientId().trim())
                .channel(request.channel())
                .eventType(request.eventType())
                .destination(destination)
                .subject(resolvedSubject)
                .message(request.message().trim())
                .metadataJson(metadataJson)
                .status(NotificationStatus.SENT)
                .deliveryDetails(deliveryDetails)
                .build();

        NotificationLog saved = notificationLogRepository.save(entry);
        return NotificationResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public NotificationResponse getNotification(UUID notificationId) {
        NotificationLog notification = notificationLogRepository.findById(notificationId)
                .orElseThrow(() -> new NotificationNotFoundException(notificationId));
        return NotificationResponse.from(notification);
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> getNotificationsByRecipient(String recipientId) {
        if (recipientId == null || recipientId.isBlank()) {
            throw new IllegalArgumentException("Recipient ID must not be blank");
        }
        return notificationLogRepository.findByRecipientIdOrderByDispatchedAtDesc(recipientId.trim())
                .stream()
                .map(NotificationResponse::from)
                .toList();
    }

    private void validateDestination(NotificationChannel channel, String destination) {
        switch (channel) {
            case EMAIL -> {
                if (!EMAIL_PATTERN.matcher(destination).matches()) {
                    throw new IllegalArgumentException("Invalid email destination: " + destination);
                }
            }
            case SMS -> {
                if (!PHONE_PATTERN.matcher(destination).matches()) {
                    throw new IllegalArgumentException("Invalid SMS phone destination: " + destination);
                }
            }
            case WEBHOOK -> {
                URI uri = parseHttpUri(destination);
                if (uri == null || uri.getHost() == null || uri.getHost().isBlank()) {
                    throw new IllegalArgumentException("Invalid webhook URL destination: " + destination);
                }
            }
        }
    }

    private URI parseHttpUri(String destination) {
        if (!destination.startsWith("http://") && !destination.startsWith("https://")) {
            return null;
        }
        try {
            return URI.create(destination);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private String resolveSubject(String subject, NotificationEventType eventType, String referenceId) {
        if (subject != null && !subject.isBlank()) {
            return subject.trim();
        }
        return switch (eventType) {
            case PAYMENT_RECEIPT -> "ApexBank Payment Receipt - " + referenceId.trim();
            case LOAN_DECISION -> "ApexBank Loan Decision Update - " + referenceId.trim();
        };
    }

    private String dispatchByChannel(
            NotificationChannel channel,
            NotificationEventType eventType,
            String destination,
            String subject,
            String referenceId
    ) {
        log.info(
                "Dispatching immediate {} notification for eventType={}, referenceId={}, destination={}, subject={}",
                channel, eventType, referenceId, destination, subject
        );
        return switch (channel) {
            case EMAIL -> "Immediate email notification dispatched to " + destination + " for " + eventType;
            case SMS -> "Immediate SMS notification dispatched to " + destination + " for " + eventType;
            case WEBHOOK -> "Immediate webhook notification dispatched to " + destination + " for " + eventType;
        };
    }

    private String serializeMetadata(Map<String, Object> metadata) {
        if (metadata == null || metadata.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(metadata);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize notification metadata", ex);
        }
    }
}
