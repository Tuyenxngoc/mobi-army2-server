<div align="center">
  <img src="src/main/resources/images/icon.png" alt="Mobi Army 2 Icon" width="96" />
  <h1>Mobi Army 2 — Multiplayer Game Server</h1>
  <p>
    A high-concurrency, server-authoritative TCP game server for the turn-based artillery game <strong>Mobi Army 2</strong>, built from scratch with <strong>Java 21 (Virtual Threads)</strong>, <strong>Netty 4</strong>, and <strong>MySQL</strong>.
  </p>

  <p>
    <img src="https://img.shields.io/badge/Java-21-orange?logo=openjdk&logoColor=white" alt="Java 21" />
    <img src="https://img.shields.io/badge/Netty-4.1-blue" alt="Netty 4.1" />
    <img src="https://img.shields.io/badge/MySQL-9.2-4479A1?logo=mysql&logoColor=white" alt="MySQL" />
    <img src="https://img.shields.io/badge/HikariCP-5.1-green" alt="HikariCP" />
    <img src="https://img.shields.io/badge/Maven-Build-C71A36?logo=apachemaven&logoColor=white" alt="Maven" />
  </p>
</div>

---

## Overview

**Mobi Army 2 Server** is a full-featured backend (~220+ Java classes) that powers real-time matchmaking, turn-based artillery combat, clan systems, economy, and leaderboards over a **custom encrypted binary TCP protocol**.

Rather than relying on heavy frameworks (e.g., Spring/Hibernate), the server is engineered with explicit lifecycle management, raw JDBC with HikariCP connection pooling, and Netty's non-blocking I/O combined with Java 21 Virtual Threads for predictable low-latency gameplay.

---

## Key Engineering Highlights

- **Custom Binary TCP Protocol & Encryption (Netty 4):** Handles ~80 compact binary commands (`DataInputStream`/`DataOutputStream`) instead of JSON to minimize bandwidth. Implements a **Diffie-Hellman key exchange** handshake that dynamically swaps the Netty pipeline from plain to encrypted codecs, plus a strict pre-authentication command whitelist.
- **Java 21 Virtual Threads Concurrency Model:** Each TCP `Session` runs its own virtual-thread-per-task executor, ensuring sequential per-connection message processing without coarse-grained locking. Active matches run on a shared `ScheduledExecutorService` where all combat state mutations stay single-threaded per match.
- **Server-Authoritative Physics & Combat Engine:** Computes wind, terrain destruction/collision, 50+ projectile types (`BulletFactory`), special item effects (shields, nukes, portals), and 19 distinct Boss AI behaviors entirely server-side to prevent client-side cheating.
- **High-Performance Data Layer:** 19 DAO classes built on raw JDBC + **HikariCP** with explicit transaction/rollback management, **BCrypt** password hashing, brute-force login rate limiting (`LoginRateLimiterService`), and startup binary resource caching (`GameDataService`) for fast client synchronization.
- **Zero-Framework Dependency Wiring:** Lightweight custom `BeanRegistry` and `ApplicationContext` manage deterministic startup ordering (Configs → Database → DAOs → Services → Managers → Netty Server) with zero reflection overhead.

---

## System Architecture

```mermaid
flowchart LR
    Client["Mobile Client<br/>(Binary TCP)"] <-->|"Diffie-Hellman<br/>Encrypted Stream"| Netty["Netty 4 Pipeline<br/>(Decoder / Encoder)"]
    Netty --> Session["Session<br/>(Java 21 Virtual Thread)"]
    Session --> Router["MessageRouter<br/>(~80 Command IDs)"]
    Router --> Handlers["16 Message Handlers<br/>(Auth, Fight, Shop, Clan, ...)"]
    Handlers --> Combat["Combat & Matchmaking<br/>(RoomManager, FightManager, Boss AI)"]
    Handlers --> Services["Domain Services<br/>(Clan, Leaderboard, RateLimiter)"]
    Combat --> DAOs["19 DAO Classes<br/>(Raw JDBC + HikariCP)"]
    Services --> DAOs
    DAOs <--> DB[("MySQL Database")]
```

---

## Core Game Features

| Area | Details |
|---|---|
| **Matchmaking & Rooms** | 7 room tiers (*Newbie, Intermediate, VIP, Arena, Freedom, Boss, Clan*) with bet validation, team balancing, and 10 boss-challenge variants. |
| **Turn-Based Combat** | Up to 8 players per match, 30-second turn timer with auto-skip, 30+ characters, 40+ destructible maps, 50+ bullet physics subclasses, and 19 AI bosses. |
| **Training Mode** | Single-player practice mode (`TrainingManager`) reusing the core physics and bullet engine without affecting rankings. |
| **Progression & Economy** | 100+ weapons/armor pieces, in-game shop, missions, XP curves, and persistent player inventories. |
| **Social & Competitive** | Guild/Clan management & clan shop, friends list, and periodic Top-Player leaderboards with bonus rewards. |

---

## Project Structure

All source code lives under `com.teamobi.mobiarmy2`:

```text
src/main/java/com/teamobi/mobiarmy2/
├── app/        # Bootstrap, BeanRegistry, ApplicationContext, CLI console commands
├── constant/   # ~80 protocol Cmd IDs, UserState, AccountStatus, GameString
├── dao/        # 19 MySQL DAO classes (HikariCP, manual transactions)
├── dto/        # Data transfer objects
├── entity/     # Domain models (User, Character, Equipment, Room, ArmyMap, ...)
├── fight/      # Turn-based combat engine (FightManager, TrainingManager, 19 Bosses, 50+ Bullets)
├── network/    # Netty server, Session, Message, MessageRouter, codecs, 16 handlers
├── server/     # Stateful singletons (ServerManager, RoomManager, MapManager, ...)
├── service/    # GameDataService, LeaderboardService, ClanService, LoginRateLimiterService
└── util/       # RandomUtil, Utils, MapTileExporter
```

---

## Tech Stack

- **Language & Runtime:** Java 21 (Virtual Threads)
- **Networking:** Netty 4.1 (`netty-all`)
- **Database & Pooling:** MySQL (`mysql-connector-j`), HikariCP 5.1
- **Security:** Diffie-Hellman key exchange, jBCrypt 0.4, Login Rate Limiter
- **Utilities & Logging:** Gson, Lombok, SLF4J + Logback
- **Build Tool:** Apache Maven (Fat JAR via `maven-assembly-plugin`)

---

## Getting Started

### Prerequisites

- **JDK 21+**
- **Apache Maven 3.8+**
- **MySQL 8.0+**

### Configuration

1. Configure your MySQL connection in `src/main/resources/config/database.properties` (defaults to `localhost:3306`, database `army2`).
2. Adjust server port (default `19149`), debug flags, and event schedules in `src/main/resources/config/army2.properties`.

### Build & Run

```bash
# Compile and package into a standalone fat JAR (target/mobi-army2-server.jar)
mvn clean package

# Run the server
java -server -Dfile.encoding=UTF-8 -Xms2000M -jar target/mobi-army2-server.jar
```

On Windows, you can also launch the server directly with:

```bat
run.bat
```
