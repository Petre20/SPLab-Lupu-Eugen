package com.example.footballtrainingplanner.diagram;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

import com.example.footballtrainingplanner.exception.DiagramNotFoundException;

public class FileDiagramStorage implements DiagramStorage {

    private final Path directory;

    public FileDiagramStorage(Path directory) {
        this.directory = directory;
    }

    @Override
    public UUID save(DiagramImage image) {
        UUID key = UUID.randomUUID();
        try {
            Files.createDirectories(directory);
            Files.write(path(key), image.bytes(), StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
            return key;
        } catch (IOException exception) {
            // CREATE_NEW ensures a collision does not replace an existing diagram.
            if (!(exception instanceof java.nio.file.FileAlreadyExistsException)) {
                try {
                    Files.deleteIfExists(path(key));
                } catch (IOException cleanupFailure) {
                    exception.addSuppressed(cleanupFailure);
                }
            }
            throw new UncheckedIOException("Could not save diagram", exception);
        }
    }

    @Override
    public DiagramImage read(UUID key) {
        try (var stream = Files.newInputStream(path(key))) {
            return DiagramImage.validate(stream.readNBytes(DiagramImage.MAX_BYTES + 1));
        } catch (NoSuchFileException exception) {
            throw new DiagramNotFoundException();
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not read diagram", exception);
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException("Stored diagram is invalid", exception);
        }
    }

    @Override
    public void delete(UUID key) {
        try {
            Files.deleteIfExists(path(key));
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not delete diagram", exception);
        }
    }

    private Path path(UUID key) {
        return directory.resolve(key.toString());
    }
}
