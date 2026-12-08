package com.example.footballtrainingplanner.service;

import java.io.UncheckedIOException;
import java.util.UUID;

import com.example.footballtrainingplanner.diagram.DiagramImage;
import com.example.footballtrainingplanner.diagram.DiagramStorage;
import com.example.footballtrainingplanner.exception.DiagramNotFoundException;
import com.example.footballtrainingplanner.exception.ExerciseNotFoundException;
import com.example.footballtrainingplanner.repository.ExerciseRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class ExerciseDiagramService {

    private static final Logger LOG = LoggerFactory.getLogger(ExerciseDiagramService.class);

    private final ExerciseRepository exercises;
    private final DiagramStorage storage;

    public ExerciseDiagramService(ExerciseRepository exercises, DiagramStorage storage) {
        this.exercises = exercises;
        this.storage = storage;
    }

    @Transactional
    public DiagramImage read(Long id) {
        var exercise = exercises.findForRead(id).orElseThrow(() -> new ExerciseNotFoundException(id));
        if (exercise.getDiagramKey() == null) {
            throw new DiagramNotFoundException();
        }
        return storage.read(exercise.getDiagramKey());
    }

    @Transactional
    public void replace(Long id, byte[] bytes) {
        DiagramImage image = DiagramImage.validate(bytes);
        var exercise = exercises.findForUpdate(id).orElseThrow(() -> new ExerciseNotFoundException(id));
        UUID previous = exercise.getDiagramKey();
        UUID replacement = storage.save(image);
        cleanUpAfterTransaction(previous, replacement);
        exercise.setDiagramKey(replacement);
    }

    @Transactional
    public void delete(Long id) {
        var exercise = exercises.findForUpdate(id).orElseThrow(() -> new ExerciseNotFoundException(id));
        UUID previous = exercise.getDiagramKey();
        if (previous == null) {
            throw new DiagramNotFoundException();
        }
        cleanUpAfterTransaction(previous, null);
        exercise.setDiagramKey(null);
    }

    void deleteAfterCommit(UUID key) {
        if (key != null) {
            cleanUpAfterTransaction(key, null);
        }
    }

    private void cleanUpAfterTransaction(UUID previous, UUID replacement) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_COMMITTED) {
                    removeFile(previous);
                } else if (status == STATUS_ROLLED_BACK) {
                    removeFile(replacement);
                }
            }
        });
    }

    private void removeFile(UUID key) {
        if (key != null) {
            try {
                storage.delete(key);
            } catch (UncheckedIOException exception) {
                LOG.warn("Could not clean up exercise diagram {}", key, exception);
            }
        }
    }
}
