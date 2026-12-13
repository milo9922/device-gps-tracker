package com.github.milo9922.gpstracker.ingest.device.infrastructure;

import com.github.milo9922.gpstracker.ingest.device.domain.Device;

public class DeviceEntityMapper {
    public DeviceEntity toEntity(Device device) {
        return new DeviceEntity(
                device.id(),
                device.name(),
                device.platform(),
                device.tokenHash(),
                device.registeredAt());
    }

    public Device toDomain(DeviceEntity entity) {
        return new Device(
                entity.getId(),
                entity.getName(),
                entity.getPlatform(),
                entity.getTokenHash(),
                entity.getRegisteredAt());
    }
}
