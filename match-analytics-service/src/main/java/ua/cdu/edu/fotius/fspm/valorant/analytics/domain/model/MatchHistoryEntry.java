package ua.cdu.edu.fotius.fspm.valorant.analytics.domain.model;

/** Read model: один рядок історії матчів гравця. */
public record MatchHistoryEntry(MatchId matchId, String mapName, MatchResult result, int deltaRR, TierStatus tierStatus) {}
