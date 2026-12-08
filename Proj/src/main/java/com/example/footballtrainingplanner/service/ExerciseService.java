package com.example.footballtrainingplanner.service;

import java.util.List;

import com.example.footballtrainingplanner.dto.ExerciseRequest;
import com.example.footballtrainingplanner.exception.ExerciseNotFoundException;
import com.example.footballtrainingplanner.exception.ResourceConflictException;
import com.example.footballtrainingplanner.model.Exercise;
import com.example.footballtrainingplanner.repository.ExerciseRepository;
import com.example.footballtrainingplanner.repository.SessionExerciseRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ExerciseService {

    private final ExerciseRepository repository;
    private final SessionExerciseRepository sessionExercises;

    private final ExerciseDiagramService diagrams;

    public ExerciseService(ExerciseRepository repository, SessionExerciseRepository sessionExercises,
                           ExerciseDiagramService diagrams) {
        this.repository = repository;
        this.sessionExercises = sessionExercises;
        this.diagrams = diagrams;
    }

    public List<Exercise> findAll() {
        return repository.findAll(Sort.by("id"));
    }

    public Exercise findById(Long id) {
        return repository.findById(id).orElseThrow(() -> new ExerciseNotFoundException(id));
    }

    @Transactional
    public Exercise create(ExerciseRequest request) {
        return repository.save(new Exercise(request.name(), request.description(), request.category(),
                request.recommendedDurationMinutes(), request.intensity()));
    }

    @Transactional
    public Exercise update(Long id, ExerciseRequest request) {
        Exercise exercise = repository.findForUpdate(id).orElseThrow(() -> new ExerciseNotFoundException(id));
        exercise.updateDetails(request.name(), request.description(), request.category(),
                request.recommendedDurationMinutes(), request.intensity());
        return exercise;
    }

    @Transactional
    public void delete(Long id) {
        Exercise exercise = repository.findForUpdate(id).orElseThrow(() -> new ExerciseNotFoundException(id));
        if (sessionExercises.existsByExerciseId(id)) {
            throw new ResourceConflictException("Exercise is used in a training session and cannot be deleted");
        }
        repository.delete(exercise);
        diagrams.deleteAfterCommit(exercise.getDiagramKey());
    }
}
