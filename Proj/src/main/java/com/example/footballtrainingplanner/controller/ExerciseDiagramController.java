package com.example.footballtrainingplanner.controller;

import java.io.IOException;

import com.example.footballtrainingplanner.diagram.DiagramImage;
import com.example.footballtrainingplanner.service.ExerciseDiagramService;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/exercises/{id}/diagram")
public class ExerciseDiagramController {

    private final ExerciseDiagramService diagrams;

    public ExerciseDiagramController(ExerciseDiagramService diagrams) {
        this.diagrams = diagrams;
    }

    @PutMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void replace(@PathVariable("id") Long id, @RequestParam("file") MultipartFile file) {
        try (var stream = file.getInputStream()) {
            diagrams.replace(id, stream.readNBytes(DiagramImage.MAX_BYTES + 1));
        } catch (IOException exception) {
            throw new IllegalArgumentException("Could not read the uploaded diagram", exception);
        }
    }

    @GetMapping
    public ResponseEntity<byte[]> get(@PathVariable("id") Long id) {
        DiagramImage diagram = diagrams.read(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(diagram.contentType()))
                .cacheControl(CacheControl.noStore())
                .header("X-Content-Type-Options", "nosniff")
                .body(diagram.bytes());
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("id") Long id) {
        diagrams.delete(id);
    }
}
