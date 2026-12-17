Suggested session titles:
- Lane 1: "F1.4d: plan the 0.0.33 playtest fixes"
- Lane 2: "F1.9: plan eggs and hatching"

# Next M1 packages, 2026-12-16

One session runs one package. To start, open a new session in the main checkout and say "run package F1.4d" or "run package F1.9". The session follows `.agents/skills/run-package/SKILL.md`.

## State

- `m1/fossil-to-egg` holds all finished work: F1.1 to F1.5, F1.10, F1.11, F1.4b and F1.4c. No local branch has a commit that it lacks. Nothing is pushed.
- Cut every new package branch and worktree from `m1/fossil-to-egg`. The worktrees `f1.2` to `f1.5` are old. Do not build in them.
- None of the packages below has a task plan. The plan is the first step, and the lead gives the go before code.

## Order

| Package | Lane | Waits for | Notes |
| --- | --- | --- | --- |
| F1.4d 0.0.33 playtest fixes | 1 | nothing | Suggested first: it merges and renames genes that F1.5b reads, and it gives testers the ready-drive command |
| F1.9 Eggs and hatching | 2 | nothing | Runs beside lane 1 (D876) |
| F1.5b Gene balance, rest of gene editing | 1 | nothing | Suggested after F1.4d. F2.1 waits for it (D875) |
| F1.6 Sequencer: synthesis | 1 | nothing | May run beside F1.5b: F1.5b changes the Edit tab, F1.6 the Synthesis tab |
| F1.11b Large Generator | 2 | F1.9 (order only, D876) | |
| F1.7, F1.8, then F1.12 | 2, 1, 1 | their own "Depends on" lines | |

- F1.4d, F1.5b and F1.6 all change `SequencerScreen` and the first two change `Genes`. Only one package at a time edits those two files.
- The lane of F1.4d and F1.5b and their order are a suggestion, not a decision of the lead.

## Where the details are

- Package text: `docs/plan/engineering-backlog.md`, the section of the package. Decisions of F1.4d: D887 to D891.
- The lead's own words on the 0.0.33 playtest and the second tester's report: `docs/superpowers/handoffs/2026-12-13-f1.5-lead-feedback-held.md`.
- Tyrannosaurus clips and their uses: `docs/plan/art-list.md`, the Tyrannosaurus section.

## Known at the start

- Build of 2026-12-16 at `c8724caf`: 2177 of 2177 unit tests and all 533 required GameTests pass. Only documents and agent tools changed after it.
- Five optional herd GameTests fail: `herdtravelsalongtrail`, `smallleadermoveskeepgraze`, `grazingherdholdshardminimum`, `herdskirtswater`, `memberneverenterslowgap`. They already failed on 2026-12-04, and belong to the herd work of M2.
- The client GameTests did not run after the new Tyrannosaurus clips came in. A golden picture that shows a Tyrannosaurus can differ because of the new clips.
- Three client GameTests fail against old golden pictures since F1.4c: `DnaLabelClientGameTest`, `ConduitFarTabClientGameTest` and `ProcessorCreativeClientGameTest`. Renew the pictures in the agent playtest of F1.4d.
- Nobody has watched the new Tyrannosaurus and Ember clips in game. The lead checks them in the next playtest.
- The sex choice that turned sure with no free edit slot (F1.4d) has no known cause. Find the steps first.
- The version is 0.0.33. Raise it before the next jars for testers.
- Codex briefs hold only three blocks (ask, deliverables, files), and the launcher refuses any other line.
