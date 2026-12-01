package com.crickee.controller;

import com.crickee.dto.SquadDtos.*;
import com.crickee.service.SquadService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/squads")
public class SquadController {

    private final SquadService squadService;

    public SquadController(SquadService squadService) {
        this.squadService = squadService;
    }

    @GetMapping("/team/{teamId}")
    public ResponseEntity<SquadOverviewDto> getTeamSquad(@PathVariable Long teamId) {
        return ResponseEntity.ok(squadService.getSquadOverview(teamId));
    }

    @GetMapping("/tournament/{tournamentId}")
    public ResponseEntity<List<SquadOverviewDto>> getTournamentSquads(@PathVariable Long tournamentId) {
        return ResponseEntity.ok(squadService.getTournamentSquads(tournamentId));
    }

    @PutMapping("/team/{teamId}/lineup")
    public ResponseEntity<SquadOverviewDto> updateLineup(
            @PathVariable Long teamId,
            @RequestBody UpdateLineupRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(squadService.updateLineup(teamId, request, authentication.getName()));
    }
}
