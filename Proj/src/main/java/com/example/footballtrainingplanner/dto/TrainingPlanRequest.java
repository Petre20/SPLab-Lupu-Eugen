package com.example.footballtrainingplanner.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TrainingPlanRequest(
        @NotBlank @Size(max = 255) String name
) {
}
