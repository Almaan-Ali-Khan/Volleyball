# Volleyball Team Generator

An Android app built with **Jetpack Compose** and **Material 3** for registering volleyball players with one or more roles and generating balanced random teams — including a dedicated **6v6 (6 players per team)** mode and an interactive **Court View**.

- **Repository:** [github.com/Almaan-Ali-Khan/Volleyball](https://github.com/Almaan-Ali-Khan/Volleyball)
- **Requirements & Versions:** See [REQUIREMENTS.md](./REQUIREMENTS.md)

---

## Features

- **Player Registration with Multi-Role Checklist**
  - Register players by name using a compact 2-column role checklist so each player can be assigned **one or more roles** at once.
  - Edit or delete players anytime (with **Undo** snackbar on delete).
  - Toggle players **In / Out** to bench anyone sitting out the next draw without removing them from the roster.
  - Load a ready-made **12-player sample squad** (including dual-role players) in one tap to test balancing immediately.
  - Filter the roster by any assigned role with live counts across both the banner and filter chips.

- **7 Volleyball Roles**

| Role | Code | Description |
| :--- | :---: | :--- |
| **Setter** | `S` | Sets up plays |
| **Libero** | `L` | Receive & dig |
| **Blocker** | `B` | Net defense & block |
| **Defense** | `D` | Back-row cover |
| **Spike** | `SP` | Wing hitter & finisher |
| **All-Rounder** | `AR` | Versatile player |
| **Server** | `SV` | Serve specialist |

- **Balanced Random Team Generation**
  - **By Team Count:** Split active players across **2, 3, 4, or 5 teams**.
  - **Players / Team (incl. 6v6):** Form full teams of **4, 5, 6 (6v6), or 7 players per team**. Leftover players are placed in a **Bench / Subs** section while keeping core roles (`Setter`, `Libero`, `Blocker`) on the court on ties.
  - **Balance by Position:** Spreads roles evenly across teams — placing specialists first and running a local swap pass to balance multi-role coverage while keeping team sizes within ±1.
  - **Pure Random Mode:** Toggle balancing off to shuffle all active players uniformly.
  - **Reshuffle Anytime:** Instantly re-deal lineups with animated transitions.

- **Court & List Views + Sharing**
  - Switch between a **Court View** (custom half-court diagram with net bar, dashed 3m attack line, front/back rows, circular role tokens, and `+1` multi-role badges) and a **List View** (tinted team headers with role summary chips and per-player role tags).
  - **Share** formatted team and bench lineups directly via the Android Sharesheet (WhatsApp, chat, notes, etc.).

- **Local Persistence**
  - Automatically saves registered players, draw mode, team count/size, balance preference, and the latest generated teams & bench players in `SharedPreferences` (`volleyball_prefs`).
  - Includes backward-compatible migration for legacy single-role records (including mapping `"WALL"` → `Blocker` and `"SMASHER"` → `Spike`).

---

## Tech Stack

- **Language:** Kotlin `2.2.10`
- **UI:** Jetpack Compose (BOM `2026.02.01`) & Material 3
- **Architecture:** MVVM with `ViewModel`, `StateFlow`, and repository pattern
- **Persistence:** `SharedPreferences` + JSON (`org.json`)
- **Build System:** Gradle `9.6.0` · AGP `9.5.3`
- **Testing:** JUnit `4.13.2`

---

## Project Structure

```text
app/src/
├── main/java/com/example/volleyball/
│   ├── MainActivity.kt                  # App shell, TopAppBar, NavigationBar, sharing & snackbars
│   ├── model/
│   │   ├── Player.kt                    # Multi-role Player model & helpers
│   │   ├── PlayerPosition.kt            # Role definitions, colors & legacy migration
│   │   └── Team.kt                      # SplitMode, Team, TeamDrawResult & share formatter
│   ├── domain/
│   │   └── TeamGenerator.kt             # Balanced/random generators, 6v6 mode & swap balancer
│   ├── data/
│   │   └── PlayerRepository.kt          # SharedPreferences JSON storage
│   └── ui/
│       ├── VolleyballViewModel.kt       # State management & actions
│       ├── components/
│       │   └── PositionComponents.kt    # Badges, chips, 2-column role checklist & edit dialog
│       ├── screens/
│       │   ├── PlayersScreen.kt         # Court banner, registration form & roster list
│       │   └── TeamsScreen.kt           # Draw controls, Court/List views & Bench card
│       └── theme/                       # Light & dark Material 3 palette and typography
├── main/res/drawable/                   # Custom vector icons
└── test/java/com/example/volleyball/
    └── TeamGeneratorTest.kt             # Unit tests for balancing, 6v6, roles & sharing
```

---

## Getting Started

### Prerequisites
- Android Studio (with support for AGP `9.5.3` and Android SDK API `37`)
- JDK `11` or newer
- Android device or emulator running **Android 7.0 (API 24)** or higher

### Build & Run
1. Clone the repository:
   ```bash
   git clone https://github.com/Almaan-Ali-Khan/Volleyball.git
   cd Volleyball
   ```
2. Open the project in **Android Studio** and let Gradle sync.
3. Run the `app` configuration on a device or emulator.

### Command Line Tasks
```bash
# Build debug APK
./gradlew :app:assembleDebug

# Run local unit tests
./gradlew :app:testDebugUnitTest
```

---

## Planned / Optional Storage Upgrades

The app currently stores data locally on a single device. If you want multi-device sync or match history, consider:

1. **Firebase Cloud Firestore** — Shared cloud rosters and live draws across multiple players' phones.
2. **Room (SQLite)** — Structured local database for saving multiple rosters and past match history offline.
3. **CSV Export** — Simple backup/export to Google Sheets or Excel.
