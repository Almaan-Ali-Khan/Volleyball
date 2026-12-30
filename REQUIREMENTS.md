# Requirements

This document captures the environment prerequisites, library dependencies, and functional/non-functional requirements for the **Volleyball Team Generator** Android application.

---

## 1. Development & Runtime Environment

| Requirement | Specification |
| :--- | :--- |
| **Platform** | Android |
| **Minimum Android Version (`minSdk`)** | API 24 (Android 7.0 Nougat) |
| **Compile SDK (`compileSdk`)** | API 37 |
| **Target SDK (`targetSdk`)** | API 37 |
| **Java Compatibility** | JDK 11 (`sourceCompatibility` / `targetCompatibility` = `VERSION_11`) |
| **Gradle** | `9.6.0` (via included Gradle Wrapper `./gradlew`) |
| **Android Gradle Plugin (AGP)** | `9.5.3` |
| **Kotlin** | `2.2.10` (with Kotlin Compose Compiler plugin) |
| **IDE** | Android Studio supporting AGP 9.5+ and Compose |
| **Package / Application ID** | `com.example.volleyball` |

---

## 2. Project Dependencies

All versions are managed via [`gradle/libs.versions.toml`](./gradle/libs.versions.toml).

### Production Libraries
| Library | Version | Purpose |
| :--- | :--- | :--- |
| `androidx.compose:compose-bom` | `2026.02.01` | Jetpack Compose version alignment |
| `androidx.compose.material3` | BOM | Material 3 UI components & theming |
| `androidx.compose.ui` | BOM | Compose core UI runtime |
| `androidx.compose.ui-graphics` | BOM | Graphics & `Canvas` drawing (court view) |
| `androidx.compose.ui-tooling-preview` | BOM | `@Preview` support |
| `androidx.activity:activity-compose` | `1.8.0` | Compose integration & edge-to-edge |
| `androidx.core:core-ktx` | `1.10.1` | Android KTX extensions (incl. `SharedPreferences.edit`) |
| `androidx.lifecycle:lifecycle-runtime-ktx` | `2.6.1` | Lifecycle & `ViewModel` support |

### Test & Debug Libraries
| Library | Version | Scope |
| :--- | :--- | :--- |
| `junit:junit` | `4.13.2` | `testImplementation` (local unit tests) |
| `androidx.test.ext:junit` | `1.1.5` | `androidTestImplementation` |
| `androidx.test.espresso:espresso-core` | `3.5.1` | `androidTestImplementation` |
| `androidx.compose.ui:ui-test-junit4` | BOM | `androidTestImplementation` |
| `androidx.compose.ui:ui-test-manifest` | BOM | `debugImplementation` |
| `androidx.compose.ui:ui-tooling` | BOM | `debugImplementation` |

---

## 3. Functional Requirements

### Player Registration & Roster Management
- Users must be able to register a player with a non-empty name and **one or more volleyball roles** selected via a checklist form.
- Supported roles:
  - **Setter** (`S`), **Libero** (`L`), **Blocker** (`B`), **Defense** (`D`), **Spike** (`SP`), **All-Rounder** (`AR`), **Server** (`SV`).
- Users must be able to:
  - Edit a player's name and assigned roles.
  - Delete a player (with **Undo** support).
  - Toggle a player between **In** (active for draw) and **Out** (sitting out).
  - Filter the roster by role, counting multi-role players under every role they hold.
  - Load a 12-player sample squad or clear the entire roster (with confirmation dialog).

### Random Team Generation
- Only **active** (`isActive = true`) players are included in a draw.
- Each active player is assigned to at most one team per draw.
- Must support two split modes:
  - **By Team Count:** Split active players across `2`, `3`, `4`, or `5` teams (clamped to active player count).
  - **Players / Team:** Form full teams of `4`, `5`, `6` (standard 6v6), or `7` players per team, placing leftover players into **Bench / Subs**.
- Must support two assignment modes:
  - **Balance by Position:** Keep team sizes within ±1 and balance all assigned roles (including multi-role players) across teams; when benching extras, retain scarce core roles on court.
  - **Pure Random:** Shuffle all active players uniformly across teams.
- Users must be able to reshuffle teams repeatedly to obtain new randomized lineups.

### Visualization & Sharing
- Display generated teams in both:
  - **Court View:** Styled half-court diagram showing net bar, dashed 3m attack line, front/back row player tokens, and multi-role `+N` badges.
  - **List View:** Card list with team accent headers, role coverage chips, and per-player role tags.
- Display **Bench / Subs** whenever leftover players exist in team-size mode.
- Allow sharing formatted plain-text lineups (including bench players) via Android's Sharesheet (`ACTION_SEND`).

### Local Persistence
- Persist registered players (as JSON array of roles), split mode, team count, team size, balance toggle, and the latest generated teams/bench locally in `SharedPreferences`.
- Safely migrate legacy single-role JSON records (`"position"` field, `"WALL"` → `BLOCKER`, `"SMASHER"` → `SPIKE`).

---

## 4. Non-Functional Requirements

- **Offline-first:** Core functionality requires no network connection or external backend.
- **Accessibility:** Maintain high contrast across light and dark themes (WCAG AA-friendly palette and role text colors) and generous touch targets (`44dp`–`48dp`) for interactive controls.
- **Edge-to-Edge & IME Handling:** Respect system bar insets and adjust cleanly when the soft keyboard is visible (`imePadding()` + `adjustResize`).
- **Maintainability:** Pure Kotlin `TeamGenerator` decoupled from Android APIs so balancing logic is fast and deterministic under unit tests.

---

## 5. Verification Requirements

The project should pass:
```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest
```

Unit tests in `app/src/test/java/com/example/volleyball/TeamGeneratorTest.kt` verify:
- Role definitions (`Blocker` present; `Wall` and `Smasher` removed) and legacy migration
- Balanced 6v6 role splitting and uneven 3-team draws (team sizes within ±1)
- Multi-role players assigned once and counted across all assigned roles
- Excluding inactive players, clamping team counts, and empty input handling
- Pure random draw completeness and randomization across seeds
- Team-size generation (`12 → 2×6`, `14 → 2×6 + 2 bench`, `< 6 → bench only`)
- Plain-text share formatting with multi-role labels and bench players

---

## 6. Optional Future Cloud / Storage Requirements

Not yet implemented; documented for future expansion:
- **Firebase Cloud Firestore:** Multi-device player registration, live synced rosters, Firebase Auth, and Firestore Security Rules.
- **Room Database:** Multi-roster storage and searchable match/draw history on-device.
- **CSV Export:** Exporting rosters and draws for spreadsheet backup.
