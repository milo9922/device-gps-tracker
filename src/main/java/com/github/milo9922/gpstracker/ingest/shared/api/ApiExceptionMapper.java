package com.github.milo9922.gpstracker.ingest.shared.api;

import com.github.milo9922.gpstracker.ingest.location.application.LocationConfiguration;
import com.github.milo9922.gpstracker.ingest.location.domain.DeviceAccessDeniedException;
import com.github.milo9922.gpstracker.ingest.location.domain.InvalidLocationBatchException;
import com.github.milo9922.gpstracker.ingest.location.domain.LocationPersistenceException;
import com.github.milo9922.gpstracker.ingest.location.domain.LocationRetrievalException;
import io.quarkus.security.AuthenticationFailedException;
import io.quarkus.security.ForbiddenException;
import io.quarkus.security.UnauthorizedException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.exc.MismatchedInputException;

import java.util.Comparator;
import java.util.List;

@ApplicationScoped
public class ApiExceptionMapper {
    private final LocationConfiguration locationConfiguration;

    public ApiExceptionMapper(LocationConfiguration locationConfiguration) {
        this.locationConfiguration = locationConfiguration;
    }

    @ServerExceptionMapper
    public Response mapConstraintViolations(ConstraintViolationException exception) {
        List<ErrorDetail> details = exception.getConstraintViolations()
                .stream()
                .map(this::toErrorDetail)
                .sorted(Comparator.comparing(ErrorDetail::field).thenComparing(ErrorDetail::message))
                .toList();
        ErrorResponse response = new ErrorResponse(
                ErrorCode.VALIDATION_FAILED.name(),
                "The request contains invalid values.",
                details);
        return Response.status(Response.Status.BAD_REQUEST)
                .type(MediaType.APPLICATION_JSON)
                .entity(response)
                .build();
    }

    @ServerExceptionMapper
    public Response mapMalformedRequest(MismatchedInputException exception) {
        return malformedRequestResponse();
    }

    @ServerExceptionMapper
    public Response mapUnreadableRequest(WebApplicationException exception) {
        if (hasJacksonCause(exception)) {
            return malformedRequestResponse();
        }
        return exception.getResponse();
    }

    private boolean hasJacksonCause(Throwable exception) {
        Throwable cause = exception.getCause();
        while (cause != null) {
            if (cause instanceof JacksonException) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }

    private Response malformedRequestResponse() {
        ErrorResponse response = new ErrorResponse(
                ErrorCode.MALFORMED_REQUEST.name(),
                "The request body is malformed or contains an invalid value.",
                List.of());
        return Response.status(Response.Status.BAD_REQUEST)
                .type(MediaType.APPLICATION_JSON)
                .entity(response)
                .build();
    }

    @ServerExceptionMapper
    public Response mapAuthenticationFailed(AuthenticationFailedException exception) {
        return unauthorizedResponse();
    }

    @ServerExceptionMapper
    public Response mapUnauthorized(UnauthorizedException exception) {
        return unauthorizedResponse();
    }

    @ServerExceptionMapper
    public Response mapForbidden(ForbiddenException exception) {
        return Response.status(Response.Status.FORBIDDEN)
                .type(MediaType.APPLICATION_JSON)
                .entity(ErrorResponse.forbidden())
                .build();
    }

    @ServerExceptionMapper
    public Response mapDeviceAccessDenied(DeviceAccessDeniedException exception) {
        return Response.status(Response.Status.FORBIDDEN)
                .type(MediaType.APPLICATION_JSON)
                .entity(ErrorResponse.forbidden())
                .build();
    }

    @ServerExceptionMapper
    public Response mapInvalidLocationBatch(InvalidLocationBatchException exception) {
        List<ErrorDetail> details = exception.problems()
                .stream()
                .map(problem -> new ErrorDetail(problem.field(), problem.message()))
                .toList();
        ErrorResponse response = new ErrorResponse(
                ErrorCode.VALIDATION_FAILED.name(),
                "The location batch contains invalid values.",
                details);
        return Response.status(Response.Status.BAD_REQUEST)
                .type(MediaType.APPLICATION_JSON)
                .entity(response)
                .build();
    }

    @ServerExceptionMapper
    public Response mapLocationPersistence(LocationPersistenceException exception) {
        ErrorResponse response = new ErrorResponse(
                ErrorCode.SERVICE_UNAVAILABLE.name(),
                "Location storage is temporarily unavailable.",
                List.of());
        return Response.status(Response.Status.SERVICE_UNAVAILABLE)
                .header(HttpHeaders.RETRY_AFTER, locationConfiguration.retryAfter().toSeconds())
                .type(MediaType.APPLICATION_JSON)
                .entity(response)
                .build();
    }

    @ServerExceptionMapper
    public Response mapLocationRetrieval(LocationRetrievalException exception) {
        ErrorResponse response = new ErrorResponse(
                ErrorCode.SERVICE_UNAVAILABLE.name(),
                "Location retrieval is temporarily unavailable.",
                List.of());
        return Response.status(Response.Status.SERVICE_UNAVAILABLE)
                .header(HttpHeaders.RETRY_AFTER, locationConfiguration.retryAfter().toSeconds())
                .type(MediaType.APPLICATION_JSON)
                .entity(response)
                .build();
    }

    private ErrorDetail toErrorDetail(ConstraintViolation<?> violation) {
        String propertyPath = violation.getPropertyPath().toString();
        int fieldSeparator = propertyPath.lastIndexOf('.');
        String field = fieldSeparator < 0 ? propertyPath : propertyPath.substring(fieldSeparator + 1);
        return new ErrorDetail(field, violation.getMessage());
    }

    private Response unauthorizedResponse() {
        return Response.status(Response.Status.UNAUTHORIZED)
                .header(HttpHeaders.WWW_AUTHENTICATE, "Bearer")
                .type(MediaType.APPLICATION_JSON)
                .entity(ErrorResponse.unauthorized())
                .build();
    }
}
