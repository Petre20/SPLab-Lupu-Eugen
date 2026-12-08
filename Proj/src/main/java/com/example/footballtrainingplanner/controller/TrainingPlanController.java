package com.example.footballtrainingplanner.controller;

import java.net.URI;
import java.util.List;

import com.example.footballtrainingplanner.dto.TrainingPlanRequest;
import com.example.footballtrainingplanner.dto.TrainingPlanResponse;
import com.example.footballtrainingplanner.model.TrainingStatistics;
import com.example.footballtrainingplanner.service.TrainingManagementService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class TrainingPlanController {

    private final TrainingManagementService service;

    public TrainingPlanController(TrainingManagementService service) {
        this.service = service;
    }

    @GetMapping("/training-plans")
    public List<TrainingPlanResponse> list() {
        return service.listPlans();
    }

    @PostMapping("/training-plans")
    public ResponseEntity<TrainingPlanResponse> create(
            @Valid @RequestBody TrainingPlanRequest request) {
        TrainingPlanResponse response = service.createPlan(request);
        return ResponseEntity.created(URI.create("/api/training-plans/" + response.id())).body(response);
    }

    @GetMapping("/training-plans/{id}")
    public TrainingPlanResponse get(@PathVariable("id") Long id) {
        return service.getPlan(id);
    }

    @GetMapping("/training-plans/{id}/statistics")
    public TrainingStatistics getStatistics(@PathVariable("id") Long id) {
        return service.getPlanStatistics(id);
    }

    @PutMapping("/training-plans/{id}")
    public TrainingPlanResponse update(@PathVariable("id") Long id, @Valid @RequestBody TrainingPlanRequest request) {
        return service.updatePlan(id, request);
    }

    @DeleteMapping("/training-plans/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("id") Long id) {
        service.deletePlan(id);
    }
}
