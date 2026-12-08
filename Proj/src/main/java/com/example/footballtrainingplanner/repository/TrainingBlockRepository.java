package com.example.footballtrainingplanner.repository;

import com.example.footballtrainingplanner.model.TrainingBlock;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TrainingBlockRepository extends JpaRepository<TrainingBlock, Long> {
}
