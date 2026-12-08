package com.example.footballtrainingplanner.dto;

import java.util.List;
import com.example.footballtrainingplanner.model.TrainingPlan;

public record TrainingPlanResponse(Long id, String name, List<TrainingWeekResponse> weeks) {

    public static TrainingPlanResponse from(TrainingPlan plan) {
        return new TrainingPlanResponse(plan.getId(), plan.getName(),
                plan.getWeeks().stream().map(TrainingWeekResponse::from).toList());
    }
}
