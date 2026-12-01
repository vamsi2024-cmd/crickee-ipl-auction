package com.crickee.repository;

import com.crickee.model.Player;
import com.crickee.model.enums.PlayerRole;
import com.crickee.model.enums.PlayerSet;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PlayerRepository extends JpaRepository<Player, Long> {
    List<Player> findByPlayerSetOrderByBasePriceLakhsDescOverallRatingDesc(PlayerSet playerSet);
    List<Player> findByRoleOrderByOverallRatingDesc(PlayerRole role);
    List<Player> findAllByOrderByOverallRatingDesc();
}
