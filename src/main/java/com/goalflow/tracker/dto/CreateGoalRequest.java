package com.goalflow.tracker.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

@Schema(description = "Дані для створення цілі")
public record CreateGoalRequest(
        @Schema(description = "Назва цілі", example = "Вивчити Spring Boot", maxLength = 100)
        @NotBlank(message = "Назва обов’язкова")
        @Size(max = 100, message = "Назва занадто довга (максимум 100 символів)")
        String title,

        @Schema(description = "Опис цілі (необов’язково)",
                example = "Завершити курсову роботу та підготуватися до захисту")
        String description,

        @Schema(description = "Бажана дата досягнення у форматі РРРР-ММ-ДД (необов’язково)",
                example = "2027-06-30", type = "string", format = "date")
        LocalDate targetDate
) {
}
