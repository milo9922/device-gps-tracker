package com.github.milo9922.gpstracker.ingest.device.api;

import com.github.milo9922.gpstracker.ingest.device.infrastructure.DeviceEntity;
import com.github.milo9922.gpstracker.ingest.device.infrastructure.PanacheDeviceRepository;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
                .statusCode(400)
                .body("code", equalTo("VALIDATION_FAILED"))
                .body("details.field", hasItem("name"));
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
        Response first = given()
                .contentType("application/json")
                .body("{\"name\":\"First\",\"platform\":\"ANDROID\"}")
                .post("/api/v1/devices");
        Response second = given()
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
        Response response = given()
                .contentType("application/json")
                .body("{\"name\":\"Pixel 8\",\"platform\":\"ANDROID\"}")
                .post("/api/v1/devices");
        UUID deviceId = UUID.fromString(response.jsonPath().getString("deviceId"));
        String returnedToken = response.jsonPath().getString("deviceToken");

        DeviceEntity entity = repository.findById(deviceId);

        assertNotNull(entity);
        assertNotEquals(returnedToken, entity.getTokenHash());
    }

    @Test
    void returnsRegisteredDeviceDetailsWithoutItsToken() {
        Response registration = registerDevice("Device details");
        String deviceId = registration.jsonPath().getString("deviceId");
        String deviceToken = registration.jsonPath().getString("deviceToken");

        Response details = given()
                .header("Authorization", "Bearer " + deviceToken)
                .when()
                .get("/api/v1/devices/" + deviceId);

        assertEquals(200, details.getStatusCode());
        assertEquals(deviceId, details.jsonPath().getString("deviceId"));
        assertEquals("Device details", details.jsonPath().getString("name"));
        assertEquals("ANDROID", details.jsonPath().getString("platform"));
        assertNotNull(details.jsonPath().getString("registeredAt"));
        assertEquals(Set.of("deviceId", "name", "platform", "registeredAt"),
                details.jsonPath().getMap("$").keySet());
    }

    @Test
    void returnsNotFoundForUnknownDeviceId() {
        String deviceToken = registerDevice("Unknown device lookup")
                .jsonPath()
                .getString("deviceToken");

        given()
                .header("Authorization", "Bearer " + deviceToken)
                .when()
                .get("/api/v1/devices/" + UUID.randomUUID())
                .then()
                .statusCode(404);
    }

    @Test
    void usesDefaultPageSizeWhenListingDevices() {
        Response firstRegistration = registerDevice("Default page device 0");
        for (int deviceNumber = 1; deviceNumber < 51; deviceNumber++) {
            registerDevice("Default page device " + deviceNumber);
        }

        given()
                .header("Authorization", bearerToken(firstRegistration))
                .when()
                .get("/api/v1/devices")
                .then()
                .statusCode(200)
                .body("items.size()", org.hamcrest.Matchers.is(50))
                .body("hasNext", org.hamcrest.Matchers.is(true));
    }

    @Test
    void returnsCursorWhenMoreDevicesExist() {
        Response firstRegistration = registerDevice("First page item");
        registerDevice("Second page item");

        Response response = given()
                .header("Authorization", bearerToken(firstRegistration))
                .queryParam("size", 1)
                .when()
                .get("/api/v1/devices");

        assertEquals(1, response.jsonPath().getList("items").size());
        assertTrue(response.jsonPath().getBoolean("hasNext"));
        assertNotNull(response.jsonPath().getString("nextCursor"));
        assertNotEquals("", response.jsonPath().getString("nextCursor"));
    }

    @Test
    void continuesListingAfterCursorWithoutRepeatingDevices() {
        Response firstRegistration = registerDevice("Cursor first device");
        registerDevice("Cursor second device");

        Response firstPage = given()
                .header("Authorization", bearerToken(firstRegistration))
                .queryParam("size", 1)
                .when()
                .get("/api/v1/devices");
        String firstDeviceId = firstPage.jsonPath().getString("items[0].deviceId");
        String nextCursor = firstPage.jsonPath().getString("nextCursor");
        registerDevice("Device registered between cursor pages");
        Response secondPage = given()
                .header("Authorization", bearerToken(firstRegistration))
                .queryParam("size", 1)
                .queryParam("cursor", nextCursor)
                .when()
                .get("/api/v1/devices");

        String secondDeviceId = secondPage.jsonPath().getString("items[0].deviceId");

        assertNotEquals(firstDeviceId, secondDeviceId);
    }

    @Test
    void returnsEmptyCursorWhenNoMoreDevicesExist() {
        Response registration = registerDevice("Last cursor device");

        Response response = given()
                .header("Authorization", bearerToken(registration))
                .queryParam("size", 100)
                .when()
                .get("/api/v1/devices");

        assertFalse(response.jsonPath().getBoolean("hasNext"));
        assertEquals("", response.jsonPath().getString("nextCursor"));
    }

    @Test
    void exposesOnlyDeviceSummaryFieldsInList() {
        Response registration = registerDevice("Listed device");

        Map<String, Object> item = given()
                .header("Authorization", bearerToken(registration))
                .queryParam("size", 1)
                .when()
                .get("/api/v1/devices")
                .then()
                .statusCode(200)
                .extract()
                .jsonPath()
                .getMap("items[0]");

        assertEquals(Set.of("deviceId", "name", "platform", "registeredAt"), item.keySet());
    }

    @Test
    void rejectsMalformedCursor() {
        String deviceToken = registerDevice("Malformed cursor lookup")
                .jsonPath()
                .getString("deviceToken");

        given()
                .header("Authorization", "Bearer " + deviceToken)
                .queryParam("cursor", "not-a-valid-cursor")
                .when()
                .get("/api/v1/devices")
                .then()
                .statusCode(400);
    }

    @Test
    void rejectsPageSizeAboveOneHundred() {
        String deviceToken = registerDevice("Oversized page lookup")
                .jsonPath()
                .getString("deviceToken");

        given()
                .header("Authorization", "Bearer " + deviceToken)
                .queryParam("size", 101)
                .when()
                .get("/api/v1/devices")
                .then()
                .statusCode(400);
    }

    private Response registerDevice(String name) {
        return given()
                .contentType("application/json")
                .body("{\"name\":\"" + name + "\",\"platform\":\"ANDROID\"}")
                .when()
                .post("/api/v1/devices")
                .then()
                .statusCode(201)
                .extract()
                .response();
    }

    private String bearerToken(Response registration) {
        return "Bearer " + registration.jsonPath().getString("deviceToken");
    }
}
