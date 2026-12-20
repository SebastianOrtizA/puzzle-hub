# Trademark search worksheet: Hatchmark

A screen is not clearance. This worksheet is for a human with a browser: the official registers block scripts, and
`docs/naming-and-trademark.md` records that the first-pass web screen found nothing but could not read the registers.
Fill in the tables below, commit the result, and decide with the rule at the end. Nothing here is legal advice; if a
search shows a live, similar mark, stop and talk to a trademark attorney before spending more.

## 1. What to search

**Terms** (run each one in each register): `hatchmark`, `hatch mark`, `hatch-mark`, `hachmark`, `hatchmarc`, `hatchmarq`.
Registers differ on spelling rules, so try the one-word and two-word forms. Also search the stem `hatch*` combined with
`mark*` if the register supports wildcards.

**Classes** (Nice classification): 9 (downloadable software and apps), 28 (games and playthings), 41 (entertainment,
online games), 42 (software as a service, software development). Class 9 and 41 matter most for an app.

**What counts as a conflict:** a live (registered or pending) mark that is identical or confusingly similar in sound,
look or meaning, for goods or services in or close to those classes. A dead, expired or cancelled mark is a note, not a
blocker. The same name in an unrelated class (clothing, food) is a note.

## 2. Where to search

| Register | Covers | Link | Notes |
|---|---|---|---|
| USPTO Trademark Search | United States | https://tmsearch.uspto.gov | "Basic word mark search". Tick live and dead, then filter. |
| EUIPO eSearch plus | European Union (all of the EU in one mark) | https://euipo.europa.eu/eSearch/ | Covers EU trade marks, not national ones. |
| TMview | EUIPO plus most national offices (ES, FR, IT, PT and more), US, WIPO | https://www.tmdn.org/tmview/ | Best single place for national EU marks. Filter offices: ES, FR, IT, PT, EM, US, WO. |
| WIPO Global Brand Database | International (Madrid) marks and many national ones | https://branddb.wipo.int/ | Use the "Brand" field, then add the class filter. |
| INPI Brazil | Brazil | https://busca.inpi.gov.br/pePI/ | Portuguese interface. "Marca" search, "Radical" (stem) or exact. Brazil is not in TMview. |

Also check, as a sanity pass (not legal sources): Google Play search for `Hatchmark`, F-Droid search, GitHub search for the
repository name and the owner handle, and a plain web search for `"Hatchmark" app`.

## 3. Results to record

Copy one row per relevant hit. Date each search (registers change daily).

| Date | Register | Term | Mark as shown | Status (live / pending / dead) | Owner | Classes | Goods or services | Verdict (blocker / note / ignore) |
|---|---|---|---|---|---|---|---|---|
| | | | | | | | | |

Searches done with no hits still count: write the register, the date and "no hit" so the next person knows.

| Register | Terms searched | Date | Result |
|---|---|---|---|
| USPTO | | | |
| EUIPO | | | |
| TMview (ES, FR, IT, PT) | | | |
| WIPO | | | |
| INPI Brazil | | | |

## 4. Decision rule

1. Any live identical or similar mark in class 9, 28, 41 or 42, in a market where we publish: stop and take it to an
   attorney, or move to the next name. Do not rename the repository or the package id yet.
2. Only dead marks, or live marks in unrelated classes: write the notes, then decide whether to file our own
   application (an attorney is advisable; fees are national and approximate: roughly low hundreds of dollars or euros per
   class per region, more with an attorney) or to rely on common-law use for a free app.
3. Nothing found anywhere: proceed to the rename plan in `docs/naming-and-trademark.md`, section "Plan", keeping in mind
   that an empty search is not clearance and a later owner can still object.

Whichever way it goes, native speakers should check what the name suggests in Spanish, Portuguese, French and Italian
(the silent "H" is the known risk), and `TRADEMARKS.md` should state that forks must rename.
