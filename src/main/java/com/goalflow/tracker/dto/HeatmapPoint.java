package com.goalflow.tracker.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Активність за один день для теплової карти")
public record HeatmapPoint(
        @Schema(description = "Дата (РРРР-ММ-ДД)", example = "2026-11-28") String date,
        @Schema(description = "Кількість записів прогресу за день (0, якщо активності не було)", example = "3")
        long count) {
}
