package com.example.footballtrainingplanner.repository;

import com.example.footballtrainingplanner.model.TrainingSession;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TrainingSessionRepository extends JpaRepository<TrainingSession, Long> {
}
