# Brief: review ONE task of F2.2 (read and judge; edit nothing except your own review file)

You did not build this task. Worktree: /home/user/Project-Nublar/.claude/worktrees/f2.2, branch m1/f2.2. Your dispatch names the task <n>.

Read first: `AGENTS.md`, `CLAUDE.md`, `docs/java-best-practices.md`, then the builder's brief `.superpowers/sdd/2026-12-23-f2.2-herd-travel/briefs/task-<n>.md` (the task text and the fixed sections of the plan), then the builder's report `task-<n>-report.md` beside it. Do not trust the report: check each claim in the code.

- The change: `git diff HEAD -- <the task's files>` and the new files (`git status --short`), or the commit that your dispatch names. Other tasks of the group change other files in the same worktree at the same time: judge only this task's files, and do not report an unfinished file of another task.
- Run `graphify query "<question>"` before your first code search and confirm its answers in the files.
- Vanilla sources: `common/build/moddev/artifacts/vanilla-26.2-1-sources.jar`; other library jars under ~/.gradle/caches. Never answer a vanilla question from memory. Scratch folder: /tmp/claude-0/s/710832795560/scratchpad/r<n>/.
- No Gradle, no commit, no `git stash`, no checkout or restore, no push.

Check, in this order:
1. Every rule and every test of the task text is built as written. A line that is dropped, narrowed or only partly built is a finding, also when the report names it.
2. Real breakage: wrong behaviour, a crash, a compile error, a server/client mix-up, a leak, an allocation or block scan per tick that the task does not name, lost saved data, a chunk load.
3. Each test fails when its feature is broken, and no test passes on nothing.
4. Edits outside the task's file list. Removed, disabled or weakened tests that the task text does not name. A line added to `common/src/test/archunit-store/`. A new package pair that "Package pairs" does not allow.
5. The rules of `docs/java-best-practices.md`.

A finding counts only if it names an unmet line of the task or real breakage, with file and line and the way it fails. No style opinions. Write the review to `.superpowers/sdd/2026-12-23-f2.2-herd-travel/reviews/task-<n>.md`: findings most serious first, each marked MUST FIX or NOTE, then the lines of the task that you checked. Your last message: at most 12 lines with the MUST FIX findings, or "no findings".
