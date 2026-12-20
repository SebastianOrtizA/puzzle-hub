# Name and trademark review

Written 2026-12-20. This is a naming review and a first-pass collision **screen**, not legal advice. The author is not a lawyer. A web search or a database search is a screen, not clearance: **no name in this document is cleared**. Before money or release depends on a name, the founder runs the official searches in section 4 and decides whether to pay for an attorney.

## 1. Where we are and why "Puzzles" cannot be the final name

Today the app is "Puzzles" (`app_name`, `hub_title`, About text, store titles) with `applicationId = "app.puzzles"`. It was always a working title (`README.md`, `docs/roadmap.md` Phase 0).

Why it fails as a final name:
- **It is the generic word for the product.** A generic or merely descriptive term cannot be registered as a trademark for puzzle software, and nobody can stop a competitor from using it. Recent TTAB decisions on puzzle-game marks (a block-puzzle icon refused as merely descriptive of the game) show the office is strict about this.
- **It cannot be found.** A Google Play or F-Droid search for "puzzles" returns thousands of apps. A name that cannot be searched cannot be recommended by word of mouth, and word of mouth is the only marketing this app has.
- **It cannot be defended.** If someone ships a worse app called "Puzzles" or "Puzzle Hub", we have no claim, and F-Droid forks of an AGPL project need a rule that says they must rename.
- **The package id inherits the problem.** `app.puzzles` is a reverse-DNS id for a domain we do not own (`puzzles.app` is certainly taken), and the id is permanent once published (section 4).

What the final name must do:
1. Be distinctive: a coined or arbitrary word, not a description of puzzles.
2. Be pronounceable and spellable by speakers of en, es, pt-BR, fr and it, with no bad or comic meaning in any of them (needs a native check, see section 3).
3. Fit a launcher label (about 12 characters or fewer, no truncation) and the 30-character Play title with a short descriptor, for example `Name: Logic Puzzles`.
4. Have a free package id, ideally a matching domain we can own, and a free repository/handle.
5. Fit the calm "Ink & Paper" brand (`docs/ui-ux-plan.md`): quiet, craft, paper, pencil.
6. Not use, suggest or contain any of the generic game names (Sudoku, Mines, Merge, Switches ...), and not imply that those names are ours.
7. Not collide with a software or game brand in Nice classes 9 (downloadable software), 28 (games), 41 (online entertainment) or 42 (software services), nor with a FOSS Android app that F-Droid users would confuse it with.

## 2. Candidates and first-pass screen

**How the screen was done.** WebSearch (US-biased) for each name with "app / puzzle / Android / trademark", then reading the result titles and summaries. DNS lookups (A record present or not) for a few domains, and a GitHub profile URL status check for handles. All checks used only the candidate words, nothing personal.

**What could not be verified** (applies to every row): the USPTO, EUIPO eSearch plus, WIPO Global Brand Database and INPI-BR registers were not queried directly (the aggregator Justia returns 403 to scripts; the official sites need a browser); Google Play and App Store search were seen only through search-engine results, not the stores' own search; the F-Droid search page could not be read by script; domain checks show only whether a name has an A record (a parked or unused registered domain without one would look free); I did not check Nice class 28 and 41 registers by name. "Nothing found" therefore means "nothing found by this method", and a thin search result list is weak evidence.

