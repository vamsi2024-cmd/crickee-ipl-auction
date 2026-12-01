# Crickee — Full-Stack Java Real-Time Fantasy Cricket Auction Platform

A full-stack, IPL-inspired real-time fantasy cricket auction platform (similar to `mockauction.in`) built with **Java 17+**, **Spring Boot 3**, **Spring Security (JWT)**, **Spring WebSocket (STOMP)**, **Spring Data JPA / Hibernate**, **MySQL**, and **React 18 (Vite + Tailwind CSS)**.

---

## Key Features

### 1. Real-Time IPL Auction Engine
- **Live STOMP WebSocket Bidding**: Low-latency bidirectional bid submission (`/app/auction/{id}/bid`) and room-wide state broadcasting (`/topic/auction/{id}`).
- **`ScheduledExecutorService`-Driven Countdown Timers**: Per-tournament 1-second server countdown ticks with automatic timer resets on new bids and automatic **SOLD / UNSOLD / RTM** resolution when the clock hits zero.
- **Transactional Concurrency Locking**: Database-level `@Lock(LockModeType.PESSIMISTIC_WRITE)` on `AuctionLot` and `FranchiseTeam` rows guarantees atomic, race-free bidding under simultaneous bids.
- **Authentic IPL Rules**:
  - Ordered IPL sets: **Marquee**, **Capped Batters**, **Capped All-Rounders**, **Capped Wicket-Keepers**, **Capped Bowlers**, and **Uncapped Gems** (48 seeded players).
  - IPL bid increment slabs: `< ₹1 Cr (+₹5 L)`, `₹1–2 Cr (+₹10 L)`, `₹2–5 Cr (+₹20 L)`, `₹5 Cr+ (+₹25 L)`.
  - Purse management, overseas player cap, squad min/max limits, and mandatory minimum-squad purse reserve enforcement.
  - **Right to Match (RTM) Cards**: Previous IPL franchises get a 12-second RTM window to match the winning bid.
  - **Accelerated Unsold Round**: Re-auction unsold players at 25% reduced base prices with a faster clock.
- **AI Rival Franchise Bots**: Smart AI bidders evaluate player ratings, purse ratios, overseas limits, and RTM value with realistic reaction delays so you can test full auctions solo.
- **Stadium Broadcast UI & Web Audio SFX**: Franchise-themed jerseys, animated circular countdown timer, `SOLD! / UNSOLD / RTM MATCHED!` stamp overlays, and synthesized Web Audio gavel & countdown effects.

### 2. Role-Based JWT Security
- Stateless JWT authentication (`ROLE_ADMIN` and `ROLE_USER`) securing both REST endpoints and STOMP WebSocket `CONNECT` frames.
- `ADMIN` users can manage players, control any auction, and override official match scorecards.

### 3. OOP Fantasy Scoring Engine & Automated Match Updates
- **Strategy + Polymorphism Design** (`com.crickee.fantasy`):
  - `ScoringRule` implementations: `BattingScoringRule`, `BowlingScoringRule`, `FieldingScoringRule`.
  - Polymorphic `RoleMultiplier`: `CaptainMultiplier` (`2.0x`), `ViceCaptainMultiplier` (`1.5x`), and `RegularPlayerMultiplier` (`1.0x`).
- **Squad & Playing XI Manager**: Pick up to 11 players (enforcing max 4 overseas in Playing XI) and designate your Captain & Vice-Captain.
- **Automated Match-Score Simulator + Admin Overrides**: Spring `@Scheduled` job advances live matches every 15 seconds, recalculates fantasy points, and pushes live leaderboard updates over `/topic/tournament/{id}/scores` (plus Orange Cap, Purple Cap, and MVP boards).

---

## Project Structure

