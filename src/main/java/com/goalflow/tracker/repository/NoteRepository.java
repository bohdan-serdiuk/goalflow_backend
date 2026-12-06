package com.goalflow.tracker.repository;

import com.goalflow.tracker.entity.Note;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NoteRepository extends JpaRepository<Note, Long> {

    Optional<Note> findByIdAndUserId(Long id, Long userId);

    List<Note> findByUserIdOrderByCreatedAtDescIdDesc(Long userId);

    List<Note> findByUserIdAndGoalIdOrderByCreatedAtDescIdDesc(Long userId, Long goalId);

    List<Note> findByGoalIdOrderByCreatedAtDescIdDesc(Long goalId);
}
