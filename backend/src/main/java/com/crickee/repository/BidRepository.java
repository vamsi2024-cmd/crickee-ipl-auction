package com.crickee.repository;

import com.crickee.model.Bid;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface BidRepository extends JpaRepository<Bid, Long> {
    List<Bid> findByAuctionLotIdOrderByPlacedAtDesc(Long auctionLotId);
    List<Bid> findTop25ByAuctionLotTournamentIdOrderByPlacedAtDesc(Long tournamentId);
}
