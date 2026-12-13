package com.github.milo9922.gpstracker.ingest.location.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record SubmitLocationsRequest(
        @NotNull @NotEmpty List<@NotNull @Valid LocationPointRequest> points) {
}
