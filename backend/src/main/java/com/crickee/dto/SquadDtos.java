package com.crickee.dto;

import com.crickee.dto.PlayerDtos.PlayerDto;
import com.crickee.dto.TournamentDtos.FranchiseTeamDto;
import com.crickee.model.SquadPlayer;

import java.util.List;

public final class SquadDtos {
    private SquadDtos() {}

    public record SquadPlayerDto(
            Long id,
            Long teamId,
            PlayerDto player,
            int purchasePriceLakhs,
            boolean acquiredViaRtm,
            boolean inPlayingXi,
            boolean captain,
            boolean viceCaptain,
            double multiplier,
            double totalFantasyPoints
    ) {
        public static SquadPlayerDto from(SquadPlayer sp) {
            double mult = sp.isCaptain() ? 2.0 : (sp.isViceCaptain() ? 1.5 : 1.0);
            return new SquadPlayerDto(
                    sp.getId(),
                    sp.getTeam().getId(),
                    PlayerDto.from(sp.getPlayer()),
                    sp.getPurchasePriceLakhs(),
                    sp.isAcquiredViaRtm(),
                    sp.isInPlayingXi(),
                    sp.isCaptain(),
                    sp.isViceCaptain(),
                    mult,
                    sp.getTotalFantasyPoints()
            );
        }
    }

    public record SquadOverviewDto(
            FranchiseTeamDto team,
            List<SquadPlayerDto> players,
            int totalSpentLakhs,
            int playingXiCount,
            int playingXiOverseasCount,
            int batsmenCount,
            int bowlersCount,
            int allRoundersCount,
            int wicketKeepersCount
    ) {}

    public record UpdateLineupRequest(
            List<Long> playingXiPlayerIds,
            Long captainPlayerId,
            Long viceCaptainPlayerId
    ) {}
}
