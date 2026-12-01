package com.crickee.model;

import com.crickee.model.enums.FranchiseCode;
import com.crickee.model.enums.PlayerRole;
import com.crickee.model.enums.PlayerSet;
import jakarta.persistence.*;

@Entity
@Table(name = "players", indexes = {
        @Index(name = "idx_players_set", columnList = "playerSet"),
        @Index(name = "idx_players_role", columnList = "role")
})
public class Player {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 50)
    private String nationality;

    @Column(nullable = false)
    private boolean overseas;

    @Column(nullable = false)
    private int age;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PlayerRole role;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 35)
    private PlayerSet playerSet;

    /** Base price in INR Lakhs (e.g., 200 = ₹2.00 Cr, 50 = ₹50 L) */
    @Column(nullable = false)
    private int basePriceLakhs;

    /** Previous IPL franchise for Right to Match (RTM) eligibility */
    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private FranchiseCode previousFranchise;

    @Column(length = 40)
    private String battingStyle;

    @Column(length = 50)
    private String bowlingStyle;

    /** Overall skill rating (60–99) used for AI valuation & realistic match simulation */
    @Column(nullable = false)
    private int overallRating;

    private int matchesPlayed;
    private int totalRuns;
    private double battingAverage;
    private double strikeRate;
    private int totalWickets;
    private double economyRate;

    @Column(length = 500)
    private String bio;

    public Player() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getNationality() { return nationality; }
    public void setNationality(String nationality) { this.nationality = nationality; }

    public boolean isOverseas() { return overseas; }
    public void setOverseas(boolean overseas) { this.overseas = overseas; }

    public int getAge() { return age; }
    public void setAge(int age) { this.age = age; }

    public PlayerRole getRole() { return role; }
    public void setRole(PlayerRole role) { this.role = role; }

    public PlayerSet getPlayerSet() { return playerSet; }
    public void setPlayerSet(PlayerSet playerSet) { this.playerSet = playerSet; }

    public int getBasePriceLakhs() { return basePriceLakhs; }
    public void setBasePriceLakhs(int basePriceLakhs) { this.basePriceLakhs = basePriceLakhs; }

    public FranchiseCode getPreviousFranchise() { return previousFranchise; }
    public void setPreviousFranchise(FranchiseCode previousFranchise) { this.previousFranchise = previousFranchise; }

    public String getBattingStyle() { return battingStyle; }
    public void setBattingStyle(String battingStyle) { this.battingStyle = battingStyle; }

    public String getBowlingStyle() { return bowlingStyle; }
    public void setBowlingStyle(String bowlingStyle) { this.bowlingStyle = bowlingStyle; }

    public int getOverallRating() { return overallRating; }
    public void setOverallRating(int overallRating) { this.overallRating = overallRating; }

    public int getMatchesPlayed() { return matchesPlayed; }
    public void setMatchesPlayed(int matchesPlayed) { this.matchesPlayed = matchesPlayed; }

    public int getTotalRuns() { return totalRuns; }
    public void setTotalRuns(int totalRuns) { this.totalRuns = totalRuns; }

    public double getBattingAverage() { return battingAverage; }
    public void setBattingAverage(double battingAverage) { this.battingAverage = battingAverage; }

    public double getStrikeRate() { return strikeRate; }
    public void setStrikeRate(double strikeRate) { this.strikeRate = strikeRate; }

    public int getTotalWickets() { return totalWickets; }
    public void setTotalWickets(int totalWickets) { this.totalWickets = totalWickets; }

    public double getEconomyRate() { return economyRate; }
    public void setEconomyRate(double economyRate) { this.economyRate = economyRate; }

    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }
}
