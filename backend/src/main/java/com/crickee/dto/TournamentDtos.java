package com.crickee.dto;

import com.crickee.model.FranchiseTeam;
import com.crickee.model.Tournament;
import com.crickee.model.enums.AuctionStatus;
import com.crickee.model.enums.FranchiseCode;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;

public final class TournamentDtos {
    private TournamentDtos() {}

    public record CreateTournamentRequest(
            @NotBlank String name,
            @Min(2000) @Max(25000) Integer budgetPurseLakhs,
            @Min(5) @Max(18) Integer minSquadSize,
            @Min(11) @Max(25) Integer maxSquadSize,
            @Min(2) @Max(10) Integer maxOverseasPlayers,
            @Min(2) @Max(10) Integer maxTeams,
            @Min(8) @Max(30) Integer bidTimerSeconds,
            @Min(0) @Max(5) Integer rtmCardsPerTeam,
            Boolean rtmEnabled,
            @NotNull FranchiseCode hostFranchiseCode,
            @Min(0) @Max(9) Integer aiBotCount
    ) {}

    public record JoinTournamentRequest(
            @NotNull FranchiseCode franchiseCode
    ) {}

    public record JoinByCodeRequest(
            @NotBlank String roomCode,
            @NotNull FranchiseCode franchiseCode
    ) {}

    public record AddBotsRequest(
            @Min(1) @Max(9) int count
    ) {}

    public record FranchiseTeamDto(
            Long id,
            Long tournamentId,
            FranchiseCode franchiseCode,
            String teamName,
            String primaryColor,
            String secondaryColor,
            Long ownerUserId,
            String ownerDisplayName,
            boolean aiBot,
            int remainingPurseLakhs,
            int squadCount,
            int overseasCount,
            int rtmCardsRemaining,
            double totalFantasyPoints
    ) {
        public static FranchiseTeamDto from(FranchiseTeam t) {
            return new FranchiseTeamDto(
                    t.getId(),
                    t.getTournament().getId(),
                    t.getFranchiseCode(),
                    t.getTeamName(),
                    t.getFranchiseCode().getPrimaryColor(),
                    t.getFranchiseCode().getSecondaryColor(),
                    t.getOwnerUser() != null ? t.getOwnerUser().getId() : null,
                    t.getOwnerUser() != null ? t.getOwnerUser().getDisplayName() : "AI Franchise Bot",
                    t.isAiBot(),
                    t.getRemainingPurseLakhs(),
                    t.getSquadCount(),
                    t.getOverseasCount(),
                    t.getRtmCardsRemaining(),
                    t.getTotalFantasyPoints()
            );
        }
    }

    public record TournamentSummaryDto(
            Long id,
            String name,
            String roomCode,
            Long hostUserId,
            String hostDisplayName,
            AuctionStatus status,
            int budgetPurseLakhs,
            int minSquadSize,
            int maxSquadSize,
            int maxOverseasPlayers,
            int maxTeams,
            int bidTimerSeconds,
            int rtmCardsPerTeam,
            boolean rtmEnabled,
            boolean acceleratedRoundTriggered,
            Instant createdAt,
            List<FranchiseTeamDto> teams
    ) {
        public static TournamentSummaryDto from(Tournament t, List<FranchiseTeam> teams) {
            return new TournamentSummaryDto(
                    t.getId(),
                    t.getName(),
                    t.getRoomCode(),
                    t.getHostUser().getId(),
                    t.getHostUser().getDisplayName(),
                    t.getStatus(),
                    t.getBudgetPurseLakhs(),
                    t.getMinSquadSize(),
                    t.getMaxSquadSize(),
                    t.getMaxOverseasPlayers(),
                    t.getMaxTeams(),
                    t.getBidTimerSeconds(),
                    t.getRtmCardsPerTeam(),
                    t.isRtmEnabled(),
                    t.isAcceleratedRoundTriggered(),
                    t.getCreatedAt(),
                    teams.stream().map(FranchiseTeamDto::from).toList()
            );
        }
    }
}
