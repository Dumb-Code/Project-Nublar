# F2.4 check: render cost, notices and counts, config, acceptance inventory (2026-12-23)

Code: worktree f2.4, `d120d628`. `J/` = `common/src/main/java/net/dumbcode/projectnublar/`, `DR` = `J/client/renderer/DinosaurRenderer.java`, `CGT/` = `fabric/src/main/java/net/dumbcode/projectnublar/clientgametest/`.
GeckoLib 5.5.8: no sources jar in the cache, so the Fabric jar was decompiled (Vineflower). Line numbers "GL" are of that decompile. The render and animation classes are byte-equal in the NeoForge jar. Vanilla 26.2 lines are from the minecraft-modding MCP.
Nothing was run: no Gradle, no game, no frame time.

## 0. The four answers that change the plan

1. **A frame can be skipped, but not as written.** With one shared baked model, an animal that only skips its bone work shows the **bind pose**, never another animal's pose. So a skipped frame must draw the animal's own **kept pose**.
2. **`applyAnimationControllers` is a legal override point.** It is a public default method of `GeoRendererInternals`, with no `@Internal` and no `@NonExtendable`. The fallback "pause far controllers" is not needed.
3. **"Right pose in the first frame back" (audit 637) fails with a bone sample alone.** GeckoLib starts a blend from the old pose in exactly that frame.
4. **30 and 60 fps cannot be proven on Xvfb** (software drawing) and on no developer PC as an absolute. Pass, vertex, bake and sample counts can be proven there. The fps lines need a GPU run plus an allowed difference in the task plan (section 5).

## 1. Scope: render cost, line by line

### 1.1 Frame skip. State: missing, buildable with changes. Tag xhigh
How GeckoLib works per frame:
- Extraction, each drawn frame: `fillRenderState` (`@NonExtendable`, GL GeoRendererInternals:69-83) calls `AnimationProcessor.extractControllerStates`. It moves the **clip clock** and finds the keyframes of each bone (AnimationController:264-326, AnimationPoint.createNext).
- Drawing: `RenderPassInfo.create` registers two bone updaters, `renderer::applyAnimationControllers`, then `renderer::adjustModelBonesForRender` (RenderPassInfo:190-200). They run once per animal per draw, at the first pass (`DeferredCache`). All later passes of that animal use the same snapshots.
- `renderPosed` puts the snapshots into the shared bones (`bone.frameSnapshot`), draws, and sets them back to null in `finally` (RenderPassInfo:148-188). `CuboidGeoBone` and `prepMatrixForBone` read null as rest.

So the clock already goes on without bone work. The skip is an override in `DinosaurRenderer`:
- `addRenderData` (it has the entity) decides "sample or keep", once per frame, and puts the decision and the animal's pose store in tickets.
- `applyAnimationControllers`: on "sample", call super and copy each touched bone (9 floats) to the store. On "keep", write the store into new snapshots.
- `adjustModelBonesForRender` stays per frame: crest hiding, and the sway while it is on.

**Traps to put in the plan:**
- Never put a kept `BoneSnapshot` object into `bone.frameSnapshot`. `compileBoneUpdates` lists only the snapshots it made itself (RenderPassInfo:203-223), so nobody would clear it. **Then** other animals would show this animal's pose. Copy values through `snapshots.get(name)`.
- The store belongs to one `BakedGeoModel`. Another model (gender, skin set, F3+T) forces a sample.
- The store is a field of the client entity (scope line "per-animal render data"), not a static map.
- Screen previews are at 0,0,0 and far from the camera, so they would skip. They need a "display animal" flag: always sample. `LegacyEntityPreview:90` makes their state. The carcass (`CarcassRenderer:81`) stands still, either way is fine.
- A second extraction or a shader pack's second submission in one frame must reuse the decision of that frame.

What it saves: only the 9 value look-ups per bone and controller. State extraction, the keyframe search, the snapshots and every vertex stay.

