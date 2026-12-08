package com.example.footballtrainingplanner.adapter;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PushbackReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import com.example.footballtrainingplanner.dto.ExerciseImportResult.RowError;
import com.example.footballtrainingplanner.dto.ExerciseRequest;
import com.example.footballtrainingplanner.model.ExerciseCategory;
import com.example.footballtrainingplanner.model.IntensityLevel;
import jakarta.validation.Validator;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Component;

@Component
public class ExerciseCsvAdapter {

    private static final List<String> HEADER = List.of(
            "name", "description", "category", "recommendedDurationMinutes", "intensity");

    private final Validator validator;

    public ExerciseCsvAdapter(Validator validator) {
        this.validator = validator;
    }

    public ParsedExercises read(InputStream csv) {
        List<CSVRecord> records = readRecords(csv);
        if (records.isEmpty() || !records.get(0).toList().equals(HEADER)) {
            throw new IllegalArgumentException("Expected CSV header: " + String.join(",", HEADER));
        }

        List<ExerciseRequest> exercises = new ArrayList<>();
        List<RowError> errors = new ArrayList<>();
        for (CSVRecord record : records.subList(1, records.size())) {
            try {
                ExerciseRequest request = adapt(record);
                List<String> violations = validator.validate(request).stream()
                        .map(violation -> violation.getPropertyPath() + " " + violation.getMessage())
                        .sorted()
                        .toList();
                if (violations.isEmpty()) {
                    exercises.add(request);
                } else {
                    errors.add(new RowError(record.getRecordNumber(), violations));
                }
            } catch (IllegalArgumentException exception) {
                errors.add(new RowError(record.getRecordNumber(), List.of(exception.getMessage())));
            }
        }
        return new ParsedExercises(List.copyOf(exercises), List.copyOf(errors));
    }

    private List<CSVRecord> readRecords(InputStream csv) {
        try (var reader = new PushbackReader(new InputStreamReader(csv, StandardCharsets.UTF_8.newDecoder()))) {
            int first = reader.read();
            if (first != -1 && first != '\uFEFF') {
                reader.unread(first);
            }
            try (var parser = CSVFormat.RFC4180.parse(reader)) {
                return parser.getRecords();
            }
        } catch (IOException | UncheckedIOException exception) {
            throw new IllegalArgumentException("Could not read the file as valid UTF-8 CSV", exception);
        }
    }

    private ExerciseRequest adapt(CSVRecord record) {
        if (record.size() != HEADER.size()) {
            throw new IllegalArgumentException("Expected five columns");
        }
        String name = record.get(0).strip();
        String description = record.get(1).strip();
        if (name.indexOf(0) >= 0 || description.indexOf(0) >= 0) {
            throw new IllegalArgumentException("Text fields must not contain NUL characters");
        }
        return new ExerciseRequest(name, description, enumValue(record.get(2), ExerciseCategory.class, "category"),
                duration(record.get(3)), enumValue(record.get(4), IntensityLevel.class, "intensity"));
    }

    private static int duration(String value) {
        try {
            return Integer.parseInt(value.strip());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("recommendedDurationMinutes must be a whole number");
        }
    }

    private static <E extends Enum<E>> E enumValue(String value, Class<E> type, String field) {
        try {
            return Enum.valueOf(type, value.strip());
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(field + " has an invalid value");
        }
    }

    public record ParsedExercises(List<ExerciseRequest> exercises, List<RowError> errors) {
    }
}
