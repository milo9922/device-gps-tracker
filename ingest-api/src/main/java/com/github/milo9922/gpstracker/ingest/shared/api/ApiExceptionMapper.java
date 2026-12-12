package com.github.milo9922.gpstracker.ingest.shared.api;

import io.quarkus.security.AuthenticationFailedException;
import io.quarkus.security.ForbiddenException;
import io.quarkus.security.UnauthorizedException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

import java.util.Comparator;
import java.util.List;

@ApplicationScoped
public class ApiExceptionMapper {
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
