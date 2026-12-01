package com.crickee.service;

import com.crickee.auction.AiBotBidderService;
import com.crickee.auction.AuctionTimerManager;
import com.crickee.auction.BidIncrementPolicy;
import com.crickee.dto.AuctionDtos.*;
import com.crickee.dto.TournamentDtos.FranchiseTeamDto;
import com.crickee.dto.TournamentDtos.TournamentSummaryDto;
import com.crickee.exception.AuctionException;
import com.crickee.exception.ResourceNotFoundException;
import com.crickee.model.*;
import com.crickee.model.enums.AuctionLotStatus;
import com.crickee.model.enums.AuctionStatus;
import com.crickee.model.enums.FranchiseCode;
import com.crickee.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
public class AuctionService {

    private static final Logger log = LoggerFactory.getLogger(AuctionService.class);

    private final TournamentRepository tournamentRepository;
    private final FranchiseTeamRepository teamRepository;
    private final AuctionLotRepository lotRepository;
    private final BidRepository bidRepository;
    private final SquadPlayerRepository squadPlayerRepository;
    private final AuthService authService;
    private final BidIncrementPolicy bidIncrementPolicy;
    private final AuctionTimerManager timerManager;
    private final AiBotBidderService aiBotBidderService;
    private final SimpMessagingTemplate messagingTemplate;
    private final ObjectProvider<AuctionService> selfProvider;

    private final int rtmTimerSeconds;
    private final int minPlayerReserveLakhs;
    private final long autoAdvanceDelayMs;

    public AuctionService(
            TournamentRepository tournamentRepository,
            FranchiseTeamRepository teamRepository,
            AuctionLotRepository lotRepository,
            BidRepository bidRepository,
            SquadPlayerRepository squadPlayerRepository,
            AuthService authService,
            BidIncrementPolicy bidIncrementPolicy,
            AuctionTimerManager timerManager,
            AiBotBidderService aiBotBidderService,
            SimpMessagingTemplate messagingTemplate,
            ObjectProvider<AuctionService> selfProvider,
            @Value("${crickee.auction.rtm-timer-seconds:12}") int rtmTimerSeconds,
            @Value("${crickee.auction.min-player-reserve-lakhs:20}") int minPlayerReserveLakhs,
            @Value("${crickee.auction.auto-advance-delay-ms:3000}") long autoAdvanceDelayMs) {
        this.tournamentRepository = tournamentRepository;
        this.teamRepository = teamRepository;
        this.lotRepository = lotRepository;
        this.bidRepository = bidRepository;
        this.squadPlayerRepository = squadPlayerRepository;
        this.authService = authService;
        this.bidIncrementPolicy = bidIncrementPolicy;
        this.timerManager = timerManager;
        this.aiBotBidderService = aiBotBidderService;
        this.messagingTemplate = messagingTemplate;
        this.selfProvider = selfProvider;
        this.rtmTimerSeconds = rtmTimerSeconds;
        this.minPlayerReserveLakhs = minPlayerReserveLakhs;
        this.autoAdvanceDelayMs = autoAdvanceDelayMs;
    }

    @Transactional(readOnly = true)
    public AuctionStateDto getAuctionState(Long tournamentId) {
        Tournament tournament = tournamentRepository.findById(tournamentId)
                .orElseThrow(() -> new ResourceNotFoundException("Tournament not found: " + tournamentId));

        List<FranchiseTeam> teams = teamRepository.findByTournamentIdOrderByTotalFantasyPointsDescIdAsc(tournamentId);
        List<AuctionLot> allLots = lotRepository.findByTournamentIdOrderByLotOrderAsc(tournamentId);

        AuctionLot activeLot = allLots.stream()
                .filter(l -> l.getStatus() == AuctionLotStatus.LIVE || l.getStatus() == AuctionLotStatus.RTM_PENDING)
                .findFirst()
                .orElse(null);

        List<BidDto> currentBids = activeLot != null
                ? bidRepository.findByAuctionLotIdOrderByPlacedAtDesc(activeLot.getId()).stream().map(BidDto::from).toList()
                : List.of();

        List<AuctionLotDto> upcoming = allLots.stream()
                .filter(l -> l.getStatus() == AuctionLotStatus.UPCOMING)
                .limit(15)
                .map(this::toLotDto)
                .toList();

        List<AuctionLotDto> sold = allLots.stream()
                .filter(l -> l.getStatus() == AuctionLotStatus.SOLD)
                .map(this::toLotDto)
                .toList();

        List<AuctionLotDto> unsold = allLots.stream()
                .filter(l -> l.getStatus() == AuctionLotStatus.UNSOLD)
                .map(this::toLotDto)
                .toList();

        AuctionTimerManager.TimerSnapshot timer = timerManager.getSnapshot(tournamentId);
        long completed = sold.size() + unsold.size();

        return new AuctionStateDto(
                TournamentSummaryDto.from(tournament, teams),
                activeLot != null ? toLotDto(activeLot) : null,
                timer.remainingSeconds(),
                timer.totalSeconds() > 0 ? timer.totalSeconds() : tournament.getBidTimerSeconds(),
                timer.phase(),
                currentBids,
                upcoming,
                sold,
                unsold,
                allLots.size(),
                completed,
                unsold.size()
        );
    }

