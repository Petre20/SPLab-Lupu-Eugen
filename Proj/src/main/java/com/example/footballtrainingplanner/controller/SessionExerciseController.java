package com.example.footballtrainingplanner.controller;

import java.net.URI;

import com.example.footballtrainingplanner.dto.SessionExerciseRequest;
import com.example.footballtrainingplanner.dto.TrainingComponentResponse;
import com.example.footballtrainingplanner.service.TrainingManagementService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class SessionExerciseController {

    private final TrainingManagementService service;

    public SessionExerciseController(TrainingManagementService service) {
        this.service = service;
    }

    @PostMapping("/training-blocks/{blockId}/exercises")
    public ResponseEntity<TrainingComponentResponse> create(
            @PathVariable("blockId") Long blockId, @Valid @RequestBody SessionExerciseRequest request) {
        TrainingComponentResponse response = service.createSessionExercise(blockId, request);
        return ResponseEntity.created(URI.create("/api/session-exercises/" + response.id())).body(response);
    }

    @GetMapping("/session-exercises/{id}")
    public TrainingComponentResponse get(@PathVariable("id") Long id) {
        return service.getSessionExercise(id);
    }

    @PutMapping("/session-exercises/{id}")
    public TrainingComponentResponse update(@PathVariable("id") Long id, @Valid @RequestBody SessionExerciseRequest request) {
        return service.updateSessionExercise(id, request);
    }

    @DeleteMapping("/session-exercises/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("id") Long id) {
        service.deleteSessionExercise(id);
    }
}
