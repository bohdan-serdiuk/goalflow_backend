package com.goalflow.tracker.service;

import com.goalflow.tracker.entity.TaskType;

import java.util.List;

final class GoalProgressCalculator {

    private GoalProgressCalculator() {
    }

    record TaskSnapshot(TaskType type, int weight, Double targetValue, Double latestValue, boolean latestCompleted) {
    }

    static int percent(boolean goalCompleted, List<TaskSnapshot> tasks) {
        if (goalCompleted) {
            return 100;
        }
        double weightedSum = 0;
        double totalWeight = 0;
        for (TaskSnapshot task : tasks) {
            double weight = task.weight();
            if (task.type() == TaskType.BOOLEAN) {
                totalWeight += weight;
                weightedSum += task.latestCompleted() ? weight : 0;
            } else if (task.targetValue() != null && task.targetValue() != 0) {
                totalWeight += weight;
                double value = task.latestValue() != null ? task.latestValue() : 0;
                weightedSum += Math.min(weight, (value / task.targetValue()) * weight);
            }
        }
        return totalWeight == 0 ? 0 : (int) Math.round((weightedSum / totalWeight) * 100);
    }
}
