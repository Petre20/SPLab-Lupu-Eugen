package com.example.footballtrainingplanner.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrainingBlockTest {

    @Test
    void emptyBlockHasZeroDuration() {
        assertEquals(0, new TrainingBlock("Warm-up").getDurationMinutes());
    }

    @Test
    void calculatesDurationAcrossMultipleLevelsAndReflectsChanges() {
        SessionExercise passing = sessionExercise(10);
        TrainingBlock drills = new TrainingBlock("Drills");
        drills.addComponent(passing);

        TrainingBlock technical = new TrainingBlock("Technical work");
        technical.addComponent(drills);
        technical.addComponent(sessionExercise(5));

        TrainingBlock main = new TrainingBlock("Main block");
        main.addComponent(technical);
        main.addComponent(sessionExercise(8));

        TrainingComponent component = main;
        assertEquals(23, component.getDurationMinutes());

        passing.setDurationMinutes(12);
        assertEquals(25, component.getDurationMinutes());

        assertTrue(technical.removeComponent(drills));
        assertEquals(13, component.getDurationMinutes());
        assertFalse(technical.removeComponent(drills));
        assertEquals(13, component.getDurationMinutes());
    }

    @Test
    void rejectsItselfAsAChild() {
        TrainingBlock block = new TrainingBlock("Warm-up");

        assertThrows(IllegalArgumentException.class, () -> block.addComponent(block));
        assertTrue(block.getComponents().isEmpty());
    }

    @Test
    void rejectsACycleThroughNestedBlocks() {
        TrainingBlock parent = new TrainingBlock("Parent");
        TrainingBlock child = new TrainingBlock("Child");
        TrainingBlock grandchild = new TrainingBlock("Grandchild");
        parent.addComponent(child);
        child.addComponent(grandchild);
        grandchild.addComponent(sessionExercise(5));

        assertThrows(IllegalArgumentException.class, () -> grandchild.addComponent(parent));
        assertEquals(5, parent.getDurationMinutes());
        assertEquals(1, grandchild.getComponents().size());
    }

    @Test
    void preventsBypassingCycleChecksThroughTheComponentsList() {
        TrainingBlock block = new TrainingBlock("Warm-up");
        block.addComponent(sessionExercise(5));

        assertThrows(UnsupportedOperationException.class, () -> block.getComponents().add(block));
        assertThrows(UnsupportedOperationException.class, () -> block.getComponents().clear());
        assertEquals(5, block.getDurationMinutes());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t\n"})
    void rejectsMissingName(String name) {
        assertThrows(IllegalArgumentException.class, () -> new TrainingBlock(name));
    }

    @Test
    void rejectsNullComponents() {
        TrainingBlock block = new TrainingBlock("Warm-up");

        assertThrows(NullPointerException.class, () -> block.addComponent(null));
        assertEquals(0, block.getDurationMinutes());
    }

    private SessionExercise sessionExercise(int duration) {
        Exercise exercise = new Exercise("Passing", "Passing in pairs", ExerciseCategory.TECHNICAL,
                10, IntensityLevel.MEDIUM);
        return new SessionExercise(exercise, duration);
    }
}
