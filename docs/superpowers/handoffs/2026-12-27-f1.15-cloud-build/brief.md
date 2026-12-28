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

**Build.** T0 (`spotlessApply`, a commit of its own), then file which tests fail already, then the tasks in the order of the plan: stage A, B, C, then L1 to L7. For each task: a fresh Opus `nublar-builder` with the task text word for word at the effort of its tag, the agent gate, a fresh Opus `nublar-reviewer` that did not build it (tasks tagged high or xhigh), the fixes, one commit. Name the model and the effort on every dispatch. Do not build M6, M8 and V16b. Of E8 and V16a build only the code and the triggers.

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
