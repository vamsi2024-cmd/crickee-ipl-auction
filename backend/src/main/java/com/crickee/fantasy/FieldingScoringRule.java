package com.crickee.fantasy;

import com.crickee.model.PlayerMatchPerformance;
import org.springframework.stereotype.Component;

/**
 * T20 / IPL fantasy fielding scoring rules:
 * - +8 per catch (+4 bonus for 3+ catches)
 * - +12 per stumping
 * - +10 per run-out
 */
@Component
public class FieldingScoringRule implements ScoringRule {

    @Override
    public String getCategoryName() {
        return "FIELDING";
    }

    @Override
    public double calculatePoints(PlayerMatchPerformance perf) {
        double points = 0.0;
        int catches = perf.getCatches();

        points += catches * 8.0;
        if (catches >= 3) {
            points += 4.0;
        }
        points += perf.getStumpings() * 12.0;
        points += perf.getRunOuts() * 10.0;

        return points;
    }
}
