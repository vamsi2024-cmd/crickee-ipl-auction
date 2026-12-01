package com.crickee.fantasy;

import com.crickee.model.PlayerMatchPerformance;
import org.springframework.stereotype.Component;

/**
 * T20 / IPL fantasy bowling scoring rules:
 * - +25 per wicket, +12 per maiden over
 * - Haul bonuses: +4 for 3W, +8 for 4W, +16 for 5W+
 * - Economy rate bonus/penalty (min 2 overs bowled)
 */
@Component
public class BowlingScoringRule implements ScoringRule {

    @Override
    public String getCategoryName() {
        return "BOWLING";
    }

    @Override
    public double calculatePoints(PlayerMatchPerformance perf) {
        double points = 0.0;
        int wickets = perf.getWicketsTaken();

        points += wickets * 25.0;
        points += perf.getMaidens() * 12.0;

        if (wickets >= 5) {
            points += 16.0;
        } else if (wickets >= 4) {
            points += 8.0;
        } else if (wickets >= 3) {
            points += 4.0;
        }

        double overs = perf.getOversBowled();
        if (overs >= 2.0) {
            double economy = perf.getRunsConceded() / overs;
            if (economy < 5.0) {
                points += 6.0;
            } else if (economy < 6.0) {
                points += 4.0;
            } else if (economy <= 7.0) {
                points += 2.0;
            } else if (economy > 12.0) {
                points -= 6.0;
            } else if (economy > 11.0) {
                points -= 4.0;
            } else if (economy >= 10.0) {
                points -= 2.0;
            }
        }

        return points;
    }
}
