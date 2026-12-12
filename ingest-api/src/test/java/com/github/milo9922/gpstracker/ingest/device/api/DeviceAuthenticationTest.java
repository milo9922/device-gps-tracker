package com.github.milo9922.gpstracker.ingest.device.api;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.empty;

@QuarkusTest
class DeviceAuthenticationTest {
    @Test
    void authenticatesRegisteredDeviceToken() {
        RegisteredCredentials credentials = registerDevice("Valid token device");

        given()
                .header("Authorization", "Bearer " + credentials.token())
                .when()
                .get("/api/v1/test/identity")
                .then()
                .statusCode(200)
                .body(equalTo(credentials.deviceId()));
    }

    @Test
    void acceptsLowercaseBearerScheme() {
        RegisteredCredentials credentials = registerDevice("Lowercase bearer device");

        given()
                .header("Authorization", "bearer " + credentials.token())
                .when()
                .get("/api/v1/test/identity")
                .then()
                .statusCode(200)
                .body(equalTo(credentials.deviceId()));
    }

    @Test
    void acceptsTrailingWhitespaceAfterToken() {
        RegisteredCredentials credentials = registerDevice("Whitespace token device");

        given()
                .header("Authorization", "Bearer " + credentials.token() + "  ")
                .when()
                .get("/api/v1/test/identity")
                .then()
                .statusCode(200)
                .body(equalTo(credentials.deviceId()));
    }

    @Test
    void returnsSharedUnauthorizedBodyWhenAuthorizationIsMissing() {
        Response response = given()
                .when()
                .get("/api/v1/test/identity");

        assertUnauthorizedResponse(response);
    }

    @Test
    void returnsSameUnauthorizedBodyForUnknownToken() {
        Response missingAuthorization = given()
                .when()
                .get("/api/v1/test/identity");
        Response unknownToken = given()
                .header("Authorization", "Bearer " + "A".repeat(43))
                .when()
                .get("/api/v1/test/identity");

        assertUnauthorizedResponse(unknownToken);
        assertThat(unknownToken.asString()).isEqualTo(missingAuthorization.asString());
    }

    @Test
    void rejectsBearerSchemeWithoutToken() {
        given()
                .header("Authorization", "Bearer")
                .when()
                .get("/api/v1/test/identity")
                .then()
                .statusCode(401)
                .header("WWW-Authenticate", equalTo("Bearer"))
                .body("code", equalTo("UNAUTHORIZED"));
    }

    @Test
    void rejectsMultipleBearerTokens() {
        given()
                .header("Authorization", "Bearer " + "A".repeat(43) + " " + "A".repeat(43))
                .when()
                .get("/api/v1/test/identity")
                .then()
                .statusCode(401)
                .header("WWW-Authenticate", equalTo("Bearer"))
                .body("code", equalTo("UNAUTHORIZED"));
    }

    @Test
    void rejectsFortyTwoCharacterToken() {
        given()
                .header("Authorization", "Bearer " + "A".repeat(42))
                .when()
                .get("/api/v1/test/identity")
                .then()
                .statusCode(401)
                .header("WWW-Authenticate", equalTo("Bearer"))
                .body("code", equalTo("UNAUTHORIZED"));
    }

    @Test
    void rejectsFortyFourCharacterToken() {
        given()
                .header("Authorization", "Bearer " + "A".repeat(44))
                .when()
                .get("/api/v1/test/identity")
                .then()
                .statusCode(401)
                .header("WWW-Authenticate", equalTo("Bearer"))
                .body("code", equalTo("UNAUTHORIZED"));
    }

    @Test
    void rejectsBasicAuthorization() {
        given()
                .header("Authorization", "Basic xyz")
                .when()
                .get("/api/v1/test/identity")
                .then()
                .statusCode(401)
                .header("WWW-Authenticate", equalTo("Bearer"))
                .body("code", equalTo("UNAUTHORIZED"));
    }

    @Test
    void allowsDeviceRegistrationWithoutAuthorization() {
        given()
                .contentType("application/json")
                .body("{\"name\":\"Open registration\",\"platform\":\"ANDROID\"}")
                .when()
                .post("/api/v1/devices")
                .then()
                .statusCode(201);
    }

    @Test
    void allowsReadinessHealthWithoutAuthorization() {
        given()
                .when()
                .get("/q/health/ready")
                .then()
                .statusCode(200);
    }

    @Test
    void returnsSharedForbiddenBodyForInsufficientRole() {
        RegisteredCredentials credentials = registerDevice("Forbidden role device");

        given()
                .header("Authorization", "Bearer " + credentials.token())
                .when()
                .get("/api/v1/test/forbidden")
                .then()
                .statusCode(403)
                .body("code", equalTo("FORBIDDEN"))
                .body("details", empty());
    }

    @Test
    void reportsStatusForMalformedBearerOnOpenRegistration() {
        Response response = given()
                .header("Authorization", "Bearer invalid")
                .contentType("application/json")
                .body("{\"name\":\"Malformed bearer registration\",\"platform\":\"ANDROID\"}")
                .when()
                .post("/api/v1/devices");

        assertThat(response.statusCode()).isEqualTo(401);
    }

    private RegisteredCredentials registerDevice(String name) {
        Response response = given()
                .contentType("application/json")
                .body("{\"name\":\"" + name + "\",\"platform\":\"ANDROID\"}")
                .when()
                .post("/api/v1/devices")
                .then()
                .statusCode(201)
                .extract()
                .response();
        return new RegisteredCredentials(
                response.jsonPath().getString("deviceId"),
                response.jsonPath().getString("deviceToken"));
    }

    private void assertUnauthorizedResponse(Response response) {
        response.then()
                .statusCode(401)
                .header("WWW-Authenticate", equalTo("Bearer"))
                .contentType("application/json")
                .body("code", equalTo("UNAUTHORIZED"))
                .body("details", empty());
    }

    private record RegisteredCredentials(String deviceId, String token) {
    }
}
