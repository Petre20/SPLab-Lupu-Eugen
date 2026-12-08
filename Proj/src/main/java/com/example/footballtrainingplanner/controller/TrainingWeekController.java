package com.example.footballtrainingplanner.controller;

import java.net.URI;
import java.util.List;

import com.example.footballtrainingplanner.dto.TrainingWeekRequest;
import com.example.footballtrainingplanner.dto.TrainingWeekResponse;
import com.example.footballtrainingplanner.model.TrainingStatistics;
import com.example.footballtrainingplanner.service.TrainingManagementService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class TrainingWeekController {

    private final TrainingManagementService service;

    public TrainingWeekController(TrainingManagementService service) {
        this.service = service;
    }

    @GetMapping("/training-plans/{planId}/weeks")
    public List<TrainingWeekResponse> list(@PathVariable("planId") Long planId) {
        return service.listWeeks(planId);
    }

    @PostMapping("/training-plans/{planId}/weeks")
    public ResponseEntity<TrainingWeekResponse> create(
            @PathVariable("planId") Long planId, @Valid @RequestBody TrainingWeekRequest request) {
        TrainingWeekResponse response = service.createWeek(planId, request);
        return ResponseEntity.created(URI.create("/api/training-weeks/" + response.id())).body(response);
    }

    @GetMapping("/training-weeks/{id}")
    public TrainingWeekResponse get(@PathVariable("id") Long id) {
        return service.getWeek(id);
    }

    @GetMapping("/training-weeks/{id}/statistics")
    public TrainingStatistics getStatistics(@PathVariable("id") Long id) {
        return service.getWeekStatistics(id);
    }

    @PutMapping("/training-weeks/{id}")
    public TrainingWeekResponse update(@PathVariable("id") Long id, @Valid @RequestBody TrainingWeekRequest request) {
        return service.updateWeek(id, request);
    }

    @DeleteMapping("/training-weeks/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("id") Long id) {
        service.deleteWeek(id);
    }
}
