package ua.cdu.edu.fotius.fspm.valorant.rank;

import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@MicronautTest
class HealthControllerTest {

    @Inject
    @Client("/")
    HttpClient client;

    @Test
    @DisplayName("WHEN GET /api/v1/health without a token THEN 200 OK with status UP")
    void testHealthReturns200() {
        var res = client.toBlocking().exchange(HttpRequest.GET("/api/v1/health"), String.class);

        assertEquals(HttpStatus.OK, res.getStatus());
        String body = res.body();
        assertTrue(body.contains("\"status\":\"UP\""), body);
        assertTrue(body.contains("\"service\":\"rank-calculator-service\""), body);
        assertFalse(body.contains("\"database\""), "stateless service has no database: " + body);
    }
}
