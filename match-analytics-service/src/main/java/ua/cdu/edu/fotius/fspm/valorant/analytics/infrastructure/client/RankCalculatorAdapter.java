package ua.cdu.edu.fotius.fspm.valorant.analytics.infrastructure.client;

import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import ua.cdu.edu.fotius.fspm.valorant.analytics.application.port.RatingPort;
import ua.cdu.edu.fotius.fspm.valorant.analytics.domain.model.MatchResult;
import ua.cdu.edu.fotius.fspm.valorant.analytics.domain.model.PlayerPerformance;
import ua.cdu.edu.fotius.fspm.valorant.analytics.domain.model.RatingChange;
import ua.cdu.edu.fotius.fspm.valorant.analytics.domain.model.TierStatus;

/** Адаптер порту RatingPort: виклик POST /internal/v1/calculate-rating у rank-calculator-service. */
@Singleton
public class RankCalculatorAdapter implements RatingPort {

    private final RankCalculatorClient client;

    @Inject
    public RankCalculatorAdapter(RankCalculatorClient client) {
        this.client = client;
    }

    @Override
    public RatingChange calculate(MatchResult result, int roundMargin, PlayerPerformance p) {
        var res = client.calculateRating(new RankCalculatorClient.RankCalculationRequest(
            result == MatchResult.WIN, roundMargin, p.kills(), p.deaths(), p.assists(), p.combatScore(), p.afk()));
        return new RatingChange(res.deltaRR(), TierStatus.from(res.tierStatus()));
    }
}
