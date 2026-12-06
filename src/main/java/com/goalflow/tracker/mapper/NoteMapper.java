package com.goalflow.tracker.mapper;

import com.goalflow.tracker.dto.NoteResponse;
import com.goalflow.tracker.entity.Note;

public final class NoteMapper {

    private NoteMapper() {
    }

    public static NoteResponse toResponse(Note note) {
        return new NoteResponse(
                note.getId(),
                note.getGoal().getId(),
                note.getUser().getId(),
                note.getTitle(),
                note.getContent(),
                Timestamps.millis(note.getCreatedAt()),
                Timestamps.millis(note.getUpdatedAt()));
    }
}
