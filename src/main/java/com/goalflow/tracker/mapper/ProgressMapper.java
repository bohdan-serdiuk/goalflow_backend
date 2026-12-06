package com.goalflow.tracker.mapper;

import com.goalflow.tracker.dto.ProgressResponse;
import com.goalflow.tracker.entity.ProgressEntry;

public final class ProgressMapper {

    private ProgressMapper() {
    }

    public static ProgressResponse toResponse(ProgressEntry entry) {
        return new ProgressResponse(
                entry.getId(),
                entry.getTask().getId(),
                entry.getValue(),
                entry.isCompleted(),
                entry.getEntryDate(),
                Timestamps.millis(entry.getCreatedAt()));
    }
}
