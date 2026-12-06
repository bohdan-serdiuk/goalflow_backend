package com.goalflow.tracker.controller;

import com.goalflow.tracker.dto.ApiResponse;
import com.goalflow.tracker.dto.GoalProgressBucket;
import com.goalflow.tracker.dto.HeatmapPoint;
import com.goalflow.tracker.dto.HistoryItem;
import com.goalflow.tracker.dto.SummaryResponse;
import com.goalflow.tracker.dto.WeeklyActivityPoint;
import com.goalflow.tracker.security.AuthUser;
import com.goalflow.tracker.service.AnalyticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/analytics")
@Tag(name = "Аналітика", description = "Статистика цілей, завдань та активності поточного користувача")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/summary")
    @Operation(summary = "Загальна статистика",
            description = "Активні, досягнуті та прострочені цілі, кількість завдань і відсоток досягнутих цілей (0–100).")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Загальна статистика")
    public ApiResponse<SummaryResponse> summary(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser user) {
        return ApiResponse.ok(analyticsService.getSummary(user.id()));
    }

    @GetMapping("/task-distribution")
    @Operation(summary = "Розподіл завдань за типами",
            description = "Об’єкт із ключами boolean, numeric, timer; кількість — 0, якщо завдань типу немає.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Кількість завдань за типами")
    public ApiResponse<Map<String, Long>> taskDistribution(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser user) {
        return ApiResponse.ok(analyticsService.getTaskDistribution(user.id()));
    }

    @GetMapping("/goal-progress")
    @Operation(summary = "Цілі за діапазонами виконання",
            description = "Діапазони 0–25, 26–50, 51–75, 76–99 і 100 %; відсоток цілі рахується як зважений прогрес її завдань.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "П’ять діапазонів із кількістю цілей")
    public ApiResponse<List<GoalProgressBucket>> goalProgress(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser user) {
        return ApiResponse.ok(analyticsService.getGoalProgressDistribution(user.id()));
    }

    @GetMapping("/weekly-activity")
    @Operation(summary = "Активність за поточний тиждень",
            description = "Сім елементів від понеділка до неділі, зокрема дні без активності.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Активність за днями тижня")
    public ApiResponse<List<WeeklyActivityPoint>> weeklyActivity(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser user) {
        return ApiResponse.ok(analyticsService.getWeeklyActivity(user.id()));
    }

    @GetMapping("/heatmap")
    @Operation(summary = "Теплова карта активності за 365 днів",
            description = "По одному елементу на кожен день (від найстарішого до сьогоднішнього), зокрема дні без активності.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "365 елементів із кількістю записів прогресу")
    public ApiResponse<List<HeatmapPoint>> heatmap(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser user) {
        return ApiResponse.ok(analyticsService.getHeatmap(user.id()));
    }

    @GetMapping("/history")
    @Operation(summary = "Історія активності",
            description = "Останні події від найновіших. Типи подій: task_completed і progress_updated.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Список подій")
    public ApiResponse<List<HistoryItem>> history(
            @Parameter(hidden = true) @AuthenticationPrincipal AuthUser user,
            @Parameter(description = "Кількість подій: за замовчуванням 30, максимум 200 (менше 1 вважається за 1)",
                    example = "30")
            @RequestParam(required = false) Integer limit) {
        return ApiResponse.ok(analyticsService.getHistory(user.id(), limit));
    }
}
