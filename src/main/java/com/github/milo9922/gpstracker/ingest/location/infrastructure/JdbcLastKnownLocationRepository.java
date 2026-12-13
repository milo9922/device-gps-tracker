package com.github.milo9922.gpstracker.ingest.location.infrastructure;

import com.github.milo9922.gpstracker.ingest.location.domain.LastKnownLocation;
import com.github.milo9922.gpstracker.ingest.location.domain.LastKnownLocationRepository;
import com.github.milo9922.gpstracker.ingest.location.domain.LocationRetrievalException;
import io.agroal.api.AgroalDataSource;
import jakarta.enterprise.context.ApplicationScoped;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

@ApplicationScoped
public class JdbcLastKnownLocationRepository implements LastKnownLocationRepository {
    private static final String FIND_LATEST_SQL = """
            SELECT device_timestamp, latitude, longitude
            FROM locations.location_points
            WHERE device_id = ?
            ORDER BY device_timestamp DESC
            LIMIT 1
            """;

    private final AgroalDataSource dataSource;

    public JdbcLastKnownLocationRepository(AgroalDataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Optional<LastKnownLocation> findLatestForDevice(UUID deviceId) {
        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement(FIND_LATEST_SQL)) {
            statement.setObject(1, deviceId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }
                OffsetDateTime deviceTimestamp = resultSet.getObject("device_timestamp", OffsetDateTime.class);
                return Optional.of(new LastKnownLocation(
                        deviceId,
                        deviceTimestamp.toInstant(),
                        resultSet.getDouble("latitude"),
                        resultSet.getDouble("longitude")));
            }
        } catch (SQLException failure) {
            throw new LocationRetrievalException(failure);
        } catch (RuntimeException failure) {
            if (failure.getClass().getName().startsWith("io.agroal.")) {
                throw new LocationRetrievalException(failure);
            }
            throw failure;
        }
    }
}
