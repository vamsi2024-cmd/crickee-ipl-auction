package com.crickee.repository;

import com.crickee.model.FranchiseTeam;
import com.crickee.model.enums.FranchiseCode;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface FranchiseTeamRepository extends JpaRepository<FranchiseTeam, Long> {

    List<FranchiseTeam> findByTournamentIdOrderByTotalFantasyPointsDescIdAsc(Long tournamentId);

    Optional<FranchiseTeam> findByTournamentIdAndFranchiseCode(Long tournamentId, FranchiseCode franchiseCode);

    Optional<FranchiseTeam> findByTournamentIdAndOwnerUserId(Long tournamentId, Long ownerUserId);

    boolean existsByTournamentIdAndFranchiseCode(Long tournamentId, FranchiseCode franchiseCode);

    long countByTournamentId(Long tournamentId);

    /**
     * Pessimistic write lock on the FranchiseTeam row during concurrent bid placement
     * and lot resolution so remainingPurse, squadCount, and overseasCount remain strictly consistent.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM FranchiseTeam t WHERE t.id = :id")
    Optional<FranchiseTeam> findByIdForUpdate(@Param("id") Long id);
}
