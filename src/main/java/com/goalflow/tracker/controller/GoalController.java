package com.goalflow.tracker.controller;

import com.goalflow.tracker.dto.ApiResponse;
import com.goalflow.tracker.dto.CreateGoalRequest;
import com.goalflow.tracker.dto.GoalResponse;
import com.goalflow.tracker.dto.UpdateGoalRequest;
import com.goalflow.tracker.security.AuthUser;
import com.goalflow.tracker.service.GoalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/goals")
@Tag(name = "Цілі", description = "Особисті цілі користувача. Статус виконання змінюється через PATCH (поле isCompleted).")
public class GoalController {

    private final GoalService goalService;

    public GoalController(GoalService goalService) {
        this.goalService = goalService;
    }

    @GetMapping
    @Operation(summary = "Список моїх цілей",
            description = "Від найновіших до найстаріших; кожна ціль містить завдання з останнім записом прогресу "
                    + "(без нотаток).")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Список цілей")
    public ApiResponse<List<GoalResponse>> getAll(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser user) {
        return ApiResponse.ok(goalService.findAll(user.id()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Деталі моєї цілі",
            description = "Містить завдання, їхній останній прогрес і нотатки. Чужа ціль повертає 404.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Ціль із завданнями та нотатками")
    public ApiResponse<GoalResponse> getOne(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser user,
                                            @Parameter(description = "Ідентифікатор цілі", example = "12")
                                            @PathVariable Long id) {
        return ApiResponse.ok(goalService.findOne(id, user.id()));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Створити ціль")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Ціль створено")
    public ApiResponse<GoalResponse> create(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser user,
                                            @Valid @RequestBody CreateGoalRequest request) {
        return ApiResponse.ok(goalService.create(user.id(), request), "Ціль створено");
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Частково оновити ціль",
            description = "Передавайте лише поля, які треба змінити. null у description чи targetDate очищає значення. "
                    + "Поле isCompleted змінює статус виконання цілі.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Ціль оновлено")
    public ApiResponse<GoalResponse> update(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser user,
                                            @Parameter(description = "Ідентифікатор цілі", example = "12")
                                            @PathVariable Long id,
                                            @Valid @RequestBody UpdateGoalRequest request) {
        return ApiResponse.ok(goalService.update(id, user.id(), request), "Ціль оновлено");
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Видалити ціль",
            description = "Разом із ціллю видаляються її завдання, записи прогресу та нотатки.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Ціль видалено")
    public ApiResponse<Void> delete(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser user,
                                    @Parameter(description = "Ідентифікатор цілі", example = "12")
                                    @PathVariable Long id) {
        goalService.delete(id, user.id());
        return ApiResponse.message("Ціль видалено");
    }
}
