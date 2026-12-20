# Name and icon: findability first (trademark deliberately out of scope)

Founder decision (2026-12-20): skip trademark screening and optimise for a name people can find, say and type in
English, Spanish, Portuguese (Brazil), French and Italian, plus a strong launcher icon. This replaces the ranking in
`docs/naming-and-trademark.md` (kept for its repo inventory and plan). Concept sheet: `docs/brand/tinta-icon-concepts.png`.

## 1. What "easy to find" means for this app

People find an app in three ways: they type a keyword in the store, they hear the name from a friend and type it, and
they see the icon on a home screen. The name has to survive the second one in five languages.

1. **Say it, then spell it.** Heard once, would a Spanish, French or Brazilian listener type the same letters? Silent
   letters (the "H" in Hatchmark in four of our languages), clusters like "tch", and "th" fail this test.
2. **Typeable.** Letters a-z only, no diacritics, one word, 5 to 8 letters, two or three syllables, open vowels.
3. **Same pronunciation everywhere**, with a neutral or friendly meaning in all five languages.
4. **Not already owning the search results** for a puzzle query (checked only with a thin web search here, not Play's
   own search).
5. **The name does not have to contain "puzzle".** Play weighs the title, so the brand is a short, ownable word and the
   *descriptor* in the title does the keyword work, localised per language.

## 2. Scorecard (3 = best)

| Name | Say | Spell | Type | Meaning in en / es / pt / fr / it | Fit with Ink & Paper | Crowding (web screen) | Total |
|---|---|---|---|---|---|---|---|
| **Tinta** | 3 | 3 | 3 | tint / ink / ink or paint / (none, reads as foreign) / ink | 3 (ink) | no puzzle app found | **15** |
| **Tabula** | 3 | 3 | 3 | tabula / tabla (board) / tábua (board) / table / tavola (board); "tabula rasa" known | 2 (boards, writing tablet) | one unrelated Turkish word game | **14** |
| Pluma | 3 | 3 | 3 | none / pen (feather) / pena (close) / plume (feather) / piuma (close) | 3 (pen) | no puzzle app found | 14 |
| Lino | 3 | 3 | 3 | none / lino (linen) / not a word (linho) / lino = linoleum / lino (linen) | 2 | a 2010 board game, similar "Linyo" app | 12 |
| Hatchmark | 1 | 1 | 2 | none; silent H in es/pt/fr/it | 3 (hatching) | unclear | 10 |
| Nodo | 3 | 3 | 3 | node / knot / knot / (nœud) / knot | 2 | **dropped**: a daily "Nodo Puzzle" and a "Nodo" logic crossword exist | n/a |

Hatchmark was the earlier top pick on a collision screen only; on findability it is the weakest of the group, so it is
demoted.

**Recommendation: Tinta.** It is ink, so the name *is* the Ink & Paper theme; it is spelled and said the same in all
five languages; five letters fit a launcher label at 200% font scale. Runner-up: **Tabula** (Latin for board, pan-Romance
root, and it starts with the same T, so the icon below works for either).

## 3. Store title strategy (30 characters on Play)

The brand is the first word, a localised descriptor follows. Sudoku is the same word in every language and is the highest
volume keyword; "logic" is localised. Lengths checked.

| Locale | Title | Chars |
|---|---|---|
| en-US | Tinta: Sudoku & Logic Games | 27 |
| es-ES | Tinta: Sudoku y juegos lógicos | 30 (tight; fallback "Tinta: Sudoku y lógica", 22) |
| pt-BR | Tinta: Sudoku e jogos lógicos | 29 |
| fr-FR | Tinta : Sudoku et logique | 25 |
| it-IT | Tinta: Sudoku e giochi logici | 29 |

Launcher label and the Hub title stay just `Tinta` (not localised). Short descriptions already carry the four game names;
add the localised words people actually type for the other games (for example "minas" in Spanish) in the full
description, not as extra brand words. Keep the generic-names rule: never the trademarked game names.

## 4. Icon: what it has to do

- Read at 48 px and 32 px (search results, notifications), in a circle mask and a squircle mask.
- Work as an Android 13 themed (monochrome) icon: one silhouette, no colour dependence.
- Look like *ours*, not like a generic grid or a calculator. Four games means the mark cannot be one game's board.
- Use only existing tokens: ink `#2F4B8F`, paper `#F7F6F2`, and the dark-theme amber `#F2B766` as the single accent. No text
  in the icon (the OS draws the label; text is unreadable at 48 dp and cannot be localised).
- Stay inside the 66 dp adaptive safe zone of the 108 dp canvas.

## 5. Four directions (see the sheet)

| | Concept | Strength | Weakness |
|---|---|---|---|
| **A** | **Tile T**: a T (for Tinta, and for Tabula) built from the 3x3 game grid, the stem tip in amber | Monogram plus grid says "brand" and "tile puzzles" in one glance; strongest at 48 px; clean monochrome silhouette; works as favicon, About header and wordmark glyph | Five-cell T is a pentomino, which can read as a block-stacking piece; keep the amber tile and the faint cells so it reads as a grid |
| B | Drop on grid: one paper drop over a faint grid | The most literal "ink" plus "game board"; good at 48 px | The drop hides the grid; reads less ownable |
| C | One big drop and one amber tile | The simplest and most memorable shape | Says "ink" but not "games"; the amber square feels arbitrary |
| D | 3x3 tiles, centre tile with an ink dot | Calm, minimal | Looks like a generic app-switcher or grid icon; weakest |

**Recommendation: A**, with B as the alternate if you want it literal. A has one more advantage: it survives a name
change from Tinta to Tabula without redrawing, because both start with T.

## 6. Next steps once you pick

1. **Name:** change `app_name` and the Hub title (`hub_title`) in five locales, `fastlane/**/title.txt` to the table above,
   README, About text, `docs`, and the `puzzle-hub` repository name (optional). Do not touch the 154 internal
   `app.puzzles.*` Kotlin packages.
2. **Package id:** choose a neutral `applicationId` that does not contain the brand (so a later rename is only strings and
   store text), and set it before the first Play upload; it cannot change afterwards.
3. **Icon:** draw the chosen concept as `ic_launcher_foreground.xml` (vector, inside the safe zone) and
   `ic_launcher_monochrome.xml`, background from the ink token via `generateTokens`; update the splash and the favicon;
   check at 48 dp in the circle and squircle masks and as a themed icon on the Xiaomi.
4. **Store graphics:** retake the Hub screenshot (it shows the name), then the feature graphic: the glyph plus the word
   `Tinta` in Inter semibold on paper, with four board thumbnails.
5. **Native-speaker check** of the descriptor words per language (es, pt-BR, fr, it) before release.

## Not done here

No trademark, domain or handle search was run (out of scope by decision). The crowding column is a web search, not Play's
own search, so a quick manual Play and F-Droid search for `Tinta` is still worth ten minutes before the rename.
