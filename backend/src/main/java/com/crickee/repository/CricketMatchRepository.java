package com.crickee.repository;

import com.crickee.model.CricketMatch;
import com.crickee.model.enums.MatchStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CricketMatchRepository extends JpaRepository<CricketMatch, Long> {
    List<CricketMatch> findByTournamentIdOrderByMatchNumberDesc(Long tournamentId);
    List<CricketMatch> findByStatus(MatchStatus status);
    int countByTournamentId(Long tournamentId);
}
