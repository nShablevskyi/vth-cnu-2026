package ua.cdu.edu.fotius.fspm.valorant.analytics.domain.model;

import ua.cdu.edu.fotius.fspm.valorant.analytics.domain.exception.DomainException;

/**
 * Value Object: особиста статистика гравця в матчі.
 * Незмінний (record) і сам перевіряє свої інваріанти під час створення.
 */
public record PlayerPerformance(String playerId, int kills, int deaths, int assists, int combatScore, boolean afk) {
    public PlayerPerformance {
        if (playerId == null || playerId.isBlank()) {
            throw new DomainException("INVALID_PLAYER_ID", "playerId cannot be null or blank");
        }
        if (kills < 0 || deaths < 0 || assists < 0 || combatScore < 0) {
            throw new DomainException("INVALID_STATS", "kills, deaths, assists and combatScore must be non-negative");
        }
        playerId = playerId.trim();
    }
}
