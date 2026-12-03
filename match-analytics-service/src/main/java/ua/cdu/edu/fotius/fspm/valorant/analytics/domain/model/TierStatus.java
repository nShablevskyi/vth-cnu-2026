package ua.cdu.edu.fotius.fspm.valorant.analytics.domain.model;

import ua.cdu.edu.fotius.fspm.valorant.analytics.domain.exception.DomainException;

/** Зміна рангу гравця за матч (значення, які повертає rank-calculator-service). */
public enum TierStatus {
    PROMOTED, MAINTAINED, DEMOTED;

    public static TierStatus from(String value) {
        if (value == null || value.isBlank()) {
            throw new DomainException("INVALID_TIER_STATUS", "tierStatus cannot be null or blank");
        }
        try {
            return TierStatus.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new DomainException("INVALID_TIER_STATUS", "Unknown tierStatus: " + value);
        }
    }
}
