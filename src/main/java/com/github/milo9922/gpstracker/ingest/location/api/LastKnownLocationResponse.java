package com.github.milo9922.gpstracker.ingest.location.api;

import java.time.Instant;
import java.util.UUID;

public record LastKnownLocationResponse(UUID deviceId, Instant timestamp, double latitude, double longitude) {
}