### 1.2 Can BD-8's rule be built as written? Partly
- `(count + id) mod (skip + 1) == 0`: yes. I found no frame counter in `net.minecraft.client` (searched frameCount, frameIndex, currentFrame, frameId). Add one client counter. The bake needs a frame-start hook too: NeoForge has `RenderFrameEvent.Pre`; the Fabric tests use `LevelExtractionEvents`.
- BD-8 counts per animal, the scope counts for the client. Take the **client** counter: the same number finds "was out of view" (`lastFrame != frame - 1`).
- "The clip clock and events advance every tick": **not true today.** GeckoLib's clock moves only for an animal that is drawn. No F2.4 line needs it. Leave it to the later clip packages (the F2.1A hand-back says the same about step sounds).
- Rounding is not in the plan. Use floor.
- The skip counts **frames**, not time: skip 3 gives 15 poses per second at 60 fps and 7.5 at 30 fps. Acceptable as a start value; say it in the task.

### 1.3 The size rule
"Half the largest box side" with F2.1's adult boxes (`correctedBaseBox()`), floor, no margin:

| Species | Box | One step per | Skip at 32 / 48 / 64 / 96 blocks |
| --- | --- | --- | --- |
| Velociraptor | 0.67 × 2.1 | 21 blocks | 1 / 2 / 3 / 4 |
| Gallimimus | 1.2 × 2.6 | 26 | 1 / 1 / 2 / 3 |
| Triceratops | 1.45 × 3.0 | 30 | 1 / 1 / 2 / 3 |
| Dilophosaurus | 0.94 × 3.01 | 30 | 1 / 1 / 2 / 3 |
| Tyrannosaurus | 1.56 × 4.0 | 40 | 0 / 1 / 1 / 2 |
| Brachiosaurus | 2.37 × 12.43 | 124 | 0 / 0 / 0 / 0 |

- "50 to 75 % fewer evaluations at 32 to 96 blocks" holds for the small four. It is 0 to 67 % for the Tyrannosaurus and 0 for the Brachiosaurus. Reword it.
- Use `correctedBaseBox()` × size ratio, **not** the live box. With `size.use_scale_attribute` false the live box comes from `EntityType.sized()` (`Dinosaur.java:838-841`, `adultBox()` :690): 2 × 3 for a Brachiosaurus, so it would stutter from 30 blocks on.
- Vanilla's draw limit at view scale 1 is about 73 blocks (Velociraptor), 107 (Gallimimus), 126 (Triceratops), 152 (Tyrannosaurus). At 12 chunks it is × 1.5.

### 1.4 Margin of 4 blocks (D803). Missing. Tag high
BD-8's `band()` function is right: pure, one per animal. A first sample or a jump of over 16 blocks takes the band with no margin. No distance margin exists in the client today. Key `detail.added_gap_blocks`.

### 1.5 The 32-block line (audit 187). State: only the sway exists. Tag high
- **Code motion today = `IdleSway` only** (`DR:379-387`, 6 bones, at most 3 degrees). Head look is off for every species (`DR:58-59`). No blink exists: the eyelid layer shows while the animal rests (`CommonClientClass.java:54-56`).
- Head look, blink, tail lag and bounce are F2.11, which comes **after** F2.4. F2.11 has the same 32-block line in its own list (backlog 5937).
- F2.4 builds one shared "near" flag with the margin and stops the sway with it. Fade the sway over a few ticks; a hard stop is a jump of up to 3 degrees.

