package ua.cdu.edu.fotius.fspm.valorant.analytics.application.port;

import ua.cdu.edu.fotius.fspm.valorant.analytics.domain.model.RosterId;

/**
 * Вихідний порт до контексту Tactical Draft (roster-service).
 * Адаптер перекладає HTTP-помилки в DomainException, тому сервіс застосунку
 * працює лише з бізнес-поняттями.
 */
public interface RosterPort {

    /** Повертає поточний статус ростеру (DRAFT / LOCKED / ARCHIVED). */
    String getStatus(RosterId rosterId, String bearerToken);

    void archive(RosterId rosterId, String bearerToken);

    void unarchive(RosterId rosterId, String bearerToken);
}
