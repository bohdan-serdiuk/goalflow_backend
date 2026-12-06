package com.goalflow.tracker.controller;

import com.goalflow.tracker.dto.ApiResponse;
import com.goalflow.tracker.dto.CreateTaskRequest;
import com.goalflow.tracker.dto.ProgressResponse;
import com.goalflow.tracker.dto.TaskResponse;
import com.goalflow.tracker.dto.UpdateTaskRequest;
import com.goalflow.tracker.security.AuthUser;
import com.goalflow.tracker.service.TaskService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/tasks")
@Tag(name = "Завдання", description = "Завдання трьох типів (boolean, numeric, timer), що належать цілі")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @GetMapping
    @Operation(summary = "Список моїх завдань",
            description = "Усі завдання користувача; за потреби лише завдання однієї цілі (параметр goalId).")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Список завдань")
    public ApiResponse<List<TaskResponse>> getAll(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser user,
                                                  @Parameter(description = "Показати лише завдання цієї цілі (необов’язково)", example = "12")
                                                  @RequestParam(required = false) Long goalId) {
        return ApiResponse.ok(taskService.findAll(user.id(), goalId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Деталі мого завдання", description = "Чуже завдання повертає 404.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Завдання")
    public ApiResponse<TaskResponse> getOne(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser user,
                                            @Parameter(description = "Ідентифікатор завдання", example = "31")
                                            @PathVariable Long id) {
        return ApiResponse.ok(taskService.findOne(id, user.id()));
    }

    @GetMapping("/{id}/progress")
    @Operation(summary = "Історія прогресу завдання",
            description = "Один запис на день, від найновішого дня до найстарішого.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Історія прогресу")
    public ApiResponse<List<ProgressResponse>> getProgress(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser user,
                                                           @Parameter(description = "Ідентифікатор завдання", example = "31")
                                                           @PathVariable Long id) {
        return ApiResponse.ok(taskService.findProgress(id, user.id()));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Створити завдання в моїй цілі",
            description = "Ціль має належати поточному користувачеві, інакше повертається 404.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Завдання створено")
    public ApiResponse<TaskResponse> create(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser user,
                                            @Valid @RequestBody CreateTaskRequest request) {
        return ApiResponse.ok(taskService.create(user.id(), request), "Завдання створено");
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Частково оновити завдання",
            description = "Передавайте лише поля, які треба змінити. null у description, targetValue чи targetDate "
                    + "очищає значення. Тип завдання змінити не можна.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Завдання оновлено")
    public ApiResponse<TaskResponse> update(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser user,
                                            @Parameter(description = "Ідентифікатор завдання", example = "31")
                                            @PathVariable Long id,
                                            @Valid @RequestBody UpdateTaskRequest request) {
        return ApiResponse.ok(taskService.update(id, user.id(), request), "Завдання оновлено");
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Видалити завдання", description = "Разом із завданням видаляються його записи прогресу.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Завдання видалено")
    public ApiResponse<Void> delete(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser user,
                                    @Parameter(description = "Ідентифікатор завдання", example = "31")
                                    @PathVariable Long id) {
        taskService.delete(id, user.id());
        return ApiResponse.message("Завдання видалено");
    }
}
