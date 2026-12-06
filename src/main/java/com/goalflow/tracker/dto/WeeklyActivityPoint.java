package com.goalflow.tracker.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Активність за один день поточного тижня")
public record WeeklyActivityPoint(
        @Schema(description = "Скорочена назва дня (Mon, Tue, Wed, Thu, Fri, Sat, Sun)", example = "Mon") String day,
        @Schema(description = "Дата дня (РРРР-ММ-ДД)", example = "2026-11-23") String date,
        @Schema(description = "Кількість записів прогресу за день", example = "2") long count) {
}
