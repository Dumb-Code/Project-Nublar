# Verdicts, group B: client model rendering, shaders, client mixins, core graphics and math (Astemir Re-Lib 1.5.3)

Plan read: `docs/plan/engineering-backlog.md` on `m1/fossil-to-egg` (line numbers below), `docs/plan/feature-specs.md`, `docs/codebase-analysis.md` 12.8, the old report. Vanilla 26.2 checked through the minecraft-modding tools: `SoundEngine.calculatePitch` clamps pitch to 0.5-2.0 (line 456); `EntityHitboxDebugRenderer` draws parts only for `EnderDragon`.

Plan context: Nublar renders dinosaurs, blocks and items with GeckoLib 5.5.8 (D412), and adds its own code layers through one bone updater (F2.3 procedural layers, D333, D403). It has no own shaders and no post-processing (D355). Riding is R04 (D487), with "one seat point per species as a model locator" as reference (backlog 8949). Player-body animation and worn gear stayed out in the 12.8 study.

| ID | Verdict | Plan link | Lands in | Why |
|---|---|---|---|---|
| B-001 | not a fit | 12.8 "left out" (worn gear) | — | Attachable container on every living entity, for armour and item overlays; nothing in the plan needs it. |
| B-002 to B-007 | not a fit | — | — | Custom left-click combat actions, hold-to-repeat and dig hooks for weapon items; Nublar adds no melee weapons. |
| B-008 | improves plan | backlog 4327-4333 (sounds with growth) | F2.1 part A (M2) | The plan scales footstep pitch from 2.5 (hatchling) to 1.0, but vanilla 26.2 `SoundEngine.calculatePitch` clamps every pitch to 0.5-2.0, so pitches above 2.0 (and jitter on top) play the same. Cap the scale at 2.0, or give young footsteps their own higher files; do not copy Astemir's pitch mixin. |
| B-009, B-010 | later | D487; backlog 8946-8951 | R04 (Release 1) | Camera that follows a seat bone and keeps its view in front third person: reference for the riding design. |
| B-011 | later | D487; backlog 8949 | R04 (Release 1) | A rider stays drawn while its mount is visible, even when its own box is culled; check it when riding is designed. |
| B-012 to B-014 | later | D487; backlog 8949 | R04 (Release 1) | Render a rider at a bone anchor, undo the dispatch offset, hide its shadow: the seat-on-a-bone reference. |
| B-015 | improves plan | backlog 4347-4359 (section parts) | F2.1 part B (M2) | F3+B must draw the section part boxes on both loaders. Vanilla 26.2 `EntityHitboxDebugRenderer` draws parts only for `EnderDragon`, so the Fabric part class shows nothing without a hook. Hide the non-pickable parent box there, as Astemir does. Write a small Nublar hook; NeoForge `PartEntity` needs a check too. |
| B-016 | not a fit | D355 | — | Custom biome fog mixin. |
| B-017 | in plan | D324 | F2.3 (M2) | The shake level updates per frame from the render delta, as any camera effect does. |
| B-018 | not a fit | — | — | FOV hook; no FOV effect is planned. |
| B-019 | later | D487; pilot decision 2 (rider never hurts its mount) | R04 (Release 1) | A rider's crosshair should pass through its own mount's section parts; it goes with the answered "a rider never hurts their mount" rule when riding is designed. |
| B-020 | in plan | D324; backlog 5203 | F2.3 (M2) | Shake applied to the view matrix after hurt bob, never to the player's yaw or pitch. |
| B-021 | improves plan | D324; backlog 5199 | F2.3 (M2) | Apply the camera shake to the first-person hand at about 35 %, so the held item does not hang still while the world shakes. Copy-and-adapt the idea into Nublar's shake hook. |
| B-022 | not a fit | D355 | — | World render wrapper for post-processing. |
| B-023, B-024 | not a fit | D355 | — | Bloom flush before tooltips and GUI depth capture. |
| B-025 to B-029 | not a fit | D494, D727 | — | First-person attachables, arm animation, item replacement and attack-strength scale; GeckoLib's animated item renderer covers the planned tablet model (D727). |
| B-030, B-031 | not a fit | D355, D491 | — | Depth capture and lightmap boost for coloured light. |
| B-032 | not a fit | 12.8 "left out" | — | Attachable layer on every vanilla living renderer. |
| B-033 | later | D487 | R04 (Release 1) | Head angles of a rider on a bone anchor; riding reference. |
| B-034 to B-041 | not a fit | 12.8 "left out" (clips on the player's body) | — | Vanilla model bridge: ModelPart registry, overrides, cape and elytra follow, armour and held-item replacement. Nothing planned animates vanilla models. |
| B-042 | not a fit | D412 | — | Model manager with pluggable formats; GeckoLib loads Nublar's `.geo.json` models. |
| B-043 | not a fit | — | — | Batcher config of the own renderer. |
| B-044, B-045 | not a fit | — | — | Bone bindings to vanilla body parts and their Molang query. |
| B-046 to B-053 | not a fit | D412 | — | `.astemirmodel` format, cube and mesh geometry, bake rules and bone bounds; GeckoLib covers the Blockbench model. |
| B-054 to B-071 | not a fit | D355, D412 | — | glTF loading, materials, skinning, toon shading, outline pass and GPU renderer; Nublar models are Blockbench GeckoLib models and it has no own shaders. |
| B-072 to B-080 | not a fit | D412 | — | Render context and colour, light, overlay, shadow and texture components; GeckoLib's renderer and vanilla `LivingEntityRenderer` (hurt overlay, shadow radius) do the same. |
| B-081 to B-088 | not a fit | D494 | — | Base layer, attachable and item layers, hand item fixes and first-person placement; GeckoLib render layers and its item-in-hand layer cover held items. |
| B-089 | not a fit | backlog 6021 (leashed leader) | — | Custom leash rope for library models; vanilla `Leashable` rendering draws the lead on a GeckoLib entity. |
| B-090 | in plan | backlog 5055 (draws twice in one frame) | F2.3 (M2) | Updating the animation state once per frame even if drawn twice is the plan's layer rule. |
| B-091, B-092 | not a fit | D412 | — | Entity and block-entity renderers of the library; GeckoLib has both. |
| B-093 | not a fit | — | — | Billboard root for sprite-like model entities. |
| B-094 | in plan | backlog 5246 | F2.3 (M2) | Bone-tip trails on attack swings are the planned air trail (bake picks the tip corner). |
| B-095 | improves plan | backlog 5246, 5222 | F2.3 (M2) | Stop an air trail when its animal was not drawn for more than 2 ticks or is removed, so no stale strip resumes when it comes back into view. Same task line as A-115. |
| B-096 | in plan | backlog 5246 | F2.3 (M2) | Trail points in world space from the lerped position. |
| B-097 | in plan | D339, D500; backlog 5223 | F2.3 (M2) | Particles at model points from clip events are the mouth points and effect bones of D339 and D500. |
| B-098 | in plan | backlog 4327-4333 | F2.1 part A (M2) | Voice pitch from growth; the hatchling uses its own sounds. |
| B-099 | in plan | backlog 4452-4457 (clip events) | F2.1 part B (M2) | Timed sound and particle events in the clip file are GeckoLib keyframe events. |
| B-100 to B-115 | not a fit | D494, D727 | — | Attachable registry, builder, Molang variables, bindings, sockets, systems and world transforms for items and armour on models; GeckoLib covers the planned animated tablet, and no dinosaur wears gear in the plan. |
| B-116 to B-126 | not a fit | 12.8 "left out" | — | Vanilla model bridge and overlay rig: animate vanilla entities with library clips. |
| B-127 | not a fit | D412 | — | Model texture handle with missing-texture fallback; GeckoLib's. |
| B-128 to B-135, B-137 to B-166 | not a fit | D355 | — | Built-in shaders, uniform buffer, shader manager, post-process blackboard, domains, stages, depth capture, GL state snapshot, pass config, post render types, buffer routing, bloom, coloured light, distortion, glTF and mesh passes, screen effect and trail passes, framebuffers, fullscreen triangle, target pool, GPU buffers, instancing, vertex formats, std140 and the GLSL preprocessor. |
| B-136 | in plan | D412 | M0.P2 (M0) | Shader time that wraps and freezes while paused: the float-time precision trap D412 fixes by pinning GeckoLib 5.5.8. |
| B-167 to B-169 | not a fit | — | — | Atlas packer; vanilla stitches every Nublar atlas. |
| B-170 to B-172 | not a fit | backlog 4226 | — | Float box, Arvo box transform and transform holder; the culling box is built from the core and part boxes with vanilla `AABB`. |
| B-173 | improves plan | D485; backlog 5310 (decal draw) | F2.3 (M2) | Wound decal quads on a mirrored (negative-scale) cube need the normal matrix with the determinant sign, or the decal lights dark from the wrong side. The plan mirrors the piece but says nothing of its normal; add it to the one-quad prototype test. Copy-and-adapt the formula. |
| B-174 to B-176 | not a fit | — | — | Constants, fast trig and integer helpers; vanilla `Mth` covers them. |
| B-177, B-178 | in plan | D416; backlog 5072 (yaw wrap) | F2.3 (M2) | Lerp, smoothstep and short-way angle wrap are already plan rules (per-tick state blended by partial tick; yaw error wraps to −180..180). |
| B-179, B-180 | in plan | D427; backlog 5011 | F2.3 (M2) | Keyframe Bezier and Catmull-Rom solve: D427 compares GeckoLib smooth keys with Blockbench before any curve code. |
| B-181 to B-183 | not a fit | — | — | Slerp, ray-box test and tolerance helpers; JOML and vanilla `AABB.clip` cover them. |
| B-184 | not a fit | backlog 5095 (entity-id phase) | — | Positional hash; Nublar phases by entity id. |
| B-185 to B-192 | not a fit | — | — | Easing set with a data codec; GeckoLib's `EasingType` covers the Blockbench easings, and Nublar's few code eases (blink sweep) are one line each. |
| B-193 to B-196 | not a fit | D324 | — | Simplex, fractal and Voronoi noise; vanilla `SimplexNoise` and `PerlinNoise` give the D324 shake noise. |
| B-197, B-198, B-200 | not a fit | D416 | — | Tick plus partial-tick animated floats; the plan's per-tick state rule does the same with no helper library. |
| B-199 | not a fit | backlog 5068, 5078 | — | Naive per-tick spring; the plan uses exact critically damped springs set by half-life, which are better. |
| B-201 to B-209 | not a fit | D412 | — | Molang compiler, semantics, math and easing functions and context; Nublar plays fixed GeckoLib clips, and GeckoLib has its own Molang. Trap noted: Astemir's `&&` and `||` do not short-circuit. |

## Summary, group B

209 rows.

| Verdict | Count |
|---|---|
| in plan | 13 |
| improves plan | 5 |
| decision | 0 |
| later | 8 |
| waits for art | 0 |
| not a fit | 183 |
| plumbing | 0 |

Improves-plan rows, best first:

1. B-008: the plan's 2.5 footstep pitch for hatchlings is clamped to 2.0 by vanilla 26.2; cap the scale at 2.0 or use own files.
2. B-015: F3+B shows Nublar section parts on both loaders (vanilla draws parts only for the Ender Dragon).
3. B-173: wound decals on mirrored cubes need the determinant-signed normal.
4. B-021: shake the first-person hand at about 35 %.
5. B-095: stop an air trail when its animal goes undrawn for 2 ticks.

## Old research

Same sources and terms as group A.

| ID | Old research | Where |
|---|---|---|
| B-008 | missed | — (no note on vanilla's pitch clamp) |
| B-015 | mentioned | notes 04 line 274 and 09 line 240 describe Archie's F3+B part boxes; not taken |
| B-021 | missed | — |
| B-095 | missed | — |
| B-173 | missed | — |

Counts, group B (5 rows): covered 0, mentioned 1, missed 4.
