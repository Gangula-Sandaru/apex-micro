package com.apexbank.notification.controller;

import com.apexbank.notification.dto.NotificationResponse;
import com.apexbank.notification.service.NotificationDispatchService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class RecipientNotificationController {

    private final NotificationDispatchService notificationDispatchService;

    @GetMapping("/recipient/{recipientId}")
    public ResponseEntity<List<NotificationResponse>> getNotificationsByRecipient(
            @PathVariable String recipientId
    ) {
        return ResponseEntity.ok(notificationDispatchService.getNotificationsByRecipient(recipientId));
    }
}
