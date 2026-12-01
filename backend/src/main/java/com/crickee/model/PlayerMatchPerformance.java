package com.crickee.model;

import jakarta.persistence.*;

@Entity
@Table(name = "player_match_performances", uniqueConstraints = {
        @UniqueConstraint(name = "uk_match_player", columnNames = {"match_id", "player_id"})
})
public class PlayerMatchPerformance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "match_id", nullable = false)
    private CricketMatch match;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "player_id", nullable = false)
    private Player player;

    private int runsScored;
    private int ballsFaced;
    private int fours;
    private int sixes;
    private boolean dismissed;

    private double oversBowled;
    private int maidens;
    private int runsConceded;
    private int wicketsTaken;

    private int catches;
    private int stumpings;
    private int runOuts;

    private double baseFantasyPoints;

    public PlayerMatchPerformance() {}

    public PlayerMatchPerformance(CricketMatch match, Player player) {
        this.match = match;
        this.player = player;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public CricketMatch getMatch() { return match; }
    public void setMatch(CricketMatch match) { this.match = match; }

    public Player getPlayer() { return player; }
    public void setPlayer(Player player) { this.player = player; }

    public int getRunsScored() { return runsScored; }
    public void setRunsScored(int runsScored) { this.runsScored = runsScored; }

    public int getBallsFaced() { return ballsFaced; }
    public void setBallsFaced(int ballsFaced) { this.ballsFaced = ballsFaced; }

    public int getFours() { return fours; }
    public void setFours(int fours) { this.fours = fours; }

    public int getSixes() { return sixes; }
    public void setSixes(int sixes) { this.sixes = sixes; }

    public boolean isDismissed() { return dismissed; }
    public void setDismissed(boolean dismissed) { this.dismissed = dismissed; }

    public double getOversBowled() { return oversBowled; }
    public void setOversBowled(double oversBowled) { this.oversBowled = oversBowled; }

    public int getMaidens() { return maidens; }
    public void setMaidens(int maidens) { this.maidens = maidens; }

    public int getRunsConceded() { return runsConceded; }
    public void setRunsConceded(int runsConceded) { this.runsConceded = runsConceded; }

    public int getWicketsTaken() { return wicketsTaken; }
    public void setWicketsTaken(int wicketsTaken) { this.wicketsTaken = wicketsTaken; }

    public int getCatches() { return catches; }
    public void setCatches(int catches) { this.catches = catches; }

    public int getStumpings() { return stumpings; }
    public void setStumpings(int stumpings) { this.stumpings = stumpings; }

    public int getRunOuts() { return runOuts; }
    public void setRunOuts(int runOuts) { this.runOuts = runOuts; }

    public double getBaseFantasyPoints() { return baseFantasyPoints; }
    public void setBaseFantasyPoints(double baseFantasyPoints) { this.baseFantasyPoints = baseFantasyPoints; }
}
