package com.crickee.fantasy;

public final class RegularPlayerMultiplier implements RoleMultiplier {
    @Override
    public double getFactor() {
        return 1.0;
    }

    @Override
    public String getLabel() {
        return "PLAYER (1x)";
    }
}