```text
crickee/
├── docker-compose.yml        # MySQL 8.0 service
├── backend/                  # Spring Boot 3.4 + Java 17+ backend
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/crickee/
│       │   ├── auction/      # BidIncrementPolicy, AuctionTimerManager, AiBotBidderService
│       │   ├── config/       # SecurityConfig, WebSocketConfig, SchedulerConfig, DataSeeder
│       │   ├── controller/   # REST & STOMP @MessageMapping controllers
│       │   ├── dto/          # Java records for requests, responses & STOMP events
│       │   ├── fantasy/      # OOP Strategy/Polymorphism Fantasy Point Calculator
│       │   ├── model/        # JPA Entities & IPL Enums
│       │   ├── repository/   # Spring Data JPA + PESSIMISTIC_WRITE locks
│       │   ├── security/     # JwtService, JwtAuthenticationFilter
│       │   └── service/      # AuctionService, TournamentService, SquadService, MatchSimulationService, LeaderboardService
│       └── test/             # Unit tests + Multi-threaded Concurrent Bidding Test
└── frontend/                 # React 18 + Vite + Tailwind CSS + STOMP.js
    └── src/
        ├── api/              # Axios JWT client & STOMP SockJS wrapper
        ├── components/       # Navbar, FranchiseBadge, CountdownRing, SoldOverlay, PlayerCardModal
        ├── pages/            # Auth, Dashboard, AuctionRoom, SquadManager, Leaderboard, Players
        └── utils/            # INR Lakhs/Crores formatters & Web Audio SFX synthesizer
```

---

## Quick Start

### Prerequisites
- **Java 17+** (tested with JDK 17 / 21 / 26)
- **Maven 3.9+**
- **Node.js 18+** & **npm**
- **MySQL 8.0** (or Docker Desktop) — *optional if using the zero-setup H2 `dev` profile*

### Option A: Zero-Setup Demo Mode (In-Memory H2 in MySQL Compatibility Mode)
1. **Start the Spring Boot Backend**:
   ```bash
   cd backend
   mvn spring-boot:run -Dspring-boot.run.profiles=dev
   ```
2. **Start the React Frontend**:
   ```bash
   cd frontend
   npm install
   npm run dev
   ```
3. Open **http://localhost:5173** and click **Demo Admin** (`admin` / `admin123`) or **Demo Owner** (`owner` / `owner123`).

### Option B: Production-Style Setup with MySQL (Docker Compose)
1. **Start MySQL 8.0**:
   ```bash
   docker compose up -d
   ```
2. **Start the Spring Boot Backend** (uses `application.yml` MySQL settings by default):
   ```bash
   cd backend
   mvn spring-boot:run
   ```
   *(If running your own local MySQL instead of Docker, set `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` environment variables or update `backend/src/main/resources/application.yml`.)*
3. **Start the React Frontend**:
   ```bash
   cd frontend
   npm install
   npm run dev
   ```

### Running Backend Tests
```bash
cd backend
mvn test
```
Includes unit tests for IPL bid increment slabs, OOP Captain/Vice-Captain fantasy scoring, and a multi-threaded `AuctionConcurrencyTest` verifying pessimistic row-level locking under simultaneous bids.

---

## Demo Walkthrough
1. Sign in as **Demo Admin** (`admin` / `admin123`) on `http://localhost:5173`.
2. Open the pre-seeded **IPL 2026 Mega Mock Auction** (RCB vs 5 AI rival franchises) — or click **Create Auction Room** to customize purse, squad limits, timer, RTM cards, and AI bots.
3. Click **Start Live Auction** and bid against the AI bots as marquee superstars enter the podium!
4. Watch **Right to Match (RTM)** cards trigger when a player's former IPL franchise is in the room, or click **Accelerated Round** to re-auction unsold players.
5. Open **Squads** to pick your Playing XI (max 4 overseas) and assign **Captain (2x)** & **Vice-Captain (1.5x)**.
6. Open **Leaderboard** and click **Start Live Match** to watch automated 15-second score ticks update standings live — or override any scorecard as Admin!
