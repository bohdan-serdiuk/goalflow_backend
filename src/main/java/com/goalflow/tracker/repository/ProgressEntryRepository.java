package com.goalflow.tracker.repository;

import com.goalflow.tracker.entity.ProgressEntry;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProgressEntryRepository extends JpaRepository<ProgressEntry, Long> {

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            INSERT INTO progress_entries (task_id, entry_date, value, is_completed, created_at)
            VALUES (:taskId, :entryDate,
                    CASE WHEN :hasValue THEN CAST(:value AS double precision) END,
                    CASE WHEN :hasCompleted THEN :completed ELSE FALSE END,
                    now())
            ON CONFLICT (task_id, entry_date) DO UPDATE SET
                value = CASE WHEN :hasValue THEN CAST(:value AS double precision)
                             ELSE progress_entries.value END,
                is_completed = CASE WHEN :hasCompleted THEN :completed
                                    ELSE progress_entries.is_completed END
            """, nativeQuery = true)
    void upsert(@Param("taskId") Long taskId,
                @Param("entryDate") LocalDate entryDate,
                @Param("hasValue") boolean hasValue,
                @Param("value") double value,
                @Param("hasCompleted") boolean hasCompleted,
                @Param("completed") boolean completed);

    Optional<ProgressEntry> findByTaskIdAndEntryDate(Long taskId, LocalDate entryDate);

    List<ProgressEntry> findByTaskIdOrderByEntryDateDescIdDesc(Long taskId);

    @Query("""
            select p from ProgressEntry p
            where p.task.id in :taskIds
              and p.entryDate = (select max(p2.entryDate) from ProgressEntry p2
                                 where p2.task.id = p.task.id)
            """)
    List<ProgressEntry> findLatestForTasks(@Param("taskIds") Collection<Long> taskIds);

    @Query("""
            select count(distinct p.task.id) from ProgressEntry p
            where p.completed = true and p.task.goal.user.id = :userId
            """)
    long countTasksEverCompleted(@Param("userId") Long userId);

    @Query("""
            select p.entryDate, count(p) from ProgressEntry p
            where p.task.goal.user.id = :userId
              and p.entryDate between :from and :to
            group by p.entryDate
            """)
    List<Object[]> countPerDay(@Param("userId") Long userId,
                               @Param("from") LocalDate from,
                               @Param("to") LocalDate to);

    @Query("""
            select p from ProgressEntry p
            join fetch p.task t
            join fetch t.goal g
            where g.user.id = :userId
            order by p.createdAt desc, p.id desc
            """)
    List<ProgressEntry> findRecentForUser(@Param("userId") Long userId, Pageable pageable);
}
