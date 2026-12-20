# Roadmap (starts 2026-11-02)

## Phase 0 (1 week): setup
- [x] Final name: Tinta (2026-12-20). Trademark check skipped by founder decision. Application id `com.sebastianortiz.puzzlehub` (2026-12-20, brand-free; namespace stays `app.puzzles`)
- [x] Repo, AGPL-3.0 licence, CLAUDE.md, docs
- [x] Gradle wrapper (9.6.0) + version catalog (AGP 9.5.0, Kotlin 2.4.21, Compose BOM 2026.08.00); convention plugins still to do once there is a second module
- [x] `direct` and `play` flavours; `assembleDirectRelease` builds (no network permissions); runs on the emulator and the Xiaomi 15.
- [x] PR CI with the Direct-permission guard (`.github/workflows/pr.yml`); green on GitHub
- [x] Token pipeline: `buildSrc` `GenerateTokensTask` turns `design/tokens/tokens.json` into `Tokens.kt` (colours, spacing, radii, durations). A Gradle task instead of Style Dictionary, so no Node or extra dependency.
- [x] Reference phones: **decision (Dec 2026)** — no low-end phone will be bought; benchmarks use the emulator plus the founder's Xiaomi 15 (flagship). Low-end budgets (A52 cold start, Helio G35 timings) are therefore unverified: keep them as design targets, use the emulator with CPU throttling/`-cpu-delay` where possible, and re-check from beta-tester reports.
- [ ] Design: principles, screen map, shared game-frame wireframes

Exit: CI green; Direct APK installs with no permissions.

## Foundation (4 weeks)
**Week 1 go/no-go test** (Switches + mock 30×16 Mines board):
1. Cold start median ≤ 900 ms (release) — **PASS on Xiaomi 15: 232 ms median** with no AOT compilation (the worst case; min 221, max 253, 10 runs). Emulator: 896 ms with baseline profile, 932 without. A flagship says nothing about low-end phones: keep 900 ms as the design target, re-check from beta reports.
2. Mines pinch/pan ≤ 1% janky frames — **PASS on Xiaomi 15** (60 Hz mode, Perfetto FrameTimeline, 3 of 8 runs checked): 0–1 app deadline misses in ~590 frames (≤ 0.2%), worst frame 16–24 ms. CPU frame time p50 4.0 / p99 8.9 ms. The earlier "frame overrun p90 +1 ms" reading was **Buffer Stuffing** (35–67% of frames: queue latency, not the app missing deadlines), so it is not app jank, but it adds input-to-photon latency worth watching. Lesson: judge jank from FrameTimeline `jank_type`, not the overrun percentiles. Emulator gives no frame durations.
3. TalkBack over 480 cells: row-major order, Flag/Chord actions, live-region announcements, no frame > 16 ms — **partial, deprioritised (Dec 2026)**: 480 nodes in row-major order and live region confirmed via uiautomator on the emulator; custom actions under real TalkBack never tested on a device. Not blocking; revisit during the Switches/Mines definition-of-done TalkBack walkthrough. Fallback if it fails: `ExploreByTouchHelper`.
4. 100 ms slide at 60 fps — **provisional PASS on Xiaomi 15** (`SlideBenchmark`, 3 runs, self-checks that ≥ 24 slides happened): FrameTimeline shows 0 app deadline misses in 2 of 3 runs and 1 in the third (first frame after the tab switch, 16.6 ms); every other frame ≤ 7 ms. **Caveat:** the trace covered only ~100 frames (~0.85 s, 120 Hz) where ~290 were expected for 24 slides, so coverage is partial; re-verify with frame-callback logging before treating as final. `dumpsys gfxinfo` reports 0 frames on this phone, so do not use it here.
5. Direct APK ≤ 6 MB — **pass**: 0.79 MB release (R8 + shrink)
6. Switches `reduce`, undo and save — **waived by the founder (Dec 2026); Kotlin stays**. Claude wrote them: `:games:switches:engine` + spike wiring (`SwitchesGame.kt`), verified on the emulator (undo, relaunch keeps the save)

If (3) fails → `ExploreByTouchHelper` fallback; if (6) fails badly → Flutter re-spike.

