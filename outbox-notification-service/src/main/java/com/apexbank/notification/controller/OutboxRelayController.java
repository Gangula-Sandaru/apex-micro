package com.apexbank.notification.controller;

import com.apexbank.notification.dto.OutboxRelayResponse;
import com.apexbank.notification.service.OutboxRelayService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/outbox")
@RequiredArgsConstructor
public class OutboxRelayController {

    private final OutboxRelayService outboxRelayService;

    @PostMapping("/relay")
    public ResponseEntity<OutboxRelayResponse> relayOutboxEvents() {
        return ResponseEntity.ok(outboxRelayService.relayUnpublishedEvents());
    }
}
