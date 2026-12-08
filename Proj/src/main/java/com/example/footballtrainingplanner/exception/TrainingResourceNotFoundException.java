package com.example.footballtrainingplanner.exception;

public class TrainingResourceNotFoundException extends RuntimeException {

    public TrainingResourceNotFoundException(String resource, Long id) {
        super(resource + " with id " + id + " was not found");
    }
}
