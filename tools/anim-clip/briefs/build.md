# Brief template: Codex builds a clip

Fill every `<...>`. Keep the lead's words as the lead said them. One Codex session per clip.
Before you fill it: check the kind of clip against the scope table in `docs/animation-clip-guide.md`, section 1.
An artist-only kind (roll, fall, jump, gait, a free limb, contact with another animal) gets no brief.

```
# Task: <Species> `<clip>` clip (agent-made draft, <who ordered it and when>)

Work only inside `build/anim-drafts/<folder>/`. No commit, no game launch, no edits elsewhere, do not start the
Blockbench desktop app and do not drive a running one. Read `docs/animation-clip-guide.md` and
`tools/anim-clip/README.md` first. This brief wins over the guide's general workflow where they differ (folders,
downloads, catalogue edits): <say here if reference downloads are allowed>.
When graphify-out/graph.json exists, run `graphify query "<question>"` before grepping code.

## What the clip is
<Two to four lines: start pose, what happens, end pose, length, loop or hold.>
Reference: record `<id>` in `tools/anim-refs/refs/<file>.jsonl`. Its frames: `ref/<sheet>.png`. Look at it first.

## Faults of the last attempt (do not repeat)
<Each fault with time, view and size. If there was no last attempt, give the faults of 2026-12-04 from the guide.>

## Method (required)
1. Work from the model map the controller made: `cube_map/model_map.md` (bones, joints, every cube and face, the seams the model has at rest), `cube_map/README.md`, the numbered renders and the joint sheets. Before you pose a part, read its joint row and its cube rows: which faces are hidden at rest and by what, and how far the joint overlaps.
   Name in the hand-in which cubes and joints each pose moves.
2. Start from the controller's blocked poses: `<file>` (Blockbench EDITOR values; file = [-x, -y, z] for rotation,
   [-x, y, z] for position). <Only when the controller could not block them in Blockbench, write instead: "No blocked
   poses are given: block them yourself in Blender, and hand in the pose pictures before you build the motion.">
   Pose-and-look. For every key pose: set it, render side, front three-quarter and top views, open the pictures,
   judge them against the reference, then go on.
3. Blender 5.2 does the mechanics with `tools/anim-clip/kit.py`. Copy the structure of
   `tools/anim-clip/examples/triceratops_sit/build_sit.py`. Check the sign of every axis with a test render first.
4. Print these on every build: contact rows per tick, planted-foot slide, landing curve of the load-carrying
   parts, export comparison (`kit.check_export`), as the example does. Also build your own version of the four
   Blockbench checks (exposed faces, seams, jank, cubes pushed through; bind pose as the baseline, every tick) and
   print them. Definitions, units and limits: the check table in `tools/anim-clip/README.md`. The controller runs the
   Blockbench checks on your export; yours are there so that you do not hand in what they will reject.

## Weight and physics
<Mass class. Ground contact every frame. Who leads, who follows and by how many ticks. Arrive, sink a little, stay:
no rebound. What the tail and head do. The lead's rulings on this clip.>

## Deliver
`blend/<clip>.blend`, `<clip>_mcblend.json`, your build script, whole-clip sheets from three views, every-tick
sheets of the fast parts (whole clip: every fourth frame; fast parts: every frame), `handin.md` with the beat plan,
the check lists, the SHA-256 of your mcblend export (the builder export; the controller's final file gets its own),
the faults you can still see (frame, view, size), what you did not
verify, and one honest line against the reference.
If a tool will not run, write NEEDS_CONTEXT with the exact error at the top of `handin.md` and stop. Do not stop
for a pixel-level measurement: small ground sink is fine (lead, 2026-12-04).
```
