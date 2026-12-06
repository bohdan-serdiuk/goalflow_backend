package com.goalflow.tracker.repository;

import com.goalflow.tracker.entity.Task;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TaskRepository extends JpaRepository<Task, Long> {

    @EntityGraph(attributePaths = "goal")
    Optional<Task> findByIdAndGoalUserId(Long id, Long userId);

    @EntityGraph(attributePaths = "goal")
    List<Task> findByGoalUserIdOrderByCreatedAtAscIdAsc(Long userId);

    @EntityGraph(attributePaths = "goal")
    List<Task> findByGoalUserIdAndGoalIdOrderByCreatedAtAscIdAsc(Long userId, Long goalId);

    List<Task> findByGoalIdInOrderByCreatedAtAscIdAsc(Collection<Long> goalIds);

    long countByGoalUserId(Long userId);

    @Query("""
            select t.taskType, count(t) from Task t
            where t.goal.user.id = :userId
            group by t.taskType
            """)
    List<Object[]> countByTypeForUser(@Param("userId") Long userId);
}
