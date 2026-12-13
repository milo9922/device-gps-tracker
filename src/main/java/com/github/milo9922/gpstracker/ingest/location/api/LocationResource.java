package com.github.milo9922.gpstracker.ingest.location.api;

import com.github.milo9922.gpstracker.ingest.location.application.GetLastKnownLocationUseCase;
import com.github.milo9922.gpstracker.ingest.location.application.SubmitLocationsCommand;
import com.github.milo9922.gpstracker.ingest.location.application.SubmitLocationsUseCase;
import com.github.milo9922.gpstracker.ingest.location.domain.DeviceAccessDeniedException;
import com.github.milo9922.gpstracker.ingest.location.domain.InvalidLocationBatchException;
import com.github.milo9922.gpstracker.ingest.location.domain.LastKnownLocation;
import com.github.milo9922.gpstracker.ingest.location.domain.LocationPoint;
import com.github.milo9922.gpstracker.ingest.shared.api.ErrorResponse;
import io.quarkus.security.identity.SecurityIdentity;
import io.smallrye.common.annotation.RunOnVirtualThread;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Path("/api/v1/devices/{deviceId}/location")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class LocationResource {
    private final SecurityIdentity securityIdentity;
    private final SubmitLocationsUseCase submitLocationsUseCase;
    private final GetLastKnownLocationUseCase getLastKnownLocationUseCase;

    public LocationResource(
            SecurityIdentity securityIdentity,
            SubmitLocationsUseCase submitLocationsUseCase,
            GetLastKnownLocationUseCase getLastKnownLocationUseCase) {
        this.securityIdentity = securityIdentity;
        this.submitLocationsUseCase = submitLocationsUseCase;
        this.getLastKnownLocationUseCase = getLastKnownLocationUseCase;
    }

    @POST
    @RunOnVirtualThread
    public Response submit(
            @PathParam("deviceId") String deviceId,
            @Valid SubmitLocationsRequest request) {
        UUID principalDeviceId = requireAuthenticatedDevice(deviceId);
        SubmitLocationsCommand command = new SubmitLocationsCommand(
                principalDeviceId,
                toLocationPoints(request.points()));
        int acceptedPoints = submitLocationsUseCase.submit(command);
        return Response.ok(new SubmitLocationsResponse(acceptedPoints)).build();
    }

    @GET
    @RunOnVirtualThread
    public Response getLastKnownPosition(@PathParam("deviceId") String deviceId) {
        UUID authenticatedDeviceId = requireAuthenticatedDevice(deviceId);
        var position = getLastKnownLocationUseCase.getForDevice(authenticatedDeviceId);
        if (position.isEmpty()) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(ErrorResponse.locationNotFound())
                    .build();
        }
        LastKnownLocation location = position.orElseThrow();
        LastKnownLocationResponse response = new LastKnownLocationResponse(
                location.deviceId(),
                location.deviceTimestamp(),
                location.latitude(),
                location.longitude());
        return Response.ok(response).build();
    }

    private UUID requireAuthenticatedDevice(String deviceId) {
        String principalName = securityIdentity.getPrincipal().getName();
        if (!deviceId.equalsIgnoreCase(principalName)) {
            throw new DeviceAccessDeniedException();
        }
        return UUID.fromString(principalName);
    }

    private List<LocationPoint> toLocationPoints(List<LocationPointRequest> requests) {
        List<LocationPoint> points = new ArrayList<>(requests.size());
        for (int index = 0; index < requests.size(); index++) {
            LocationPointRequest request = requests.get(index);
            try {
                points.add(new LocationPoint(
                        Instant.parse(request.timestamp()),
                        request.latitude(),
                        request.longitude()));
            } catch (DateTimeParseException exception) {
                throw new InvalidLocationBatchException(List.of(
                        new InvalidLocationBatchException.Problem(
                                "points[" + index + "].timestamp",
                                "must be an ISO-8601 timestamp")));
            }
        }
        return List.copyOf(points);
    }
}
