package ua.cdu.edu.fotius.fspm.valorant.analytics.application;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import ua.cdu.edu.fotius.fspm.valorant.analytics.application.port.RatingPort;
import ua.cdu.edu.fotius.fspm.valorant.analytics.application.port.RosterPort;
import ua.cdu.edu.fotius.fspm.valorant.analytics.domain.exception.DomainException;
import ua.cdu.edu.fotius.fspm.valorant.analytics.domain.model.Match;
import ua.cdu.edu.fotius.fspm.valorant.analytics.domain.model.MatchHistoryEntry;
import ua.cdu.edu.fotius.fspm.valorant.analytics.domain.model.MatchResult;
import ua.cdu.edu.fotius.fspm.valorant.analytics.domain.model.PlayerId;
import ua.cdu.edu.fotius.fspm.valorant.analytics.domain.model.RatingChange;
import ua.cdu.edu.fotius.fspm.valorant.analytics.domain.repository.MatchRepository;

/**
 * Оркестрація use cases контексту Match History (за зразком RosterApplicationService).
 * Залежить лише від портів, тому не знає ні про HTTP-клієнти, ні про SQL.
 */
@Singleton
public class MatchApplicationService {

    private static final Logger log = LoggerFactory.getLogger(MatchApplicationService.class);

    private final MatchRepository matchRepository;
    private final RosterPort rosterPort;
    private final RatingPort ratingPort;

    @Inject
    public MatchApplicationService(MatchRepository matchRepository, RosterPort rosterPort, RatingPort ratingPort) {
        this.matchRepository = matchRepository;
        this.rosterPort = rosterPort;
        this.ratingPort = ratingPort;
    }

    /**
     * Фіксує матч: перевірка ростеру → розрахунок RR → архівація ростеру → збереження.
     * Якщо збереження не вдалося, ростер повертається з ARCHIVED (компенсація).
     */
    public Match submitMatch(SubmitMatchCommand cmd, String bearerToken) {
        // 1. Fail-fast: матч можна зафіксувати лише для LOCKED ростеру
        String status = rosterPort.getStatus(cmd.rosterId(), bearerToken);
        if ("ARCHIVED".equals(status)) {
            throw new DomainException("CONFLICT_ALREADY_SUBMITTED",
                "Match already submitted for roster " + cmd.rosterId().value());
        }
        if (!"LOCKED".equals(status)) {
            throw new DomainException("ROSTER_NOT_LOCKED",
                "Roster must be LOCKED before match submission (current status: " + status + ")");
        }

        // 2. Розрахунок рейтингу у rank-calculator-service
        MatchResult result = MatchResult.of(cmd.isWin());
        RatingChange rating = ratingPort.calculate(result, cmd.roundMargin(), cmd.performance());
        log.info("Rank calc for roster {}: deltaRR={}, tierStatus={}", cmd.rosterId(), rating.deltaRR(), rating.tierStatus());

        Match match = Match.record(cmd.rosterId(), cmd.mapName(), result, cmd.roundMargin(), cmd.performance(), rating);

        // 3. Архівація ростеру ДО запису в БД: якщо вона не вдасться, матч не зберігається
        rosterPort.archive(cmd.rosterId(), bearerToken);

        // 4. Збереження; у разі збою — компенсуюча дія (unarchive)
        try {
            matchRepository.save(match);
        } catch (RuntimeException e) {
            log.warn("Failed to persist match for roster {}: {}", cmd.rosterId(), e.getMessage());
            try {
                rosterPort.unarchive(cmd.rosterId(), bearerToken);
                log.info("Compensated: roster {} unarchived", cmd.rosterId());
            } catch (RuntimeException compensationError) {
                log.warn("Compensation failed for roster {}: {}", cmd.rosterId(), compensationError.getMessage());
            }
            throw new DomainException("PERSISTENCE_FAILED", "Failed to save match for roster " + cmd.rosterId().value());
        }
        return match;
    }

    public List<MatchHistoryEntry> getHistory(PlayerId playerId) {
        return matchRepository.findHistoryByPlayer(playerId);
    }
}
