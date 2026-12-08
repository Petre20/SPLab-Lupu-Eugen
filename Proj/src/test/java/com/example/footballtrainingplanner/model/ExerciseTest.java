package com.example.footballtrainingplanner.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertThrows;

class ExerciseTest {

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t\n"})
    void rejectsMissingNameOrDescription(String text) {
        assertThrows(IllegalArgumentException.class,
                () -> new Exercise(text, "Passing in pairs", ExerciseCategory.TECHNICAL,
                        10, IntensityLevel.MEDIUM));
        assertThrows(IllegalArgumentException.class,
                () -> new Exercise("Passing", text, ExerciseCategory.TECHNICAL,
                        10, IntensityLevel.MEDIUM));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void rejectsNonPositiveRecommendedDuration(int duration) {
        assertThrows(IllegalArgumentException.class,
                () -> new Exercise("Passing", "Passing in pairs", ExerciseCategory.TECHNICAL,
                        duration, IntensityLevel.MEDIUM));
    }

    @Test
    void requiresCategoryAndIntensity() {
        assertThrows(NullPointerException.class,
                () -> new Exercise("Passing", "Passing in pairs", null, 10, IntensityLevel.MEDIUM));
        assertThrows(NullPointerException.class,
                () -> new Exercise("Passing", "Passing in pairs", ExerciseCategory.TECHNICAL, 10, null));
    }
}
