package com.apexbank.notification.repository;

import com.apexbank.notification.domain.NotificationLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface NotificationLogRepository extends JpaRepository<NotificationLog, UUID> {

    List<NotificationLog> findByRecipientIdOrderByDispatchedAtDesc(String recipientId);
}
