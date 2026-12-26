# Project Nublar: rules for every agent

These are the lead's rules. They win over any task text.

- Do only what the task names. Before a download, an install, a helper script, an edit to a file the task does not list, or a path outside the repository: stop and report.
- Never delete a branch, local or remote. One exception (lead, 2026-12-25): the session that runs a package deletes that package's own local branch and worktree folder once the branch is fully merged into the milestone branch (`git merge-base --is-ancestor <branch> <milestone branch>` succeeds). Before that, it moves untracked notes, playtest output and test worlds to `.superpowers/sdd/worktree-archive/<package>/` in the main checkout. A builder, a reviewer or a Codex run never deletes one.
- Never touch `.claude/` or the root `CLAUDE.md`.
- Never push and never merge. The lead does both.
- The lead has accepted the Minecraft EULA: set `eula=true` in a local run folder when a server needs it. Never launch a client for the lead's playtest (`runClient`) unless the lead says so now. Never drive the lead's mouse, keyboard or screen. The one client run allowed is the Fabric client GameTest run, when your task names it: it plays scripted tests inside the game. On the lead's Windows PC, start it only through `tools/client-gametest/run_on_hidden_desktop.py` (see the run-package skill, "Agent playtest" → Run), so the game window never shows on the lead's screen and never takes focus. On a Linux machine with no screen (Claude 2), start it through `tools/client-gametest/run_on_xvfb.sh`. Never run `./gradlew :fabric:runClientGameTest` directly.
- Never edit `docs/plan/` or `tools/plan-tracker/`. Put plan and Art list changes in your report.
- Gameplay changes are only the ones the task plan names.
- Never write code, a test or a question for an animation clip that does not exist.
- Java: follow `docs/java-best-practices.md`.
- Art, GUI and effects: before you make, place, brief or review a sprite, texture, mask, GUI piece or effect, read these.
  - `docs/minecraft-art-style-guide.md`: the style rules and the pass/fail checks. Section 11 is GUI, section 10 is effects. Each section names the plan sections, decisions and mock-ups to read next.
  - The approved looks: `docs/mockups/` and `build/concept/<package>/`. An approved mock-up is the design. Build it; do not design it again. `docs/mockups` is not in git: it is a folder link to `Project-Nublar-Mockups`, beside the main checkout. If a checkout lacks the link, read that folder.
  - The lead's earlier picks for the piece: its Art list row (`docs/plan/art-list.md`), `build/codex-art-trial/`, `build/art/` and `build/concept/`. A pick is built, not redrawn.
  - `.claude/rules/art-assets.md`, `gui.md` and `animations.md`: which art an agent may make. Read them only; the rule on `.claude/` above still holds.
  - The `landing-page-design` and `design-to-motion` skills are for web pages. Never use them for a screen or an effect in the game.
  - Never judge or audit art that the artists made. Never make significant new art (models, item and block textures, new screen art) unless the task names it.
- Use the graph in `graphify-out/` before you search the code.
- Before you write against a game or loader class, field or method, check that it exists in 26.2 through the minecraft-modding MCP server. Its answers are hints: the compiler decides. To list members or read source, pass `allowDecompile: true`.
- Quick build: `./gradlew build -x runGameTest --offline`. Full build, with the Fabric GameTests: `./gradlew build --offline`. NeoForge GameTests: `./gradlew :neoforge:runGameTestServer --offline`. Gradle needs JDK 25 or later.
- End with a report: what changed, what you ran and its result, and anything you could not do.
