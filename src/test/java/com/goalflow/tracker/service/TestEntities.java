package com.goalflow.tracker.service;

import com.goalflow.tracker.entity.Goal;
import com.goalflow.tracker.entity.ProgressEntry;
import com.goalflow.tracker.entity.Task;
import com.goalflow.tracker.entity.TaskType;
import org.springframework.beans.BeanUtils;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.time.LocalDate;

final class TestEntities {

    private TestEntities() {
    }

    static Goal goal(long id, String title) {
        Goal goal = new Goal();
        ReflectionTestUtils.setField(goal, "id", id);
        goal.setTitle(title);
        return goal;
    }

    static Task task(long id, Goal goal, String title, TaskType type) {
        Task task = new Task();
        ReflectionTestUtils.setField(task, "id", id);
        task.setGoal(goal);
        task.setTitle(title);
        task.setTaskType(type);
        return task;
    }

    static ProgressEntry entry(long id, Task task, LocalDate date, Double value, boolean completed) {
        ProgressEntry entry = BeanUtils.instantiateClass(ProgressEntry.class);
        ReflectionTestUtils.setField(entry, "id", id);
        ReflectionTestUtils.setField(entry, "task", task);
        ReflectionTestUtils.setField(entry, "entryDate", date);
        ReflectionTestUtils.setField(entry, "value", value);
        ReflectionTestUtils.setField(entry, "completed", completed);
        ReflectionTestUtils.setField(entry, "createdAt", Instant.parse("2026-11-28T10:00:00Z"));
        return entry;
    }
}
