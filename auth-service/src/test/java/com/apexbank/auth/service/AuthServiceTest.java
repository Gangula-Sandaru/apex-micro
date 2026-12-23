package com.apexbank.auth.service;

import com.apexbank.auth.domain.RefreshToken;
import com.apexbank.auth.domain.User;
import com.apexbank.auth.domain.UserRole;
import com.apexbank.auth.dto.AuthResponse;
import com.apexbank.auth.dto.LoginRequest;
import com.apexbank.auth.dto.LoginResponse;
import com.apexbank.auth.dto.RefreshTokenRequest;
import com.apexbank.auth.dto.RegisterRequest;
import com.apexbank.auth.exception.EmailAlreadyExistsException;
import com.apexbank.auth.exception.InvalidCredentialsException;
import com.apexbank.auth.exception.InvalidTokenException;
import com.apexbank.auth.repository.RefreshTokenRepository;
import com.apexbank.auth.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, refreshTokenRepository, passwordEncoder, jwtService);
    }

    @Test
    void register_validRequest_savesNormalizedUserWithEncodedPassword() {
        RegisterRequest request = new RegisterRequest(
                "  Alice.Smith@ApexBank.com ",
                "StrongPass123!",
                "  Alice Smith  "
        );
        UUID userId = UUID.randomUUID();
        Instant createdAt = Instant.now();

        when(userRepository.existsByEmail("alice.smith@apexbank.com")).thenReturn(false);
        when(passwordEncoder.encode("StrongPass123!")).thenReturn("encoded-bcrypt-hash");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(userId);
            user.setCreatedAt(createdAt);
            return user;
        });

        AuthResponse response = authService.register(request);

        assertThat(response.userId()).isEqualTo(userId);
        assertThat(response.email()).isEqualTo("alice.smith@apexbank.com");
        assertThat(response.fullName()).isEqualTo("Alice Smith");
        assertThat(response.role()).isEqualTo(UserRole.CUSTOMER);
        assertThat(response.createdAt()).isEqualTo(createdAt);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        User savedUser = userCaptor.getValue();
        assertThat(savedUser.getPasswordHash()).isEqualTo("encoded-bcrypt-hash");
        assertThat(savedUser.getEmail()).isEqualTo("alice.smith@apexbank.com");
        assertThat(savedUser.getFullName()).isEqualTo("Alice Smith");
    }

    @Test
    void register_duplicateEmail_throwsEmailAlreadyExistsException() {
        RegisterRequest request = new RegisterRequest(
                "Alice@ApexBank.com",
                "StrongPass123!",
                "Alice Smith"
        );

        when(userRepository.existsByEmail("alice@apexbank.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(EmailAlreadyExistsException.class)
                .hasMessageContaining("alice@apexbank.com");

        verify(passwordEncoder, never()).encode(any());
        verify(userRepository, never()).save(any());
    }

    @Test
    void login_validCredentials_returnsTokensAndPersistsRefreshToken() {
        UUID userId = UUID.randomUUID();
        User user = new User(
                userId,
                "alice@apexbank.com",
                "encoded-bcrypt-hash",
                "Alice Smith",
                UserRole.CUSTOMER,
                Instant.now()
        );
        LoginRequest request = new LoginRequest("  Alice@ApexBank.com ", "StrongPass123!");

        when(userRepository.findByEmail("alice@apexbank.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("StrongPass123!", "encoded-bcrypt-hash")).thenReturn(true);
        when(jwtService.generateAccessToken(user)).thenReturn("access-jwt");
        when(jwtService.generateRefreshToken(user)).thenReturn("refresh-jwt");
        when(jwtService.hashToken("refresh-jwt")).thenReturn("hashed-refresh-jwt");
        when(jwtService.getRefreshTokenExpirationMs()).thenReturn(604_800_000L);
        when(jwtService.getAccessTokenExpirationSeconds()).thenReturn(900L);

        LoginResponse response = authService.login(request);

        assertThat(response.userId()).isEqualTo(userId);
        assertThat(response.email()).isEqualTo("alice@apexbank.com");
        assertThat(response.fullName()).isEqualTo("Alice Smith");
        assertThat(response.role()).isEqualTo(UserRole.CUSTOMER);
        assertThat(response.accessToken()).isEqualTo("access-jwt");
        assertThat(response.refreshToken()).isEqualTo("refresh-jwt");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresIn()).isEqualTo(900L);

        ArgumentCaptor<RefreshToken> tokenCaptor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(tokenCaptor.capture());
        RefreshToken savedToken = tokenCaptor.getValue();
        assertThat(savedToken.getTokenHash()).isEqualTo("hashed-refresh-jwt");
        assertThat(savedToken.getUserId()).isEqualTo(userId);
        assertThat(savedToken.isRevoked()).isFalse();
    }

    @Test
    void login_unknownEmail_throwsInvalidCredentialsException() {
        LoginRequest request = new LoginRequest("unknown@apexbank.com", "StrongPass123!");
        when(userRepository.findByEmail("unknown@apexbank.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Invalid email or password");

        verify(passwordEncoder, never()).matches(any(), any());
        verify(jwtService, never()).generateAccessToken(any());
        verify(refreshTokenRepository, never()).save(any());
    }

    @Test
    void login_wrongPassword_throwsInvalidCredentialsException() {
        User user = new User(
                UUID.randomUUID(),
                "alice@apexbank.com",
                "encoded-bcrypt-hash",
                "Alice Smith",
                UserRole.CUSTOMER,
                Instant.now()
        );
        LoginRequest request = new LoginRequest("alice@apexbank.com", "WrongPass!");

        when(userRepository.findByEmail("alice@apexbank.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("WrongPass!", "encoded-bcrypt-hash")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Invalid email or password");

        verify(jwtService, never()).generateAccessToken(any());
        verify(refreshTokenRepository, never()).save(any());
    }

    @Test
    void refreshToken_validToken_rotatesAndIssuesNewTokens() {
        UUID userId = UUID.randomUUID();
        User user = new User(
                userId,
                "alice@apexbank.com",
                "encoded-bcrypt-hash",
                "Alice Smith",
                UserRole.CUSTOMER,
                Instant.now()
        );
        RefreshToken existingToken = new RefreshToken(
                "hashed-old-refresh-jwt",
                userId,
                Instant.now().plusSeconds(3600)
        );
        RefreshTokenRequest request = new RefreshTokenRequest("old-refresh-jwt");

        when(jwtService.validateRefreshToken("old-refresh-jwt")).thenReturn(userId);
        when(jwtService.hashToken("old-refresh-jwt")).thenReturn("hashed-old-refresh-jwt");
        when(refreshTokenRepository.findByTokenHash("hashed-old-refresh-jwt"))
                .thenReturn(Optional.of(existingToken));
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(jwtService.generateAccessToken(user)).thenReturn("new-access-jwt");
        when(jwtService.generateRefreshToken(user)).thenReturn("new-refresh-jwt");
        when(jwtService.hashToken("new-refresh-jwt")).thenReturn("hashed-new-refresh-jwt");
        when(jwtService.getRefreshTokenExpirationMs()).thenReturn(604_800_000L);
        when(jwtService.getAccessTokenExpirationSeconds()).thenReturn(900L);

        LoginResponse response = authService.refreshToken(request);

        assertThat(existingToken.isRevoked()).isTrue();
        assertThat(response.userId()).isEqualTo(userId);
        assertThat(response.accessToken()).isEqualTo("new-access-jwt");
        assertThat(response.refreshToken()).isEqualTo("new-refresh-jwt");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresIn()).isEqualTo(900L);
    }

    @Test
    void refreshToken_revokedToken_throwsInvalidTokenException() {
        UUID userId = UUID.randomUUID();
        RefreshToken revokedToken = new RefreshToken(
                "hashed-revoked-jwt",
                userId,
                Instant.now().plusSeconds(3600)
        );
        revokedToken.setRevoked(true);
        RefreshTokenRequest request = new RefreshTokenRequest("revoked-jwt");

        when(jwtService.validateRefreshToken("revoked-jwt")).thenReturn(userId);
        when(jwtService.hashToken("revoked-jwt")).thenReturn("hashed-revoked-jwt");
        when(refreshTokenRepository.findByTokenHash("hashed-revoked-jwt"))
                .thenReturn(Optional.of(revokedToken));

        assertThatThrownBy(() -> authService.refreshToken(request))
                .isInstanceOf(InvalidTokenException.class)
                .hasMessage("Refresh token is invalid or revoked");
    }

    @Test
    void refreshToken_userNotFound_throwsInvalidTokenException() {
        UUID userId = UUID.randomUUID();
        RefreshToken storedToken = new RefreshToken(
                "hashed-refresh-jwt",
                userId,
                Instant.now().plusSeconds(3600)
        );
        RefreshTokenRequest request = new RefreshTokenRequest("refresh-jwt");

        when(jwtService.validateRefreshToken("refresh-jwt")).thenReturn(userId);
        when(jwtService.hashToken("refresh-jwt")).thenReturn("hashed-refresh-jwt");
        when(refreshTokenRepository.findByTokenHash("hashed-refresh-jwt"))
                .thenReturn(Optional.of(storedToken));
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.refreshToken(request))
                .isInstanceOf(InvalidTokenException.class)
                .hasMessage("User not found for refresh token");
    }

    @Test
    void logout_validRefreshToken_revokesToken() {
        UUID userId = UUID.randomUUID();
        RefreshToken storedToken = new RefreshToken(
                "hashed-refresh-jwt",
                userId,
                Instant.now().plusSeconds(3600)
        );
        RefreshTokenRequest request = new RefreshTokenRequest("refresh-jwt");

        when(jwtService.validateRefreshToken("refresh-jwt")).thenReturn(userId);
        when(jwtService.hashToken("refresh-jwt")).thenReturn("hashed-refresh-jwt");
        when(refreshTokenRepository.findByTokenHash("hashed-refresh-jwt"))
                .thenReturn(Optional.of(storedToken));

        authService.logout(request);

        assertThat(storedToken.isRevoked()).isTrue();
        verify(refreshTokenRepository).save(storedToken);
    }

    @Test
    void logout_alreadyRevokedOrUnknownToken_throwsInvalidTokenException() {
        UUID userId = UUID.randomUUID();
        RefreshToken revokedToken = new RefreshToken(
                "hashed-revoked-jwt",
                userId,
                Instant.now().plusSeconds(3600)
        );
        revokedToken.setRevoked(true);
        RefreshTokenRequest request = new RefreshTokenRequest("revoked-jwt");

        when(jwtService.validateRefreshToken("revoked-jwt")).thenReturn(userId);
        when(jwtService.hashToken("revoked-jwt")).thenReturn("hashed-revoked-jwt");
        when(refreshTokenRepository.findByTokenHash("hashed-revoked-jwt"))
                .thenReturn(Optional.of(revokedToken));

        assertThatThrownBy(() -> authService.logout(request))
                .isInstanceOf(InvalidTokenException.class)
                .hasMessage("Refresh token is already revoked");

        verify(refreshTokenRepository, never()).save(any());
    }
}
