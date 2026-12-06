package com.goalflow.tracker.service;

import com.goalflow.tracker.dto.CreateNoteRequest;
import com.goalflow.tracker.dto.NoteResponse;
import com.goalflow.tracker.dto.UpdateNoteRequest;
import com.goalflow.tracker.entity.Goal;
import com.goalflow.tracker.entity.Note;
import com.goalflow.tracker.exception.ResourceNotFoundException;
import com.goalflow.tracker.mapper.NoteMapper;
import com.goalflow.tracker.repository.GoalRepository;
import com.goalflow.tracker.repository.NoteRepository;
import com.goalflow.tracker.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class NoteService {

    private final NoteRepository noteRepository;
    private final GoalRepository goalRepository;
    private final UserRepository userRepository;

    public NoteService(NoteRepository noteRepository, GoalRepository goalRepository,
                       UserRepository userRepository) {
        this.noteRepository = noteRepository;
        this.goalRepository = goalRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<NoteResponse> findAll(Long userId, Long goalId) {
        List<Note> notes = goalId == null
                ? noteRepository.findByUserIdOrderByCreatedAtDescIdDesc(userId)
                : noteRepository.findByUserIdAndGoalIdOrderByCreatedAtDescIdDesc(userId, goalId);
        return notes.stream().map(NoteMapper::toResponse).toList();
    }

    public NoteResponse create(Long userId, CreateNoteRequest request) {
        Goal goal = goalRepository.findByIdAndUserId(request.goalId(), userId)
                .orElseThrow(() -> new ResourceNotFoundException("Ціль не знайдено"));

        Note note = new Note();
        note.setGoal(goal);
        note.setUser(userRepository.getReferenceById(userId));
        note.setTitle(request.title().trim());
        note.setContent(TextUtils.trimToNull(request.content()));
        noteRepository.saveAndFlush(note);
        return NoteMapper.toResponse(note);
    }

    public NoteResponse update(Long noteId, Long userId, UpdateNoteRequest request) {
        Note note = getOwnedNote(noteId, userId);
        if (request.getTitle() != null) {
            note.setTitle(request.getTitle().trim());
        }
        if (request.isContentPresent()) {
            note.setContent(TextUtils.trimToNull(request.getContent()));
        }
        noteRepository.saveAndFlush(note);
        return NoteMapper.toResponse(note);
    }

    public void delete(Long noteId, Long userId) {
        noteRepository.delete(getOwnedNote(noteId, userId));
    }

    private Note getOwnedNote(Long noteId, Long userId) {
        return noteRepository.findByIdAndUserId(noteId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Нотатку не знайдено"));
    }
}
