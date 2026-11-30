package ua.cdu.edu.fotius.fspm.valorant.analytics.application.port;

import ua.cdu.edu.fotius.fspm.valorant.analytics.domain.model.MatchResult;
import ua.cdu.edu.fotius.fspm.valorant.analytics.domain.model.PlayerPerformance;
import ua.cdu.edu.fotius.fspm.valorant.analytics.domain.model.RatingChange;

/** Вихідний порт до rank-calculator-service: розрахунок зміни рейтингу гравця. */
public interface RatingPort {
    RatingChange calculate(MatchResult result, int roundMargin, PlayerPerformance performance);
}
