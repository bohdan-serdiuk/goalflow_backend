package com.goalflow.tracker.service;

import com.goalflow.tracker.dto.GoalProgressBucket;
import com.goalflow.tracker.dto.HeatmapPoint;
import com.goalflow.tracker.dto.HistoryItem;
import com.goalflow.tracker.dto.SummaryResponse;
import com.goalflow.tracker.dto.WeeklyActivityPoint;
import com.goalflow.tracker.entity.Goal;
import com.goalflow.tracker.entity.ProgressEntry;
import com.goalflow.tracker.entity.Task;
import com.goalflow.tracker.entity.TaskType;
import com.goalflow.tracker.mapper.Timestamps;
import com.goalflow.tracker.repository.GoalRepository;
import com.goalflow.tracker.repository.ProgressEntryRepository;
import com.goalflow.tracker.repository.TaskRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class AnalyticsService {

    static final int DEFAULT_HISTORY_LIMIT = 30;
    static final int MAX_HISTORY_LIMIT = 200;
    static final int HEATMAP_DAYS = 365;

    private static final String[] WEEK_DAYS = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};

    private final GoalRepository goalRepository;
    private final TaskRepository taskRepository;
    private final ProgressEntryRepository progressRepository;
    private final ProgressService progressService;
    private final Clock clock;

    public AnalyticsService(GoalRepository goalRepository, TaskRepository taskRepository,
                            ProgressEntryRepository progressRepository, ProgressService progressService,
                            Clock clock) {
        this.goalRepository = goalRepository;
        this.taskRepository = taskRepository;
        this.progressRepository = progressRepository;
        this.progressService = progressService;
        this.clock = clock;
    }

    public SummaryResponse getSummary(Long userId) {
        long totalGoals = goalRepository.countByUserId(userId);
        long completedGoals = goalRepository.countByUserIdAndCompletedTrue(userId);
        long overdueGoals = goalRepository.countOverdue(userId, LocalDate.now(clock));
        long totalTasks = taskRepository.countByGoalUserId(userId);
        long completedTasks = progressRepository.countTasksEverCompleted(userId);

        int completionRate = totalGoals == 0
                ? 0
                : (int) Math.round(((double) completedGoals / totalGoals) * 100);

        return new SummaryResponse(totalGoals - completedGoals, completedGoals, overdueGoals,
                totalGoals, totalTasks, completedTasks, completionRate);
    }

    public Map<String, Long> getTaskDistribution(Long userId) {
        Map<String, Long> distribution = new LinkedHashMap<>();
        for (TaskType type : TaskType.values()) {
            distribution.put(type.toJson(), 0L);
        }
        for (Object[] row : taskRepository.countByTypeForUser(userId)) {
            distribution.put(((TaskType) row[0]).toJson(), (Long) row[1]);
        }
        return distribution;
    }

    public List<GoalProgressBucket> getGoalProgressDistribution(Long userId) {
        List<Goal> goals = goalRepository.findByUserId(userId);
        List<Task> tasks = taskRepository.findByGoalUserIdOrderByCreatedAtAscIdAsc(userId);
        Map<Long, ProgressEntry> latestByTask =
                progressService.findLatestByTaskId(tasks.stream().map(Task::getId).toList());

        Map<Long, List<GoalProgressCalculator.TaskSnapshot>> snapshotsByGoal = new HashMap<>();
        for (Task task : tasks) {
            ProgressEntry latest = latestByTask.get(task.getId());
            snapshotsByGoal.computeIfAbsent(task.getGoal().getId(), id -> new ArrayList<>())
                    .add(new GoalProgressCalculator.TaskSnapshot(
                            task.getTaskType(),
                            task.getWeight(),
                            task.getTargetValue(),
                            latest != null ? latest.getValue() : null,
                            latest != null && latest.isCompleted()));
        }

        int[] counts = new int[BUCKETS.length];
        for (Goal goal : goals) {
            int percent = GoalProgressCalculator.percent(
                    goal.isCompleted(), snapshotsByGoal.getOrDefault(goal.getId(), List.of()));
            for (int i = 0; i < BUCKETS.length; i++) {
                if (percent >= BUCKETS[i].min && percent <= BUCKETS[i].max) {
                    counts[i]++;
                    break;
                }
            }
        }

        List<GoalProgressBucket> result = new ArrayList<>();
        for (int i = 0; i < BUCKETS.length; i++) {
            result.add(new GoalProgressBucket(
                    BUCKETS[i].range, BUCKETS[i].label, counts[i], BUCKETS[i].min, BUCKETS[i].max));
        }
        return result;
    }

    public List<WeeklyActivityPoint> getWeeklyActivity(Long userId) {
        LocalDate monday = LocalDate.now(clock).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        Map<LocalDate, Long> countsByDate = countPerDay(userId, monday, monday.plusDays(6));

        List<WeeklyActivityPoint> result = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            LocalDate date = monday.plusDays(i);
            result.add(new WeeklyActivityPoint(WEEK_DAYS[i], date.toString(), countsByDate.getOrDefault(date, 0L)));
        }
        return result;
    }

    public List<HeatmapPoint> getHeatmap(Long userId) {
        LocalDate today = LocalDate.now(clock);
        LocalDate start = today.minusDays(HEATMAP_DAYS - 1L);
        Map<LocalDate, Long> countsByDate = countPerDay(userId, start, today);

        List<HeatmapPoint> result = new ArrayList<>(HEATMAP_DAYS);
        for (LocalDate date = start; !date.isAfter(today); date = date.plusDays(1)) {
            result.add(new HeatmapPoint(date.toString(), countsByDate.getOrDefault(date, 0L)));
        }
        return result;
    }

    public List<HistoryItem> getHistory(Long userId, Integer requestedLimit) {
        int limit = requestedLimit == null
                ? DEFAULT_HISTORY_LIMIT
                : Math.max(1, Math.min(requestedLimit, MAX_HISTORY_LIMIT));

        return progressRepository.findRecentForUser(userId, PageRequest.of(0, limit)).stream()
                .map(this::toHistoryItem)
                .toList();
    }

    private HistoryItem toHistoryItem(ProgressEntry entry) {
        Task task = entry.getTask();
        String type;
        String description;
        if (entry.isCompleted()) {
            type = "task_completed";
            description = "Виконано завдання: " + task.getTitle();
        } else if (task.getTaskType() == TaskType.BOOLEAN) {
            type = "progress_updated";
            description = "Зафіксовано: " + task.getTitle();
        } else if (task.getTaskType() == TaskType.TIMER) {
            type = "progress_updated";
            description = "Зафіксовано " + formatNumber(entry.getValue()) + " хв: " + task.getTitle();
        } else {
            type = "progress_updated";
            description = "Оновлено прогрес: " + task.getTitle() + " (" + formatNumber(entry.getValue()) + ")";
        }
        return new HistoryItem(entry.getId(), type, description, task.getGoal().getTitle(),
                task.getTitle(), entry.getValue(), task.getTaskType(), Timestamps.millis(entry.getCreatedAt()));
    }

    private Map<LocalDate, Long> countPerDay(Long userId, LocalDate from, LocalDate to) {
        Map<LocalDate, Long> counts = new HashMap<>();
        for (Object[] row : progressRepository.countPerDay(userId, from, to)) {
            counts.put((LocalDate) row[0], (Long) row[1]);
        }
        return counts;
    }

    static String formatNumber(Double value) {
        double number = value == null ? 0 : value;
        if (number == Math.rint(number) && Math.abs(number) < 1e15) {
            return String.valueOf((long) number);
        }
        return String.valueOf(number);
    }

    private record Bucket(String range, String label, int min, int max) {
    }

    private static final Bucket[] BUCKETS = {
            new Bucket("0-25", "0\u201325%", 0, 25),
            new Bucket("26-50", "26\u201350%", 26, 50),
            new Bucket("51-75", "51\u201375%", 51, 75),
            new Bucket("76-99", "76\u201399%", 76, 99),
            new Bucket("100", "100%", 100, 100)
    };
}
