package com.example.footballtrainingplanner.diagram;

import java.util.LinkedHashMap;
import java.util.UUID;

/** Proxy that caches the most recently read images and invalidates deleted entries. */
public class CachedDiagramStorage implements DiagramStorage {

    private final DiagramStorage storage;
    private final int capacity;
    private final LinkedHashMap<UUID, DiagramImage> cache = new LinkedHashMap<>(16, 0.75f, true);

    public CachedDiagramStorage(DiagramStorage storage, int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("Cache capacity must be positive");
        }
        this.storage = storage;
        this.capacity = capacity;
    }

    @Override
    public UUID save(DiagramImage image) {
        return storage.save(image);
    }

    @Override
    public synchronized DiagramImage read(UUID key) {
        DiagramImage image = cache.get(key);
        if (image == null) {
            image = storage.read(key);
            cache.put(key, image);
            if (cache.size() > capacity) {
                cache.remove(cache.keySet().iterator().next());
            }
        }
        return image;
    }

    @Override
    public synchronized void delete(UUID key) {
        cache.remove(key);
        storage.delete(key);
    }
}
