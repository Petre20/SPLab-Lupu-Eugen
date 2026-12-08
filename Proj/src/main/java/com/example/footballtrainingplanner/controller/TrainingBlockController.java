package com.example.footballtrainingplanner.controller;

import java.net.URI;
import java.util.List;

import com.example.footballtrainingplanner.dto.TrainingBlockRequest;
import com.example.footballtrainingplanner.dto.TrainingComponentResponse;
import com.example.footballtrainingplanner.service.TrainingManagementService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class TrainingBlockController {

    private final TrainingManagementService service;

    public TrainingBlockController(TrainingManagementService service) {
        this.service = service;
    }

    @GetMapping("/training-sessions/{sessionId}/blocks")
    public List<TrainingComponentResponse> list(@PathVariable("sessionId") Long sessionId) {
        return service.listBlocks(sessionId);
    }

    @PostMapping("/training-sessions/{sessionId}/blocks")
    public ResponseEntity<TrainingComponentResponse> create(
            @PathVariable("sessionId") Long sessionId, @Valid @RequestBody TrainingBlockRequest request) {
        TrainingComponentResponse response = service.createBlock(sessionId, request);
        return ResponseEntity.created(URI.create("/api/training-blocks/" + response.id())).body(response);
    }

    @GetMapping("/training-blocks/{id}")
    public TrainingComponentResponse get(@PathVariable("id") Long id) {
        return service.getBlock(id);
    }

    @PutMapping("/training-blocks/{id}")
    public TrainingComponentResponse update(@PathVariable("id") Long id, @Valid @RequestBody TrainingBlockRequest request) {
        return service.updateBlock(id, request);
    }

    @DeleteMapping("/training-blocks/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("id") Long id) {
        service.deleteBlock(id);
    }

    @PostMapping("/training-blocks/{blockId}/blocks")
    public ResponseEntity<TrainingComponentResponse> createSubBlock(
            @PathVariable("blockId") Long blockId, @Valid @RequestBody TrainingBlockRequest request) {
        TrainingComponentResponse response = service.createSubBlock(blockId, request);
        return ResponseEntity.created(URI.create("/api/training-blocks/" + response.id())).body(response);
    }
}
