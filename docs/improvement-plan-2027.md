# Product & UX improvement plan (PO + UI/UX review, 2026-12-17)

## Context
The founder asked for a review from a senior product owner and a senior UI/UX engineer of the Puzzles hub (offline, AGPL, ad-free, no infrastructure, easy to play). The review covers new games, UI/UX, tools and features. Inputs:
- `docs/product.md`, `docs/roadmap.md` and `docs/ui-ux-plan.md` (phases 1–6 done).
- A UI/UX audit of 20 screenshot goldens and the code in `core/ui`, `feature/hub` and `app/nav`.
- A scan of competing apps and the game catalogue.

The result is a prioritised plan that keeps the v1.0 date (end of Feb 2027) and sets direction for 2027.

**Where the product stands:** the engines, saves and fairness (frozen generators, no-guess Mines, technique-graded Sudoku) are already better than most of the market. The remaining weak points are:
- (a) layout and reach;
- (b) the daily ritual is buried;
- (c) the feel layer is thin;
- (d) TalkBack and the frame benchmarks, which are still unproven.

**Moat to own:** "Tatham-quality puzzles with a daily ritual like NYT, nothing to pay, playable with a screen reader." Quality per game beats game count, because Tatham already has 40 games.

## Execution approach
Once this plan is approved:
1. Write the plan into the repo as `docs/improvement-plan-2027.md`.
2. Update `docs/product.md` (game table, feature lists), `docs/roadmap.md` (pre-M4 list, release table) and `docs/ui-ux-plan.md` (new phase 7b).
3. Implement items one PR-sized step at a time in later sessions, starting with Tier A. Each step re-records goldens, ships all 5 locales and keeps CI green.

## Tier A: before M4 (release). Cheap, fixes visible flaws
| # | Item | Files |
|---|---|---|
| A1 | **Board anchored to the bottom.** Remove the dead band (25–35% of the screen is empty); the board grows to the space available and controls come within thumb reach. Add `weight(1f)` spacers and `Arrangement.Bottom`. | `core/ui/.../GameScaffold.kt`, `games/*/ui/*GameScreen.kt` |
| A2 | **Fixed bottom-bar slots**: Undo · Redo · game slot · Hint. Placeholders keep Undo and Redo in the same place in every game, and Mines no longer swaps Hint for New game. | `GameScaffold` BottomBar |
| A3 | **`StatusStrip` chips**: mines left, score + **best** (Merge shows no best today), moves/par, Sudoku filled count. Tabular figures and a live region. | `core/ui`, `GameChrome.facts`, 4 game screens |
| A4 | **Sudoku at 200% text**: the remaining-digit count runs into the digit ("1⁶" reads as "16"). Draw it as a badge, strike it through when it reaches 0, and keep the subtitle to one line. | `games/sudoku/ui` pad, `GameScaffold` TopBar |
| A5 | **Daily in 1 tap**: the daily line on a hub tile starts or resumes the daily. Add a Stats icon to the hub. | `feature/hub/HubScreen.kt`, `app/.../nav/AppNavigation.kt` |
| A6 | **Menu sheet**: mark the current difficulty, show the Daily state and time on its button, use M3 `ListItem` rows. | `core/ui` menu sheet |
| A7 | **Broken save is no longer silent**: show a snackbar when `SaveStore` quarantines a save. | `core/data/.../SaveStore.kt`, `app/.../nav/GameViewModel` |
| A8 | **Predictive back**: set `enableOnBackInvokedCallback` and add a test that back closes the sheet first. | `app/src/main/AndroidManifest.xml`, `app/src/test` |
| A9 | **Screenshot fixtures**: real game names and thumbnails, plus a French golden for hub and menu. | `feature/hub/src/test`, `core/ui/src/test` |
| A10 | **Stats screen + About** (phase 7; About is release-critical). The Stats design adds a month calendar of dailies with a neutral streak and **no streak-lost guilt**. Bars and calendar are drawn in Canvas, no chart library. | new `:feature:stats`, `StatsRepository`, `feature/settings` |
| A11 | **Settings restructure**: groups Appearance / Play / Accessibility / About, with a top app bar. Game-specific toggles also appear in that game's menu sheet. | `feature/settings`, `core/ui` |
| A12 | **TalkBack walkthrough and frame benchmarks (phase 8)**: hard release gates, no further deferral. Screen-reader play is part of the moat. Fix the known hint label gap. If the Xiaomi's TalkBack misbehaves, use the emulator plus a beta tester who uses TalkBack. | games/*/ui, `:benchmark` |

