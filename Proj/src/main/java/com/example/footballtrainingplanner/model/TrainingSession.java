package com.example.footballtrainingplanner.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import org.hibernate.annotations.DynamicUpdate;

@Entity
@Table(name = "training_sessions")
@DynamicUpdate // Keep concurrent detail and status changes from overwriting each other.
public class TrainingSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(name = "scheduled_at", nullable = false)
    private LocalDateTime scheduledAt;

    @Column(nullable = false, columnDefinition = "text")
    private String objective;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TrainingSessionStatus status = TrainingSessionStatus.DRAFT;

    @Column(nullable = false)
    private int position;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "week_id", nullable = false)
    private TrainingWeek week;

    @OneToMany(mappedBy = "session", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<TrainingBlock> blocks = new ArrayList<>();

    protected TrainingSession() {
    }

    public void accept(TrainingVisitor visitor) {
        visitor.visit(this);
    }

    public TrainingSession(String name, LocalDateTime scheduledAt, String objective) {
        updateDetails(name, scheduledAt, objective);
    }

    public void updateDetails(String name, LocalDateTime scheduledAt, String objective) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Session name must not be blank");
        }
        if (name.length() > 255) {
            throw new IllegalArgumentException("Session name must not exceed 255 characters");
        }
        if (objective == null || objective.isBlank()) {
            throw new IllegalArgumentException("Session objective must not be blank");
        }
        Objects.requireNonNull(scheduledAt, "Session schedule is required");
        this.name = name;
        this.scheduledAt = scheduledAt;
        this.objective = objective;
    }

    public Long getId() {
        return id;
    }

    public TrainingWeek getWeek() {
        return week;
    }

    void attachToWeek(TrainingWeek week, int position) {
        if (this.week != null) {
            throw new IllegalArgumentException("Session already belongs to a week");
        }
        this.week = week;
        this.position = position;
    }

    void detachFromWeek() {
        week = null;
    }

    void setPosition(int position) {
        this.position = position;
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

    public TrainingSessionStatus getStatus() {
        return status;
    }

    public void publish() {
        status = TrainingSessionStatus.PUBLISHED;
    }

    public List<TrainingBlock> getBlocks() {
        return List.copyOf(blocks);
    }

    public void addBlock(TrainingBlock block) {
        Objects.requireNonNull(block, "Training block is required");
        block.attachToSession(this, blocks.size());
        blocks.add(block);
    }

    public boolean removeBlock(TrainingBlock block) {
        if (!blocks.remove(block)) {
            return false;
        }
        block.detach();
        for (int i = 0; i < blocks.size(); i++) {
            blocks.get(i).setPosition(i);
        }
        return true;
    }

    public int getDurationMinutes() {
        return blocks.stream().mapToInt(TrainingBlock::getDurationMinutes).sum();
    }
}
