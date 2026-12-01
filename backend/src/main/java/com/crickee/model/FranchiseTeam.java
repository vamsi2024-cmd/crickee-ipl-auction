package com.crickee.model;

import com.crickee.model.enums.FranchiseCode;
import jakarta.persistence.*;

@Entity
@Table(name = "franchise_teams", uniqueConstraints = {
        @UniqueConstraint(name = "uk_tournament_franchise", columnNames = {"tournament_id", "franchise_code"})
})
public class FranchiseTeam {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tournament_id", nullable = false)
    private Tournament tournament;

    /** Null when controlled by an AI bot */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_user_id")
    private User ownerUser;

    @Enumerated(EnumType.STRING)
    @Column(name = "franchise_code", nullable = false, length = 10)
    private FranchiseCode franchiseCode;

    @Column(nullable = false, length = 80)
    private String teamName;

    @Column(nullable = false)
    private boolean aiBot = false;

    @Column(nullable = false)
    private int remainingPurseLakhs;

    @Column(nullable = false)
    private int squadCount = 0;

    @Column(nullable = false)
    private int overseasCount = 0;

    @Column(nullable = false)
    private int rtmCardsRemaining = 2;

    @Column(nullable = false)
    private double totalFantasyPoints = 0.0;

    @Version
    private Long version;

    public FranchiseTeam() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Tournament getTournament() { return tournament; }
    public void setTournament(Tournament tournament) { this.tournament = tournament; }

    public User getOwnerUser() { return ownerUser; }
    public void setOwnerUser(User ownerUser) { this.ownerUser = ownerUser; }

    public FranchiseCode getFranchiseCode() { return franchiseCode; }
    public void setFranchiseCode(FranchiseCode franchiseCode) { this.franchiseCode = franchiseCode; }

    public String getTeamName() { return teamName; }
    public void setTeamName(String teamName) { this.teamName = teamName; }

    public boolean isAiBot() { return aiBot; }
    public void setAiBot(boolean aiBot) { this.aiBot = aiBot; }

    public int getRemainingPurseLakhs() { return remainingPurseLakhs; }
    public void setRemainingPurseLakhs(int remainingPurseLakhs) { this.remainingPurseLakhs = remainingPurseLakhs; }

    public int getSquadCount() { return squadCount; }
    public void setSquadCount(int squadCount) { this.squadCount = squadCount; }

    public int getOverseasCount() { return overseasCount; }
    public void setOverseasCount(int overseasCount) { this.overseasCount = overseasCount; }

    public int getRtmCardsRemaining() { return rtmCardsRemaining; }
    public void setRtmCardsRemaining(int rtmCardsRemaining) { this.rtmCardsRemaining = rtmCardsRemaining; }

    public double getTotalFantasyPoints() { return totalFantasyPoints; }
    public void setTotalFantasyPoints(double totalFantasyPoints) { this.totalFantasyPoints = totalFantasyPoints; }

    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
}
