package com.apexbank.notification.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OutboxRelayResponse(
        int totalFound,
        int processedCount,
        int failedCount,
        List<UUID> relayedEventIds,
        Instant relayedAt
) {
}
