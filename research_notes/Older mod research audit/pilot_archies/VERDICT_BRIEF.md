# Pilot brief: verdicts for the Archie's Dinosaurs ledger

Read this whole file before you start.

## The job

Give every row of your ledgers one verdict against Nublar's current plan, and map it to where it would land. You do not write designs or code. You do not edit `docs/plan/` or any ledger.

## Inputs

- Your ledgers: `research_notes/Older mod research audit/pilot_archies/ledger/<GROUP>.md`. Each row describes one mechanic of Archie's Dinosaurs 1.0.9 (All Rights Reserved: Nublar writes its own code for anything it takes).
- The plan (the newest, on `m1/fossil-to-egg`, up to D930):
  - `docs/project-plan.md`: milestones and packages (the board's columns follow these).
  - `docs/plan/engineering-backlog.md` (10,666 lines): milestone sections (M0 line 279, M1 701, M2 3697, M3 7033, M4 7926, Beta hardening 8450, Release 1 8657, Recipes and progression gates 9120, Art 9349) and the decisions register (line 9358 on). The register's Status column is the only source of what is open.
  - `docs/plan/feature-specs.md`: the current rule for each feature.
  - `docs/plan/art-list.md`: art rows by species and kind (Models, Skins, Animations, Sounds, Sprites).
  - `tools/plan-tracker/status.json`: package status (feeds the Plan Tasks dashboard).
  - `docs/codebase-analysis.md` section 12: earlier research verdicts, including the old Archie's research.
- Search the plan with grep for each mechanic's key words (and synonyms). Before reading Nublar's own code for any reason, run `graphify query "<question>"` first (graphify-out/graph.json exists). Never judge a row "not in plan" without searching.

## Verdicts (exactly one per row)

- **in plan:** the plan already has it. Give the D-number or the backlog line.
- **improves plan:** it makes a rule the plan already has better (a number, an edge case, a performance trick, a test). No lead decision needed. Say which backlog line or package it improves and how.
- **decision:** it changes or adds something the lead must decide. Say what the choice is in one line.
- **later:** good, but for a later package. Name the package.
- **waits for art:** needs art that does not exist. Name the Art List section it would join.
- **not a fit:** give the reason (wrong game loop, fantasy creature not in a Jurassic Park mod, performance cost, worse than the plan, out of scope, a bug in Archie's). Never drop a row.
- **plumbing:** not a mechanic (registration, boilerplate).

Judge on merit for Nublar: a Jurassic Park park-builder where the player finds fossils, extracts DNA, hatches dinosaurs and builds a park; herds of 50 to 100 animals; NeoForge and Fabric on Minecraft 26.2. Archie's creatures are fantasy (sculk, coral, obsidian, chorus); the mechanic behind a fantasy creature can still fit a real dinosaur (a grab-and-drag attack, a rider lean, a nest alarm). A bug in Archie's code is "not a fit", but say if it warns of a trap Nublar's plan should avoid ("improves plan" then).

## Output

Write `research_notes/Older mod research audit/pilot_archies/verdicts/<GROUP>.md`, one table per group:

```
| ID | Verdict | Plan link | Lands in | Why |
|---|---|---|---|---|
| A-001 | in plan | D312; backlog 4120 | F2.0 (M2) | ... |
```

- Plan link: D-number(s), backlog line number(s) or spec section; "none found" with the search words you tried.
- Lands in: the package ID (as in `docs/project-plan.md`, e.g. F2.3) and its milestone, which fixes the board column and the Plan Tasks row; for art, the Art List section (e.g. "Art List: Velociraptor > Animations"); "—" for not a fit and plumbing.
- Why: one short sentence.
- Rows of the same kind with the same verdict and reason (for example 120 sound events, all "not a fit: fantasy creature sounds") may share one line: list the ID range.

After the table, add a summary: count per verdict, and a list of every "decision" and "improves plan" row with its one-line point, best first.

Write in parts as you go, so a stop loses little. Reply with the counts per verdict per group and the top ten finds.
