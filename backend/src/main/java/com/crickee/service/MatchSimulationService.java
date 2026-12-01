package com.crickee.service;

import com.crickee.dto.MatchDtos.*;
import com.crickee.exception.AuctionException;
import com.crickee.exception.ResourceNotFoundException;
import com.crickee.fantasy.FantasyPointCalculator;
import com.crickee.model.*;
import com.crickee.model.enums.MatchStatus;
import com.crickee.model.enums.PlayerRole;
import com.crickee.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Automated match-score simulation engine + Admin scorecard overrides.
 * Runs a scheduled background job to advance LIVE matches over-by-over,
 * recomputes OOP Captain/Vice-Captain fantasy points, updates live leaderboards,
 * and broadcasts live score updates via STOMP WebSocket.
 */
@Service
public class MatchSimulationService {

    private static final Logger log = LoggerFactory.getLogger(MatchSimulationService.class);

    private static final List<String> IPL_VENUES = List.of(
            "Wankhede Stadium, Mumbai",
            "M. Chinnaswamy Stadium, Bengaluru",
            "MA Chidambaram Stadium, Chennai",
            "Eden Gardens, Kolkata",
            "Narendra Modi Stadium, Ahmedabad",
            "Rajiv Gandhi Intl. Stadium, Hyderabad",
            "Sawai Mansingh Stadium, Jaipur",
            "Arun Jaitley Stadium, Delhi"
    );

    private final TournamentRepository tournamentRepository;
    private final CricketMatchRepository matchRepository;
    private final PlayerMatchPerformanceRepository performanceRepository;
    private final SquadPlayerRepository squadPlayerRepository;
    private final FranchiseTeamRepository teamRepository;
    private final PlayerRepository playerRepository;
    private final FantasyPointCalculator fantasyPointCalculator;
    private final SquadService squadService;
    private final LeaderboardService leaderboardService;
    private final SimpMessagingTemplate messagingTemplate;
    private final boolean simulatorEnabled;

    public MatchSimulationService(
            TournamentRepository tournamentRepository,
            CricketMatchRepository matchRepository,
            PlayerMatchPerformanceRepository performanceRepository,
            SquadPlayerRepository squadPlayerRepository,
            FranchiseTeamRepository teamRepository,
            PlayerRepository playerRepository,
            FantasyPointCalculator fantasyPointCalculator,
            SquadService squadService,
            LeaderboardService leaderboardService,
            SimpMessagingTemplate messagingTemplate,
            @Value("${crickee.match-simulator.enabled:true}") boolean simulatorEnabled) {
        this.tournamentRepository = tournamentRepository;
        this.matchRepository = matchRepository;
        this.performanceRepository = performanceRepository;
        this.squadPlayerRepository = squadPlayerRepository;
        this.teamRepository = teamRepository;
        this.playerRepository = playerRepository;
        this.fantasyPointCalculator = fantasyPointCalculator;
        this.squadService = squadService;
        this.leaderboardService = leaderboardService;
        this.messagingTemplate = messagingTemplate;
        this.simulatorEnabled = simulatorEnabled;
    }

    @Transactional(readOnly = true)
    public List<CricketMatchDto> listMatches(Long tournamentId) {
        return matchRepository.findByTournamentIdOrderByMatchNumberDesc(tournamentId).stream()
                .map(m -> CricketMatchDto.from(m, performanceRepository.findByMatchIdOrderByBaseFantasyPointsDesc(m.getId())))
                .toList();
    }

