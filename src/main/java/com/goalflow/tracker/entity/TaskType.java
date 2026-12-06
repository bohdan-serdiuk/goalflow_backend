package com.goalflow.tracker.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/**
 * The three kinds of tasks. In JSON they keep the original lower-case names
 * ("boolean", "numeric", "timer"); in the database the enum constant name is stored.
 */
public enum TaskType {
    BOOLEAN,
    NUMERIC,
    TIMER;

    @JsonValue
    public String toJson() {
        return name().toLowerCase();
    }

    @JsonCreator
    public static TaskType fromJson(String value) {
        if (value == null) {
            return null;
        }
        try {
            return valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid task type", e);
        }
    }
}
