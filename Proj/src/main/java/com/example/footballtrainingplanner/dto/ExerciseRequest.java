package com.example.footballtrainingplanner.dto;

import com.example.footballtrainingplanner.model.ExerciseCategory;
import com.example.footballtrainingplanner.model.IntensityLevel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record ExerciseRequest(
        @NotBlank @Size(max = 255) String name,
        @NotBlank String description,
        @NotNull ExerciseCategory category,
        @NotNull @Positive Integer recommendedDurationMinutes,
        @NotNull IntensityLevel intensity
) {
}
