package com.crickee.controller;

import com.crickee.dto.MatchDtos.*;
import com.crickee.service.MatchSimulationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/matches")
public class MatchController {

    private final MatchSimulationService matchSimulationService;

    public MatchController(MatchSimulationService matchSimulationService) {
        this.matchSimulationService = matchSimulationService;
    }

    @GetMapping("/tournament/{tournamentId}")
    public ResponseEntity<List<CricketMatchDto>> listMatches(@PathVariable Long tournamentId) {
        return ResponseEntity.ok(matchSimulationService.listMatches(tournamentId));
    }

    @PostMapping("/tournament/{tournamentId}")
    public ResponseEntity<CricketMatchDto> createMatch(
            @PathVariable Long tournamentId,
            @Valid @RequestBody CreateMatchRequest request) {
        return ResponseEntity.ok(matchSimulationService.createMatch(tournamentId, request));
    }

    @PostMapping("/{matchId}/simulate-full")
    public ResponseEntity<CricketMatchDto> simulateFullMatch(@PathVariable Long matchId) {
        return ResponseEntity.ok(matchSimulationService.simulateFullMatch(matchId));
    }

    @PutMapping("/{matchId}/override")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CricketMatchDto> overrideScorecard(
            @PathVariable Long matchId,
            @RequestBody ScorecardOverrideRequest request) {
        return ResponseEntity.ok(matchSimulationService.overrideScorecard(matchId, request));
    }
}
