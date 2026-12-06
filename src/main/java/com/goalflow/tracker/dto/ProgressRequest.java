package com.goalflow.tracker.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

@Schema(description = "Прогрес завдання за сьогодні. Значення чи позначку, яких немає в запиті, "
        + "збережений запис за цей день залишає без змін.")
public record ProgressRequest(
        @Schema(description = "Ідентифікатор завдання", example = "31")
        @NotNull(message = "Ідентифікатор завдання обов’язковий")
        Long taskId,

        @Schema(description = "Кількість (numeric) або хвилини (timer); для boolean-завдань не потрібне",
                example = "25", minimum = "0")
        @PositiveOrZero(message = "Значення не може бути від’ємним")
        Double value,

        @Schema(description = "Чи виконано завдання", example = "true")
        @JsonProperty("isCompleted") Boolean isCompleted
) {
}
