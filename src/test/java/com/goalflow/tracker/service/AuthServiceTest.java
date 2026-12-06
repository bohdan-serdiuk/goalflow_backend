package com.goalflow.tracker.service;

import com.goalflow.tracker.dto.LoginRequest;
import com.goalflow.tracker.dto.RegisterRequest;
import com.goalflow.tracker.entity.User;
import com.goalflow.tracker.exception.BadRequestException;
import com.goalflow.tracker.exception.ConflictException;
import com.goalflow.tracker.exception.UnauthorizedException;
import com.goalflow.tracker.repository.UserRepository;
import com.goalflow.tracker.security.JwtService;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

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
    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    @Test
    void registerStoresOnlyTheHashedPasswordAndNormalizedEmail() {
        when(userRepository.existsByEmailIgnoreCase("test@mail.com")).thenReturn(false);
        when(userRepository.existsByUsernameIgnoreCase("tester")).thenReturn(false);
        when(passwordEncoder.encode("Secret123")).thenReturn("hashed-secret");
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(jwtService.generateAccessToken(any(User.class))).thenReturn("access");
        when(jwtService.generateRefreshToken(any(User.class))).thenReturn("refresh");

        AuthResult result = authService.register(new RegisterRequest(" Test@Mail.com ", "tester", "Secret123"));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getPassword()).isEqualTo("hashed-secret").isNotEqualTo("Secret123");
        assertThat(saved.getValue().getEmail()).isEqualTo("test@mail.com");
        assertThat(result.user().email()).isEqualTo("test@mail.com");
        assertThat(result.accessToken()).isEqualTo("access");
        assertThat(result.refreshToken()).isEqualTo("refresh");
    }

    @Test
    void registerRejectsTakenEmail() {
        when(userRepository.existsByEmailIgnoreCase("test@mail.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(new RegisterRequest("test@mail.com", "tester", "Secret123")))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Ця електронна пошта вже зайнята");
        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    void registerRejectsTakenUsername() {
        when(userRepository.existsByEmailIgnoreCase("test@mail.com")).thenReturn(false);
        when(userRepository.existsByUsernameIgnoreCase("tester")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(new RegisterRequest("test@mail.com", "tester", "Secret123")))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Це ім’я користувача вже зайняте");
    }

    @Test
    void loginFailsWithTheSameMessageForUnknownEmailAndWrongPassword() {
        when(userRepository.findByEmailIgnoreCase("nobody@mail.com")).thenReturn(Optional.empty());

        User user = new User();
        user.setEmail("test@mail.com");
        user.setPassword("hashed-secret");
        when(userRepository.findByEmailIgnoreCase("test@mail.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "hashed-secret")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest("nobody@mail.com", "whatever")))
                .isInstanceOf(UnauthorizedException.class).hasMessage("Невірна електронна пошта або пароль");
        assertThatThrownBy(() -> authService.login(new LoginRequest("test@mail.com", "wrong")))
                .isInstanceOf(UnauthorizedException.class).hasMessage("Невірна електронна пошта або пароль");
    }

    @Test
    void passwordsLongerThanBcryptLimitInBytesAreRejectedBeforeHashing() {
        String longPassword = "Я".repeat(40);

        assertThatThrownBy(() -> authService.register(new RegisterRequest("test@mail.com", "tester", longPassword)))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> authService.login(new LoginRequest("test@mail.com", longPassword)))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Невірна електронна пошта або пароль");
        verify(passwordEncoder, never()).encode(any());
        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    void refreshRequiresAToken() {
        assertThatThrownBy(() -> authService.refresh(null))
                .isInstanceOf(UnauthorizedException.class).hasMessage("Потрібен токен оновлення");
        assertThatThrownBy(() -> authService.refresh("  "))
                .isInstanceOf(UnauthorizedException.class).hasMessage("Потрібен токен оновлення");
    }

    @Test
    void refreshRejectsInvalidOrExpiredTokens() {
        when(jwtService.parseRefreshToken("broken")).thenThrow(new JwtException("bad token"));

        assertThatThrownBy(() -> authService.refresh("broken"))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Недійсний або прострочений токен оновлення");
    }

    @Test
    void refreshIssuesNewTokensForAKnownUser() {
        User user = new User();
        user.setEmail("test@mail.com");
        user.setUsername("tester");
        when(jwtService.parseRefreshToken("valid")).thenReturn(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(jwtService.generateAccessToken(user)).thenReturn("new-access");
        when(jwtService.generateRefreshToken(user)).thenReturn("new-refresh");

        AuthResult result = authService.refresh("valid");

        assertThat(result.accessToken()).isEqualTo("new-access");
        assertThat(result.refreshToken()).isEqualTo("new-refresh");
    }
}
