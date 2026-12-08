package com.example.footballtrainingplanner.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.Objects;
import java.util.UUID;

/** A reusable exercise definition; its duration is a recommendation. */
@Entity
@Table(name = "exercises")
public class Exercise {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(nullable = false, columnDefinition = "text")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ExerciseCategory category;

    @Column(name = "recommended_duration_minutes", nullable = false)
    private int recommendedDurationMinutes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private IntensityLevel intensity;

    @Column(name = "diagram_key")
    private UUID diagramKey;

    public UUID getDiagramKey() {
        return diagramKey;
    }

    public void setDiagramKey(UUID diagramKey) {
        this.diagramKey = diagramKey;
    }

    protected Exercise() {
        // Required by JPA; application code uses the validated constructor.
    }

    public Exercise(String name, String description, ExerciseCategory category,
                    int recommendedDurationMinutes, IntensityLevel intensity) {
        updateDetails(name, description, category, recommendedDurationMinutes, intensity);
    }

    public void updateDetails(String name, String description, ExerciseCategory category,
                              int recommendedDurationMinutes, IntensityLevel intensity) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Exercise name must not be blank");
        }
        if (name.length() > 255) {
            throw new IllegalArgumentException("Exercise name must not exceed 255 characters");
        }
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Exercise description must not be blank");
        }
        if (recommendedDurationMinutes <= 0) {
            throw new IllegalArgumentException("Recommended duration must be positive");
        }
        Objects.requireNonNull(category, "Exercise category is required");
        Objects.requireNonNull(intensity, "Exercise intensity is required");

        this.name = name;
        this.description = description;
        this.category = category;
        this.recommendedDurationMinutes = recommendedDurationMinutes;
        this.intensity = intensity;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public ExerciseCategory getCategory() {
        return category;
    }

    public int getRecommendedDurationMinutes() {
        return recommendedDurationMinutes;
    }

    public IntensityLevel getIntensity() {
        return intensity;
    }
}
