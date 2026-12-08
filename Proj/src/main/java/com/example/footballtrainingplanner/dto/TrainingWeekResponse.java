package com.example.footballtrainingplanner.dto;

import java.util.List;
import com.example.footballtrainingplanner.model.TrainingWeek;

public record TrainingWeekResponse(Long id, Long planId, int weekNumber, List<TrainingSessionResponse> sessions) {

    public static TrainingWeekResponse from(TrainingWeek week) {
        return new TrainingWeekResponse(week.getId(), week.getPlan().getId(), week.getWeekNumber(),
                week.getSessions().stream().map(TrainingSessionResponse::from).toList());
    }
}
