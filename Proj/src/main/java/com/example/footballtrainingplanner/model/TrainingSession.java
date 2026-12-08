package com.example.footballtrainingplanner.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class TrainingSession {

    private final String name;
    private final LocalDateTime scheduledAt;
    private final String objective;
    private final List<TrainingBlock> blocks = new ArrayList<>();

    public TrainingSession(String name, LocalDateTime scheduledAt, String objective) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Session name must not be blank");
        }
        if (objective == null || objective.isBlank()) {
            throw new IllegalArgumentException("Session objective must not be blank");
        }
        this.name = name;
        this.scheduledAt = Objects.requireNonNull(scheduledAt, "Session schedule is required");
        this.objective = objective;
    }

    public String getName() {
        return name;
    }

    public LocalDateTime getScheduledAt() {
        return scheduledAt;
    }

    public String getObjective() {
        return objective;
    }

    public List<TrainingBlock> getBlocks() {
        return List.copyOf(blocks);
    }

    public void addBlock(TrainingBlock block) {
        blocks.add(Objects.requireNonNull(block, "Training block is required"));
    }

    public int getDurationMinutes() {
        return blocks.stream().mapToInt(TrainingBlock::getDurationMinutes).sum();
    }
}
