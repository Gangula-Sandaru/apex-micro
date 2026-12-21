package com.apexbank.notification.service;

import com.apexbank.notification.domain.NotificationChannel;
import com.apexbank.notification.domain.NotificationEventType;
import com.apexbank.notification.domain.OutboxEvent;
import com.apexbank.notification.dto.NotificationSendRequest;
import com.apexbank.notification.dto.OutboxRelayResponse;
import com.apexbank.notification.repository.OutboxEventRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class OutboxRelayService {

    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {};

    private final OutboxEventRepository outboxEventRepository;
    private final NotificationDispatchService notificationDispatchService;
    private final ObjectMapper objectMapper;

    /**
     * Processes and retries all unpublished outbox events (published = false) in creation order,
     * dispatching any embedded notification requests and marking relayed events as published.
     */
    @Transactional
    public OutboxRelayResponse relayUnpublishedEvents() {
        List<OutboxEvent> pendingEvents = outboxEventRepository.findByPublishedFalseOrderByCreatedAtAsc();
        List<UUID> relayedIds = new ArrayList<>();
        int failedCount = 0;

        for (OutboxEvent event : pendingEvents) {
            try {
                processEvent(event);
                event.setPublished(true);
                event.setPublishedAt(Instant.now());
                outboxEventRepository.save(event);
                relayedIds.add(event.getId());
            } catch (RuntimeException ex) {
                failedCount++;
                log.error("Failed to relay outbox event id={}, eventType={}", event.getId(), event.getEventType(), ex);
            }
        }

        return new OutboxRelayResponse(
                pendingEvents.size(),
                relayedIds.size(),
                failedCount,
                relayedIds,
                Instant.now()
        );
    }

    private void processEvent(OutboxEvent event) {
        Map<String, Object> payload = parsePayload(event.getPayload());
        NotificationSendRequest notificationRequest = toNotificationRequest(event, payload);
        if (notificationRequest != null) {
            notificationDispatchService.sendImmediate(notificationRequest);
            return;
        }
        log.info(
                "Relayed outbox event id={}, aggregateType={}, aggregateId={}, eventType={}",
                event.getId(), event.getAggregateType(), event.getAggregateId(), event.getEventType()
        );
    }

    private Map<String, Object> parsePayload(String rawPayload) {
        try {
            return objectMapper.readValue(rawPayload, MAP_TYPE);
        } catch (Exception ex) {
            throw new IllegalStateException("Invalid JSON payload in outbox event", ex);
        }
    }

    private NotificationSendRequest toNotificationRequest(OutboxEvent event, Map<String, Object> payload) {
        String channelRaw = asNonBlankString(payload.get("channel"));
        String destination = asNonBlankString(payload.get("destination"));
        String recipientId = asNonBlankString(payload.get("recipientId"));
        String message = asNonBlankString(payload.get("message"));
        if (channelRaw == null || destination == null || recipientId == null || message == null) {
            return null;
        }

        NotificationChannel channel = NotificationChannel.valueOf(channelRaw.toUpperCase());
        NotificationEventType eventType = resolveNotificationEventType(
                asNonBlankString(payload.get("notificationEventType")),
                event.getEventType()
        );
        String referenceId = asNonBlankString(payload.get("referenceId"));
        if (referenceId == null) {
            referenceId = event.getAggregateId().toString();
        }
        String subject = asNonBlankString(payload.get("subject"));

        return new NotificationSendRequest(
                referenceId,
                recipientId,
                channel,
                eventType,
                destination,
                subject,
                message,
                payload
        );
    }

    private NotificationEventType resolveNotificationEventType(String explicitType, String outboxEventType) {
        if (explicitType != null) {
            return NotificationEventType.valueOf(explicitType.toUpperCase());
        }
        if (outboxEventType != null && outboxEventType.toUpperCase().contains("LOAN")) {
            return NotificationEventType.LOAN_DECISION;
        }
        return NotificationEventType.PAYMENT_RECEIPT;
    }

    private String asNonBlankString(Object value) {
        if (value == null) {
            return null;
        }
        String str = value.toString().trim();
        return str.isEmpty() ? null : str;
    }
}
