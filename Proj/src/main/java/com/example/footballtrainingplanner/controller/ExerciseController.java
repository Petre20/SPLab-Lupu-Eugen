package com.example.footballtrainingplanner.controller;

import java.io.IOException;
import java.net.URI;
import java.util.List;

import com.example.footballtrainingplanner.dto.ExerciseImportResult;
import com.example.footballtrainingplanner.dto.ExerciseRequest;
import com.example.footballtrainingplanner.dto.ExerciseResponse;
import com.example.footballtrainingplanner.model.Exercise;
import com.example.footballtrainingplanner.service.ExerciseImportService;
import com.example.footballtrainingplanner.service.ExerciseService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/exercises")
public class ExerciseController {

    private final ExerciseService service;

    private final ExerciseImportService importService;

    public ExerciseController(ExerciseService service, ExerciseImportService importService) {
        this.service = service;
        this.importService = importService;
    }

    @PostMapping
    public ResponseEntity<ExerciseResponse> create(@Valid @RequestBody ExerciseRequest request) {
        Exercise exercise = service.create(request);
        return ResponseEntity.created(URI.create("/api/exercises/" + exercise.getId()))
                .body(ExerciseResponse.from(exercise));
    }

    @PostMapping(path = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ExerciseImportResult importCsv(@RequestParam("file") MultipartFile file) {
        try (var csv = file.getInputStream()) {
            return importService.importCsv(csv);
        } catch (IOException exception) {
            throw new IllegalArgumentException("Could not read the uploaded file", exception);
        }
    }

    @GetMapping
    public List<ExerciseResponse> findAll() {
        return service.findAll().stream().map(ExerciseResponse::from).toList();
    }

    @GetMapping("/{id}")
    public ExerciseResponse findById(@PathVariable("id") Long id) {
        return ExerciseResponse.from(service.findById(id));
    }

    @PutMapping("/{id}")
    public ExerciseResponse update(@PathVariable("id") Long id, @Valid @RequestBody ExerciseRequest request) {
        return ExerciseResponse.from(service.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("id") Long id) {
        service.delete(id);
    }
}
