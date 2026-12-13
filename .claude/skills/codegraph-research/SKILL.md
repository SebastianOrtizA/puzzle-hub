---
name: codegraph-research
description: Research and locate code in this repo with CodeGraph (symbol graph, call paths, blast radius) before using grep or Read. Use when asked where something is defined, how a feature works, what calls or depends on a symbol, what a change would affect, or to explore engine/board/UI code.
---

# CodeGraph research

The repo is indexed in `.codegraph/` (local only, git-ignored). Use it first for any "where / how / what depends on" question. It returns verbatim, line-numbered source plus call paths and a blast-radius summary in one call.

## How to query

1. **MCP tool (preferred):** `codegraph_explore` with `projectPath: "D:\\Projects\\Puzzles"`. If it is deferred, load it with `ToolSearch("select:mcp__codegraph__codegraph_explore")`.
2. **Shell fallback (PowerShell only, not Git Bash):** `codegraph explore "<symbols or question>"`.

Write the query as symbol or file names plus a short intent, e.g. `History undo snapshots`, `GameEngine reduce SaveCodec migrate`, `SlideBoard adjacentToBlank`.

## Workflow

1. Start with one `codegraph_explore` call naming the symbols/files involved.
2. Source shown in the result counts as already read: do not `Read` those files again. Edit directly from it.
3. The "Not shown above" list names more symbols; run a second explore with those names to expand.
4. Before changing a public symbol, check the **Blast radius** section: callers and tests listed there must be updated or re-run.
5. Fall back to Grep/Glob only for non-code text (docs, Gradle files, resources, `tokens.json`) or when the index returns nothing relevant.

## Notes

- The index covers code symbols only. Docs in `docs/` and `CLAUDE.md` are read normally.
- After large edits or branch switches the MCP server re-syncs on its own. If results look stale, run `codegraph sync` (PowerShell), or `codegraph init -y` to rebuild.
- If `.codegraph/` is missing on a fresh clone, tell the user: indexing is their call (`codegraph init -y` from PowerShell).
- Module map for orientation: `:core:engine` (KMP, `commonMain` pure logic: GameEngine, History, SaveCodec, random), `app/.../spike/` (throwaway spike UI), `buildSrc` (token generator), `benchmark`.
