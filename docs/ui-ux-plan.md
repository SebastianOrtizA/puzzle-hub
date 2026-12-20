# UI/UX review and improvement plan (2026-12-13)

Based on the screenshot goldens and the UI code, not on a live run on a device.
Mock-ups (private): https://claude.ai/artifact/AoPTZ1FdnKNYnefSA5YJHs

## Verdict

The engines, saving and accessibility plumbing are solid. The interface is still a functional skeleton and is well short of `design.md`: no game top bar, no thumbnails, no results, no help, no icon, default Material colours leaking through. This should be done **before M4 (release)**.

## Findings

### P0: bugs and data loss

| # | Finding | Fix |
|---|---|---|
| 1 | **New game** and **Daily** replace the current game at once; there is no way back, and it can count as a loss. Tapping Daily while playing the daily restarts it (`GameViewModel.start`). | Daily resumes if already current. Separate save slots for daily and free play. After New game, a snackbar with **Undo** that restores the previous save (keeps the "no are-you-sure" rule); record the abandon only when the snackbar goes. |
| 2 | The hint ring is `primary` drawn on Switches' violet: about 1.1:1, nearly invisible on a lit cell. | Two-tone ring (surface outside, onSurface inside), shared by all boards. |
| 3 | `PuzzlesTheme` sets only some Material roles, so cards, number keys and switches use default M3 lavender. | Set every role from tokens (containers, secondary/tertiary, outlineVariant). |
| 4 | Error digit on a same-value cell is 2.8:1. Minor grid lines are 1.5:1, though `tokens.json` asks for 3:1. | New values below; a unit test that checks token contrast. |
| 5 | Switches shows its TalkBack summary ("Switches board, 5 by 5, 15 lit") as visible text. | A real status line: "Moves 7 · Par 9". |
| 6 | No `android:icon` in the manifest. | Original adaptive icon with a monochrome layer. |

### P1: usability

- **No game frame.** No back button, title or timer. Status is loose text above or below the board.
- **Buttons have no hierarchy.** Five or six identical filled pills wrap onto two rows; New game weighs as much as Undo. Text only.
- **Flag and Notes** look disabled when off, and barely different when on.
- **Hub** is names on blank cards: no thumbnails, daily state, date or per-game colour. Settings is a text link; Back in Settings is a text button.
- **No how-to-play.** Switches cannot be understood without it.
- **No end of game moment:** one line of small text. No stats page (one line under the board).
- **Mines:** all numbers the same colour; Expert cells are about 26 dp on screen (design asks for a "Large cells" option).
- **Merge:** the "2" tile is barely distinct from an empty cell (light); 2048, 4096 and 8192 share one colour.
- **Sudoku:** no remaining-digit counts, no long-press lock; the pad is disabled until a cell is selected, which blocks digit-first play.
- **Generating** replaces the screen with a bare spinner.
- **Landscape and tablets** (inferred from layout code): a full-width square board pushes controls off screen. Needs a side-by-side layout.
- **Typography:** `design.md` asks for Inter; the theme sets none.

## Proposed design

### Themes (see mock-ups)

1. **Ink & Paper (recommended):** warm neutrals, ink-blue actions. Calm, and unlike default Material.
2. **Slate & Teal:** cool alternative.
3. **High contrast:** accessibility option, not a cosmetic one.

Ship 1 and 3; 2 is a later free extra. All text pairs in the mock-ups are at least 4.5:1. Minor grid lines are about 2:1 in themes 1 and 2 (3:1 looks heavy), so the token rule should become: major lines 3:1, minor 1.8:1, High contrast 3:1 everywhere.

| Ink & Paper | Light | Dark |
|---|---|---|
| surface / board | `#F7F6F2` / `#FFFFFF` | `#131412` / `#1B1D1A` |
| container | `#ECEAE3` | `#262824` |
| onSurface / variant | `#1C1B18` / `#57544C` | `#ECEAE3` / `#ABA79C` |
| primary / onPrimary | `#2F4B8F` / `#FFFFFF` | `#A9BEFF` / `#10204A` |
| line minor / major | `#B9B5AA` / `#57544C` | `#4A4D45` / `#ABA79C` |
| selected / peer / same | `#C9D3EE` / `#ECEFF8` / `#D5DDF2` | `#2F3F6E` / `#232838` / `#2A3456` |
| error | `#9E1F19` | `#FF9B90` |
| Sudoku / Mines / Merge / Switches | `#2F4B8F` `#0F6B5C` `#8F5200` `#6B3D8F` | `#A9BEFF` `#6FD3BE` `#F2B766` `#CBA6F0` |

Each game's accent colours its thumbnail, board highlights and top-bar detail. Buttons stay `primary`. Theme setting: System / Light / Dark, plus a High contrast switch and the planned opt-in wallpaper colour (chrome only).

