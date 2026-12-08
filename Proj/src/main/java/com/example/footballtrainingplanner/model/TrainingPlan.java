package com.example.footballtrainingplanner.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Comparator;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

@Entity
@Table(name = "training_plans")
public class TrainingPlan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 255)
    private String name;

    @OneToMany(mappedBy = "plan", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("weekNumber ASC")
    private List<TrainingWeek> weeks = new ArrayList<>();

    protected TrainingPlan() {
    }

    public void accept(TrainingVisitor visitor) {
        visitor.visit(this);
    }

    public TrainingPlan(String name) {
        updateName(name);
    }

    public void updateName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Plan name must not be blank");
        }
        if (name.length() > 255) {
            throw new IllegalArgumentException("Plan name must not exceed 255 characters");
        }
        this.name = name;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public List<TrainingWeek> getWeeks() {
        return weeks.stream().sorted(Comparator.comparingInt(TrainingWeek::getWeekNumber)).toList();
    }

    public void addWeek(TrainingWeek week) {
        Objects.requireNonNull(week, "Training week is required");
        if (weeks.stream().anyMatch(existing -> existing.getWeekNumber() == week.getWeekNumber())) {
            throw new IllegalArgumentException("Week number already exists in this plan");
        }
        week.attachToPlan(this);
        weeks.add(week);
    }

    public boolean removeWeek(TrainingWeek week) {
        if (!weeks.remove(week)) {
            return false;
        }
        week.detachFromPlan();
        return true;
    }
}
