package com.github.milo9922.gpstracker.ingest.shared.api;

import java.util.List;

public record ErrorResponse(String code, String message, List<ErrorDetail> details) {
    private static final String UNAUTHORIZED_MESSAGE = "Authentication is required.";
    private static final String FORBIDDEN_MESSAGE = "You are not authorized to access this resource.";

    public ErrorResponse {
        details = details == null ? List.of() : List.copyOf(details);
    }

    public static ErrorResponse unauthorized() {
        return new ErrorResponse(ErrorCode.UNAUTHORIZED.name(), UNAUTHORIZED_MESSAGE, List.of());
    }

    public static ErrorResponse forbidden() {
        return new ErrorResponse(ErrorCode.FORBIDDEN.name(), FORBIDDEN_MESSAGE, List.of());
    }

    public static ErrorResponse locationNotFound() {
        return new ErrorResponse(
                ErrorCode.LOCATION_NOT_FOUND.name(),
                "No location has been recorded for this device.",
                List.of());
    }
}
