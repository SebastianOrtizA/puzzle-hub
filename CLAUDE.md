# Puzzles (working title)

Offline Android-first hub of classic logic games. Free, AGPL-3.0, no ads, no trackers, no login. Plan and rationale: `docs/`. Final name and package id are decided in Phase 0 (`docs/roadmap.md`); until then the package is `app.puzzles`.

## Current status and next step
Phase 0 is done except: final app name + trademark check. No low-end reference phones: benchmarks run on the emulator + founder's Xiaomi 15 (see `docs/roadmap.md`). Token pipeline: a `buildSrc` Gradle task (registered in `:core:designsystem`) generates Kotlin from `design/tokens/tokens.json`.

Repo: https://github.com/SebastianOrtizA/puzzle-hub (public, `origin/main`). CI (`.github/workflows/pr.yml`) runs on JDK 21: Direct-build guards (no network permissions, no Play/Firebase code, size ≤ 8 MB), `testDirectDebugUnitTest` and `:core:engine:jvmTest`. Git has no global identity on this machine; commit with `git -c user.name=sebas -c user.email=sbstnrtzcvd@gmail.com`. Several local commits may not be pushed yet: check `git status` / `git log origin/main..`.

**Week-1 technology test: done except the founder task** (details and numbers in `docs/roadmap.md`). The spike lives in `app/src/main/java/app/puzzles/spike/` (Switches canvas, mock 30×16 Mines with pinch/pan and TalkBack layer, 4×4 Slide with 100 ms slide) and is throwaway. Results: cold start 232 ms (Xiaomi 15), Mines pinch/pan passes, Slide provisional pass (trace coverage partial), APK 0.79 MB. TalkBack custom actions on a real device were deprioritised. Criterion 6 (founder writes Switches) was waived: Kotlin stays; Claude wrote the Switches engine.

**`:core:engine` (KMP, JVM target only) has:** `SplitMix64`, `Pcg32`, `fnv1a64`, `dailySeed` with reference-vector tests, plus `GameEngine` (with serializers, `migrate`, `hint`, `describe` -> `A11yModel`; Switches implements both, hint via GF(2) solve), `Reduction`, `GameEvent`, `History` (event-sourced undo with snapshots), `SaveEnvelope`/`SaveCodec` (migrations stepwise, fixtures in `SaveCodecTest`). Lint: detekt 2.0.0-alpha.8 (`config/detekt/detekt.yml`, `ForbiddenImport` bans `kotlin.random`, `java.util.Random` etc.) and ktlint plugin 15.0.1 (`.editorconfig`, `intellij_idea` style, 140 cols), wired into `:core:engine:check` and CI; copy the setup in `core/engine/build.gradle.kts` into every new KMP module. `:core:data` (Android library) has `SaveStore` (atomic per-game JSON save, quarantine to `saves/broken/`) and `SaveWriter` (conflated, off-main, `flush()` on ON_STOP; kotlinx-coroutines 1.11.0, Apache-2.0); `SettingsRepository` (DataStore preferences 1.3.0, Apache-2.0: theme, haptics, sounds; tests use an in-memory store because file-backed DataStore cannot rename over an existing file on Windows); `StatsRepository` over Room 2.8.5 + KSP 2.3.15 (Apache-2.0; `GameResult` table v1, schema exported to `core/data/schemas/`, never delete a schema file; pure `computeStreaks`; DAO tests are instrumented: `:core:data:connectedDebugAndroidTest`, not in CI yet); `HubStore` (`hub.json` cache of the Continue entry; `writeAtomically` shared with `SaveStore`). **`:core:data` is complete for now**; wiring it into the real app (Hilt, ViewModels) waits for the Hub/feature modules. `:games/switches/ui` (Android library) exists: `SwitchesGameScreen` (stateless, caller owns `History`), `SwitchesBoardView` (on `ZoomPanGrid`, per-cell TalkBack nodes from `describe`), `A11yText.resolve()` key→resource map, strings in 5 locales; the spike now renders through it. **Next:** `:feature:hub` (Hilt, navigation), daily puzzle + stats wiring for Switches, screenshot tests, TalkBack walkthrough and `:feature:hub`. CI tasks: `:core:board:testDebugUnitTest`, `:core:data:testDebugUnitTest`. Full plan: `docs/`.

## Code research
Whenever you need to find, understand or assess the impact of code, invoke the `codegraph-research` skill (`.claude/skills/codegraph-research/`) and query CodeGraph before grep/Read. The index in `.codegraph/` is local and git-ignored: build it with `codegraph init -y` (PowerShell).

