package com.example.footballtrainingplanner.dto;

import java.util.List;

public record ExerciseImportResult(int importedCount, List<RowError> errors) {

    public record RowError(long row, List<String> messages) {
    }
}
