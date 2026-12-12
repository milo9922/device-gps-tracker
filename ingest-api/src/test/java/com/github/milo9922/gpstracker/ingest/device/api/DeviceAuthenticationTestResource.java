package com.github.milo9922.gpstracker.ingest.device.api;

import io.quarkus.security.identity.SecurityIdentity;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@Path("/api/v1/test")
@Produces(MediaType.TEXT_PLAIN)
public class DeviceAuthenticationTestResource {
    private final SecurityIdentity securityIdentity;

    public DeviceAuthenticationTestResource(SecurityIdentity securityIdentity) {
        this.securityIdentity = securityIdentity;
    }

    @GET
    @Path("/identity")
    @RolesAllowed("device")
    public String identity() {
        return securityIdentity.getPrincipal().getName();
    }

    @GET
    @Path("/forbidden")
    @RolesAllowed("administrator")
    public String forbidden() {
        return securityIdentity.getPrincipal().getName();
    }
}
