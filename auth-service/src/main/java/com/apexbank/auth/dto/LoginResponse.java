package com.apexbank.auth.dto;

import com.apexbank.auth.domain.UserRole;

import java.util.UUID;

public record LoginResponse(
        UUID userId,
        String email,
        String fullName,
        UserRole role,
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresIn
) {
}
