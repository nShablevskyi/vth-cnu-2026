package ua.cdu.edu.fotius.fspm.valorant.rank.infrastructure.rest;

import io.micronaut.http.HttpResponse;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.serde.annotation.Serdeable;

/**
 * Liveness probe: GET /api/v1/health (contract: open-api/openapi.yaml).
 * rank-calculator-service is stateless (no database), so "UP" means the JVM serves HTTP.
 */
@Controller("/api/v1/health")
public class HealthController {

    static final String SERVICE_NAME = "rank-calculator-service";

    @Serdeable
    public record HealthDto(String status, String service) {}

    @Get
    public HttpResponse<HealthDto> health() {
        return HttpResponse.ok(new HealthDto("UP", SERVICE_NAME));
    }
}
