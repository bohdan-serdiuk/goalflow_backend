package com.goalflow.tracker.service;

import com.goalflow.tracker.dto.CreateGoalRequest;
import com.goalflow.tracker.dto.GoalResponse;
import com.goalflow.tracker.dto.NoteResponse;
import com.goalflow.tracker.dto.TaskResponse;
import com.goalflow.tracker.dto.UpdateGoalRequest;
import com.goalflow.tracker.entity.Goal;
import com.goalflow.tracker.entity.Note;
import com.goalflow.tracker.entity.ProgressEntry;
import com.goalflow.tracker.entity.Task;
import com.goalflow.tracker.exception.ResourceNotFoundException;
import com.goalflow.tracker.mapper.GoalMapper;
import com.goalflow.tracker.mapper.NoteMapper;
import com.goalflow.tracker.mapper.TaskMapper;
import com.goalflow.tracker.repository.GoalRepository;
import com.goalflow.tracker.repository.NoteRepository;
import com.goalflow.tracker.repository.TaskRepository;
import com.goalflow.tracker.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class GoalService {

    private final GoalRepository goalRepository;
    private final TaskRepository taskRepository;
    private final NoteRepository noteRepository;
    private final UserRepository userRepository;
    private final ProgressService progressService;

    public GoalService(GoalRepository goalRepository, TaskRepository taskRepository,
                       NoteRepository noteRepository, UserRepository userRepository,
                       ProgressService progressService) {
        this.goalRepository = goalRepository;
        this.taskRepository = taskRepository;
        this.noteRepository = noteRepository;
        this.userRepository = userRepository;
        this.progressService = progressService;
    }

    @Transactional(readOnly = true)
    public List<GoalResponse> findAll(Long userId) {
        List<Goal> goals = goalRepository.findByUserIdOrderByCreatedAtDescIdDesc(userId);
        return assemble(goals, false);
    }

    @Transactional(readOnly = true)
    public GoalResponse findOne(Long goalId, Long userId) {
        return assemble(List.of(getOwnedGoal(goalId, userId)), true).get(0);
    }

    public GoalResponse create(Long userId, CreateGoalRequest request) {
        Goal goal = new Goal();
        goal.setUser(userRepository.getReferenceById(userId));
        goal.setTitle(request.title().trim());
        goal.setDescription(TextUtils.trimToNull(request.description()));
        goal.setTargetDate(request.targetDate());
        goalRepository.saveAndFlush(goal);
        return assemble(List.of(goal), true).get(0);
    }

    public GoalResponse update(Long goalId, Long userId, UpdateGoalRequest request) {
        Goal goal = getOwnedGoal(goalId, userId);

        if (request.getTitle() != null) {
            goal.setTitle(request.getTitle().trim());
        }
        if (request.isDescriptionPresent()) {
            goal.setDescription(TextUtils.trimToNull(request.getDescription()));
        }
        if (request.isTargetDatePresent()) {
            goal.setTargetDate(request.getTargetDate());
        }
        if (request.getIsCompleted() != null) {
            goal.setCompleted(request.getIsCompleted());
        }
        goalRepository.saveAndFlush(goal);
        return assemble(List.of(goal), true).get(0);
    }

    public void delete(Long goalId, Long userId) {
        goalRepository.delete(getOwnedGoal(goalId, userId));
    }

    private Goal getOwnedGoal(Long goalId, Long userId) {
        return goalRepository.findByIdAndUserId(goalId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Ціль не знайдено"));
    }

    private List<GoalResponse> assemble(List<Goal> goals, boolean includeNotes) {
        if (goals.isEmpty()) {
            return List.of();
        }
        List<Long> goalIds = goals.stream().map(Goal::getId).toList();

        List<Task> tasks = taskRepository.findByGoalIdInOrderByCreatedAtAscIdAsc(goalIds);
        Map<Long, ProgressEntry> latestByTask =
                progressService.findLatestByTaskId(tasks.stream().map(Task::getId).toList());

        Map<Long, List<TaskResponse>> tasksByGoal = new HashMap<>();
        for (Task task : tasks) {
            tasksByGoal.computeIfAbsent(task.getGoal().getId(), id -> new ArrayList<>())
                    .add(TaskMapper.toResponse(task, latestByTask.get(task.getId())));
        }

        Map<Long, List<NoteResponse>> notesByGoal = new HashMap<>();
        if (includeNotes) {
            for (Goal goal : goals) {
                List<Note> notes = noteRepository.findByGoalIdOrderByCreatedAtDescIdDesc(goal.getId());
                notesByGoal.put(goal.getId(), notes.stream().map(NoteMapper::toResponse).toList());
            }
        }

        return goals.stream()
                .map(goal -> GoalMapper.toResponse(
                        goal,
                        tasksByGoal.getOrDefault(goal.getId(), List.of()),
                        includeNotes ? notesByGoal.get(goal.getId()) : null))
                .toList();
    }
}
