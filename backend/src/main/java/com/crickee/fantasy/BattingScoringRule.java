package com.crickee.fantasy;

import com.crickee.model.PlayerMatchPerformance;
import com.crickee.model.enums.PlayerRole;
import org.springframework.stereotype.Component;

/**
 * T20 / IPL fantasy batting scoring rules:
 * - +1 per run, +1 per four, +2 per six
 * - Milestone bonuses: +4 for 30+, +8 for 50+, +16 for 100+ (non-stacking highest tier)
 * - Duck penalty (-2) for non-bowlers dismissed on 0
 * - Strike Rate bonus/penalty (min 10 balls faced)
 */
@Component
public class BattingScoringRule implements ScoringRule {

    @Override
    public String getCategoryName() {
        return "BATTING";
    }

    @Override
    public double calculatePoints(PlayerMatchPerformance perf) {
        double points = 0.0;
        int runs = perf.getRunsScored();
        int balls = perf.getBallsFaced();

        points += runs;
        points += perf.getFours();
        points += perf.getSixes() * 2.0;

        if (runs >= 100) {
            points += 16.0;
        } else if (runs >= 50) {
            points += 8.0;
        } else if (runs >= 30) {
            points += 4.0;
        }

        if (runs == 0 && perf.isDismissed() && perf.getPlayer() != null
                && perf.getPlayer().getRole() != PlayerRole.BOWLER) {
            points -= 2.0;
        }

        if (balls >= 10) {
            double strikeRate = (runs * 100.0) / balls;
            if (strikeRate > 170.0) {
                points += 6.0;
            } else if (strikeRate > 150.0) {
                points += 4.0;
            } else if (strikeRate >= 130.0) {
                points += 2.0;
            } else if (strikeRate < 50.0) {
                points -= 6.0;
            } else if (strikeRate < 60.0) {
                points -= 4.0;
            } else if (strikeRate < 70.0) {
                points -= 2.0;
            }
        }

        return points;
    }
}
