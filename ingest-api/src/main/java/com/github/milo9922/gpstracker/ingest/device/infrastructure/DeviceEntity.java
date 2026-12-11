package com.github.milo9922.gpstracker.ingest.device.infrastructure;

import com.github.milo9922.gpstracker.ingest.device.domain.DevicePlatform;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "devices")
public class DeviceEntity {
    @Id
    private UUID id;

    @Column(length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private DevicePlatform platform;

    @Column(name = "token_hash", length = 64)
    @JdbcTypeCode(SqlTypes.CHAR)
    private String tokenHash;

    @Column(name = "registered_at")
    private Instant registeredAt;

    protected DeviceEntity() {
    }

    public DeviceEntity(UUID id, String name, DevicePlatform platform, String tokenHash, Instant registeredAt) {
        this.id = id;
        this.name = name;
        this.platform = platform;
        this.tokenHash = tokenHash;
        this.registeredAt = registeredAt;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public DevicePlatform getPlatform() {
        return platform;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public Instant getRegisteredAt() {
        return registeredAt;
    }
}