Tier A deliberately leaves out new games, the widget and sounds, to protect the Feb date.

## Tier B: v1.0.x / v1.1. High value, zero infrastructure
| # | Item | Notes |
|---|---|---|
| B1 | **Share result as text** (`ACTION_SEND`) with a spoiler-free emoji line | No permission. This is word of mouth for an app without marketing. |
| B2 | **Archive of past dailies** (done 2026-12-19: menu "Past dailies", last 30 days, `saves/<id>.archive.<day>`, no stats/Hub/streaks; not restored after process death) | Each date is computed through `DailySchedule`; it is free here, where NYT paywalls it. Separate save slot; archive wins don't count toward streaks. |
| B3 | **Puzzle codes** (done 2026-12-19: `PuzzleCode` in `:core:engine`, format `SUD-1-MEDIUM-XXXX-XXXX-XXXX-XC`, menu "Puzzle code", `tinta://puzzle/<code>` link; game tags in `GameTags`, never change) such as `SUD-1M-7KQ2-9XPA` (game, generator version, params, seed, check digit) | "Play code" field plus a custom URI scheme intent filter. Verified App Links need hosting, so no. Codes stay valid forever because generators are frozen. Lives in `:core:engine` with unit tests. |
| B4 | **Hub "Today" strip** (from `design.md`): a chip per daily (○ / ◐ / ✓ + time) and a calm "all done" state | New `hub.json` fields only, so it stays v1. Needed before the grid passes one screen. |
| B5 | **Haptic vocabulary** (done 2026-12-19; `Haptics.kt`, `GameEvent.Flagged`; check the feel on the Xiaomi) (tick / segment tick / threshold / reject / confirm), documented in `design.md` | Needs new `GameEvent`s (Flagged, Merged). Check on the Xiaomi. |
| B6 | **Results sheet for the daily**: "Daily · 17 Dec", time to the next daily, "Play free game" primary once done; count-up motion off with reduced motion | `core/ui/ResultSheet.kt` |
| B7 | **App shortcuts**: Continue, Today's dailies, last game | `res/xml/shortcuts.xml`, `MainActivity` |
| B8 | **Export/import backup** (done 2026-12-19; `Backup.kt`, Settings group "Backup"): zip through the system file picker | `:core:data` |
| B9 | **Per-game accent in the chrome** (bar under the top bar, selection tint); give Sudoku its own accent, separate from `primary` | `tokens.json`, `TokenContrastTest` |
| B10 | **Daily widget** (done 2026-12-19: plain `RemoteViews` in `DailyWidget.kt` instead of Glance, so no new dependency or licence check; reads `hub.json`; not yet seen on a device) | v1.1. Check size against the 8 MB CI limit. |
| B11 | **Sounds** (done 2026-12-19: original generated clips instead of Kenney; Settings "Sounds" switch, off by default): 5–6 CC0 Kenney clips (~60 KB) through `SoundPool`, off by default; the Settings toggle appears with them | v1.1 |
| B12 | **Left-handed controls** option (done 2026-12-19: Settings switch `leftHanded`, Mines puts Flag on the left; the landscape rail is not mirrored yet) (mirrors Mines Reveal/Flag and, later, the landscape rail) | Pairs with phase 7 adaptive layouts |
| B13 | **Zen mode** (timer and stats recording off) | Extends "Show timer" |
| B14 | **Interactive tutorial boards** in How to play for games that are new to people (Pixel Logic, Binary, Stars, Calcudoku) | Required for "easy to play" |