### 1.6 Seen distance (audit 185). Missing, easy. Tag high
- `Minecraft.gameRenderer.mainCamera().getFov()` (public, Camera:319). It holds the spyglass: the player's modifier 0.1 (`AbstractClientPlayer:109`), eased per tick and by the partial tick (Camera:160-174, `calculateFov`). 70 × 0.1 = 7, as in the acceptance line. `hudFov` is fixed at 70: do not use it.
- `Minecraft.renderFrame` calls `gameRenderer.update` (:1299, sets it) before `gameRenderer.extract` (:1304, reads the entities), so the value is this frame's.
- Distance: `state.distanceToCameraSq` is set by vanilla before `addRenderData`. No new object.
- Rule: `real × min(1, fov / 70)`. A sprint or a wide setting (over 70) never makes it larger. A player with a setting of 30 always gets 0.43 × the distance: correct by the rule.
- Put it in one small pure class: F2.9 and F2.11 read it too.

### 1.7 Out of view (audit 637). Missing; the scope line is not enough. Tag xhigh
- An animal out of view is not extracted, so its clock stands. In the first frame back GeckoLib adds the whole gap. A looping clip wraps once, which is fine.
- If the state changed meanwhile, the handler sets a new clip in that frame. `initializeNewAnimation` starts it at time 0 with a blend **from the old pose** (AnimationController:329-349; `RestartableAnimationController.setAnimation` keeps the from-point). The first frame shows the old pose at 100 %. This is the fault that the audit names.
- Add: after a gap, end the blend at once (move the timeline past its first stage and drop the from-point, in `RestartableAnimationController.checkControllerState`, which the mod overrides already). For a held one-shot (`dead`, sit, get up) also set the clip time to the time since the state began; `deathTime` exists for the death clip.

### 1.8 Two controllers. Partly. Tag medium
Three are registered (`Dinosaur.java:532-552`): `movement`, `dino_controller` and the empty `dino_secondary_Controller`, which always returns STOP. Delete the third with `animationPredicateAmbient`. It costs one `Actor` and one handler call per animal per frame.

### 1.9 D299, small cubes. Counted again; do not build it
No side over 2 px, with cube and bone `inflate`:

| Model | Cubes | Small | Bones with only small cubes |
| --- | --- | --- | --- |
| Gallimimus | 66 | **18** | 18 |
| Triceratops | 98 | 1 (2 without inflate) | 1 |
| Brachiosaurus | 61 | 2 | 2 |
| Dilophosaurus | 105 | 2 | 2 |
| Tyrannosaurus female / male | 88 / 93 | 0 / 2 | 0 / 2 |
| Velociraptor | 117 | 0 | 0 |

- The plan says 19 of 66, and 0 to 6 of 61 to 111. Today it is 18 of 66, and 0 to 2 of 61 to 117.
- It could be built simply: every small cube sits in a bone of its own, so `snapshot.skipRender(true)` for a bone list made at reload is enough. No model change.
- Saving: 27 % of a Gallimimus's vertices, at most 3 % for the others. The bake removes about 95 % of the same vertices (1.11). The Gallimimus list holds its snout, cheeks and jaw parts.
- D299 has no lead answer and its gate is the BH.1 profile, after M4. **Leave it and its key out of F2.4.**

### 1.10 Render types. Mostly done. Tag high
- Vanilla memoizes the type per texture; `DinoColourLayer:71-72` keeps both types in fields.
- "No core shader" is broken today by `core/dino_recolour` (F1.5). It goes with the bake (audit 809).
- `sortOnUpload` is on the translucent recolour type only (`RecolourRenderTypes.java:58`); the cutout type has none. Done.

### 1.11 "20 Gallimimus on screen", 23 passes: old numbers
- 23 passes, 26 to 28 fps and 138 fps are from 2026-10-08 on 1.20.1 (bake spec, "Problem"). Measure again on 26.2.
- Passes today, read from the layer table: a female draws 1 + 7 tinted × 2 + 4 fixed = **19** (20 at rest), a male 1 + 6 × 2 + 4 = **17** (18 at rest). A coloured see-through layer draws once (D920), a coloured solid one twice.
- 20 females: 19 × 66 cubes × 24 = 30,096 vertices per animal, about 602,000 per frame. Baked: 1,584 per animal, 31,680 per frame.

### 1.12 Garbage per frame, per animal

