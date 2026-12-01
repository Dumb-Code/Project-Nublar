# M1 build: session summary and handoff of 2026-11-30

Suggested session title: "M1 build: fix wave for the follow-up fixes, then F1.10 Task 7 review and F1.1 Task 12 re-review"

The lead paused the build on 2026-11-30 and asked for this file. It has two jobs: it is the record of the whole session, and it tells the next session what to do first. Nothing is pushed. Do not push unless the lead asks.

Contents:

1. Goal
2. What happened, in order
3. Where the work is (branches, worktrees, commits)
4. State of each piece when paused
5. What the next session does first
6. How the build runs (runbook)
7. Methods that were tried, and what came of them
8. The lead's decisions of the day
9. Rulings the orchestrator made
10. Open items for the lead
11. Rules the lead set or enforced today
12. Files and folders

---

## 1. Goal

The lead asked: "Plan M1, use the multi agent flow as implemented and designed, but first go through the open items" of `docs/superpowers/handoffs/2026-11-30-m0.b00-decisions-for-the-lead.md`.

M1 is the milestone "Fossil to egg": a survival player finds fossils and amber, extracts and edits DNA, prints and incubates an egg, and hatches a baby. It has 12 work packages. The first two run side by side: F1.10 (shared machine framework) and F1.1 (fossils and amber).

The multi agent flow is `.agents/skills/run-package/SKILL.md`. In short: Fable writes each task plan and stops for the lead's go. Lane 1 packages are built by Opus subagents, lane 2 packages by Codex (`codex exec`). A fresh Opus reviews every task. Sonnet only runs suites. At the end come a Codex review and a Fable review of the whole branch, one fix pass, and an agent playtest with Fabric client GameTests before the lead plays.

The session went further than planning: the lead approved the plans and told the build to start.

## 2. What happened, in order

