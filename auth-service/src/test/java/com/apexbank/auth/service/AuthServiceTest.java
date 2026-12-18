package com.apexbank.auth.service;

import com.apexbank.auth.domain.User;
import com.apexbank.auth.domain.UserRole;
import com.apexbank.auth.dto.AuthResponse;
import com.apexbank.auth.dto.RegisterRequest;
import com.apexbank.auth.exception.EmailAlreadyExistsException;
import com.apexbank.auth.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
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
    private PasswordEncoder passwordEncoder;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, passwordEncoder);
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
}
