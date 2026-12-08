package com.example.footballtrainingplanner.repository;

import java.time.LocalDateTime;
import java.util.List;

import com.example.footballtrainingplanner.model.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:trainingpersistence;MODE=PostgreSQL;DB_CLOSE_DELAY=-1")
@ActiveProfiles("test")
@Transactional
class TrainingPersistenceTest {

    @Autowired private TrainingPlanRepository plans;
    @Autowired private TrainingSessionRepository sessions;
    @Autowired private TrainingBlockRepository blocks;
    @Autowired private SessionExerciseRepository occurrences;
    @Autowired private ExerciseRepository exercises;
    @Autowired private EntityManager entityManager;
    @Autowired private JdbcTemplate jdbc;

    @Test
    void reloadsTheFullCompositeWithOrderSchedulingAndIndependentDurations() {
        Tree tree = tree();
        Long planId = tree.plan().getId();
        Long sessionId = tree.session().getId();
        List<Long> order = tree.main().getComponents().stream().map(TrainingComponent::getId).toList();
        entityManager.clear();

        TrainingPlan loaded = plans.findById(planId).orElseThrow();
        assertEquals(List.of(1, 2), loaded.getWeeks().stream().map(TrainingWeek::getWeekNumber).toList());
        TrainingSession session = loaded.getWeeks().get(0).getSessions().get(0);
        assertEquals(sessionId, session.getId());
        assertEquals(LocalDateTime.of(2026, 12, 15, 18, 0), session.getScheduledAt());
        assertEquals("Accuracy", session.getObjective());
        assertEquals(List.of("Warm-up", "Main"), session.getBlocks().stream().map(TrainingBlock::getName).toList());
        TrainingBlock main = session.getBlocks().get(1);
        assertEquals(order, main.getComponents().stream().map(TrainingComponent::getId).toList());
        assertInstanceOf(SessionExercise.class, main.getComponents().get(0));
        TrainingBlock nested = assertInstanceOf(TrainingBlock.class, main.getComponents().get(1));
        SessionExercise occurrence = assertInstanceOf(SessionExercise.class, nested.getComponents().get(0));
        assertEquals(24, session.getDurationMinutes());

        occurrence.setDurationMinutes(19);
        entityManager.flush();
        entityManager.clear();
        assertEquals(31, sessions.findById(sessionId).orElseThrow().getDurationMinutes());
        assertEquals(10, exercises.findById(tree.exercise().getId()).orElseThrow().getRecommendedDurationMinutes());
    }

    @Test
    void removingASubtreeDeletesItsOccurrencesAndKeepsSiblingOrder() {
        Tree tree = tree();
        Long nestedId = tree.nested().getId();
        tree.main().removeComponent(tree.nested());
        entityManager.flush();
        entityManager.clear();

        assertFalse(blocks.existsById(nestedId));
        TrainingBlock loaded = blocks.findById(tree.main().getId()).orElseThrow();
        assertEquals(12, loaded.getDurationMinutes());
        assertEquals(List.of(7, 5), loaded.getComponents().stream().map(TrainingComponent::getDurationMinutes).toList());
        assertEquals(List.of(0, 1), jdbc.queryForList(
                "SELECT position FROM training_components WHERE parent_block_id = ? ORDER BY position",
                Integer.class, loaded.getId()));
        assertEquals(1, exercises.count());
    }

    @Test
    void deletingAPlanCascadesThroughItsTreeAndPreservesLibraryExercises() {
        Tree tree = tree();
        plans.delete(tree.plan());
        entityManager.flush();
        entityManager.clear();

        assertEquals(0, plans.count());
        assertEquals(0, sessions.count());
        assertEquals(0, blocks.count());
        assertEquals(0, occurrences.count());
        assertEquals(1, exercises.count());
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM training_weeks", Integer.class));
    }

    @Test
    void databasePreventsDeletingAnExerciseThatIsStillReferenced() {
        Tree tree = tree();
        assertThrows(DataIntegrityViolationException.class,
                () -> jdbc.update("DELETE FROM exercises WHERE id = ?", tree.exercise().getId()));
    }

    private Tree tree() {
        Exercise exercise = exercises.saveAndFlush(new Exercise("Passing", "Pairs",
                ExerciseCategory.TECHNICAL, 10, IntensityLevel.MEDIUM));
        TrainingPlan plan = new TrainingPlan("Preseason");
        TrainingWeek week = new TrainingWeek(1);
        plan.addWeek(new TrainingWeek(2));
        plan.addWeek(week);
        TrainingSession session = new TrainingSession("Passing", LocalDateTime.of(2026, 12, 15, 18, 0), "Accuracy");
        week.addSession(session);
        week.addSession(new TrainingSession("Recovery", LocalDateTime.of(2026, 12, 16, 18, 0), "Recover"));
        TrainingBlock main = new TrainingBlock("Main");
        TrainingBlock nested = new TrainingBlock("Nested");
        session.addBlock(new TrainingBlock("Warm-up"));
        session.addBlock(main);
        main.addComponent(new SessionExercise(exercise, 7));
        main.addComponent(nested);
        main.addComponent(new SessionExercise(exercise, 5));
        nested.addComponent(new SessionExercise(exercise, 12));
        plans.saveAndFlush(plan);
        return new Tree(plan, session, main, nested, exercise);
    }

    private record Tree(TrainingPlan plan, TrainingSession session, TrainingBlock main,
                        TrainingBlock nested, Exercise exercise) {
    }
}
