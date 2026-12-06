package com.goalflow.tracker.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Стандартна обгортка відповіді API")
public record ApiResponse<T>(
        @Schema(description = "Чи успішно виконано запит", example = "true") boolean success,
        @Schema(description = "Корисне навантаження відповіді (відсутнє у відповідях без даних)") T data,
        @Schema(description = "Повідомлення для користувача", example = "Операцію виконано") String message,
        @Schema(description = "Перелік помилок валідації (лише у відповідях з помилкою 400)") List<String> errors) {

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, data, null, null);
    }

    public static <T> ApiResponse<T> ok(T data, String message) {
        return new ApiResponse<>(true, data, message, null);
    }

    public static ApiResponse<Void> message(String message) {
        return new ApiResponse<>(true, null, message, null);
    }

    public static ApiResponse<Void> error(String message, List<String> errors) {
        return new ApiResponse<>(false, null, message, errors);
    }
}
