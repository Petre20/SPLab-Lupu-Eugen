package com.example.footballtrainingplanner.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TrainingSessionRequest(
        @NotBlank @Size(max = 255) String name,
        @NotNull LocalDateTime scheduledAt,
        @NotBlank String objective
) {
}
