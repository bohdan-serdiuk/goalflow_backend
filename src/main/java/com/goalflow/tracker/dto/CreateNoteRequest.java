package com.goalflow.tracker.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "Дані для створення нотатки до однієї зі своїх цілей")
public record CreateNoteRequest(
        @Schema(description = "Ідентифікатор цілі", example = "12")
        @NotNull(message = "Ідентифікатор цілі обов’язковий")
        Long goalId,

        @Schema(description = "Заголовок нотатки", example = "Чек-лист до захисту", maxLength = 100)
        @NotBlank(message = "Назва обов’язкова")
        @Size(max = 100, message = "Назва занадто довга (максимум 100 символів)")
        String title,

        @Schema(description = "Текст нотатки (необов’язково)",
                example = "Пояснити тришарову архітектуру, роботу JWT та правило одного запису прогресу на день.")
        String content
) {
}