**Rejected or kept as Won't:**
- Achievements and badges. At most, a quiet "Milestones" list in Stats later.
- Notifications, even local ones (product.md says Won't).
- Material You dynamic colour, deferred: High contrast comes first.
- Onboarding carousel, confetti, leaderboards, cloud anything.
- A Mines "no-guess off" setting: no-guess stays always on, and it is a selling point.
- Change the Merge win copy so it no longer names the tile value ("You made 2048!"). It is defensible, but this is cheap safety under the naming rule. Do it inside A3.

## Game catalogue (replaces the release table in product.md)
One heavy game per release, two games per release:

| Release | Games | Why |
|---|---|---|
| v1.1 (~Apr 2027) | **Pixel Logic** (heavy) + **Binary** (Takuzu) | Pixel Logic is the most-wanted missing classic and reuses `ZoomPanGrid`. Binary is nearly free, has a line-solver generator, and LinkedIn's Tango already taught the rules. |
| v1.2 (~Jun) | **Solitaire** (Klondike + FreeCell, "winnable deals only") + **Stars** (Star Battle, never "Queens") | Solitaire brings the most installs. Stars rides the Queens wave. |
| v1.3 (~Sep) | **Killer Sudoku** + **Code Breaker** | Killer serves the Sudoku core players. Code Breaker is cheap and shares well. |
| v1.4 (~Dec) | **Calcudoku** + **Pipes** | A Latin-square cage solver, shared with Killer. Pipes has a trivial generator. |
| Filler | Slide 15 (the spike exists) | Ship whenever a release has slack |
| Later | Loop, Bridges, Tents, Lamps, Links, Spider, Kakuro | Kakuro is demoted: Killer Sudoku covers the same ground. |

Changes to the current plan:
- Code Breaker moves out of v1.1.
- The v1.3 "logic pack" is split up, because four games in one release breaks the one-heavy-game rule.
- Word games and chess stay out.

Rule: **a game must meet the full definition of done before the next game starts.**

Note: the Sudoku solver is fixed to 9×9 (`Grid.peers`). Killer and Calcudoku need a general cage solver, built once.

## Tools (developer and community, zero infra)
- **Game template module + "Add a game" checklist** (`docs/adding-a-game.md`). The checklist covers the engine contract, versioned generator, 200 golden seeds, uniqueness property test, `describe`, 5 locales, screenshots, the 2 MB budget and a name check. The template already passes CI. Tag "good first game" issues (Binary, Pipes, Same Game).
- **Debug-only dev menu** (`debug` source set, never in release): override the daily date, jump to a seed, enter a puzzle code, force a win or loss. It speeds up QA of the daily, the archive and the results sheet.
- **Store screenshots from Roborazzi**: a dedicated test class renders the store frames in 5 locales, so "store screenshots refreshed" in the definition of done becomes one command.
- **Generator lab**: a JVM CLI task that prints timing and difficulty distributions for any generator version. Today this lives in ad-hoc tests.
- **Weblate** for translations (free hosting for open source; the parity test keeps the 100% rule). Fastlane metadata and reproducible builds for F-Droid.
- `TRANSPARENCY.md` ("permissions: none, network: none"), a donations link in About (it unlocks nothing), and generator write-ups in GitHub Discussions.

## Decisions for the founder
1. Accept the new catalogue order (Pixel Logic + Binary in v1.1, Code Breaker moved to v1.3)?
2. Make the TalkBack walkthrough a hard M4 gate again?
3. Is Tier A (A1–A12) the pre-release scope? It may push v1.0 by about 1–2 weeks.

## Verification
- Docs step: review the diff of `docs/*.md`; it contains no code changes.
- Each implementation step:
  - `.\gradlew.bat testDirectDebugUnitTest :core:engine:check verifyRoborazziDebug`, with goldens re-recorded deliberately.
  - Install on the emulator and the Xiaomi 15 (`adb -s <serial> install -r ...`); check the changed flow plus `adb shell am kill` survival.
  - The CI direct-build guards (no INTERNET, ≤ 8 MB) stay green.
- Tier A exit: TalkBack walkthrough notes per game, frame benchmarks per `docs/roadmap.md`, and the Stats and About screens in 5 locales.
