package com.github.milo9922.gpstracker.ingest.device.domain;

import java.time.Instant;
import java.util.UUID;

public record DeviceCursor(Instant registeredAt, UUID deviceId) {
}
