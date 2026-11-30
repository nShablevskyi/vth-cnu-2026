package ua.cdu.edu.fotius.fspm.valorant.analytics.domain.model;

import java.util.Objects;
import java.util.UUID;

import ua.cdu.edu.fotius.fspm.valorant.analytics.domain.exception.DomainException;

/**
 * Aggregate Root контексту Match History: зафіксований результат одного матчу ростеру.
 * Створюється лише через {@link #record}, тому неповний або некоректний матч
 * не може потрапити в репозиторій.
 */
public final class Match {

    private final String id;
    private final String rosterId;
    private final String mapName;
    private final MatchResult result;
    private final int roundMargin;
    private final PlayerPerformance performance;
    private final RatingChange ratingChange;

    private Match(String id, String rosterId, String mapName, MatchResult result, int roundMargin,
                  PlayerPerformance performance, RatingChange ratingChange) {
        this.id = id;
        this.rosterId = rosterId;
        this.mapName = mapName;
        this.result = result;
        this.roundMargin = roundMargin;
        this.performance = performance;
        this.ratingChange = ratingChange;
    }

    public static Match record(String rosterId, String mapName, MatchResult result, int roundMargin,
                               PlayerPerformance performance, RatingChange ratingChange) {
        if (rosterId == null || rosterId.isBlank()) {
            throw new DomainException("INVALID_ROSTER_ID", "rosterId cannot be null or blank");
        }
        if (mapName == null || mapName.isBlank()) {
            throw new DomainException("INVALID_MAP", "mapName cannot be null or blank");
        }
        if (roundMargin < 0) {
            throw new DomainException("INVALID_ROUND_MARGIN", "roundMargin must be non-negative");
        }
        return new Match(UUID.randomUUID().toString(), rosterId.trim(), mapName.trim(),
            Objects.requireNonNull(result), roundMargin,
            Objects.requireNonNull(performance), Objects.requireNonNull(ratingChange));
    }

    public String getId() { return id; }
    public String getRosterId() { return rosterId; }
    public String getMapName() { return mapName; }
    public MatchResult getResult() { return result; }
    public int getRoundMargin() { return roundMargin; }
    public PlayerPerformance getPerformance() { return performance; }
    public RatingChange getRatingChange() { return ratingChange; }
}
