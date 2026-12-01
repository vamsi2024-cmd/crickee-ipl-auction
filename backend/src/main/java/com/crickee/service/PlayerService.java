package com.crickee.service;

import com.crickee.dto.PlayerDtos.*;
import com.crickee.exception.ResourceNotFoundException;
import com.crickee.model.Player;
import com.crickee.model.enums.PlayerRole;
import com.crickee.model.enums.PlayerSet;
import com.crickee.repository.PlayerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PlayerService {

    private final PlayerRepository playerRepository;

    public PlayerService(PlayerRepository playerRepository) {
        this.playerRepository = playerRepository;
    }

    public List<PlayerDto> listPlayers(String search, PlayerRole role, PlayerSet playerSet, Boolean overseas) {
        return playerRepository.findAllByOrderByOverallRatingDesc().stream()
                .filter(p -> search == null || search.isBlank()
                        || p.getName().toLowerCase().contains(search.toLowerCase())
                        || p.getNationality().toLowerCase().contains(search.toLowerCase()))
                .filter(p -> role == null || p.getRole() == role)
                .filter(p -> playerSet == null || p.getPlayerSet() == playerSet)
                .filter(p -> overseas == null || p.isOverseas() == overseas)
                .map(PlayerDto::from)
                .toList();
    }

    public PlayerDto getPlayer(Long id) {
        Player player = playerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Player not found: " + id));
        return PlayerDto.from(player);
    }

    @Transactional
    public PlayerDto createPlayer(CreatePlayerRequest req) {
        Player p = new Player();
        applyRequest(p, req);
        return PlayerDto.from(playerRepository.save(p));
    }

    @Transactional
    public PlayerDto updatePlayer(Long id, CreatePlayerRequest req) {
        Player p = playerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Player not found: " + id));
        applyRequest(p, req);
        return PlayerDto.from(playerRepository.save(p));
    }

    @Transactional
    public void deletePlayer(Long id) {
        if (!playerRepository.existsById(id)) {
            throw new ResourceNotFoundException("Player not found: " + id);
        }
        playerRepository.deleteById(id);
    }

    private void applyRequest(Player p, CreatePlayerRequest req) {
        p.setName(req.name().trim());
        p.setNationality(req.nationality().trim());
        p.setOverseas(req.overseas());
        p.setAge(req.age());
        p.setRole(req.role());
        p.setPlayerSet(req.playerSet());
        p.setBasePriceLakhs(req.basePriceLakhs());
        p.setPreviousFranchise(req.previousFranchise());
        p.setBattingStyle(req.battingStyle());
        p.setBowlingStyle(req.bowlingStyle());
        p.setOverallRating(req.overallRating());
        p.setMatchesPlayed(req.matchesPlayed());
        p.setTotalRuns(req.totalRuns());
        p.setBattingAverage(req.battingAverage());
        p.setStrikeRate(req.strikeRate());
        p.setTotalWickets(req.totalWickets());
        p.setEconomyRate(req.economyRate());
        p.setBio(req.bio());
    }
}
