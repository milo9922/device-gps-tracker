package com.github.milo9922.gpstracker.ingest.device.infrastructure;

import com.github.milo9922.gpstracker.ingest.device.domain.Device;
import com.github.milo9922.gpstracker.ingest.device.domain.DeviceRepository;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.UUID;

@ApplicationScoped
public class PanacheDeviceRepository implements DeviceRepository, PanacheRepositoryBase<DeviceEntity, UUID> {
    private final DeviceEntityMapper mapper = new DeviceEntityMapper();

    @Override
    public Device save(Device device) {
        DeviceEntity entity = mapper.toEntity(device);
        persist(entity);
        return mapper.toDomain(entity);
    }
}
