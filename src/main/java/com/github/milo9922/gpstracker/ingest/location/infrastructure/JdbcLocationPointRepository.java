package com.github.milo9922.gpstracker.ingest.location.infrastructure;

import com.github.milo9922.gpstracker.ingest.location.domain.LocationPersistenceException;
import com.github.milo9922.gpstracker.ingest.location.domain.LocationPointRepository;
import com.github.milo9922.gpstracker.ingest.location.domain.ReceivedLocationPoint;
import io.agroal.api.AgroalDataSource;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

@ApplicationScoped
public class JdbcLocationPointRepository implements LocationPointRepository {
    private static final String INSERT_SQL = """
            INSERT INTO locations.location_points
                (device_id, device_timestamp, latitude, longitude, received_at)
            VALUES (?, ?, ?, ?, ?)
            ON CONFLICT (device_id, device_timestamp) DO NOTHING
            """;

    private final AgroalDataSource dataSource;

    public JdbcLocationPointRepository(AgroalDataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    @Transactional
    public void insertAll(List<ReceivedLocationPoint> points) {
        if (points.isEmpty()) {
            return;
        }
        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement(INSERT_SQL)) {
            for (ReceivedLocationPoint point : points) {
                bind(statement, point);
                statement.addBatch();
            }
            statement.executeBatch();
        } catch (SQLException failure) {
            throw new LocationPersistenceException(failure);
        } catch (RuntimeException failure) {
            if (isConnectionAcquisitionFailure(failure)) {
                throw new LocationPersistenceException(failure);
            }
            throw failure;
        }
    }

    private void bind(PreparedStatement statement, ReceivedLocationPoint point) throws SQLException {
        statement.setObject(1, point.deviceId());
        statement.setObject(2, OffsetDateTime.ofInstant(point.deviceTimestamp(), ZoneOffset.UTC));
        statement.setDouble(3, point.latitude());
        statement.setDouble(4, point.longitude());
        statement.setObject(5, OffsetDateTime.ofInstant(point.receivedAt(), ZoneOffset.UTC));
    }

    private boolean isConnectionAcquisitionFailure(RuntimeException failure) {
        return failure.getClass().getName().startsWith("io.agroal.")
                || failure.getCause() instanceof SQLException;
    }
}
