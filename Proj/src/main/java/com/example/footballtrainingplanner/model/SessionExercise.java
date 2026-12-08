package com.example.footballtrainingplanner.model;

import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

/** Composite leaf: an exercise occurrence with its own training duration. */
@Entity
@DiscriminatorValue("EXERCISE")
public class SessionExercise extends TrainingComponent {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exercise_id")
    private Exercise exercise;

    @Column(name = "duration_minutes")
    private int durationMinutes;

    protected SessionExercise() {
    }

    @Override
    public void accept(TrainingVisitor visitor) {
        visitor.visit(this);
    }

    public SessionExercise(Exercise exercise, int durationMinutes) {
        this.exercise = Objects.requireNonNull(exercise, "Exercise is required");
        setDurationMinutes(durationMinutes);
    }

    public void updateDetails(Exercise exercise, int durationMinutes) {
        Objects.requireNonNull(exercise, "Exercise is required");
        setDurationMinutes(durationMinutes);
        this.exercise = exercise;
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
