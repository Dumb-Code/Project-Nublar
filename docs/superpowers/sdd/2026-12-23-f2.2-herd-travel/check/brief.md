# Brief: check the F2.2 plan against the merged code (read and judge, edit nothing but your own report)

Worktree: /home/user/Project-Nublar/.claude/worktrees/f2.2 (branch m1/f2.2). Work only there. The plan is `docs/superpowers/plans/2026-12-23-f2.2-herd-travel.md`. It was written against commit 46ebfd02 (just before the last F2.1 fixes). The code is now at HEAD, which holds the merged F2.1. Your job: find each place where the text of YOUR tasks no longer fits the code at HEAD.

Read first: `AGENTS.md`, `docs/java-best-practices.md`, then of the plan: lines 9 to 18 (path letters), 74 to 96 ("How vanilla and the mod do it today"), "The herd model", "The body", "Global constraints", "Shared names", Step 4 of Task 0 (the list of what F2.1's fixes changed), "Technical choices", then your tasks.

Rules:
- Before a code search or source read, run `graphify query "<question>"` (the graph is in graphify-out/). Confirm its answers in the files.
- Vanilla and library facts: check them in the sources jars of Minecraft 26.2 (look under ~/.gradle and the build folders of the worktree, e.g. `find ~/.gradle build common/build -name '*sources*.jar'`; the build is still filling the cache, so look again later if a jar is missing), never from memory. The minecraft-modding MCP server may not be connected.
- No Gradle, no edit of any repo file, no commit, no git stash. Your scratch files go under /tmp/claude-0/s/710832795560/scratchpad/check-<your letter>/.
- Check EVERY file, line number, class, method, field, constant, config key, translation key, test class and test name that your tasks name, and every statement that the text makes about what the code does today (also the ones in "How vanilla and the mod do it today" and "Shared names" that your tasks rest on). `git diff 46ebfd02 HEAD -- <file>` shows what the last fixes changed.
- Check also that each new name a task makes does not exist yet, that no two tasks of one group edit the same file outside the owner table, and that a test that a task must keep still exists under that name.
- Think about behaviour, not only names: does a fix of F2.1 already do part of the task, or does it make a step of the task wrong, unsafe or impossible? Does a step contradict another step or a decision (D1100 to D1114)?

Report: write it to the path your dispatch names, with these parts:
1. **Corrections** (mechanical: a moved line, a renamed method, a count). One entry each: the plan's line number, `OLD:` the exact text of the plan (enough to be unique, copied character for character), `NEW:` the exact replacement. A script applies them, so OLD must match exactly once. Use this form, one block per correction:
```
@@ <plan line>
OLD: <single-line exact text>
NEW: <single-line replacement>
```
2. **Text the task needs** (not a rule change, but the builder would go wrong without it: a new method to keep, a new caller to update, a new test that rests on the changed line). Same @@ form, with the added words in NEW.
3. **Rule differences** (a box, a step, a water rule, a number, a behaviour that a player or server owner would notice, a test that must be kept): what the plan says, what the code does (file:line), your proposal. For each say plainly whether a player or a server owner would notice it.
4. **Checked and right**: one line per task with how many references you checked.

Your last message: at most 15 lines. Give the counts, and every rule difference in one or two sentences.
