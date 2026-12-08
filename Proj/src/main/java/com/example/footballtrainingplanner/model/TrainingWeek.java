package com.example.footballtrainingplanner.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class TrainingWeek {

    private final int weekNumber;
    private final List<TrainingSession> sessions = new ArrayList<>();

    public TrainingWeek(int weekNumber) {
        if (weekNumber <= 0) {
            throw new IllegalArgumentException("Week number must be positive");
        }
        this.weekNumber = weekNumber;
    }

    public int getWeekNumber() {
        return weekNumber;
    }

    public List<TrainingSession> getSessions() {
        return List.copyOf(sessions);
    }

    public void addSession(TrainingSession session) {
        sessions.add(Objects.requireNonNull(session, "Training session is required"));
    }
}
