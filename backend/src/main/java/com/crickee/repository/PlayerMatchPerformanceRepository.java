package com.crickee.repository;

import com.crickee.model.PlayerMatchPerformance;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PlayerMatchPerformanceRepository extends JpaRepository<PlayerMatchPerformance, Long> {
    List<PlayerMatchPerformance> findByMatchIdOrderByBaseFantasyPointsDesc(Long matchId);
    List<PlayerMatchPerformance> findByMatchTournamentId(Long tournamentId);
    Optional<PlayerMatchPerformance> findByMatchIdAndPlayerId(Long matchId, Long playerId);
}