## Dev machine notes (Windows)
- Build in PowerShell with `JAVA_HOME` set: `$env:JAVA_HOME="C:\Program Files\Eclipse Adoptium\jdk-25.0.4.101-hotspot"; .\gradlew.bat assembleDirectDebug`. `java` is not on the Git Bash PATH, so `./gradlew` fails there. Do not use `cmd /c` (it resolves to msys).
- Android SDK: `%LOCALAPPDATA%\Android\Sdk` (path in git-ignored `local.properties`). No cmdline-tools installed.
- Emulator: AVD `pixel_7_-_api_36_0`, start it from Android Studio Device Manager. Install and launch: `adb install -r app\build\outputs\apk\direct\debug\app-direct-debug.apk` then `adb shell am start -n app.puzzles/.MainActivity`.
- Screenshots: `adb shell screencap -p /sdcard/s.png` then `adb pull`. Do not redirect `adb exec-out` in PowerShell (corrupts binary).
- Versions: Gradle 9.6.0, AGP 9.5.0 (built-in Kotlin, so no kotlin-android plugin), Kotlin 2.4.21, compileSdk 37.
- Two devices are usually attached (emulator + Xiaomi 15, serial `17b8fd13`): always pass `adb -s <serial>` and set `$env:ANDROID_SERIAL` for Gradle.
- Xiaomi 15 (HyperOS) needs Developer options → **Install via USB** and **USB debugging (Security settings)** both on, or installs and input injection fail (`INSTALL_GRANT_RUNTIME_PERMISSIONS` / `INJECT_EVENTS`). Toggling can drop the USB connection: replug and accept the prompt. Gradle `connected*AndroidTest` may still fail on the `-g` flag; install the APKs by hand instead.
- Benchmarks: build with `.\gradlew.bat :benchmark:assembleBenchmarkRelease`, `adb install -r` both `app\build\outputs\apk\direct\benchmarkRelease\app-direct-benchmarkRelease.apk` and `benchmark\build\outputs\apk\benchmarkRelease\benchmark-benchmarkRelease.apk`, then `adb -s <serial> shell am instrument -w -e class app.puzzles.benchmark.<Class> -e additionalTestOutputDir /sdcard/Download -e no-isolated-storage true app.puzzles.benchmark/androidx.test.runner.AndroidJUnitRunner`. Classes: `StartupBenchmark`, `MinesGestureBenchmark`, `SlideBenchmark`. On the emulator add `-e androidx.benchmark.suppressErrors EMULATOR`. Do not pipe the output through `Select-Object -Last N` if you need every test's result.
- Judge jank from Perfetto FrameTimeline `jank_type` (pull the `.perfetto-trace` from `/sdcard/Download`, query with the `perfetto` Python package), not from `frameOverrunMs` percentiles: Buffer Stuffing inflates those. `dumpsys gfxinfo` reports 0 frames on the Xiaomi. The phone runs 60 or 120 Hz depending on the moment.
- Git Bash has no `python`; use PowerShell for Python.

## Stack
Kotlin + Jetpack Compose (Material 3). Game logic in pure Kotlin Multiplatform modules (`commonMain` only, no Android imports). Hilt for DI, Navigation 3, Room (stats), DataStore (settings), kotlinx.serialization (saves).

## Module layout (target)
`:app` · `:core:engine` (KMP) · `:core:board` · `:core:designsystem` · `:core:data` · `:core:testing` · `:feature:hub|stats|settings|tipjar` · `:tipjar:play` / `:tipjar:noop` · `:games:<id>:engine` (KMP) · `:games:<id>:ui` · `:benchmark`. Exist so far: `:app`, `:games:switches:ui`, `:games:switches:engine` (KMP: rules, generator `v1`, tests incl. GF(2) solvability; 200 golden-seed pins; `frozen.txt` + `scripts/check-frozen.sh` guard `generators/v1` in CI. Note `SwitchesEngine.toggle` is shared with the generator: changing it changes v1 output, and the golden test catches that), `:benchmark`, `:core:engine`, `:core:designsystem` (Android library: theme + generated tokens; copy its `build.gradle.kts` for new Android libraries), `:core:data`, `:core:board` (`PanZoom` maths with unit tests, `ZoomPanGrid` gesture host + per-cell TalkBack layer, `drawSwitchesBoard`/`drawSlideBoard` draw helpers; spike uses them).

## Rules
- Engines are pure `commonMain`. A game implements `GameEngine<S, A, C>`; `reduce` is synchronous, pure and under 1 ms.
- Randomness only through our own `Pcg32` / `SplitMix64`. `kotlin.random` and `java.util.Random` are forbidden (detekt `ForbiddenImport`).
- Never edit a released `generators/vN/` folder (listed in `frozen.txt`). A generator change is a new `vN+1` with a `DailySchedule` cut-over date. Golden-seed tests (200 seeds per version) must pass.
- No user-visible string outside resources. Accessibility text goes through `A11yModel` keys. Languages: en, es, pt-BR, fr, it; a missing translation fails the build.
- Every save-format change needs a migration and a fixture from the previous version. Fixtures are kept forever.
- Money-free app: no analytics, crash-reporting SDKs or network code. The `direct` flavour must have no `INTERNET` permission and no Google Play Services / billing classes (CI guards).
- Every new dependency needs a licence check (must be FOSS-compatible for F-Droid).
- Generic game names only (Sudoku, Mines, Merge, Switches, Pixel Logic, Code Breaker, Slide 15, Solitaire). Never Minesweeper, 2048, Picross, Mastermind or Lights Out. All art is original.
- Colours come from `design/tokens/tokens.json` (source of truth), never hard-coded in UI code. Colour is never the only cue.
- Business logic is tested in Core/engine modules; boards are pure functions from state to drawing so they can be screenshot-tested.

## Definition of done (per game)
Engine property tests + golden seeds · matches the design spec with screenshot tests · undo/redo work and the game survives `adb shell am kill` · daily puzzle and stats wired · TalkBack walkthrough passes · all 5 locales complete · adds ≤ 2 MB per ABI · frame-time benchmark passes · store screenshots refreshed.

## Workflow
Trunk-based on `main`; `release/x.y` branches; tags only from release branches; backports by PR label. Pattern borrowed from `D:\Projects\MoneyRecord` (`cut-release.yml`, `backport.yml`, fastlane layout).
