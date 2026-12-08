package com.example.footballtrainingplanner.diagram;

import java.nio.file.Path;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DiagramConfiguration {

    @Bean
    DiagramStorage diagramStorage(@Value("${app.diagrams.directory}") String directory) {
        return new CachedDiagramStorage(new FileDiagramStorage(Path.of(directory)), 16);
    }
}
