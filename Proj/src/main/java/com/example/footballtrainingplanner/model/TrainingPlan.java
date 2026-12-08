package com.example.footballtrainingplanner.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class TrainingPlan {

    private final String name;
    private final List<TrainingWeek> weeks = new ArrayList<>();

    public TrainingPlan(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Plan name must not be blank");
        }
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public List<TrainingWeek> getWeeks() {
        return List.copyOf(weeks);
    }

    public void addWeek(TrainingWeek week) {
        weeks.add(Objects.requireNonNull(week, "Training week is required"));
    }
}
