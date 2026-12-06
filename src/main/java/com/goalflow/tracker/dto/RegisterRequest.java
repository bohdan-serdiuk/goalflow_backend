package com.goalflow.tracker.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Дані для реєстрації нового користувача")
public record RegisterRequest(
        @Schema(description = "Електронна пошта (унікальна, регістр не враховується)",
                example = "olena.shevchenko@example.com", maxLength = 100)
        @NotBlank(message = "Електронна пошта обов’язкова")
        @Size(max = 100, message = "Електронна пошта має містити не більше 100 символів")
        @Email(message = "Некоректний формат електронної пошти")
        @Pattern(regexp = "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$", message = "Некоректний формат електронної пошти")
        String email,

        @Schema(description = "Ім’я користувача (унікальне): латинські літери, цифри та підкреслення",
                example = "olena_shevchenko", minLength = 3, maxLength = 50)
        @NotBlank(message = "Ім’я користувача обов’язкове")
        @Size(min = 3, max = 50, message = "Ім’я користувача має містити від 3 до 50 символів")
        @Pattern(regexp = "^[a-zA-Z0-9_]*$",
                message = "Ім’я користувача може містити лише латинські літери, цифри та підкреслення")
        String username,

        @Schema(description = "Пароль: щонайменше 8 символів, велика латинська літера та цифра",
                example = "Qwerty2026", minLength = 8, maxLength = 72)
        @NotBlank(message = "Пароль обов’язковий")
        @Size(min = 8, message = "Пароль має містити щонайменше 8 символів")
        @Size(max = 72, message = "Пароль має містити не більше 72 символів")
        @Pattern(regexp = ".*[A-Z].*", message = "Пароль має містити щонайменше одну велику латинську літеру")
        @Pattern(regexp = ".*[0-9].*", message = "Пароль має містити щонайменше одну цифру")
        String password
) {
}
