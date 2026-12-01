package com.crickee.auction;

import com.crickee.model.AuctionLot;
import com.crickee.model.FranchiseTeam;
import com.crickee.model.Player;
import com.crickee.model.Tournament;
import com.crickee.model.enums.AuctionLotStatus;
import com.crickee.model.enums.AuctionStatus;
import com.crickee.repository.AuctionLotRepository;
import com.crickee.repository.FranchiseTeamRepository;
import com.crickee.service.AuctionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Intelligent AI Franchise Bidders so users can experience intense, realistic IPL
 * bidding wars even in solo testing mode.
 */
@Service
public class AiBotBidderService {

    private static final Logger log = LoggerFactory.getLogger(AiBotBidderService.class);

    private final FranchiseTeamRepository teamRepository;
    private final AuctionLotRepository lotRepository;
    private final BidIncrementPolicy bidIncrementPolicy;
    private final AuctionTimerManager timerManager;
    private final ObjectProvider<AuctionService> auctionServiceProvider;
    private final TransactionTemplate transactionTemplate;
    private final int minPlayerReserveLakhs;

    private record BotBidDecision(Long teamId, int bidAmountLakhs) {}

    public AiBotBidderService(
            FranchiseTeamRepository teamRepository,
            AuctionLotRepository lotRepository,
            BidIncrementPolicy bidIncrementPolicy,
            AuctionTimerManager timerManager,
            ObjectProvider<AuctionService> auctionServiceProvider,
            TransactionTemplate transactionTemplate,
            @Value("${crickee.auction.min-player-reserve-lakhs:20}") int minPlayerReserveLakhs) {
        this.teamRepository = teamRepository;
        this.lotRepository = lotRepository;
        this.bidIncrementPolicy = bidIncrementPolicy;
        this.timerManager = timerManager;
        this.auctionServiceProvider = auctionServiceProvider;
        this.transactionTemplate = transactionTemplate;
        this.minPlayerReserveLakhs = minPlayerReserveLakhs;
    }

    /**
     * Schedules an AI bot evaluation after a realistic 1.4s–3.3s reaction delay.
     */
    public void scheduleBotEvaluation(Long tournamentId, Long lotId, int expectedBidCount) {
        long delayMs = ThreadLocalRandom.current().nextLong(1400, 3300);
        timerManager.scheduleDelayedTask(delayMs, () -> evaluateAndPlaceBotBid(tournamentId, lotId, expectedBidCount));
    }

    public void scheduleBotRtmDecision(Long tournamentId, Long lotId, Long rtmTeamId) {
        long delayMs = ThreadLocalRandom.current().nextLong(2200, 4200);
        timerManager.scheduleDelayedTask(delayMs, () -> {
            Boolean useRtm = transactionTemplate.execute(status -> {
                AuctionLot lot = lotRepository.findById(lotId).orElse(null);
                if (lot == null || lot.getStatus() != AuctionLotStatus.RTM_PENDING) {
                    return null;
                }
                FranchiseTeam team = teamRepository.findById(rtmTeamId).orElse(null);
                if (team == null || !team.isAiBot()) {
                    return null;
                }
                int fairValue = computeFairValueLakhs(lot.getPlayer(), lot.getTournament(), team);
                return lot.getCurrentBidLakhs() <= (int) (fairValue * 1.15);
            });

            if (useRtm != null) {
                try {
                    auctionServiceProvider.getObject().resolveRtmDecisionInternal(tournamentId, lotId, rtmTeamId, useRtm);
                } catch (Exception ex) {
                    log.debug("AI RTM decision skipped: {}", ex.getMessage());
                }
            }
        });
    }

    private void evaluateAndPlaceBotBid(Long tournamentId, Long lotId, int expectedBidCount) {
        BotBidDecision decision = transactionTemplate.execute(status -> {
            AuctionLot lot = lotRepository.findById(lotId).orElse(null);
            if (lot == null || lot.getStatus() != AuctionLotStatus.LIVE) {
                return null;
            }
            Tournament tournament = lot.getTournament();
            if (tournament.getStatus() != AuctionStatus.LIVE && tournament.getStatus() != AuctionStatus.ACCELERATED_ROUND) {
                return null;
            }
            if (lot.getBidCount() != expectedBidCount) {
                return null;
            }

            int nextBid = bidIncrementPolicy.getNextMinimumBid(lot.getCurrentBidLakhs(), lot.getBasePriceLakhs());
            List<FranchiseTeam> bots = new java.util.ArrayList<>(
                    teamRepository.findByTournamentIdOrderByTotalFantasyPointsDescIdAsc(tournamentId)
                            .stream()
                            .filter(FranchiseTeam::isAiBot)
                            .toList()
            );
            Collections.shuffle(bots);

            Player player = lot.getPlayer();
            for (FranchiseTeam bot : bots) {
                if (lot.getHighestBidderTeam() != null && lot.getHighestBidderTeam().getId().equals(bot.getId())) {
                    continue;
                }
                if (!canBotAfford(bot, player, tournament, nextBid)) {
                    continue;
                }

                int valuation = computeFairValueLakhs(player, tournament, bot);
                if (nextBid <= valuation) {
                    return new BotBidDecision(bot.getId(), nextBid);
                }
            }
            return null;
        });

        if (decision != null) {
            try {
                auctionServiceProvider.getObject().placeBidForTeam(
                        tournamentId, lotId, decision.teamId(), decision.bidAmountLakhs());
            } catch (Exception ex) {
                log.debug("AI bot bid skipped: {}", ex.getMessage());
            }
        }
    }

    private boolean canBotAfford(FranchiseTeam bot, Player player, Tournament tournament, int bidAmount) {
        if (bot.getSquadCount() >= tournament.getMaxSquadSize()) {
            return false;
        }
        if (player.isOverseas() && bot.getOverseasCount() >= tournament.getMaxOverseasPlayers()) {
            return false;
        }
        int remainingMandatorySlots = Math.max(0, tournament.getMinSquadSize() - bot.getSquadCount() - 1);
        int reservedPurse = remainingMandatorySlots * minPlayerReserveLakhs;
        return (bot.getRemainingPurseLakhs() - bidAmount) >= reservedPurse;
    }

    private int computeFairValueLakhs(Player player, Tournament tournament, FranchiseTeam bot) {
        int rating = player.getOverallRating();
        double baseMultiple;
        if (rating >= 94) {
            baseMultiple = 1600;
        } else if (rating >= 90) {
            baseMultiple = 1250;
        } else if (rating >= 86) {
            baseMultiple = 850;
        } else if (rating >= 82) {
            baseMultiple = 520;
        } else if (rating >= 78) {
            baseMultiple = 260;
        } else {
            baseMultiple = 110;
        }

        double purseScale = tournament.getBudgetPurseLakhs() / 10000.0;
        double teamPurseFactor = Math.min(1.2, Math.max(0.55,
                (double) bot.getRemainingPurseLakhs() / Math.max(1, tournament.getBudgetPurseLakhs() * 0.6)));
        double loyaltyBonus = (player.getPreviousFranchise() == bot.getFranchiseCode()) ? 1.12 : 1.0;

        long seed = (bot.getId() * 31L) ^ (player.getId() * 97L);
        double variance = 0.78 + (Math.abs(seed % 45) / 100.0);

        int calculated = (int) (baseMultiple * purseScale * teamPurseFactor * loyaltyBonus * variance);
        int cap = (int) (bot.getRemainingPurseLakhs() * (rating >= 92 ? 0.36 : 0.28));
        return Math.max(player.getBasePriceLakhs(), Math.min(calculated, cap));
    }
}
