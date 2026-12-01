package com.crickee.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "bids", indexes = {
        @Index(name = "idx_bids_lot_time", columnList = "auction_lot_id, placedAt")
})
public class Bid {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "auction_lot_id", nullable = false)
    private AuctionLot auctionLot;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "team_id", nullable = false)
    private FranchiseTeam team;

    @Column(nullable = false)
    private int amountLakhs;

    @Column(nullable = false)
    private boolean viaRtm = false;

    @Column(nullable = false, updatable = false)
    private Instant placedAt = Instant.now();

    public Bid() {}

    public Bid(AuctionLot auctionLot, FranchiseTeam team, int amountLakhs, boolean viaRtm) {
        this.auctionLot = auctionLot;
        this.team = team;
        this.amountLakhs = amountLakhs;
        this.viaRtm = viaRtm;
        this.placedAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public AuctionLot getAuctionLot() { return auctionLot; }
    public void setAuctionLot(AuctionLot auctionLot) { this.auctionLot = auctionLot; }

    public FranchiseTeam getTeam() { return team; }
    public void setTeam(FranchiseTeam team) { this.team = team; }

    public int getAmountLakhs() { return amountLakhs; }
    public void setAmountLakhs(int amountLakhs) { this.amountLakhs = amountLakhs; }

    public boolean isViaRtm() { return viaRtm; }
    public void setViaRtm(boolean viaRtm) { this.viaRtm = viaRtm; }

    public Instant getPlacedAt() { return placedAt; }
    public void setPlacedAt(Instant placedAt) { this.placedAt = placedAt; }
}