### Shared game frame
```
←  Sudoku                    4:31  ⋮
   Medium · Daily
[ status: mines left / score / moves ]
[            BOARD                  ]
[ input: digit pad or Reveal|Flag   ]
 Undo     Redo     Notes     Hint
```
- One `GameScaffold` in a new `:core:ui`, replacing the four hand-made action rows.
- Bottom bar: icon plus label, at most 4 items, disabled ones stay in place.
- ⋮ opens a sheet: New game (difficulty chips), Daily, How to play, Statistics, Settings.
- Mines uses a two-segment **Reveal | Flag** control, not a chip.
- Timer can be hidden in Settings.

### Screens
- **Hub:** icon buttons for Stats and Settings; Continue card with live thumbnail and resume button; 2-column tiles with board thumbnail and daily state (not played / in progress / done).
- **Results sheet:** time or score, best, streak; "Next puzzle" (primary), "Back to games". For a Mines loss: "Undo" first.
- **How to play:** a sheet per game with one diagram, shown once on first open.
- **Statistics:** per game and difficulty; bars drawn in Canvas.
- **Settings:** top app bar; groups Appearance / Play / About (version, source code, licences, privacy).

### Feel
- Cell feedback 100 ms, sheet 300 ms, solved wave across the board 600 ms. All off with reduced motion.
- Optional sounds, off by default. No confetti, to stay calm.

## Libraries and assets

| Item | Use | Licence | Advice |
|---|---|---|---|
| Material Symbols | Icons, copied as vector drawables | Apache-2.0 | Yes. No icon library dependency. |
| Inter (Latin subset) | Type, tabular figures | OFL-1.1 | Yes |
| Atkinson Hyperlegible Next | Optional legible font | OFL-1.1 | Later |
| AboutLibraries | Licence screen | Apache-2.0 | Yes |
| `material3-adaptive` | Tablet and landscape | Apache-2.0 | Yes |
| Compose `ui-test-junit4-accessibility` | Automated accessibility checks in tests | Apache-2.0 | Yes, test only |
| Kenney UI audio | Sounds | CC0 | When sounds land |
| Lottie, chart libraries, confetti | | | No: size, and Compose is enough |

Check each licence and current version when adding, and the APK against the 8 MB CI limit.

## Plan

| Phase | Content | Size |
|---|---|---|
| 1. Fix (done 2026-12-13) | Findings 1–5; token contrast test | S |
| 2. Foundation (done 2026-12-13) | New tokens, full colour scheme, Inter, shapes, icons, launcher icon | M |
| 3. Game frame (done 2026-12-13) | `:core:ui` scaffold, bottom bar, menu sheet, timer, status lines; migrate 4 games | L |
| 4. Hub (done 2026-12-13) | Thumbnails, daily state, Continue card | M |
| 5. Moments (results sheet and how to play done 2026-12-17) | Results sheet (`ResultSheet`), how to play (`HowToPlay`, both in `:core:ui`), solved wave done 2026-12-17 (`solvedWave` in `:core:board`, off with system animations off; Switches, Sudoku, Mines); cell feedback done 2026-12-20 (`Modifier.cellPulse` in `:core:board`: 100 ms flash on the cells a move changed, Switches and Sudoku; Mines is left because its board zooms; off with system animations off), Merge win done 2026-12-20 (`solvedWave` when the goal tile first appears) | M |
| 6. Per game (done 2026-12-17) | Mines numbers and Large cells; Sudoku counts and lock; Merge tile ramp (`tileFill`, tested for contrast and distinct steps) | M |
| 7. Rest (Stats, About, tablet done; High contrast done 2026-12-20) | Stats page, About, High contrast (`highContrastLight`/`highContrastDark` token sets, Settings switch, text and major lines 7:1, minor lines 4.5:1, tested in `TokenContrastTest`), landscape/tablet. phone landscape done 2026-12-20 (`GameScaffold` `LandscapeBody`: below 500 dp of height the board is a square as tall as the screen, and status, `controls` slot, message and the action bar stack beside it; goldens `*_landscape`; tried on the Xiaomi 15 2026-12-20: Sudoku and Mines fine; the Mines board starts at its minimum cell size so a 9x9 pans in the short view) | L |
| 7b. Layout and reach (2026-12-17 review, see `improvement-plan-2027.md` A1–A9, A11) | Board anchored to the bottom, fixed bottom-bar slots, `StatusStrip`, Sudoku count badge at 200% text, daily in one tap, menu sheet state, predictive back, settings groups | M |
| 8. Verify | TalkBack walkthrough, frame benchmarks, store screenshots | M |

Every phase re-records goldens and ships all 5 locales. Phases 1–6 should precede release; in 7, only About is release-critical.

## Decisions for the founder
1. Theme: Ink & Paper, Slate & Teal, or keep indigo? Phase 2 shipped Ink & Paper as the recommended default; still open to change (values in `tokens.json`).
2. Do this before M4? It moves the end-of-February target.