    @Transactional
    public AuctionStateDto startAuction(Long tournamentId, String username) {
        Tournament tournament = tournamentRepository.findById(tournamentId)
                .orElseThrow(() -> new ResourceNotFoundException("Tournament not found: " + tournamentId));
        assertHostOrAdmin(tournament, username);

        long teamCount = teamRepository.countByTournamentId(tournamentId);
        if (teamCount < 2) {
            throw new AuctionException("At least 2 franchises (human or AI bots) are required to start the auction.");
        }

        if (tournament.getStatus() != AuctionStatus.LOBBY && tournament.getStatus() != AuctionStatus.PAUSED) {
            throw new AuctionException("Auction cannot be started from state: " + tournament.getStatus());
        }

        tournament.setStatus(AuctionStatus.LIVE);
        tournamentRepository.save(tournament);

        Optional<AuctionLot> existingLive = lotRepository.findFirstByTournamentIdAndStatusInOrderByLotOrderAsc(
                tournamentId, List.of(AuctionLotStatus.LIVE, AuctionLotStatus.RTM_PENDING));

        if (existingLive.isPresent()) {
            AuctionLot lot = existingLive.get();
            AuctionLotDto lotDto = toLotDto(lot);
            List<FranchiseTeamDto> teamDtos = snapshotTeams(tournamentId);
            Long lotId = lot.getId();
            int bidCount = lot.getBidCount();
            boolean isLiveLot = lot.getStatus() == AuctionLotStatus.LIVE;
            int duration = lot.getStatus() == AuctionLotStatus.RTM_PENDING ? rtmTimerSeconds : tournament.getBidTimerSeconds();
            String phase = lot.getStatus() == AuctionLotStatus.RTM_PENDING ? "RTM" : "BIDDING";

            runAfterCommit(() -> {
                broadcastEvent("AUCTION_RESUMED", tournamentId, "Auction resumed!", duration, duration, phase, lotDto, null, teamDtos);
                startLotTimer(tournamentId, lotId, duration, phase);
                if (isLiveLot) {
                    aiBotBidderService.scheduleBotEvaluation(tournamentId, lotId, bidCount);
                }
            });
        } else {
            activateNextLotInternal(tournament);
        }

        return getAuctionState(tournamentId);
    }

    @Transactional
    public AuctionStateDto pauseAuction(Long tournamentId, String username) {
        Tournament tournament = tournamentRepository.findById(tournamentId)
                .orElseThrow(() -> new ResourceNotFoundException("Tournament not found: " + tournamentId));
        assertHostOrAdmin(tournament, username);

        if (tournament.getStatus() != AuctionStatus.LIVE && tournament.getStatus() != AuctionStatus.ACCELERATED_ROUND) {
            throw new AuctionException("Auction is not currently running.");
        }

        tournament.setStatus(AuctionStatus.PAUSED);
        tournamentRepository.save(tournament);

        int bidTimerSec = tournament.getBidTimerSeconds();
        List<FranchiseTeamDto> teamDtos = snapshotTeams(tournamentId);

        runAfterCommit(() -> {
            timerManager.cancelTimer(tournamentId);
            broadcastEvent("AUCTION_PAUSED", tournamentId, "Auction paused by auctioneer.", 0, bidTimerSec, "PAUSED", null, null, teamDtos);
        });
        return getAuctionState(tournamentId);
    }

