package com.crickee.fantasy;

import com.crickee.model.PlayerMatchPerformance;

/**
 * Strategy interface for modular OOP fantasy cricket point scoring rules.
 */
public interface ScoringRule {
    String getCategoryName();
    double calculatePoints(PlayerMatchPerformance performance);
}
