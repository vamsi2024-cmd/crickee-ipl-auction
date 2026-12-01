package com.crickee.model.enums;

public enum PlayerSet {
    MARQUEE(1, "Marquee Set"),
    CAPPED_BATTERS(2, "Capped Batters"),
    CAPPED_ALL_ROUNDERS(3, "Capped All-Rounders"),
    CAPPED_WICKET_KEEPERS(4, "Capped Wicket-Keepers"),
    CAPPED_BOWLERS(5, "Capped Bowlers"),
    UNCAPPED(6, "Uncapped Gems");

    private final int order;
    private final String label;

    PlayerSet(int order, String label) {
        this.order = order;
        this.label = label;
    }

    public int getOrder() {
        return order;
    }

    public String getLabel() {
        return label;
    }
}