    @Transactional
    public AuctionStateDto startAcceleratedRound(Long tournamentId, String username) {
        Tournament tournament = tournamentRepository.findById(tournamentId)
                .orElseThrow(() -> new ResourceNotFoundException("Tournament not found: " + tournamentId));
        assertHostOrAdmin(tournament, username);

        List<AuctionLot> unsoldLots = lotRepository.findByTournamentIdAndStatusOrderByLotOrderAsc(
                tournamentId, AuctionLotStatus.UNSOLD);
        if (unsoldLots.isEmpty()) {
            throw new AuctionException("No UNSOLD players available for the Accelerated Round.");
        }

        timerManager.cancelTimer(tournamentId);

        int maxOrder = lotRepository.findByTournamentIdOrderByLotOrderAsc(tournamentId).stream()
                .mapToInt(AuctionLot::getLotOrder)
                .max()
                .orElse(0);

        for (AuctionLot lot : unsoldLots) {
            lot.setStatus(AuctionLotStatus.UPCOMING);
            lot.setCurrentBidLakhs(0);
            lot.setHighestBidderTeam(null);
            lot.setRtmEligibleTeam(null);
            lot.setBidCount(0);
            lot.setAcceleratedLot(true);
            int reducedBase = Math.max(20, (int) (Math.round((lot.getPlayer().getBasePriceLakhs() * 0.75) / 5.0) * 5));
            lot.setBasePriceLakhs(reducedBase);
            lot.setLotOrder(++maxOrder);
        }
        lotRepository.saveAll(unsoldLots);

        tournament.setStatus(AuctionStatus.ACCELERATED_ROUND);
        tournament.setAcceleratedRoundTriggered(true);
        tournamentRepository.save(tournament);

        boolean hasActive = lotRepository.findFirstByTournamentIdAndStatusInOrderByLotOrderAsc(
                tournamentId, List.of(AuctionLotStatus.LIVE, AuctionLotStatus.RTM_PENDING)).isPresent();
        if (!hasActive) {
            activateNextLotInternal(tournament);
        }

        return getAuctionState(tournamentId);
    }

    @Transactional
    public BidDto placeBidForUser(Long tournamentId, PlaceBidRequest request, String username) {
        User user = authService.getUserEntity(username);
        FranchiseTeam team = teamRepository.findByTournamentIdAndOwnerUserId(tournamentId, user.getId())
                .orElseThrow(() -> new AuctionException("You do not own a franchise in this tournament."));

        AuctionLot activeLot;
        if (request.lotId() != null) {
            activeLot = lotRepository.findById(request.lotId())
                    .orElseThrow(() -> new ResourceNotFoundException("Auction lot not found: " + request.lotId()));
        } else {
            activeLot = lotRepository.findFirstByTournamentIdAndStatusOrderByLotOrderAsc(tournamentId, AuctionLotStatus.LIVE)
                    .orElseThrow(() -> new AuctionException("There is no live player currently on the auction block."));
        }

        int proposedAmount = request.amountLakhs() != null
                ? request.amountLakhs()
                : bidIncrementPolicy.getNextMinimumBid(activeLot.getCurrentBidLakhs(), activeLot.getBasePriceLakhs());

        return placeBidForTeam(tournamentId, activeLot.getId(), team.getId(), proposedAmount);
    }

