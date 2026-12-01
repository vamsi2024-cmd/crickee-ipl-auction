package com.crickee.fantasy;

public final class CaptainMultiplier implements RoleMultiplier {
    @Override
    public double getFactor() {
        return 2.0;
    }

    @Override
    public String getLabel() {
        return "CAPTAIN (2x)";
    }
}
