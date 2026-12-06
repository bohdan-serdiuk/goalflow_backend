package com.goalflow.tracker.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(description = "Профіль користувача (без пароля)")
public record UserResponse(
        @Schema(description = "Ідентифікатор користувача", example = "1") Long id,
        @Schema(description = "Електронна пошта", example = "olena.shevchenko@example.com") String email,
        @Schema(description = "Ім’я користувача", example = "olena_shevchenko") String username,
        @Schema(description = "Дата й час реєстрації (UTC)", example = "2026-11-28T10:15:30.123Z") Instant createdAt) {
}
