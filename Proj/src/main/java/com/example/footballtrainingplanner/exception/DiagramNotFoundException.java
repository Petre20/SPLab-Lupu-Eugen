package com.example.footballtrainingplanner.exception;

public class DiagramNotFoundException extends RuntimeException {

    public DiagramNotFoundException() {
        super("Exercise diagram was not found");
    }
}
