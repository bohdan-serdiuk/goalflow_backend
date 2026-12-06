package com.goalflow.tracker.mapper;

import com.goalflow.tracker.dto.ProgressResponse;
import com.goalflow.tracker.dto.TaskResponse;
import com.goalflow.tracker.entity.ProgressEntry;
import com.goalflow.tracker.entity.Task;

import java.util.List;

public final class TaskMapper {

    private TaskMapper() {
    }

    public static TaskResponse toResponse(Task task, ProgressEntry latest) {
        List<ProgressResponse> entries = latest == null
                ? List.of()
                : List.of(ProgressMapper.toResponse(latest));
        return new TaskResponse(
                task.getId(),
                task.getTaskType(),
                task.getTitle(),
                task.getWeight(),
                task.getTargetValue(),
                task.getTargetDate(),
                task.getGoal().getId(),
                task.getDescription(),
                Timestamps.millis(task.getCreatedAt()),
                entries);
    }
}
