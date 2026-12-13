package com.github.milo9922.gpstracker.ingest.location.domain;

import java.time.Instant;
import java.util.UUID;

public record ReceivedLocationPoint(
        UUID deviceId,
        Instant deviceTimestamp,
        double latitude,
        double longitude,
        Instant receivedAt) {
}
