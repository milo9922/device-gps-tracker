package com.github.milo9922.gpstracker.ingest.shared.api;

import com.github.milo9922.gpstracker.ingest.location.application.LocationConfiguration;
import com.github.milo9922.gpstracker.ingest.location.domain.DeviceAccessDeniedException;
import com.github.milo9922.gpstracker.ingest.location.domain.InvalidLocationBatchException;
import com.github.milo9922.gpstracker.ingest.location.domain.LocationPersistenceException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.Test;
import tools.jackson.core.exc.StreamReadException;
import tools.jackson.databind.exc.MismatchedInputException;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ApiExceptionMapperTest {
    private final ApiExceptionMapper mapper = new ApiExceptionMapper(configuration());

    @Test
    void mapsLocationPersistenceFailureToServiceUnavailableWithRetryAfter() {
        Response response = mapper.mapLocationPersistence(
                new LocationPersistenceException(new IllegalStateException()));

        assertThat(response.getStatus()).isEqualTo(503);
        assertThat(response.getHeaderString("Retry-After")).isEqualTo("5");
    }

    @Test
    void mapsDeviceAccessDenialToForbidden() {
        Response response = mapper.mapDeviceAccessDenied(new DeviceAccessDeniedException());

        assertThat(response.getStatus()).isEqualTo(403);
    }

    @Test
    void mapsInvalidLocationBatchToValidationErrorWithDetails() {
        InvalidLocationBatchException exception = new InvalidLocationBatchException(List.of(
                new InvalidLocationBatchException.Problem("points[0].timestamp", "The timestamp is invalid.")));

        Response response = mapper.mapInvalidLocationBatch(exception);

        ErrorResponse entity = (ErrorResponse) response.getEntity();
        assertThat(entity.code()).isEqualTo(ErrorCode.VALIDATION_FAILED.name());
        assertThat(entity.details()).containsExactly(
                new ErrorDetail("points[0].timestamp", "The timestamp is invalid."));
    }

    @Test
    void mapsUnreadableRequestBodyWithoutExposingParserMessage() {
        Response response = mapper.mapUnreadableRequest(new WebApplicationException(
                new StreamReadException("untrusted input"),
                Response.status(Response.Status.BAD_REQUEST).build()));

        ErrorResponse entity = (ErrorResponse) response.getEntity();
        assertThat(entity).isEqualTo(new ErrorResponse(
                ErrorCode.MALFORMED_REQUEST.name(),
                "The request body is malformed or contains an invalid value.",
                List.of()));
    }

    @Test
    void preservesUnrelatedWebApplicationExceptionResponse() {
        Response original = Response.status(Response.Status.CONFLICT).build();

        Response response = mapper.mapUnreadableRequest(new WebApplicationException(original));

        assertThat(response).isSameAs(original);
    }

    @Test
    void mapsJacksonTypeMismatchToMalformedRequest() {
        Response response = mapper.mapMalformedRequest(
                MismatchedInputException.from(null, String.class, "untrusted input"));

        assertThat(response.getStatus()).isEqualTo(400);
    }

    private static LocationConfiguration configuration() {
        return new LocationConfiguration() {
            @Override
            public int maxBatchSize() {
                return 500;
            }

            @Override
            public Duration maxFutureSkew() {
                return Duration.ofMinutes(5);
            }

            @Override
            public Duration retryAfter() {
                return Duration.ofSeconds(5);
            }
        };
    }
}
