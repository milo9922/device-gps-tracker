package com.github.milo9922.gpstracker.ingest.location.api;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;

@QuarkusTest
class LocationResourceTest {
    private static final String BATCH = """
            {"points":[
              {"timestamp":"2024-12-12T10:15:30.123456Z","latitude":51.2465,"longitude":22.5684},
              {"timestamp":"2024-12-12T10:15:31.654321Z","latitude":51.2466,"longitude":22.5685}
            ]}
            """;
    private static final String FAR_FUTURE_TIMESTAMP = "9999-12-31T23:59:59Z";

    @Test
    void persistsBatchAndReturnsThePointWithTheGreatestTimestamp() {
        RegisteredCredentials credentials = registerDevice();

        postBatch(credentials, BATCH)
                .then()
                .statusCode(200)
                .body("acceptedPoints", equalTo(2));

        given()
                .header("Authorization", credentials.authorization())
                .when()
                .get(locationPath(credentials.deviceId()))
                .then()
                .statusCode(200)
                .body("deviceId", equalTo(credentials.deviceId()))
                .body("timestamp", equalTo("2024-12-12T10:15:31.654321Z"))
                .body("latitude", equalTo(51.2466f))
                .body("longitude", equalTo(22.5685f));
    }

    @Test
    void returnsNotFoundWhenDeviceHasNoRecordedPosition() {
        RegisteredCredentials credentials = registerDevice();

        given()
                .header("Authorization", credentials.authorization())
                .when()
                .get(locationPath(credentials.deviceId()))
                .then()
                .statusCode(404)
                .body("code", equalTo("LOCATION_NOT_FOUND"));
    }

    @Test
    void rejectsLocationBatchWithoutToken() {
        given()
                .contentType("application/json")
                .body(BATCH)
                .when()
                .post(locationPath(UUID.randomUUID()))
                .then()
                .statusCode(401)
                .body("code", equalTo("UNAUTHORIZED"));
    }

    @Test
    void rejectsLocationBatchForAnotherDevice() {
        RegisteredCredentials credentials = registerDevice();

        given()
                .header("Authorization", credentials.authorization())
                .contentType("application/json")
                .body(BATCH)
                .when()
                .post(locationPath(UUID.randomUUID()))
                .then()
                .statusCode(403)
                .body("code", equalTo("FORBIDDEN"));
    }

    @Test
    void rejectsLatitudeAboveNinety() {
        rejectsInvalidBatch("{\"points\":[{\"timestamp\":\"2024-12-12T10:15:30Z\",\"latitude\":91,\"longitude\":0}]}");
    }

    @Test
    void rejectsLongitudeBelowMinusOneHundredEighty() {
        rejectsInvalidBatch("{\"points\":[{\"timestamp\":\"2024-12-12T10:15:30Z\",\"latitude\":0,\"longitude\":-181}]}");
    }

    @Test
    void rejectsMissingTimestamp() {
        rejectsInvalidBatch("{\"points\":[{\"latitude\":0,\"longitude\":0}]}");
    }

    @Test
    void rejectsEmptyPoints() {
        rejectsInvalidBatch("{\"points\":[]}");
    }

    @Test
    void rejectsBatchAboveMaximum() {
        rejectsInvalidBatch("""
                {"points":[
                  {"timestamp":"2024-12-12T10:15:30Z","latitude":0,"longitude":0},
                  {"timestamp":"2024-12-12T10:15:31Z","latitude":0,"longitude":0},
                  {"timestamp":"2024-12-12T10:15:32Z","latitude":0,"longitude":0},
                  {"timestamp":"2024-12-12T10:15:33Z","latitude":0,"longitude":0}
                ]}
                """);
    }

    @Test
    void rejectsTimestampBeyondFutureSkew() {
        String batch = """
                {"points":[{"timestamp":"%s","latitude":0,"longitude":0}]}
                """.formatted(FAR_FUTURE_TIMESTAMP);
        rejectsInvalidBatch(batch);
    }

    @Test
    void rejectsMalformedJson() {
        RegisteredCredentials credentials = registerDevice();
        Response response = postBatch(credentials, "{");

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(response.jsonPath().getString("code")).isEqualTo("MALFORMED_REQUEST");
    }

    private void rejectsInvalidBatch(String body) {
        RegisteredCredentials credentials = registerDevice();

        postBatch(credentials, body)
                .then()
                .statusCode(400)
                .body("code", equalTo("VALIDATION_FAILED"));
    }

    private Response postBatch(RegisteredCredentials credentials, String requestBody) {
        return given()
                .header("Authorization", credentials.authorization())
                .contentType("application/json")
                .body(requestBody)
                .when()
                .post(locationPath(credentials.deviceId()));
    }

    private RegisteredCredentials registerDevice() {
        Response response = given()
                .contentType("application/json")
                .body("{\"name\":\"Location test device\",\"platform\":\"ANDROID\"}")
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

    private String locationPath(String deviceId) {
        return "/api/v1/devices/" + deviceId + "/location";
    }

    private String locationPath(UUID deviceId) {
        return locationPath(deviceId.toString());
    }

    private record RegisteredCredentials(String deviceId, String token) {
        private String authorization() {
            return "Bearer " + token;
        }
    }
}
