# Notes for every F1.15 reviewer on this machine

You did not build this task. Read and judge only; edit nothing in the repository, commit nothing.
Read first: CLAUDE.md, AGENTS.md, docs/java-best-practices.md, docs/superpowers/handoffs/2026-12-27-f1.15-cloud-build.md (rules and the lead's answers; it wins over the plan), the constraints and shared names of the part file, then the task's section: its rules, tests and "Done when" are the acceptance list.
- Judge the commit named in your brief, in the worktree named there (`git show <commit>`, then the files around it).
- Check each claim against the code, the vanilla 26.2 sources (/home/user/Project-Nublar/nublar-gui/build/moddev/artifacts/vanilla-26.2-1-sources.jar, `unzip -p`) and the library jars under ~/.gradle/caches/modules-2/files-2.1/. Run no Gradle and no client. Never search the whole disk.
- A finding counts only when it names an unmet acceptance line or real breakage (wrong behaviour in the game, a crash, a save that no longer loads, a client/server mismatch, a loader that differs, waste in a tick or a frame, a test that cannot fail). Give file and line, the way it fails, and how sure you are. No style points.
- Check: edits outside the task's file list; tests that pass on nothing; a removed or weakened test; a rule of the task that nothing builds; client-only classes reached from common server code; saved keys with a default for old saves.
- Think of what the builder's own tests would not see.
End with the findings, most serious first, each marked MUST FIX or NOTE, or say plainly that there are none.

## Old worlds (the lead's rule of 2026-12-28)
Old saves do not matter (early development, 0.0.36). A missing load path or test for a save of an older build is no finding; code that exists only for that is a NOTE. A save and load of the current code still counts.
