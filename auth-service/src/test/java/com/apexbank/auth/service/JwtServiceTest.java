package com.apexbank.auth.service;

import com.apexbank.auth.config.JwtProperties;
import com.apexbank.auth.domain.User;
import com.apexbank.auth.domain.UserRole;
import com.apexbank.auth.exception.InvalidTokenException;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String TEST_SECRET = "apexbank-test-jwt-secret-key-with-at-least-32-bytes";

    private JwtService jwtService;
    private User user;

    @BeforeEach
    void setUp() {
        JwtProperties properties = new JwtProperties(TEST_SECRET, 900_000L, 604_800_000L);
        jwtService = new JwtService(properties);
        user = new User(
                UUID.randomUUID(),
                "alice@apexbank.com",
                "encoded-hash",
                "Alice Smith",
                UserRole.CUSTOMER,
                Instant.now()
        );
    }

    @Test
    void generateAccessToken_containsExpectedClaims() {
        String token = jwtService.generateAccessToken(user);

        Claims claims = jwtService.extractClaims(token);
        assertThat(claims.getSubject()).isEqualTo(user.getId().toString());
        assertThat(claims.get("email", String.class)).isEqualTo("alice@apexbank.com");
        assertThat(claims.get("role", String.class)).isEqualTo("CUSTOMER");
        assertThat(claims.get("type", String.class)).isEqualTo("access");
        assertThat(claims.getExpiration()).isAfter(claims.getIssuedAt());
    }

    @Test
    void generateRefreshToken_validatesAndReturnsUserId() {
        String refreshToken = jwtService.generateRefreshToken(user);

        UUID extractedUserId = jwtService.validateRefreshToken(refreshToken);

        assertThat(extractedUserId).isEqualTo(user.getId());
    }

    @Test
    void validateRefreshToken_accessTokenRejected() {
        String accessToken = jwtService.generateAccessToken(user);

        assertThatThrownBy(() -> jwtService.validateRefreshToken(accessToken))
                .isInstanceOf(InvalidTokenException.class)
                .hasMessage("Invalid refresh token");
    }

    @Test
    void extractClaims_expiredOrTamperedToken_throwsInvalidTokenException() {
        JwtService expiredJwtService = new JwtService(new JwtProperties(TEST_SECRET, -1_000L, -1_000L));
        String expiredToken = expiredJwtService.generateAccessToken(user);

        assertThatThrownBy(() -> jwtService.extractClaims(expiredToken))
                .isInstanceOf(InvalidTokenException.class);

        assertThatThrownBy(() -> jwtService.extractClaims("not.a.valid.jwt"))
                .isInstanceOf(InvalidTokenException.class);
    }
}
