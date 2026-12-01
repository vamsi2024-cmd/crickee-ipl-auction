package com.crickee.config;

import com.crickee.dto.TournamentDtos.CreateTournamentRequest;
import com.crickee.model.Player;
import com.crickee.model.User;
import com.crickee.model.enums.FranchiseCode;
import com.crickee.model.enums.PlayerRole;
import com.crickee.model.enums.PlayerSet;
import com.crickee.model.enums.Role;
import com.crickee.repository.PlayerRepository;
import com.crickee.repository.TournamentRepository;
import com.crickee.repository.UserRepository;
import com.crickee.service.TournamentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository userRepository;
    private final PlayerRepository playerRepository;
    private final TournamentRepository tournamentRepository;
    private final TournamentService tournamentService;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(
            UserRepository userRepository,
            PlayerRepository playerRepository,
            TournamentRepository tournamentRepository,
            TournamentService tournamentService,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.playerRepository = playerRepository;
        this.tournamentRepository = tournamentRepository;
        this.tournamentService = tournamentService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        seedUsers();
        seedPlayers();
        seedDemoTournament();
    }

    private void seedUsers() {
        if (!userRepository.existsByUsername("admin")) {
            userRepository.save(new User(
                    "admin",
                    "admin@crickee.in",
                    passwordEncoder.encode("admin123"),
                    "Auctioneer Admin",
                    Role.ADMIN
            ));
        }
        if (!userRepository.existsByUsername("owner")) {
            userRepository.save(new User(
                    "owner",
                    "owner@crickee.in",
                    passwordEncoder.encode("owner123"),
                    "Franchise Owner",
                    Role.USER
            ));
        }
    }

    private void seedPlayers() {
        if (playerRepository.count() > 0) {
            return;
        }

        List<Player> players = List.of(
                // === MARQUEE SET (10) ===
                p("Virat Kohli", "India", false, 36, PlayerRole.BATSMAN, PlayerSet.MARQUEE, 200, FranchiseCode.RCB,
                        "Right-Hand Bat", "Right-Arm Medium", 97, 252, 8004, 38.67, 131.97, 4, 8.80,
                        "All-time IPL leading run-scorer and chase master with unmatched consistency."),
                p("Jasprit Bumrah", "India", false, 31, PlayerRole.BOWLER, PlayerSet.MARQUEE, 200, FranchiseCode.MI,
                        "Right-Hand Bat", "Right-Arm Fast", 97, 133, 69, 9.85, 92.00, 165, 7.30,
                        "Lethal death-overs specialist famed for pinpoint yorkers and economical spells."),
                p("Rohit Sharma", "India", false, 37, PlayerRole.BATSMAN, PlayerSet.MARQUEE, 200, FranchiseCode.MI,
                        "Right-Hand Bat", "Right-Arm Offbreak", 94, 257, 6628, 29.72, 131.14, 15, 8.02,
                        "Five-time IPL trophy-winning captain and explosive powerplay striker."),
                p("MS Dhoni", "India", false, 43, PlayerRole.WICKET_KEEPER, PlayerSet.MARQUEE, 200, FranchiseCode.CSK,
                        "Right-Hand Bat", "Right-Arm Medium", 93, 264, 5243, 39.13, 137.54, 0, 0.0,
                        "Legendary finisher, lightning-fast gloveman, and five-time IPL champion captain."),
                p("Suryakumar Yadav", "India", false, 34, PlayerRole.BATSMAN, PlayerSet.MARQUEE, 200, FranchiseCode.MI,
                        "Right-Hand Bat", "Right-Arm Medium", 95, 150, 3594, 32.38, 145.33, 0, 0.0,
                        "360-degree T20 batter capable of dismantling any bowling attack across all phases."),
                p("Hardik Pandya", "India", false, 31, PlayerRole.ALL_ROUNDER, PlayerSet.MARQUEE, 200, FranchiseCode.MI,
                        "Right-Hand Bat", "Right-Arm Fast-Medium", 93, 137, 2525, 28.69, 145.62, 64, 9.10,
                        "High-impact pace all-rounder who delivers big sixes and crucial middle-overs breakthroughs."),
                p("Rishabh Pant", "India", false, 27, PlayerRole.WICKET_KEEPER, PlayerSet.MARQUEE, 200, FranchiseCode.DC,
                        "Left-Hand Bat", "N/A", 94, 111, 3284, 35.31, 148.93, 0, 0.0,
                        "Fearless left-handed wicketkeeper-batter and dynamic match-winner."),
                p("Rashid Khan", "Afghanistan", true, 26, PlayerRole.ALL_ROUNDER, PlayerSet.MARQUEE, 200, FranchiseCode.GT,
                        "Right-Hand Bat", "Right-Arm Legbreak", 95, 121, 545, 14.34, 161.24, 149, 6.82,
                        "World's premier T20 leg-spinner with a deceptive googly and handy lower-order hitting."),
                p("Pat Cummins", "Australia", true, 31, PlayerRole.BOWLER, PlayerSet.MARQUEE, 200, FranchiseCode.SRH,
                        "Right-Hand Bat", "Right-Arm Fast", 92, 58, 515, 19.07, 147.56, 63, 8.75,
                        "Tactical captain and fierce pace bowler who thrives under high-pressure moments."),
                p("Jos Buttler", "England", true, 34, PlayerRole.WICKET_KEEPER, PlayerSet.MARQUEE, 200, FranchiseCode.RR,
                        "Right-Hand Bat", "N/A", 94, 107, 3582, 38.11, 147.53, 0, 0.0,
                        "Multiple IPL century maker and one of the most destructive white-ball openers."),

                // === CAPPED BATTERS (8) ===
                p("Shubman Gill", "India", false, 25, PlayerRole.BATSMAN, PlayerSet.CAPPED_BATTERS, 150, FranchiseCode.GT,
                        "Right-Hand Bat", "Right-Arm Offbreak", 92, 103, 3216, 37.84, 135.70, 0, 0.0,
                        "Elegant top-order anchor and Orange Cap winner with classical strokeplay."),
                p("Yashasvi Jaiswal", "India", false, 23, PlayerRole.BATSMAN, PlayerSet.CAPPED_BATTERS, 150, FranchiseCode.RR,
                        "Left-Hand Bat", "Right-Arm Legbreak", 91, 52, 1607, 32.14, 150.61, 0, 0.0,
                        "Aggressive young left-handed opener who dominates powerplay overs."),
                p("Travis Head", "Australia", true, 30, PlayerRole.BATSMAN, PlayerSet.CAPPED_BATTERS, 200, FranchiseCode.SRH,
                        "Left-Hand Bat", "Right-Arm Offbreak", 92, 25, 772, 36.76, 173.87, 2, 9.50,
                        "Explosive opener renowned for blistering strike rates from ball one."),
                p("Ruturaj Gaikwad", "India", false, 27, PlayerRole.BATSMAN, PlayerSet.CAPPED_BATTERS, 150, FranchiseCode.CSK,
                        "Right-Hand Bat", "Right-Arm Offbreak", 90, 66, 2380, 41.75, 136.86, 0, 0.0,
                        "Composed IPL Orange Cap winner with effortless timing against spin and pace."),
                p("Shreyas Iyer", "India", false, 30, PlayerRole.BATSMAN, PlayerSet.CAPPED_BATTERS, 200, FranchiseCode.KKR,
                        "Right-Hand Bat", "Right-Arm Legbreak", 90, 115, 3127, 32.24, 127.48, 0, 0.0,
                        "Title-winning skipper and dependable middle-order batter against spin."),
                p("Rinku Singh", "India", false, 27, PlayerRole.BATSMAN, PlayerSet.CAPPED_BATTERS, 100, FranchiseCode.KKR,
                        "Left-Hand Bat", "Right-Arm Offbreak", 88, 45, 893, 30.79, 143.34, 0, 0.0,
                        "Ice-cold death-overs finisher famous for hitting five consecutive sixes."),
                p("Faf du Plessis", "South Africa", true, 40, PlayerRole.BATSMAN, PlayerSet.CAPPED_BATTERS, 150, FranchiseCode.RCB,
                        "Right-Hand Bat", "Right-Arm Legbreak", 88, 145, 4571, 35.99, 136.37, 0, 0.0,
                        "Veteran leader, athletic fielder, and proven IPL run machine."),
                p("David Warner", "Australia", true, 38, PlayerRole.BATSMAN, PlayerSet.CAPPED_BATTERS, 150, FranchiseCode.DC,
                        "Left-Hand Bat", "Right-Arm Legbreak", 87, 184, 6565, 40.52, 139.77, 0, 0.0,
                        "Three-time Orange Cap legend and highest overseas run-scorer in IPL history."),

                // === CAPPED ALL-ROUNDERS (8) ===
                p("Ravindra Jadeja", "India", false, 36, PlayerRole.ALL_ROUNDER, PlayerSet.CAPPED_ALL_ROUNDERS, 200, FranchiseCode.CSK,
                        "Left-Hand Bat", "Slow Left-Arm Orthodox", 92, 240, 2959, 27.40, 129.72, 160, 7.62,
                        "Three-dimensional superstar: economical spinner, clutch finisher, and elite fielder."),
                p("Sunil Narine", "West Indies", true, 36, PlayerRole.ALL_ROUNDER, PlayerSet.CAPPED_ALL_ROUNDERS, 200, FranchiseCode.KKR,
                        "Left-Hand Bat", "Right-Arm Offbreak", 93, 177, 1534, 17.63, 165.84, 180, 6.73,
                        "Three-time IPL MVP combining mystery spin with ferocious pinch-hitting."),
                p("Andre Russell", "West Indies", true, 36, PlayerRole.ALL_ROUNDER, PlayerSet.CAPPED_ALL_ROUNDERS, 200, FranchiseCode.KKR,
                        "Right-Hand Bat", "Right-Arm Fast", 92, 127, 2484, 29.22, 174.93, 115, 9.31,
                        "Unstoppable power-hitter with the highest career strike rate and golden-arm wickets."),
                p("Axar Patel", "India", false, 30, PlayerRole.ALL_ROUNDER, PlayerSet.CAPPED_ALL_ROUNDERS, 150, FranchiseCode.DC,
                        "Left-Hand Bat", "Slow Left-Arm Orthodox", 90, 150, 1653, 21.47, 130.88, 123, 7.28,
                        "Accurate dart-bowling spinner who regularly rescues innings with crisp batting."),
                p("Glenn Maxwell", "Australia", true, 36, PlayerRole.ALL_ROUNDER, PlayerSet.CAPPED_ALL_ROUNDERS, 200, FranchiseCode.RCB,
                        "Right-Hand Bat", "Right-Arm Offbreak", 89, 134, 2771, 24.74, 156.73, 37, 8.28,
                        "Maverick middle-order enforcer capable of flipping matches in 15 deliveries."),
                p("Cameron Green", "Australia", true, 25, PlayerRole.ALL_ROUNDER, PlayerSet.CAPPED_ALL_ROUNDERS, 150, FranchiseCode.RCB,
                        "Right-Hand Bat", "Right-Arm Fast-Medium", 88, 29, 707, 41.59, 153.70, 16, 9.07,
                        "Tall pace all-rounder offering 140+ km/h seam bowling and clean top-order hitting."),
                p("Sam Curran", "England", true, 26, PlayerRole.ALL_ROUNDER, PlayerSet.CAPPED_ALL_ROUNDERS, 150, FranchiseCode.PBKS,
                        "Left-Hand Bat", "Left-Arm Medium-Fast", 87, 59, 883, 25.23, 136.48, 58, 9.65,
                        "Left-arm swing bowler and versatile floater who excels in crunch overs."),
                p("Liam Livingstone", "England", true, 31, PlayerRole.ALL_ROUNDER, PlayerSet.CAPPED_ALL_ROUNDERS, 150, FranchiseCode.PBKS,
                        "Right-Hand Bat", "Right-Arm Legbreak/Offbreak", 86, 39, 939, 28.45, 162.46, 11, 8.95,
                        "Monster six-hitter who bowls both leg-spin and off-spin matchups."),

                // === CAPPED WICKET-KEEPERS (6) ===
                p("Heinrich Klaasen", "South Africa", true, 33, PlayerRole.WICKET_KEEPER, PlayerSet.CAPPED_WICKET_KEEPERS, 200, FranchiseCode.SRH,
                        "Right-Hand Bat", "N/A", 93, 35, 993, 38.19, 168.31, 0, 0.0,
                        "World's most feared middle-order spin destroyer in T20 cricket."),
                p("Nicholas Pooran", "West Indies", true, 29, PlayerRole.WICKET_KEEPER, PlayerSet.CAPPED_WICKET_KEEPERS, 200, FranchiseCode.LSG,
                        "Left-Hand Bat", "N/A", 92, 76, 1769, 32.16, 162.29, 0, 0.0,
                        "Silky left-handed power-hitter who clears any boundary with ease."),
                p("Sanju Samson", "India", false, 30, PlayerRole.WICKET_KEEPER, PlayerSet.CAPPED_WICKET_KEEPERS, 150, FranchiseCode.RR,
                        "Right-Hand Bat", "N/A", 91, 168, 4419, 30.69, 138.96, 0, 0.0,
                        "Flamboyant top-order keeper-captain known for effortless sixes down the ground."),
                p("KL Rahul", "India", false, 32, PlayerRole.WICKET_KEEPER, PlayerSet.CAPPED_WICKET_KEEPERS, 200, FranchiseCode.LSG,
                        "Right-Hand Bat", "N/A", 90, 132, 4683, 45.47, 134.61, 0, 0.0,
                        "Ultra-reliable Orange Cap winner averaging 45+ across IPL seasons."),
                p("Ishan Kishan", "India", false, 26, PlayerRole.WICKET_KEEPER, PlayerSet.CAPPED_WICKET_KEEPERS, 150, FranchiseCode.MI,
                        "Left-Hand Bat", "N/A", 87, 105, 2644, 28.43, 135.87, 0, 0.0,
                        "Pocket-dynamite left-handed opener who punishes short-pitched bowling."),
                p("Quinton de Kock", "South Africa", true, 32, PlayerRole.WICKET_KEEPER, PlayerSet.CAPPED_WICKET_KEEPERS, 150, FranchiseCode.LSG,
                        "Left-Hand Bat", "N/A", 88, 107, 3157, 31.26, 134.23, 0, 0.0,
                        "Experienced championship opener with sharp glovework behind the stumps."),

                // === CAPPED BOWLERS (10) ===
                p("Mitchell Starc", "Australia", true, 34, PlayerRole.BOWLER, PlayerSet.CAPPED_BOWLERS, 200, FranchiseCode.KKR,
                        "Left-Hand Bat", "Left-Arm Fast", 92, 41, 105, 11.67, 101.94, 51, 8.21,
                        "Express left-arm thunderbolt specialist and big-match knockout hero."),
                p("Trent Boult", "New Zealand", true, 35, PlayerRole.BOWLER, PlayerSet.CAPPED_BOWLERS, 200, FranchiseCode.RR,
                        "Right-Hand Bat", "Left-Arm Fast-Medium", 91, 104, 83, 11.86, 109.21, 121, 8.29,
                        "Powerplay swing master famed for striking in the very first over."),
                p("Arshdeep Singh", "India", false, 25, PlayerRole.BOWLER, PlayerSet.CAPPED_BOWLERS, 150, FranchiseCode.PBKS,
                        "Left-Hand Bat", "Left-Arm Medium-Fast", 91, 65, 29, 7.25, 76.32, 76, 9.03,
                        "India's premier T20 left-arm seamer with lethal new-ball swing and death yorkers."),
                p("Kuldeep Yadav", "India", false, 30, PlayerRole.BOWLER, PlayerSet.CAPPED_BOWLERS, 150, FranchiseCode.DC,
                        "Left-Hand Bat", "Left-Arm Wrist Spin", 91, 84, 183, 13.07, 89.27, 87, 8.27,
                        "Attacking left-arm wrist-spinner who consistently takes middle-overs wickets."),
                p("Yuzvendra Chahal", "India", false, 34, PlayerRole.BOWLER, PlayerSet.CAPPED_BOWLERS, 150, FranchiseCode.RR,
                        "Right-Hand Bat", "Right-Arm Legbreak", 91, 160, 37, 5.29, 43.53, 205, 7.84,
                        "All-time leading wicket-taker in IPL history and fearless flighted leg-spinner."),
                p("Mohammed Shami", "India", false, 34, PlayerRole.BOWLER, PlayerSet.CAPPED_BOWLERS, 150, FranchiseCode.GT,
                        "Right-Hand Bat", "Right-Arm Fast", 90, 110, 74, 6.17, 82.22, 127, 8.44,
                        "Purple Cap seam-position maestro who tears through top orders."),
                p("Matheesha Pathirana", "Sri Lanka", true, 22, PlayerRole.BOWLER, PlayerSet.CAPPED_BOWLERS, 150, FranchiseCode.CSK,
                        "Right-Hand Bat", "Right-Arm Fast (Sling)", 90, 20, 0, 0.0, 0.0, 34, 7.88,
                        "Slingy 150 km/h death-overs prodigy notoriously difficult to read."),
                p("Mohammed Siraj", "India", false, 30, PlayerRole.BOWLER, PlayerSet.CAPPED_BOWLERS, 150, FranchiseCode.RCB,
                        "Right-Hand Bat", "Right-Arm Fast", 89, 93, 109, 10.90, 91.60, 93, 8.65,
                        "Passionate seam bowler who extracts bounce and movement with the new ball."),
                p("Kagiso Rabada", "South Africa", true, 29, PlayerRole.BOWLER, PlayerSet.CAPPED_BOWLERS, 150, FranchiseCode.PBKS,
                        "Left-Hand Bat", "Right-Arm Fast", 89, 80, 206, 12.12, 103.52, 117, 8.48,
                        "Fastest to 100 IPL wickets; hits the deck hard in every phase."),
                p("Wanindu Hasaranga", "Sri Lanka", true, 27, PlayerRole.BOWLER, PlayerSet.CAPPED_BOWLERS, 150, FranchiseCode.SRH,
                        "Right-Hand Bat", "Right-Arm Legbreak", 88, 26, 72, 9.00, 101.41, 35, 8.13,
                        "Wicket-taking leg-spinner with a deadly wrong'un and handy lower-order runs."),

                // === UNCAPPED GEMS (6) ===
                p("Abhishek Sharma", "India", false, 24, PlayerRole.ALL_ROUNDER, PlayerSet.UNCAPPED, 50, FranchiseCode.SRH,
                        "Left-Hand Bat", "Slow Left-Arm Orthodox", 87, 63, 1376, 25.48, 155.13, 11, 8.70,
                        "Fearless young opener who scored 40+ sixes in a single breakout IPL season."),
                p("Nitish Kumar Reddy", "India", false, 21, PlayerRole.ALL_ROUNDER, PlayerSet.UNCAPPED, 40, FranchiseCode.SRH,
                        "Right-Hand Bat", "Right-Arm Medium-Fast", 84, 15, 303, 33.67, 142.92, 3, 11.62,
                        "Emerging Player of the Season winner offering rare Indian pace-allrounder balance."),
                p("Mayank Yadav", "India", false, 22, PlayerRole.BOWLER, PlayerSet.UNCAPPED, 50, FranchiseCode.LSG,
                        "Right-Hand Bat", "Right-Arm Express Fast", 85, 4, 0, 0.0, 0.0, 7, 6.99,
                        "156.7 km/h express speedster who rattled batters in his sensational debut."),
                p("Harshit Rana", "India", false, 22, PlayerRole.BOWLER, PlayerSet.UNCAPPED, 40, FranchiseCode.KKR,
                        "Right-Hand Bat", "Right-Arm Fast", 84, 21, 2, 2.0, 100.0, 25, 9.08,
                        "Aggressive wicket-taking pacer who bowled crucial championship death overs."),
                p("Shashank Singh", "India", false, 33, PlayerRole.BATSMAN, PlayerSet.UNCAPPED, 30, FranchiseCode.PBKS,
                        "Right-Hand Bat", "Right-Arm Offbreak", 82, 24, 423, 38.45, 161.45, 0, 0.0,
                        "Breakout middle-order finisher who single-handedly chased down 200+ targets."),
                p("Ashutosh Sharma", "India", false, 26, PlayerRole.BATSMAN, PlayerSet.UNCAPPED, 20, FranchiseCode.PBKS,
                        "Right-Hand Bat", "Right-Arm Medium", 80, 11, 189, 27.00, 167.26, 0, 0.0,
                        "Audacious death-overs sweeper capable of turning lost causes into thrillers.")
        );

        playerRepository.saveAll(players);
        log.info("Seeded {} IPL players across all 6 auction sets.", players.size());
    }

    private void seedDemoTournament() {
        if (tournamentRepository.count() > 0) {
            return;
        }
        try {
            CreateTournamentRequest demoReq = new CreateTournamentRequest(
                    "IPL 2026 Mega Mock Auction",
                    10000,   // ₹100.00 Cr purse
                    11,      // Min squad size
                    18,      // Max squad size
                    6,       // Max overseas players
                    8,       // Max teams
                    15,      // 15s countdown timer
                    2,       // 2 RTM cards per franchise
                    true,    // RTM enabled
                    FranchiseCode.RCB,
                    5        // 5 AI bots ready for instant solo action!
            );
            tournamentService.createTournament(demoReq, "admin");
            log.info("Seeded demo tournament 'IPL 2026 Mega Mock Auction' with 5 AI rival franchises.");
        } catch (Exception ex) {
            log.warn("Skipped demo tournament seeding: {}", ex.getMessage());
        }
    }

    private Player p(String name, String nationality, boolean overseas, int age,
                     PlayerRole role, PlayerSet set, int basePriceLakhs, FranchiseCode prevFranchise,
                     String batStyle, String bowlStyle, int rating,
                     int matches, int runs, double avg, double sr, int wickets, double econ, String bio) {
        Player player = new Player();
        player.setName(name);
        player.setNationality(nationality);
        player.setOverseas(overseas);
        player.setAge(age);
        player.setRole(role);
        player.setPlayerSet(set);
        player.setBasePriceLakhs(basePriceLakhs);
        player.setPreviousFranchise(prevFranchise);
        player.setBattingStyle(batStyle);
        player.setBowlingStyle(bowlStyle);
        player.setOverallRating(rating);
        player.setMatchesPlayed(matches);
        player.setTotalRuns(runs);
        player.setBattingAverage(avg);
        player.setStrikeRate(sr);
        player.setTotalWickets(wickets);
        player.setEconomyRate(econ);
        player.setBio(bio);
        return player;
    }
}
