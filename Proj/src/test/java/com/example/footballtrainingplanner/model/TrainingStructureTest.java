package com.example.footballtrainingplanner.model;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TrainingStructureTest {

    private static final LocalDateTime SCHEDULED_AT = LocalDateTime.of(2026, 12, 15, 18, 0);

    @Test
    void organizesScheduledSessionsInWeeksAndPlansAndCalculatesSessionDuration() {
        Exercise exercise = new Exercise("Passing", "Passing in pairs", ExerciseCategory.TECHNICAL,
                10, IntensityLevel.MEDIUM);
        SessionExercise passing = new SessionExercise(exercise, 15);

        TrainingBlock drills = new TrainingBlock("Technical drills");
        drills.addComponent(passing);
        TrainingBlock main = new TrainingBlock("Main work");
        main.addComponent(drills);
        TrainingBlock warmUp = new TrainingBlock("Warm-up");
        warmUp.addComponent(new SessionExercise(exercise, 5));

        TrainingSession session = new TrainingSession("Passing session", SCHEDULED_AT,
                "Improve passing accuracy");
        assertEquals(0, session.getDurationMinutes());
        session.addBlock(warmUp);
        session.addBlock(main);

        TrainingWeek week = new TrainingWeek(1);
        week.addSession(session);
        TrainingPlan plan = new TrainingPlan("Preseason");
        plan.addWeek(week);

        TrainingSession plannedSession = plan.getWeeks().get(0).getSessions().get(0);
        assertSame(session, plannedSession);
        assertEquals(SCHEDULED_AT, plannedSession.getScheduledAt());
        assertEquals("Improve passing accuracy", plannedSession.getObjective());
        assertEquals(List.of(warmUp, main), plannedSession.getBlocks());
        assertEquals(20, plannedSession.getDurationMinutes());

        passing.setDurationMinutes(18);
        assertEquals(23, plannedSession.getDurationMinutes());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t\n"})
    void rejectsMissingPlanNameSessionNameOrObjective(String text) {
        assertThrows(IllegalArgumentException.class, () -> new TrainingPlan(text));
        assertThrows(IllegalArgumentException.class,
                () -> new TrainingSession(text, SCHEDULED_AT, "Improve passing"));
        assertThrows(IllegalArgumentException.class,
                () -> new TrainingSession("Passing session", SCHEDULED_AT, text));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void rejectsNonPositiveWeekNumber(int weekNumber) {
        assertThrows(IllegalArgumentException.class, () -> new TrainingWeek(weekNumber));
    }

    @Test
    void rejectsMissingScheduleOrNullHierarchyElements() {
        assertThrows(NullPointerException.class,
                () -> new TrainingSession("Passing session", null, "Improve passing"));

        TrainingPlan plan = new TrainingPlan("Preseason");
        TrainingWeek week = new TrainingWeek(1);
        TrainingSession session = new TrainingSession("Passing session", SCHEDULED_AT, "Improve passing");

        assertThrows(NullPointerException.class, () -> plan.addWeek(null));
        assertThrows(NullPointerException.class, () -> week.addSession(null));
        assertThrows(NullPointerException.class, () -> session.addBlock(null));
    }

    @Test
    void hierarchyCollectionsCannotBeModifiedOutsideTheirOwners() {
        TrainingPlan plan = new TrainingPlan("Preseason");
        TrainingWeek week = new TrainingWeek(1);
        TrainingSession session = new TrainingSession("Passing session", SCHEDULED_AT, "Improve passing");
        session.addBlock(new TrainingBlock("Warm-up"));
        week.addSession(session);
        plan.addWeek(week);

        assertThrows(UnsupportedOperationException.class, () -> plan.getWeeks().clear());
        assertThrows(UnsupportedOperationException.class, () -> week.getSessions().clear());
        assertThrows(UnsupportedOperationException.class, () -> session.getBlocks().clear());
    }
}
