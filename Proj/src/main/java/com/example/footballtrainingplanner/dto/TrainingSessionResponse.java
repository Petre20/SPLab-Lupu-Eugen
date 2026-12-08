package com.example.footballtrainingplanner.dto;

import java.time.LocalDateTime;
import java.util.List;
import com.example.footballtrainingplanner.model.TrainingSession;
import com.example.footballtrainingplanner.model.TrainingSessionStatus;

public record TrainingSessionResponse(Long id, Long weekId, String name, LocalDateTime scheduledAt,
                                      String objective, TrainingSessionStatus status, int durationMinutes,
                                      List<TrainingComponentResponse> blocks) {

    public static TrainingSessionResponse from(TrainingSession session) {
        return new TrainingSessionResponse(session.getId(), session.getWeek().getId(), session.getName(),
                session.getScheduledAt(), session.getObjective(), session.getStatus(), session.getDurationMinutes(),
                session.getBlocks().stream().map(TrainingComponentResponse::from).toList());
    }
}
