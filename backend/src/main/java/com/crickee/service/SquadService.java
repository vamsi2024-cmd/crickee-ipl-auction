package com.crickee.service;

import com.crickee.dto.SquadDtos.*;
import com.crickee.dto.TournamentDtos.FranchiseTeamDto;
import com.crickee.exception.AuctionException;
import com.crickee.exception.ResourceNotFoundException;
import com.crickee.model.FranchiseTeam;
import com.crickee.model.SquadPlayer;
import com.crickee.model.User;
import com.crickee.model.enums.PlayerRole;
import com.crickee.repository.FranchiseTeamRepository;
import com.crickee.repository.SquadPlayerRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class SquadService {

    private final FranchiseTeamRepository teamRepository;
    private final SquadPlayerRepository squadPlayerRepository;
    private final AuthService authService;
    private final ObjectProvider<MatchSimulationService> matchSimulationServiceProvider;

    public SquadService(
            FranchiseTeamRepository teamRepository,
            SquadPlayerRepository squadPlayerRepository,
            AuthService authService,
            ObjectProvider<MatchSimulationService> matchSimulationServiceProvider) {
        this.teamRepository = teamRepository;
        this.squadPlayerRepository = squadPlayerRepository;
        this.authService = authService;
        this.matchSimulationServiceProvider = matchSimulationServiceProvider;
    }

    @Transactional(readOnly = true)
    public SquadOverviewDto getSquadOverview(Long teamId) {
        FranchiseTeam team = teamRepository.findById(teamId)
                .orElseThrow(() -> new ResourceNotFoundException("Franchise team not found: " + teamId));
        List<SquadPlayer> squad = squadPlayerRepository.findByTeamIdOrderByPurchasePriceLakhsDesc(teamId);
        return buildOverview(team, squad);
    }

    @Transactional(readOnly = true)
    public List<SquadOverviewDto> getTournamentSquads(Long tournamentId) {
        List<FranchiseTeam> teams = teamRepository.findByTournamentIdOrderByTotalFantasyPointsDescIdAsc(tournamentId);
        return teams.stream()
                .map(t -> buildOverview(t, squadPlayerRepository.findByTeamIdOrderByPurchasePriceLakhsDesc(t.getId())))
                .toList();
    }

    @Transactional
    public SquadOverviewDto updateLineup(Long teamId, UpdateLineupRequest request, String username) {
        FranchiseTeam team = teamRepository.findById(teamId)
                .orElseThrow(() -> new ResourceNotFoundException("Franchise team not found: " + teamId));
        User user = authService.getUserEntity(username);

        boolean isOwner = team.getOwnerUser() != null && team.getOwnerUser().getId().equals(user.getId());
        boolean isAdmin = user.getRole().name().equals("ADMIN");
        if (!isOwner && !isAdmin) {
            throw new AuctionException("Only the franchise owner or admin can update the Playing XI and Captain/VC");
        }

        List<SquadPlayer> squad = squadPlayerRepository.findByTeamIdOrderByPurchasePriceLakhsDesc(teamId);
        Set<Long> xiIds = request.playingXiPlayerIds() != null
                ? new HashSet<>(request.playingXiPlayerIds())
                : Set.of();

        if (xiIds.size() > 11) {
            throw new AuctionException("Playing XI cannot have more than 11 players");
        }

        if (request.captainPlayerId() != null && request.viceCaptainPlayerId() != null
                && request.captainPlayerId().equals(request.viceCaptainPlayerId())) {
            throw new AuctionException("Captain and Vice-Captain must be two different players");
        }

        int overseasInXi = 0;
        for (SquadPlayer sp : squad) {
            Long pid = sp.getPlayer().getId();
            boolean inXi = xiIds.contains(pid);
            if (inXi && sp.getPlayer().isOverseas()) {
                overseasInXi++;
            }
        }
        if (overseasInXi > 4) {
            throw new AuctionException("IPL Playing XI rule violation: maximum 4 overseas players allowed in Playing XI");
        }

        for (SquadPlayer sp : squad) {
            Long pid = sp.getPlayer().getId();
            boolean inXi = xiIds.contains(pid);
            sp.setInPlayingXi(inXi);
            sp.setCaptain(inXi && pid.equals(request.captainPlayerId()));
            sp.setViceCaptain(inXi && pid.equals(request.viceCaptainPlayerId()));
        }

        squadPlayerRepository.saveAll(squad);
        matchSimulationServiceProvider.ifAvailable(svc -> svc.recalculateTournamentStandings(team.getTournament().getId()));
        FranchiseTeam refreshed = teamRepository.findById(teamId).orElse(team);
        List<SquadPlayer> refreshedSquad = squadPlayerRepository.findByTeamIdOrderByPurchasePriceLakhsDesc(teamId);
        return buildOverview(refreshed, refreshedSquad);
    }

    /**
     * Automatically selects an optimal Playing XI (respecting max 4 overseas) and
     * assigns top-rated players as Captain (2x) and Vice-Captain (1.5x) for AI teams
     * or newly populated squads.
     */
    @Transactional
    public void autoSelectOptimalLineup(Long teamId) {
        List<SquadPlayer> squad = squadPlayerRepository.findByTeamIdOrderByPurchasePriceLakhsDesc(teamId);
        if (squad.isEmpty()) {
            return;
        }
        boolean hasCaptain = squad.stream().anyMatch(SquadPlayer::isCaptain);
        boolean hasXi = squad.stream().anyMatch(SquadPlayer::isInPlayingXi);
        if (hasCaptain && hasXi) {
            return;
        }

        List<SquadPlayer> sortedByRating = squad.stream()
                .sorted((a, b) -> Integer.compare(b.getPlayer().getOverallRating(), a.getPlayer().getOverallRating()))
                .toList();

        int selected = 0;
        int overseas = 0;
        SquadPlayer captain = null;
        SquadPlayer viceCaptain = null;

        for (SquadPlayer sp : sortedByRating) {
            sp.setInPlayingXi(false);
            sp.setCaptain(false);
            sp.setViceCaptain(false);

            if (selected < 11) {
                if (sp.getPlayer().isOverseas() && overseas >= 4) {
                    continue;
                }
                sp.setInPlayingXi(true);
                selected++;
                if (sp.getPlayer().isOverseas()) {
                    overseas++;
                }
                if (captain == null) {
                    sp.setCaptain(true);
                    captain = sp;
                } else if (viceCaptain == null) {
                    sp.setViceCaptain(true);
                    viceCaptain = sp;
                }
            }
        }
        squadPlayerRepository.saveAll(squad);
    }

    private SquadOverviewDto buildOverview(FranchiseTeam team, List<SquadPlayer> squad) {
        int totalSpent = squad.stream().mapToInt(SquadPlayer::getPurchasePriceLakhs).sum();
        int xiCount = (int) squad.stream().filter(SquadPlayer::isInPlayingXi).count();
        int xiOverseas = (int) squad.stream().filter(sp -> sp.isInPlayingXi() && sp.getPlayer().isOverseas()).count();
        int batsmen = (int) squad.stream().filter(sp -> sp.getPlayer().getRole() == PlayerRole.BATSMAN).count();
        int bowlers = (int) squad.stream().filter(sp -> sp.getPlayer().getRole() == PlayerRole.BOWLER).count();
        int allRounders = (int) squad.stream().filter(sp -> sp.getPlayer().getRole() == PlayerRole.ALL_ROUNDER).count();
        int keepers = (int) squad.stream().filter(sp -> sp.getPlayer().getRole() == PlayerRole.WICKET_KEEPER).count();

        return new SquadOverviewDto(
                FranchiseTeamDto.from(team),
                squad.stream().map(SquadPlayerDto::from).toList(),
                totalSpent,
                xiCount,
                xiOverseas,
                batsmen,
                bowlers,
                allRounders,
                keepers
        );
    }
}
