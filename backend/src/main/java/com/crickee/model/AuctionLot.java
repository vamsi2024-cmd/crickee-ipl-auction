package com.crickee.model;

import com.crickee.model.enums.AuctionLotStatus;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "auction_lots", indexes = {
        @Index(name = "idx_lot_tournament_status", columnList = "tournament_id, status"),
        @Index(name = "idx_lot_tournament_order", columnList = "tournament_id, lotOrder")
})
public class AuctionLot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tournament_id", nullable = false)
    private Tournament tournament;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "player_id", nullable = false)
    private Player player;

    @Column(nullable = false)
    private int lotOrder;

    @Column(nullable = false)
    private int basePriceLakhs;

    @Column(nullable = false)
    private int currentBidLakhs = 0;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "highest_bidder_team_id")
    private FranchiseTeam highestBidderTeam;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "rtm_eligible_team_id")
    private FranchiseTeam rtmEligibleTeam;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AuctionLotStatus status = AuctionLotStatus.UPCOMING;

    @Column(nullable = false)
    private int bidCount = 0;

    @Column(nullable = false)
    private boolean soldViaRtm = false;

    @Column(nullable = false)
    private boolean acceleratedLot = false;

    private Instant updatedAt = Instant.now();

    @Version
    private Long version;

    public AuctionLot() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Tournament getTournament() { return tournament; }
    public void setTournament(Tournament tournament) { this.tournament = tournament; }

    public Player getPlayer() { return player; }
    public void setPlayer(Player player) { this.player = player; }

    public int getLotOrder() { return lotOrder; }
    public void setLotOrder(int lotOrder) { this.lotOrder = lotOrder; }

    public int getBasePriceLakhs() { return basePriceLakhs; }
    public void setBasePriceLakhs(int basePriceLakhs) { this.basePriceLakhs = basePriceLakhs; }

    public int getCurrentBidLakhs() { return currentBidLakhs; }
    public void setCurrentBidLakhs(int currentBidLakhs) { this.currentBidLakhs = currentBidLakhs; }

    public FranchiseTeam getHighestBidderTeam() { return highestBidderTeam; }
    public void setHighestBidderTeam(FranchiseTeam highestBidderTeam) { this.highestBidderTeam = highestBidderTeam; }

    public FranchiseTeam getRtmEligibleTeam() { return rtmEligibleTeam; }
    public void setRtmEligibleTeam(FranchiseTeam rtmEligibleTeam) { this.rtmEligibleTeam = rtmEligibleTeam; }

    public AuctionLotStatus getStatus() { return status; }
    public void setStatus(AuctionLotStatus status) { this.status = status; }

    public int getBidCount() { return bidCount; }
    public void setBidCount(int bidCount) { this.bidCount = bidCount; }

    public boolean isSoldViaRtm() { return soldViaRtm; }
    public void setSoldViaRtm(boolean soldViaRtm) { this.soldViaRtm = soldViaRtm; }

    public boolean isAcceleratedLot() { return acceleratedLot; }
    public void setAcceleratedLot(boolean acceleratedLot) { this.acceleratedLot = acceleratedLot; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
}
