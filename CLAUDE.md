## graphify

This project has a knowledge graph at graphify-out/ with god nodes, community structure, and cross-file relationships.

Rules:
- When graphify-out/graph.json exists, run `graphify query "<question>"` before your first grep, search or source-file read for a codebase question, and put this rule in every subagent prompt that explores code. Read raw files only for lines the graph or an earlier read already located. Use `graphify path "<A>" "<B>"` for relationships and `graphify explain "<concept>"` for focused concepts. These return a scoped subgraph, usually much smaller than GRAPH_REPORT.md or raw grep output.
- If graphify-out/wiki/index.md exists, use it for broad navigation instead of raw source browsing.
- Read graphify-out/GRAPH_REPORT.md only for broad architecture review or when query/path/explain do not surface enough context.
- After modifying code, run `graphify update .` to keep the graph current (AST-only, no API cost).
- A committed graphify-out/graph.json is rewritten whole on every build, so a large diff to it in a pull request is expected. Do not flag it as churn or suggest skipping the graph rebuild or its hooks.

## Java code

- Before you write or review Java in this repo, read `docs/java-best-practices.md` and apply it to all new and changed code. If the checkout has no such file (an older branch), read it with `git show m0.p2/port-26.2:docs/java-best-practices.md`.
- Put that path, and the rule to apply it, in every subagent prompt that writes or reviews Java.

## Animations

- Never write code, tests, plan rules or questions for an animation clip that does not exist; check the clip files first (`common/src/main/resources/assets/projectnublar/geckolib/animations/entity/<species>.animation.json`).
- Blockbench 5.2.2 runs the GeckoLib plugin "GeckoLib Models & Animations" 4.2.5 (since 2026-11-03). It opens the mod's `post: {vector}` clip keys and exports them again with no change.

## Art assets

- Agents make only GUI sprites (D310), effect art (D330), joint-fix mock-ups on model copies (D332, into the mod only after the lead approves) and clips the lead gives them row by row (D331). Effect art is particle sprites, footprints, species texture overlays, and crops or recolours of existing art. Never make significant new art from scratch (models, item and block textures, new screen art) unasked. The Art list's "Agent makes it" rows plus the rows the lead assigns are the full list.

## Concept renders and tool claims

- Before a concept render, read the plan's values for that effect (`docs/plan/engineering-backlog.md`, `docs/plan/art-list.md`) and use them. Never invent a size, a spacing or a direction. If the plan gives no value, say that the value is a guess.
- Before you say what a tool can or cannot do, check the local setup and the tool's documentation.
- Existing art stays as real pixels: draw the mod's models, textures and screens from their files with code. A generated image redraws the art, so never say that it uses the real art.

## GUI design (nublar-gui)

- Screens in `nublar-gui` are in-game Minecraft screens drawn in Java (`GuiGraphicsExtractor`, `AbstractWidget`), not HTML. From the `ui-ux-pro-max` skill, take palette, contrast, visual hierarchy, spacing and widget-state guidance (hover, focus, disabled). Ignore its web fonts, CSS and framework code.
- Sizes are in GUI pixels. A layout must still fit at every GUI scale and in a small window.
- Text uses the vanilla `Font`. Colours are ARGB ints (`ARGB` helpers).
- Backgrounds, buttons and handles are sprites drawn with `blitSprite`. A new look needs a sprite texture, not code-drawn shapes.
- Keep narration (`NarrationElementOutput`) working on every new widget. It is the screen-reader path.

## Packages

To run or plan a package, follow .agents/skills/run-package/SKILL.md.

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
- Put the rule above in every subagent brief and handoff that ends in a commit.

When I ask to review, reformat or present a project plan (the Beta and Release plans, a chunk plan), offer the `html-plan` skill, which renders the plan as one interactive HTML page.
