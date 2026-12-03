package ua.cdu.edu.fotius.fspm.valorant.analytics.domain.model;

import java.util.Objects;

import ua.cdu.edu.fotius.fspm.valorant.analytics.domain.exception.DomainException;

/**
 * Aggregate Root контексту Match History: зафіксований результат одного матчу ростеру.
 * Створюється лише через {@link #record}, тому неповний або некоректний матч
 * не може потрапити в репозиторій.
 */
public final class Match {

    private final MatchId id;
    private final RosterId rosterId;
    private final String mapName;
    private final MatchResult result;
    private final int roundMargin;
    private final PlayerPerformance performance;
    private final RatingChange ratingChange;

    private Match(MatchId id, RosterId rosterId, String mapName, MatchResult result, int roundMargin,
                  PlayerPerformance performance, RatingChange ratingChange) {
        this.id = id;
        this.rosterId = rosterId;
        this.mapName = mapName;
        this.result = result;
        this.roundMargin = roundMargin;
        this.performance = performance;
        this.ratingChange = ratingChange;
    }

    public static Match record(RosterId rosterId, String mapName, MatchResult result, int roundMargin,
                               PlayerPerformance performance, RatingChange ratingChange) {
        if (rosterId == null) {
            throw new DomainException("INVALID_ROSTER_ID", "rosterId cannot be null");
        }
        if (mapName == null || mapName.isBlank()) {
            throw new DomainException("INVALID_MAP", "mapName cannot be null or blank");
        }
        if (roundMargin < 0) {
            throw new DomainException("INVALID_ROUND_MARGIN", "roundMargin must be non-negative");
        }
        return new Match(MatchId.generate(), rosterId, mapName.trim(),
            Objects.requireNonNull(result), roundMargin,
            Objects.requireNonNull(performance), Objects.requireNonNull(ratingChange));
    }

    public MatchId getId() { return id; }
    public RosterId getRosterId() { return rosterId; }
    public String getMapName() { return mapName; }
    public MatchResult getResult() { return result; }
    public int getRoundMargin() { return roundMargin; }
    public PlayerPerformance getPerformance() { return performance; }
    public RatingChange getRatingChange() { return ratingChange; }
}
