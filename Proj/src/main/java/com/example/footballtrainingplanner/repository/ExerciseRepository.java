package com.example.footballtrainingplanner.repository;

import com.example.footballtrainingplanner.model.Exercise;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExerciseRepository extends JpaRepository<Exercise, Long> {
}
