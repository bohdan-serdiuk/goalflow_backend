package com.goalflow.tracker.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Часткове оновлення нотатки: передавайте лише поля, які треба змінити. "
        + "Для content значення null очищає текст.")
public class UpdateNoteRequest {

    @Schema(description = "Новий заголовок", example = "Чек-лист до захисту (оновлений)", maxLength = 100)
    @Size(max = 100, message = "Назва занадто довга (максимум 100 символів)")
    @Pattern(regexp = ".*\\S.*", message = "Назва не може бути порожньою")
    private String title;

    @Schema(description = "Новий текст; null — очистити", example = "Також показати Swagger UI та міграції Flyway.",
            nullable = true)
    private String content;
    private boolean contentPresent;

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getContent() { return content; }
    public void setContent(String content) {
        this.content = content;
        this.contentPresent = true;
    }

    @JsonIgnore
    @Schema(hidden = true)
    public boolean isContentPresent() { return contentPresent; }
}
