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
import com.goalflow.tracker.repository.GoalRepository;
import com.goalflow.tracker.repository.ProgressEntryRepository;
import com.goalflow.tracker.repository.TaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnalyticsServiceTest {

    private static final long USER_ID = 1L;
    private static final LocalDate TODAY = LocalDate.of(2026, 11, 28);

    @Mock
    private GoalRepository goalRepository;
    @Mock
    private TaskRepository taskRepository;
    @Mock
    private ProgressEntryRepository progressRepository;
    @Mock
    private ProgressService progressService;

    private AnalyticsService analytics;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-11-28T10:00:00Z"), ZoneId.of("Europe/Kyiv"));
        analytics = new AnalyticsService(goalRepository, taskRepository, progressRepository, progressService, clock);
    }

    private static List<Object[]> rows(Object[]... rows) {
        return List.of(rows);
    }

    @Test
    void summaryCountsGoalsTasksAndRoundsTheCompletionRate() {
        when(goalRepository.countByUserId(USER_ID)).thenReturn(3L);
        when(goalRepository.countByUserIdAndCompletedTrue(USER_ID)).thenReturn(1L);
        when(goalRepository.countOverdue(USER_ID, TODAY)).thenReturn(1L);
        when(taskRepository.countByGoalUserId(USER_ID)).thenReturn(7L);
        when(progressRepository.countTasksEverCompleted(USER_ID)).thenReturn(4L);

        SummaryResponse summary = analytics.getSummary(USER_ID);

        assertThat(summary.totalGoals()).isEqualTo(3);
        assertThat(summary.completedGoals()).isEqualTo(1);
        assertThat(summary.activeGoals()).isEqualTo(2);
        assertThat(summary.overdueGoals()).isEqualTo(1);
        assertThat(summary.totalTasks()).isEqualTo(7);
        assertThat(summary.completedTasks()).isEqualTo(4);
        assertThat(summary.completionRate()).isEqualTo(33); // 1/3 = 33.3%
    }

    @Test
    void summaryWithoutGoalsHasZeroCompletionRate() {
        SummaryResponse summary = analytics.getSummary(USER_ID);

        assertThat(summary.totalGoals()).isZero();
        assertThat(summary.completionRate()).isZero();
    }

    @Test
    void taskDistributionAlwaysContainsAllThreeTypes() {
        when(taskRepository.countByTypeForUser(USER_ID))
                .thenReturn(rows(new Object[]{TaskType.NUMERIC, 2L}, new Object[]{TaskType.TIMER, 5L}));

        Map<String, Long> distribution = analytics.getTaskDistribution(USER_ID);

        assertThat(distribution).containsEntry("boolean", 0L)
                .containsEntry("numeric", 2L)
                .containsEntry("timer", 5L);
    }

    @Test
    void weeklyActivityHasSevenDaysFromMondayToSundayWithZeroForQuietDays() {
        LocalDate monday = LocalDate.of(2026, 11, 23);
        when(progressRepository.countPerDay(USER_ID, monday, monday.plusDays(6)))
                .thenReturn(rows(new Object[]{monday, 2L}, new Object[]{TODAY, 5L}));

        List<WeeklyActivityPoint> week = analytics.getWeeklyActivity(USER_ID);

        assertThat(week).hasSize(7);
        assertThat(week).extracting(WeeklyActivityPoint::day)
                .containsExactly("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun");
        assertThat(week).extracting(WeeklyActivityPoint::date)
                .containsExactly("2026-11-23", "2026-11-24", "2026-11-25", "2026-11-26",
                        "2026-11-27", "2026-11-28", "2026-11-29");
        assertThat(week).extracting(WeeklyActivityPoint::count).containsExactly(2L, 0L, 0L, 0L, 0L, 5L, 0L);
    }

    @Test
    void heatmapCovers365DaysEndingTodayAndFillsDaysWithoutActivity() {
        LocalDate start = TODAY.minusDays(364);
        when(progressRepository.countPerDay(USER_ID, start, TODAY))
                .thenReturn(rows(new Object[]{start, 1L}, new Object[]{LocalDate.of(2026, 6, 15), 3L}));

        List<HeatmapPoint> heatmap = analytics.getHeatmap(USER_ID);

        assertThat(heatmap).hasSize(365);
        assertThat(heatmap.get(0)).isEqualTo(new HeatmapPoint("2025-11-29", 1L));
        assertThat(heatmap.get(364)).isEqualTo(new HeatmapPoint("2026-11-28", 0L));
        assertThat(heatmap).contains(new HeatmapPoint("2026-06-15", 3L));
        assertThat(heatmap.stream().mapToLong(HeatmapPoint::count).sum()).isEqualTo(4L);
        assertThat(heatmap).extracting(HeatmapPoint::date).doesNotHaveDuplicates();
    }

    @Test
    void goalProgressDistributionBucketsGoalsByWeightedCompletion() {
        Goal completed = TestEntities.goal(1L, "Completed goal");
        completed.setCompleted(true);
        Goal half = TestEntities.goal(2L, "Half done");
        Goal empty = TestEntities.goal(3L, "No tasks");

        Task doneTask = TestEntities.task(10L, half, "Done", TaskType.BOOLEAN);
        Task openTask = TestEntities.task(11L, half, "Open", TaskType.BOOLEAN);
        ProgressEntry doneEntry = TestEntities.entry(100L, doneTask, TODAY, null, true);

        when(goalRepository.findByUserId(USER_ID)).thenReturn(List.of(completed, half, empty));
        when(taskRepository.findByGoalUserIdOrderByCreatedAtAscIdAsc(USER_ID)).thenReturn(List.of(doneTask, openTask));
        when(progressService.findLatestByTaskId(List.of(10L, 11L))).thenReturn(Map.of(10L, doneEntry));

        List<GoalProgressBucket> buckets = analytics.getGoalProgressDistribution(USER_ID);

        assertThat(buckets).extracting(GoalProgressBucket::range)
                .containsExactly("0-25", "26-50", "51-75", "76-99", "100");
        assertThat(buckets).extracting(GoalProgressBucket::count).containsExactly(1, 1, 0, 0, 1);
    }

    @Test
    void historyDescribesEachEntryTypeLikeTheOriginalApp() {
        Goal goal = TestEntities.goal(1L, "Fitness");
        Task boolTask = TestEntities.task(1L, goal, "Stretch", TaskType.BOOLEAN);
        Task timerTask = TestEntities.task(2L, goal, "Run", TaskType.TIMER);
        Task numericTask = TestEntities.task(3L, goal, "Pushups", TaskType.NUMERIC);
        Task finishedTask = TestEntities.task(4L, goal, "Book", TaskType.NUMERIC);

        when(progressRepository.findRecentForUser(eq(USER_ID), org.mockito.ArgumentMatchers.any(Pageable.class)))
                .thenReturn(List.of(
                        TestEntities.entry(1L, boolTask, TODAY, null, false),
                        TestEntities.entry(2L, timerTask, TODAY, 30.0, false),
                        TestEntities.entry(3L, numericTask, TODAY, 12.5, false),
                        TestEntities.entry(4L, finishedTask, TODAY, 1.0, true)));

        List<HistoryItem> history = analytics.getHistory(USER_ID, null);

        assertThat(history).extracting(HistoryItem::description).containsExactly(
                "Зафіксовано: Stretch",
                "Зафіксовано 30 хв: Run",
                "Оновлено прогрес: Pushups (12.5)",
                "Виконано завдання: Book");
        assertThat(history).extracting(HistoryItem::type).containsExactly(
                "progress_updated", "progress_updated", "progress_updated", "task_completed");
        assertThat(history.get(0).goalTitle()).isEqualTo("Fitness");
        assertThat(history.get(1).taskType()).isEqualTo(TaskType.TIMER);
    }

    @Test
    void historyLimitDefaultsTo30AndIsCappedAt200() {
        analytics.getHistory(USER_ID, null);
        analytics.getHistory(USER_ID, 5000);
        analytics.getHistory(USER_ID, 0);

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(progressRepository, org.mockito.Mockito.times(3)).findRecentForUser(eq(USER_ID), pageable.capture());
        assertThat(pageable.getAllValues()).extracting(Pageable::getPageSize).containsExactly(30, 200, 1);
    }
}
