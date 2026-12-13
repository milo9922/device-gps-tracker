package com.github.milo9922.gpstracker.ingest.device.infrastructure;

import com.github.milo9922.gpstracker.ingest.device.application.DeviceTokenHasher;
import com.github.milo9922.gpstracker.ingest.device.domain.Device;
import com.github.milo9922.gpstracker.ingest.device.domain.DeviceRepository;
import io.quarkus.security.AuthenticationFailedException;
import io.quarkus.security.identity.AuthenticationRequestContext;
import io.quarkus.security.identity.IdentityProvider;
import io.quarkus.security.identity.SecurityIdentity;
import io.quarkus.security.runtime.QuarkusSecurityIdentity;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.control.ActivateRequestContext;

@ApplicationScoped
public class DeviceTokenIdentityProvider implements IdentityProvider<TokenAuthenticationRequest> {
    static final String DEVICE_ROLE = "device";

    private final DeviceRepository deviceRepository;
    private final DeviceTokenHasher deviceTokenHasher;

    public DeviceTokenIdentityProvider(
            DeviceRepository deviceRepository,
            DeviceTokenHasher deviceTokenHasher) {
        this.deviceRepository = deviceRepository;
        this.deviceTokenHasher = deviceTokenHasher;
    }

    @Override
    public Class<TokenAuthenticationRequest> getRequestType() {
        return TokenAuthenticationRequest.class;
    }

    @Override
    @ActivateRequestContext
    public Uni<SecurityIdentity> authenticate(
            TokenAuthenticationRequest request,
            AuthenticationRequestContext context) {
        return context.runBlocking(() -> authenticateBlocking(request));
    }

    SecurityIdentity authenticateBlocking(TokenAuthenticationRequest request) {
        String tokenHash = deviceTokenHasher.hash(request.token());
        Device device = deviceRepository.findByTokenHash(tokenHash)
                .orElseThrow(AuthenticationFailedException::new);
        return QuarkusSecurityIdentity.builder()
                .setPrincipal(() -> device.id().toString())
                .addRole(DEVICE_ROLE)
                .build();
    }
}
