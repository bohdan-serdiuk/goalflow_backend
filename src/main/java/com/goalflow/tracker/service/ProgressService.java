package com.goalflow.tracker.service;

import com.goalflow.tracker.dto.ProgressRequest;
import com.goalflow.tracker.dto.ProgressResponse;
import com.goalflow.tracker.entity.ProgressEntry;
import com.goalflow.tracker.entity.Task;
import com.goalflow.tracker.exception.ResourceNotFoundException;
import com.goalflow.tracker.mapper.ProgressMapper;
import com.goalflow.tracker.repository.ProgressEntryRepository;
import com.goalflow.tracker.repository.TaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class ProgressService {

    private final ProgressEntryRepository progressRepository;
    private final TaskRepository taskRepository;
    private final Clock clock;

    public ProgressService(ProgressEntryRepository progressRepository, TaskRepository taskRepository, Clock clock) {
        this.progressRepository = progressRepository;
        this.taskRepository = taskRepository;
        this.clock = clock;
    }

    public ProgressResponse upsert(Long userId, ProgressRequest request) {
        Task task = taskRepository.findByIdAndGoalUserId(request.taskId(), userId)
                .orElseThrow(() -> new ResourceNotFoundException("Завдання не знайдено"));

        LocalDate today = LocalDate.now(clock);

        boolean hasValue = request.value() != null;
        boolean hasCompleted = request.isCompleted() != null;
        progressRepository.upsert(
                task.getId(),
                today,
                hasValue,
                hasValue ? request.value() : 0.0,
                hasCompleted,
                hasCompleted && request.isCompleted());

        ProgressEntry entry = progressRepository.findByTaskIdAndEntryDate(task.getId(), today)
                .orElseThrow(() -> new IllegalStateException("Progress entry missing after upsert"));
        return ProgressMapper.toResponse(entry);
    }

    @Transactional(readOnly = true)
    public List<ProgressResponse> findHistory(Long taskId, Long userId) {
        Task task = taskRepository.findByIdAndGoalUserId(taskId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Завдання не знайдено"));
        return progressRepository.findByTaskIdOrderByEntryDateDescIdDesc(task.getId()).stream()
                .map(ProgressMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public Map<Long, ProgressEntry> findLatestByTaskId(Collection<Long> taskIds) {
        Map<Long, ProgressEntry> latest = new HashMap<>();
        if (taskIds.isEmpty()) {
            return latest;
        }
        for (ProgressEntry entry : progressRepository.findLatestForTasks(taskIds)) {
            latest.put(entry.getTask().getId(), entry);
        }
        return latest;
    }
}
