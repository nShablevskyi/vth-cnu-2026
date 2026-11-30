package ua.cdu.edu.fotius.fspm.valorant.analytics.application.port;

/**
 * Вихідний порт до контексту Tactical Draft (roster-service).
 * Адаптер перекладає HTTP-помилки в DomainException, тому сервіс застосунку
 * працює лише з бізнес-поняттями.
 */
public interface RosterPort {

    /** Повертає поточний статус ростеру (DRAFT / LOCKED / ARCHIVED). */
    String getStatus(String rosterId, String bearerToken);

    void archive(String rosterId, String bearerToken);

    void unarchive(String rosterId, String bearerToken);
}
