package com.example.footballtrainingplanner.diagram;

import java.util.UUID;

public interface DiagramStorage {

    UUID save(DiagramImage image);

    DiagramImage read(UUID key);

    void delete(UUID key);
}
