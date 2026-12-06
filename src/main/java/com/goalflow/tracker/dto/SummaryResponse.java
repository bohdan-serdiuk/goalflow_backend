package com.goalflow.tracker.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Загальна статистика цілей і завдань")
public record SummaryResponse(
        @Schema(description = "Кількість незавершених цілей", example = "2") long activeGoals,
        @Schema(description = "Кількість досягнутих цілей", example = "1") long completedGoals,
        @Schema(description = "Кількість прострочених цілей (не досягнуті, дата вже минула)", example = "1")
        long overdueGoals,
        @Schema(description = "Загальна кількість цілей", example = "3") long totalGoals,
        @Schema(description = "Загальна кількість завдань", example = "7") long totalTasks,
        @Schema(description = "Кількість завдань, які хоча б раз були позначені виконаними", example = "4")
        long completedTasks,
        @Schema(description = "Відсоток досягнутих цілей (0–100)", example = "33", minimum = "0", maximum = "100")
        int completionRate
) {
}
