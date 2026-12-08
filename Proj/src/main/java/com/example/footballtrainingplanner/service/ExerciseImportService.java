package com.example.footballtrainingplanner.service;

import java.io.InputStream;

import com.example.footballtrainingplanner.adapter.ExerciseCsvAdapter;
import com.example.footballtrainingplanner.dto.ExerciseImportResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ExerciseImportService {

    private final ExerciseCsvAdapter adapter;
    private final ExerciseService exercises;

    public ExerciseImportService(ExerciseCsvAdapter adapter, ExerciseService exercises) {
        this.adapter = adapter;
        this.exercises = exercises;
    }

    @Transactional
    public ExerciseImportResult importCsv(InputStream csv) {
        var parsed = adapter.read(csv);
        parsed.exercises().forEach(exercises::create);
        return new ExerciseImportResult(parsed.exercises().size(), parsed.errors());
    }
}
