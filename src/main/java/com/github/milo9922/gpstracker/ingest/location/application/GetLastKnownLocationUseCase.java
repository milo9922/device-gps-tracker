package com.github.milo9922.gpstracker.ingest.location.application;

import com.github.milo9922.gpstracker.ingest.location.domain.LastKnownLocation;
import com.github.milo9922.gpstracker.ingest.location.domain.LastKnownLocationRepository;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.Optional;
import java.util.UUID;

@ApplicationScoped
public class GetLastKnownLocationUseCase {
    private final LastKnownLocationRepository repository;

    public GetLastKnownLocationUseCase(LastKnownLocationRepository repository) {
        this.repository = repository;
    }

    public Optional<LastKnownLocation> getForDevice(UUID deviceId) {
        return repository.findLatestForDevice(deviceId);
    }
}
