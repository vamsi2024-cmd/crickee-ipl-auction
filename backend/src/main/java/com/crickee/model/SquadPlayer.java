package com.crickee.model;

import jakarta.persistence.*;

@Entity
@Table(name = "squad_players", uniqueConstraints = {
        @UniqueConstraint(name = "uk_team_player", columnNames = {"team_id", "player_id"})
})
public class SquadPlayer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "team_id", nullable = false)
    private FranchiseTeam team;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "player_id", nullable = false)
    private Player player;

    @Column(nullable = false)
    private int purchasePriceLakhs;

    @Column(nullable = false)
    private boolean acquiredViaRtm = false;

    @Column(nullable = false)
    private boolean inPlayingXi = false;

    @Column(nullable = false)
    private boolean captain = false;

    @Column(nullable = false)
    private boolean viceCaptain = false;

    @Column(nullable = false)
    private double totalFantasyPoints = 0.0;

    public SquadPlayer() {}

    public SquadPlayer(FranchiseTeam team, Player player, int purchasePriceLakhs, boolean acquiredViaRtm) {
        this.team = team;
        this.player = player;
        this.purchasePriceLakhs = purchasePriceLakhs;
        this.acquiredViaRtm = acquiredViaRtm;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public FranchiseTeam getTeam() { return team; }
    public void setTeam(FranchiseTeam team) { this.team = team; }

    public Player getPlayer() { return player; }
    public void setPlayer(Player player) { this.player = player; }

    public int getPurchasePriceLakhs() { return purchasePriceLakhs; }
    public void setPurchasePriceLakhs(int purchasePriceLakhs) { this.purchasePriceLakhs = purchasePriceLakhs; }

    public boolean isAcquiredViaRtm() { return acquiredViaRtm; }
    public void setAcquiredViaRtm(boolean acquiredViaRtm) { this.acquiredViaRtm = acquiredViaRtm; }

    public boolean isInPlayingXi() { return inPlayingXi; }
    public void setInPlayingXi(boolean inPlayingXi) { this.inPlayingXi = inPlayingXi; }

    public boolean isCaptain() { return captain; }
    public void setCaptain(boolean captain) { this.captain = captain; }

    public boolean isViceCaptain() { return viceCaptain; }
    public void setViceCaptain(boolean viceCaptain) { this.viceCaptain = viceCaptain; }

    public double getTotalFantasyPoints() { return totalFantasyPoints; }
    public void setTotalFantasyPoints(double totalFantasyPoints) { this.totalFantasyPoints = totalFantasyPoints; }
}