1. **The 18 open M0.B00 decisions.** Asked with dialogs, four at a time. The lead took the recommended option on the eight game-facing ones and approved the defaults for the ten technical ones. Three fixes came out of it (broken species file, Processor run time key, saved day counter) plus four smaller ones.
2. **Pull request 72 (M0.B00) was merged** by the lead during the session (`08bef11`). The fixes could no longer go "onto PR 72".
3. **One branch for M1.** The lead said to put everything on a new M1 branch. `m1/fossil-to-egg` was cut from the merged M0.B00.
4. **Branch clean-up on the lead's order.** The M0 gate client GameTests were merged into the M1 branch. Local branches `docs/m0.b00-decisions-answered`, `m0.gate/agent-playtest`, `herd-leader-sample` (with its worktree of uncommitted June drafts) and `kash's-slop` were deleted, each after a check that nothing unique was lost. Nothing was deleted on GitHub.
5. **Three task plans**, each by a Fable planner: the follow-up fixes, F1.10 and F1.1.
6. **The plans' open questions.** About 30, asked in batches. The first batch about looks was asked without pictures, and the lead was angry. From then on an Opus agent built mock-ups from the mod's real art before any look question.
7. **A separate session for decisions.** The lead asked for a sub session to go through the remaining open decisions. It recorded D465 to D482, moved the Decisions register to its own tab of the shared doc, and synced the shared pages.
8. **The lead's go**: "fixes first, then both". The fixes were built task by task.
9. **"Hurry up."** With all fix code committed and only a review and a test-only task left, the lead said the work was too slow. F1.10 and F1.1 were started at once in two worktrees.
10. **The fixes grew from 8 to 12 tasks**, because reviews and one debugging task found real bugs next to the planned fixes.
11. **The Poor fossil look went wrong.** See section 7.
12. **Final reviews of the fixes** by Codex and Fable. Codex found one regression that Fable and the per-task reviews had missed.
13. **Pause.** The lead asked to pause and to write this file.

## 3. Where the work is

| Place | Branch | Tip | Holds |
| --- | --- | --- | --- |
| Main checkout `C:\Users\kgumm\Documents\Minecraft Modding\Project-Nublar` | `m1/fossil-to-egg` | the commit of this file | M0.B00 (merged), decisions D435 to D482 in the plan docs, the M0 gate client GameTests, the 12 follow-up fixes, the three task plans |
| `.claude/worktrees/f1.10` | `f1.10/shared-machine-framework` | `7403a86` | F1.10 Tasks 1 to 6, and Task 7 built but not reviewed |
| `.claude/worktrees/f1.1` | `f1.1/fossils-and-amber` | `d090362` | F1.1 Tasks 1 to 13 |

- Base of everything: `integration/1.20.1` at `08bef11` (the merge of PR 72). `m1/fossil-to-egg` is about 52 commits ahead of it, all local.
- Both worktrees were cut from `m1/fossil-to-egg` at `fe986d7`. They do not hold what landed on the M1 branch after that: fix Tasks 9 to 12 (`5364a68` and later) and the later docs commits.
- Everything lands on `m1/fossil-to-egg`. A package is merged into it locally when its reviews pass. M1 gets one pull request at the end. No package gets its own.
- Never delete a branch or a worktree unless the lead names it. Before a delete, show what is unique in it.
- An old GitHub Desktop stash on `1.20.1-ai` exists. It was left alone.

### Code commits on `m1/fossil-to-egg` (oldest first)

M0 gate tests, merged in: `8a28bbb`, `0d0689a`, `1e2f081`, `f5d44f2`, `7d97bf8`.

Follow-up fixes:

| Task | Commits | What |
| --- | --- | --- |
| 1 | `bf1c1d3`, `c77cd16` | A broken species file takes the mod's built-in file. A file skipped by its load conditions is not broken |
| 4 | `d353580` | Datagen writes the `plant_matter` tag in a stable order |
| 3 | `0402779` | A dinosaur saves its day count. A starved animal gets health 0 and stays dead |
| 2 | `b162fd7` | `processor.base_run_time_ticks` is in the server config, which clients get |
| 8 | `ada1e97`, `8d9fcbb` | The day's hunger and thirst times and the days-without counts are saved, also for an animal saved before its first tick |
| 6 | `808e770` | GameTests that replace the species records run only on the GameTest server |
| 7 | `cbd0fdf` | The corridor herd test waits 2,500 ticks (limit 4,000) |
| 9 | `5364a68`, `062dd80`, `6c34a52` | Herd tests remove leftover dinosaurs beside their arena, only on the GameTest server. One test sets its own clock |
| 10 | `fdb1038` | A species file with load conditions that are met loads with its own values |
| 11 | `9aebd98`, `144bef1` | An animal dies once. An animal that appears late in the day does not get the day's earlier need ticks |
| 12 | `e98a9e9`, `3ef0c7c` | Several due need times give one tick each. Day and night use the long world clock |
| 5 | `8e0e47a`, `d9ace1d` | `docs/codebase-analysis.md` follows the M0.B00 code |

### Commits on `f1.10/shared-machine-framework`

| Task | Commits | What |
| --- | --- | --- |
| 1 | `aa78435` | Machine layout and definition records |
| 2 | `19f18c8`, `ffb99d2` | Issue order (D414), per-mille progress, run cost, run clock |
| 3 | `8b26464` | Assembly rule, machine shapes, fix of the old shared shape map |
| 4 | `61cfbe0`, `c5f160c` | Master and part blocks, part-by-part assembly, the test machine |
| 5 | `8f6ba84` | Machine menu from the layout record, valid only near a standing machine |
| 6 | `4022522` | Items, energy and fluid enter a machine through any block |
| 7 | `7403a86` | Work loop, power draw, lookup cache (not reviewed) |

### Commits on `f1.1/fossils-and-amber`

| Task | Commits | What |
| --- | --- | --- |
| 1 | `73eab42` | Fossil pieces per species, a pelvis for every species, the fossil art files |
| 3 | `37994e9` | Fossil config keys |
| 4 | `355c670`, `899a195` | Biome groups from biome tags, a tag for biomes with no fossils |
| 5 | `8a5129d` | Fossil sets per species, the fossil table built at reload |
| 2 | `63bda5f` | The Poor fossil look, made by datagen from the Common art |
| 6 | `25ad0df` | The rolls: rarity, piece, quality, amber species |
| 7 | `03dd5f8`, `0f754a6` | Amber ore on three host stones, the amber item, the amber drop |
| 8 | `d81b1a7`, `1f52d9b` | A fossil ore block for every bone of every species |
| 9 | `8bd18a5` | A DNA sample records its source and state. Test tubes show DNA labels |
| 10 | `b427b6a`, `ea47684` | The fossil item, fossil drops with Fortune, the creative tab |
| 11 | `0ae34e7`, `a5b6684` | Ore shows through its host stone at four strengths. The host stone is never rotated |
| 12 | `019c8c8`, `d090362` | World generation in three forms. A vein places exactly its size in blocks |
| 13 | `d3838ad` | The fossil pouch item, its 27 slots, its leather strap-banner screen |

## 4. State of each piece when paused

### M0.B00 follow-up fixes

Plan: `docs/superpowers/plans/2026-11-30-m0.b00-follow-up-fixes.md` (it has all 12 tasks, the rulings and a "For the lead" list).

- All 12 tasks are built, reviewed and committed. Last counts: 623 unit tests, 40 required GameTests per loader.
- Final reviews are done. Codex: one P1, four P2 (`final-codex-review.log` in the fix ledger folder). Fable: no code finding.
- **Not done: the one fix wave.** Its list is in section 5.
- **The verify run finished after the pause** on `3ef0c7c`; the result is `verify.md` in the fix ledger folder. Clean build exit 0. 623 unit tests pass. 40 required GameTests pass on Fabric and on NeoForge; `herdpassescorridor` passed. A dedicated server starts on each loader, reaches "Done" and logs "Loaded 6 species records from 6 species files", with no mod error and no client class (each was stopped by a timeout, because Gradle does not forward the `stop` command). The client GameTests ran on the hidden desktop: 4 classes, 15 screenshots in `build/playtest/M0.B00-fixes/round-1/`, not judged yet. The log line "hunger_times: 500 need times, more than 100" is expected: it comes from the bad-values case of the Task 8 save test.
- Not done: the scoped re-review after the fix wave, a short re-verify, the agent playtest for the fixes, and the server checks V-A, V-B and V-F.

### F1.10 shared machine framework

Plan: `docs/superpowers/plans/2026-11-30-f1.10-shared-machine-framework.md` (20 tasks).

- Complete: Tasks 1 to 6. Last counts: 673 unit tests, 54 required GameTests per loader.
- **Task 7 (tasks, work loop, power draw, lookup cache) is built and committed (`7403a86`, base `4022522`) but NOT reviewed.** Its builder finished after the pause: 676 unit tests, 58 required GameTests per loader. Its report is `task-7-report.md`. The reviewer must judge two additions (task progress saved under `task_progress`; an energy change only marks the chunk for saving and no longer runs the full `setChanged()`), two game-facing defaults the lead has not set (a run whose input is taken out keeps its progress, as the old Processor does, where a vanilla furnace resets; a machine with only some parts placed still works if a hopper fills it), and the index rule for Task 9 (`tier(int upgradeSlot)` takes an index into `definition().upgrades()`, not a layout index; `onUpgradeChanged` takes the same).
- Next: review Task 7, then Tasks 8 to 20.

### F1.1 fossils and amber

Plan: `docs/superpowers/plans/2026-11-30-f1.1-fossils-and-amber.md` (18 tasks).

- Complete: Tasks 1 to 11 and 13. Last counts: 716 unit tests, 59 required GameTests per loader.
- **Task 12, fix round 1, is committed (`d090362`) but not re-reviewed.** Codex finished it after the pause and the orchestrator committed it so the worktree is clean.
- Next: Tasks 14 to 18.

### Plan pages

Synced through `3c5c0fd` (status) and `9de0d05` (decisions): the board "Project Nublar Development Plan", the dashboards "Project Nublar Plan Tasks" and "Project Nublar Art List", and the tabs of "Project Nublar: Codebase Analysis". They say: M0 fixes 12 of 12 built and reviewed; F1.10 5 of 20; F1.1 10 of 18. The real counts at the pause are F1.10 6 of 20 and F1.1 12 of 18, so the pages are one step behind.

## 5. What the next session does first

**The run-package skill changed after this file was written** (commits `eea6e66` to `791f012`, 2026-11-30). Read `.agents/skills/run-package/SKILL.md` first and follow its sections "Controller session", "Agent types" and "Models and efforts". Where this file and the skill disagree, the skill wins. In short: the controller runs on Opus, one package for each controller session, builders and reviewers are the lean agent types, and Opus effort follows each task's tag (section 6). Also new: Sol builds routine tasks in both lanes, Codex draws decision mock-ups, a Codex fix round that resumes a session names its session id and never `--last`, a sprite reaches a judge through `tools/art-check/sprite_sheet.py`, a passed GUI picture becomes a template, and each decisions list ends with the output of `tools/agent-usage/session_usage.py`.

Read the three ledgers (section 12) next. Then, in this order:

1. **Check what the two in-flight agents left.**
   - Fix folder: `verify.md` holds the finished verify run (section 4). The main checkout is free, so the fix wave can start.
   - F1.10 worktree: Task 7 is committed (`7403a86`). Review it first (section 4).
2. **Run the one fix wave for the follow-up fixes** (one Opus builder, main checkout, nothing else building there):
   - C1 (Codex P1): after a same-day reload a thirsty dinosaur can ignore water until dawn. Saving `day_count` removed the extra dawn tick that used to set the `IS_THIRSTY` memory again; that memory has no codec, and `SetWalkTargetToWaterSource` and `Drink` need it. The builder checks this against the code first, because Fable did not see it. If real: keep the pending thirsty state (and hungry, if the same holds) across a load without charging a tick, with a test of a thirsty animal whose schedule is empty.
   - C3 (P2): on NeoForge a species override whose conditions block fails to decode is treated as "skipped by conditions" and the species gets the generic fallback. A decode error is a broken file.
   - C4 (P2): GameTests that call `setTime` can run with `/test run` in a player's world and age every dinosaur there. Guard them before the first `setTime`.
   - C5 (P2): `ClientGameTestSelection` lets a run pass when `NUBLAR_TESTS` holds a misspelled name. Fail on an unknown name.
   - F1 to F6 (Fable, comments and docs): the list is in the fix ledger under "FINAL REVIEW, Fable".
   - Not in the wave: C2 (`/data merge` on a live dinosaur). The lead put it in BH.1 (D466).
3. One scoped re-review of the fix wave. Then a short re-verify. There is no second fix wave: what is left gets a ruling.
4. **Scoped re-review of F1.1 Task 12's fix** (`d090362`, base `d3838ad`). Findings it must close are in the F1.1 ledger.
5. Continue F1.10 at Task 7 or 8, and F1.1 at Task 14. Give each builder its lines from `carry-notes.md` (F1.10) or from the "Carry into Task N" lines of the F1.1 ledger.
6. Update the plan pages after each task commit (the rule in the root `CLAUDE.md`, "Plans").
7. Later: merge the fixes of the M1 branch into both package branches, or merge the packages into the M1 branch, when a package's reviews pass. Expect conflicts in `GameTestInit`, `ModGameTestProvider` and the imports of `ModLangProvider`. Keep all blocks.

## 6. How the build runs (runbook)

### Models and efforts

Name the model, the effort and the agent type on every dispatch, by the skill's rules. Sonnet: effort high (suites only, never a task). Fable: effort high (plan writers, whole-branch reviews). Codex takes its model and effort from `.codex/config.toml` (`gpt-6.2-astra`, high). Opus effort follows the task's tag. Agent types: `nublar-builder` for every agent that edits the repo, `nublar-reviewer` for every agent that only reads and judges.

The three task plans were written before the tags existed. These tags stand in for them. They were set on 2026-11-30 from the task titles only, so the controller may raise one when a task's brief shows save data, networking, threading or a game class with a changed 26.2 interface. It never lowers one.

| Piece | xhigh | high | medium (built by `codex exec -m gpt-6.2-sol`) |
| --- | --- | --- | --- |
| Follow-up fix wave | C1 | C3, C4, C5 | F1 to F6 |
| F1.10 | 8, 12, 15; the review of Task 7 | 9, 11, 13, 14, 16, 17, 18, 19 | 10, 20 |
| F1.1 (Astra builds xhigh and high) | 14; Task 12 counts as xhigh for its re-review | 15, 16 | 17, 18 |

First review of a task: the task's effort, never below high. Re-review of a fix round: medium, or high for an xhigh task. Docs and plan-page sync: medium.

### Per task (subagent-driven development)

1. Extract the brief: `bash <skill>/scripts/task-brief <plan file> <N>` from the checkout that holds the plan. The skill folder is `C:/Users/kgumm/.claude/plugins/cache/claude-plugins-official/superpowers/7.0.2/skills/subagent-driven-development`.
2. Dispatch the builder with: one line on the task, the path of `builder-rules.md`, the path of the brief, what the brief cannot know (earlier commits, lead decisions, carry notes), and the report path. The builder writes its full report to `task-N-report.md` and answers with a short status.
3. Record the base commit. After the builder commits: `bash <skill>/scripts/review-package <plan file> <base> <head>` writes one diff file.
4. Dispatch a fresh Opus reviewer with `reviewer-rules.md`, the brief, the report and the diff file. Give it named risks, one focused check each. For a diff of generated files, tell it not to read the diff whole.
5. A finding that is Critical or Important goes back to the builder (resume it; for Codex run `codex-fix.sh`). Then one scoped re-review with the skill's `re-review-prompt.md`. Five rounds at most.
6. Write every result, ruling and deferred line into the ledger.

### Lane 2 (Codex) in the F1.1 worktree

- One task: `bash .claude/worktrees/f1.1/.superpowers/sdd/2026-11-30-f1.1-fossils-and-amber/codex-task.sh <N> "<one-line title>" "<extra context sentences>"` as a background command. It sets `TEMP`, `TMP` (to `%USERPROFILE%\.cache\codex-tmp`) and `JAVA_HOME`, runs `codex exec` and prints the status lines of the log `task-N-codex.log`.
- One fix round: `codex-fix.sh <N> <round> "<findings and rulings>"` in the same folder.
- **Codex cannot commit in a worktree**: its sandbox cannot write the git metadata, which is outside the workspace. It leaves the changes uncommitted. The orchestrator commits: `git add common neoforge fabric docs`, then a commit message that names Codex as the builder.
- The untracked folder `build-concept-m1-decisions/` in that worktree is reference art for Codex. Never commit it.

### Suites

- JDK 25: `export JAVA_HOME="$HOME/.gradle/jdks/eclipse_adoptium-25-amd64-windows.2"`. Always `--offline`.
- Unit tests: `./gradlew :common:test --offline`. Quick build: `./gradlew build -x runGameTest --offline`. Full build with the Fabric GameTests: `./gradlew build --offline`. NeoForge GameTests: `./gradlew :neoforge:runGameTestServer --offline`. Datagen: `./gradlew :neoforge:runData --offline`.
- Client GameTests only on the hidden desktop: set `NUBLAR_DIR`, then `python tools/client-gametest/run_on_hidden_desktop.py <folder> <log> <absolute path of tools/client-gametest/run_client_gametest.cmd>`. Never `runClient`, never `:fabric:runClientGameTest` directly.
- Datagen rewrites a file only when its new hash differs from its cache entry or the file is missing. After reverting a generated file, delete `common/src/generated/resources/.cache` first.

### Shared checkout and shared files

- In the main checkout several agents share one git index. Commit with `git commit --only -m "..." -- <paths>`. Never a bare `git commit`, never `git add -A`.
- A reviewer that reads a checkout while a builder edits it reads files with `git show <commit>:<path>`.
- The graph (`graphify-out/`) is not in git. Both worktrees have a copy. Do not run `graphify update` in a worktree. Run it on `m1/fossil-to-egg` after a merge.
- Files that both packages touch (registries, `GameTestInit`, `ModGameTestProvider`, language and model providers, `NublarConfig`, `NublarReloadListeners`): each package adds its lines in one block next to its own existing lines, and never renames, moves or re-terminates a line that is not its own. F1.1's fossil tests sit before the machine tests in `ModGameTestProvider`.

### Known test noise

- `herdpassescorridor` (required) fails about 1 run in 10. Cause unknown, looks like herd movement, goes to F2.5. Re-run once and record both.
- In the two worktrees `deadmemberleavesitsherd` and `twentygallimimusformoneherdoftwenty` can still fail, because the worktrees were cut before fix Task 9.
- Several optional herd GameTests fail on every run on both loaders.

## 7. Methods that were tried, and what came of them

**Asking the lead in dialogs of four questions.** It worked for plain decisions. It failed for looks: questions about a status bar and a tab position came back as "what?" and anger. Fix: an Opus agent builds mock-ups from the mod's real PNG files by code (Pillow, nearest neighbour), marks every new element as a placeholder and every value the plan does not give as a guess, and delivers one HTML file with the pictures embedded as base64. The in-app pane does not load relative image files. The lead often selects two options: if both can be true, take both and say how it was read; if they exclude each other, ask once more.

**Three parallel Fable planners.** Each wrote one plan from the backlog section, the specs, the Art list and the code graph, with open questions at the top. It worked. Each plan was revised by resuming its planner with the lead's answers.

**A separate session for decisions.** The lead asked for it. It took the look questions, the doc disagreements and the playtest findings off the build session, recorded D465 to D482, and wrote the task-level changes to `docs/superpowers/handoffs/2026-11-30-m1-decisions-task-changes.md`. It worked well and is finished.

**Fixes first in one checkout, one builder at a time.** Safe, but slow, and the lead called it too slow. Later tasks ran with a builder and a reviewer side by side, and a docs task beside a code task.

**Two worktrees for the two packages.** Started when the lead said to hurry. Three start-up problems cost about 20 minutes on the Codex side: no graph in the worktree, Codex stopping because callers of a renamed class were not on its file list, and Codex being unable to commit. Each got a standing rule (section 6).

**Per-task review by a fresh Opus with named risks.** This found the most. Examples: a file skipped by load conditions was called broken; a shared helper renamed by Codex would have broken the merge; the cell-turn rule written twice; the fossil ore variants turned the host stone; vein size was not a block count; a part block with a bad saved value would have stopped the game at start-up. Reviewers also checked claims against the 26.2 sources and the loader jars through the minecraft-modding MCP server.

**A debugging task with proof before a fix (fix Task 9).** The lead had decided to raise the time limits of three "flaky" herd tests. Measurement showed only one was a timing problem. The other two were stuck because the test server leaves each test's animals 5 blocks from the next arena, and they join the next test's herd. The task proved each cause by turning the failure on and off, then fixed it. It also found a real game bug: an animal that appears in the evening lost about 73 % of its thirst at once.

**Two vendors for the final review.** Fable traced eleven animal cases through the final need code and found nothing. Codex found a regression that every Opus review and Fable missed (C1 in section 5). Keep both reviews.

**The Poor fossil look. This went wrong.** The plan question said Poor has no art of its own. The lead chose "an agent makes it", then approved "broken in two" (D480), and Codex built it by code from the Common art (`63bda5f`). A reviewer called 7 of 18 bones weak. The orchestrator asked whether to redo them, the lead said yes, and the redone picture drew a straight cut through the pelvis. The lead rejected it, then said that real Poor textures already exist and asked why new ones were being made. The orchestrator's explanations made it worse. State now: the code-made Poor look is in the F1.1 branch; all later variants are dropped; the question which existing textures the lead means was not resolved. Lesson, saved as a memory: an approved look is built and left alone; a reviewer's "weak" verdict goes on the lead's in-game list and is not a new question; after a rejection, say in two lines what is in the mod and stop.

## 8. The lead's decisions of the day

All are in the register of `docs/plan/engineering-backlog.md` and on the shared Decisions register tab.

**M0.B00 (D435 to D443):** new animals start at full health. A broken species file takes the built-in file. Herd capacity after `/reload` is fixed with F2.5. The prey table has three lists (`prey_preferences`, `avoids`, `never_attacks`). The Processor run time key is in the server file. The Processor's water steps are fixed with F1.3. Day count and dead state are saved, and a starved animal gets health 0. Full rename redirects come with a rename. Hunger and thirst times and the days-without counts are saved.

**F1.1 (D444 to D454, D469, D471, D473, D480 to D482):** ore amounts and vein sizes are start values, tuned in the M1 playtest. The T. rex card's bone values apply to all species. Every species has a pelvis, drawn with the T. rex pelvis art as a marked placeholder; hand and foot stay T. rex only. Amber weight is 0.05 for all. Deep dark, sulfur caves, snowy taiga, frozen river and grove have no fossils. Fossils of different biome groups stay in separate stacks. The Poor look is "broken in two", and an artist's Poor file replaces the generated one. The pouch sprite is made by an agent now and by the artist later. The amber ore layer is exactly the amber pixels. The pouch takes items through its screen, by a bundle-style click, and gives one stack back on a right-click. The T. rex tooth is out until it has art. No hoppers. Three fossil forms only; the digsite deposit belongs to F4.1. Species icons belong to F1.3. The pouch screen is the leather strap-banner design with no fullness bar. Old worlds lose their pre-M1 fossil ore and amber ore (ids can change, backlog line 55).

**F1.10 (D455 to D464, D470, D474 to D476):** the green status bar is added and shows stored energy, with a red tick while running. Tabs are a row on top. A far tab is grey, sits 3 px lower and says "Too far". The power symbol is two agent-made icons, on the status panel only. The status panel frame and the hover box frame are agent-made sprites in the Sequencer style. An unfinished machine opens no screen and says "Add the <part> first". The framework plays no shared sounds. Fault smoke is vanilla large smoke. The status key is unbound. Machine dark textures are made by agents.

**Fix plan (D465 to D468):** load-condition keys are fixed now. An animal dies once. Several missed dawns count one day. A later-day load drops the old times.

**Other:** no test runs with other mods and no optimization-mod matrix (D472). The herd closes up on arrival (F2.5, D478). The wire line fix goes to F3.1 (D477). The Egg Printer's painted marks are its title (D479). The run-package skill now says Sonnet never writes a task.

## 9. Rulings the orchestrator made

The full list with costs is in the three ledgers (search for "Ruling:") and, for the fixes, in the plan's section "Rulings made during the run". The ones that matter most:

- A file that a loader skipped by its conditions is not broken; only a file that fails to parse is.
- Fix Task 7 changes only the corridor test. The other two tests were stuck, not slow.
- The leftover-dinosaur cleanup runs only on the GameTest server, so `/test run` cannot delete a player's animals.
- The evening thirst burst (fix J) and the triangular tick bug (fix K) were fixed in this plan, although no brief named them: both are plain bugs that hit normal play.
- An animal saved before its first tick keeps the counts it loaded.
- `herdpassescorridor` is accepted as a known flake and goes to F2.5.
- F1.10 and F1.1 did not re-run the baseline suite in their worktrees: the same code had passed an hour before.
- A builder that renames or removes a symbol may update every caller with the mechanical change.
- F1.1 Task 5: the `Band` record moves to `api.fossil` in the package's final fix wave (package cycle).
- F1.1 Task 8: the old "ids never change" comment is not restored; the comment follows backlog line 55 and names D482.
- F1.1 Task 10: one name per animal; the T. rex-only short name is removed.
- F1.1 Task 11: a multipart block state, so the host stone is never rotated.
- F1.1 Task 12: a vein places exactly its size in blocks.
- F1.10 Task 4: one table for the turned cell offsets; extra `PARTS` bits stay silent.

## 10. Open items for the lead

- **Poor fossil textures.** Not resolved (section 7). Do not change Poor textures and do not reopen the topic unasked. If the lead raises it, ask which files he means before anything else.
- **Fossil names** use the species' full name ("Common Tyrannosaurus Rex Skull Fossil"). The spec's example line has the short form. The lead was told and did not answer.
- **Fossil yield keys** (`fossils.qualities.*.dna_yield`, `fossils.special_piece_yield_multiplier`) are read from each player's own config on a server. By D439 they belong in the server file. Planned for F1.1's final fix wave unless the lead objects.
- **Ore density** with the start values: about 1.7 fossil blocks per chunk in a desert against about 13 in the old game; one amber vein per 20 chunks. The pristine rate is about 41 % above the design example because of the quality spread. A skeleton cluster always holds a skull.
- **Pouch:** a pouch destroyed by lava or fire deletes its contents (a vanilla bundle spills them). A full pouch fits into a shulker box.
- **Machines:** a framework machine breaks in one hit and is invisible until F1.10 Task 12. A spectator cannot open a machine.
- **Ore look:** the weakest of the four strengths (15 %) reads as plain rock at game size and is close to invisible on deepslate.
- **Block states:** the mod's fossil ores add 4,536 states, which takes the game past 32,768 in total. No effect is expected; memory was not measured.
- **Machine packages must pick up** (notes for the F1.3 and F1.4 plans are in the F1.1 ledger): the Processor drops a tube's source, state and biome group; the Sequencer screens show the species of an unidentified sample; the Sequencer keeps the first sample's state when it combines.
- **Checks only a person can do** are in the fix plan's "For the lead" section and in each package plan.
- **One doc disagreement left:** the register row D482 says "the one exception to the rule that registered ids never change", while backlog line 55 says ids can change. Reword the row.

## 11. Rules the lead set or enforced today

- All M1 work lands on `m1/fossil-to-egg`. One pull request for M1.
- Fixes first, then both packages; then: start both packages now.
- Sonnet researches and runs suites. It never writes a task, docs included.
- Ask about looks only with a picture. Label each tile by what it is in the game ("in the mod now", "proposal, not in the mod").
- Do not reopen a look that is approved. No picture rounds unasked.
- Short messages with results. One plain question at a time, and only when the decision is the lead's.
- Ids can change with no conversion of old worlds.
- No checks with other mods.

Memory files changed today (in `C:\Users\kgumm\.claude\projects\C--Users-kgumm-Documents-Minecraft-Modding-Project-Nublar\memory\`): `work-on-kashs-slop-branch.md` (now: all M1 work on `m1/fossil-to-egg`), `never-delete-branches.md` (the clean-up and its limits), `herd-leader-worktree.md` (gone), `m0-gate-accepted-m1-waits-for-lead.md` (M1 is open), and the new `do-not-reopen-approved-looks.md`.

## 12. Files and folders

### Ledgers and build folders (git-ignored scratch: never `git clean -fdx`)

- Fixes: `.superpowers/sdd/2026-11-30-m0.b00-follow-up-fixes/` with `progress.md`, `builder-rules.md`, `reviewer-rules.md`, `baseline.md`, `task-N-brief.md` and `task-N-report.md` for 1 to 12, `final-codex-review.log`, `task-9-evidence/`, `task-11-evidence/`, and `verify.md` if the verify run finished.
- F1.10: `.claude/worktrees/f1.10/.superpowers/sdd/2026-11-30-f1.10-shared-machine-framework/` with `progress.md`, `carry-notes.md`, the rules files, briefs 1 to 20, reports 1 to 6.
- F1.1: `.claude/worktrees/f1.1/.superpowers/sdd/2026-11-30-f1.1-fossils-and-amber/` with `progress.md`, the rules files, briefs 1 to 18, reports, `codex-task.sh`, `codex-fix.sh`, and the Codex logs `task-N-codex.log` and `task-N-fix-R-codex.log`.

### Plans and handoffs (in git, on `m1/fossil-to-egg`)

- `docs/superpowers/plans/2026-11-30-m0.b00-follow-up-fixes.md`
- `docs/superpowers/plans/2026-11-30-f1.10-shared-machine-framework.md`
- `docs/superpowers/plans/2026-11-30-f1.1-fossils-and-amber.md`
- `docs/superpowers/handoffs/2026-11-30-m0.b00-decisions-for-the-lead.md` (the 18 answers)
- `docs/superpowers/handoffs/2026-11-30-m1-decisions-task-changes.md` (task-level changes from D465 to D482)
- `docs/superpowers/handoffs/2026-11-30-m0-gate-agent-playtest.md` (the M0 gate report)
- `docs/plan/engineering-backlog.md`, `docs/plan/feature-specs.md`, `docs/plan/art-list.md`, `docs/project-plan.md`, `tools/plan-tracker/status.json`
- `.agents/skills/run-package/SKILL.md` (the flow), `docs/java-best-practices.md`, `AGENTS.md`, the root `CLAUDE.md`

### Pictures (git-ignored, under `build/`)

- `build/concept/f1.10/f1.10-mockups.html`: mock-ups for the F1.10 look questions, with `make_mockups.py`.
- `build/concept/f1.1/f1.1-mockups.html`: quality looks, amber ore cut, pouch.
- `build/concept/m1-decisions/`: the decision session's rounds (Poor look round 2, pouch screen round 3 with `make_round3.py`).
- `build/art/f1.1-poor-look/contact-sheet.png`: the committed Poor look, all 18 bones.
- `build/art/f1.1-poor-look-v2/`: the rejected per-bone variants. Not in the mod.
- `build/art/f1.1-existing-looks/`: the artist's three looks, and the four qualities as they are in the mod now.
- In the F1.1 worktree: `build/art/f1.1-ore-look/fossil-overlay.png`, `build/art/f1.1-pouch-screen/screen_preview.png`.
- `build/playtest/M0.GATE/`: the M0 gate screenshots, rounds 1 to 5.

### Shared pages

Ids and connector rules are in the memory files `plan-status-with-every-task-commit.md`, `sync-shared-plan-doc.md` and `project-nublar-external-references.md`. The Decisions register now has its own tab in "Project Nublar: Codebase Analysis".

### Sessions

- This session: the M1 build orchestrator.
- The decision session "M1 open decisions: lead answers for F1.10, F1.1, fix plan" (id `local_79ff44c6-b0e8-48eb-9722-6d0c6187b2a1`) is finished and idle.
