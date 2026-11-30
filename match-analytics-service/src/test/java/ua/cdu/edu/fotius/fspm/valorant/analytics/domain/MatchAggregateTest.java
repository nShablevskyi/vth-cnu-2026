package ua.cdu.edu.fotius.fspm.valorant.analytics.domain;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ua.cdu.edu.fotius.fspm.valorant.analytics.domain.exception.DomainException;
import ua.cdu.edu.fotius.fspm.valorant.analytics.domain.model.Match;
import ua.cdu.edu.fotius.fspm.valorant.analytics.domain.model.MatchResult;
import ua.cdu.edu.fotius.fspm.valorant.analytics.domain.model.PlayerPerformance;
import ua.cdu.edu.fotius.fspm.valorant.analytics.domain.model.RatingChange;

/** Чисті unit-тести агрегату Match: без Micronaut, БД і мережі. */
class MatchAggregateTest {

    private final PlayerPerformance perf = new PlayerPerformance("p-001", 22, 12, 5, 310, false);
    private final RatingChange rating = new RatingChange(25, "PROMOTED");

    @Test
    @DisplayName("GIVEN valid data WHEN record THEN match created with generated id")
    void validMatchIsRecorded() {
        Match m = Match.record("r-101", "Ascent", MatchResult.WIN, 5, perf, rating);
        assertNotNull(m.getId());
        assertEquals("r-101", m.getRosterId());
        assertEquals(MatchResult.WIN, m.getResult());
        assertEquals(25, m.getRatingChange().deltaRR());
    }

    @Test
    @DisplayName("GIVEN blank rosterId WHEN record THEN DomainException")
    void blankRosterIdRejected() {
        var ex = assertThrows(DomainException.class, () -> Match.record(" ", "Ascent", MatchResult.WIN, 5, perf, rating));
        assertEquals("INVALID_ROSTER_ID", ex.getCode());
    }

    @Test
    @DisplayName("GIVEN negative round margin WHEN record THEN DomainException")
    void negativeRoundMarginRejected() {
        assertThrows(DomainException.class, () -> Match.record("r-101", "Ascent", MatchResult.LOSS, -1, perf, rating));
    }

    @Test
    @DisplayName("GIVEN negative kills WHEN PlayerPerformance created THEN DomainException")
    void negativeStatsRejected() {
        var ex = assertThrows(DomainException.class, () -> new PlayerPerformance("p-001", -1, 0, 0, 0, false));
        assertEquals("INVALID_STATS", ex.getCode());
    }

    @Test
    @DisplayName("GIVEN isWin flag WHEN MatchResult.of THEN WIN/LOSS")
    void matchResultFromFlag() {
        assertEquals(MatchResult.WIN, MatchResult.of(true));
        assertEquals(MatchResult.LOSS, MatchResult.of(false));
    }
}
