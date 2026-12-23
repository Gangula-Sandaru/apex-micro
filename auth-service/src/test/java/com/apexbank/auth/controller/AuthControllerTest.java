package com.apexbank.auth.controller;

import com.apexbank.auth.config.SecurityConfig;
import com.apexbank.auth.domain.UserRole;
import com.apexbank.auth.dto.AuthResponse;
import com.apexbank.auth.dto.LoginRequest;
import com.apexbank.auth.dto.LoginResponse;
import com.apexbank.auth.dto.RefreshTokenRequest;
import com.apexbank.auth.dto.RegisterRequest;
import com.apexbank.auth.exception.EmailAlreadyExistsException;
import com.apexbank.auth.exception.InvalidCredentialsException;
import com.apexbank.auth.exception.InvalidTokenException;
import com.apexbank.auth.service.AuthService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AuthController.class)
@Import(SecurityConfig.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AuthService authService;

    @Test
    void register_validPayload_returnsCreated() throws Exception {
        UUID userId = UUID.randomUUID();
        AuthResponse response = new AuthResponse(
                userId,
                "alice@apexbank.com",
                "Alice Smith",
                UserRole.CUSTOMER,
                Instant.parse("2026-12-18T09:00:00Z")
        );
        when(authService.register(any(RegisterRequest.class))).thenReturn(response);

        RegisterRequest request = new RegisterRequest("alice@apexbank.com", "StrongPass123!", "Alice Smith");

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value(userId.toString()))
                .andExpect(jsonPath("$.email").value("alice@apexbank.com"))
                .andExpect(jsonPath("$.fullName").value("Alice Smith"))
                .andExpect(jsonPath("$.role").value("CUSTOMER"));
    }

    @Test
    void register_invalidPayload_returnsBadRequest() throws Exception {
        RegisterRequest request = new RegisterRequest("not-an-email", "short", "");

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void register_duplicateEmail_returnsConflict() throws Exception {
        when(authService.register(any(RegisterRequest.class)))
                .thenThrow(new EmailAlreadyExistsException("alice@apexbank.com"));

        RegisterRequest request = new RegisterRequest("alice@apexbank.com", "StrongPass123!", "Alice Smith");

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Account already exists for email: alice@apexbank.com"));
    }

    @Test
    void login_validCredentials_returnsOkWithJwtTokens() throws Exception {
        UUID userId = UUID.randomUUID();
        LoginResponse response = new LoginResponse(
                userId,
                "alice@apexbank.com",
                "Alice Smith",
                UserRole.CUSTOMER,
                "access-jwt-token",
                "refresh-jwt-token",
                "Bearer",
                900L
        );
        when(authService.login(any(LoginRequest.class))).thenReturn(response);

        LoginRequest request = new LoginRequest("alice@apexbank.com", "StrongPass123!");

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(userId.toString()))
                .andExpect(jsonPath("$.email").value("alice@apexbank.com"))
                .andExpect(jsonPath("$.accessToken").value("access-jwt-token"))
                .andExpect(jsonPath("$.refreshToken").value("refresh-jwt-token"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(900));
    }

    @Test
    void login_invalidPayload_returnsBadRequest() throws Exception {
        LoginRequest request = new LoginRequest("not-an-email", "");

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void login_invalidCredentials_returnsUnauthorized() throws Exception {
        when(authService.login(any(LoginRequest.class)))
                .thenThrow(new InvalidCredentialsException());

        LoginRequest request = new LoginRequest("alice@apexbank.com", "WrongPass!");

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Invalid email or password"));
    }

    @Test
    void refreshToken_validToken_returnsOkWithNewTokens() throws Exception {
        UUID userId = UUID.randomUUID();
        LoginResponse response = new LoginResponse(
                userId,
                "alice@apexbank.com",
                "Alice Smith",
                UserRole.CUSTOMER,
                "new-access-jwt",
                "new-refresh-jwt",
                "Bearer",
                900L
        );
        when(authService.refreshToken(any(RefreshTokenRequest.class))).thenReturn(response);

        RefreshTokenRequest request = new RefreshTokenRequest("valid-refresh-jwt");

        mockMvc.perform(post("/api/v1/auth/refresh-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("new-access-jwt"))
                .andExpect(jsonPath("$.refreshToken").value("new-refresh-jwt"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"));
    }

    @Test
    void refreshToken_invalidToken_returnsUnauthorized() throws Exception {
        when(authService.refreshToken(any(RefreshTokenRequest.class)))
                .thenThrow(new InvalidTokenException("Invalid or expired JWT token"));

        RefreshTokenRequest request = new RefreshTokenRequest("expired-jwt");

        mockMvc.perform(post("/api/v1/auth/refresh-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Invalid or expired JWT token"));
    }

    @Test
    void refreshToken_blankToken_returnsBadRequest() throws Exception {
        RefreshTokenRequest request = new RefreshTokenRequest("");

        mockMvc.perform(post("/api/v1/auth/refresh-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void logout_validRefreshToken_returnsNoContent() throws Exception {
        doNothing().when(authService).logout(any(RefreshTokenRequest.class));

        RefreshTokenRequest request = new RefreshTokenRequest("valid-refresh-jwt");

        mockMvc.perform(post("/api/v1/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNoContent());
    }

    @Test
    void logout_invalidOrRevokedToken_returnsUnauthorized() throws Exception {
        doThrow(new InvalidTokenException("Refresh token is invalid or revoked"))
                .when(authService).logout(any(RefreshTokenRequest.class));

        RefreshTokenRequest request = new RefreshTokenRequest("revoked-jwt");

        mockMvc.perform(post("/api/v1/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Refresh token is invalid or revoked"));
    }

    @Test
    void logout_blankToken_returnsBadRequest() throws Exception {
        RefreshTokenRequest request = new RefreshTokenRequest("");

        mockMvc.perform(post("/api/v1/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }
}
