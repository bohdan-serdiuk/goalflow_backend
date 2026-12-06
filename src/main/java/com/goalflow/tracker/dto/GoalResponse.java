package com.goalflow.tracker.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Schema(description = "Ціль із завданнями та їхнім останнім прогресом")
public record GoalResponse(
        @Schema(description = "Ідентифікатор цілі", example = "12") Long id,
        @Schema(description = "Назва", example = "Вивчити Spring Boot") String title,
        @Schema(description = "Опис", example = "Завершити курсову роботу та підготуватися до захисту",
                nullable = true) String description,
        @Schema(description = "Бажана дата досягнення (РРРР-ММ-ДД)", example = "2027-06-30",
                type = "string", format = "date", nullable = true) LocalDate targetDate,
        @Schema(description = "Чи досягнуту ціль", example = "false")
        @JsonProperty("isCompleted") boolean isCompleted,
        @Schema(description = "Ідентифікатор власника", example = "1") Long userId,
        @Schema(description = "Дата й час створення (UTC)", example = "2026-11-28T10:15:30.123Z") Instant createdAt,
        @Schema(description = "Завдання цілі (від найстаріших до найновіших)") List<TaskResponse> tasks,
        @Schema(description = "Нотатки цілі (від найновіших). Є лише у відповідях про одну ціль, "
                + "а також при створенні та оновленні")
        @JsonInclude(JsonInclude.Include.NON_NULL) List<NoteResponse> notes,
        @Schema(description = "Лічильники") @JsonProperty("_count") TaskCount count
) {
}
