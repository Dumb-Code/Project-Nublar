# M1 build: handoff of 2026-11-30

Suggested session title: "M1 build: finish the fix wave, then F1.10 Task 7 review and F1.1 Task 12 fix"

The lead paused the build on 2026-11-30. This file says where every piece stands and what the next session does first. Nothing is pushed. Do not push unless the lead asks.

## Where the work is

| Place | Branch | Tip when paused | Holds |
| --- | --- | --- | --- |
| Main checkout | `m1/fossil-to-egg` | `3c5c0fd` | M0.B00 (merged, PR 72), the lead's decisions D435 to D482, the M0 gate client GameTests, the 12 follow-up fixes |
| `.claude/worktrees/f1.10` | `f1.10/shared-machine-framework` | `4022522` | F1.10 Tasks 1 to 6 (Opus builds) |
| `.claude/worktrees/f1.1` | `f1.1/fossils-and-amber` | `d3838ad` | F1.1 Tasks 1 to 13 (Codex builds) |

Both worktrees were cut from `m1/fossil-to-egg` at `fe986d7`. They do not hold the follow-up fixes that landed after that (Tasks 9 to 12 of the fix plan). Everything lands on `m1/fossil-to-egg`; M1 gets one pull request at the end. A package is merged into `m1/fossil-to-egg` locally when its reviews pass. Never delete a branch or a worktree unless the lead names it.

## The three ledgers (read these first)

Each build has a ledger with every commit, review result, ruling and deferred line. They are git-ignored scratch, so do not run `git clean -fdx`.

- Fixes: `.superpowers/sdd/2026-11-30-m0.b00-follow-up-fixes/progress.md`
- F1.10: `.claude/worktrees/f1.10/.superpowers/sdd/2026-11-30-f1.10-shared-machine-framework/progress.md`, with `carry-notes.md` beside it (notes from reviews that later tasks must get in their dispatch)
- F1.1: `.claude/worktrees/f1.1/.superpowers/sdd/2026-11-30-f1.1-fossils-and-amber/progress.md`

Each folder also has `builder-rules.md`, `reviewer-rules.md`, `task-N-brief.md` and `task-N-report.md`. The lead's later answers per task are in `docs/superpowers/handoffs/2026-11-30-m1-decisions-task-changes.md`.

## State when paused

### M0.B00 follow-up fixes (plan `docs/superpowers/plans/2026-11-30-m0.b00-follow-up-fixes.md`)

All 12 tasks are built, reviewed and committed. The plan file has Tasks 9 to 12, the rulings and a "For the lead" list. Final reviews are done:

- Codex review (`final-codex-review.log` in the fix folder): one P1 and four P2.
- Fable whole-branch review: no code finding; it traced eleven animal cases end to end. It did not see Codex's P1.

**The one fix wave is not started.** It waits for the verify agent, which was still running Gradle and servers in the main checkout at the pause. Its list (also in the ledger under "FINAL REVIEW"):

1. C1 (P1): after a same-day reload a thirsty dinosaur can ignore water until dawn. Saving `day_count` removed the extra dawn tick that used to set the `IS_THIRSTY` memory again; that memory has no codec. The builder checks this against the code first (the two reviewers disagree), then keeps the pending thirsty state (and hungry, if the same holds) across a load without charging a tick, with a test.
2. C3 (P2): on NeoForge a species override whose conditions block fails to decode is treated as "skipped by conditions". Tell a false condition from a decode error; a decode error is a broken file.
3. C4 (P2): GameTests that call `setTime` can run with `/test run` in a player's world and age every dinosaur there. Guard them (GameTest server only) before the first `setTime`.
4. C5 (P2): `ClientGameTestSelection` passes a run when `NUBLAR_TESTS` holds a misspelled name. Fail on an unknown name.
5. F1 to F6: comments and docs (list in the ledger).

Not in the wave: C2 (`/data merge` on a live dinosaur). The lead put it in BH.1 (D466).

After the wave: one scoped re-review, then a short re-verify. Then the agent playtest for the fixes (the run-package skill: Codex writes the client GameTests because Opus built; `RelogKeepsDeadAndDayClientGameTest` is named by Tasks 3 and 8 and does not exist yet), and the checks V-A, V-B and V-F on a headless server. Read `verify.md` in the fix folder for what the verify agent finished.

### F1.10 shared machine framework (plan `docs/superpowers/plans/2026-11-30-f1.10-shared-machine-framework.md`)

