package com.github.milo9922.gpstracker.ingest.device.domain;

import java.time.Instant;
import java.util.UUID;

public record Device(UUID id, String name, DevicePlatform platform, String tokenHash, Instant registeredAt) {
}
