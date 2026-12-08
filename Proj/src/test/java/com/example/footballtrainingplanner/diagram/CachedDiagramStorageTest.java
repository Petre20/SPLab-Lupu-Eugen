package com.example.footballtrainingplanner.diagram;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CachedDiagramStorageTest {

    @Test
    void repeatedReadsUseCacheAndCapacityEvictsTheLeastRecentlyUsedImage() {
        DiagramStorage files = mock(DiagramStorage.class);
        var cache = new CachedDiagramStorage(files, 2);
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        UUID third = UUID.randomUUID();
        var image = new DiagramImage("image/png", new byte[]{1});
        when(files.read(first)).thenReturn(image);
        when(files.read(second)).thenReturn(image);
        when(files.read(third)).thenReturn(image);

        cache.read(first);
        cache.read(second);
        assertSame(image, cache.read(first));
        cache.read(third);
        verify(files).read(first);

        cache.read(second);
        verify(files, times(2)).read(second);
    }

    @Test
    void deletingAnImageInvalidatesItsCachedCopy() {
        DiagramStorage files = mock(DiagramStorage.class);
        var cache = new CachedDiagramStorage(files, 2);
        UUID key = UUID.randomUUID();
        var original = new DiagramImage("image/png", new byte[]{1});
        var updated = new DiagramImage("image/png", new byte[]{2});
        when(files.read(key)).thenReturn(original, updated);

        assertSame(original, cache.read(key));
        cache.delete(key);

        verify(files).delete(key);
        assertSame(updated, cache.read(key));
    }
}
