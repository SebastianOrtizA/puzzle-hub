# M4 Release plan (drafted 2026-12-19)

Goal: Tinta v1.0 on Google Play and F-Droid, plus a signed GitHub APK. Target end of February 2027 (`docs/roadmap.md`).

## Where we start
Done: four games at definition of done except TalkBack on a real device; Tier A (A1–A12) of `docs/improvement-plan-2027.md`; frame benchmarks on the Xiaomi 15; Backup; High contrast; tablet and landscape layouts; Stats and About; privacy policy page; store drafts and screenshots in 5 locales (no accessibility claim); name Tinta and application id.

Not in the repo yet: signing, a release workflow, `versionCode` automation (still `1` / `0.1.0`), reproducible-build check, F-Droid metadata, Play Console setup, any beta group. The tip jar is **out** of M4 (founder, 2026-12-20).

## Critical path
The 14-day closed test is the long pole: Play needs ≥ 12 testers opted in for 14 continuous days before production access (new personal developer accounts). Everything before it exists to start that clock early.

```
W1  Release pipeline + Play Console ──► upload to closed test (clock starts)
W1-2  Recruit 12+ testers (founder) ──┘
W2-4  Closed test 14 days  ║  F-Droid MR, a11y pass with a TalkBack tester, bug fixes (rc builds)
W4-5  Production rollout (staged 20% → 100%), GitHub release, F-Droid merge
```

## Workstreams

### R1. Signing and release pipeline (Claude, founder holds the keys)
- [ ] Upload key + keystore created by the founder; **never in the repo**. Claude adds `signingConfigs.release` reading `TINTA_KEYSTORE`, `…_PASSWORD`, `…_ALIAS` from env/`local.properties`; unsigned build still works for F-Droid and CI.
- [ ] Play App Signing enabled (Play holds the app key); a separate signing key for the GitHub/direct APK, documented in `docs/release.md` with a backup procedure (lose it = users cannot update the direct APK).
- [ ] Version scheme: `versionName` x.y.z from the tag; `versionCode` = `major*10000 + minor*100 + patch` (+ rc counter in the last two digits if needed). One source (`gradle.properties` or a `version.txt`).
- [ ] `cut-release.yml` and `backport.yml` adapted from `D:\Projects\MoneyRecord`: `release/x.y` branch, tag only from it, build `bundlePlayRelease` + `assembleDirectRelease`, attach APK + SHA-256 to a GitHub Release, changelog from `fastlane/.../changelogs/<versionCode>.txt`.
- [ ] CI secrets (keystore base64, passwords) only in the release workflow, environment-protected.
- [ ] Check release builds: R8 on, baseline profile generated and shipped, 16 KB page-size aligned (no native code today, so verify and record), `targetSdk` 36 meets the Play deadline.
- [ ] Size guard stays: direct APK ≤ 8 MB in CI (today well under).

Exit: tag `v0.9.0-rc1` produces a signed AAB and APK in a GitHub Release with no manual steps beyond approval.

### R2. Reproducible build (F-Droid requirement)
- [ ] Build `direct` twice on clean checkouts (Linux CI, fixed JDK 21, pinned Gradle) and diff the unsigned APK; fix nondeterminism (timestamps, `dependenciesInfo` already off, baseline profile output, resource ordering).
- [ ] CI job `reproducible.yml`: two builds, `diffoscope` or hash compare, fails on mismatch.
- [ ] Baseline profile: decide whether F-Droid builds regenerate it (they cannot run the emulator benchmark) → commit the generated profile file to the repo so the build is deterministic.
- [ ] Dependency check: every Gradle dependency resolves from Maven Central/Google; no proprietary blobs (F-Droid scanner). Run `fdroid scanner` locally if available, otherwise follow the scanner rules by hand. Licences are already checked per dependency.

