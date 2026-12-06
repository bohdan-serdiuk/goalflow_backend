package com.goalflow.tracker.dto;

import com.goalflow.tracker.entity.TaskType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Schema(description = "Завдання з останнім записом прогресу")
public record TaskResponse(
        @Schema(description = "Ідентифікатор завдання", example = "31") Long id,
        @Schema(description = "Тип завдання", example = "numeric",
                allowableValues = {"boolean", "numeric", "timer"}) TaskType taskType,
        @Schema(description = "Назва", example = "Написати інтеграційні тести") String title,
        @Schema(description = "Вага (важливість) завдання", example = "3") int weight,
        @Schema(description = "Цільове значення (кількість або хвилини)", example = "10", nullable = true)
        Double targetValue,
        @Schema(description = "Дата виконання (РРРР-ММ-ДД)", example = "2027-05-31",
                type = "string", format = "date", nullable = true) LocalDate targetDate,
        @Schema(description = "Ідентифікатор цілі", example = "12") Long goalId,
        @Schema(description = "Опис", example = "Покрити тестами автентифікацію та прогрес", nullable = true)
        String description,
        @Schema(description = "Дата й час створення (UTC)", example = "2026-11-28T10:15:30.123Z") Instant createdAt,
        @Schema(description = "Не більше одного елемента — найновіший запис прогресу завдання")
        List<ProgressResponse> progressEntries
) {
}
