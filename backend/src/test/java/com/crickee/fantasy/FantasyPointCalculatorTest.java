package com.crickee.fantasy;

import com.crickee.model.Player;
import com.crickee.model.PlayerMatchPerformance;
import com.crickee.model.SquadPlayer;
import com.crickee.model.enums.PlayerRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FantasyPointCalculatorTest {

    private FantasyPointCalculator calculator;

    @BeforeEach
    void setUp() {
        calculator = new FantasyPointCalculator(List.of(
                new BattingScoringRule(),
                new BowlingScoringRule(),
                new FieldingScoringRule()
        ));
    }

    @Test
    void calculatesCaptainAndViceCaptainMultipliersCorrectly() {
        Player player = new Player();
        player.setName("Virat Kohli");
        player.setRole(PlayerRole.BATSMAN);

        PlayerMatchPerformance perf = new PlayerMatchPerformance();
        perf.setPlayer(player);
        perf.setRunsScored(62);   // +62
        perf.setBallsFaced(35);   // SR 177.14 -> +6
        perf.setFours(6);         // +6
        perf.setSixes(3);         // +6
        // 50+ bonus: +8
        perf.setCatches(1);       // +8
        // Playing XI bonus: +4
        // Expected base = 4 + 62 + 6 + 6 + 8 + 6 + 8 = 100.0

        double base = calculator.calculateBasePoints(perf);
        assertEquals(100.0, base);

        SquadPlayer captain = new SquadPlayer();
        captain.setCaptain(true);
        assertEquals(200.0, calculator.calculateEffectivePoints(perf, captain));

        SquadPlayer viceCaptain = new SquadPlayer();
        viceCaptain.setViceCaptain(true);
        assertEquals(150.0, calculator.calculateEffectivePoints(perf, viceCaptain));

        SquadPlayer regular = new SquadPlayer();
        assertEquals(100.0, calculator.calculateEffectivePoints(perf, regular));
    }

    @Test
    void calculatesBowlingHaulAndEconomyBonus() {
        Player bowler = new Player();
        bowler.setName("Jasprit Bumrah");
        bowler.setRole(PlayerRole.BOWLER);

        PlayerMatchPerformance perf = new PlayerMatchPerformance();
        perf.setPlayer(bowler);
        perf.setOversBowled(4.0);
        perf.setRunsConceded(18); // Econ 4.5 -> +6
        perf.setWicketsTaken(4);  // 4 * 25 = 100 + 8 haul bonus = 108
        perf.setMaidens(1);       // +12
        // Base = 4 (XI) + 108 + 12 + 6 = 130.0

        assertEquals(130.0, calculator.calculateBasePoints(perf));
    }
}