| Name | Idea | What the screen found | Verdict |
|---|---|---|---|
| Pencilmark | Sudoku term for notes | A logic-puzzle app called Pencilmark exists (independent developer, web now, Google Play planned), plus several GitHub/PyPI projects. Same market. | Drop |
| Ponder | thinking | "Ponder" logic puzzles with App Store + Play listings, "Ponder Club" daily puzzles, an open-source Android puzzle app named Ponder. | Drop |
| Tessera | mosaic tile | At least five Play apps called Tessera (logic, tile match, jigsaw, word). | Drop |
| Cairn | stacked stones | CAIRN is a registered mark for game software (a game studio); several Play puzzle apps called Cairn. | Drop |
| Koan | zen puzzle | Several Android games and a meditation app called Koan/Kōan. | Drop |
| Quire | paper term | Quire (task management, io.quire.app) and a Markdown journal on Play. | Drop |
| Trama | weave, plot (es/pt/it) | "Trama: Word Puzzle Game", a calm offline puzzle app, on the App Store (en/pt/es). Same positioning. | Drop |
| Deckle | rough paper edge | "Deckle" book-writing software, plus an Android "Deckle: Event games" app. | Drop |
| Gridwell | grid | "Gridwell: Nonogram Puzzles" is on Play. | Drop |
| Inkgrid | ink + grid | Several unrelated nonogram projects share the name. | Drop |
| Tallymark | tally marks | "Tallymark" scorekeeper app on Play (class 9 overlap). | Drop |
| Stipple | ink dots | STIPPLE is a US software-service mark (image tagging) and the company existed in software. | Drop |
| Graphite, Marginalia, Sumi, Nib | pencil / book / ink | Steam game "Graphite"; several apps called Marginalia (drawing app, arcade game, itch puzzle); "SUMI SUMI" puzzle game (different spelling, same field); "Nib" is too short to screen meaningfully. | Drop |
| Pilcrow | the ¶ sign | Several open-source Android Markdown editors called Pilcrow (one is "no ads, no tracking, free and open source"), which is exactly our F-Droid audience. | Weak: confusion in FOSS Android |
| Obelus | the ÷ and † signs | "Obelus" finance app on Play, a board game, a browser puzzle game. | Weak |
| Foolscap | old paper size | Nothing found, but it contains "fool", is unknown outside English, and I recall a Python library of the same name (not verified). | Not recommended |
| **Hatchmark** | hatch marks: pencil/ink shading and tally strokes | No app, game or mark found. Nearest: "HatchMark Studio", a small graphic-design company in the US (thinly documented), and many unrelated "HATCH" marks (food, clothing). GitHub handle `hatchmark` returned 404 (free). `hatchmark.com/.app/.org` have DNS records (taken or parked); `.games`, `.net` do not. | **Shortlist 1** |
| **Crosshatch** | cross-hatching, an ink technique; also reads as a grid | No software or game mark found; the CROSSHATCH marks found cover clothing and cosmetics. A "Crosshatch" serene puzzle game is in development on itch.io for desktop. "crosshatch" is the AOSP codename of the Pixel 3 XL, so it appears in Android ROM/device lists. `crosshatch.dev` has a record, `.games` does not; the GitHub name is taken. | **Shortlist 2** |
| **Colophon** | the maker's note at the end of a book | No mark or app found, but the searches returned only class-9 explainers, so it is effectively **unscreened**. It is a real word in all five languages (colofón, colofão, colophon, colofone), so it reads naturally. I recall a type foundry with this name (not verified). `colophon.app` and `.games` have records. | **Shortlist 3** |

The first screen dropped or weakened 19 of the 22 names, which says something: the calm-puzzle-app space is crowded and short dictionary words are almost always taken. The three survivors are survivors of a *thin* test, not good news yet.

## 3. Shortlist and risks

**1. Hatchmark** (9 characters; Play title `Hatchmark: Logic Puzzles`, 24 characters)
- For: a coined compound with a real image (the strokes of a pencil shading and of a tally count), no hit in any app search, the GitHub handle is free, and the glyph is easy to draw (see section 5).
- Risks: (a) HatchMark Studio, a design company: a design-services mark in class 42 or 35 would not necessarily block a game in class 9, but an attorney should read it. (b) "H" is silent in fr/es/it/pt, so those users say "atch-mark"; still readable, but check with native speakers. (c) `hatchmark.com/.app` are taken, so the package id cannot follow the `app.<name>` pattern unless we buy another domain (see section 4). (d) Plain "HATCH" marks are common in class 9 and 28 elsewhere (not found in software by this screen, but a clearance search should include HATCH as a root).

**2. Crosshatch** (10 characters; `Crosshatch: Logic Puzzles`, 25 characters)
- For: strong ink-and-paper image, easy in five languages, no software mark found.
- Risks: (a) a desktop puzzle game of the same name is in development, same audience and positioning: the highest confusion risk of the three. (b) The Pixel codename can pollute Android searches ("crosshatch" ROMs). (c) The name is a known craft word, so the mark is on the "suggestive" side and weaker than a coined word.

