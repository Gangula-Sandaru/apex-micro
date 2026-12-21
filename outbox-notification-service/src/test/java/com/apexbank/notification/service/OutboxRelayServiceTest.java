package com.apexbank.notification.service;

import com.apexbank.notification.domain.NotificationChannel;
import com.apexbank.notification.domain.NotificationEventType;
import com.apexbank.notification.domain.NotificationStatus;
import com.apexbank.notification.domain.OutboxEvent;
import com.apexbank.notification.dto.NotificationResponse;
import com.apexbank.notification.dto.NotificationSendRequest;
import com.apexbank.notification.dto.OutboxRelayResponse;
import com.apexbank.notification.repository.OutboxEventRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OutboxRelayServiceTest {

    @Mock
    private OutboxEventRepository outboxEventRepository;

    @Mock
    private NotificationDispatchService notificationDispatchService;

    private OutboxRelayService outboxRelayService;

    @BeforeEach
    void setUp() {
        outboxRelayService = new OutboxRelayService(
                outboxEventRepository,
                notificationDispatchService,
                new ObjectMapper()
        );
    }

    @Test
    void relayUnpublishedEvents_noPendingEvents_returnsZeroCounts() {
        when(outboxEventRepository.findByPublishedFalseOrderByCreatedAtAsc()).thenReturn(List.of());

        OutboxRelayResponse response = outboxRelayService.relayUnpublishedEvents();

        assertThat(response.totalFound()).isZero();
        assertThat(response.processedCount()).isZero();
        assertThat(response.failedCount()).isZero();
        assertThat(response.relayedEventIds()).isEmpty();
        verify(outboxEventRepository, never()).save(any());
    }

    @Test
    void relayUnpublishedEvents_domainEventWithoutDestination_marksPublished() {
        UUID eventId = UUID.randomUUID();
        UUID aggregateId = UUID.randomUUID();
        OutboxEvent pending = OutboxEvent.builder()
                .id(eventId)
                .aggregateType("PAYMENT_TRANSACTION")
                .aggregateId(aggregateId)
                .eventType("PAYMENT_COMPLETED")
                .payload("{\"transactionId\":\"" + aggregateId + "\",\"amount\":1500.00}")
                .published(false)
                .createdAt(Instant.now())
                .build();

        when(outboxEventRepository.findByPublishedFalseOrderByCreatedAtAsc()).thenReturn(List.of(pending));
        when(outboxEventRepository.save(any(OutboxEvent.class))).thenAnswer(invocation -> invocation.getArgument(0));

        OutboxRelayResponse response = outboxRelayService.relayUnpublishedEvents();

        assertThat(response.totalFound()).isEqualTo(1);
        assertThat(response.processedCount()).isEqualTo(1);
        assertThat(response.failedCount()).isZero();
        assertThat(response.relayedEventIds()).containsExactly(eventId);
        assertThat(pending.isPublished()).isTrue();
        assertThat(pending.getPublishedAt()).isNotNull();
        verify(notificationDispatchService, never()).sendImmediate(any());
    }

    @Test
    void relayUnpublishedEvents_notificationPayload_dispatchesAndMarksPublished() {
        UUID eventId = UUID.randomUUID();
        UUID aggregateId = UUID.randomUUID();
        OutboxEvent pending = OutboxEvent.builder()
                .id(eventId)
                .aggregateType("LOAN_APPLICATION")
                .aggregateId(aggregateId)
                .eventType("LOAN_DECISION")
                .payload("""
                        {
                          "referenceId": "LOAN-2002",
                          "recipientId": "CUST-001",
                          "channel": "EMAIL",
                          "destination": "customer@apexbank.com",
                          "message": "Your loan was approved."
                        }
                        """)
                .published(false)
                .createdAt(Instant.now())
                .build();

        NotificationResponse dispatchResponse = new NotificationResponse(
                UUID.randomUUID(),
                "LOAN-2002",
                "CUST-001",
                NotificationChannel.EMAIL,
                NotificationEventType.LOAN_DECISION,
                "customer@apexbank.com",
                "ApexBank Loan Decision Update - LOAN-2002",
                "Your loan was approved.",
                NotificationStatus.SENT,
                "Immediate email notification dispatched",
                Instant.now()
        );

        when(outboxEventRepository.findByPublishedFalseOrderByCreatedAtAsc()).thenReturn(List.of(pending));
        when(notificationDispatchService.sendImmediate(any(NotificationSendRequest.class))).thenReturn(dispatchResponse);
        when(outboxEventRepository.save(any(OutboxEvent.class))).thenAnswer(invocation -> invocation.getArgument(0));

        OutboxRelayResponse response = outboxRelayService.relayUnpublishedEvents();

        assertThat(response.totalFound()).isEqualTo(1);
        assertThat(response.processedCount()).isEqualTo(1);
        assertThat(response.failedCount()).isZero();
        assertThat(pending.isPublished()).isTrue();
        verify(notificationDispatchService).sendImmediate(any(NotificationSendRequest.class));
    }

    @Test
    void relayUnpublishedEvents_malformedPayload_keepsUnpublishedAndContinues() {
        UUID badId = UUID.randomUUID();
        UUID goodId = UUID.randomUUID();
        OutboxEvent badEvent = OutboxEvent.builder()
                .id(badId)
                .aggregateType("PAYMENT_TRANSACTION")
                .aggregateId(UUID.randomUUID())
                .eventType("PAYMENT_COMPLETED")
                .payload("not-valid-json")
                .published(false)
                .createdAt(Instant.now())
                .build();
        OutboxEvent goodEvent = OutboxEvent.builder()
                .id(goodId)
                .aggregateType("PAYMENT_TRANSACTION")
                .aggregateId(UUID.randomUUID())
                .eventType("PAYMENT_COMPLETED")
                .payload("{\"amount\":250.00}")
                .published(false)
                .createdAt(Instant.now())
                .build();

        when(outboxEventRepository.findByPublishedFalseOrderByCreatedAtAsc()).thenReturn(List.of(badEvent, goodEvent));
        when(outboxEventRepository.save(any(OutboxEvent.class))).thenAnswer(invocation -> invocation.getArgument(0));

        OutboxRelayResponse response = outboxRelayService.relayUnpublishedEvents();

        assertThat(response.totalFound()).isEqualTo(2);
        assertThat(response.processedCount()).isEqualTo(1);
        assertThat(response.failedCount()).isEqualTo(1);
        assertThat(response.relayedEventIds()).containsExactly(goodId);
        assertThat(badEvent.isPublished()).isFalse();
        assertThat(goodEvent.isPublished()).isTrue();
    }
}
