package com.github.milo9922.gpstracker.ingest.device.infrastructure;

import com.github.milo9922.gpstracker.ingest.device.domain.Device;
import com.github.milo9922.gpstracker.ingest.device.domain.DeviceCursor;
import com.github.milo9922.gpstracker.ingest.device.domain.DeviceRepository;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import io.quarkus.panache.common.Page;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

import java.util.List;
import java.util.Optional;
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

    @Override
    public Optional<Device> findByDeviceId(UUID deviceId) {
        return findByIdOptional(deviceId)
                .map(mapper::toDomain);
    }

    @Override
    @Transactional
    public Optional<Device> findByTokenHash(String tokenHash) {
        return find("tokenHash", tokenHash)
                .firstResultOptional()
                .map(mapper::toDomain);
    }

    @Override
    public List<Device> findFirst(int limit) {
        return find("order by registeredAt desc, id desc")
                .page(Page.of(0, limit))
                .list()
                .stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public List<Device> findAfter(DeviceCursor cursor, int limit) {
        return find(
                        "(registeredAt < ?1) or (registeredAt = ?1 and id < ?2) order by registeredAt desc, id desc",
                        cursor.registeredAt(),
                        cursor.deviceId())
                .page(Page.of(0, limit))
                .list()
                .stream()
                .map(mapper::toDomain)
                .toList();
    }
}
