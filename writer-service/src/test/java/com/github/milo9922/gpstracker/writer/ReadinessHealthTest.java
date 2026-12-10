package com.github.milo9922.gpstracker.writer;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;

@QuarkusTest
class ReadinessHealthTest {
    @Test
    void applicationStartsAndReadinessHealthReturnsOk() {
        given()
                .when().get("/q/health/ready")
                .then()
                .statusCode(200);
    }
}
