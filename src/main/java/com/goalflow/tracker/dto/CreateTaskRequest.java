package com.goalflow.tracker.dto;

import com.goalflow.tracker.entity.TaskType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

@Schema(description = "Дані для створення завдання в одній зі своїх цілей")
public record CreateTaskRequest(
        @Schema(description = "Ідентифікатор цілі, до якої належить завдання", example = "12")
        @NotNull(message = "Ідентифікатор цілі обов’язковий")
        Long goalId,

        @Schema(description = "Назва завдання", example = "Прочитати документацію Spring Security", maxLength = 100)
        @NotBlank(message = "Назва обов’язкова")
        @Size(max = 100, message = "Назва занадто довга (максимум 100 символів)")
        String title,

        @Schema(description = "Опис завдання (необов’язково)", example = "Розділи про JWT та авторизацію")
        String description,

        @Schema(description = "Тип завдання: boolean — виконано/не виконано, numeric — кількісна ціль, "
                + "timer — час у хвилинах", example = "numeric", allowableValues = {"boolean", "numeric", "timer"})
        @NotNull(message = "Недопустимий тип завдання")
        TaskType taskType,

        @Schema(description = "Важливість завдання — додатне ціле число (за замовчуванням 1)",
                example = "3", minimum = "1", defaultValue = "1")
        @Min(value = 1, message = "Вага має бути додатним цілим числом")
        Integer weight,

        @Schema(description = "Цільове значення для numeric (кількість) і timer (хвилини) завдань",
                example = "10")
        @Positive(message = "Цільове значення має бути додатним")
        Double targetValue,

        @Schema(description = "Дата, до якої завдання має бути виконане (РРРР-ММ-ДД)",
                example = "2027-05-31", type = "string", format = "date")
        LocalDate targetDate
) {
}
