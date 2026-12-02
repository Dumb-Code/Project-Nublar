# Agent rules and quality gates: plan (DRAFT, not approved)

Suggested session title: "Agent rules: move enforceable rules into build gates and hooks".

Status: revision 3, in work. The lead answered the three decisions on 2026-12-01 and started the first slice on 2026-12-02 (see "Progress"). The rest waits for a gap between packages. Sources: `reports/Agent quality rules beyond Minecraft.md`, and the notes and the Codex review in `research_notes/Agent quality rules beyond Minecraft/`.

## Progress

First slice, built 2026-12-02. Done and committed locally:

- [x] 0.3 `AGENTS.md` gap. The builder and reviewer definitions now tell the agent to read `AGENTS.md`. No import in `CLAUDE.md`: that would also bind the controller, which must edit the plan docs.
- [x] 0.4 `.claude/settings.json` is tracked, with no machine-specific path, so a worktree gets the hooks.
- [x] 0.5 The package skill's ledger line now records the first gate result, accepted findings by review layer, and the rules commit.
- [x] 0.2 in part: an `InstructionsLoaded` hook logs every rule file each session and subagent loads, to `build/agent-gate/instructions-loaded.jsonl`. The table per route is filled from the first package that runs with it. Codex loading is not logged.
- [x] 1.7 Bans. A hook denies push, merge, pull, `gh pr merge` and branch deletion for subagents, and a direct `runClientGameTest` for every caller. The main session is asked before a push or a branch deletion. Not a permission deny rule: controllers merge package branches, and the lead sometimes asks for a push.
- [x] 1.8 Test protection. `:common:test` fails when a test in `common/src/test/required-tests.txt` did not run or was skipped; `:common:check` fails when a file in `tools/agent-gate/protected-files.txt` is missing. Only a command-line `--tests` filter exempts a run.
- [x] 1.9 Builder gate in both lanes. `tools/agent-gate/hook.py`: when the build inputs changed since a passing run, it compiles common, fabric and neoforge and runs `:common:test`. A Claude builder meets it when it reports; the controller runs `hook.py check` after every builder report and every Codex exit. Measured: about 15 s after a change, under 1 s with no change.
- [x] Path guard: a subagent cannot edit `.claude/`, the root `CLAUDE.md`, `docs/plan/` or `tools/plan-tracker/`.

Second slice, the tool trial, built and merged 2026-12-02 (merge `697a76c`). All six tools passed on this build (Gradle 9.8.2, JDK 25, both loaders):

- [x] 1.1 Trial. Result: about +15 s on a clean build, about +1 s on the agent gate. No tool is in a runtime classpath or in either mod jar.
- [x] 1.2 Formatter: Spotless 8.12.0 with google-java-format 2.0.0, 4-space style, on Java files added after the baseline commit in `gradle/quality/format-baseline.txt` only (decision 3 a). A moved or renamed old file is not new.
- [x] 1.3 Compiler checks: Error Prone 2.53.0 with 17 checks promoted to errors on all code; javac lint as warnings (javac cannot fail on chosen categories only). Not enforced: missing `@Override` (8 cases exist only on the NeoForge compile) and raw types (warning only). Those two written rules stay.
- [x] 1.4 Structure tests: ArchUnit 1.5.1 in `:common:test`. New client-only or loader use in side-neutral common code, a new package cycle, and new reflection fail. Today's cases are frozen in `common/src/test/archunit-store/`; a solved entry leaves the store on a normal run.
- [x] 1.5 Style: Checkstyle 14.5.0 on new files: naming, braces, one top-level type, no wildcard imports as errors; method over 55 code lines, file over 1000 lines and more than 7 parameters as warnings.
- [x] 1.6 Null checks: NullAway 0.14.4 in JSpecify mode on the one `@NullMarked` package `machine.layout`. Keep. More packages can be marked one at a time.
- [x] 1.9 The agent gate now also runs the formatter and style checks.
- [x] 1.10 in part: CI fetches full history, so the formatter and style checks run there. Still open: the Python tests of the gate in CI, and the datagen check.

