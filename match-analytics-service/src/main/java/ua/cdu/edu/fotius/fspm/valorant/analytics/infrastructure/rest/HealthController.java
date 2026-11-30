package ua.cdu.edu.fotius.fspm.valorant.analytics.infrastructure.rest;

import io.micronaut.core.annotation.Nullable;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.serde.annotation.Serdeable;
import org.jdbi.v3.core.Jdbi;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Liveness/readiness probe: GET /api/v1/health (contract: open-api/openapi.yaml).
 * Public endpoint (no JWT) — used by frontend prewarmCloudServices() and by curl/monitoring.
 * Readiness part: runs SELECT 1 against PostgreSQL; if the DB is unreachable the service
 * answers 503 so a load balancer / Cloud Run does not route traffic to it.
 */
@Controller("/api/v1/health")
public class HealthController {

    private static final Logger log = LoggerFactory.getLogger(HealthController.class);
    static final String SERVICE_NAME = "match-analytics-service";

    private final Jdbi jdbi;

    public HealthController(Jdbi jdbi) {
        this.jdbi = jdbi;
    }

    @Serdeable
    public record HealthDto(String status, String service, @Nullable String database) {}

    @Get
    public HttpResponse<HealthDto> health() {
        try {
            jdbi.withHandle(h -> h.createQuery("SELECT 1").mapTo(Integer.class).one());
            return HttpResponse.ok(new HealthDto("UP", SERVICE_NAME, "UP"));
        } catch (Exception e) {
            // details go to the log only — the response never exposes internal errors
            log.error("Health check: database is not reachable: {}", e.getMessage());
            return HttpResponse.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(new HealthDto("DOWN", SERVICE_NAME, "DOWN"));
        }
    }
}
