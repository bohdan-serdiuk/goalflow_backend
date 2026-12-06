package com.goalflow.tracker.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Лічильники пов’язаних об’єктів цілі")
public record TaskCount(
        @Schema(description = "Кількість завдань у цілі", example = "3") int tasks) {
}
