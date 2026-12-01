package com.crickee.controller;

import com.crickee.dto.TournamentDtos.*;
import com.crickee.service.TournamentService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tournaments")
public class TournamentController {

    private final TournamentService tournamentService;

    public TournamentController(TournamentService tournamentService) {
        this.tournamentService = tournamentService;
    }

    @GetMapping
    public ResponseEntity<List<TournamentSummaryDto>> listTournaments() {
        return ResponseEntity.ok(tournamentService.listTournaments());
    }

    @GetMapping("/{id}")
    public ResponseEntity<TournamentSummaryDto> getTournament(@PathVariable Long id) {
        return ResponseEntity.ok(tournamentService.getTournament(id));
    }

    @PostMapping
    public ResponseEntity<TournamentSummaryDto> createTournament(
            @Valid @RequestBody CreateTournamentRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(tournamentService.createTournament(request, authentication.getName()));
    }

    @PostMapping("/{id}/join")
    public ResponseEntity<TournamentSummaryDto> joinTournament(
            @PathVariable Long id,
            @Valid @RequestBody JoinTournamentRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(tournamentService.joinTournament(id, request.franchiseCode(), authentication.getName()));
    }

    @PostMapping("/join-by-code")
    public ResponseEntity<TournamentSummaryDto> joinByCode(
            @Valid @RequestBody JoinByCodeRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(tournamentService.joinByRoomCode(request.roomCode(), request.franchiseCode(), authentication.getName()));
    }

    @PostMapping("/{id}/bots")
    public ResponseEntity<TournamentSummaryDto> addBots(
            @PathVariable Long id,
            @Valid @RequestBody AddBotsRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(tournamentService.addAiBots(id, request.count(), authentication.getName()));
    }
}
