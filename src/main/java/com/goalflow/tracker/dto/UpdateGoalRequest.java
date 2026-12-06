package com.goalflow.tracker.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

@Schema(description = "Часткове оновлення цілі: передавайте лише поля, які треба змінити. "
        + "Для description і targetDate значення null очищає поле.")
public class UpdateGoalRequest {

    @Schema(description = "Нова назва", example = "Вивчити Spring Boot і Hibernate", maxLength = 100)
    @Size(max = 100, message = "Назва занадто довга (максимум 100 символів)")
    @Pattern(regexp = ".*\\S.*", message = "Назва не може бути порожньою")
    private String title;

    @Schema(description = "Новий опис; null — очистити", example = "Оновлений опис цілі", nullable = true)
    private String description;
    private boolean descriptionPresent;

    @Schema(description = "Нова дата досягнення (РРРР-ММ-ДД); null — очистити", example = "2027-09-01",
            type = "string", format = "date", nullable = true)
    private LocalDate targetDate;
    private boolean targetDatePresent;

    @Schema(description = "Позначити ціль досягнутою (true) або знову активною (false)", example = "true")
    private Boolean isCompleted;

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) {
        this.description = description;
        this.descriptionPresent = true;
    }

    public LocalDate getTargetDate() { return targetDate; }
    public void setTargetDate(LocalDate targetDate) {
        this.targetDate = targetDate;
        this.targetDatePresent = true;
    }

    public Boolean getIsCompleted() { return isCompleted; }
    public void setIsCompleted(Boolean isCompleted) { this.isCompleted = isCompleted; }

    @JsonIgnore
    @Schema(hidden = true)
    public boolean isDescriptionPresent() { return descriptionPresent; }

    @JsonIgnore
    @Schema(hidden = true)
    public boolean isTargetDatePresent() { return targetDatePresent; }
}
