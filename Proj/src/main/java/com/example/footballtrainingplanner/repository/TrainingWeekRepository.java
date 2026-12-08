package com.example.footballtrainingplanner.repository;

import com.example.footballtrainingplanner.model.TrainingWeek;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TrainingWeekRepository extends JpaRepository<TrainingWeek, Long> {
    boolean existsByPlanIdAndWeekNumber(Long planId, int weekNumber);

    boolean existsByPlanIdAndWeekNumberAndIdNot(Long planId, int weekNumber, Long id);

}
