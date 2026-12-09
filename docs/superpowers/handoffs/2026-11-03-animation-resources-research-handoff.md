Suggested session title: **Animation resources: check tools and references for F2.3 clips and code layers**

# Handoff: research the animation resources and tools (2026-11-03)

Read this first. The lead asked for this research after the F2.3 animation plan review on 2026-11-03. The task is research and a written report. It is not code, and it changes no clip, model or game data.

## Goal

Find out which resources and tools help the F2.3 animation work, and how. For each item, say:

- what it is and where it is (a link or a path);
- which F2.3 work it helps (a clip rule, a code layer, a check, a species gait);
- whether we can use it now, what it costs, and what limits it has;
- the verdict: use it, keep it for reference, or drop it.

Mark each fact with the labels of section 12 of `docs/codebase-analysis.md`: `[v]` checked in source or by a test, `[doc]` from a page or a README, `[inf]` an inference.

## Done means

1. A full report in `reports/Animation resources and tools for Beta.md`, with notes in `research_notes/Animation resources and tools for Beta/`.
2. A short new subsection **12.4 Animation resources and tools (2026-11-0x)** in `docs/codebase-analysis.md`, with the results that matter for the plan. That file is the single home for this content. Do not make a new overview doc.
3. You review the report and the 12.4 draft with the lead in parts **before** you commit. Then commit locally. Do not push.
4. If a finding changes the plan (`docs/project-plan.md`, `docs/plan/*`), it is a proposal only. Draft it, review it with the lead, then commit it and sync the shared plan tabs.

## Plan state after 2026-11-03

- **Code layers in Beta (7):** clips, leg IK, neck and tail bend, head look, neck reach, tail lag, breathing sway (panting below a third stamina, D338). The table is in `docs/plan/engineering-backlog.md`, F2.3.
- **Turn lean (D337):** not in Beta. It can come after Beta, once the leg IK works on its own.
- **Effects start at bone positions (D339):** this covers the snout splash at the drink, and splashes where a leg, the snout or the tail crosses the water. GeckoLib 5 `RenderPassInfo#addBonePositionListener`.
- **Dust trail (D340):** agent-made grey dust puff sprites, tinted by the block under the foot, with a random size and opacity for each puff.
- **Leg IK (D334):** keeps the CHAOS solver and foot planner. A new GeckoLib 5 bone writer adds rotation deltas to the bone snapshots.
- **Clip quality bar (D332):** no hole or seam beyond the rest pose, no part through the body, no flicker, no sliding planted foot, and a loop ends on its first pose. Joint-fix mock-ups for each species come before its next new clip.
- **Commits** on `m0.p2/port-26.2`, local, not pushed: `556b460`, `32149c5`, `68b8db3`, `1229311`, `df275a9`, `ab7ee47`.

## Items to research

Start with item 1. It answers an open question in the plan.

1. **GeckoLib 5 `BonePositionListener`.** `accept(Vec3, Vec3, Vec3)` has unlabelled parameters. Find which one is the world position. Read the GeckoLib source jar in the Gradle cache (5.5.5 Fabric, 5.5.6 NeoForge), or the GeckoLib repo. The GeckoLib Discord or wiki is the fallback. Also note any other GeckoLib 5 hooks for the code layers (`addBoneUpdater`, additive mode).
2. **Blockbench IK (null objects).** Can the artist or an agent use them to plant the feet in walk and run clips? Does the GeckoLib Blockbench plugin 4.1.3 export keep the result, or does a bake step have to come first? Test on a **copy** of a model in the scratchpad, never on a file in `ProjectNublar-Assets`.
3. **Clip checker.** Can the `blockbench-headless` MCP (`bbmodel_sample_pose`, `bbmodel_validate_animations`, `bbmodel_contact_sheet`) check every clip against the D332 quality bar automatically (foot slide, a part through the body, the loop end)? Write a small proof on one clip copy and give the cost of a full run. Do not build the full tool unasked.
4. **Springs.** Daniel Holden, "Spring-It-On: The Game Developer's Spring-Roll-Call" (theorangeduck.com). Which spring fits tail lag, breathing and head look, and the safe spring step in D327?
5. **Procedural animation talks.** David Rosen, GDC 2014, "An Indie Approach to Procedural Animation". Search for others like it (for example Rain World). Compare them with our 7 layers.
6. **Movement science.** John Hutchinson's research on how T. rex and other dinosaurs moved, and fossil trackway stride data. Give the gait, stride and footstep-timing facts for the six species: Tyrannosaurus, Velociraptor, Dilophosaurus, Triceratops, Brachiosaurus, Gallimimus.
7. **Science-led game diaries.** The Saurian dev blogs, and others like them, on animating dinosaurs from the science.
8. **Live-animal reference.** Elephants for the Brachiosaurus and Triceratops, ostriches and emus for the Gallimimus and the raptors, and Muybridge's photo sequences (public domain). Use the `claude-video-vision` plugin on public videos.
9. **Mowzie's Mobs.** Its code-driven tails and bodies on GeckoLib (the CHAOS bridge is named after Mowzie's). Survey 12.1 read it for AI only, not for animation. Study it clean-room: read it, write a spec, and never copy code.
10. **Other finds.** Other Blockbench animation plugins, GeckoLib mods with good creature animation, and recording tools for the PR clips that the acceptance checks ask for. Keep only what helps the F2.3 work.

## Rules

- **Public sources only for commercial games.** Do not read game files. JWE3 cobra-tools cannot read keyframes, so do not try it again. Prehistoric Kingdom is public videos and diaries only.
- **Restricted repos:** clean-room. Do not raise licence questions; the lead handles licences.
- **No code changes, no game data changes, no new art.** Docs only.
- **Design for existing clips only.** Check `common/src/main/resources/assets/projectnublar/geckolib/animations/entity/<species>.animation.json` before you name a clip.
- **Blockbench:** keep `--no-ai-disclosure`. Do not write to artists' files. The live `blockbench` MCP needs Blockbench open with its plugin. It failed to connect on 2026-11-03, so ask the lead before you launch Blockbench.
- **Subagents:** Sonnet for research and searches. Reviews run on a model at least as capable as the one that did the work. The final review of the report runs on Opus.
- **Code questions:** run `graphify query "<question>"` before you grep or read source. Put this rule in every subagent prompt that reads code.
- **Performance:** judge costs on player hardware, never on the lead's PC.
- **Shared checkout:** the M0.P2 session commits in the same folder. Stage only exact paths. The untracked `docs/superpowers/handoffs/2026-11-03-d340-dust-sprite-handoff.md` belongs to another session, so do not stage it.
- **Replies to the lead:** short. One line per item in lists.
