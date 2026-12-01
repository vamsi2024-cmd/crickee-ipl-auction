package com.crickee.dto;

import com.crickee.model.Player;
import com.crickee.model.enums.FranchiseCode;
import com.crickee.model.enums.PlayerRole;
import com.crickee.model.enums.PlayerSet;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public final class PlayerDtos {
    private PlayerDtos() {}

    public record PlayerDto(
            Long id,
            String name,
            String nationality,
            boolean overseas,
            int age,
            PlayerRole role,
            String roleLabel,
            PlayerSet playerSet,
            String setLabel,
            int basePriceLakhs,
            FranchiseCode previousFranchise,
            String battingStyle,
            String bowlingStyle,
            int overallRating,
            int matchesPlayed,
            int totalRuns,
            double battingAverage,
            double strikeRate,
            int totalWickets,
            double economyRate,
            String bio
    ) {
        public static PlayerDto from(Player p) {
            return new PlayerDto(
                    p.getId(),
                    p.getName(),
                    p.getNationality(),
                    p.isOverseas(),
                    p.getAge(),
                    p.getRole(),
                    p.getRole().getDisplayName(),
                    p.getPlayerSet(),
                    p.getPlayerSet().getLabel(),
                    p.getBasePriceLakhs(),
                    p.getPreviousFranchise(),
                    p.getBattingStyle(),
                    p.getBowlingStyle(),
                    p.getOverallRating(),
                    p.getMatchesPlayed(),
                    p.getTotalRuns(),
                    p.getBattingAverage(),
                    p.getStrikeRate(),
                    p.getTotalWickets(),
                    p.getEconomyRate(),
                    p.getBio()
            );
        }
    }

    public record CreatePlayerRequest(
            @NotBlank String name,
            @NotBlank String nationality,
            boolean overseas,
            @Min(16) @Max(50) int age,
            @NotNull PlayerRole role,
            @NotNull PlayerSet playerSet,
            @Min(20) @Max(500) int basePriceLakhs,
            FranchiseCode previousFranchise,
            String battingStyle,
            String bowlingStyle,
            @Min(50) @Max(99) int overallRating,
            int matchesPlayed,
            int totalRuns,
            double battingAverage,
            double strikeRate,
            int totalWickets,
            double economyRate,
            String bio
    ) {}
}
