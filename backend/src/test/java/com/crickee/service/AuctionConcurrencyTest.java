package com.crickee.service;

import com.crickee.dto.AuctionDtos.AuctionStateDto;
import com.crickee.dto.TournamentDtos.CreateTournamentRequest;
import com.crickee.dto.TournamentDtos.TournamentSummaryDto;
import com.crickee.model.enums.FranchiseCode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies transactional PESSIMISTIC_WRITE locking prevents race conditions
 * when multiple franchises submit identical bids simultaneously for the same player.
 */
@SpringBootTest
@ActiveProfiles("dev")
class AuctionConcurrencyTest {

    @Autowired
    private TournamentService tournamentService;

    @Autowired
    private AuctionService auctionService;

    @Test
    void onlyOneConcurrentBidAtSamePriceSucceeds() throws Exception {
        TournamentSummaryDto tournament = tournamentService.createTournament(
                new CreateTournamentRequest(
                        "Concurrency Test Auction",
                        10000, 11, 18, 6, 8, 25, 2, true,
                        FranchiseCode.CSK, 3
                ),
                "admin"
        );

        AuctionStateDto state = auctionService.startAuction(tournament.id(), "admin");
        Long lotId = state.currentLot().id();
        int openingBid = state.currentLot().basePriceLakhs();

        List<Long> teamIds = tournament.teams().stream().map(t -> t.id()).toList();
        ExecutorService pool = Executors.newFixedThreadPool(teamIds.size());
        CountDownLatch ready = new CountDownLatch(teamIds.size());
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger(0);

        List<Future<?>> futures = new ArrayList<>();
        for (Long teamId : teamIds) {
            futures.add(pool.submit(() -> {
                ready.countDown();
                try {
                    start.await();
                    auctionService.placeBidForTeam(tournament.id(), lotId, teamId, openingBid);
                    successes.incrementAndGet();
                } catch (Exception ignored) {
                    // Expected rejection for losing concurrent bidders
                }
            }));
        }

        assertTrue(ready.await(5, TimeUnit.SECONDS));
        start.countDown();
        for (Future<?> f : futures) {
            f.get(10, TimeUnit.SECONDS);
        }
        pool.shutdownNow();

        // Exactly ONE franchise must win the opening bid at that exact price
        assertEquals(1, successes.get());

        // Cleanup timer
        auctionService.completeAuctionNow(tournament.id(), "admin");
    }
}
