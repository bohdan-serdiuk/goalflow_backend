package com.goalflow.tracker.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Дані для входу")
public record LoginRequest(
        @Schema(description = "Електронна пошта", example = "olena.shevchenko@example.com")
        @NotBlank(message = "Електронна пошта та пароль обов’язкові") String email,
        @Schema(description = "Пароль", example = "Qwerty2026")
        @NotBlank(message = "Електронна пошта та пароль обов’язкові") String password
) {
}