    /**
     * Core concurrent-safe bidding operation using database-level PESSIMISTIC_WRITE locks
     * on both AuctionLot and FranchiseTeam rows inside a single ACID transaction.
     */
    @Transactional
    public BidDto placeBidForTeam(Long tournamentId, Long lotId, Long teamId, int bidAmountLakhs) {
        Tournament tournament = tournamentRepository.findById(tournamentId)
                .orElseThrow(() -> new ResourceNotFoundException("Tournament not found: " + tournamentId));

        if (tournament.getStatus() != AuctionStatus.LIVE && tournament.getStatus() != AuctionStatus.ACCELERATED_ROUND) {
            throw new AuctionException("Bidding is only open when the auction is LIVE.");
        }

        AuctionLot lot = lotRepository.findByIdForUpdate(lotId)
                .orElseThrow(() -> new ResourceNotFoundException("Auction lot not found: " + lotId));

        if (!lot.getTournament().getId().equals(tournamentId)) {
            throw new AuctionException("Lot does not belong to this tournament.");
        }
        if (lot.getStatus() != AuctionLotStatus.LIVE) {
            throw new AuctionException("This player lot is no longer open for bidding (status: " + lot.getStatus() + ").");
        }

        FranchiseTeam team = teamRepository.findByIdForUpdate(teamId)
                .orElseThrow(() -> new ResourceNotFoundException("Franchise team not found: " + teamId));

        if (!team.getTournament().getId().equals(tournamentId)) {
            throw new AuctionException("Team does not belong to this tournament.");
        }

        if (lot.getHighestBidderTeam() != null && lot.getHighestBidderTeam().getId().equals(team.getId())) {
            throw new AuctionException("You already hold the highest bid for " + lot.getPlayer().getName() + ".");
        }

        int nextMinBid = bidIncrementPolicy.getNextMinimumBid(lot.getCurrentBidLakhs(), lot.getBasePriceLakhs());
        if (bidAmountLakhs < nextMinBid) {
            throw new AuctionException("Bid too low! Minimum valid bid is ₹" + formatLakhs(nextMinBid) + ".");
        }

        validateTeamEligibilityForPurchase(team, lot.getPlayer(), tournament, bidAmountLakhs);

        lot.setCurrentBidLakhs(bidAmountLakhs);
        lot.setHighestBidderTeam(team);
        lot.setBidCount(lot.getBidCount() + 1);
        lot.setUpdatedAt(Instant.now());
        lotRepository.save(lot);

        Bid savedBid = bidRepository.save(new Bid(lot, team, bidAmountLakhs, false));

        int resetTimerSeconds = tournament.getStatus() == AuctionStatus.ACCELERATED_ROUND
                ? Math.max(8, tournament.getBidTimerSeconds() - 4)
                : tournament.getBidTimerSeconds();

        BidDto bidDto = BidDto.from(savedBid);
        AuctionLotDto lotDto = toLotDto(lot);
        List<FranchiseTeamDto> teamDtos = snapshotTeams(tournamentId);
        int newBidCount = lot.getBidCount();
        Long activeLotId = lot.getId();
        String msg = team.getFranchiseCode().name() + " bids ₹" + formatLakhs(bidAmountLakhs) + " for " + lot.getPlayer().getName();

        runAfterCommit(() -> {
            broadcastEvent("BID_PLACED", tournamentId, msg, resetTimerSeconds, resetTimerSeconds, "BIDDING", lotDto, bidDto, teamDtos);
            startLotTimer(tournamentId, activeLotId, resetTimerSeconds, "BIDDING");
            aiBotBidderService.scheduleBotEvaluation(tournamentId, activeLotId, newBidCount);
        });

        return bidDto;
    }

    @Transactional
    public AuctionStateDto submitRtmDecision(Long tournamentId, RtmDecisionRequest request, String username) {
        User user = authService.getUserEntity(username);
        FranchiseTeam team = teamRepository.findByTournamentIdAndOwnerUserId(tournamentId, user.getId())
                .orElseThrow(() -> new AuctionException("You do not own a franchise in this tournament."));

        AuctionLot lot = request.lotId() != null
                ? lotRepository.findById(request.lotId()).orElseThrow(() -> new ResourceNotFoundException("Lot not found"))
                : lotRepository.findFirstByTournamentIdAndStatusOrderByLotOrderAsc(tournamentId, AuctionLotStatus.RTM_PENDING)
                .orElseThrow(() -> new AuctionException("No active RTM offer right now."));

        resolveRtmDecisionInternal(tournamentId, lot.getId(), team.getId(), request.useRtm());
        return getAuctionState(tournamentId);
    }

