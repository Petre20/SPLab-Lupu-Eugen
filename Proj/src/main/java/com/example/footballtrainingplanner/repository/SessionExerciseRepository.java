package com.example.footballtrainingplanner.repository;

import com.example.footballtrainingplanner.model.SessionExercise;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SessionExerciseRepository extends JpaRepository<SessionExercise, Long> {
    boolean existsByExerciseId(Long exerciseId);

}