Keep in mind:
- The formatter baseline is a commit id. If that commit ever becomes unreachable (for example after a squash merge of M1), the formatter and style checks skip with a WARNING line. Move the baseline to the merge commit then.
- A package that adds Java files runs `spotlessApply` on its new files before it reports; the gate refuses a badly formatted new file.
- `-PrefreezeArchitecture` accepts every current structure violation. Controller only, and then run `:common:updateProtectedFiles`.
- Error Prone reports three findings in today's code as warnings: `DinoData.removeEntity` (a real bug, already marked `TODO(BUG)`), one unused result in `FossilGameTests`, and one false positive in `Dinosaur`.

Phase 2, first pass, 2026-12-02. `docs/java-best-practices.md` now says where the build enforces a rule:

- [x] 2.1 Layout and name case: the formatter and Checkstyle own them in new files. One short paragraph covers older files. Three layout rows left the conflict table.
- [x] 2.2 Rules that a build check now proves say so in place (empty catch, `System.out`, enum switch, structure rules). Their text stays short, because the check gives the reason at the failure.
- [x] 2.5 Numbers: the method, parameter and file-size rules now name the build's reminders (55 code lines, 7 parameters, 1000 lines). Broad catch: `Exception` only at a boundary that logs and recovers; never `Throwable` or `Error`.
- [x] 2.6 Platform rules added: client-only classes, payload size, GeckoLib 5 render state, vanilla navigation limits, off-thread world reads, speed; and two SmartBrainLib defaults (60-tick run time, 20-tick sensor scan with the first-tick fact).
- [x] 2.7 Javadoc: no change (decision 1).
- [ ] 2.3 General Java with no tool (about 50 items): kept. The file did not get shorter: 331 lines before, 358 after, because the platform rules are new. These items leave only if the lead wants them gone.

Not done yet: 0.1 as a table, the rest of 1.10, Phases 3 to 5.

Not proved yet: the hooks inside a live session. Hooks are read when a session starts. The scripts were tested by hand and by 41 unit tests; the first package run is the live test.

## Goal

1. Agents read fewer written rules. A tool, a hook or a test enforces each rule that leaves.
2. Agent-made clips, effects, sprites and code pass checks before a person looks.
3. The package flow keeps its roles, paths and steps, in both lanes (Claude builders and Codex).

## What this plan promises

- Hypothesis to watch: the same quality at lower cost, with fewer rules that nobody enforces.
- Not promised: better output from fewer rules. No study shows that.
- A green build proves nothing about a rule until a faulty specimen has been seen to fail.

## Out of scope

