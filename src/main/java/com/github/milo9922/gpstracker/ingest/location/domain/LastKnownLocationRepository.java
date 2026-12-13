package com.github.milo9922.gpstracker.ingest.location.domain;

import java.util.Optional;
import java.util.UUID;

public interface LastKnownLocationRepository {
    Optional<LastKnownLocation> findLatestForDevice(UUID deviceId);
}
