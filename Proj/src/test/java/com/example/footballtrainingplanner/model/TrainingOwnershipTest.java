package com.example.footballtrainingplanner.model;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TrainingOwnershipTest {

    @Test
    void weeksAndSessionsCannotBelongToTwoParents() {
        TrainingPlan first = new TrainingPlan("First plan");
        TrainingPlan second = new TrainingPlan("Second plan");
        TrainingWeek week = new TrainingWeek(1);
        first.addWeek(week);
        assertThrows(IllegalArgumentException.class, () -> second.addWeek(week));
        assertTrue(second.getWeeks().isEmpty());

        TrainingSession session = new TrainingSession("Passing", LocalDateTime.of(2026, 12, 15, 18, 0), "Accuracy");
        week.addSession(session);
        TrainingWeek anotherWeek = new TrainingWeek(2);
        assertThrows(IllegalArgumentException.class, () -> anotherWeek.addSession(session));
        assertTrue(anotherWeek.getSessions().isEmpty());
    }

    @Test
    void componentsCannotBeSharedBetweenBlocksOrSessions() {
        TrainingSession first = new TrainingSession("First", LocalDateTime.of(2026, 12, 15, 18, 0), "Accuracy");
        TrainingSession second = new TrainingSession("Second", LocalDateTime.of(2026, 12, 16, 18, 0), "Accuracy");
        TrainingBlock root = new TrainingBlock("Root");
        first.addBlock(root);
        assertThrows(IllegalArgumentException.class, () -> second.addBlock(root));
        assertThrows(IllegalArgumentException.class, () -> new TrainingBlock("Other").addComponent(root));

        Exercise exercise = new Exercise("Passing", "Pairs", ExerciseCategory.TECHNICAL, 10, IntensityLevel.LOW);
        SessionExercise occurrence = new SessionExercise(exercise, 7);
        root.addComponent(occurrence);
        TrainingBlock other = new TrainingBlock("Other");
        assertThrows(IllegalArgumentException.class, () -> other.addComponent(occurrence));
        assertEquals(7, first.getDurationMinutes());
        assertEquals(0, second.getDurationMinutes());
        assertTrue(other.getComponents().isEmpty());
    }

    @Test
    void weekNumbersAreUniqueWithinAPlanAndWeeksAreSorted() {
        TrainingPlan plan = new TrainingPlan("Preseason");
        TrainingWeek second = new TrainingWeek(2);
        TrainingWeek first = new TrainingWeek(1);
        plan.addWeek(second);
        plan.addWeek(first);

        assertSame(first, plan.getWeeks().get(0));
        assertThrows(IllegalArgumentException.class, () -> plan.addWeek(new TrainingWeek(1)));
        assertThrows(IllegalArgumentException.class, () -> second.updateWeekNumber(1));
        assertEquals(2, second.getWeekNumber());
        first.updateWeekNumber(1);
        assertEquals(1, first.getWeekNumber());
    }

    @Test
    void invalidEditsDoNotPartiallyChangeExistingObjects() {
        LocalDateTime date = LocalDateTime.of(2026, 12, 15, 18, 0);
        TrainingSession session = new TrainingSession("Passing", date, "Accuracy");
        assertThrows(NullPointerException.class, () -> session.updateDetails("Changed", null, "New objective"));
        assertEquals("Passing", session.getName());
        assertEquals(date, session.getScheduledAt());
        assertEquals("Accuracy", session.getObjective());
        assertThrows(IllegalArgumentException.class, () -> new TrainingPlan("x".repeat(256)));
        assertThrows(IllegalArgumentException.class, () -> new TrainingBlock("x".repeat(256)));
        assertThrows(IllegalArgumentException.class, () -> session.updateDetails("x".repeat(256), date, "Accuracy"));
    }
}