    @Transactional
    public CricketMatchDto createMatch(Long tournamentId, CreateMatchRequest request) {
        Tournament tournament = tournamentRepository.findById(tournamentId)
                .orElseThrow(() -> new ResourceNotFoundException("Tournament not found: " + tournamentId));

        List<SquadPlayer> boughtPlayers = squadPlayerRepository.findByTeamTournamentId(tournamentId);
        if (boughtPlayers.isEmpty()) {
            throw new AuctionException("At least one player must be bought in the auction before creating a fantasy match.");
        }

        // Ensure every participating team has a valid Playing XI & Captain/VC set
        List<FranchiseTeam> teams = teamRepository.findByTournamentIdOrderByTotalFantasyPointsDescIdAsc(tournamentId);
        for (FranchiseTeam team : teams) {
            squadService.autoSelectOptimalLineup(team.getId());
        }

        int matchNumber = matchRepository.countByTournamentId(tournamentId) + 1;
        CricketMatch match = new CricketMatch();
        match.setTournament(tournament);
        match.setMatchNumber(matchNumber);
        match.setTitle(request.title().trim());
        match.setVenue(request.venue() != null && !request.venue().isBlank()
                ? request.venue().trim()
                : IPL_VENUES.get((matchNumber - 1) % IPL_VENUES.size()));
        match.setStatus(Boolean.TRUE.equals(request.startLiveImmediately()) ? MatchStatus.LIVE : MatchStatus.SCHEDULED);
        match.setOversCompleted(0);
        match.setSummary("Matchday " + matchNumber + " — Toss complete, players taking the field!");
        match = matchRepository.save(match);

        // Initialize performances for all bought players in this tournament
        List<PlayerMatchPerformance> perfs = new ArrayList<>();
        Set<Long> seenPlayerIds = new HashSet<>();
        for (SquadPlayer sp : boughtPlayers) {
            if (seenPlayerIds.add(sp.getPlayer().getId())) {
                PlayerMatchPerformance perf = new PlayerMatchPerformance(match, sp.getPlayer());
                perf.setBaseFantasyPoints(FantasyPointCalculator.PLAYING_XI_BONUS);
                perfs.add(perf);
            }
        }
        performanceRepository.saveAll(perfs);

        if (match.getStatus() == MatchStatus.LIVE) {
            advanceMatchInternal(match, 4);
        }

        return CricketMatchDto.from(match, performanceRepository.findByMatchIdOrderByBaseFantasyPointsDesc(match.getId()));
    }

    /**
     * Instantly simulates a full 20-over match (or finishes an in-progress LIVE match)
     * and updates all squad & leaderboard standings immediately.
     */
    @Transactional
    public CricketMatchDto simulateFullMatch(Long matchId) {
        CricketMatch match = matchRepository.findById(matchId)
                .orElseThrow(() -> new ResourceNotFoundException("Match not found: " + matchId));
        if (match.getStatus() == MatchStatus.COMPLETED) {
            throw new AuctionException("Match is already completed.");
        }
        match.setStatus(MatchStatus.LIVE);
        int remainingOvers = Math.max(1, 20 - match.getOversCompleted());
        advanceMatchInternal(match, remainingOvers);
        return CricketMatchDto.from(match, performanceRepository.findByMatchIdOrderByBaseFantasyPointsDesc(match.getId()));
    }

    /**
     * Admin override to enter or adjust official match stats for a player,
     * immediately recalculating OOP fantasy points and live leaderboard rankings.
     */
    @Transactional
    public CricketMatchDto overrideScorecard(Long matchId, ScorecardOverrideRequest req) {
        CricketMatch match = matchRepository.findById(matchId)
                .orElseThrow(() -> new ResourceNotFoundException("Match not found: " + matchId));
        Player player = playerRepository.findById(req.playerId())
                .orElseThrow(() -> new ResourceNotFoundException("Player not found: " + req.playerId()));

        PlayerMatchPerformance perf = performanceRepository.findByMatchIdAndPlayerId(matchId, player.getId())
                .orElseGet(() -> new PlayerMatchPerformance(match, player));

        perf.setRunsScored(Math.max(0, req.runsScored()));
        perf.setBallsFaced(Math.max(0, req.ballsFaced()));
        perf.setFours(Math.max(0, req.fours()));
        perf.setSixes(Math.max(0, req.sixes()));
        perf.setDismissed(req.dismissed());
        perf.setOversBowled(Math.max(0.0, req.oversBowled()));
        perf.setMaidens(Math.max(0, req.maidens()));
        perf.setRunsConceded(Math.max(0, req.runsConceded()));
        perf.setWicketsTaken(Math.max(0, req.wicketsTaken()));
        perf.setCatches(Math.max(0, req.catches()));
        perf.setStumpings(Math.max(0, req.stumpings()));
        perf.setRunOuts(Math.max(0, req.runOuts()));
        perf.setBaseFantasyPoints(fantasyPointCalculator.calculateBasePoints(perf));
        performanceRepository.save(perf);

        match.setUpdatedAt(Instant.now());
        match.setSummary("Scorecard updated by Admin • " + player.getName() + " (" + perf.getBaseFantasyPoints() + " pts)");
        matchRepository.save(match);

        recalculateTournamentStandings(match.getTournament().getId());
        broadcastScoreUpdate(match);

        return CricketMatchDto.from(match, performanceRepository.findByMatchIdOrderByBaseFantasyPointsDesc(matchId));
    }

