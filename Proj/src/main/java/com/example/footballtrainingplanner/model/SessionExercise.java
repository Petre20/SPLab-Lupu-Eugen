package com.example.footballtrainingplanner.model;

import java.util.Objects;

/** Composite leaf: an exercise occurrence with its own training duration. */
public class SessionExercise implements TrainingComponent {

    private final Exercise exercise;
    private int durationMinutes;

    public SessionExercise(Exercise exercise, int durationMinutes) {
        this.exercise = Objects.requireNonNull(exercise, "Exercise is required");
        setDurationMinutes(durationMinutes);
    }

    public Exercise getExercise() {
        return exercise;
    }

    @Override
    public String getName() {
        return exercise.getName();
    }

    @Override
    public int getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(int durationMinutes) {
        if (durationMinutes <= 0) {
            throw new IllegalArgumentException("Session exercise duration must be positive");
        }
        this.durationMinutes = durationMinutes;
    }
}
