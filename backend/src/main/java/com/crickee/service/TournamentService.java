package com.crickee.service;

import com.crickee.dto.TournamentDtos.*;
import com.crickee.exception.AuctionException;
import com.crickee.exception.ResourceNotFoundException;
import com.crickee.model.AuctionLot;
import com.crickee.model.FranchiseTeam;
import com.crickee.model.Player;
import com.crickee.model.Tournament;
import com.crickee.model.User;
import com.crickee.model.enums.AuctionLotStatus;
import com.crickee.model.enums.AuctionStatus;
import com.crickee.model.enums.FranchiseCode;
import com.crickee.repository.AuctionLotRepository;
import com.crickee.repository.FranchiseTeamRepository;
import com.crickee.repository.PlayerRepository;
import com.crickee.repository.TournamentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.*;

@Service
public class TournamentService {

    private static final String ROOM_CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final TournamentRepository tournamentRepository;
    private final FranchiseTeamRepository teamRepository;
    private final PlayerRepository playerRepository;
    private final AuctionLotRepository lotRepository;
    private final AuthService authService;

    public TournamentService(
            TournamentRepository tournamentRepository,
            FranchiseTeamRepository teamRepository,
            PlayerRepository playerRepository,
            AuctionLotRepository lotRepository,
            AuthService authService) {
        this.tournamentRepository = tournamentRepository;
        this.teamRepository = teamRepository;
        this.playerRepository = playerRepository;
        this.lotRepository = lotRepository;
        this.authService = authService;
    }