    /**
     * Automated background match-score updater: ticks every 15 seconds,
     * advancing all LIVE matches by 4 overs and pushing real-time fantasy leaderboard updates.
     */
    @Scheduled(fixedDelayString = "${crickee.match-simulator.tick-interval-ms:15000}")
    @Transactional
    public void scheduledAutomatedScoreUpdate() {
        if (!simulatorEnabled) {
            return;
        }
        List<CricketMatch> liveMatches = matchRepository.findByStatus(MatchStatus.LIVE);
        for (CricketMatch match : liveMatches) {
            try {
                advanceMatchInternal(match, 4);
            } catch (Exception ex) {
                log.error("Automated match update failed for match {}", match.getId(), ex);
            }
        }
    }

    private void advanceMatchInternal(CricketMatch match, int oversToAdd) {
        int newOvers = Math.min(20, match.getOversCompleted() + oversToAdd);
        double progressFraction = oversToAdd / 20.0;
        ThreadLocalRandom rng = ThreadLocalRandom.current();

        List<PlayerMatchPerformance> performances = performanceRepository.findByMatchIdOrderByBaseFantasyPointsDesc(match.getId());
        for (PlayerMatchPerformance perf : performances) {
            Player player = perf.getPlayer();
            double skillFactor = 0.75 + ((player.getOverallRating() - 70) / 50.0); // ~0.75 to 1.33
            PlayerRole role = player.getRole();

            // Batting progression
            if (!perf.isDismissed() && (role == PlayerRole.BATSMAN || role == PlayerRole.WICKET_KEEPER
                    || role == PlayerRole.ALL_ROUNDER || rng.nextDouble() < 0.25)) {
                double batChance = (role == PlayerRole.BOWLER) ? 0.2 : 0.75;
                if (rng.nextDouble() < batChance) {
                    int ballsAdded = rng.nextInt(3, 12);
                    int runsAdded = (int) Math.round(ballsAdded * (1.1 + rng.nextDouble() * 0.9) * skillFactor * Math.max(0.5, progressFraction * 4));
                    runsAdded = Math.min(runsAdded, ballsAdded * 3);
                    int foursAdded = runsAdded / 10;
                    int sixesAdded = runsAdded >= 14 ? rng.nextInt(0, Math.max(1, runsAdded / 12)) : 0;

                    perf.setBallsFaced(perf.getBallsFaced() + ballsAdded);
                    perf.setRunsScored(perf.getRunsScored() + runsAdded);
                    perf.setFours(perf.getFours() + foursAdded);
                    perf.setSixes(perf.getSixes() + sixesAdded);
                    if (rng.nextDouble() < 0.28 * Math.max(1.0, progressFraction * 4)) {
                        perf.setDismissed(true);
                    }
                }
            }

            // Bowling progression
            if (role == PlayerRole.BOWLER || role == PlayerRole.ALL_ROUNDER) {
                double maxOvers = (role == PlayerRole.BOWLER) ? 4.0 : 3.0;
                if (perf.getOversBowled() < maxOvers && rng.nextDouble() < 0.8) {
                    double addOvers = Math.min(maxOvers - perf.getOversBowled(), Math.max(1.0, Math.round(progressFraction * 4.0)));
                    int runsConceded = (int) Math.round(addOvers * (6.2 + rng.nextDouble() * 4.5) / Math.max(0.85, skillFactor));
                    int wickets = rng.nextDouble() < (0.35 * skillFactor * Math.min(2.0, addOvers)) ? rng.nextInt(1, 3) : 0;
                    if (perf.getWicketsTaken() + wickets > 5) {
                        wickets = Math.max(0, 5 - perf.getWicketsTaken());
                    }
                    int maiden = (runsConceded <= 2 && addOvers >= 1.0 && rng.nextDouble() < 0.15) ? 1 : 0;

                    perf.setOversBowled(perf.getOversBowled() + addOvers);
                    perf.setRunsConceded(perf.getRunsConceded() + runsConceded);
                    perf.setWicketsTaken(perf.getWicketsTaken() + wickets);
                    perf.setMaidens(perf.getMaidens() + maiden);
                }
            }

            // Fielding progression
            if (rng.nextDouble() < 0.22 * Math.max(1.0, progressFraction * 4)) {
                perf.setCatches(perf.getCatches() + 1);
            }
            if (role == PlayerRole.WICKET_KEEPER && rng.nextDouble() < 0.18 * Math.max(1.0, progressFraction * 4)) {
                perf.setStumpings(perf.getStumpings() + 1);
            }
            if (rng.nextDouble() < 0.08 * Math.max(1.0, progressFraction * 4)) {
                perf.setRunOuts(perf.getRunOuts() + 1);
            }

            perf.setBaseFantasyPoints(fantasyPointCalculator.calculateBasePoints(perf));
        }

        performanceRepository.saveAll(performances);

        match.setOversCompleted(newOvers);
        match.setUpdatedAt(Instant.now());

        PlayerMatchPerformance topPerf = performances.stream()
                .max(Comparator.comparingDouble(PlayerMatchPerformance::getBaseFantasyPoints))
                .orElse(null);

        if (newOvers >= 20) {
            match.setStatus(MatchStatus.COMPLETED);
            match.setSummary(topPerf != null
                    ? "Full Time (20 ov) • POTM: " + topPerf.getPlayer().getName() + " (" + topPerf.getBaseFantasyPoints() + " pts)"
                    : "Match completed (20 overs).");
        } else {
            match.setSummary(topPerf != null
                    ? "LIVE • " + newOvers + "/20 overs • Leader: " + topPerf.getPlayer().getName() + " (" + topPerf.getBaseFantasyPoints() + " pts)"
                    : "LIVE • " + newOvers + "/20 overs completed");
        }
        matchRepository.save(match);

        recalculateTournamentStandings(match.getTournament().getId());
        broadcastScoreUpdate(match);
    }

