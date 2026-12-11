package com.github.milo9922.gpstracker.ingest.device.api;

import com.github.milo9922.gpstracker.ingest.device.application.RegisterDeviceUseCase;
import com.github.milo9922.gpstracker.ingest.device.application.RegisteredDevice;
import io.smallrye.common.annotation.RunOnVirtualThread;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/api/v1/devices")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class DeviceResource {
    private final RegisterDeviceUseCase registerDeviceUseCase;

    public DeviceResource(RegisterDeviceUseCase registerDeviceUseCase) {
        this.registerDeviceUseCase = registerDeviceUseCase;
    }

    @POST
    @RunOnVirtualThread
    public Response register(@Valid RegisterDeviceRequest request) {
        RegisteredDevice registeredDevice = registerDeviceUseCase.register(
                request.name(),
                request.platform());
        RegisterDeviceResponse response = new RegisterDeviceResponse(
                registeredDevice.device().id(),
                registeredDevice.rawToken(),
                registeredDevice.device().registeredAt());
        return Response.status(Response.Status.CREATED).entity(response).build();
    }
}
