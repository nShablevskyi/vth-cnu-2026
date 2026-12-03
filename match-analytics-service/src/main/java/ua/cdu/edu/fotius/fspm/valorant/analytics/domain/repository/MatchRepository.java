package ua.cdu.edu.fotius.fspm.valorant.analytics.domain.repository;

import java.util.List;

import ua.cdu.edu.fotius.fspm.valorant.analytics.domain.model.Match;
import ua.cdu.edu.fotius.fspm.valorant.analytics.domain.model.MatchHistoryEntry;
import ua.cdu.edu.fotius.fspm.valorant.analytics.domain.model.PlayerId;

/**
 * Порт (Hexagonal) для збереження матчів. Домен описує, ЩО потрібно,
 * а реалізація з SQL (JdbiMatchRepository) живе в infrastructure.
 */
public interface MatchRepository {
    void save(Match match);

    List<MatchHistoryEntry> findHistoryByPlayer(PlayerId playerId);
}
