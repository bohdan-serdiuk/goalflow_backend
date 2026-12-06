package com.goalflow.tracker.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

@Schema(description = "Часткове оновлення завдання: передавайте лише поля, які треба змінити. "
        + "Для description, targetValue і targetDate значення null очищає поле. Тип завдання змінити не можна.")
public class UpdateTaskRequest {

    @Schema(description = "Нова назва", example = "Написати 12 інтеграційних тестів", maxLength = 100)
    @Size(max = 100, message = "Назва занадто довга (максимум 100 символів)")
    @Pattern(regexp = ".*\\S.*", message = "Назва не може бути порожньою")
    private String title;

    @Schema(description = "Новий опис; null — очистити", example = "Оновлений опис завдання", nullable = true)
    private String description;
    private boolean descriptionPresent;

    @Schema(description = "Нова вага — додатне ціле число", example = "4", minimum = "1")
    @Min(value = 1, message = "Вага має бути додатним цілим числом")
    private Integer weight;

    @Schema(description = "Нове цільове значення (додатне); null — очистити", example = "12", nullable = true)
    @Positive(message = "Цільове значення має бути додатним")
    private Double targetValue;
    private boolean targetValuePresent;

    @Schema(description = "Нова дата виконання (РРРР-ММ-ДД); null — очистити", example = "2027-06-15",
            type = "string", format = "date", nullable = true)
    private LocalDate targetDate;
    private boolean targetDatePresent;

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) {
        this.description = description;
        this.descriptionPresent = true;
    }

    public Integer getWeight() { return weight; }
    public void setWeight(Integer weight) { this.weight = weight; }

    public Double getTargetValue() { return targetValue; }
    public void setTargetValue(Double targetValue) {
        this.targetValue = targetValue;
        this.targetValuePresent = true;
    }

    public LocalDate getTargetDate() { return targetDate; }
    public void setTargetDate(LocalDate targetDate) {
        this.targetDate = targetDate;
        this.targetDatePresent = true;
    }

    @JsonIgnore
    @Schema(hidden = true)
    public boolean isDescriptionPresent() { return descriptionPresent; }

    @JsonIgnore
    @Schema(hidden = true)
    public boolean isTargetValuePresent() { return targetValuePresent; }

    @JsonIgnore
    @Schema(hidden = true)
    public boolean isTargetDatePresent() { return targetDatePresent; }
}
