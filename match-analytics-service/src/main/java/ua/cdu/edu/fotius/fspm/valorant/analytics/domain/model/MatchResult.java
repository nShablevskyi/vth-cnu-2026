package ua.cdu.edu.fotius.fspm.valorant.analytics.domain.model;

/** Результат матчу з погляду ростеру. */
public enum MatchResult {
    WIN,
    LOSS;

    public static MatchResult of(boolean isWin) {
        return isWin ? WIN : LOSS;
    }
}
