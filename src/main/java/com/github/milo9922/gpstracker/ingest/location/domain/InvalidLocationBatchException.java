package com.github.milo9922.gpstracker.ingest.location.domain;

import java.util.List;

public class InvalidLocationBatchException extends RuntimeException {
    private final List<Problem> problems;

    public InvalidLocationBatchException(List<Problem> problems) {
        super("Location batch validation failed");
        this.problems = List.copyOf(problems);
    }

    public List<Problem> problems() {
        return problems;
    }

    public record Problem(String field, String message) {
    }
}
