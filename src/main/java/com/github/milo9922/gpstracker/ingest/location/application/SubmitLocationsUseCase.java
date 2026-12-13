package com.github.milo9922.gpstracker.ingest.location.application;

import com.github.milo9922.gpstracker.ingest.location.domain.InvalidLocationBatchException;
import com.github.milo9922.gpstracker.ingest.location.domain.InvalidLocationBatchException.Problem;
import com.github.milo9922.gpstracker.ingest.location.domain.LocationPoint;
import com.github.milo9922.gpstracker.ingest.location.domain.LocationPointRepository;
import com.github.milo9922.gpstracker.ingest.location.domain.ReceivedLocationPoint;
import jakarta.enterprise.context.ApplicationScoped;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@ApplicationScoped
public class SubmitLocationsUseCase {
    private final LocationPointRepository locationPointRepository;
    private final LocationConfiguration locationConfiguration;
    private final Clock clock;

    public SubmitLocationsUseCase(
            LocationPointRepository locationPointRepository,
            LocationConfiguration locationConfiguration,
            Clock clock) {
        this.locationPointRepository = locationPointRepository;
        this.locationConfiguration = locationConfiguration;
        this.clock = clock;
    }

    public int submit(SubmitLocationsCommand command) {
        Instant receivedAt = clock.instant();
        Instant latestAllowedTimestamp = receivedAt.plus(locationConfiguration.maxFutureSkew());
        List<Problem> problems = validate(command.points(), latestAllowedTimestamp);
        if (!problems.isEmpty()) {
            throw new InvalidLocationBatchException(problems);
        }

        List<ReceivedLocationPoint> receivedPoints = command.points()
                .stream()
                .map(point -> toReceivedPoint(command.deviceId(), point, receivedAt))
                .toList();
        locationPointRepository.insertAll(receivedPoints);
        return receivedPoints.size();
    }

    private List<Problem> validate(List<LocationPoint> points, Instant latestAllowedTimestamp) {
        List<Problem> problems = new ArrayList<>();
        if (points.size() > locationConfiguration.maxBatchSize()) {
            problems.add(new Problem("points", "The batch exceeds the maximum size."));
        }
        for (int index = 0; index < points.size(); index++) {
            if (points.get(index).deviceTimestamp().isAfter(latestAllowedTimestamp)) {
                problems.add(new Problem(
                        "points[" + index + "].timestamp",
                        "The timestamp is too far in the future."));
            }
        }
        return problems;
    }

    private ReceivedLocationPoint toReceivedPoint(UUID deviceId, LocationPoint point, Instant receivedAt) {
        return new ReceivedLocationPoint(
                deviceId,
                point.deviceTimestamp().truncatedTo(ChronoUnit.MICROS),
                point.latitude(),
                point.longitude(),
                receivedAt);
    }
}
