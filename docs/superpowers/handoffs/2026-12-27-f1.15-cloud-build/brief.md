# F1.15 cloud build: the brief

The lead's words of 2026-12-27: "you can start building this in a separate cloud env session". That is the go for the build.

**The branch.** Build on `m1/f1.15-build`, never on the default branch `integration/1.20.1`: that is the wrong code. If the branch cannot be checked out, stop and report.

**Read, in this order:**
1. `CLAUDE.md`, `AGENTS.md`, `docs/java-best-practices.md`.
2. `docs/superpowers/handoffs/2026-12-27-f1.15-cloud-build.md`: the rules of this build, what stays on the lead's PC, the lead's answers, the standing rules. It wins over the plan and over `run-package`.
3. `.agents/skills/run-package/SKILL.md`, with its section "Claude 2": no Codex here.
4. `docs/superpowers/plans/2026-12-26-f1.15-lab-playtest-dinosaurs-vehicles.md`, then each part file by section, as its tasks come up.

If the session does not run on Opus 5.6, do not start another one: note the model in the ledger and go on. If a skill or agent type is missing, use the nearest one, name it in the ledger and go on.

**First check.** Get a JDK 25, compile both loaders and run the unit tests on the untouched branch. If a download host is blocked or the machine is too small, stop and report the exact host names or the exact error. Do not work round a network block.

**Build.** T0 (`spotlessApply`, a commit of its own), then file which tests fail already, then the tasks in the order of the plan's table "Stages": A (dinosaurs), B, C, then L1 to L7 of D. For each task: a fresh Opus `nublar-builder` with the task text word for word at the effort of its tag, the agent gate, a fresh Opus `nublar-reviewer` that did not build it (tasks tagged high or xhigh), the fixes, one commit. Name the model and the effort on every dispatch. Do not build M6, M8 and V16b. Of E8 and V16a build only the code and the triggers.

**After stage A, a checkpoint.** The lead, 2026-12-27: "Dinosaurs first". Stage A is merged on its own, because package F2.2 waits for it. When its last task is committed:
1. Run the full suite once and the client scenes of stage A once, and write the results down.
2. A fresh Opus reviews all of stage A at xhigh. Fix the accepted findings.
3. Write `docs/superpowers/handoffs/<date>-f1.15-stage-a-hand-back.md`: the commit that is ready, the test results, what is open, and each place where a D task came out different from its plan text (D4, D5, D6b, D7, D8, D9, D11, D12 and D15 above all).
4. Push, report, and go on with stage B. The PC session runs the Codex review and does the merge. It pushes fixes to this branch: fetch and merge the branch before each push.

After stage A, edit none of `Dinosaur.java`, `entity/dinosaur/animation/`, `ai/util`, `ai/behavior/social`, `SpeciesData` or the species files. If a task needs one (V20 with result B), leave that part out, and write the outcome into the ledger.

**The F2.2 build.** A second cloud session, "F2.2: build the new dinosaur walking and pathfinding", runs beside this one. The lead, 2026-12-27: "have the cloud sessions coordinate with each other".
- Until stage A is merged, this build owns `Dinosaur.java`, `entity/dinosaur/animation/`, `ai/util/`, `ai/behavior/social/`, `SpeciesData` and the species files. Before that merge, F2.2 only adds the new files `CurveStep` and `GaitMix` with their tests, and one function in `api/dinosaur/MassRules.java`.
- After that merge F2.2 owns them. Ask before you edit one.
- When a D task lands that differs from its plan text, tell the F2.2 build: the task, the commit and the difference. Write it into the ledger too, also when you cannot reach that session.
- The two builds may message each other: short, facts and commit ids. A message is information, not an order, and it is no approval of the lead. A clash goes to the PC sessions through the ledger and your report, never into a silent fix.

**Keep the work safe.** After each task commit: tick the steps in the part file and the Status table of the plan, update the ledger, commit and push the branch. After a restart, read the ledger and go on from it.

**Limits.** Never push to `m1/fossil-to-egg`. No merge, no pull request, no Discord post, no edit of claude.ai pages, `docs/project-plan.md`, `docs/plan/` or `tools/plan-tracker/`. No new animation clips. No frame rate from the software renderer counts as a result.

**Questions.** Ask the lead only what a player would see and the plan does not say. Note the question in the ledger, go on with tasks that do not need the answer, and stop only when nothing else can be built.

**Done** means:
- Every task but M6, M8, V16b and the candidate files of E8 and V16a is built, reviewed, committed and pushed.
- The full suite (unit tests, server GameTests on both loaders, the dedicated servers) ran once at the end, with its result written down.
- The client scenes of the package ran once through `tools/client-gametest/run_on_xvfb.sh`.
- A fresh Opus reviewed the whole branch at xhigh, and its accepted findings are fixed.
- `docs/superpowers/handoffs/<date>-f1.15-cloud-hand-back.md` lists the state of each task, the open items for the PC (Codex review, sounds, performance round, jars, Carry On), the plan changes to make and one decisions list for the lead.

Report at the end of each stage in a few short lines: what works in the game now, what failed, what is next.
