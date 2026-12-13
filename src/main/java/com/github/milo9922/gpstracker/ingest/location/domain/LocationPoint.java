package com.github.milo9922.gpstracker.ingest.location.domain;

import java.time.Instant;

public record LocationPoint(Instant deviceTimestamp, double latitude, double longitude) {
}
