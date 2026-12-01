package com.crickee.fantasy;

import com.crickee.model.PlayerMatchPerformance;
import com.crickee.model.SquadPlayer;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Composes all {@link ScoringRule} strategies and polymorphic {@link RoleMultiplier}
 * implementations to evaluate player & squad fantasy points.
 */
@Service
public class FantasyPointCalculator {

    public static final double PLAYING_XI_BONUS = 4.0;

    private final List<ScoringRule> scoringRules;

    public FantasyPointCalculator(List<ScoringRule> scoringRules) {
        this.scoringRules = scoringRules;
    }

    public double calculateBasePoints(PlayerMatchPerformance performance) {
        double total = PLAYING_XI_BONUS;
        for (ScoringRule rule : scoringRules) {
            total += rule.calculatePoints(performance);
        }
        return Math.round(total * 10.0) / 10.0;
    }

    public double calculateEffectivePoints(PlayerMatchPerformance performance, SquadPlayer squadPlayer) {
        double basePoints = calculateBasePoints(performance);
        RoleMultiplier multiplier = RoleMultiplier.forSquadPlayer(squadPlayer);
        return multiplier.apply(basePoints);
    }

    public double applyRoleMultiplier(double basePoints, SquadPlayer squadPlayer) {
        return RoleMultiplier.forSquadPlayer(squadPlayer).apply(basePoints);
    }
}
