package com.crickee.repository;

import com.crickee.model.Tournament;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface TournamentRepository extends JpaRepository<Tournament, Long> {
    Optional<Tournament> findByRoomCode(String roomCode);
    List<Tournament> findAllByOrderByCreatedAtDesc();
}
