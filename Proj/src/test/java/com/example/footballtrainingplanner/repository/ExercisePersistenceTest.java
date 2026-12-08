package com.example.footballtrainingplanner.repository;

import com.example.footballtrainingplanner.dto.ExerciseRequest;
import com.example.footballtrainingplanner.model.Exercise;
import com.example.footballtrainingplanner.model.ExerciseCategory;
import com.example.footballtrainingplanner.model.IntensityLevel;
import com.example.footballtrainingplanner.service.ExerciseService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ExercisePersistenceTest {

    @Autowired
    private ExerciseRepository repository;

    @Autowired
    private ExerciseService service;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void roundTripsGeneratedIdLongDescriptionAndEnumsStoredAsText() {
        String description = "Passing in pairs. ".repeat(50);
        Exercise exercise = repository.saveAndFlush(new Exercise("Passing", description,
                ExerciseCategory.TECHNICAL, 10, IntensityLevel.MEDIUM));
        Long id = exercise.getId();
        assertNotNull(id);
        entityManager.clear();

        Exercise reloaded = repository.findById(id).orElseThrow();
        assertEquals("Passing", reloaded.getName());
        assertEquals(description, reloaded.getDescription());
        assertEquals(ExerciseCategory.TECHNICAL, reloaded.getCategory());
        assertEquals(10, reloaded.getRecommendedDurationMinutes());
        assertEquals(IntensityLevel.MEDIUM, reloaded.getIntensity());
        assertEquals("TECHNICAL", jdbc.queryForObject(
                "SELECT category FROM exercises WHERE id = ?", String.class, id));
        assertEquals("MEDIUM", jdbc.queryForObject(
                "SELECT intensity FROM exercises WHERE id = ?", String.class, id));
    }

    @Test
    void updatesAnExistingRowInsteadOfCreatingAnotherExercise() {
        Exercise original = service.create(new ExerciseRequest("Passing", "Passing in pairs",
                ExerciseCategory.TECHNICAL, 10, IntensityLevel.MEDIUM));
        Long id = original.getId();
        entityManager.flush();
        entityManager.clear();

        service.update(id, new ExerciseRequest("Recovery", "Stretching",
                ExerciseCategory.RECOVERY, 5, IntensityLevel.LOW));
        entityManager.flush();
        entityManager.clear();

        Exercise reloaded = repository.findById(id).orElseThrow();
        assertEquals(id, reloaded.getId());
        assertEquals("Recovery", reloaded.getName());
        assertEquals("Stretching", reloaded.getDescription());
        assertEquals(ExerciseCategory.RECOVERY, reloaded.getCategory());
        assertEquals(5, reloaded.getRecommendedDurationMinutes());
        assertEquals(IntensityLevel.LOW, reloaded.getIntensity());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void sqlSchemaRejectsNonPositiveDurationsEvenWhenBypassingTheDomain(int duration) {
        assertThrows(DataIntegrityViolationException.class,
                () -> jdbc.update("""
                        INSERT INTO exercises (name, description, category, recommended_duration_minutes, intensity)
                        VALUES (?, ?, ?, ?, ?)
                        """, "Passing", "Passing in pairs", "TECHNICAL", duration, "MEDIUM"));
    }
}
