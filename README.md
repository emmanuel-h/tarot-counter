# TarotCounter

An Android app for tracking scores in **French Tarot**, a classic French trick-taking card game.

## What the App Does

TarotCounter guides players through a game round by round:

1. **Home / setup** — a Salon top bar shows the app name with a **⚙** settings button. If a game is in progress, a felt-green **resume card** comes first: round number, avatar stack, current leader and score, **Resume** button. A **New Game** card groups the setup: choose 3, 4, 5 or 6 players (at 6 the dealer sits out each round; at 4 this is an option, see [dead player](docs/dead-player.md)), enter optional names (each field shows the seat's coloured avatar), and choose the **first dealer** (random or a specific player). Duplicate names are flagged inline in real time, and Start stays disabled until every name is unique.
2. **Game screen, between rounds**: the scores come first. A dealer chip sits under the "Round N" title (with undo and history icon buttons). After round 1 comes a ranked **Standings** card: rank, avatar, name, a small ▲/▼ trend since the last round, and the score; leaders are highlighted in brass. Then **"Who took?"**: one large avatar tile per player (3 / 2×2 / 3+2). Then **Last rounds**: the latest 3, with **See all** opening the history. The bottom bar holds **End Game** (red text) and **Skip round**.
3. **Round entry**: tapping a taker tile opens "ROUND 5 · Chloé takes" (the back arrow changes the taker). Pick one of four **contract cards** (name + ×multiplier), then the **bouts** chips (0–3, with "needs 41"). Enter the **points** in a large number field with an **Attack | Defense** toggle; defense points are converted with `takerPoints = 91 − defenderPoints`. A **live result** pill ("Made by 6 → Chloé +124" / "Short by 4 → …") updates as you type, bonuses included. Then choose the partner (avatar chips, 5 players) and bonuses, and tap **Confirm round**.
4. **Score history screen**: open it from the chart icon, **See all** or **See all rounds**. A **Table | List** toggle switches views. The **Table** has a pinned header of avatars and names, running totals, brass-tinted leader column(s), and scrolls sideways for 5 players on narrow phones. The **List** shows one card per round, newest first: an "R4" badge, taker avatar, contract, bouts and points, a Won/Lost chip and the taker's score change; skipped rounds are muted. Before the first round, an empty state is shown.
5. **End Game / Game Over**: tap **End Game** at any point to see the results. A felt-green **winner card** shows the trophy, the winner (or every co-winner on a tie), their score, and the rounds and player counts. Below it come a **ranking** with avatars and a **Score over time** line chart (one line per player in their colour, zero baseline, round ticks). **See all rounds** opens the round-by-round table. The actions are stacked: **New Game**, **Main Menu**, **Back to game**. The **share** icon in the top bar sends the score sheet **as text** or **as a PNG image** through the Android share sheet (see [`docs/share-score-sheet.md`](docs/share-score-sheet.md)).
6. **Colour-coded scores** — positive scores appear in green and negative scores in red across all score views (standings, ScoreHistoryScreen, FinalScoreScreen); colours adapt to light/dark theme automatically
7. **Auto-save & Resume** — the game state is saved after every round. If the app is closed mid-game, the resume card appears at the top of the home screen the next time it is opened.
8. **Past Games** — completed games are saved to the device. The home screen lists them, one row each: trophy, winner (or tie), date in the app language, player and round counts, and the winner's score.
9. **Back navigation** — the Android system back button closes the round entry first (back to "Who took?"), otherwise returns to the landing page; on the Final Score screen a confirmation dialog is shown first to avoid accidentally losing unsaved results
10. **Settings page**: reached from the ⚙ gear icon on the home screen. It has grouped cards with icons: **Appearance** (Light / Dark), **Language** (English / Français), **Help** (Rules ›, Send feedback ›) and **About** (version). The Rules open as a full-screen page with section headers and tables for the bouts thresholds and contract multipliers, built from the scoring code. Theme and language are persisted across restarts.
11. **Motion, haptics and accessibility**: screens fade through into each other. After each round the standings count up to the new totals and the rows slide into their new ranks. Tapping a taker and confirming a round give light haptic feedback. Everything is instant when Android's **Remove animations** setting is on. All tap targets are at least 48 dp, every icon and avatar has a screen-reader label, and the layout was checked at 200 % font size and on a 10" tablet in landscape.
12. **Salon look from the first frame**: a felt-green launcher icon with the three bouts in a brass ring, and a matching splash screen (ivory, or night felt in dark mode) that hands over to the app without a white flash.
13. **Player statistics**: the leaderboard icon on the home screen opens one card per player, computed from the saved games: games played, wins (ties count for every co-winner), take rate, average final score and success rate per contract. See [`docs/statistics.md`](docs/statistics.md).
14. **Play Store review prompt**: on the Game Over screen of the 3rd finished game, the app asks Google Play to show its in-app "Rate this app" sheet (In-App Review API). It is asked only once, never mid-game, and the game flow is the same whether or not the player rates. See [`docs/review-prompt.md`](docs/review-prompt.md).

The app rotates the **dealer** each round and lets the user explicitly select the **attacker** (the player who won the bidding), determines win/loss, and computes each player's score for the round.

## Screenshots

| Home | Game | Round entry | Game over |
|---|---|---|---|
| ![Home](store/screenshots/en/light/1_home.png) | ![Game](store/screenshots/en/light/2_game.png) | ![Round entry](store/screenshots/en/light/3_round_entry.png) | ![Game over](store/screenshots/en/light/4_game_over.png) |
| ![Home, dark](store/screenshots/en/dark/1_home.png) | ![Game, dark](store/screenshots/en/dark/2_game.png) | ![Round entry, dark](store/screenshots/en/dark/3_round_entry.png) | ![Game over, dark](store/screenshots/en/dark/4_game_over.png) |

French screenshots, the captioned Play versions (`store/captioned/`), the feature graphic and the Play listing text (title, short and full descriptions in [`store/listing/`](store/listing/)) live in [`store/`](store/); see [`docs/store-assets.md`](docs/store-assets.md) to regenerate or publish them.

## Game Rules Summary

### Win Condition

The taker wins if they score enough points based on the number of **bouts** (special trump cards) captured:

| Bouts captured | Points needed to win |
|:-:|:-:|
| 0 | 56 |
| 1 | 51 |
| 2 | 41 |
| 3 | 36 |

### Contracts (weakest → strongest)

| Contract (FR) | Contract (EN) | Multiplier |
|---|---|:---:|
| Prise | Small | ×1 |
| Garde | Guard | ×2 |
| Garde Sans | Guard Without | ×4 |
| Garde Contre | Guard Against | ×6 |

### Round Score

```
roundScore = (25 + |scoredPoints − requiredPoints(bouts)|) × multiplier
```

Scores are zero-sum. The taker receives `±(n−1) × roundScore` for 3/4-player games, `±2 × roundScore` in 5-player games (partner gets `±1 × roundScore`); each defender receives `∓roundScore`.

### Dead Player (6 players, optional at 4)

At a table of **6**, the dealer of each round sits out (« le mort ») and scores **0**; the five others play a normal 5-player round (called partner, 5-player poignée thresholds). At a table of **4**, the same rule is an option on the New Game card (the other three play a 3-player round). The dealer rotates, so everybody sits out in turn. 8-player tables are not supported: no FFT rule covers them. See [`docs/dead-player.md`](docs/dead-player.md).

### House Rules (Settings › Scoring)

Two common variants can replace the FFT scoring. Both default to FFT: **Petit au bout** is × contract (FFT) or a flat 10, and **Poignée** is flat (FFT) or × contract. A game captures the rules when it starts and keeps them, so changing the setting only affects new games. See [`docs/house-rules.md`](docs/house-rules.md).

### Bonuses Tracked per Round

The round entry shows a **Bonuses** card with three rows, each with its current value (e.g. "Poignée · (1) Alice"). Tapping a row opens a bottom sheet:

- **Petit au bout**: a single choice. Pick the player who captured the 1 of trump on the last trick, or None. Picking closes the sheet.
- **Poignée**: for each player, choose **None / Simple / Double / Triple**. Any number of players may declare, one level each, and every declaration adds its bonus to the winning camp. The sheet shows the trump thresholds for the current player count (3 players: 13/15/18 · 4 players: 10/13/15 · 5 players: 8/10/13). **Atout validation**: if the declared thresholds add up to more than the 22 trumps in the deck, an error shows in the sheet and on the row, and Confirm is disabled.
- **Chelem**: the outcome (none, announced and realized, announced and not realized, not announced and realized, defenders realized), then who called it (the taker, or the partner in a 5-player game). For an announced chelem, the sheet reminds the table that this player leads the first trick. "Defenders realized" covers the official FFT case where the defending camp wins every trick without announcing it (+200 to each defender, per R-RO201206.pdf p.6).

Every bonus is included in the live result pill before the round is confirmed.

## Architecture

Single-module Jetpack Compose app — all source lives in `:app` under `fr.mandarine.tarotcounter`.

```
app/src/main/java/fr/mandarine/tarotcounter/
├── MainActivity.kt        # Entry point, Screen enum (SETUP / GAME / SETTINGS / STATISTICS), top-level navigation, ViewModel wiring
├── AppLocale.kt           # Locale enum (EN / FR) + CompositionLocal provider
├── AppTheme.kt            # Theme enum (LIGHT / DARK) + CompositionLocal provider
├── AppStrings.kt          # All user-visible strings, parameterised by locale
├── GameModels.kt          # Data models, serializable SavedGame/InProgressGame, pure game logic (no Android deps)
├── GameStorage.kt         # DataStore read/write + JSON serialization
├── GameViewModel.kt       # StateFlows for games, locale, theme; save/load coroutines
├── LandingScreen.kt       # Player setup UI + Past Games list
├── GameScreen.kt          # Game screen: standings, "Who took?" tiles, last rounds, round entry, bottom bar
├── SettingsScreen.kt      # Settings: grouped cards (appearance, language, help, about)
├── RulesScreen.kt         # Full-screen rules page with bouts / contracts tables
├── RulesData.kt           # Rules tables built from the scoring code
├── Motion.kt              # Screen transitions, reduced motion, row re-order animation
├── Haptics.kt             # Light haptic feedback (taker selected, round confirmed)
├── MotionLogic.kt         # Pure motion/haptics helpers (reduced motion, durations, effects)
├── ScoreHistoryScreen.kt  # Score history: sticky-header table + round cards, with toggle
├── FinalScoreScreen.kt    # Game over: winner card, ranking, score-over-time chart
├── StatisticsScreen.kt    # Per-player statistics across saved games
├── ScoreSheet.kt          # Shareable score sheet: content, text format, image layout (pure)
├── ScoreSheetShare.kt     # Draws the score-sheet PNG, sends share intents (FileProvider)
├── PlayerStats.kt         # Pure statistics logic: games, wins, take rate, success per contract, average
├── UiComponents.kt        # Shared UI: App* buttons, AutoSizeText, Salon components (SalonCard, PlayerAvatar, SalonTopBar…)
├── UiComponentsPreviews.kt # Light + dark @Previews of every Salon component
├── SalonUi.kt             # Pure logic behind the Salon components (initials, sizes, suit glyphs)
├── GameDates.kt           # Past-game date formatting in the app language
├── Standings.kt           # Game screen logic: ranked standings, taker grid, last rounds
├── Bonuses.kt             # Bonus logic: poignée declarations, chelem candidates
├── BonusSheets.kt         # Bonus rows + bottom sheets (Petit au bout, Poignée, Chelem)
├── ScoreChart.kt          # Game over chart data: cumulative series, bounds, x labels
├── ScoreHistoryLogic.kt   # Score history layout logic: sideways scroll, leader columns
├── ReviewPrompt.kt        # Play Store review: pure "should ask" policy + Play In-App Review launcher
└── ui/theme/              # "Salon" design tokens: colours (+ TarotColors), typography, shapes, spacing, contrast helper
```

**Key design choice**: `GameModels.kt` contains only pure Kotlin with no Android or Compose imports, making it fully unit-testable on the JVM.

**Button convention**: never use raw `Button` / `OutlinedButton` / `TextButton` — always use `AppButton` / `AppOutlinedButton` / `AppTextButton` from `UiComponents.kt`. These wrappers automatically shrink labels to fit any screen width or translation length. See [`docs/ui-components.md`](docs/ui-components.md) for details.

**Salon components**: screens are assembled from shared "Salon" building blocks — `SalonCard` (paper card), `PlayerAvatar` / `AvatarStack` (coloured initial circles, one colour per seat), `SuitDivider` (♠ ♥ ♦ ♣ separator), `SectionHeader`, `ScoreText` (signed, coloured, tabular score), `SalonTopBar` (title + back arrow + up to two icon actions), `SalonTextField` / `PlayerNameField`. Buttons are pills (56 dp felt-green primary, 48 dp hairline outline) and every `SegmentedButton` uses `salonSegmentedButtonColors()` (selected segment filled felt green).

**Tablet & landscape support**: every screen wraps its content in a `Box(contentAlignment = TopCenter)` and constrains the inner column to `MAX_CONTENT_WIDTH = 600 dp` via `widthIn`. On phones the column fills the screen normally; on 10-inch tablets in landscape the content is centered with comfortable margins on each side.

**Persistence**: completed games are saved to **DataStore** as JSON (via `kotlinx.serialization`). A `GameViewModel` holds the `StateFlow<List<SavedGame>>` that the setup screen observes.

## Tech Stack

| Component | Version |
|---|---|
| Language | Kotlin 2.2.10 |
| UI | Jetpack Compose (BOM 2024.09.00) |
| Design system | Material 3 with the "Salon" design tokens — ivory/felt-green palette with a WCAG-checked dark variant, dynamic color disabled; a single bundled font, Figtree, for all text, with tabular figures |
| Persistence | DataStore 1.1.1 + kotlinx.serialization 1.7.3 |
| Splash screen | androidx core-splashscreen 1.2.0 |
| In-app review | Google Play review-ktx 2.0.2 |
| Min SDK | 24 (Android 7.0) |
| Target SDK | 36 (Android 15) |
| Build | AGP 9.1.0, Gradle 9.3.1, Java 11 |

## Build & Run

```bash
# Build debug APK
./gradlew assembleDebug

# Build release APK (unsigned — no credentials configured)
./gradlew assembleRelease

# Build signed release bundle for Google Play (requires signing credentials)
./gradlew bundleRelease

# Install on connected device
./gradlew installDebug
```

### Release Signing

`./gradlew bundleRelease` produces a signed `.aab` when the following credentials
are supplied via `~/.gradle/gradle.properties` (local) or environment variables (CI):

| Variable | Description |
|---|---|
| `RELEASE_KEYSTORE_FILE` | Path to the `.jks` keystore |
| `RELEASE_KEYSTORE_PASSWORD` | Keystore password |
| `RELEASE_KEY_ALIAS` | Key alias |
| `RELEASE_KEY_PASSWORD` | Key password |

See [`docs/release-signing.md`](docs/release-signing.md) for full setup instructions and [`docs/app-bundle.md`](docs/app-bundle.md) for App Bundle / Play Store submission details.

### Publishing a Release

Use the `/release-store` skill to automate the full release workflow in one step:

```
/release-store minor    # bump minor version (default)
/release-store major    # bump major version
/release-store hotfix   # bump patch version
```

The skill bumps `versionCode` / `versionName` in `app/build.gradle.kts`, optionally regenerates the store screenshots, builds the signed `.aab`, creates a GitHub release with the bundle and R8 mapping attached, and publishes the bundle, French/English release notes and screenshots to Google Play through `tools/store/publish-play.py` (Play Developer API, service account key in `~/.config/tarotcounter/`). See [`docs/release-workflow.md`](docs/release-workflow.md) and [`docs/store-assets.md`](docs/store-assets.md) for details.

### R8 Minification

Release builds automatically minify and shrink resources (`isMinifyEnabled = true`,
`isShrinkResources = true`). Project-specific ProGuard rules live in
`app/proguard-rules.pro` — see [`docs/release-signing.md`](docs/release-signing.md)
for details.

### Crash Reporting

TarotCounter uses Android Vitals (built into Google Play) for automatic crash
collection — no third-party SDK is required. Two types of symbols are bundled in
every release App Bundle to make crash reports readable:

- **Native debug symbols** — `ndk { debugSymbolLevel = "FULL" }` in
  `app/build.gradle.kts` embeds unstripped `.so` files so Play Console can
  symbolicate native stack frames (e.g. from Jetpack Compose's native libraries).
- **R8 mapping file** — generated automatically by R8 minification; bundled in the
  `.aab` and also archived as a `mapping.txt` asset on each GitHub release so that
  Kotlin/Java frames can always be deobfuscated.

See [`docs/crash-reporting.md`](docs/crash-reporting.md) for the full setup,
manual retrace instructions, and where to view crash reports in Play Console.

## Testing

```bash
# Unit tests (JVM, no device needed)
./gradlew test

# Instrumented tests (requires connected device or emulator)
./gradlew connectedAndroidTest

# Mutation tests (PIT), every mutant must be killed — report: app/build/reports/pitest/index.html
./gradlew pitest

# Lint
./gradlew lint
```

### Test Coverage

| Test file | What it covers |
|---|---|
| `GameModelsTest.kt` | Data models, win condition, score calculation, player score distribution, `computeFinalTotals`, `findWinners` |
| `TakerRotationTest.kt` | Taker rotation formula for 3–5 players |
| `AppLocaleTest.kt` | i18n string bundles: locale-specific strings, lambda formatters, enum localized names |
| `ColorContrastTest.kt` | WCAG relative luminance and contrast ratio helpers |
| `SalonPaletteTest.kt` | Every text/background pair of both themes ≥ 4.5:1; player tones |
| `SalonUiTest.kt` | Salon component logic: player initials, avatar/score sizes, suit glyphs, top-bar action limit |
| `MotionTest.kt` | Reduced-motion detection, animation durations, haptic effect per moment |
| `RulesDataTest.kt` | Rules page tables (bout thresholds, contract multipliers) and settings strings |
| `ScoreHistoryLogicTest.kt` | Score history: when the table scrolls sideways, leader columns |
| `ScoreChartTest.kt` | Game over chart data: cumulative series, y bounds (zero included), x-axis labels |
| `BonusesTest.kt` | Bonus sheet logic: one poignée level per player, declarants order, chelem candidates, announced chelems |
| `DeadPlayerTest.kt` | Dead player: table sizes, active players, scoring at 6 and at 4 with a dead dealer, rotation, persistence and pre-#231 JSON |
| `HouseRulesTest.kt` | House scoring rules: FFT defaults, flat petit au bout, poignée × contract, capture at game start, resume, old JSON |
| `RoundPreviewTest.kt` | Live round result: win/short margin, distribution (3 and 5 players), bonuses, zero-sum |
| `StandingsTest.kt` | Game screen logic: ranked standings (ties, leaders, trend), taker grid columns, last rounds |
| `PlayerStatsTest.kt` | Statistics: games/wins (ties), take rate, success per contract, average score, name matching, order, strings |
| `ScoreSheetTest.kt` | Shared score sheet: header lines (EN/FR), tie, ranking, round labels and running totals, text format, image layout |
| `HomeLogicTest.kt` | Home screen logic: current leader(s), past-game date formatting, app → Java locale |
| `GameViewModelTest.kt` | ViewModel: locale + theme StateFlows, `setLocale`, `setTheme`, `saveGame`, `clearInProgressGame` |
| `ReviewPromptTest.kt` | Play review prompt: threshold / already-asked policy, finished-game counting, `shouldRequestReview`, `markReviewRequested` |
| `PlayReviewLauncherTest.kt` | Play In-App Review launch against `FakeReviewManager` (instrumented) |
| `LandingScreenTest.kt` | Home screen: top bar, resume card, New Game card (player count, name fields with avatars, duplicate validation, dealer), past-game rows |
| `StatisticsScreenTest.kt` | Statistics screen: empty state, one card per player, back arrow |
| `SettingsScreenTest.kt` | Settings: groups, theme/language toggles, feedback row, version, rules page (tables, close, system back) |
| `GameScreenTest.kt` | Full game flow: contract selection, details form, history, score history navigation, End Game button, review prompt on Game Over |
| `ScoreHistoryScreenTest.kt` | Score history: table (header avatars, totals, sideways scroll), round cards, empty state, toggle, back navigation |
| `FinalScoreScreenTest.kt` | Game over: winner card, tie, ranking order, chart description, See all rounds, stacked actions, leave confirmation, share dialog |
| `SalonThemeTest.kt` | Theme wiring: light/dark tokens, `scoreColor()`, fonts, shapes |
| `SalonTopBarTest.kt` | Salon top bar: title, localized back arrow, actions, 48 dp touch targets |
| `UiComponentsTest.kt` | Shared components: App* buttons, bonus grid, chip selector, score rows, Salon card/avatar/stack/header/score/text field |

## Project Structure

```
TarotCounter/
├── app/
│   ├── src/
│   │   ├── main/           # Production code
│   │   ├── test/           # Unit tests (JVM)
│   │   └── androidTest/    # Instrumented tests (device/emulator)
│   └── build.gradle.kts
├── pitest-kotlin-filter/   # PIT plugin: ignores compiler-generated code (build tooling, not in the app)
├── store/                  # Play Store screenshots (phone: en/fr × light/dark, raw and captioned; 7"/10" tablet: fr) and feature graphics
├── tools/
│   ├── icon/               # generate_icons.py: raster icons from the vector drawables
│   └── store/              # feature_graphic.py, caption_screenshots.py, publish-play.py: Play listing assets
├── docs/
│   ├── ui-components.md      # Shared UI components: App* buttons, AutoSizeText, Salon components
│   ├── game-flow.md          # Game mechanics specification
│   ├── player-setup.md       # Setup screen behaviour
│   ├── dead-player.md        # 6-player tables, optional dead dealer at 4
│   ├── house-rules.md        # House scoring rules (Settings › Scoring)
│   ├── settings.md           # Settings page (grouped cards) and the rules page
│   ├── score-history.md      # Score history: sticky table, round cards
│   ├── motion-accessibility.md # Transitions, animated standings, reduced motion, haptics, a11y
│   ├── final-score.md        # Game over screen: winner card, ranking, score chart
│   ├── share-score-sheet.md  # Share the final score sheet as text or image
│   ├── statistics.md         # Player statistics across saved games
│   ├── game-persistence.md   # How completed games are saved and displayed
│   ├── score-color.md        # Score colour-coding convention and scoreColor() helper
│   ├── theme.md              # "Salon" design tokens: colours, dark variant, fonts, shapes, spacing
│   ├── app-name.md           # App name branding and locale-specific launcher labels
│   ├── icon-design.md        # Launcher icon, splash screen, raster generation
│   ├── store-assets.md       # Play Store screenshots and feature graphic
│   ├── release-signing.md    # Release signing setup for local dev and CI
│   ├── release-workflow.md   # /release-store skill: full publish workflow
│   ├── crash-reporting.md    # Crash reporting: native symbols, mapping file, Android Vitals
│   └── mutation-testing.md   # PIT mutation testing: setup, quality gate, reading reports
├── gradle/
│   └── libs.versions.toml  # Dependency version catalog
├── CLAUDE.md               # AI assistant instructions
└── README.md               # This file
```

## Documentation

More detailed documentation lives in [`docs/`](docs/):

- [`docs/store-assets.md`](docs/store-assets.md): Play Store screenshots (generated by an instrumented class) and the feature graphic
- [`docs/icon-design.md`](docs/icon-design.md): launcher icon, splash screen and how the raster icons are generated
- [`docs/motion-accessibility.md`](docs/motion-accessibility.md): transitions, animated standings, reduced motion, haptics, insets and the accessibility pass
- [`docs/ui-components.md`](docs/ui-components.md) — shared UI building blocks: `AppButton`, `AutoSizeText`, the button convention, and the Salon components (`SalonCard`, `PlayerAvatar`, `SalonTopBar`…)
- [`docs/game-flow.md`](docs/game-flow.md) — complete game mechanics, data models, round history format
- [`docs/player-setup.md`](docs/player-setup.md) — setup screen behaviour and validation rules
- [`docs/dead-player.md`](docs/dead-player.md) — 6-player tables and the optional dead dealer at 4
- [`docs/house-rules.md`](docs/house-rules.md) — house scoring rules in Settings (petit au bout, poignée)
- [`docs/settings.md`](docs/settings.md) — settings page: theme toggle, language toggle, feedback button, navigation wiring
- [`docs/score-history.md`](docs/score-history.md) — score history screen: table view, list view, toggle, navigation
- [`docs/share-score-sheet.md`](docs/share-score-sheet.md) — share the score sheet: text format, PNG layout, FileProvider
- [`docs/statistics.md`](docs/statistics.md) — player statistics: figures, rules, name matching, limitations
- [`docs/final-score.md`](docs/final-score.md) — final score screen: winner card, table highlighting, New Game navigation
- [`docs/game-persistence.md`](docs/game-persistence.md) — how completed games are saved to DataStore and displayed on the setup screen
- [`docs/review-prompt.md`](docs/review-prompt.md) — Play Store in-app review prompt: when it is asked, persisted counter/flag, tests
- [`docs/score-color.md`](docs/score-color.md) — score colour-coding convention: `scoreColor()` helper, where it is used, winner column
- [`docs/theme.md`](docs/theme.md) — "Salon" design tokens: light/dark palettes, player tones, contrast guarantee, typography, shapes, spacing
- [`docs/back-navigation.md`](docs/back-navigation.md) — system back button behaviour per screen, BackHandler implementation, confirmation dialog
- [`docs/app-name.md`](docs/app-name.md) — app name branding, locale-specific launcher labels, and how the system name and in-app title relate
- [`docs/release-signing.md`](docs/release-signing.md) — how to configure release signing for local builds and CI/CD pipelines
- [`docs/release-workflow.md`](docs/release-workflow.md) — automated release workflow via `/release-store` skill (version bump, AAB build, GitHub release)
- [`docs/crash-reporting.md`](docs/crash-reporting.md) — crash reporting setup: native debug symbols, R8 mapping file, Android Vitals, manual retrace
