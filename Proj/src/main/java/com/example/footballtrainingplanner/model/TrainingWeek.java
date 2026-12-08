package com.example.footballtrainingplanner.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "training_weeks", uniqueConstraints = @UniqueConstraint(columnNames = {"plan_id", "week_number"}))
public class TrainingWeek {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "week_number", nullable = false)
    private int weekNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plan_id", nullable = false)
    private TrainingPlan plan;

    @OneToMany(mappedBy = "week", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<TrainingSession> sessions = new ArrayList<>();

    protected TrainingWeek() {
    }

    public void accept(TrainingVisitor visitor) {
        visitor.visit(this);
    }

    public TrainingWeek(int weekNumber) {
        updateWeekNumber(weekNumber);
    }

    public void updateWeekNumber(int weekNumber) {
        if (weekNumber <= 0) {
            throw new IllegalArgumentException("Week number must be positive");
        }
        if (plan != null && plan.getWeeks().stream()
                .anyMatch(existing -> existing != this && existing.getWeekNumber() == weekNumber)) {
            throw new IllegalArgumentException("Week number already exists in this plan");
        }
        this.weekNumber = weekNumber;
    }

    public Long getId() {
        return id;
    }

    public TrainingPlan getPlan() {
        return plan;
    }

    void attachToPlan(TrainingPlan plan) {
        if (this.plan != null) {
            throw new IllegalArgumentException("Week already belongs to a plan");
        }
        this.plan = plan;
    }

    void detachFromPlan() {
        plan = null;
    }

    public int getWeekNumber() {
        return weekNumber;
    }

    public List<TrainingSession> getSessions() {
        return List.copyOf(sessions);
    }

    public void addSession(TrainingSession session) {
        Objects.requireNonNull(session, "Training session is required");
        session.attachToWeek(this, sessions.size());
        sessions.add(session);
    }

    public boolean removeSession(TrainingSession session) {
        if (!sessions.remove(session)) {
            return false;
        }
        session.detachFromWeek();
        for (int i = 0; i < sessions.size(); i++) {
            sessions.get(i).setPosition(i);
        }
        return true;
    }
}
