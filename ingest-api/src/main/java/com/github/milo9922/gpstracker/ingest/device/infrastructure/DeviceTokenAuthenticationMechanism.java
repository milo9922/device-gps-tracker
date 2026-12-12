package com.github.milo9922.gpstracker.ingest.device.infrastructure;

import com.github.milo9922.gpstracker.ingest.shared.api.ErrorResponse;
import io.quarkus.security.AuthenticationFailedException;
import io.quarkus.security.identity.IdentityProviderManager;
import io.quarkus.security.identity.SecurityIdentity;
import io.quarkus.vertx.http.runtime.security.ChallengeData;
import io.quarkus.vertx.http.runtime.security.HttpAuthenticationMechanism;
import io.smallrye.mutiny.Uni;
import io.vertx.core.buffer.Buffer;
import io.vertx.core.http.HttpHeaders;
import io.vertx.ext.web.RoutingContext;
import jakarta.enterprise.context.ApplicationScoped;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.util.Set;

@ApplicationScoped
public class DeviceTokenAuthenticationMechanism implements HttpAuthenticationMechanism {
    private static final String BEARER_PREFIX = "Bearer ";
    private static final String BEARER_CHALLENGE = "Bearer";
    private static final int UNAUTHORIZED_STATUS = 401;

    private final ObjectMapper objectMapper;

    public DeviceTokenAuthenticationMechanism(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public Uni<SecurityIdentity> authenticate(
            RoutingContext context,
            IdentityProviderManager identityProviderManager) {
        String authorization = context.request().getHeader(HttpHeaders.AUTHORIZATION);
        if (!isBearerAuthorization(authorization)) {
            return Uni.createFrom().nullItem();
        }
        String token = authorization.substring(BEARER_PREFIX.length()).trim();
        if (!DeviceTokenFormat.isValid(token)) {
            return Uni.createFrom().failure(new AuthenticationFailedException());
        }
        return identityProviderManager.authenticate(new TokenAuthenticationRequest(token));
    }

    @Override
    public Uni<ChallengeData> getChallenge(RoutingContext context) {
        return Uni.createFrom().item(new ChallengeData(
                UNAUTHORIZED_STATUS,
                jakarta.ws.rs.core.HttpHeaders.WWW_AUTHENTICATE,
                BEARER_CHALLENGE));
    }

    @Override
    public Uni<Boolean> sendChallenge(RoutingContext context) {
        try {
            byte[] body = objectMapper.writeValueAsBytes(ErrorResponse.unauthorized());
            context.response()
                    .setStatusCode(UNAUTHORIZED_STATUS)
                    .putHeader(jakarta.ws.rs.core.HttpHeaders.WWW_AUTHENTICATE, BEARER_CHALLENGE)
                    .putHeader(HttpHeaders.CONTENT_TYPE, "application/json")
                    .end(Buffer.buffer(body));
            return Uni.createFrom().item(true);
        } catch (JacksonException exception) {
            return Uni.createFrom().failure(exception);
        }
    }

    @Override
    public Set<Class<? extends io.quarkus.security.identity.request.AuthenticationRequest>> getCredentialTypes() {
        return Set.of(TokenAuthenticationRequest.class);
    }

    private boolean isBearerAuthorization(String authorization) {
        return authorization != null
                && authorization.length() >= BEARER_PREFIX.length()
                && authorization.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length());
    }
}
