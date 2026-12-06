package com.goalflow.tracker.controller;

import com.goalflow.tracker.dto.ApiResponse;
import com.goalflow.tracker.dto.ProgressRequest;
import com.goalflow.tracker.dto.ProgressResponse;
import com.goalflow.tracker.security.AuthUser;
import com.goalflow.tracker.service.ProgressService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/progress")
@Tag(name = "Прогрес", description = "Щоденний прогрес виконання завдань")
public class ProgressController {

    private final ProgressService progressService;

    public ProgressController(ProgressService progressService) {
        this.progressService = progressService;
    }

    @PostMapping
    @Operation(summary = "Записати прогрес завдання за сьогодні",
            description = "На одне завдання припадає один запис на календарний день (за часовим поясом застосунку): "
                    + "перший виклик за день створює запис, наступні оновлюють його. "
                    + "Завжди повертає 200 із поточним станом запису.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Запис прогресу створено або оновлено")
    public ApiResponse<ProgressResponse> upsert(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser user,
                                                @Valid @RequestBody ProgressRequest request) {
        return ApiResponse.ok(progressService.upsert(user.id(), request), "Прогрес оновлено");
    }
}
