package com.apexbank.auth.dto;

import com.apexbank.auth.domain.UserRole;

import java.time.Instant;
import java.util.UUID;

public record AuthResponse(
        UUID userId,
        String email,
        String fullName,
        UserRole role,
        Instant createdAt
) {
}
