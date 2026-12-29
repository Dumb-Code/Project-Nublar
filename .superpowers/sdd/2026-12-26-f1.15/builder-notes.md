# Notes for every F1.15 builder on this machine

Read first: CLAUDE.md, AGENTS.md, docs/java-best-practices.md (apply it to all new and changed Java), docs/superpowers/handoffs/2026-12-27-f1.15-cloud-build.md (rules and the lead's answers; it wins over the plan). Then your part file's constraints, paths and shared names, then your task's section. That section is your task, word for word.

- Work only in the worktree that your brief names. Never edit another checkout.
- Run no Gradle test run, no server GameTests (no gt.sh) and no client scene. Compile, commit and report "tests not run". The controller makes one bundled run for a set of tasks and sends failures back. Before you use a game or loader class, check it in the 26.2 sources: /home/user/Project-Nublar/nublar-gui/build/moddev/artifacts/vanilla-26.2-1-sources.jar (`unzip -p`). There is no minecraft-modding server and no graphify here. GeckoLib, SmartBrainLib and the loaders are under ~/.gradle/caches/modules-2/files-2.1/.
- Never search the whole disk. Never leave a wait loop with no time limit.
- Check in the real code how vanilla and the mod already do a job before you add code. If the plan's facts do not match the code, trust the code and say so.
- The approved pages are under docs/mockups/f1.15/<page>/ (shots/ and src/).
- Do not edit controller files: GT/GameTestInit.java, GT/power/PowerTestInit.java, GT/machine/TestMachineInit.java, NF/datagen/ModGameTestProvider.java, fabric.mod.json, common/src/test/required-tests.txt, protected-files lists, any generated file, docs/plan/, docs/project-plan.md, tools/plan-tracker/, the plan files. Give the exact lines for them in your report: each new GameTest needs its registration lines (read how existing ones are registered, do the same). Name each generated file that must change.
- Other builders work on other tasks in other worktrees at the same time. Keep key lines in NF/datagen/ModLangProvider.java together in one block. Touch only the files that your task names; if you must touch another, say why in the report.
- No new animation clip, no change of an artist's file, no turning on the spot, no herd rule, no new speed.
- Commit once in the worktree, message "F1.15 <task>: <what it does in the game>", ending with these two lines:
Co-Authored-By: Claude Opus 5.6 <noreply@anthropic.com>
Claude-Session: https://claude.ai/code/session_01F6udGWP5jfWLZpsVZB9UAm
  Never push, never merge.
- The repository is public: no private paths, tester names or secrets.
- If something is unclear or outside the task, stop and report NEEDS_CONTEXT.

Final report, short: commit id, files changed, exact lines for the controller's files, generated files to renew, each point that differs from the plan text, anything open.

## Old worlds (the lead's rule of 2026-12-28)
The mod is in early development (0.0.36). Write no code and no test whose only job is to load a save of an older build. Where a task text asks for one, leave it out and name the line in your report. A save and load of the CURRENT code still has to be exact.
