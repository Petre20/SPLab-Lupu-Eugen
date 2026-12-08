package com.example.footballtrainingplanner.dto;

import java.util.List;
import com.example.footballtrainingplanner.model.SessionExercise;
import com.example.footballtrainingplanner.model.TrainingBlock;
import com.example.footballtrainingplanner.model.TrainingComponent;

public record TrainingComponentResponse(Long id, String type, String name, int durationMinutes,
                                        Long exerciseId, List<TrainingComponentResponse> components) {

    public static TrainingComponentResponse from(TrainingComponent component) {
        if (component instanceof TrainingBlock block) {
            return new TrainingComponentResponse(block.getId(), "BLOCK", block.getName(),
                    block.getDurationMinutes(), null,
                    block.getComponents().stream().map(TrainingComponentResponse::from).toList());
        }
        SessionExercise occurrence = (SessionExercise) component;
        return new TrainingComponentResponse(occurrence.getId(), "EXERCISE", occurrence.getName(),
                occurrence.getDurationMinutes(), occurrence.getExercise().getId(), List.of());
    }
}