| Named in the scope | Today |
| --- | --- |
| About 40 `Stream` and `Color` objects | **Gone** (F1.5: `RecolourCache`, `LayerVertexColours`) |
| `Dinosaur.layerColor` | Makes nothing now (`Dinosaur.java:3158`; `DinoData.colourOf` returns the map's value) |
| `IdleSway` | Makes nothing itself. Its caller makes 6 capturing lambdas and 6 `Optional`s (`DR:381-387`) |
| `addRenderData` | `new int[]`, `new boolean[]` (`DR:165-166`), boxed scale (`DR:153`), `Optional` + lambda + `Vec3` + `Vector3f` for the head (`DR:189-192`) |
| Gender and scale "gene lookups twice" | Now field and entity-data reads, not gene lookups. `isMale()` runs 2 times, the scale 2 times. No cost worth a task |

Others: crest hiding 2 lambdas (`DR:373-374`), culling box 2 to 3 `AABB` (`DR:272-274`), the crown's lambda for a leader.
- After the bake both arrays go away; until then keep them on the entity. But `drawSolidBlack` (`DR:206-214`) writes into the array and relies on a **new** one per extraction. Change that first.
- GeckoLib's own objects stay: a render state with its map, one state per controller, a set in each blend, one snapshot, one `Optional` and one lambda per bone. "No garbage" can hold only for Nublar's code. Widen the exception (D343 names only listeners).

### 1.13 `RenderNotices` and `debug.render_counts`. Missing. Tag high
- The nearest existing thing is `CullingMemory.ReportedSpecies` (once per species **sync**, not per resource reload). Fold it into `RenderNotices`.
- Of the listed reasons F2.4 can raise: a missing bone, a bad mask, a bake layer of another size, the culling fallback, `bake_ceiling`, a broken skin set. "Bad keyframe event name" and "missing clip" belong to F2.10 and F2.14. Make the reason an enum that they extend.
- Counting: a `lastSubmittedFrame` field, counted at the renderer's `submit` override (`DR:396`).
- "It changes no render setting" is true by structure: a unit test on the counter is enough.

### 1.14 Config
| Key | State and advice |
| --- | --- |
| `debug.render_counts` false | Missing. New section `debug` |
| `render.bake_cache_size` 32 | Missing. Give it a range, for example 1 to 512 |
| `render.bake_edited_ceiling` 128 | Missing. The spec allows cache size to 512. A config range cannot follow another key: clamp when read |
| `detail.added_gap_blocks` 4 | Missing. Range 0 to 16 |
| `detail.d326_gap_blocks` 4 | **Leave out.** Its only client user is D299; a key that does nothing misleads a player |

Place: `NublarConfig.Client` (`NublarConfig.java:1385`). No `render`, `detail` or `debug` section exists. `NublarConfigTest` checks the key list. Read client keys with the default while the file is not loaded, as `fullSpeciesNames()` does (:587). Tag medium.

### 1.15 Culling
- **Neck beside the screen edge: done** by F2.1. `DR:254-280`, `CullingMemory`, 5 unit tests, and `CGT/CullingClientGameTest.java` `aNeckInViewIsDrawn`.
- Vanilla also asks `isSectionCompiledAndVisible(entity.blockPosition())` (LevelExtractor:250-260). It tests only that the section at the feet is compiled and faded in, not the view.
- **Missing:** `modelBounds()` is one constant per species (`Dinosaur.java:700`). A skin set with its own model (Velociraptor Sorna, Brachiosaurus Sorna) needs its own bounds, and a height override reaches the box only through the size ratio. Tag high, with the render-scale task.

## 2. Faults found in today's code

1. **The clip of a Sequencer preview animal stands still** (from reading and from the bytecode; not run). `LegacyEntityPreview:90` extracts with partial tick 1.0. `AnimationController.checkControllerState` sets the time step to 0 when the partial tick is exactly 1.0. The preview's age does not grow either. So the acceptance line of audit 178 cannot pass until the preview gets a running age and a partial tick below 1.
2. **The render thread writes synced data every frame:** `DINOSAUR_HEAD_POS` (`DR:187-192`, marked `TODO(BUG)`), from the bind-pose pivot, without scale or yaw. One reader is left: the part code of `TyrannosaurusRexEntity.java:127`, through `getHeadBonePos()`. Whether those parts are ever made was not checked; `Dinosaur`'s comment says nothing creates parts yet. Settle that, then delete the write; the body parts of F2.6 need another source.
3. **The base of a Tyrannosaurus and a Velociraptor draws up to three times.** `SpeciesLayers` lists `base` as a tinted row, and `buildLayers` (`DR:220`) adds every row above GeckoLib's base pass. The bake key must not count the base twice.
4. **The shadow factor is 0.6, not 0.75** (section 3, row 5).
5. The two size modes give different live boxes (1.3).

## 3. Contradictions, with proposals

| # | Lines | Proposal |
| --- | --- | --- |
| 1 | "At 28 blocks the head look runs, at 36 it does not": there is no head look before F2.11 | Test the sway here. Move the head-look half to F2.11 |
| 2 | "An animal blinks" (audit 16): the blink is F2.11 (D745) | Test with a resting animal, whose eyelids close today. F2.11 repeats it with a blink |
| 3 | Triceratops "60 blocks away": 60 ÷ 20 ÷ 1.5 = **2.0**, exactly on a line, so the margin makes the result depend on the way it came | Test at 52 blocks (skip 1) and at 75 (skip 2) |
| 4 | "Its part count on the server is the same": no part count by distance exists; that is F2.6 | A true but empty check. Move it to F2.6, or assert that the server never reads the seen distance (a structure test) |
| 5 | Shadow: 0.75 × box width. Code: a fixed radius of 0.6 × the **drawn body** (`dinosaurs/*Renderer.java:11`), shown to the lead before D1009 ("Yes, like vanilla, growing with the animal") | 0.75 is a start value of a newer audit line: build it from `correctedBaseBox().width()` × ratio: 0.5, 0.7, 0.9, 1.09, 1.17, 1.78. That way it is the same in both size modes; the live box is not. Largest change: Gallimimus 0.4 to 0.9 |
| 6 | "Vanilla's own limits for size and distance stay", and the shadow scene at growth 0 | Vanilla ends the shadow at 16 blocks from the camera: place the camera nearer |
| 7 | BD-8's per-animal counter and the scope's frame count | The client counter (1.2) |
| 8 | "138 fps today", "23 passes", "19 of 66", "about 40 allocations", "the Velociraptor registry draws base only" | All out of date. Replace them (1.9, 1.11, 1.12) |
| 9 | "No core shader" and today's `dino_recolour` | True only after the bake covers every species. Make the removal the last bake task |
| 10 | "Do D299 only if the BH.1 profile shows it" and a config key for it now | No key, no code (1.9) |

## 4. Acceptance inventory

U = unit test, S = server GameTest, C = client GameTest, A = asset test (a unit test over the files). "Scene n" is defined below.
Two existing helpers decide much: `RestartableAnimationControllerTest` already builds GeckoLib models, controllers and snapshots **without a game**, so pose rules are unit tests. `CGT/DrawnAnimal`, `DrawnFrames` and `DinosaurPasses` capture passes, vertices, colours and shadow radii, so counts need no GPU.

| Line | Kind | Note |
| --- | --- | --- |
| Two T. rex differ, both loaders | U + Scene 1 | Client scenes are Fabric only. NeoForge: the same common code, plus the lead's look |
| Each set, both genders, every layer; no byte copies | **A** | Scene 1 draws one sheet for the judges |
| Velociraptor and Triceratops draw every layer; one horn set | U (partly there) | Pass list in Scene 1 |
| Dilophosaurus herd of 10 above a baseline | Counts in Scene 5 | fps: section 5 |
| Triceratops about 3 blocks | S for the box, Scene 1 for the drawn height | `DrawnAnimal.top()` |
| 20 baked Gallimimus, 30 and 60 fps | Counts in Scene 5 | fps: section 5 |
| Neck draws with the body off screen | **Done** | Run `CullingClientGameTest` again |
| Glow pass only masked bones; bad mask logs once | U | Mask scan and bone choice are pure |
| Neck bend, no gap at the throat | U | No model has the bend before F2.9; test the rotation copy |
| Coverage audit, no stray texels | A | |
| Desert and badlands Velociraptor; 20 male Sorna clones; badlands Gallimimus | U + S | Seeded roll; no client |
| C3, 100 skins | U for the policy, S for `colours_edited`, Scene 4 for the slots | |
| Variant height 1.1, box, both modes, broken override | U + S; drawn height in Scene 1 | |
| Equal drawn colours nudged to 3.5 | U | |
| Resource pack lacks a file; 0 look-ups per frame | U for the resolver; Scene 4 for the counter | |
| `/reload` rebakes one species | U for the revision; Scene 4 | |
| No static map keyed by entity | U (ArchUnit) | The field's generic type tells the key: `Entity`, `UUID`, `Integer`, and fastutil int maps |
| 100 notices log 1 line; counts change no setting | U | |
| Shadow radius, 3 growths, both modes | U for the rule + Scene 3 | `DrawnAnimal` records shadow radii |
| Eyes dark, body marks lit (audit 16) | Scene 2 + U | At rest, not a blink |
| Eyeshine at 6, none at 7; noon, midnight, lamp | U for the rule, S for the light values, one pair in Scene 2 | |
| Brachiosaurus head in stone; dark cave | U for "the brightest of three" + Scene 2 | |
| No mask, then a reload adds one; opaque black texel | A + Scene 2 | |
| Glowing outline, visible and invisible, one pass | Scene 2 | Count passes with `renderType.isOutline()` |
| Preview: female to male clip (audit 178) | U for the restart + Scene 1 | Blocked by fault 1 |
| Seen distance (audit 185) | **U**; one real spyglass frame in Scene 3 | |
| Frame skip exact; walk goes on (audit 187) | **U** + Scene 3 | |
| One picture taken away (audit 231) | A | On a copy of the file list |
| Bake key (audit 376) | U | |
| Baked = layered; yellow stays yellow (audit 399) | U | Reference: the blend maths of the bake spec with `LayerTint` |
| Growth makes no new bake (audit 401) | U for the key + Scene 4 for the counter | |
| Present pose after looking away (audit 637) | **U** (gap, new clip, first frame) + Scene 3 | |
| No `dino_recolour` left; same colours (audit 809) | U + Scene 1 | `DinosaurRecolourClientGameTest` and the Iris test need new expectations; never just delete them |

### Five scenes
1. **Looks.** Two T. rex, a sheet of sets, horns, a Triceratops beside a 3-block mark, the 1.1 variant, the preview switch.
2. **Light and glow.** Night and noon, light 6 and 7, resting eyes with body marks, head in stone, mask added by a reload, outline behind a wall.
3. **Distance.** A Triceratops at 52 and 75 blocks for 60 frames, the sway at 28 and 36, a spyglass, look away and back at 90 blocks, shadows near the camera.
4. **Bake cache.** 100 unedited, 100 edited + 50, 140 edited, growth with one bake, a reload of one species, the look-up counter.
5. **Herd counts.** 20 Gallimimus and 10 Dilophosaurus. Counts always; the timed part is opt-in (section 5).

Notes for Xvfb:
- Every limit in the scenes is in frames or counts, so slow software frames do not break them. Give waits in frames **and** a time limit.
- Scene 4 holds up to 128 textures of 4 MB, 512 MB. With software drawing that is main memory: run it alone.
- To see "bones change only in sampled frames", read the drawn frames (`DrawnFrames`). A test that extracts the animal itself moves its clip.
- Test-only hooks needed: bakes made, evictions, slot per animal, samples per frame, resource look-ups.

## 5. The frame-rate lines

**What "minimum PC" means (D284, `docs/performance-baseline.md`).** Minimum: 4 cores, 8 GB RAM, Vulkan 1.3 GPU with 2 GB, 1080p, Fast, 30 fps. Recommended: 16 GB, 6 GB GPU, 1080p, Fancy, 60 fps. Never the lead's PC. A gate is checked by **difference**: the same world with and without the content, on one PC, against an allowed difference that the task plan states.

**Proven on Xvfb (Scene 5), exact:**
- Passes per baked Gallimimus: 1 (today 17 to 20). Plus 1 glow or outline pass only when it applies.
- Vertices per herd frame: 31,680 for 20 (today about 602,000).
- At most one bake per frame; 0 when nothing changes.
- Bone samples per frame: 20 animals at 60 blocks (skip 2) give about 20 ÷ 3.
- Allocated bytes of the render thread over N extractions and draws, before and after, as a report. Hard check: no `Stream` or `Optional` in the listed Nublar methods (ArchUnit). The JFR recording in `MachineCostClientGameTest` can name who allocates.

**Not proven on Xvfb:** any fps value, texture upload cost, fill rate.

**Where fps is measured:** on a Windows PC with a GPU, in the shared round, through `run_on_hidden_desktop.py`, by the rule in run-package. Harness: `CGT/MachineCostClientGameTest.java` (opt-in; 1080p, 12 chunks, no V-Sync, five windows of 20 s, `FrameClock` :899, JFR per case). The F1.7 and F1.8 cost scenes reuse its clock. Add a third pair of cases, not a new harness. It must drop a reading at tick pace, as F1.8 does (`TICK_PACE_FPS`).
Cases: empty view; 20 Gallimimus with layers off; the same baked; the same layered (before the bake lands). `DebugFlags.skipDinoColourLayers` gives layers off.

**Proposed allowed difference (start values for the task plan):**
1. Baked costs at most 15 % more frame time than layers off (the bake spec's own goal). It is a ratio, so it does not depend on whose PC it is.
2. The herd adds at most 4.9 ms to the tester's 85 fps frame, the yardstick of F1.4b: 11.8 + 4.9 = 16.7 ms, 60 fps.

Neither proves 30 fps on a real minimum PC. Only a reading on such a PC does. Say so in the hand-back.

**The Sequencer card** (+0.67 to +0.69 ms, limit +0.62): the case exists in the same harness. Run it again after the bake.

## 6. Technical choices I recommend

- One pure class for seen distance, `band()` and the skip step; F2.9 and F2.11 use it.
- Override `applyAnimationControllers`; keep a float pose per animal; never touch `frameSnapshot` for writing.
- One client frame counter with a frame-start hook on each loader, shared by the bake, the skip and the counts.
- Size from `correctedBaseBox()` × size ratio for the skip and the shadow.
- After a gap of one frame or more: sample, and end the running blend.
- Delete the third controller, and the head-position write once its Tyrannosaurus reader is settled.
- Order: bake first, frame skip after it. The bake removes about 95 % of the vertices; the gain of the skip should be measured on the baked herd.
- No D299 code and no key.

Effort: seen distance and bands high; frame skip and pose store xhigh; first frame back xhigh; notices and counts high; config medium; allocation cleanup high; cost cases high.

## 7. Questions for a player or server owner
None. The open D299 needs no answer now: its own gate is a later profile.

## 8. Not verified
- No frame time, no allocation measure, no run on either loader.
- Fault 1 comes from code only. Nobody looked at the preview in the game for it.
- The Iris path, and how often a shader pack submits an animal.
- The exact Fabric event for a frame start.
- Whether the tester's PC of 85 fps is near the recommended tier.
