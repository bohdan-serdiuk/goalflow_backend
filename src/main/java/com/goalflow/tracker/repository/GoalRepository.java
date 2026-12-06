package com.goalflow.tracker.repository;

import com.goalflow.tracker.entity.Goal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface GoalRepository extends JpaRepository<Goal, Long> {

    List<Goal> findByUserIdOrderByCreatedAtDescIdDesc(Long userId);

    Optional<Goal> findByIdAndUserId(Long id, Long userId);

    List<Goal> findByUserId(Long userId);

    long countByUserId(Long userId);

    long countByUserIdAndCompletedTrue(Long userId);

    @Query("""
            select count(g) from Goal g
            where g.user.id = :userId and g.completed = false
              and g.targetDate is not null and g.targetDate < :today
            """)
    long countOverdue(@Param("userId") Long userId, @Param("today") LocalDate today);
}
