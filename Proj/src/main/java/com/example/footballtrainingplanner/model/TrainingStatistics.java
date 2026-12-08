package com.example.footballtrainingplanner.model;

import java.util.Map;

public record TrainingStatistics(long totalDurationMinutes, long exerciseCount,
                                 Map<ExerciseCategory, Long> durationMinutesByCategory) {

    public TrainingStatistics {
        durationMinutesByCategory = Map.copyOf(durationMinutesByCategory);
    }
}
