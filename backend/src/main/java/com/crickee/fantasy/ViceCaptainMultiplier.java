package com.crickee.fantasy;

public final class ViceCaptainMultiplier implements RoleMultiplier {
    @Override
    public double getFactor() {
        return 1.5;
    }

    @Override
    public String getLabel() {
        return "VICE-CAPTAIN (1.5x)";
    }
}
