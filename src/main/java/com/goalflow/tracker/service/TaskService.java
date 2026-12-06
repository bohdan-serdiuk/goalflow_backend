package com.goalflow.tracker.service;

import com.goalflow.tracker.dto.CreateTaskRequest;
import com.goalflow.tracker.dto.ProgressResponse;
import com.goalflow.tracker.dto.TaskResponse;
import com.goalflow.tracker.dto.UpdateTaskRequest;
import com.goalflow.tracker.entity.Goal;
import com.goalflow.tracker.entity.ProgressEntry;
import com.goalflow.tracker.entity.Task;
import com.goalflow.tracker.exception.ResourceNotFoundException;
import com.goalflow.tracker.mapper.TaskMapper;
import com.goalflow.tracker.repository.GoalRepository;
import com.goalflow.tracker.repository.TaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@Transactional
public class TaskService {

    private final TaskRepository taskRepository;
    private final GoalRepository goalRepository;
    private final ProgressService progressService;

    public TaskService(TaskRepository taskRepository, GoalRepository goalRepository,
                       ProgressService progressService) {
        this.taskRepository = taskRepository;
        this.goalRepository = goalRepository;
        this.progressService = progressService;
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> findAll(Long userId, Long goalId) {
        List<Task> tasks = goalId == null
                ? taskRepository.findByGoalUserIdOrderByCreatedAtAscIdAsc(userId)
                : taskRepository.findByGoalUserIdAndGoalIdOrderByCreatedAtAscIdAsc(userId, goalId);
        return toResponses(tasks);
    }

    @Transactional(readOnly = true)
    public TaskResponse findOne(Long taskId, Long userId) {
        return toResponses(List.of(getOwnedTask(taskId, userId))).get(0);
    }

    @Transactional(readOnly = true)
    public List<ProgressResponse> findProgress(Long taskId, Long userId) {
        return progressService.findHistory(taskId, userId);
    }

    public TaskResponse create(Long userId, CreateTaskRequest request) {
        Goal goal = goalRepository.findByIdAndUserId(request.goalId(), userId)
                .orElseThrow(() -> new ResourceNotFoundException("Ціль не знайдено"));

        Task task = new Task();
        task.setGoal(goal);
        task.setTaskType(request.taskType());
        task.setTitle(request.title().trim());
        task.setDescription(TextUtils.trimToNull(request.description()));
        task.setWeight(request.weight() != null ? request.weight() : 1);
        task.setTargetValue(request.targetValue());
        task.setTargetDate(request.targetDate());
        taskRepository.saveAndFlush(task);

        return TaskMapper.toResponse(task, null);
    }

    public TaskResponse update(Long taskId, Long userId, UpdateTaskRequest request) {
        Task task = getOwnedTask(taskId, userId);

        if (request.getTitle() != null) {
            task.setTitle(request.getTitle().trim());
        }
        if (request.isDescriptionPresent()) {
            task.setDescription(TextUtils.trimToNull(request.getDescription()));
        }
        if (request.getWeight() != null) {
            task.setWeight(request.getWeight());
        }
        if (request.isTargetValuePresent()) {
            task.setTargetValue(request.getTargetValue());
        }
        if (request.isTargetDatePresent()) {
            task.setTargetDate(request.getTargetDate());
        }
        taskRepository.saveAndFlush(task);

        return toResponses(List.of(task)).get(0);
    }

    public void delete(Long taskId, Long userId) {
        taskRepository.delete(getOwnedTask(taskId, userId));
    }

    private Task getOwnedTask(Long taskId, Long userId) {
        return taskRepository.findByIdAndGoalUserId(taskId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Завдання не знайдено"));
    }

    private List<TaskResponse> toResponses(List<Task> tasks) {
        Map<Long, ProgressEntry> latest =
                progressService.findLatestByTaskId(tasks.stream().map(Task::getId).toList());
        return tasks.stream()
                .map(task -> TaskMapper.toResponse(task, latest.get(task.getId())))
                .toList();
    }
}
