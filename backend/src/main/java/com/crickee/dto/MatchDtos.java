package com.crickee.dto;

import com.crickee.dto.PlayerDtos.PlayerDto;
import com.crickee.dto.TournamentDtos.FranchiseTeamDto;
import com.crickee.model.CricketMatch;
import com.crickee.model.PlayerMatchPerformance;
import com.crickee.model.enums.MatchStatus;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.util.List;

public final class MatchDtos {
    private MatchDtos() {}

    public record CreateMatchRequest(
            @NotBlank String title,
            String venue,
            Boolean startLiveImmediately
    ) {}

    public record ScorecardOverrideRequest(
            Long playerId,
            int runsScored,
            int ballsFaced,
            int fours,
            int sixes,
            boolean dismissed,
            double oversBowled,
            int maidens,
            int runsConceded,
            int wicketsTaken,
            int catches,
            int stumpings,
            int runOuts
    ) {}

    public record PlayerPerformanceDto(
            Long id,
            Long matchId,
            PlayerDto player,
            int runsScored,
            int ballsFaced,
            int fours,
            int sixes,
            boolean dismissed,
            double oversBowled,
            int maidens,
            int runsConceded,
            int wicketsTaken,
            int catches,
            int stumpings,
            int runOuts,
            double baseFantasyPoints
    ) {
        public static PlayerPerformanceDto from(PlayerMatchPerformance p) {
            return new PlayerPerformanceDto(
                    p.getId(),
                    p.getMatch().getId(),
                    PlayerDto.from(p.getPlayer()),
                    p.getRunsScored(),
                    p.getBallsFaced(),
                    p.getFours(),
                    p.getSixes(),
                    p.isDismissed(),
                    p.getOversBowled(),
                    p.getMaidens(),
                    p.getRunsConceded(),
                    p.getWicketsTaken(),
                    p.getCatches(),
                    p.getStumpings(),
                    p.getRunOuts(),
                    p.getBaseFantasyPoints()
            );
        }
    }

    public record CricketMatchDto(
            Long id,
            Long tournamentId,
            int matchNumber,
            String title,
            String venue,
            MatchStatus status,
            int oversCompleted,
            String summary,
            Instant updatedAt,
            List<PlayerPerformanceDto> topPerformances
    ) {
        public static CricketMatchDto from(CricketMatch m, List<PlayerMatchPerformance> performances) {
            return new CricketMatchDto(
                    m.getId(),
                    m.getTournament().getId(),
                    m.getMatchNumber(),
                    m.getTitle(),
                    m.getVenue(),
                    m.getStatus(),
                    m.getOversCompleted(),
                    m.getSummary(),
                    m.getUpdatedAt(),
                    performances.stream().map(PlayerPerformanceDto::from).toList()
            );
        }
    }

    public record LeaderboardEntryDto(
            int rank,
            FranchiseTeamDto team,
            String captainName,
            String viceCaptainName,
            double captainPoints,
            double viceCaptainPoints,
            double totalFantasyPoints,
            int playingXiSelected
    ) {}

    public record TopPerformerDto(
            Long playerId,
            String playerName,
            String role,
            String franchiseCode,
            int totalRuns,
            int totalWickets,
            double totalFantasyPoints
    ) {}

    public record LeaderboardResponseDto(
            Long tournamentId,
            String tournamentName,
            int matchesPlayed,
            List<LeaderboardEntryDto> standings,
            List<TopPerformerDto> mvpLeaders,
            List<TopPerformerDto> orangeCapLeaders,
            List<TopPerformerDto> purpleCapLeaders
    ) {}
}