**3. Colophon** (8 characters; `Colophon: Logic Puzzles`, 23 characters)
- For: a real word in all five languages, short, thematically apt (the maker's mark at the end of the book), arbitrary for software so registrable.
- Risks: (a) effectively unscreened here. (b) Probably in use by publishers and design businesses (class 9 conflicts are possible), (c) obscure word, so some users will not know how to say it, (d) `colophon.app` is taken.

**Top recommendation: Hatchmark**, conditional on the official searches in section 4 coming back clean. If it does not, do not pick the next name from this list by default: run another naming round with the same screen first. A name chosen under release pressure is the usual cause of a later forced rename.

## 4. Plan

### What the founder must do personally
1. **Pick a decision date** (suggested: by 2027-01-08) and a fallback name from this document.
2. **Official searches (free, an afternoon per name).** Search the root word and close variants (for Hatchmark: HATCHMARK, HATCH MARK, HATCHMARKS, HATCH + MARK, phonetic "HACHMARK"):
   - US: the USPTO Trademark Search (it replaced TESS).
   - EU: EUIPO eSearch plus.
   - World/Madrid: WIPO Global Brand Database.
   - Brazil: INPI's trademark search (busca de marcas) on the gov.br INPI site.
   Filter by Nice classes 9, 28, 41 and 42, and read every live mark whose word looks, sounds or means something similar, not just exact matches.
3. **Store and platform search by hand:** Google Play, F-Droid, the App Store (even if iOS is later), itch.io and Steam, searching the name and its misspellings.
4. **Check the domain and handle for real** (registrar search, not DNS): the `.app` or `.games` domain and a GitHub organisation or repository name.
5. **Decide whether to hire an attorney.** A clearance opinion on one name, and the filing if you proceed, is what turns a screen into something you can rely on. Approximate costs, from memory, verify before budgeting: attorney clearance search roughly USD 300 to 1,500 per name (a full opinion costs more); USPTO filing about USD 350 per class; EUIPO about EUR 850 for one class online, with a small fee per extra class; INPI Brazil a few hundred reais in official fees. Class 9 alone is the minimum, add 41 if you also want to cover online play.
6. **Decide whether to file at all.** Not filing is allowed: an unregistered name used in commerce has some common-law rights in the US, none useful in the EU and Brazil, where rights go to whoever files first. Brazil and the EU are first-to-file, so if the app grows, file there before announcing widely. Open-source licence (AGPL) does not give anyone trademark rights, so even without filing, add a `TRADEMARKS.md` that says forks must use another name.
7. **Decide the owner** (you personally or a legal entity). The Play developer account, the trademark and the signing key should have the same owner, and changing owner later costs money.

### What Claude can do once the name is picked
Do all of this in one branch, in this order, so the name is final before anything is uploaded.

Places the name or package id appears today (counted from the repo):
- `app/build.gradle.kts`: `applicationId = "app.puzzles"` (and `namespace`). **This is the one that matters.**
- `app/src/main/res/values/strings.xml`: `app_name` (the launcher label). There is no per-locale override today.
- `feature/hub` strings, five locales: `hub_title` ("Puzzles", identical in all five).
- `feature/settings` strings, five locales: `about_free_body` starts with the name. About also shows the source URL (the GitHub repository, whose name is `puzzle-hub`).
- Store listings: `fastlane/metadata/android/*/title.txt` (five files), plus the names in full descriptions if added.
- `settings.gradle.kts`: `rootProject.name = "Puzzles"`; theme names `Theme.Puzzles` and the `PuzzlesTheme` composable (internal, rename for tidiness only).
- Docs: `README.md`, `CLAUDE.md`, `docs/*.md`, wireframes in `docs/design.md`.
- `benchmark`: `TARGET_PACKAGE` in `Scenarios.kt` and the `adb ... am start -n app.puzzles/.MainActivity` commands in `CLAUDE.md`.
- The 154 Kotlin files under `package app.puzzles...` and the 14 module `namespace`s: **internal, no user ever sees them.**
- Not affected: Room database name, DataStore file names, save paths (they do not contain the package id), signing key aliases.
- Later: F-Droid metadata (`metadata/<applicationId>.yml`), the Play Console app entry, the GitHub repository name and description (renaming a repository keeps redirects).

**Package id: change now, not later.** On Google Play the `applicationId` is permanent once the first build is uploaded, and F-Droid also keys the app on it. Changing it after release means a new app: the old one cannot be updated into it, users lose their installs, saves and stats (they live in app-private storage), and the listing's reviews and installs start from zero. Changing it **before** the first upload costs about one line plus the test and benchmark references. Recommendation: change only `applicationId` (and the `TARGET_PACKAGE` and docs references) and **leave the internal `namespace`s and Kotlin packages as `app.puzzles.*`**. It is invisible to users, it avoids a 154-file rename, and the rename of internal packages can happen any time later if it ever bothers us. Choice of id: `app.<name>` is only honest if we own `<name>.app`; otherwise use a domain we do own, or `io.github.<owner>.<name>` (acceptable on both stores, ties the id to the public repository). Decide this together with the domain.

Mechanical order for the rename branch: strings in five locales, `applicationId`, listings and fastlane, About text, `TARGET_PACKAGE`, docs, then run the screenshot tests (goldens containing "Puzzles", mainly Hub and About, will need re-recording), the app unit tests, a minified release build, and an install on a clean emulator and on the Xiaomi (an install of the renamed app sits beside the old `app.puzzles` build, so uninstall the old one to avoid two icons).

### Timing
- v1.0 is expected around the end of February 2027, and the Play closed test needs 14 days with at least 12 testers, so it must start by mid-February and the app has to exist in the Play Console (with its final package id) before that.
- Therefore: **name decided by the beginning of January; official searches and an optional attorney opinion in the first half of January; rename branch merged by about 2027-01-20; Play Console app created with the final id right after.** Filing can run in parallel and does not block the release, but do the searches before announcing the name publicly.
- F-Droid merge request: after the name and id are final and a release tag exists. F-Droid will not accept the id changing later without a new app.
- Beta testers (also needed for the real-device TalkBack pass) should be recruited under the final name.

## 5. UI/UX view

- **The brand is already defined by tokens.** `design/tokens/tokens.json` has paper `#F7F6F2` and ink-blue `#2F4B8F` (dark: `#131412` and `#A9BEFF`), with Inter as the face. The wordmark should be typography only, in Inter semibold, in `primary` on `surface`, so it needs no new colour and passes `TokenContrastTest` automatically.
- **Mark idea (if Hatchmark):** a tally group of four vertical strokes struck by one diagonal stroke, which is also the shape of cross-hatching. It is a single-colour glyph, so it works as the adaptive launcher foreground, as the Android 13 monochrome layer (`ic_launcher_monochrome`, which exists), as a favicon and in the About header. Draw it as a vector like the existing `ic_*` icons and keep the existing background colour resource. Original art only, no stock tally icon.
- **Launcher icon:** the current icon is vector art in `:app` and contains no brand text as far as the resource names go (I did not open the drawables); confirm it does not carry the word "Puzzles". No text in the icon: the OS draws the label, and text in an icon is unreadable at 48 dp and cannot be localised.
- **Launcher label:** `Hatchmark` (9 characters) fits without truncation at normal and large font scales; test `Crosshatch` and `Colophon` at 200% font scale if they come back. The label is not localised, which is right for a brand name.
- **Hub:** today the Hub heading is the app name (`hub_title`). Keep it as the large title (it is also the screen's accessibility heading) and, once the glyph exists, put it to the left of the name at about 28 dp. Do not repeat the name in the top bar and the title.
- **Splash:** the splash uses the launcher icon on `surface` (`generateTokens` already writes those colours). No wordmark on the splash: the app starts in about 216 ms on the Xiaomi, so a wordmark would only flash.
- **Store graphics:** the feature graphic is the wordmark plus the glyph on paper, with four board thumbnails (the Hub already draws them). No screenshots of other companies' games.
- **Tone of the name in the UI:** the About screen says "<name> is free software under ..."; keep the name as a plain proper noun in all five languages (never translate it, never decline it).

## 6. Check against the naming rule

The project rule (`CLAUDE.md`): generic game names only (Sudoku, Mines, Merge, Switches, Pixel Logic, Code Breaker, Slide 15, Solitaire); never Minesweeper, 2048, Picross, Mastermind or Lights Out.
- None of Hatchmark, Crosshatch or Colophon contains or resembles a forbidden or generic game name.
- The rule works in both directions: the app name must not start with, or be followed in the title by, a game name as if it were part of the brand (for example "Hatchmark Sudoku"), because that would claim the generic word. In descriptions, using "Sudoku", "Mines" and so on is descriptive use, which is fine. One caution from the search results: a trademark held in Japan for the word "Sudoku" was mentioned in a summary (not verified). Using the word as a plain game name is common practice worldwide, but the store listings should never present it as a brand of ours.
- Merge's win text was already changed to "goal tile" on 2026-12-19 for the same reason.
- A future game named after the app (a "Hatchmark" game inside the Hatchmark app) should be avoided, so that the brand and a game name never mean the same thing.

## Decisions for the founder

1. Is the next step another naming round, or do you accept Hatchmark as the working favourite and test it with the official searches first?
2. Attorney or self-search only? Filing in which of US / EU / Brazil, and in which classes?
3. Owner of the name, the developer account and the signing key (you or an entity)?
4. Package id scheme (`app.<name>` with a domain you buy, `io.github...`, or another domain) and which domain to buy.
5. Keep the internal `app.puzzles.*` Kotlin packages (recommended) or rename them after the release.
6. A native-speaker check of the final name in es, pt-BR, fr and it (a friend or a tester is enough).
7. Whether to publish a `TRADEMARKS.md` (recommended) so F-Droid forks use another name.

## Sources of the screen

Search results used (search-engine summaries, not official registers): the Play and App Store listings and project pages found for Pencilmark, Ponder, Tessera, Cairn, Koan, Quire, Trama, Deckle, Gridwell, Inkgrid, Tallymark, Pilcrow, Obelus and Marginalia; Justia and Trademarkia aggregator records for CAIRN, STIPPLE and CROSSHATCH; the LineageOS and 9to5Google pages for the "crosshatch" Pixel codename; TTAB decision coverage (TTABlog, Bloomberg Law) for puzzle-game marks. Re-run the screen before relying on any of it: pages change.
