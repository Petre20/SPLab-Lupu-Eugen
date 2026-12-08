package com.example.footballtrainingplanner.model;

import java.util.EnumMap;

/** Traverses one training tree and accumulates the durations of its exercise occurrences. */
public class TrainingStatisticsVisitor implements TrainingVisitor {

    private final EnumMap<ExerciseCategory, Long> durationByCategory = new EnumMap<>(ExerciseCategory.class);
    private long totalDurationMinutes;
    private long exerciseCount;

    public TrainingStatisticsVisitor() {
        for (ExerciseCategory category : ExerciseCategory.values()) {
            durationByCategory.put(category, 0L);
        }
    }

    @Override
    public void visit(TrainingPlan plan) {
        plan.getWeeks().forEach(week -> week.accept(this));
    }

    @Override
    public void visit(TrainingWeek week) {
        week.getSessions().forEach(session -> session.accept(this));
    }

    @Override
    public void visit(TrainingSession session) {
        session.getBlocks().forEach(block -> block.accept(this));
    }

    @Override
    public void visit(TrainingBlock block) {
        block.getComponents().forEach(component -> component.accept(this));
    }

    @Override
    public void visit(SessionExercise exercise) {
        long minutes = exercise.getDurationMinutes();
        totalDurationMinutes += minutes;
        exerciseCount++;
        durationByCategory.merge(exercise.getExercise().getCategory(), minutes, Long::sum);
    }

    public TrainingStatistics result() {
        return new TrainingStatistics(totalDurationMinutes, exerciseCount, durationByCategory);
    }
}
