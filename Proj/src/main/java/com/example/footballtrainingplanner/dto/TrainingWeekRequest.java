package com.example.footballtrainingplanner.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record TrainingWeekRequest(
        @NotNull @Positive Integer weekNumber
) {
}
