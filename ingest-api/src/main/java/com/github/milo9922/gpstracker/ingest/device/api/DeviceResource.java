package com.github.milo9922.gpstracker.ingest.device.api;

import com.github.milo9922.gpstracker.ingest.device.application.ListDevicesUseCase;
import com.github.milo9922.gpstracker.ingest.device.application.GetDeviceUseCase;
import com.github.milo9922.gpstracker.ingest.device.application.RegisterDeviceUseCase;
import com.github.milo9922.gpstracker.ingest.device.application.RegisteredDevice;
import com.github.milo9922.gpstracker.ingest.device.domain.Device;
import com.github.milo9922.gpstracker.ingest.device.domain.DeviceCursor;
import io.smallrye.common.annotation.RunOnVirtualThread;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.nio.charset.StandardCharsets;
import java.time.DateTimeException;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

@Path("/api/v1/devices")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class DeviceResource {
    private static final String DEFAULT_PAGE_SIZE = "50";
    private static final int MAX_PAGE_SIZE = 100;

    private final RegisterDeviceUseCase registerDeviceUseCase;
    private final GetDeviceUseCase getDeviceUseCase;
    private final ListDevicesUseCase listDevicesUseCase;

    public DeviceResource(
            RegisterDeviceUseCase registerDeviceUseCase,
            GetDeviceUseCase getDeviceUseCase,
            ListDevicesUseCase listDevicesUseCase) {
        this.registerDeviceUseCase = registerDeviceUseCase;
        this.getDeviceUseCase = getDeviceUseCase;
        this.listDevicesUseCase = listDevicesUseCase;
    }

    @GET
    @RunOnVirtualThread
    public DeviceListResponse list(
            @QueryParam("cursor") @DefaultValue("") @Size(max = 128) String cursor,
            @QueryParam("size") @DefaultValue(DEFAULT_PAGE_SIZE) @Min(1) @Max(MAX_PAGE_SIZE) int size) {
        int queryLimit = size + 1;
        List<Device> fetchedDevices = cursor.isEmpty()
                ? listDevicesUseCase.firstPage(queryLimit)
                : listDevicesUseCase.after(decodeCursor(cursor), queryLimit);
        boolean hasNext = fetchedDevices.size() > size;
        List<Device> devices = hasNext ? fetchedDevices.subList(0, size) : fetchedDevices;
        List<DeviceListResponse.DeviceSummary> items = devices.stream()
                .map(this::toDeviceSummary)
                .toList();
        String nextCursor = hasNext ? encodeCursor(devices.getLast()) : "";
        return new DeviceListResponse(items, nextCursor, hasNext);
    }

    @GET
    @Path("/{deviceId}")
    @RunOnVirtualThread
    public Response get(@PathParam("deviceId") UUID deviceId) {
        return getDeviceUseCase.getDevice(deviceId)
                .map(this::toDeviceSummary)
                .map(deviceSummary -> Response.ok(deviceSummary).build())
                .orElseGet(() -> Response.status(Response.Status.NOT_FOUND).build());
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

    private DeviceListResponse.DeviceSummary toDeviceSummary(Device device) {
        return new DeviceListResponse.DeviceSummary(
                device.id(),
                device.name(),
                device.platform(),
                device.registeredAt());
    }

    private DeviceCursor decodeCursor(String cursor) {
        try {
            String decodedCursor = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8);
            int separatorIndex = decodedCursor.indexOf('|');
            if (separatorIndex <= 0
                    || separatorIndex != decodedCursor.lastIndexOf('|')
                    || separatorIndex == decodedCursor.length() - 1) {
                throw new IllegalArgumentException();
            }
            Instant registeredAt = Instant.parse(decodedCursor.substring(0, separatorIndex));
            String deviceIdValue = decodedCursor.substring(separatorIndex + 1);
            UUID deviceId = UUID.fromString(deviceIdValue);
            if (!deviceId.toString().equalsIgnoreCase(deviceIdValue)) {
                throw new IllegalArgumentException();
            }
            return new DeviceCursor(registeredAt, deviceId);
        } catch (IllegalArgumentException | DateTimeException exception) {
            throw new BadRequestException("Invalid cursor");
        }
    }

    private String encodeCursor(Device device) {
        String cursorValue = device.registeredAt() + "|" + device.id();
        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(cursorValue.getBytes(StandardCharsets.UTF_8));
    }
}