**Foundation progress (Dec 2026):** `:core:engine` done for now: `SplitMix64`, `Pcg32`, `fnv1a64`, `dailySeed` (reference vectors); `GameEngine`, `Reduction`, `GameEvent`, `History` (event-sourced undo); `SaveEnvelope` + `SaveCodec` (kotlinx.serialization 1.13.0, Apache-2.0; stepwise migrations; v1 and v2 fixtures); detekt + ktlint with the `ForbiddenImport` randomness ban, in `check` and CI. `hint`, `describe` and `A11yModel` landed with Switches (hint = GF(2) solve). `:core:board`, `:core:designsystem`, `:core:data` and `:games:switches:ui` (stateless game screen, board view, 5-locale strings, spike renders through it) are extracted and working. `:feature:hub` (Hilt, Navigation 3, Continue card) is in and `:core:data` saves + `hub.json` are wired into the real app. Switches daily puzzle and stats line are wired. `:feature:settings` (theme, vibration; haptics confirmed on the Xiaomi 15) and screenshot tests for Switches, Hub and Settings (light, dark, 200% text) are in.

**Deferred:** TalkBack walkthrough (Dec 2026: TalkBack has issues on the founder's phone). Switches does not meet the definition of done until it passes; do it before release, at the latest in the M4 accessibility audit. The hint cell now has a spoken "Suggested move" label; confirm it with TalkBack then.

**Open in weeks 2–4:** Hub thumbnails; a Stats page (only a per-game line exists); sounds (and their toggle); Switches definition of done (TalkBack, frame-time benchmark, size check, store screenshots); release pipeline to Play internal (needs the final name).

**Sudoku engine** (`:games:sudoku:engine`) is in: rules, notes, hints, `describe`, generator v1 with 200 golden seeds (50 per difficulty). JVM timings on the dev PC, p95 / max over 200 seeds: Easy 0.6 / 0.7 ms, Medium 37 / 68 ms, Hard 331 / 1175 ms, Expert 144 / 369 ms. v1 is frozen (in `frozen.txt`) after the founder's play-test on the Xiaomi 15 (2026-12-13: levels and loading felt good). Still open: Hard may miss the 2 s budget on a low-end phone (unverified), and the Expert bank is not built (it can be generated by v1).

**Sudoku UI** (`:games:sudoku:ui`) is in and wired into the app: board, number pad, notes, 3-step hints, difficulty menu, daily (Medium), stats per difficulty, 5 locales, screenshot tests. Verified on the emulator, including process kill. Missing for the definition of done: long-press to lock a digit, on-screen timer, TalkBack walkthrough, frame-time benchmark, store screenshots.

**Mines engine** (`:games:mines:engine`) is in: rules (reveal, flag, chord), no-guess generator v1 with 200 golden seeds, hints, `describe`. JVM timings on the dev PC over 10,000 seeds per difficulty, p95 / max: Easy (9×9/10) 0.1 / 12 ms, Medium (16×16/40) 0.4 / 5 ms, Expert (16×30/99) 2.5 / 16 ms; a second solver in the tests finished all 30,000 boards without guessing. v1 is frozen (in `frozen.txt`) after the founder's play-test on the Xiaomi 15 (2026-12-13).

**Mines UI** (`:games:mines:ui`) is in and wired into the app: pan/zoom board, Flag toggle, 350 ms long-press, chord on a number, 2-step hints, difficulty menu, daily (Medium, opened at the centre so everyone gets the same board), loss recorded in stats even if undone, optional highlight of numbers with too many flags (Settings, off by default), 5 locales, screenshot and touch tests. Verified on the emulator, including process kill. Missing for the definition of done: "Large cells" option, no-guess setting (always on), timer, TalkBack walkthrough, frame-time benchmark, store screenshots.

**Merge engine** (`:games:merge:engine`) is in: slide, merge and spawn (generator v1, 200 golden seeds, frozen after the founder's play-test on 2026-12-13), 4x4 to 6x6, win at the 2048 tile, tile movements for animation.

**Merge UI** (`:games:merge:ui`) is in and wired into the app: swipe anywhere, arrow keys, TalkBack move actions, 100 ms slide and 120 ms merge pop, board sizes, daily (4x4), best score in the stats line (stats DB v2), screenshot and swipe tests. Verified on the emulator, including process kill. A game counts in the stats when it is lost or abandoned; a daily win is reaching the 2048 tile. Missing for the definition of done: TalkBack walkthrough, frame-time benchmark, store screenshots.

**Decision (founder, 2026-12-20): no TalkBack pass on the Xiaomi.** The real-device pass is still required by the definition of done and the A12 gate, so it moves to a beta tester who uses TalkBack (closed test) or another device; nothing here claims it passed. Until then store listings make no accessibility claim.

**TalkBack walkthrough (emulator, 2026-12-20; not the real-device pass).** Real TalkBack (Android Accessibility Suite on the API 36 emulator image) was enabled, but adb-injected swipes and key combinations do not move its focus and its release build logs no speech, so focus order and spoken text could not be driven or heard. What was done instead: `A11yTreeAudit` (the tree TalkBack reads), uiautomator dumps, the green focus ring in screenshots (where TalkBack puts its initial focus), and playing each game with taps. Checked: Hub, How to play sheets, menu sheet, Switches (played to a win with hints: hint cell says "Suggested move", results sheet has a "Solved!" heading), Sudoku (placed a conflicting digit), Mines (reveal, flag; cells have Reveal/Flag custom actions; "Mines left" updates in a live region), Merge, Settings, About, Statistics. Touch targets: no interactive node under 48 dp. Defects found and fixed: (1) Merge's board node (summary + the four Move actions) was not in the device accessibility tree at all, so the actions were unreachable; it is now the parent of the cell nodes. (2) Merge made the whole screen focusable for arrow keys, so TalkBack's first stop was the entire screen read as one item; the board takes the focus now. (3) A Sudoku conflict was only in the cell label and the board summary, never announced while focus is on the digit pad; the status strip (a live region) now shows a "Conflicts N" chip when N > 0. (4) Reading order put Back, the title and the menu after the board (Scaffold places content first); the top bar, content and bottom bar now have traversal indexes -1, 0 and 1. This one is **not verified**: the framework child order in the audit is unchanged (traversal indexes use before/after links) and TalkBack's initial focus still lands on the board, so it needs a real swipe-through. (5) How to play steps are one item each ("1, Fill the grid…") instead of two. Not checked: spoken text and gestures with a real TalkBack, TalkBack's double-tap and custom-action menu, the Mines loss sheet, the Merge game-over sheet, Sudoku notes and hint steps, announcements of Merge moves that merge nothing, large-text behaviour with TalkBack on. **The TalkBack item of the definition of done still needs a pass on a real device or with a TalkBack user.**

**Frame benchmarks on the Xiaomi 15 (2026-12-19, release build, app locale forced to en-US for the run because the benchmarks look for English labels; Hub tile uses `By.text`):** cold start median 216 ms (min 200, max 247). Merge 4x4 swipes: 5,777 frames, 0 janky (jank_type None), CPU P99 9.6 ms. Mines Expert pinch/pan: 4,004 frames, 0 App Deadline Missed (49% Buffer Stuffing, which is the queue and not the app; 1.3% Non Animating), CPU P99 9.9 ms. Later the same day: Sudoku taps (`SudokuTapBenchmark`, 40 cell+digit taps per iteration): 3,312 frames, 1 App Deadline Missed (29.7 ms), 5.3% "Dropped Frame" (median 9.8 ms, p95 11.7 ms, so not slow frames; probably 60/120 Hz switching, not proven), CPU P99 8.5 ms. Merge at animation scale 0.5: 3,084 frames and at 2: 7,512 frames, no App Deadline Missed (only 0.5-0.6% Buffer Stuffing). Switches taps (`SwitchesTapBenchmark`, 60 taps per iteration on the 5x5 board): 310 frames, 0 App Deadline Missed, 0 Dropped Frame (97.1% None, 2.6% Non Animating, 1 Prediction Error), CPU P99 6.5 ms. Frame-benchmark gate is met for Mines, Merge, Sudoku and Switches. The Mines benchmark now checks zoom by cell width, not cell count (off-screen cells stay in the accessibility tree on this phone).

**Privacy policy (2026-12-20):** `PRIVACY.md` (en + es), published by `.github/workflows/privacy-page.yml` on GitHub Pages at https://sebastianortiza.github.io/puzzle-hub/privacy (use this URL in the Play Console and the Data safety form). Update it before any release that adds a network call, billing or an SDK; it says the app has no INTERNET permission, which the CI guard enforces for the `direct` build.

**Store listings (2026-12-19):** drafts in `fastlane/metadata/android/<locale>/` for en-US, es-ES, pt-BR, fr-FR, it-IT (title is the placeholder "Puzzles" until the name is final; short descriptions are at or under 80 characters; phone screenshots are in `images/phoneScreenshots/` (Hub, Sudoku with a hint, Mines, Merge, Switches with a hint; 1080x2030, light theme, status bar cropped, taken on the Xiaomi 15 at a temporary 1080x2160 size; the Hub shots were retaken after the rename to Tinta; feature graphic 1024x500 in `images/featureGraphic.png` (generated by `scripts/brand/feature_graphic.py`, same in every locale, no text besides the name); tablet shots (10-inch, 1600x2460, light theme, 5 locales) in `images/tenInchScreenshots/`, taken on the Xiaomi at a virtual 1600x2560 / 320 dpi display (`wm size`, reset afterwards)); no accessibility claim until the TalkBack walkthrough passes).

**Backup (2026-12-19):** Settings has Save/Restore a backup (`:core:data` `Backup.kt`: zip with `backup.json`, format 1, holds stats results + settings, not saves; import merges results without duplicates and replaces settings; tests in `BackupTest`; not yet tried on a device).

**Next (founder, 2026-12-19):** Tier A is done. **M4 (release) moves to the bottom of the queue**: its plan is in `docs/m4-release-plan.md` and waits. Work now goes to the other improvements (Tier B of `docs/improvement-plan-2027.md`, remaining `docs/ui-ux-plan.md` items, and post-v1.0 games as the founder orders them). Post-v1.0 order: v1.1 Pixel Logic + Binary, v1.2 Solitaire + Stars, v1.3 Killer Sudoku + Code Breaker, v1.4 Calcudoku + Pipes.

Weeks 2–4: `:core:engine`, `:core:board`, `:core:data`, `:core:designsystem`; Hub with Continue + thumbnails; settings; stats; daily framework; Switches to full definition of done; release pipeline to Play internal. In parallel (agents): Sudoku engine; tokens v1; locale scaffolding.

## MVP v1.0
| Milestone | Weeks | Scope | Exit criteria |
|---|---|---|---|
| M1 Sudoku | 6–8 | Board, notes, hints, 4 difficulties, bank, daily | DoD met; generation timing passes on low-end phone |
| M2 Mines | 9–10 | No-guess generator, zoom/pan, flag, chord, daily | Expert p95 ≤ 150 ms; independent solver agrees on 10,000 seeds |
| M3 Merge | 11–12 | Animations, swipe + d-pad, best scores | 60 fps at 0.5×/1×/2× animation scale |
| M4 Release | 13–14 | export/import (done), accessibility audit, store listings ×5 locales, F-Droid MR | Reproducible build; 14-day closed test ≥ 12 testers; crash-free ≥ 99.8% |

v1.0 expected around the end of February 2027.

**Tip jar (founder, 2026-12-20): moved to the end of all stages.** It is no longer in M4 or v1.0. `:feature:tipjar`, `:tipjar:play` and `:tipjar:noop` stay planned in the module layout but are built last, after the post-v1.0 releases; the direct-build rule (no billing, no INTERNET permission) still holds.

## After v1.0
v1.1 Pixel Logic + Binary · v1.2 Solitaire + Stars · v1.3 Killer Sudoku + Code Breaker · v1.4 Calcudoku + Pipes (see `docs/improvement-plan-2027.md`) · May 2027 Compose Multiplatform iOS spike (Hub + Switches) · mid-2027 iOS decision.

## Resolved disagreements
- Sudoku difficulties: 4 (Easy, Medium, Hard, Expert).
- Simon Tatham's Mines method: reimplement the approach with credit, copy no code.
- Direct tip jar: browser link to a donation page; no billing, no INTERNET permission.
- MVP length: 9 weeks + 2 release weeks.

**Tablet layout pass (2026-12-20):** at 600 dp or more of width `GameScaffold` keeps a centred column (max 560 dp wide, 820 dp high) and centres the board vertically with its status chips next to it (`wide` in `GameScaffold.kt`); the Hub shows two large game columns, max 640 dp wide. Phones are unchanged (all phone goldens still pass). No dedicated tablet goldens yet and no two-pane layouts; checked only on the Xiaomi's virtual tablet display, not on a real tablet or in landscape.
