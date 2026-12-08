package com.example.footballtrainingplanner.dto;

import com.example.footballtrainingplanner.model.Exercise;
import com.example.footballtrainingplanner.model.ExerciseCategory;
import com.example.footballtrainingplanner.model.IntensityLevel;

public record ExerciseResponse(
        Long id,
        String name,
        String description,
        ExerciseCategory category,
        int recommendedDurationMinutes,
        IntensityLevel intensity
) {

    public static ExerciseResponse from(Exercise exercise) {
        return new ExerciseResponse(exercise.getId(), exercise.getName(), exercise.getDescription(),
                exercise.getCategory(), exercise.getRecommendedDurationMinutes(), exercise.getIntensity());
    }
}
