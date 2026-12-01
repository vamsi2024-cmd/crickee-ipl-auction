package com.crickee.repository;

import com.crickee.model.AuctionLot;
import com.crickee.model.enums.AuctionLotStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AuctionLotRepository extends JpaRepository<AuctionLot, Long> {

    List<AuctionLot> findByTournamentIdOrderByLotOrderAsc(Long tournamentId);

    List<AuctionLot> findByTournamentIdAndStatusOrderByLotOrderAsc(Long tournamentId, AuctionLotStatus status);

    Optional<AuctionLot> findFirstByTournamentIdAndStatusOrderByLotOrderAsc(Long tournamentId, AuctionLotStatus status);

    Optional<AuctionLot> findFirstByTournamentIdAndStatusInOrderByLotOrderAsc(Long tournamentId, Collection<AuctionLotStatus> statuses);

    long countByTournamentIdAndStatus(Long tournamentId, AuctionLotStatus status);

    /**
     * Acquires a database-level pessimistic write lock (SELECT ... FOR UPDATE) on the active lot
     * to serialize concurrent bid submissions and timer-triggered lot resolution.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT l FROM AuctionLot l WHERE l.id = :id")
    Optional<AuctionLot> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT l FROM AuctionLot l WHERE l.tournament.id = :tournamentId AND l.status IN :statuses ORDER BY l.lotOrder ASC")
    List<AuctionLot> findActiveLotsForUpdate(@Param("tournamentId") Long tournamentId,
                                             @Param("statuses") Collection<AuctionLotStatus> statuses);
}
