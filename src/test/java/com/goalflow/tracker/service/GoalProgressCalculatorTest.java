package com.goalflow.tracker.service;

import com.goalflow.tracker.entity.TaskType;
import com.goalflow.tracker.service.GoalProgressCalculator.TaskSnapshot;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class GoalProgressCalculatorTest {

    @Test
    void completedGoalIsAlways100Percent() {
        var tasks = List.of(new TaskSnapshot(TaskType.BOOLEAN, 1, null, null, false));

        assertThat(GoalProgressCalculator.percent(true, tasks)).isEqualTo(100);
    }

    @Test
    void goalWithoutTasksIs0Percent() {
        assertThat(GoalProgressCalculator.percent(false, List.of())).isZero();
    }

    @Test
    void booleanTaskCountsFullWeightOnlyWhenLatestEntryIsCompleted() {
        var done = new TaskSnapshot(TaskType.BOOLEAN, 1, null, null, true);
        var notDone = new TaskSnapshot(TaskType.BOOLEAN, 1, null, null, false);

        assertThat(GoalProgressCalculator.percent(false, List.of(done, notDone))).isEqualTo(50);
    }

    @Test
    void weightsDecideHowMuchEachTaskCounts() {
        var heavyDone = new TaskSnapshot(TaskType.BOOLEAN, 3, null, null, true);
        var lightNotDone = new TaskSnapshot(TaskType.BOOLEAN, 1, null, null, false);

        assertThat(GoalProgressCalculator.percent(false, List.of(heavyDone, lightNotDone))).isEqualTo(75);
    }

    @Test
    void numericTaskCountsProportionallyToTarget() {
        var task = new TaskSnapshot(TaskType.NUMERIC, 1, 10.0, 4.0, false);

        assertThat(GoalProgressCalculator.percent(false, List.of(task))).isEqualTo(40);
    }

    @Test
    void numericTaskIsCappedAtItsWeight() {
        var task = new TaskSnapshot(TaskType.NUMERIC, 2, 10.0, 25.0, false);

        assertThat(GoalProgressCalculator.percent(false, List.of(task))).isEqualTo(100);
    }

    @Test
    void timerTaskUsesTheSameFormulaAsNumeric() {
        var task = new TaskSnapshot(TaskType.TIMER, 1, 60.0, 15.0, false);

        assertThat(GoalProgressCalculator.percent(false, List.of(task))).isEqualTo(25);
    }

    @Test
    void numericTaskWithoutProgressCountsAsZeroButStillCountsInTheTotal() {
        var noProgress = new TaskSnapshot(TaskType.NUMERIC, 1, 10.0, null, false);
        var done = new TaskSnapshot(TaskType.BOOLEAN, 1, null, null, true);

        assertThat(GoalProgressCalculator.percent(false, List.of(noProgress, done))).isEqualTo(50);
    }

    @Test
    void numericTaskWithoutTargetIsIgnored() {
        var noTarget = new TaskSnapshot(TaskType.NUMERIC, 5, null, 3.0, false);
        var done = new TaskSnapshot(TaskType.BOOLEAN, 1, null, null, true);

        assertThat(GoalProgressCalculator.percent(false, List.of(noTarget, done))).isEqualTo(100);
    }

    @Test
    void resultIsRoundedToWholePercent() {
        var tasks = List.of(
                new TaskSnapshot(TaskType.BOOLEAN, 1, null, null, true),
                new TaskSnapshot(TaskType.BOOLEAN, 1, null, null, false),
                new TaskSnapshot(TaskType.BOOLEAN, 1, null, null, false));

        assertThat(GoalProgressCalculator.percent(false, tasks)).isEqualTo(33);
    }
}
