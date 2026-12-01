package com.crickee.model;

import com.crickee.model.enums.AuctionStatus;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "tournaments", indexes = {
        @Index(name = "idx_tournaments_room_code", columnList = "roomCode", unique = true)
})
public class Tournament {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, unique = true, length = 12)
    private String roomCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "host_user_id", nullable = false)
    private User hostUser;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AuctionStatus status = AuctionStatus.LOBBY;

    /** Total purse per franchise in INR Lakhs (default 10000 = ₹100 Cr) */
    @Column(nullable = false)
    private int budgetPurseLakhs = 10000;

    @Column(nullable = false)
    private int minSquadSize = 11;

    @Column(nullable = false)
    private int maxSquadSize = 18;

    @Column(nullable = false)
    private int maxOverseasPlayers = 6;

    @Column(nullable = false)
    private int maxTeams = 10;

    @Column(nullable = false)
    private int bidTimerSeconds = 15;

    @Column(nullable = false)
    private int rtmCardsPerTeam = 2;

    @Column(nullable = false)
    private boolean rtmEnabled = true;

    @Column(nullable = false)
    private boolean acceleratedRoundTriggered = false;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public Tournament() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getRoomCode() { return roomCode; }
    public void setRoomCode(String roomCode) { this.roomCode = roomCode; }

    public User getHostUser() { return hostUser; }
    public void setHostUser(User hostUser) { this.hostUser = hostUser; }

    public AuctionStatus getStatus() { return status; }
    public void setStatus(AuctionStatus status) { this.status = status; }

    public int getBudgetPurseLakhs() { return budgetPurseLakhs; }
    public void setBudgetPurseLakhs(int budgetPurseLakhs) { this.budgetPurseLakhs = budgetPurseLakhs; }

    public int getMinSquadSize() { return minSquadSize; }
    public void setMinSquadSize(int minSquadSize) { this.minSquadSize = minSquadSize; }

    public int getMaxSquadSize() { return maxSquadSize; }
    public void setMaxSquadSize(int maxSquadSize) { this.maxSquadSize = maxSquadSize; }

    public int getMaxOverseasPlayers() { return maxOverseasPlayers; }
    public void setMaxOverseasPlayers(int maxOverseasPlayers) { this.maxOverseasPlayers = maxOverseasPlayers; }

    public int getMaxTeams() { return maxTeams; }
    public void setMaxTeams(int maxTeams) { this.maxTeams = maxTeams; }

    public int getBidTimerSeconds() { return bidTimerSeconds; }
    public void setBidTimerSeconds(int bidTimerSeconds) { this.bidTimerSeconds = bidTimerSeconds; }

    public int getRtmCardsPerTeam() { return rtmCardsPerTeam; }
    public void setRtmCardsPerTeam(int rtmCardsPerTeam) { this.rtmCardsPerTeam = rtmCardsPerTeam; }

    public boolean isRtmEnabled() { return rtmEnabled; }
    public void setRtmEnabled(boolean rtmEnabled) { this.rtmEnabled = rtmEnabled; }

    public boolean isAcceleratedRoundTriggered() { return acceleratedRoundTriggered; }
    public void setAcceleratedRoundTriggered(boolean acceleratedRoundTriggered) { this.acceleratedRoundTriggered = acceleratedRoundTriggered; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
