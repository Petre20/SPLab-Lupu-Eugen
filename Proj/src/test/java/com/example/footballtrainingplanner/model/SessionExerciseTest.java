package com.example.footballtrainingplanner.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SessionExerciseTest {

    @Test
    void reusesAnExerciseWithIndependentDurations() {
        Exercise exercise = passingExercise();
        SessionExercise firstSession = new SessionExercise(exercise, 8);
        SessionExercise secondSession = new SessionExercise(exercise, 15);

        firstSession.setDurationMinutes(12);

        assertSame(exercise, firstSession.getExercise());
        assertSame(exercise, secondSession.getExercise());
        assertEquals(12, firstSession.getDurationMinutes());
        assertEquals(15, secondSession.getDurationMinutes());
        assertEquals(10, exercise.getRecommendedDurationMinutes());
        assertEquals("Passing", firstSession.getName());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void rejectsNonPositiveDurationWithoutChangingTheExistingValue(int duration) {
        Exercise exercise = passingExercise();
        assertThrows(IllegalArgumentException.class, () -> new SessionExercise(exercise, duration));

        SessionExercise occurrence = new SessionExercise(exercise, 10);
        assertThrows(IllegalArgumentException.class, () -> occurrence.setDurationMinutes(duration));
        assertEquals(10, occurrence.getDurationMinutes());
    }

    @Test
    void requiresAnExercise() {
        assertThrows(NullPointerException.class, () -> new SessionExercise(null, 10));
    }

    @Test
    void updatingTheLibraryRecommendationDoesNotChangeSessionDurations() {
        Exercise exercise = passingExercise();
        SessionExercise firstSession = new SessionExercise(exercise, 8);
        SessionExercise secondSession = new SessionExercise(exercise, 15);

        exercise.updateDetails("Passing", "Passing in groups", ExerciseCategory.TECHNICAL,
                20, IntensityLevel.HIGH);

        assertEquals(20, exercise.getRecommendedDurationMinutes());
        assertEquals(8, firstSession.getDurationMinutes());
        assertEquals(15, secondSession.getDurationMinutes());
    }

    private Exercise passingExercise() {
        return new Exercise("Passing", "Passing in pairs", ExerciseCategory.TECHNICAL,
                10, IntensityLevel.MEDIUM);
    }
}
