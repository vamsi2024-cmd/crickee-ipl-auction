package com.crickee.service;

import com.crickee.dto.MatchDtos.*;
import com.crickee.dto.TournamentDtos.FranchiseTeamDto;
import com.crickee.exception.ResourceNotFoundException;
import com.crickee.model.FranchiseTeam;
import com.crickee.model.PlayerMatchPerformance;
import com.crickee.model.SquadPlayer;
import com.crickee.model.Tournament;
import com.crickee.repository.CricketMatchRepository;
import com.crickee.repository.FranchiseTeamRepository;
import com.crickee.repository.PlayerMatchPerformanceRepository;
import com.crickee.repository.SquadPlayerRepository;
import com.crickee.repository.TournamentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class LeaderboardService {

    private final TournamentRepository tournamentRepository;
    private final FranchiseTeamRepository teamRepository;
    private final SquadPlayerRepository squadPlayerRepository;
    private final CricketMatchRepository matchRepository;
    private final PlayerMatchPerformanceRepository performanceRepository;

    public LeaderboardService(
            TournamentRepository tournamentRepository,
            FranchiseTeamRepository teamRepository,
            SquadPlayerRepository squadPlayerRepository,
            CricketMatchRepository matchRepository,
            PlayerMatchPerformanceRepository performanceRepository) {
        this.tournamentRepository = tournamentRepository;
        this.teamRepository = teamRepository;
        this.squadPlayerRepository = squadPlayerRepository;
        this.matchRepository = matchRepository;
        this.performanceRepository = performanceRepository;
    }

    @Transactional(readOnly = true)
    public LeaderboardResponseDto getLeaderboard(Long tournamentId) {
        Tournament tournament = tournamentRepository.findById(tournamentId)
                .orElseThrow(() -> new ResourceNotFoundException("Tournament not found: " + tournamentId));

        List<FranchiseTeam> teams = teamRepository.findByTournamentIdOrderByTotalFantasyPointsDescIdAsc(tournamentId);
        List<SquadPlayer> allSquadPlayers = squadPlayerRepository.findByTeamTournamentId(tournamentId);

        Map<Long, List<SquadPlayer>> squadByTeam = new HashMap<>();
        Map<Long, String> franchiseByPlayer = new HashMap<>();
        for (SquadPlayer sp : allSquadPlayers) {
            squadByTeam.computeIfAbsent(sp.getTeam().getId(), k -> new ArrayList<>()).add(sp);
            franchiseByPlayer.put(sp.getPlayer().getId(), sp.getTeam().getFranchiseCode().name());
        }

        List<LeaderboardEntryDto> standings = new ArrayList<>();
        int rank = 1;
        for (FranchiseTeam team : teams) {
            List<SquadPlayer> squad = squadByTeam.getOrDefault(team.getId(), List.of());
            SquadPlayer captain = squad.stream().filter(SquadPlayer::isCaptain).findFirst().orElse(null);
            SquadPlayer vc = squad.stream().filter(SquadPlayer::isViceCaptain).findFirst().orElse(null);
            int xiSelected = (int) squad.stream().filter(SquadPlayer::isInPlayingXi).count();

            standings.add(new LeaderboardEntryDto(
                    rank++,
                    FranchiseTeamDto.from(team),
                    captain != null ? captain.getPlayer().getName() : "Not Set",
                    vc != null ? vc.getPlayer().getName() : "Not Set",
                    captain != null ? captain.getTotalFantasyPoints() : 0.0,
                    vc != null ? vc.getTotalFantasyPoints() : 0.0,
                    team.getTotalFantasyPoints(),
                    xiSelected
            ));
        }

        // Aggregate Orange Cap, Purple Cap, and MVP leaders across all matches in tournament
        List<PlayerMatchPerformance> performances = performanceRepository.findByMatchTournamentId(tournamentId);
        Map<Long, PlayerAgg> aggMap = new HashMap<>();
        for (PlayerMatchPerformance perf : performances) {
            Long pid = perf.getPlayer().getId();
            PlayerAgg agg = aggMap.computeIfAbsent(pid, k -> new PlayerAgg(
                    pid,
                    perf.getPlayer().getName(),
                    perf.getPlayer().getRole().getDisplayName(),
                    franchiseByPlayer.getOrDefault(pid, "UNSOLD")
            ));
            agg.runs += perf.getRunsScored();
            agg.wickets += perf.getWicketsTaken();
            agg.points += perf.getBaseFantasyPoints();
        }

        List<TopPerformerDto> mvpLeaders = aggMap.values().stream()
                .sorted(Comparator.comparingDouble((PlayerAgg a) -> a.points).reversed())
                .limit(8)
                .map(PlayerAgg::toDto)
                .toList();

        List<TopPerformerDto> orangeCap = aggMap.values().stream()
                .filter(a -> a.runs > 0)
                .sorted(Comparator.comparingInt((PlayerAgg a) -> a.runs).reversed())
                .limit(6)
                .map(PlayerAgg::toDto)
                .toList();

        List<TopPerformerDto> purpleCap = aggMap.values().stream()
                .filter(a -> a.wickets > 0)
                .sorted(Comparator.comparingInt((PlayerAgg a) -> a.wickets).reversed())
                .limit(6)
                .map(PlayerAgg::toDto)
                .toList();

        int matchesPlayed = matchRepository.countByTournamentId(tournamentId);

        return new LeaderboardResponseDto(
                tournament.getId(),
                tournament.getName(),
                matchesPlayed,
                standings,
                mvpLeaders,
                orangeCap,
                purpleCap
        );
    }

    private static final class PlayerAgg {
        final Long playerId;
        final String name;
        final String role;
        final String franchiseCode;
        int runs;
        int wickets;
        double points;

        PlayerAgg(Long playerId, String name, String role, String franchiseCode) {
            this.playerId = playerId;
            this.name = name;
            this.role = role;
            this.franchiseCode = franchiseCode;
        }

        TopPerformerDto toDto() {
            return new TopPerformerDto(
                    playerId,
                    name,
                    role,
                    franchiseCode,
                    runs,
                    wickets,
                    Math.round(points * 10.0) / 10.0
            );
        }
    }
}
