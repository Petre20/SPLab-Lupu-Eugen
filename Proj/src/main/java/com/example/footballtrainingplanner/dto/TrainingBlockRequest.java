package com.example.footballtrainingplanner.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TrainingBlockRequest(
        @NotBlank @Size(max = 255) String name
) {
}