- Judging the artists' work. The one check that reads artist clips is the F2.3 clip check, as D344 says: it reports on them and never fails on them. No new check reads, measures or judges an artist's texture or sprite.
- Model design, release pages, platform policy.
- New runtime dependencies. All tooling is build-time or dev-time.
- Decisions the lead has already made. This plan reopens none of them (dust look and tint D330 and D340, screen shake D396, the clip check's home D344, the two-loader key check D427).

## Design rules

- Gate first, prose second. A written rule leaves only after its gate has failed one faulty specimen and passed one correct specimen, through the normal build command.
- A gate lives in the Gradle build and in CI. So it reaches a Claude builder, a `codex exec` run, a `codex exec resume` fix and a fallback model alike. Hooks are a second layer for Claude agents only.
- A tool that fails its trial leaves the plan, and its written rules stay.
- Paths stay. `docs/java-best-practices.md` keeps its path. `AGENTS.md` stays whole as the Codex rule file.
- One rule class per commit. Each package pins the rules commit it ran under, resumed fixes included.
- Every check knows who made what, by Art-list row, path and clip ID. A clip file can hold artist clips and agent clips side by side, so a file list is not enough. A fault in an agent-made or agent-fixed clip fails. A fault in an artist clip, or in a clip of unknown ownership, is a report line only. For sprites, unknown ownership means skip.
- Restore a rule at once on one serious regression that traces to its removal (a corrupt save, a bad packet, a visible motion fault). Do not wait for an average to move.

## Decisions (answered by the lead, 2026-12-01)

| # | Decision | Answer |
|---|---|---|
| 1 | Javadoc on every public method comes from the plan's Global constraints. Proposal: require it on public types and on methods whose contract is not obvious, and check its form where present. Professional game and application code documents 18 to 31 % of such methods; only published library APIs go near 80 %. | **No change.** The rule stays as it is. |
| 2 | D344 says the clip check poses every clip of every species. Today's rule says agents do not check the artists' clips. Which holds for artist clips? | **All clips, as D344 says.** The check poses every clip. An agent-made or agent-fixed clip that breaks a rule fails the test. An artist clip gets a report line only, never a failure. |
| 3 | The formatter can only format whole files. The Global constraints say: do not reformat code that a change does not touch. Options: (a) formatter on new files only, written rules stay for old files; (b) one commit that formats the whole repo, then the formatter owns layout. | **(a).** Formatter on new files only. |

All other choices here are technical. The plan takes the default and names it.

What the answers change: step 2.7 makes no Javadoc change; step 2.1 keeps the layout rules for old files in a shorter form; task 4.1 runs on all clips with the fail-or-report split above.

## Phase 0: baseline (changes no behaviour)

| Task | Done when |
|---|---|
| 0.1 One row per rule that this plan will change: its ID, owner, gate, the specimen pair, and the commit that removes it. No register of every line. | The table exists and each later phase fills it. |
| 0.2 Record which rule files each route really loads: controller, Claude builder, Claude reviewer that reads only a diff, `claude -p`, `codex exec`, `codex exec resume`. Use the `InstructionsLoaded` hook for Claude and the Codex log for Codex. Pin the CLI versions. | A table: route against file. |
| 0.3 Close the gap that 0.2 shows. By default Claude Code skips `AGENTS.md` when `CLAUDE.md` exists, and this repo has both. Default fix: one import line in `CLAUDE.md`. The lead makes that edit, because agents may not touch `CLAUDE.md`. | 0.2 rerun shows every route gets every rule. |
| 0.4 `.claude/settings.json` is untracked, so a worktree does not get its hooks. Decide where the hook settings live so that every worktree has them. | A fresh worktree runs the hooks. |
| 0.5 From now on the ledger records, per task: first-attempt build result, fix rounds, accepted findings and which review layer found each. History that is missing stays unknown. | The next package's ledger has the columns. |

## Phase 1: gates (written rules do not change yet)

1.1 comes first. Each later task depends on its result.

| Task | Done when |
|---|---|
| 1.1 Trial each tool on this exact build: Gradle 9.8.2, Loom 1.19.3, ModDevGradle 2.0.148, JDK 25; both loaders recompile the common sources; GeckoLib interface injection. For each tool record: clean and incremental build time, findings on today's code, false positives, offline use, and that neither published jar gains a dependency. | A result sheet per tool. Pass, fail, or pass with limits. |
| 1.2 Formatter: google-java-format in 4-space mode, 100 columns, on the four owned source trees. Scope by decision 3. Test: a new file, an old file with one edit, an untouched file, and CI's shallow checkout. | The check fails a badly formatted new file and never touches an old one (option a). |
| 1.3 Compiler checks as errors, a short list with near zero false positives: missing `@Override`, equals without hashCode, empty catch, raw types, a switch that is not exhaustive. Run on both loader compiles, common, GUI and tests. Valid mixin callbacks and loader event handlers must pass. `-Werror` only after the chosen warnings are at zero. | One faulty and one valid specimen per check. |
| 1.4 Structure tests in `:common:test`: packages marked side-neutral never use client or loader classes; no package cycles; no reflection outside one named class. 48 common files import client classes today, mostly by design, so the neutral packages are listed first. The seeded fault must be a used dependency: an unused import does not reach bytecode. | A used illegal dependency fails. A client renderer passes. |
| 1.5 Style checks that the formatter does not cover (naming case, braces, one top-level type, import rules), on changed files or against a baseline. Size reminders as warnings only: a method over about 55 lines, a growing logic file over about 1000 lines, more than 7 parameters. Data tables, generated output and test fixtures are exempt. One counting rule is written down. | A specimen pair per check. |
| 1.6 Null checks: trial `@NullMarked` plus the null checker on one owned package. Library and game classes have no annotations, so run-time validation stays. | The result sheet says keep or drop. |
| 1.7 Hard bans as permission deny rules: push, merge, branch delete, a direct `runClientGameTest`. Test with harmless stand-ins, Windows paths included. The hidden-desktop launcher must still work. Codex gets the same bans from `AGENTS.md` and its sandbox, as now. | Each ban is tried and refused. The launcher runs. |
| 1.8 Test protection. Today the build fails only at zero unit tests; a suite cut in half still passes. Add a check that compares the set of required test names against a committed list. Accepted tests, their registrations and golden pictures are read-only for a task builder. The test writer role can add and fix tests. Client tests under `fabric/src/main/java` are covered. | A removed test fails the build. A skipped test fails. An allowed new test passes. |
| 1.9 Builder gate, both lanes: the controller runs compile and `:common:test` on the builder's worktree when a builder reports, for Claude and for Codex. For Claude builders a hook on the hand-back call does it before the report is delivered. If the run takes over 3 minutes, the gate compiles only and the suite runner keeps the tests. | A seeded compile error comes back to the builder in each lane and on a resumed fix. |
| 1.10 CI: add the checks above and a datagen check that compares a clean regenerated output with the committed one, added and stale files included. | CI fails on each seeded fault. |

## Phase 2: shorten the Java checklist

Pilot first: take one gate from Phase 1, run one package in each lane with it, then remove only that gate's rules. Then go class by class.

| Step | Rules | Action |
|---|---|---|
| 2.1 | Layout, imports, modifier order, naming case | Remove a rule only when its own specimen pair passes in 1.2 or 1.5. Under decision 3 (a) the layout rules stay for old files, in a shorter form. |
| 2.2 | General Java that a build check now proves (`@Override`, empty catch, raw types, reflection, package cycles, switch exhaustiveness) | Remove after the specimen pair passes. A tool's name is not proof: equals and hashCode need more than a "both exist" check, so that rule stays. |
| 2.3 | General Java with no tool | Keep. Five clean probe runs are weak evidence: a rule followed 4 times in 5 still passes that test about 1 time in 3. A rule in this class leaves only if the lead wants it gone. |
| 2.4 | Never remove on a probe or a tool name | Defensive copies and immutable keys; entity identity and equality fields; stable saved IDs and bounded decode before allocation; server validation and game-thread confinement; listener snapshots, executor shutdown, interrupt restoration; eviction of references on unload; failure atomicity. |
| 2.5 | Numbers | Keep "one job per method" and add the 1.5 reminder in place of "10 to 20 lines". Parameters: 7 is the warning; the same-type and boolean-flag guidance stays. Broad catch: the current rule stays; `Throwable` and `Error` get stricter. File size: the 1.5 warning replaces "well under 2000". |
| 2.6 | Platform rules the file lacks | Add, under one heading that names the pinned versions: sides and client payload handlers; payload thread and size limits; attachment sync; SmartBrainLib defaults (60-tick run time, 20-tick sensor scan, both configurable); GeckoLib 5 draws from the extracted render state. |
| 2.7 | Javadoc, translated text, debug output | From the Global constraints. No change (decision 1). |

Honest size: the safe cut is smaller than the first estimate. Expect roughly 200 to 250 lines, down from 331, with option 3 (a). The gain is that the rules which remain are the ones no tool can hold.

## Phase 3: the other rule files

| File | Action |
|---|---|
| `CLAUDE.md` (45 lines), run-package skill (122 lines) | No cut. Both are short and almost all project-specific. Remove a line only when Phase 1 enforces it in both lanes. |
| `AGENTS.md` | Stays whole. Codex reads it directly and needs all of it. |
| Reviewer filter | Keep. A reviewer may add a short "notes" list beside its findings. Notes never start a fix round and never become a decision for the lead. |
| Review layers | No cut. The ledger column from 0.5 shows which layer finds what. Five packages describe this project; they do not prove a layer's worth. |
| Art style guide | Label its numbers as the project's own, measured on 6 items, 3 blocks and 16 GUI files. Only its sprite rules for agent-made work feed Phase 4. |
| Model judges | A judge answers located yes or no questions. Each judge is calibrated once on clean controls and planted faults, and again when the judge model changes. |

## Phase 4: checks for agent-made work

This phase adds to work that the backlog already assigns. It builds no second tool.

| Task | What it adds | Where |
|---|---|---|
| 4.1 Clip check, all clips (D344) | Agent-made and agent-fixed clips fail on a fault. Artist clips get a report line only. Added to the F2.3 clip check, which poses clips with GeckoLib's own evaluation: declared stance windows; world-space sole points with root travel; total drift over a stance, not a per-tick allowance; samples between ticks; loop wrap in pose and in speed; Euler angles unwrapped before a jump test; a test that finds no valid bones or samples fails. Reference bands (stride against distance, stride period against hip height) give warnings, never a fail. | F2.3 task plan, the mod's unit tests, `tools/animation/` |
| 4.2 Do D427 first | Smooth keys are reported to play as linear on 26.2. Until the two-loader comparison is done, a check on smooth curves can pass motion the player never sees. | F2.3 |
| 4.3 Authoring order in the clip brief | Timing table from a reference; contact poses and landing points; body; head; tail last, one axis at a time. The package's five-round limit applies. Then the agent states the limit it hit. | Clip brief |
| 4.4 Baked chain keys: trial only | One trial on one clip that is already assigned to an agent. The runtime tail-lag, head-look and neck-reach layers are already planned, so a baked lag can double up with them. Drop the idea if it does. | One clip |
| 4.5 Sprite gate, agent sprites only | `sprite_sheet.py` gets a pass or fail mode with a profile per asset type (item, GUI part, effect sprite, overlay). Approved exceptions stay: translucent effects, GUI parts, scaled ore alpha, tint masks with white pixels. The candidate, its reference and any calibration sprite each carry an owner. The tool reports on the candidate only. | `tools/art-check/` |
| 4.6 Show the work at delivered size | The sheet shows the sprite at native scale on its real background, and an effect over its real emission window, beside one clean control and one known fault. No extra review round. | Art review step |
| 4.7 Effects | The approved values in the backlog are the spec. Add gravity where a row lacks it. Add a test that runs the real emitter, on the client path and on the server path, with the vanilla Particles setting at each level and with a herd. Fix one wrong comparison in the backlog text: campfire smoke does not play frames by age. The approved design does not change. | F2.3 |

Stays with the lead: the weight and feel of motion, the look of anything, and the call that a model limit is reached.

## Phase 5: watching for a loss

| Layer | What | Cost |
|---|---|---|
| A | Specimen pairs for every gate run in CI. | None after setup. |
| B | The ledger columns from 0.5, per package, against the packages before the change. Accepted defects and visible regressions count, not only build results. | None. |
| C | For code that saves data: an old-save fixture, so a loader that drops an old field fails a test. | Small, once per format. |
| D | Optional: replay past tasks under old and new rules. It needs sealed pre-fix snapshots with the tests held by the grader, both lanes, fixed models. With 10 tasks and 3 runs it finds a 20-point loss about 6 times in 10. Not recommended as a first step. | High. |

Order: Phase 0, then 1.1, then the rest of Phase 1, then the Phase 2 pilot, then Phase 2 by class. Phase 3 is small and can go at any time. Phase 4 follows F2.3's own schedule.

## Risks

- The tools may not fit this build. Task 1.1 answers first, and a tool that fails leaves.
- A gate that reaches only Claude leaves the Codex lane open. Every gate is tested in both lanes.
- A gate with false alarms teaches agents to work around it. A check with false positives stays a warning.
- The builder gate adds time to every report. Task 1.9 caps it.
- Clip and sprite thresholds with no published source are the project's choices and are labelled so.

## Where this plan disagrees with the request

- "Without impacting the output" cannot be promised. A loss can be watched for and undone.
- The cut is smaller than "too many rules" suggests. `CLAUDE.md` and the run-package skill are not bloated. About a third of the Java checklist can move to tools; rules that guard saves, packets and threads stay even though they read as general Java.
- Two earlier conclusions drew on hobbyist mods and are withdrawn: comment density is not a sign of machine-written code, and static analysis is normal in professional Java.
- Minecraft sources stay for one purpose: how the platform behaves.
- Most of the animation and effects work is already in the backlog under decisions the lead has made. This plan adds checks to it and reopens nothing.

## For every brief and handoff from this plan

- Before writing or reviewing Java, read `docs/java-best-practices.md` and apply it.
- Act only on a need that is still open. Check first.
- Plan status is kept by the controller, in the same turn as each task commit: tick the steps here, update the Status cell in `docs/project-plan.md`, update every claude.ai plan page and name each one in the closing message, and commit the doc change locally. A builder never edits `docs/plan/` or `tools/plan-tracker/`; it puts plan changes in its report.
