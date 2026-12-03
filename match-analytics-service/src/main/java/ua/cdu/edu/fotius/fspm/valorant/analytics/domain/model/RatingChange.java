package ua.cdu.edu.fotius.fspm.valorant.analytics.domain.model;

import ua.cdu.edu.fotius.fspm.valorant.analytics.domain.exception.DomainException;

/** Value Object: зміна рейтингу (RR) гравця, яку повернув rank-calculator-service. */
public record RatingChange(int deltaRR, TierStatus tierStatus) {
    public RatingChange {
        if (tierStatus == null) {
            throw new DomainException("INVALID_TIER_STATUS", "tierStatus cannot be null");
        }
    }
}