    @Transactional
    public void resolveRtmDecisionInternal(Long tournamentId, Long lotId, Long rtmTeamId, boolean useRtm) {
        AuctionLot lot = lotRepository.findByIdForUpdate(lotId).orElse(null);
        if (lot == null || lot.getStatus() != AuctionLotStatus.RTM_PENDING) {
            return;
        }
        if (lot.getRtmEligibleTeam() == null || !lot.getRtmEligibleTeam().getId().equals(rtmTeamId)) {
            throw new AuctionException("Your franchise is not eligible to use RTM on this player.");
        }

        Tournament tournament = lot.getTournament();
        FranchiseTeam winner;
        boolean viaRtm = false;

        if (useRtm) {
            FranchiseTeam rtmTeam = teamRepository.findByIdForUpdate(rtmTeamId)
                    .orElseThrow(() -> new ResourceNotFoundException("RTM team not found"));
            if (rtmTeam.getRtmCardsRemaining() <= 0) {
                throw new AuctionException("No RTM cards remaining.");
            }
            validateTeamEligibilityForPurchase(rtmTeam, lot.getPlayer(), tournament, lot.getCurrentBidLakhs());
            rtmTeam.setRtmCardsRemaining(rtmTeam.getRtmCardsRemaining() - 1);
            teamRepository.save(rtmTeam);

            lot.setHighestBidderTeam(rtmTeam);
            lot.setSoldViaRtm(true);
            bidRepository.save(new Bid(lot, rtmTeam, lot.getCurrentBidLakhs(), true));
            winner = rtmTeam;
            viaRtm = true;
        } else {
            winner = teamRepository.findByIdForUpdate(lot.getHighestBidderTeam().getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Winning team not found"));
        }

        finalizeSaleInternal(tournament, lot, winner, viaRtm);
    }

    @Transactional
    public void resolveCurrentLot(Long tournamentId, Long lotId) {
        AuctionLot lot = lotRepository.findByIdForUpdate(lotId).orElse(null);
        if (lot == null) {
            return;
        }
        Tournament tournament = lot.getTournament();

        if (lot.getStatus() == AuctionLotStatus.RTM_PENDING) {
            FranchiseTeam winner = teamRepository.findByIdForUpdate(lot.getHighestBidderTeam().getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Winning bidder not found"));
            finalizeSaleInternal(tournament, lot, winner, false);
            return;
        }

        if (lot.getStatus() != AuctionLotStatus.LIVE) {
            return;
        }

        if (lot.getHighestBidderTeam() == null) {
            lot.setStatus(AuctionLotStatus.UNSOLD);
            lot.setUpdatedAt(Instant.now());
            lotRepository.save(lot);

            AuctionLotDto lotDto = toLotDto(lot);
            List<FranchiseTeamDto> teamDtos = snapshotTeams(tournamentId);
            int bidTimerSec = tournament.getBidTimerSeconds();
            String msg = lot.getPlayer().getName() + " goes UNSOLD!";

            runAfterCommit(() -> {
                timerManager.cancelTimer(tournamentId);
                broadcastEvent("LOT_UNSOLD", tournamentId, msg, 0, bidTimerSec, "RESOLVED", lotDto, null, teamDtos);
                scheduleAutoAdvance(tournamentId);
            });
            return;
        }

        Optional<FranchiseTeam> rtmCandidate = findEligibleRtmTeam(tournament, lot);
        if (rtmCandidate.isPresent()) {
            FranchiseTeam rtmTeam = rtmCandidate.get();
            lot.setStatus(AuctionLotStatus.RTM_PENDING);
            lot.setRtmEligibleTeam(rtmTeam);
            lot.setUpdatedAt(Instant.now());
            lotRepository.save(lot);

            AuctionLotDto lotDto = toLotDto(lot);
            List<FranchiseTeamDto> teamDtos = snapshotTeams(tournamentId);
            Long rtmTeamId = rtmTeam.getId();
            Long activeLotId = lot.getId();
            boolean isBot = rtmTeam.isAiBot();
            String msg = "RTM OPPORTUNITY! " + rtmTeam.getFranchiseCode().name()
                    + " can match ₹" + formatLakhs(lot.getCurrentBidLakhs())
                    + " for " + lot.getPlayer().getName() + "!";

            runAfterCommit(() -> {
                broadcastEvent("RTM_OFFERED", tournamentId, msg, rtmTimerSeconds, rtmTimerSeconds, "RTM", lotDto, null, teamDtos);
                startLotTimer(tournamentId, activeLotId, rtmTimerSeconds, "RTM");
                if (isBot) {
                    aiBotBidderService.scheduleBotRtmDecision(tournamentId, activeLotId, rtmTeamId);
                }
            });
            return;
        }

        FranchiseTeam winner = teamRepository.findByIdForUpdate(lot.getHighestBidderTeam().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Winning team not found"));
        finalizeSaleInternal(tournament, lot, winner, false);
    }

    @Transactional
    public AuctionStateDto forceResolveActiveLot(Long tournamentId, String username) {
        Tournament tournament = tournamentRepository.findById(tournamentId)
                .orElseThrow(() -> new ResourceNotFoundException("Tournament not found: " + tournamentId));
        assertHostOrAdmin(tournament, username);

        AuctionLot active = lotRepository.findFirstByTournamentIdAndStatusInOrderByLotOrderAsc(
                        tournamentId, List.of(AuctionLotStatus.LIVE, AuctionLotStatus.RTM_PENDING))
                .orElseThrow(() -> new AuctionException("No active lot to resolve."));

        timerManager.cancelTimer(tournamentId);
        resolveCurrentLot(tournamentId, active.getId());
        return getAuctionState(tournamentId);
    }

    @Transactional
    public AuctionStateDto completeAuctionNow(Long tournamentId, String username) {
        Tournament tournament = tournamentRepository.findById(tournamentId)
                .orElseThrow(() -> new ResourceNotFoundException("Tournament not found: " + tournamentId));
        assertHostOrAdmin(tournament, username);

        timerManager.cancelTimer(tournamentId);
        tournament.setStatus(AuctionStatus.COMPLETED);
        tournamentRepository.save(tournament);

        lotRepository.findFirstByTournamentIdAndStatusInOrderByLotOrderAsc(
                        tournamentId, List.of(AuctionLotStatus.LIVE, AuctionLotStatus.RTM_PENDING))
                .ifPresent(lot -> {
                    lot.setStatus(AuctionLotStatus.UNSOLD);
                    lotRepository.save(lot);
                });

        int bidTimerSec = tournament.getBidTimerSeconds();
        List<FranchiseTeamDto> teamDtos = snapshotTeams(tournamentId);

        runAfterCommit(() -> broadcastEvent("AUCTION_COMPLETED", tournamentId,
                "Auction concluded! Build your Playing XI & Captain/Vice-Captain now.",
                0, bidTimerSec, "COMPLETED", null, null, teamDtos));
        return getAuctionState(tournamentId);
    }

    @Transactional
    public void advanceToNextLot(Long tournamentId) {
        Tournament tournament = tournamentRepository.findById(tournamentId).orElse(null);
        if (tournament == null) {
            return;
        }
        if (tournament.getStatus() != AuctionStatus.LIVE && tournament.getStatus() != AuctionStatus.ACCELERATED_ROUND) {
            return;
        }
        boolean alreadyActive = lotRepository.findFirstByTournamentIdAndStatusInOrderByLotOrderAsc(
                tournamentId, List.of(AuctionLotStatus.LIVE, AuctionLotStatus.RTM_PENDING)).isPresent();
        if (alreadyActive) {
            return;
        }
        activateNextLotInternal(tournament);
    }

    private void finalizeSaleInternal(Tournament tournament, AuctionLot lot, FranchiseTeam winner, boolean viaRtm) {
        int finalPrice = lot.getCurrentBidLakhs();

        winner.setRemainingPurseLakhs(winner.getRemainingPurseLakhs() - finalPrice);
        winner.setSquadCount(winner.getSquadCount() + 1);
        if (lot.getPlayer().isOverseas()) {
            winner.setOverseasCount(winner.getOverseasCount() + 1);
        }
        teamRepository.save(winner);

        SquadPlayer squadPlayer = new SquadPlayer(winner, lot.getPlayer(), finalPrice, viaRtm);
        List<SquadPlayer> existingSquad = squadPlayerRepository.findByTeamIdOrderByPurchasePriceLakhsDesc(winner.getId());
        long currentXi = existingSquad.stream().filter(SquadPlayer::isInPlayingXi).count();
        long currentXiOverseas = existingSquad.stream().filter(sp -> sp.isInPlayingXi() && sp.getPlayer().isOverseas()).count();
        if (currentXi < 11 && (!lot.getPlayer().isOverseas() || currentXiOverseas < 4)) {
            squadPlayer.setInPlayingXi(true);
            if (existingSquad.stream().noneMatch(SquadPlayer::isCaptain)) {
                squadPlayer.setCaptain(true);
            } else if (existingSquad.stream().noneMatch(SquadPlayer::isViceCaptain)) {
                squadPlayer.setViceCaptain(true);
            }
        }
        squadPlayerRepository.save(squadPlayer);

        lot.setStatus(AuctionLotStatus.SOLD);
        lot.setSoldViaRtm(viaRtm);
        lot.setUpdatedAt(Instant.now());
        lotRepository.save(lot);

        Long tournamentId = tournament.getId();
        AuctionLotDto lotDto = toLotDto(lot);
        List<FranchiseTeamDto> teamDtos = snapshotTeams(tournamentId);
        int bidTimerSec = tournament.getBidTimerSeconds();
        String eventType = viaRtm ? "LOT_SOLD_RTM" : "LOT_SOLD";
        String msg = lot.getPlayer().getName() + " SOLD to " + winner.getTeamName()
                + " for ₹" + formatLakhs(finalPrice) + (viaRtm ? " via RTM!" : "!");

        runAfterCommit(() -> {
            timerManager.cancelTimer(tournamentId);
            broadcastEvent(eventType, tournamentId, msg, 0, bidTimerSec, "RESOLVED", lotDto, null, teamDtos);
            scheduleAutoAdvance(tournamentId);
        });
    }

    private void activateNextLotInternal(Tournament tournament) {
        Optional<AuctionLot> nextOpt = lotRepository.findFirstByTournamentIdAndStatusOrderByLotOrderAsc(
                tournament.getId(), AuctionLotStatus.UPCOMING);

        if (nextOpt.isEmpty()) {
            tournament.setStatus(AuctionStatus.COMPLETED);
            tournamentRepository.save(tournament);
            Long tid = tournament.getId();
            int bidTimerSec = tournament.getBidTimerSeconds();
            List<FranchiseTeamDto> teamDtos = snapshotTeams(tid);
            runAfterCommit(() -> {
                timerManager.cancelTimer(tid);
                broadcastEvent("AUCTION_COMPLETED", tid,
                        "All player sets complete! Head to Squad Manager & Match Center.",
                        0, bidTimerSec, "COMPLETED", null, null, teamDtos);
            });
            return;
        }

        AuctionLot nextLot = nextOpt.get();
        nextLot.setStatus(AuctionLotStatus.LIVE);
        nextLot.setUpdatedAt(Instant.now());
        lotRepository.save(nextLot);

        int timerSeconds = tournament.getStatus() == AuctionStatus.ACCELERATED_ROUND
                ? Math.max(8, tournament.getBidTimerSeconds() - 4)
                : tournament.getBidTimerSeconds();

        Long tournamentId = tournament.getId();
        AuctionLotDto lotDto = toLotDto(nextLot);
        List<FranchiseTeamDto> teamDtos = snapshotTeams(tournamentId);
        Long nextLotId = nextLot.getId();
        String msg = "Up next: " + nextLot.getPlayer().getName() + " (" + nextLot.getPlayer().getPlayerSet().getLabel()
                + ") • Base ₹" + formatLakhs(nextLot.getBasePriceLakhs());

        runAfterCommit(() -> {
            broadcastEvent("LOT_STARTED", tournamentId, msg, timerSeconds, timerSeconds, "BIDDING", lotDto, null, teamDtos);
            startLotTimer(tournamentId, nextLotId, timerSeconds, "BIDDING");
            aiBotBidderService.scheduleBotEvaluation(tournamentId, nextLotId, 0);
        });
    }

    private Optional<FranchiseTeam> findEligibleRtmTeam(Tournament tournament, AuctionLot lot) {
        if (!tournament.isRtmEnabled() || lot.isAcceleratedLot()) {
            return Optional.empty();
        }
        FranchiseCode prevFranchise = lot.getPlayer().getPreviousFranchise();
        if (prevFranchise == null) {
            return Optional.empty();
        }
        Optional<FranchiseTeam> teamOpt = teamRepository.findByTournamentIdAndFranchiseCode(tournament.getId(), prevFranchise);
        if (teamOpt.isEmpty()) {
            return Optional.empty();
        }
        FranchiseTeam candidate = teamOpt.get();
        if (lot.getHighestBidderTeam() != null && candidate.getId().equals(lot.getHighestBidderTeam().getId())) {
            return Optional.empty();
        }
        if (candidate.getRtmCardsRemaining() <= 0) {
            return Optional.empty();
        }
        try {
            validateTeamEligibilityForPurchase(candidate, lot.getPlayer(), tournament, lot.getCurrentBidLakhs());
            return Optional.of(candidate);
        } catch (AuctionException ex) {
            return Optional.empty();
        }
    }

    private void validateTeamEligibilityForPurchase(FranchiseTeam team, Player player, Tournament tournament, int priceLakhs) {
        if (team.getSquadCount() >= tournament.getMaxSquadSize()) {
            throw new AuctionException("Squad is already full (" + tournament.getMaxSquadSize() + " players).");
        }
        if (player.isOverseas() && team.getOverseasCount() >= tournament.getMaxOverseasPlayers()) {
            throw new AuctionException("Overseas player limit reached (" + tournament.getMaxOverseasPlayers() + " max).");
        }
        if (team.getRemainingPurseLakhs() < priceLakhs) {
            throw new AuctionException("Insufficient purse! Remaining: ₹" + formatLakhs(team.getRemainingPurseLakhs()));
        }
        int remainingMandatorySlots = Math.max(0, tournament.getMinSquadSize() - team.getSquadCount() - 1);
        int mandatoryReserve = remainingMandatorySlots * minPlayerReserveLakhs;
        if (team.getRemainingPurseLakhs() - priceLakhs < mandatoryReserve) {
            throw new AuctionException("Must reserve at least ₹" + formatLakhs(mandatoryReserve)
                    + " to complete minimum squad size of " + tournament.getMinSquadSize() + ".");
        }
    }

    private List<FranchiseTeamDto> snapshotTeams(Long tournamentId) {
        return teamRepository.findByTournamentIdOrderByTotalFantasyPointsDescIdAsc(tournamentId)
                .stream()
                .map(FranchiseTeamDto::from)
                .toList();
    }

    private void startLotTimer(Long tournamentId, Long lotId, int durationSeconds, String phase) {
        timerManager.startOrResetTimer(tournamentId, durationSeconds, phase, () -> {
            try {
                selfProvider.getObject().resolveCurrentLot(tournamentId, lotId);
            } catch (Exception ex) {
                log.error("Failed to resolve lot {} in tournament {}", lotId, tournamentId, ex);
            }
        });
    }

    private void scheduleAutoAdvance(Long tournamentId) {
        timerManager.scheduleDelayedTask(autoAdvanceDelayMs, () -> {
            try {
                selfProvider.getObject().advanceToNextLot(tournamentId);
            } catch (Exception ex) {
                log.error("Failed to advance to next lot in tournament {}", tournamentId, ex);
            }
        });
    }

    private void broadcastEvent(String type, Long tournamentId, String message,
                                int remaining, int total, String phase,
                                AuctionLotDto lotDto, BidDto bidDto,
                                List<FranchiseTeamDto> teamDtos) {
        AuctionEventMessage event = new AuctionEventMessage(
                type,
                tournamentId,
                message,
                remaining,
                total,
                phase,
                lotDto,
                bidDto,
                teamDtos,
                Instant.now()
        );
        messagingTemplate.convertAndSend("/topic/auction/" + tournamentId, event);
    }

    private AuctionLotDto toLotDto(AuctionLot lot) {
        int nextMin = bidIncrementPolicy.getNextMinimumBid(lot.getCurrentBidLakhs(), lot.getBasePriceLakhs());
        return AuctionLotDto.from(lot, nextMin);
    }

    private void assertHostOrAdmin(Tournament tournament, String username) {
        User user = authService.getUserEntity(username);
        boolean isHost = tournament.getHostUser().getId().equals(user.getId());
        boolean isAdmin = user.getRole().name().equals("ADMIN");
        if (!isHost && !isAdmin) {
            throw new AuctionException("Only the tournament host or admin can control the auction.");
        }
    }

    private void runAfterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }

    private String formatLakhs(int lakhs) {
        if (lakhs >= 100) {
            return String.format("%.2f Cr", lakhs / 100.0);
        }
        return lakhs + " L";
    }
}