    @Transactional(readOnly = true)
    public List<TournamentSummaryDto> listTournaments() {
        return tournamentRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(t -> TournamentSummaryDto.from(t, teamRepository.findByTournamentIdOrderByTotalFantasyPointsDescIdAsc(t.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public TournamentSummaryDto getTournament(Long id) {
        Tournament t = tournamentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tournament not found: " + id));
        return TournamentSummaryDto.from(t, teamRepository.findByTournamentIdOrderByTotalFantasyPointsDescIdAsc(id));
    }

    @Transactional
    public TournamentSummaryDto createTournament(CreateTournamentRequest req, String username) {
        User host = authService.getUserEntity(username);

        int budget = req.budgetPurseLakhs() != null ? req.budgetPurseLakhs() : 10000;
        int minSquad = req.minSquadSize() != null ? req.minSquadSize() : 11;
        int maxSquad = req.maxSquadSize() != null ? req.maxSquadSize() : 18;
        if (minSquad > maxSquad) {
            throw new AuctionException("Minimum squad size cannot exceed maximum squad size");
        }

        Tournament tournament = new Tournament();
        tournament.setName(req.name().trim());
        tournament.setRoomCode(generateUniqueRoomCode());
        tournament.setHostUser(host);
        tournament.setStatus(AuctionStatus.LOBBY);
        tournament.setBudgetPurseLakhs(budget);
        tournament.setMinSquadSize(minSquad);
        tournament.setMaxSquadSize(maxSquad);
        tournament.setMaxOverseasPlayers(req.maxOverseasPlayers() != null ? req.maxOverseasPlayers() : 6);
        tournament.setMaxTeams(req.maxTeams() != null ? req.maxTeams() : 10);
        tournament.setBidTimerSeconds(req.bidTimerSeconds() != null ? req.bidTimerSeconds() : 15);
        tournament.setRtmCardsPerTeam(req.rtmCardsPerTeam() != null ? req.rtmCardsPerTeam() : 2);
        tournament.setRtmEnabled(req.rtmEnabled() == null || req.rtmEnabled());

        tournament = tournamentRepository.save(tournament);

        // Register host's chosen IPL franchise
        FranchiseTeam hostTeam = buildTeam(tournament, host, req.hostFranchiseCode(), false);
        teamRepository.save(hostTeam);

        // Optionally populate AI bots right away for instant solo testing
        int botCount = req.aiBotCount() != null ? req.aiBotCount() : 0;
        if (botCount > 0) {
            addBotsInternal(tournament, botCount);
        }

        // Seed ordered auction lots grouped by IPL Player Sets
        populateAuctionLots(tournament);

        return TournamentSummaryDto.from(
                tournament,
                teamRepository.findByTournamentIdOrderByTotalFantasyPointsDescIdAsc(tournament.getId())
        );
    }

    @Transactional
    public TournamentSummaryDto joinTournament(Long tournamentId, FranchiseCode franchiseCode, String username) {
        Tournament tournament = tournamentRepository.findById(tournamentId)
                .orElseThrow(() -> new ResourceNotFoundException("Tournament not found: " + tournamentId));
        return joinInternal(tournament, franchiseCode, username);
    }

    @Transactional
    public TournamentSummaryDto joinByRoomCode(String roomCode, FranchiseCode franchiseCode, String username) {
        Tournament tournament = tournamentRepository.findByRoomCode(roomCode.trim().toUpperCase())
                .orElseThrow(() -> new ResourceNotFoundException("No auction room found with code: " + roomCode));
        return joinInternal(tournament, franchiseCode, username);
    }

    @Transactional
    public TournamentSummaryDto addAiBots(Long tournamentId, int count, String username) {
        Tournament tournament = tournamentRepository.findById(tournamentId)
                .orElseThrow(() -> new ResourceNotFoundException("Tournament not found: " + tournamentId));
        User user = authService.getUserEntity(username);
        if (!tournament.getHostUser().getId().equals(user.getId()) && !user.getRole().name().equals("ADMIN")) {
            throw new AuctionException("Only the tournament host or admin can add AI franchise bots");
        }
        if (tournament.getStatus() != AuctionStatus.LOBBY) {
            throw new AuctionException("AI bots can only be added while the auction is in LOBBY state");
        }

        addBotsInternal(tournament, count);
        return TournamentSummaryDto.from(
                tournament,
                teamRepository.findByTournamentIdOrderByTotalFantasyPointsDescIdAsc(tournamentId)
        );
    }

    private TournamentSummaryDto joinInternal(Tournament tournament, FranchiseCode franchiseCode, String username) {
        if (tournament.getStatus() != AuctionStatus.LOBBY) {
            throw new AuctionException("Auction has already started; joining is closed.");
        }
        User user = authService.getUserEntity(username);
        if (teamRepository.findByTournamentIdAndOwnerUserId(tournament.getId(), user.getId()).isPresent()) {
            throw new AuctionException("You have already joined this tournament with a franchise.");
        }
        if (teamRepository.countByTournamentId(tournament.getId()) >= tournament.getMaxTeams()) {
            throw new AuctionException("This auction room is full (" + tournament.getMaxTeams() + " teams).");
        }
        if (teamRepository.existsByTournamentIdAndFranchiseCode(tournament.getId(), franchiseCode)) {
            throw new AuctionException("Franchise " + franchiseCode.name() + " is already taken in this tournament.");
        }

        FranchiseTeam team = buildTeam(tournament, user, franchiseCode, false);
        teamRepository.save(team);

        return TournamentSummaryDto.from(
                tournament,
                teamRepository.findByTournamentIdOrderByTotalFantasyPointsDescIdAsc(tournament.getId())
        );
    }

    private void addBotsInternal(Tournament tournament, int count) {
        long currentTeams = teamRepository.countByTournamentId(tournament.getId());
        int availableSlots = (int) Math.max(0, tournament.getMaxTeams() - currentTeams);
        int toAdd = Math.min(count, availableSlots);

        List<FranchiseCode> availableCodes = new ArrayList<>();
        for (FranchiseCode code : FranchiseCode.values()) {
            if (!teamRepository.existsByTournamentIdAndFranchiseCode(tournament.getId(), code)) {
                availableCodes.add(code);
            }
        }
        Collections.shuffle(availableCodes);

        for (int i = 0; i < Math.min(toAdd, availableCodes.size()); i++) {
            FranchiseTeam bot = buildTeam(tournament, null, availableCodes.get(i), true);
            teamRepository.save(bot);
        }
    }

    private FranchiseTeam buildTeam(Tournament tournament, User owner, FranchiseCode code, boolean aiBot) {
        FranchiseTeam team = new FranchiseTeam();
        team.setTournament(tournament);
        team.setOwnerUser(owner);
        team.setFranchiseCode(code);
        team.setTeamName(code.getFullName());
        team.setAiBot(aiBot);
        team.setRemainingPurseLakhs(tournament.getBudgetPurseLakhs());
        team.setSquadCount(0);
        team.setOverseasCount(0);
        team.setRtmCardsRemaining(tournament.isRtmEnabled() ? tournament.getRtmCardsPerTeam() : 0);
        team.setTotalFantasyPoints(0.0);
        return team;
    }

    private void populateAuctionLots(Tournament tournament) {
        List<Player> allPlayers = new ArrayList<>(playerRepository.findAll());
        // Sort by IPL Set order, then base price descending, then rating descending
        allPlayers.sort(Comparator
                .comparingInt((Player p) -> p.getPlayerSet().getOrder())
                .thenComparing(Comparator.comparingInt(Player::getBasePriceLakhs).reversed())
                .thenComparing(Comparator.comparingInt(Player::getOverallRating).reversed()));

        int order = 1;
        List<AuctionLot> lots = new ArrayList<>(allPlayers.size());
        for (Player player : allPlayers) {
            AuctionLot lot = new AuctionLot();
            lot.setTournament(tournament);
            lot.setPlayer(player);
            lot.setLotOrder(order++);
            lot.setBasePriceLakhs(player.getBasePriceLakhs());
            lot.setCurrentBidLakhs(0);
            lot.setStatus(AuctionLotStatus.UPCOMING);
            lots.add(lot);
        }
        lotRepository.saveAll(lots);
    }

    private String generateUniqueRoomCode() {
        for (int attempt = 0; attempt < 20; attempt++) {
            StringBuilder sb = new StringBuilder(6);
            for (int i = 0; i < 6; i++) {
                sb.append(ROOM_CODE_CHARS.charAt(RANDOM.nextInt(ROOM_CODE_CHARS.length())));
            }
            String code = sb.toString();
            if (tournamentRepository.findByRoomCode(code).isEmpty()) {
                return code;
            }
        }
        return UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }
}
