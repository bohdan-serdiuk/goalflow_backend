package com.goalflow.tracker.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;

/**
 * One progress record of a task for one calendar day. Rows are written only through
 * ProgressEntryRepository.upsert (INSERT ... ON CONFLICT), so this entity is read-only.
 */
@Entity
@Table(name = "progress_entries")
public class ProgressEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "task_id", nullable = false, updatable = false, insertable = false)
    private Task task;

    /** Calendar day in the application time zone; unique together with the task. */
    @Column(name = "entry_date", nullable = false, insertable = false, updatable = false)
    private LocalDate entryDate;

    /** May be null (boolean tasks usually have no numeric value). */
    @Column(insertable = false, updatable = false)
    private Double value;

    @Column(name = "is_completed", nullable = false, insertable = false, updatable = false)
    private boolean completed;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    protected ProgressEntry() {
        // required by JPA
    }

    public Long getId() { return id; }
    public Task getTask() { return task; }
    public LocalDate getEntryDate() { return entryDate; }
    public Double getValue() { return value; }
    public boolean isCompleted() { return completed; }
    public Instant getCreatedAt() { return createdAt; }
}
