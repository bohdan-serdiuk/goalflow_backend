package com.goalflow.tracker.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Група цілей за відсотком виконання")
public record GoalProgressBucket(
        @Schema(description = "Ідентифікатор діапазону", example = "26-50") String range,
        @Schema(description = "Підпис діапазону для відображення", example = "26–50%") String label,
        @Schema(description = "Кількість цілей у діапазоні", example = "2") int count,
        @Schema(description = "Нижня межа діапазону, %", example = "26") int min,
        @Schema(description = "Верхня межа діапазону, %", example = "50") int max) {
}
