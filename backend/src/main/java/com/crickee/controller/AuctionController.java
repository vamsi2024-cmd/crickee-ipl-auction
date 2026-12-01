package com.crickee.controller;

import com.crickee.dto.AuctionDtos.*;
import com.crickee.service.AuctionService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auctions/{tournamentId}")
public class AuctionController {

    private final AuctionService auctionService;

    public AuctionController(AuctionService auctionService) {
        this.auctionService = auctionService;
    }

    @GetMapping("/state")
    public ResponseEntity<AuctionStateDto> getState(@PathVariable Long tournamentId) {
        return ResponseEntity.ok(auctionService.getAuctionState(tournamentId));
    }

    @PostMapping("/start")
    public ResponseEntity<AuctionStateDto> start(@PathVariable Long tournamentId, Authentication authentication) {
        return ResponseEntity.ok(auctionService.startAuction(tournamentId, authentication.getName()));
    }

    @PostMapping("/pause")
    public ResponseEntity<AuctionStateDto> pause(@PathVariable Long tournamentId, Authentication authentication) {
        return ResponseEntity.ok(auctionService.pauseAuction(tournamentId, authentication.getName()));
    }

    @PostMapping("/accelerated")
    public ResponseEntity<AuctionStateDto> startAccelerated(@PathVariable Long tournamentId, Authentication authentication) {
        return ResponseEntity.ok(auctionService.startAcceleratedRound(tournamentId, authentication.getName()));
    }

    @PostMapping("/resolve-now")
    public ResponseEntity<AuctionStateDto> resolveNow(@PathVariable Long tournamentId, Authentication authentication) {
        return ResponseEntity.ok(auctionService.forceResolveActiveLot(tournamentId, authentication.getName()));
    }

    @PostMapping("/complete")
    public ResponseEntity<AuctionStateDto> complete(@PathVariable Long tournamentId, Authentication authentication) {
        return ResponseEntity.ok(auctionService.completeAuctionNow(tournamentId, authentication.getName()));
    }

    @PostMapping("/bid")
    public ResponseEntity<BidDto> placeBid(
            @PathVariable Long tournamentId,
            @RequestBody(required = false) PlaceBidRequest request,
            Authentication authentication) {
        PlaceBidRequest req = request != null ? request : new PlaceBidRequest(null, null);
        return ResponseEntity.ok(auctionService.placeBidForUser(tournamentId, req, authentication.getName()));
    }

    @PostMapping("/rtm")
    public ResponseEntity<AuctionStateDto> submitRtm(
            @PathVariable Long tournamentId,
            @RequestBody RtmDecisionRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(auctionService.submitRtmDecision(tournamentId, request, authentication.getName()));
    }
}
