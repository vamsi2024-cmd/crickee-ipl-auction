package com.crickee.fantasy;

import com.crickee.model.SquadPlayer;

/**
 * Polymorphic multiplier hierarchy for Captain (2.0x), Vice-Captain (1.5x), and Regular (1.0x) squad members.
 */
public interface RoleMultiplier {

    double getFactor();

    String getLabel();

    default double apply(double basePoints) {
        return Math.round(basePoints * getFactor() * 10.0) / 10.0;
    }

    static RoleMultiplier forSquadPlayer(SquadPlayer squadPlayer) {
        if (squadPlayer != null && squadPlayer.isCaptain()) {
            return new CaptainMultiplier();
        }
        if (squadPlayer != null && squadPlayer.isViceCaptain()) {
            return new ViceCaptainMultiplier();
        }
        return new RegularPlayerMultiplier();
    }
}
