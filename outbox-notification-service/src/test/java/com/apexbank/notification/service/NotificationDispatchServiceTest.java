package com.apexbank.notification.service;

import com.apexbank.notification.domain.NotificationChannel;
import com.apexbank.notification.domain.NotificationEventType;
import com.apexbank.notification.domain.NotificationLog;
import com.apexbank.notification.domain.NotificationStatus;
import com.apexbank.notification.dto.NotificationResponse;
import com.apexbank.notification.dto.NotificationSendRequest;
import com.apexbank.notification.exception.NotificationNotFoundException;
import com.apexbank.notification.repository.NotificationLogRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationDispatchServiceTest {

    @Mock
    private NotificationLogRepository notificationLogRepository;

    private NotificationDispatchService notificationDispatchService;

    @BeforeEach
    void setUp() {
        notificationDispatchService = new NotificationDispatchService(
                notificationLogRepository,
                new ObjectMapper()
        );
    }

    @Test
    void sendImmediate_emailPaymentReceipt_dispatchesAndPersistsLog() {
        UUID notificationId = UUID.randomUUID();
        NotificationSendRequest request = new NotificationSendRequest(
                "PAY-1001",
                "CUST-001",
                NotificationChannel.EMAIL,
                NotificationEventType.PAYMENT_RECEIPT,
                "customer@apexbank.com",
                "Payment Receipt",
                "Your payment of LKR 1,500.00 was completed.",
                Map.of("amount", "1500.00", "currency", "LKR")
        );

        when(notificationLogRepository.save(any(NotificationLog.class))).thenAnswer(invocation -> {
            NotificationLog log = invocation.getArgument(0);
            log.setId(notificationId);
            log.setDispatchedAt(Instant.now());
            return log;
        });

        NotificationResponse response = notificationDispatchService.sendImmediate(request);

        assertThat(response.notificationId()).isEqualTo(notificationId);
        assertThat(response.channel()).isEqualTo(NotificationChannel.EMAIL);
        assertThat(response.eventType()).isEqualTo(NotificationEventType.PAYMENT_RECEIPT);
        assertThat(response.status()).isEqualTo(NotificationStatus.SENT);
        assertThat(response.subject()).isEqualTo("Payment Receipt");
        assertThat(response.deliveryDetails()).contains("email", "customer@apexbank.com");

        ArgumentCaptor<NotificationLog> captor = ArgumentCaptor.forClass(NotificationLog.class);
        verify(notificationLogRepository).save(captor.capture());
        assertThat(captor.getValue().getMetadataJson()).contains("1500.00", "LKR");
    }

    @Test
    void sendImmediate_smsLoanDecisionWithoutSubject_generatesDefaultSubject() {
        UUID notificationId = UUID.randomUUID();
        NotificationSendRequest request = new NotificationSendRequest(
                "LOAN-2002",
                "CUST-002",
                NotificationChannel.SMS,
                NotificationEventType.LOAN_DECISION,
                "+94771234567",
                null,
                "Your micro-loan application has been APPROVED.",
                null
        );

        when(notificationLogRepository.save(any(NotificationLog.class))).thenAnswer(invocation -> {
            NotificationLog log = invocation.getArgument(0);
            log.setId(notificationId);
            log.setDispatchedAt(Instant.now());
            return log;
        });

        NotificationResponse response = notificationDispatchService.sendImmediate(request);

        assertThat(response.notificationId()).isEqualTo(notificationId);
        assertThat(response.channel()).isEqualTo(NotificationChannel.SMS);
        assertThat(response.status()).isEqualTo(NotificationStatus.SENT);
        assertThat(response.subject()).isEqualTo("ApexBank Loan Decision Update - LOAN-2002");
        assertThat(response.deliveryDetails()).contains("SMS", "+94771234567");
    }

    @Test
    void sendImmediate_webhookLoanDecision_dispatchesAndPersistsLog() {
        UUID notificationId = UUID.randomUUID();
        NotificationSendRequest request = new NotificationSendRequest(
                "LOAN-3003",
                "CUST-003",
                NotificationChannel.WEBHOOK,
                NotificationEventType.LOAN_DECISION,
                "https://hooks.partner.example/loan-events",
                "Loan Approved Webhook",
                "Loan LOAN-3003 approved and disbursed.",
                Map.of("status", "APPROVED")
        );

        when(notificationLogRepository.save(any(NotificationLog.class))).thenAnswer(invocation -> {
            NotificationLog log = invocation.getArgument(0);
            log.setId(notificationId);
            log.setDispatchedAt(Instant.now());
            return log;
        });

        NotificationResponse response = notificationDispatchService.sendImmediate(request);

        assertThat(response.notificationId()).isEqualTo(notificationId);
        assertThat(response.channel()).isEqualTo(NotificationChannel.WEBHOOK);
        assertThat(response.status()).isEqualTo(NotificationStatus.SENT);
        assertThat(response.deliveryDetails()).contains("webhook", "https://hooks.partner.example/loan-events");
    }

    @Test
    void sendImmediate_invalidEmailDestination_throwsIllegalArgumentException() {
        NotificationSendRequest request = new NotificationSendRequest(
                "PAY-4004",
                "CUST-004",
                NotificationChannel.EMAIL,
                NotificationEventType.PAYMENT_RECEIPT,
                "not-an-email",
                null,
                "Receipt",
                null
        );

        assertThatThrownBy(() -> notificationDispatchService.sendImmediate(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid email destination");

        verify(notificationLogRepository, never()).save(any());
    }

    @Test
    void sendImmediate_invalidWebhookUrl_throwsIllegalArgumentException() {
        NotificationSendRequest request = new NotificationSendRequest(
                "PAY-5005",
                "CUST-005",
                NotificationChannel.WEBHOOK,
                NotificationEventType.PAYMENT_RECEIPT,
                "ftp://invalid.example/hook",
                null,
                "Receipt",
                null
        );

        assertThatThrownBy(() -> notificationDispatchService.sendImmediate(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid webhook URL destination");

        verify(notificationLogRepository, never()).save(any());
    }

    @Test
    void getNotification_existingId_returnsNotification() {
        UUID notificationId = UUID.randomUUID();
        NotificationLog log = NotificationLog.builder()
                .id(notificationId)
                .referenceId("PAY-1001")
                .recipientId("CUST-001")
                .channel(NotificationChannel.EMAIL)
                .eventType(NotificationEventType.PAYMENT_RECEIPT)
                .destination("customer@apexbank.com")
                .subject("Payment Receipt")
                .message("Payment completed.")
                .status(NotificationStatus.SENT)
                .deliveryDetails("Immediate email notification dispatched")
                .dispatchedAt(Instant.now())
                .build();

        when(notificationLogRepository.findById(notificationId)).thenReturn(Optional.of(log));

        NotificationResponse response = notificationDispatchService.getNotification(notificationId);

        assertThat(response.notificationId()).isEqualTo(notificationId);
        assertThat(response.status()).isEqualTo(NotificationStatus.SENT);
    }

    @Test
    void getNotification_nonExistentId_throwsNotFoundException() {
        UUID notificationId = UUID.randomUUID();
        when(notificationLogRepository.findById(notificationId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> notificationDispatchService.getNotification(notificationId))
                .isInstanceOf(NotificationNotFoundException.class)
                .hasMessageContaining(notificationId.toString());
    }

    @Test
    void getNotificationsByRecipient_returnsOrderedHistory() {
        UUID firstId = UUID.randomUUID();
        UUID secondId = UUID.randomUUID();
        NotificationLog newer = NotificationLog.builder()
                .id(secondId)
                .referenceId("LOAN-2002")
                .recipientId("CUST-001")
                .channel(NotificationChannel.SMS)
                .eventType(NotificationEventType.LOAN_DECISION)
                .destination("+94771234567")
                .subject("Loan Approved")
                .message("Loan approved.")
                .status(NotificationStatus.SENT)
                .deliveryDetails("Immediate SMS notification dispatched")
                .dispatchedAt(Instant.parse("2026-12-18T10:15:00Z"))
                .build();
        NotificationLog older = NotificationLog.builder()
                .id(firstId)
                .referenceId("PAY-1001")
                .recipientId("CUST-001")
                .channel(NotificationChannel.EMAIL)
                .eventType(NotificationEventType.PAYMENT_RECEIPT)
                .destination("customer@apexbank.com")
                .subject("Payment Receipt")
                .message("Payment completed.")
                .status(NotificationStatus.SENT)
                .deliveryDetails("Immediate email notification dispatched")
                .dispatchedAt(Instant.parse("2026-12-18T09:00:00Z"))
                .build();

        when(notificationLogRepository.findByRecipientIdOrderByDispatchedAtDesc("CUST-001"))
                .thenReturn(List.of(newer, older));

        List<NotificationResponse> history = notificationDispatchService.getNotificationsByRecipient(" CUST-001 ");

        assertThat(history).hasSize(2);
        assertThat(history.get(0).notificationId()).isEqualTo(secondId);
        assertThat(history.get(0).channel()).isEqualTo(NotificationChannel.SMS);
        assertThat(history.get(0).status()).isEqualTo(NotificationStatus.SENT);
        assertThat(history.get(1).notificationId()).isEqualTo(firstId);
        assertThat(history.get(1).eventType()).isEqualTo(NotificationEventType.PAYMENT_RECEIPT);
    }

    @Test
    void getNotificationsByRecipient_noHistory_returnsEmptyList() {
        when(notificationLogRepository.findByRecipientIdOrderByDispatchedAtDesc("CUST-999"))
                .thenReturn(List.of());

        List<NotificationResponse> history = notificationDispatchService.getNotificationsByRecipient("CUST-999");

        assertThat(history).isEmpty();
    }

    @Test
    void getNotificationsByRecipient_blankRecipientId_throwsIllegalArgumentException() {
        assertThatThrownBy(() -> notificationDispatchService.getNotificationsByRecipient("   "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Recipient ID");

        verify(notificationLogRepository, never()).findByRecipientIdOrderByDispatchedAtDesc(any());
    }
}
