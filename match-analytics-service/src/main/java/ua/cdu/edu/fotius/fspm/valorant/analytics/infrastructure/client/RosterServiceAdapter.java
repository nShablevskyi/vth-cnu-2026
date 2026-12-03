package ua.cdu.edu.fotius.fspm.valorant.analytics.infrastructure.client;

import ua.cdu.edu.fotius.fspm.valorant.analytics.domain.model.RosterId;

import io.micronaut.http.client.exceptions.HttpClientResponseException;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import ua.cdu.edu.fotius.fspm.valorant.analytics.application.port.RosterPort;
import ua.cdu.edu.fotius.fspm.valorant.analytics.domain.exception.DomainException;

/**
 * Адаптер порту RosterPort поверх декларативного HTTP-клієнта.
 * Тут, на межі системи, HTTP-помилки roster-service перекладаються в DomainException.
 */
@Singleton
public class RosterServiceAdapter implements RosterPort {

    private final RosterServiceClient client;

    @Inject
    public RosterServiceAdapter(RosterServiceClient client) {
        this.client = client;
    }

    @Override
    public String getStatus(RosterId rosterId, String bearerToken) {
        try {
            return client.getRoster(rosterId.value(), bearerToken).status();
        } catch (HttpClientResponseException e) {
            if (e.getStatus().getCode() == 404) {
                throw new DomainException("ROSTER_NOT_FOUND", "Roster not found for roster " + rosterId.value());
            }
            throw unavailable(rosterId, e);
        } catch (RuntimeException e) {
            throw unavailable(rosterId, e);
        }
    }

    @Override
    public void archive(RosterId rosterId, String bearerToken) {
        try {
            client.archiveRoster(rosterId.value(), bearerToken);
        } catch (HttpClientResponseException e) {
            if (e.getStatus().getCode() == 409) {
                throw new DomainException("CONFLICT_ALREADY_SUBMITTED", "Match already submitted for roster " + rosterId.value());
            }
            throw archiveFailed(rosterId, e);
        } catch (RuntimeException e) {
            throw archiveFailed(rosterId, e);
        }
    }

    @Override
    public void unarchive(RosterId rosterId, String bearerToken) {
        client.unarchiveRoster(rosterId.value(), bearerToken);
    }

    private static DomainException unavailable(RosterId rosterId, Exception e) {
        return new DomainException("ROSTER_UNAVAILABLE",
            "Could not verify roster status for roster " + rosterId.value() + ": " + e.getMessage());
    }

    private static DomainException archiveFailed(RosterId rosterId, Exception e) {
        return new DomainException("ARCHIVE_FAILED", "Failed to archive roster " + rosterId.value() + ": " + e.getMessage());
    }
}
