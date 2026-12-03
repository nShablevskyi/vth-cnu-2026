package ua.cdu.edu.fotius.fspm.valorant.analytics.application;

import ua.cdu.edu.fotius.fspm.valorant.analytics.domain.model.PlayerPerformance;
import ua.cdu.edu.fotius.fspm.valorant.analytics.domain.model.RosterId;

/** Вхідні дані use case «зафіксувати матч» (незалежні від HTTP DTO). */
public record SubmitMatchCommand(RosterId rosterId, String mapName, boolean isWin, int roundMargin,
                                 PlayerPerformance performance) {}
