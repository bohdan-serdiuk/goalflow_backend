package com.goalflow.tracker.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Результат автентифікації. Токен оновлення передається лише в httpOnly-cookie.")
public record AuthResponse(
        @Schema(description = "Поточний користувач") UserResponse user,
        @Schema(description = "JWT-токен доступу для заголовка Authorization: Bearer",
                example = "eyJhbGciOiJIUzM4NCJ9.eyJzdWIiOiIxIn0.signature") String accessToken) {
}
