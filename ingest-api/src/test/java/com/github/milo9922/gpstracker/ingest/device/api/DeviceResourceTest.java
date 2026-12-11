package com.github.milo9922.gpstracker.ingest.device.api;

import com.github.milo9922.gpstracker.ingest.device.infrastructure.DeviceEntity;
import com.github.milo9922.gpstracker.ingest.device.infrastructure.PanacheDeviceRepository;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@QuarkusTest
class DeviceResourceTest {
    @Inject
    PanacheDeviceRepository repository;

    @Test
    void registersValidDevice() {
        Response response = given()
                .contentType("application/json")
                .body("{\"name\":\"Pixel 8\",\"platform\":\"ANDROID\"}")
                .when()
                .post("/api/v1/devices");

        assertEquals(201, response.getStatusCode());
        assertNotNull(response.jsonPath().getString("deviceId"));
        assertEquals(43, response.jsonPath().getString("deviceToken").length());
        assertNotNull(response.jsonPath().getString("registeredAt"));
    }

    @Test
    void rejectsBlankDeviceName() {
        given()
                .contentType("application/json")
                .body("{\"name\":\" \",\"platform\":\"ANDROID\"}")
                .when()
                .post("/api/v1/devices")
                .then()
                .statusCode(400);
    }

    @Test
    void rejectsDeviceNameOverOneHundredCharacters() {
        given()
                .contentType("application/json")
                .body("{\"name\":\"" + "a".repeat(101) + "\",\"platform\":\"ANDROID\"}")
                .when()
                .post("/api/v1/devices")
                .then()
                .statusCode(400);
    }

    @Test
    void rejectsMissingPlatform() {
        given()
                .contentType("application/json")
                .body("{\"name\":\"Pixel 8\"}")
                .when()
                .post("/api/v1/devices")
                .then()
                .statusCode(400);
    }

    @Test
    void rejectsUnknownPlatform() {
        given()
                .contentType("application/json")
                .body("{\"name\":\"Pixel 8\",\"platform\":\"WINDOWS\"}")
                .when()
                .post("/api/v1/devices")
                .then()
                .statusCode(400);
    }

    @Test
    void returnsDifferentIdsAndTokensForTwoRegistrations() {
        io.restassured.response.Response first = given()
                .contentType("application/json")
                .body("{\"name\":\"First\",\"platform\":\"ANDROID\"}")
                .post("/api/v1/devices");
        io.restassured.response.Response second = given()
                .contentType("application/json")
                .body("{\"name\":\"Second\",\"platform\":\"IOS\"}")
                .post("/api/v1/devices");
        String firstId = first.jsonPath().getString("deviceId");
        String firstToken = first.jsonPath().getString("deviceToken");
        String secondId = second.jsonPath().getString("deviceId");
        String secondToken = second.jsonPath().getString("deviceToken");

        assertNotEquals(firstId, secondId);
        assertNotEquals(firstToken, secondToken);
    }

    @Test
    void storesHashInsteadOfReturnedToken() {
        io.restassured.response.Response response = given()
                .contentType("application/json")
                .body("{\"name\":\"Pixel 8\",\"platform\":\"ANDROID\"}")
                .post("/api/v1/devices");
        UUID deviceId = UUID.fromString(response.jsonPath().getString("deviceId"));
        String returnedToken = response.jsonPath().getString("deviceToken");

        DeviceEntity entity = repository.findById(deviceId);

        assertNotNull(entity);
        assertNotEquals(returnedToken, entity.getTokenHash());
    }
}