- Complete (built, reviewed, findings fixed): Tasks 1, 2, 3, 4, 5, 6.
- In flight at the pause: the Task 7 builder (tasks, work loop, power draw, lookup cache). The worktree has its uncommitted edits. If it finished, its report is `task-7-report.md` and its commit is on the branch; review it next. If the worktree is dirty with no report, ask the lead before discarding anything.
- Next: Tasks 8 to 20 in order. Give each builder the lines for its task from `carry-notes.md`.
- Queued for the package's final fix wave: the lines marked "final wave candidate" in the ledger.

### F1.1 fossils and amber (plan `docs/superpowers/plans/2026-11-30-f1.1-fossils-and-amber.md`)

- Complete: Tasks 1, 2 (code), 3, 4, 5, 6, 7, 8, 9, 10, 11.
- Task 12 (world generation), commit `019c8c8`: reviewed, one Important finding. Fix round 1 was running on Codex at the pause: a vein places exactly `size` blocks (ruling in the ledger). If the worktree holds uncommitted changes and `task-12-fix-1-codex.log` ends with a DONE status, commit them as the orchestrator and run the scoped re-review. If the log shows no status, the run was cut: read the diff before deciding.
- Task 13 (pouch), commit `d3838ad`: in review at the pause. No result recorded yet.
- Next: Task 14 (bundle-style insert and right-click take-out), 15 (auto pickup, use on the Processor), 16 (pouch item sprite, agent-made), 17 (amber ore layer, cut A), 18 (recipe, docs, report).
- The F1.1 plan text of Task 12 still names the digsite form; bring it in line with D469.

## How the two lanes run

- Flow: `.agents/skills/run-package/SKILL.md` with superpowers:subagent-driven-development. Name the model and the effort on every dispatch: Opus xhigh builds lane 1 and reviews everything; Sonnet high only runs suites; Fable high writes plans and does whole-branch reviews.
- Lane 2 (F1.1): `bash <f1.1 ledger folder>/codex-task.sh <N> "<title>" "<extra context>"` runs one task; `codex-fix.sh <N> <round> "<findings>"` runs a fix round. Run them as background commands.
- Codex cannot commit in a worktree (its sandbox cannot write the git metadata). It leaves the changes uncommitted; the orchestrator commits with `git add common neoforge fabric docs` and a message that names Codex as the builder.
- The untracked folder `build-concept-m1-decisions/` in the F1.1 worktree is reference art. Never commit it.
- The graph (`graphify-out/`) is not in git. Both worktrees have a copy; do not run `graphify update` there.
- Shared files between the two packages (registries, `GameTestInit`, `ModGameTestProvider`, language and model providers, `NublarConfig`): each package adds its lines in one block next to its own existing lines and never changes another line. F1.1's fossil tests sit before the machine tests. Expect merge conflicts in `GameTestInit`, `ModGameTestProvider` and the imports of `ModLangProvider`: keep all blocks.
- In the main checkout several agents share one git index: commit with `git commit --only -m "..." -- <paths>`.
- A reviewer that reads a worktree while a builder edits it reads files with `git show <commit>:<path>`.
- Known flake: `herdpassescorridor` (required) fails about 1 run in 10, cause unknown, goes to F2.5. Re-run once and record both. Optional herd GameTests fail on every run.

## For the lead (open when paused)

- Poor fossil look: the code-made "broken in two" look is in F1.1 (`63bda5f`). The lead rejected the later per-bone variants and wants no more Poor texture proposals. The lead's last words on it suggest the existing art may already hold the Poor textures he means; this was not resolved. Do not change Poor textures and do not reopen the topic unasked. If the lead raises it, ask which files he means before anything else.
- Fossil names use the species' full name ("Tyrannosaurus Rex Skull Fossil"); the lead was told and did not answer.
- Fossil yield keys are read from each player's own config file on a server; by D439 they belong in the server file. Planned for F1.1's final fix wave unless the lead objects.
- Ore density with the start values: about 1.7 fossil blocks per chunk in a desert (old game: about 13); one amber vein per 20 chunks. Tuned in the M1 playtest.
- Framework machines break in one hit and are invisible until F1.10 Task 12; a spectator cannot open a machine.
- The lead's checks in game are listed in the fix plan's "For the lead" section and in each package plan.

## Rules the lead set or enforced on 2026-11-30

- Fixes first, then both packages; later: start both packages at once ("hurry up").
- All M1 work on `m1/fossil-to-egg`; old local branches deleted on the lead's order.
- Old worlds lose pre-M1 fossil ore and amber ore (D482); ids can change (backlog line 55).
- Short messages, results only. No picture rounds for a look that is already approved. Ask one plain question at a time and only when it is the lead's to decide.
