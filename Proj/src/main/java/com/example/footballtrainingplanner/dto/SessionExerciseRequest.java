package com.example.footballtrainingplanner.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record SessionExerciseRequest(
        @NotNull @Positive Long exerciseId,
        @NotNull @Positive Integer durationMinutes
) {
}
