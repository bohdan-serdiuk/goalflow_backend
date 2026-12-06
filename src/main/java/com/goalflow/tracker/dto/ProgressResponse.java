package com.goalflow.tracker.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.time.LocalDate;

@Schema(description = "Запис прогресу завдання за один календарний день")
public record ProgressResponse(
        @Schema(description = "Ідентифікатор запису", example = "104") Long id,
        @Schema(description = "Ідентифікатор завдання", example = "31") Long taskId,
        @Schema(description = "Кількість або хвилини", example = "25", nullable = true) Double value,
        @Schema(description = "Чи виконано завдання", example = "false")
        @JsonProperty("isCompleted") boolean isCompleted,
        @Schema(description = "Календарний день запису в часовому поясі застосунку (РРРР-ММ-ДД)",
                example = "2026-11-28", type = "string", format = "date") LocalDate entryDate,
        @Schema(description = "Дата й час створення запису (UTC)", example = "2026-11-28T10:15:30.123Z")
        Instant createdAt
) {
}
