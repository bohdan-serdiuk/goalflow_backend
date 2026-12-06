package com.goalflow.tracker.mapper;

import com.goalflow.tracker.dto.GoalResponse;
import com.goalflow.tracker.dto.NoteResponse;
import com.goalflow.tracker.dto.TaskCount;
import com.goalflow.tracker.dto.TaskResponse;
import com.goalflow.tracker.entity.Goal;

import java.util.List;

public final class GoalMapper {

    private GoalMapper() {
    }

    public static GoalResponse toResponse(Goal goal, List<TaskResponse> tasks, List<NoteResponse> notes) {
        return new GoalResponse(
                goal.getId(),
                goal.getTitle(),
                goal.getDescription(),
                goal.getTargetDate(),
                goal.isCompleted(),
                goal.getUser().getId(),
                Timestamps.millis(goal.getCreatedAt()),
                tasks,
                notes,
                new TaskCount(tasks.size()));
    }
}