    /**
     * Recomputes every SquadPlayer's effective fantasy points (applying OOP Captain 2x /
     * Vice-Captain 1.5x multipliers) and persists updated FranchiseTeam totals.
     */
    @Transactional
    public void recalculateTournamentStandings(Long tournamentId) {
        List<PlayerMatchPerformance> allPerfs = performanceRepository.findByMatchTournamentId(tournamentId);
        Map<Long, Double> totalBasePointsByPlayer = new HashMap<>();
        for (PlayerMatchPerformance perf : allPerfs) {
            totalBasePointsByPlayer.merge(perf.getPlayer().getId(), perf.getBaseFantasyPoints(), Double::sum);
        }

        List<SquadPlayer> squadPlayers = squadPlayerRepository.findByTeamTournamentId(tournamentId);
        Map<Long, Double> teamTotals = new HashMap<>();

        for (SquadPlayer sp : squadPlayers) {
            double playerBase = totalBasePointsByPlayer.getOrDefault(sp.getPlayer().getId(), 0.0);
            double effective = sp.isInPlayingXi()
                    ? fantasyPointCalculator.applyRoleMultiplier(playerBase, sp)
                    : 0.0;
            sp.setTotalFantasyPoints(effective);
            teamTotals.merge(sp.getTeam().getId(), effective, Double::sum);
        }
        squadPlayerRepository.saveAll(squadPlayers);

        List<FranchiseTeam> teams = teamRepository.findByTournamentIdOrderByTotalFantasyPointsDescIdAsc(tournamentId);
        for (FranchiseTeam team : teams) {
            double total = Math.round(teamTotals.getOrDefault(team.getId(), 0.0) * 10.0) / 10.0;
            team.setTotalFantasyPoints(total);
        }
        teamRepository.saveAll(teams);
    }

    private void broadcastScoreUpdate(CricketMatch match) {
        Long tournamentId = match.getTournament().getId();
        LeaderboardResponseDto leaderboard = leaderboardService.getLeaderboard(tournamentId);
        messagingTemplate.convertAndSend("/topic/tournament/" + tournamentId + "/scores", leaderboard);
    }
}
