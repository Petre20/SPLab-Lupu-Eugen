package com.example.footballtrainingplanner.repository;

import java.util.Optional;

import com.example.footballtrainingplanner.model.Exercise;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ExerciseRepository extends JpaRepository<Exercise, Long> {

    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select e from Exercise e where e.id = :id")
    Optional<Exercise> findForRead(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Exercise e where e.id = :id")
    Optional<Exercise> findForUpdate(@Param("id") Long id);
}
