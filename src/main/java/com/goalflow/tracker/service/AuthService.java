package com.goalflow.tracker.service;

import com.goalflow.tracker.dto.LoginRequest;
import com.goalflow.tracker.dto.RegisterRequest;
import com.goalflow.tracker.dto.UserResponse;
import com.goalflow.tracker.entity.User;
import com.goalflow.tracker.exception.BadRequestException;
import com.goalflow.tracker.exception.ConflictException;
import com.goalflow.tracker.exception.ResourceNotFoundException;
import com.goalflow.tracker.exception.UnauthorizedException;
import com.goalflow.tracker.mapper.UserMapper;
import com.goalflow.tracker.repository.UserRepository;
import com.goalflow.tracker.security.JwtService;
import io.jsonwebtoken.JwtException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
@Transactional
public class AuthService {

    private static final String INVALID_CREDENTIALS = "Невірна електронна пошта або пароль";
    private static final int MAX_PASSWORD_BYTES = 72;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public AuthResult register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        String username = request.username().trim();

        if (request.password().getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw new BadRequestException("Пароль занадто довгий (максимум 72 байти)");
        }

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Ця електронна пошта вже зайнята");
        }
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new ConflictException("Це ім’я користувача вже зайняте");
        }

        User user = new User();
        user.setEmail(email);
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(request.password()));
        userRepository.saveAndFlush(user);

        return issueTokens(user);
    }

    @Transactional(readOnly = true)
    public AuthResult login(LoginRequest request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw new UnauthorizedException(INVALID_CREDENTIALS);
        }
        User user = userRepository.findByEmailIgnoreCase(normalizeEmail(request.email()))
                .orElseThrow(() -> new UnauthorizedException(INVALID_CREDENTIALS));
        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new UnauthorizedException(INVALID_CREDENTIALS);
        }
        return issueTokens(user);
    }

    @Transactional(readOnly = true)
    public AuthResult refresh(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new UnauthorizedException("Потрібен токен оновлення");
        }
        Long userId;
        try {
            userId = jwtService.parseRefreshToken(refreshToken);
        } catch (JwtException | IllegalArgumentException ex) {
            throw new UnauthorizedException("Недійсний або прострочений токен оновлення");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UnauthorizedException("Недійсний або прострочений токен оновлення"));
        return issueTokens(user);
    }

    @Transactional(readOnly = true)
    public UserResponse getProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Користувача не знайдено"));
        return UserMapper.toResponse(user);
    }

    private AuthResult issueTokens(User user) {
        return new AuthResult(
                UserMapper.toResponse(user),
                jwtService.generateAccessToken(user),
                jwtService.generateRefreshToken(user));
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
