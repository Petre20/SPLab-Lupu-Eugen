package com.example.footballtrainingplanner.controller;

import java.net.URI;
import java.util.List;

import com.example.footballtrainingplanner.dto.TrainingSessionRequest;
import com.example.footballtrainingplanner.dto.TrainingSessionResponse;
import com.example.footballtrainingplanner.model.TrainingStatistics;
import com.example.footballtrainingplanner.service.TrainingManagementService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class TrainingSessionController {

    private final TrainingManagementService service;

    public TrainingSessionController(TrainingManagementService service) {
        this.service = service;
    }

    @GetMapping("/training-weeks/{weekId}/sessions")
    public List<TrainingSessionResponse> list(@PathVariable("weekId") Long weekId) {
        return service.listSessions(weekId);
    }

    @PostMapping("/training-weeks/{weekId}/sessions")
    public ResponseEntity<TrainingSessionResponse> create(
            @PathVariable("weekId") Long weekId, @Valid @RequestBody TrainingSessionRequest request) {
        TrainingSessionResponse response = service.createSession(weekId, request);
        return ResponseEntity.created(URI.create("/api/training-sessions/" + response.id())).body(response);
    }

    @GetMapping("/training-sessions/{id}")
    public TrainingSessionResponse get(@PathVariable("id") Long id) {
        return service.getSession(id);
    }

    @GetMapping("/training-sessions/{id}/statistics")
    public TrainingStatistics getStatistics(@PathVariable("id") Long id) {
        return service.getSessionStatistics(id);
    }

    @PutMapping("/training-sessions/{id}")
    public TrainingSessionResponse update(@PathVariable("id") Long id, @Valid @RequestBody TrainingSessionRequest request) {
        return service.updateSession(id, request);
    }

    @PostMapping("/training-sessions/{id}/publish")
    public TrainingSessionResponse publish(@PathVariable("id") Long id) {
        return service.publishSession(id);
    }

    @DeleteMapping("/training-sessions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("id") Long id) {
        service.deleteSession(id);
    }
}
