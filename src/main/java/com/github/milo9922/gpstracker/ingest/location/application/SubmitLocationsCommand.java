package com.github.milo9922.gpstracker.ingest.location.application;

import com.github.milo9922.gpstracker.ingest.location.domain.LocationPoint;

import java.util.List;
import java.util.UUID;

public record SubmitLocationsCommand(UUID deviceId, List<LocationPoint> points) {
    public SubmitLocationsCommand {
        points = List.copyOf(points);
    }
}
