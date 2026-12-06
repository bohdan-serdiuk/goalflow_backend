package com.goalflow.tracker.dto;

import com.goalflow.tracker.entity.TaskType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(description = "Подія в історії активності")
public record HistoryItem(
        @Schema(description = "Ідентифікатор запису прогресу", example = "104") Long id,
        @Schema(description = "Тип події", example = "progress_updated",
                allowableValues = {"task_completed", "progress_updated"}) String type,
        @Schema(description = "Опис події українською", example = "Оновлено прогрес: Написати інтеграційні тести (7)")
        String description,
        @Schema(description = "Назва цілі", example = "Вивчити Spring Boot") String goalTitle,
        @Schema(description = "Назва завдання", example = "Написати інтеграційні тести") String taskTitle,
        @Schema(description = "Значення прогресу", example = "7", nullable = true) Double value,
        @Schema(description = "Тип завдання", example = "numeric",
                allowableValues = {"boolean", "numeric", "timer"}) TaskType taskType,
        @Schema(description = "Дата й час події (UTC)", example = "2026-11-28T10:15:30.123Z") Instant createdAt
) {
}
