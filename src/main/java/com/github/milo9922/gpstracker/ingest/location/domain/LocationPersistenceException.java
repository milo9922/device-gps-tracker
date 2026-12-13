package com.github.milo9922.gpstracker.ingest.location.domain;

public class LocationPersistenceException extends RuntimeException {
    public LocationPersistenceException(Throwable cause) {
        super("Location persistence failed", cause);
    }
}
