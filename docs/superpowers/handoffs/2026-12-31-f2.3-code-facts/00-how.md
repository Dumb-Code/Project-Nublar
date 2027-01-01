# How to write a code-facts file for F2.3

Goal: a task plan for F2.3 is written from these files. A wrong statement here becomes wrong code. So:

- Work in this worktree only (branch m1/f2.3). Read the F2.3 section of `docs/plan/engineering-backlog.md` (starts at "### F2.3: Behaviour model and gene effects") first.
- Run `graphify query "<question>"` before a grep or a file read for a codebase question. Then read the real lines.
- Go through EVERY scope line, table row, config key and acceptance line in your part. For each one give a verdict: BUILT (where, `file:line`), PARTLY (what exists, what is missing), OPEN (nothing exists; name the place where it would go), STALE (the line contradicts later work or a later decision; name both), or BLOCKED (needs a package or an asset that does not exist).
- Quote names of classes, methods, fields and keys from the code. Never state a thing from the plan text or a Javadoc as fact about the code: open the code. Say "not found, searched for X" where nothing turned up.
- For vanilla, SmartBrainLib and GeckoLib behaviour, read the sources through the minecraft-modding MCP tools or the jar in the Gradle cache. Name class and method.
- Say which existing mechanism of the mod or of vanilla already does the job, and the simplest way to build the line on it.
- List every existing test that pins the present behaviour and would have to change (`file:test name`).
- List contradictions and gaps apart, at the end, under "Needs an answer". Put only things there that change what a player sees; put technical ones under "Technical choices".
- Never design for an animation clip that is not in the clip files.
- Run no Gradle. Change no file but your own. No commit.
- Plain short English. Tables or bullets, no prose padding. At most about 350 lines.
