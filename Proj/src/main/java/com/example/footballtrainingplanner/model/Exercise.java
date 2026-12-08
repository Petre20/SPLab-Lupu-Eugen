package com.example.footballtrainingplanner.model;

import java.util.Objects;

/** A reusable exercise definition; its duration is a recommendation. */
public class Exercise {

    private final String name;
    private final String description;
    private final ExerciseCategory category;
    private final int recommendedDurationMinutes;
    private final IntensityLevel intensity;

    public Exercise(String name, String description, ExerciseCategory category,
                    int recommendedDurationMinutes, IntensityLevel intensity) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Exercise name must not be blank");
        }
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Exercise description must not be blank");
        }
        if (recommendedDurationMinutes <= 0) {
            throw new IllegalArgumentException("Recommended duration must be positive");
        }
        this.name = name;
        this.description = description;
        this.category = Objects.requireNonNull(category, "Exercise category is required");
        this.recommendedDurationMinutes = recommendedDurationMinutes;
        this.intensity = Objects.requireNonNull(intensity, "Exercise intensity is required");
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public ExerciseCategory getCategory() {
        return category;
    }

    public int getRecommendedDurationMinutes() {
        return recommendedDurationMinutes;
    }

    public IntensityLevel getIntensity() {
        return intensity;
    }
}
