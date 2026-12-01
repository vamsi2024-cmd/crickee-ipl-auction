package com.crickee.repository;

import com.crickee.model.SquadPlayer;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface SquadPlayerRepository extends JpaRepository<SquadPlayer, Long> {
    List<SquadPlayer> findByTeamIdOrderByPurchasePriceLakhsDesc(Long teamId);
    List<SquadPlayer> findByTeamTournamentId(Long tournamentId);
    Optional<SquadPlayer> findByTeamIdAndPlayerId(Long teamId, Long playerId);
}
