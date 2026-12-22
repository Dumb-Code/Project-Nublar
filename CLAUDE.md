## graphify

This project has a knowledge graph at graphify-out/ with god nodes, community structure, and cross-file relationships.

Rules:
- When graphify-out/graph.json exists, run `graphify query "<question>"` before your first grep, search or source-file read for a codebase question, and put this rule in every subagent prompt that explores code. Read raw files only for lines the graph or an earlier read already located. Use `graphify path "<A>" "<B>"` for relationships and `graphify explain "<concept>"` for focused concepts. These return a scoped subgraph, usually much smaller than GRAPH_REPORT.md or raw grep output.
- If graphify-out/wiki/index.md exists, use it for broad navigation instead of raw source browsing.
- Read graphify-out/GRAPH_REPORT.md only for broad architecture review or when query/path/explain do not surface enough context.
- After modifying code, run `graphify update .` to keep the graph current (AST-only, no API cost).
- A committed graphify-out/graph.json is rewritten whole on every build, so a large diff to it in a pull request is expected. Do not flag it as churn or suggest skipping the graph rebuild or its hooks.

## Java code

- Before you write or review Java in this repo, read `docs/java-best-practices.md` and apply it to all new and changed code.
- Put that path, and the rule to apply it, in every subagent prompt that writes or reviews Java.
- Before a plan, brief or build adds new code, check in the real code how vanilla (the 26.2 sources) and the mod already do the same job. Prefer an existing mechanism or config. If a simpler or consolidated way exists, say so before any code is written. Answer "how does vanilla do X" from the code, not from memory. Put this rule in every builder and plan-writer brief.

## Animations, art and GUI

- The full rules are in `.claude/rules/` (`animations.md`, `art-assets.md`, `gui.md`). They load when a file they cover is read. Read them first when you plan or ask about this work with no such file open.
- Always: never write code, tests, plan rules or questions for an animation clip that does not exist, and never make significant new art from scratch unasked.
- Agents make no new clips; the artist makes every new clip (D331, lead 2026-12-12). Never plan, brief or start an agent clip in Blender or Blockbench. Agents may still fix existing clips with no new motion and export or convert clips that exist.
- A check list gives candidates. Never say "no seams" or "passes" from joints you picked yourself; go through the full list.
- A review covers one export. After a rebuild the old verdict is void.

## Concept renders and tool claims

- Before a concept render, read the plan's values for that effect (`docs/plan/engineering-backlog.md`, `docs/plan/art-list.md`) and use them. Never invent a size, a spacing or a direction. If the plan gives no value, say that the value is a guess.
- Before you say what a tool can or cannot do, check the local setup and the tool's documentation.
- Existing art stays as real pixels: draw the mod's models, textures and screens from their files with code. A generated image redraws the art, so never say that it uses the real art.

## Packages

To run or plan a package, follow .agents/skills/run-package/SKILL.md.

## Codex

- The Codex desktop app and the npm CLI (`codex --version`) update apart: a model the app lists can be refused by an older CLI. Check `npm view @openai/codex version` before switching models.
- Update the CLI only when no Codex run is active; the launcher passes `approval_policy="never"` because CLI 0.177 made `codex exec` default to on-request.
- `cd tools/agent-gate && python -m unittest` - the agent gate's tests (fake Gradle, about 2 min).

## Plans

- Keep plan status current. In the same turn as each task commit:
  - Tick that task's steps in its task plan under `docs/superpowers/plans/`.
  - Update the milestone Status cell in `docs/project-plan.md` (work packages merged, task count of the one in work).
  - Update every claude.ai plan page. "The development plan doc" means the first one:
    - "Project Nublar Development Plan" (board): the milestone columns and the Beta art table.
    - "Project Nublar Plan Tasks" and "Project Nublar Art List" (dashboards): update `tools/plan-tracker/status.json`, run `python tools/plan-tracker/build_tasks.py <out>`, and upload the three JSON files.
    - The plan tabs of "Project Nublar: Codebase Analysis": the roadmap status and any changed plan text.
  - In the closing message, name each page that you updated by its title.
  - Commit the doc change locally, and say in the closing message that the plan docs and the shared page are current.
- The session that runs the work makes these updates. A subagent never edits `docs/plan/` or `tools/plan-tracker/` (see `AGENTS.md`): it lists the plan changes in its report. Say so in every subagent brief that ends in a commit, and put the whole rule in every handoff.

When I ask to review, reformat or present a project plan (the Beta and Release plans, a chunk plan), offer the `html-plan` skill, which renders the plan as one interactive HTML page.
