package com.goalflow.tracker.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(description = "Нотатка до цілі")
public record NoteResponse(
        @Schema(description = "Ідентифікатор нотатки", example = "7") Long id,
        @Schema(description = "Ідентифікатор цілі", example = "12") Long goalId,
        @Schema(description = "Ідентифікатор власника", example = "1") Long userId,
        @Schema(description = "Заголовок", example = "Чек-лист до захисту") String title,
        @Schema(description = "Текст", example = "Пояснити тришарову архітектуру та роботу JWT", nullable = true)
        String content,
        @Schema(description = "Дата й час створення (UTC)", example = "2026-11-28T10:15:30.123Z") Instant createdAt,
        @Schema(description = "Дата й час останнього оновлення (UTC)", example = "2026-11-28T11:00:00.000Z")
        Instant updatedAt
) {
}
