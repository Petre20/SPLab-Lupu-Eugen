package com.example.footballtrainingplanner.repository;

import com.example.footballtrainingplanner.model.TrainingPlan;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TrainingPlanRepository extends JpaRepository<TrainingPlan, Long> {
}