### R3. F-Droid
- [ ] Fastlane metadata is already in `fastlane/metadata/android/<locale>` (en-US, es-ES, pt-BR, fr-FR, it-IT); verify field limits and `changelogs/` names match `versionCode`.
- [ ] Merge request to `fdroiddata` (`com.sebastianortiz.puzzlehub.yml`): flavour `direct`, `AutoUpdateMode`/`UpdateCheckMode: Tags`, `Binaries` pointing to the GitHub APK so the signature matches (reproducible builds let F-Droid ship our signature).
- [ ] AntiFeatures: none expected (no ads, no trackers, no network). Say so in the MR.
- Founder: a GitLab account to open the MR. Review times vary from days to weeks, so open it as soon as `v0.9.x` is tagged, in parallel with the closed test.

### R4. Play Console (founder does the clicks; Claude prepares the text)
- [ ] Developer account verified (identity, D-U-N-S not needed for personal; phone check).
- [ ] App created: package `com.sebastianortiz.puzzlehub`, free, category Games → Puzzle, default language en-US.
- [ ] Store listing ×5 locales from `fastlane/metadata` (title, short, full, screenshots, feature graphic). Claude supplies a paste-ready sheet per locale.
- [ ] **Privacy policy URL**: https://sebastianortiza.github.io/puzzle-hub/privacy
- [ ] **Data safety**: collects nothing, shares nothing, no data encrypted-in-transit claim needed (no network); answers prepared in `docs/release.md`.
- [ ] Content rating questionnaire (IARC): expect Everyone; no violence beyond the mine metaphor, no chat, no purchases.
- [ ] Ads declaration: no ads. Target audience: 13+ or all ages (decide; "all ages" triggers Families policy, so choose 13+ unless the founder wants Families).
- [ ] Government/health/financial declarations: none. News app: no.
- [ ] Countries: all, free.
- [ ] Accessibility claim: **none until a real-device TalkBack pass** (existing rule).
- [ ] Pre-launch report (Firebase Test Lab runs automatically on uploads; it is a Google service on their side, not in our APK): read it for crashes and a11y warnings and fix what is real.

### R5. Closed test (14 days, ≥ 12 testers)
- [ ] Recruit **at least 20** to leave margin (people drop out): friends/family, the founder's network, r/androidapps-style communities, Android a11y groups (also supplies the TalkBack tester). Founder task; Claude drafts the invitation text in en/es.
- [ ] Testers join via a Google Group or e-mail list, opt in with the Play link, and must stay opted in 14 days. Track opt-in count weekly.
- [ ] Feedback channel without infrastructure: GitHub Issues template ("Bug report", with device, Android version, steps); the app has no crash SDK, so ask testers to send logcat or use Play vitals/Android vitals crash and ANR clusters.
- [ ] **Crash-free ≥ 99.8%** is measured from Android vitals in Play Console (users, 7-day). With 12–30 testers it is statistically thin: treat any crash as a blocker and repeat on the staged production rollout (20% first).
- [ ] Release candidates go to the same closed track (`rc1`, `rc2`…); the 14 days count from continuous opt-in, not from the build.

### R6. Accessibility audit (the open item from Tier A)
- [ ] Recruit one TalkBack user among the testers; send a checklist (`docs/a11y-walkthrough.md`): Hub, each game start→win/loss, hint, undo, menu sheet, results sheet, Settings, Stats, Backup, large text, high contrast.
- [ ] Items the emulator pass could not verify (from the roadmap): spoken text and gestures with real TalkBack, double-tap and custom-action menu, Mines loss sheet, Merge game-over sheet, Sudoku notes and hint steps, announcements of Merge moves that merge nothing, traversal order of top bar / content / bottom bar.
- [ ] Fix findings; re-run `A11yTreeAudit` and the 48 dp check.
- [ ] Only after it passes: add the accessibility sentence to the store listings and tick the definition of done for the four games.
- Fallback if no TalkBack tester is found by closed-test week 2: ship without the claim and keep the item open for v1.0.x. It is not a technical blocker, only a claim blocker.

