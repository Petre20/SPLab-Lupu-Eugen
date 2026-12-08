package com.example.footballtrainingplanner.diagram;

import java.io.ByteArrayInputStream;
import java.io.IOException;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;

public record DiagramImage(String contentType, byte[] bytes) {

    public static final int MAX_BYTES = 1024 * 1024;
    private static final long MAX_PIXELS = 4_000_000;

    public DiagramImage {
        bytes = bytes.clone();
    }

    @Override
    public byte[] bytes() {
        return bytes.clone();
    }

    public static DiagramImage validate(byte[] bytes) {
        if (bytes.length == 0 || bytes.length > MAX_BYTES) {
            throw new IllegalArgumentException("Diagram size must be between 1 byte and 1 MiB");
        }
        try (var input = new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))) {
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                throw new IllegalArgumentException("Diagram must be a PNG or JPEG image");
            }
            var reader = readers.next();
            try {
                String type = switch (reader.getFormatName()) {
                    case "png", "PNG" -> "image/png";
                    case "jpeg", "JPEG" -> "image/jpeg";
                    default -> throw new IllegalArgumentException("Diagram must be a PNG or JPEG image");
                };
                reader.setInput(input);
                if ((long) reader.getWidth(0) * reader.getHeight(0) > MAX_PIXELS) {
                    throw new IllegalArgumentException("Diagram must contain at most 4 million pixels");
                }
                reader.read(0);
                return new DiagramImage(type, bytes);
            } finally {
                reader.dispose();
            }
        } catch (IOException exception) {
            throw new IllegalArgumentException("Diagram contains invalid image data", exception);
        }
    }
}
