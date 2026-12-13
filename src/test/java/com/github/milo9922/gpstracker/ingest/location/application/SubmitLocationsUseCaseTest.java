package com.github.milo9922.gpstracker.ingest.location.application;

import com.github.milo9922.gpstracker.ingest.location.domain.InvalidLocationBatchException;
import com.github.milo9922.gpstracker.ingest.location.domain.LocationPersistenceException;
import com.github.milo9922.gpstracker.ingest.location.domain.LocationPoint;
import com.github.milo9922.gpstracker.ingest.location.domain.LocationPointRepository;
import com.github.milo9922.gpstracker.ingest.location.domain.ReceivedLocationPoint;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SubmitLocationsUseCaseTest {
    private static final Instant NOW = Instant.parse("2026-12-12T10:15:30Z");
    private static final UUID DEVICE_ID = UUID.fromString("f2b2c876-4bfc-4ed1-8c28-42dd1da41a84");
    private static final LocationConfiguration DEFAULT_CONFIGURATION = configuration(2, Duration.ofMinutes(5));

    @Test
    void rejectsBatchAboveMaximumSize() {
        SubmitLocationsUseCase useCase = useCase(new FakeRepository(), configuration(1, Duration.ofMinutes(5)));

        assertThatThrownBy(() -> useCase.submit(new SubmitLocationsCommand(
                DEVICE_ID,
                List.of(point(NOW), point(NOW)))))
                .isInstanceOf(InvalidLocationBatchException.class);
    }

    @Test
    void rejectsTimestampBeyondFutureSkew() {
        SubmitLocationsUseCase useCase = useCase(new FakeRepository(), DEFAULT_CONFIGURATION);

        assertThatThrownBy(() -> useCase.submit(new SubmitLocationsCommand(
                DEVICE_ID,
                List.of(point(NOW.plus(Duration.ofMinutes(5)).plusNanos(1))))))
                .isInstanceOf(InvalidLocationBatchException.class);
    }

    @Test
    void acceptsTimestampExactlyAtFutureSkewBoundary() {
        FakeRepository repository = new FakeRepository();
        SubmitLocationsUseCase useCase = useCase(repository, DEFAULT_CONFIGURATION);

        int acceptedCount = useCase.submit(new SubmitLocationsCommand(
                DEVICE_ID,
                List.of(point(NOW.plus(Duration.ofMinutes(5))))));

        assertThat(acceptedCount).isEqualTo(1);
        assertThat(repository.insertedPoints).hasSize(1);
    }

    @Test
    void reportsAllBatchProblemsTogether() {
        SubmitLocationsUseCase useCase = useCase(new FakeRepository(), configuration(1, Duration.ofMinutes(5)));
        List<LocationPoint> points = List.of(
                point(NOW.plus(Duration.ofMinutes(6))),
                point(NOW.plus(Duration.ofMinutes(7))));

        assertThatThrownBy(() -> useCase.submit(new SubmitLocationsCommand(DEVICE_ID, points)))
                .isInstanceOfSatisfying(InvalidLocationBatchException.class, exception ->
                        assertThat(exception.problems()).hasSize(3));
    }

    @Test
    void stampsReceivedAtFromClock() {
        FakeRepository repository = new FakeRepository();
        SubmitLocationsUseCase useCase = useCase(repository, DEFAULT_CONFIGURATION);

        useCase.submit(new SubmitLocationsCommand(DEVICE_ID, List.of(point(NOW))));

        assertThat(repository.insertedPoints.getFirst().receivedAt()).isEqualTo(NOW);
    }

    @Test
    void truncatesDeviceTimestampToMicroseconds() {
        FakeRepository repository = new FakeRepository();
        SubmitLocationsUseCase useCase = useCase(repository, DEFAULT_CONFIGURATION);
        Instant timestamp = NOW.plusNanos(123456789);

        useCase.submit(new SubmitLocationsCommand(DEVICE_ID, List.of(point(timestamp))));

        assertThat(repository.insertedPoints.getFirst().deviceTimestamp())
                .isEqualTo(NOW.plusNanos(123456000));
    }

    @Test
    void persistsEveryPointWithDeviceId() {
        FakeRepository repository = new FakeRepository();
        SubmitLocationsUseCase useCase = useCase(repository, DEFAULT_CONFIGURATION);

        useCase.submit(new SubmitLocationsCommand(
                DEVICE_ID,
                List.of(point(NOW), point(NOW.plusSeconds(1)))));

        assertThat(repository.insertedPoints)
                .extracting(ReceivedLocationPoint::deviceId)
                .hasSize(2)
                .containsOnly(DEVICE_ID);
    }

    @Test
    void propagatesPersistenceFailure() {
        LocationPersistenceException expected = new LocationPersistenceException(new IllegalStateException());
        LocationPointRepository repository = points -> {
            throw expected;
        };
        SubmitLocationsUseCase useCase = useCase(repository, DEFAULT_CONFIGURATION);

        assertThatThrownBy(() -> useCase.submit(new SubmitLocationsCommand(DEVICE_ID, List.of(point(NOW)))))
                .isSameAs(expected);
    }

    private static SubmitLocationsUseCase useCase(
            LocationPointRepository repository,
            LocationConfiguration configuration) {
        return new SubmitLocationsUseCase(
                repository,
                configuration,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static LocationPoint point(Instant timestamp) {
        return new LocationPoint(timestamp, 51.2465, 22.5684);
    }

    private static LocationConfiguration configuration(int maxBatchSize, Duration maxFutureSkew) {
        return new LocationConfiguration() {
            @Override
            public int maxBatchSize() {
                return maxBatchSize;
            }

            @Override
            public Duration maxFutureSkew() {
                return maxFutureSkew;
            }

            @Override
            public Duration retryAfter() {
                return Duration.ofSeconds(5);
            }
        };
    }

    private static final class FakeRepository implements LocationPointRepository {
        private final List<ReceivedLocationPoint> insertedPoints = new ArrayList<>();

        @Override
        public void insertAll(List<ReceivedLocationPoint> points) {
            insertedPoints.addAll(points);
        }
    }
}