### R7. Quality gates before the production rollout
- [ ] Full suite green: `testDirectDebugUnitTest`, `:core:*`, engine `check` (detekt + ktlint), `verifyRoborazziDebug`, frozen-generator guard.
- [ ] `:core:data:connectedDebugAndroidTest` (Room DAO tests are instrumented, not in CI): run once on the emulator and record.
- [ ] Backup/restore tried on a device (recorded as "not yet tried"): save → uninstall → install → restore on the Xiaomi.
- [ ] Upgrade path: install the previous rc, play, install the new one over it, confirm saves and stats survive (save migration fixtures already exist; this tests the real device).
- [ ] Process-kill survival per game on the release build (`adb shell am kill`).
- [ ] Low-end check: emulator with throttled CPU for cold start and Sudoku Hard generation (the 2 s budget is still unverified); read tester reports for real low-end phones.
- [ ] Locale parity: build fails on a missing string (already a rule); manually scan fr/it/pt-BR in the screenshots for overflow at 200% text.
- [ ] Manifest review: no `INTERNET`, no unneeded permissions, `allowBackup` decision (Backup is our own feature; set `allowBackup=false` or document the Auto Backup rules), `dataExtractionRules`.
- [ ] Naming and licence sweep: no Minesweeper/2048/Picross/Mastermind/Lights Out anywhere (strings, store text, screenshots, docs); `THIRD_PARTY_LICENSES` match the dependency list shown in About; Inter licence (OFL) included.
- [ ] Remaining v1.0 polish items from `docs/ui-ux-plan.md` that the founder wants before release (the list is short: decide, do not leave open).

### R8. Launch
- [ ] Production track, staged rollout 20% → 50% → 100% over ~1 week, watching Android vitals.
- [ ] GitHub Release v1.0.0: signed APK, SHA-256, changelog; README install section with the F-Droid and Play badges.
- [ ] `docs/release.md` runbook: cut, tag, backport, hotfix (a crash fix is a `1.0.x` from `release/1.0`).
- [ ] After launch: triage window (first 2 weeks), then start v1.1 (Pixel Logic + Binary).

## Founder-only tasks (cannot be done by Claude)
1. Create and back up the signing keys; keep them out of git.
2. Play Console account, app creation, declarations, uploads, tester list, production release.
3. Recruit ≥ 20 testers, including at least one TalkBack user.
4. GitLab account for the F-Droid MR (Claude prepares the recipe).
5. Decide: target audience (13+ vs all ages), whether to claim accessibility at launch, and the date to cut `release/1.0`.

## Proposed order (first PR-sized steps for Claude)
1. `docs/release.md` runbook skeleton + version scheme + signing config reading env (no secrets).
2. `cut-release.yml` + `backport.yml` adapted from MoneyRecord; tagging dry run to a draft release.
3. Reproducible-build CI job; fix differences.
4. Manifest and backup rules review; licence/naming sweep; `THIRD_PARTY` check.
5. Play paste-ready sheets (listing ×5, data safety, content rating answers) in `docs/release.md`.
6. F-Droid recipe draft.
7. a11y checklist for the TalkBack tester; tester invitation text (en/es).
8. rc1 tagged → founder uploads to the closed test.

## Exit criteria (from `docs/roadmap.md`)
Reproducible build; 14-day closed test with ≥ 12 testers; crash-free ≥ 99.8% (Android vitals); F-Droid MR submitted (merged is a bonus, not a gate); store listings ×5 live; privacy policy live.

## Risks
| Risk | Mitigation |
|---|---|
| Not enough testers to start the 14-day clock | Recruit now, in parallel with R1; invite 20+ |
| Reproducible build differs between machines | R2 early; commit the baseline profile |
| F-Droid review is slow | Open the MR at `v0.9.x`; v1.0 does not wait for it |
| No real TalkBack pass | Ship without the accessibility claim; keep the item open |
| Lost signing key | Play App Signing for Play; documented backup for the direct key |
| A crash found late in the staged rollout | Staged 20% start; `release/1.0` hotfix path ready |
| Sudoku Hard slow on low-end phones (unverified) | Throttled emulator check; tester reports; the loading state already exists |
