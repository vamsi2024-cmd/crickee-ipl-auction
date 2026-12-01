package com.crickee.dto;

import com.crickee.dto.PlayerDtos.PlayerDto;
import com.crickee.dto.TournamentDtos.FranchiseTeamDto;
import com.crickee.dto.TournamentDtos.TournamentSummaryDto;
import com.crickee.model.AuctionLot;
import com.crickee.model.Bid;
import com.crickee.model.enums.AuctionLotStatus;
import com.crickee.model.enums.FranchiseCode;

import java.time.Instant;
import java.util.List;

public final class AuctionDtos {
    private AuctionDtos() {}

    public record PlaceBidRequest(
            Long lotId,
            Integer amountLakhs
    ) {}

    public record RtmDecisionRequest(
            Long lotId,
            boolean useRtm
    ) {}

    public record BidDto(
            Long id,
            Long lotId,
            Long teamId,
            FranchiseCode franchiseCode,
            String teamName,
            String primaryColor,
            int amountLakhs,
            boolean viaRtm,
            boolean aiBot,
            Instant placedAt
    ) {
        public static BidDto from(Bid bid) {
            return new BidDto(
                    bid.getId(),
                    bid.getAuctionLot().getId(),
                    bid.getTeam().getId(),
                    bid.getTeam().getFranchiseCode(),
                    bid.getTeam().getTeamName(),
                    bid.getTeam().getFranchiseCode().getPrimaryColor(),
                    bid.getAmountLakhs(),
                    bid.isViaRtm(),
                    bid.getTeam().isAiBot(),
                    bid.getPlacedAt()
            );
        }
    }

    public record AuctionLotDto(
            Long id,
            int lotOrder,
            PlayerDto player,
            int basePriceLakhs,
            int currentBidLakhs,
            int nextMinimumBidLakhs,
            FranchiseTeamDto highestBidderTeam,
            FranchiseTeamDto rtmEligibleTeam,
            AuctionLotStatus status,
            int bidCount,
            boolean soldViaRtm,
            boolean acceleratedLot
    ) {
        public static AuctionLotDto from(AuctionLot lot, int nextMinimumBidLakhs) {
            return new AuctionLotDto(
                    lot.getId(),
                    lot.getLotOrder(),
                    PlayerDto.from(lot.getPlayer()),
                    lot.getBasePriceLakhs(),
                    lot.getCurrentBidLakhs(),
                    nextMinimumBidLakhs,
                    lot.getHighestBidderTeam() != null ? FranchiseTeamDto.from(lot.getHighestBidderTeam()) : null,
                    lot.getRtmEligibleTeam() != null ? FranchiseTeamDto.from(lot.getRtmEligibleTeam()) : null,
                    lot.getStatus(),
                    lot.getBidCount(),
                    lot.isSoldViaRtm(),
                    lot.isAcceleratedLot()
            );
        }
    }

    public record AuctionStateDto(
            TournamentSummaryDto tournament,
            AuctionLotDto currentLot,
            int remainingSeconds,
            int totalTimerSeconds,
            String timerPhase,
            List<BidDto> currentLotBids,
            List<AuctionLotDto> upcomingLots,
            List<AuctionLotDto> soldLots,
            List<AuctionLotDto> unsoldLots,
            long totalLots,
            long completedLots,
            long unsoldCount
    ) {}

    /**
     * Real-time STOMP broadcast event envelope published to /topic/auction/{tournamentId}.
     */
    public record AuctionEventMessage(
            String eventType,
            Long tournamentId,
            String message,
            Integer remainingSeconds,
            Integer totalTimerSeconds,
            String timerPhase,
            AuctionLotDto currentLot,
            BidDto latestBid,
            List<FranchiseTeamDto> teams,
            Instant timestamp
    ) {}
}
