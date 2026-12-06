package com.goalflow.tracker.service;

import com.goalflow.tracker.dto.ProgressRequest;
import com.goalflow.tracker.dto.ProgressResponse;
import com.goalflow.tracker.entity.Goal;
import com.goalflow.tracker.entity.ProgressEntry;
import com.goalflow.tracker.entity.Task;
import com.goalflow.tracker.entity.TaskType;
import com.goalflow.tracker.exception.ResourceNotFoundException;
import com.goalflow.tracker.repository.ProgressEntryRepository;
import com.goalflow.tracker.repository.TaskRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProgressServiceTest {

    private static final ZoneId KYIV = ZoneId.of("Europe/Kyiv");
    private static final long USER_ID = 1L;
    private static final long TASK_ID = 5L;

    @Mock
    private ProgressEntryRepository progressRepository;
    @Mock
    private TaskRepository taskRepository;

    private ProgressService serviceAt(String utcInstant) {
        Clock clock = Clock.fixed(Instant.parse(utcInstant), KYIV);
        return new ProgressService(progressRepository, taskRepository, clock);
    }

    private Task ownedTask() {
        Goal goal = TestEntities.goal(10L, "Read more");
        Task task = TestEntities.task(TASK_ID, goal, "Read books", TaskType.NUMERIC);
        when(taskRepository.findByIdAndGoalUserId(TASK_ID, USER_ID)).thenReturn(Optional.of(task));
        return task;
    }

    private void storedEntryFor(Task task, LocalDate day, Double value, boolean completed) {
        ProgressEntry entry = TestEntities.entry(77L, task, day, value, completed);
        when(progressRepository.findByTaskIdAndEntryDate(TASK_ID, day)).thenReturn(Optional.of(entry));
    }

    @Test
    void entryIsStoredForTheCalendarDayInTheApplicationTimeZone() {
        ProgressService service = serviceAt("2026-11-28T22:30:00Z");
        Task task = ownedTask();
        LocalDate kyivDay = LocalDate.of(2026, 11, 29);
        storedEntryFor(task, kyivDay, 30.0, false);

        ProgressResponse response = service.upsert(USER_ID, new ProgressRequest(TASK_ID, 30.0, null));

        verify(progressRepository).upsert(TASK_ID, kyivDay, true, 30.0, false, false);
        assertThat(response.entryDate()).isEqualTo(kyivDay);
        assertThat(response.value()).isEqualTo(30.0);
    }

    @Test
    void justBeforeMidnightInKyivStillCountsAsTheSameDay() {
        ProgressService service = serviceAt("2026-11-28T21:59:00Z");
        Task task = ownedTask();
        LocalDate kyivDay = LocalDate.of(2026, 11, 28);
        storedEntryFor(task, kyivDay, 4.0, false);

        service.upsert(USER_ID, new ProgressRequest(TASK_ID, 4.0, null));

        verify(progressRepository).upsert(TASK_ID, kyivDay, true, 4.0, false, false);
    }

    @Test
    void omittedValueAndFlagAreReportedAsAbsentSoStoredValuesAreKept() {
        ProgressService service = serviceAt("2026-11-28T10:00:00Z");
        Task task = ownedTask();
        LocalDate day = LocalDate.of(2026, 11, 28);
        storedEntryFor(task, day, 8.0, true);

        service.upsert(USER_ID, new ProgressRequest(TASK_ID, null, true));

        verify(progressRepository).upsert(TASK_ID, day, false, 0.0, true, true);
    }

    @Test
    void taskOfAnotherUserIsReportedAsNotFoundAndNothingIsWritten() {
        ProgressService service = serviceAt("2026-11-28T10:00:00Z");
        when(taskRepository.findByIdAndGoalUserId(TASK_ID, USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.upsert(USER_ID, new ProgressRequest(TASK_ID, 1.0, true)))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Завдання не знайдено");

        verify(progressRepository, never()).upsert(any(), any(), anyBoolean(), anyDouble(), anyBoolean(), anyBoolean());
    }
}
