package com.crickee.model.enums;

public enum FranchiseCode {
    CSK("Chennai Super Kings", "#F9CD05", "#0081E9"),
    MI("Mumbai Indians", "#004BA0", "#D1AB3E"),
    RCB("Royal Challengers Bengaluru", "#EC1C24", "#1C1C1C"),
    KKR("Kolkata Knight Riders", "#3A225D", "#F2C029"),
    SRH("Sunrisers Hyderabad", "#FF822A", "#1C1C1C"),
    RR("Rajasthan Royals", "#EA1A85", "#254AA5"),
    DC("Delhi Capitals", "#0078BC", "#EF1B23"),
    PBKS("Punjab Kings", "#ED1B24", "#DCDDDF"),
    GT("Gujarat Titans", "#1B2133", "#DBBE6E"),
    LSG("Lucknow Super Giants", "#0057E2", "#FF6B00");

    private final String fullName;
    private final String primaryColor;
    private final String secondaryColor;

    FranchiseCode(String fullName, String primaryColor, String secondaryColor) {
        this.fullName = fullName;
        this.primaryColor = primaryColor;
        this.secondaryColor = secondaryColor;
    }

    public String getFullName() {
        return fullName;
    }

    public String getPrimaryColor() {
        return primaryColor;
    }

    public String getSecondaryColor() {
        return secondaryColor;
    }
}
