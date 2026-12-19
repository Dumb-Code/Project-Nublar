# Verdicts, group C: common world code, common model code, core model (Astemir Re-Lib 1.5.3)

Plan read: `docs/plan/engineering-backlog.md` on `m1/fossil-to-egg` (line numbers below), `docs/plan/feature-specs.md`, `docs/codebase-analysis.md` 12.8, the old report. Vanilla 26.2 checked through the minecraft-modding tools: `Entity.canBeCollidedWith(Entity)` takes the other entity.

Plan context: F2.1 part B (backlog 4339-4459) builds section parts (NeoForge `PartEntity`, a Fabric part class, IDs `parentId + i + 1` from a reserved block, damage multipliers, one damage event per hit) placed from the rest pose, yaw history and a Gradle bake of the clips; the server never poses GeckoLib models. F2.3 (backlog 5030-5115) layers code motion over GeckoLib clips through one runner. The 12.8 study read Astemir 1.2.988 and took the blend-from-screen-pose rule, gait reference numbers and the turn-lean start values.

| ID | Verdict | Plan link | Lands in | Why |
|---|---|---|---|---|
| C-001, C-002 | not a fit | D412 | — | Rig base class and entity-type rig registry; Nublar's species data and GeckoLib controllers do this. |
| C-003 | plumbing | — | — | Lazy client factory lookup. |
| C-004 | in plan | backlog 4959 | F2.3 (M2) | A failed model load cached and logged once is the plan's "a missing clip logs once per species". |
| C-005 | in plan | backlog 4351, 4396-4408 | F2.1 part B (M2) | Server bone positions per tick come from Nublar's Gradle bake and the rest pose, not a headless skeleton; the plan rules out server GeckoLib posing (backlog 5308). Astemir's headless rig is the costlier way to the same result. |
| C-006 | in plan | backlog 4403 | F2.1 part B (M2) | A rig gap fails the build in Nublar instead of falling back silently to a rest pose. |
| C-007 | in plan | D500; backlog 5226 | F2.3 (M2) | Named points scaled by entity scale are the measured mouth and effect points. |
| C-008, C-009 | not a fit | D412 | — | Headless model and loader by extension; GeckoLib loads the models. |
| C-010 | not a fit | — | — | Mirror bone pairs for mirrored clips; the artist makes each clip (D331). |
| C-011 to C-015 | not a fit | D412 | — | `.astemirmodel` container, JSON top level, bone order, hidden branches and bone fields; GeckoLib's `.geo.json` covers them. |
| C-016 | in plan | D500; backlog 5226 | F2.3 (M2) | Locators: Nublar keeps measured points with offsets in species data, with no model change. |
| C-017 | in plan | backlog 4347-4359 | F2.1 part B (M2) | Hitbox boxes and damage multipliers per part: Nublar sizes its parts from the layout table and the posed model, multipliers head 1.5 to tail 0.5. |
| C-018 | not a fit | D412 | — | Clip JSON of the own format. |
| C-019 | not a fit | D331 | — | Mirrored playback; Nublar plays the artist's clips as made. |
| C-020, C-021 | not a fit | D412 | — | Channels and keyframe format of the own format; GeckoLib's. |
| C-022 | in plan | D427; backlog 5007 | F2.3 (M2) | Non-uniform Catmull-Rom with key times: D427 compares GeckoLib smooth keys with Blockbench first (12.8 covered this). |
| C-023 to C-029 | not a fit | D412 | — | Track rules, attachment channel and glTF skeleton and animation import; GeckoLib and Blockbench. |
| C-030, C-031, C-033 | not a fit | D403 | — | Model system lifecycle, modules and rig callbacks; Nublar's layer runner and GeckoLib controllers. |
| C-032 | in plan | D343; F2.2 render cost | F2.3 (M2) | Pooled bone buffers are the F2.2 "no new object per frame" rule. |
| C-034 | in plan | backlog 5034-5047 | F2.3 (M2) | Ordered root operations are the plan's ordered layer table. |
| C-035, C-036, C-038 | not a fit | — | — | Freeze shake, body and projectile rotation and the Dinnerbone flip; vanilla `LivingEntityRenderer` and GeckoLib's entity renderer already apply them. |
| C-037 | not a fit | backlog 4275 (death and carcass) | — | Vanilla side-flip death; Nublar plays a death clip and leaves a carcass. |
| C-039 | in plan | D380; backlog 4461-4472 | F2.1 part C (M2) | Pitch from the slope of travel; Nublar's body pose from the ground under the feet is the stronger rule. |
| C-040 | later | D337; backlog 4884 | Unassigned backlog (turn lean) | Roll on turning is the D337 turn lean, after Beta; 12.8 already gave its start values. |
| C-041 | in plan | D757 | F2.1 part A (M2) | Eased body yaw is the D757 turn easing. |
| C-042 | not a fit | — | — | Animator with named scripts. |
| C-043 | improves plan | backlog 5054 (fade-out marker check) | F2.3 (M2) | The plan asks whether a fading clip still fires its markers (doubled footsteps in a walk-to-idle blend) but gives no fix. Rule when the check fails: during a crossfade only the dominant (higher-weight) clip fires events; the fading branch ticks muted. Copy-and-adapt the idea into the Nublar event dispatcher. |
| C-044 | in plan | backlog 5065-5076 | F2.3 (M2) | Organic look-at with a speed cap is the head-look spring. |
| C-045 | not a fit | D331, D337 | — | Speed lean, sneak offset, torso follow and banking modifiers; run clips carry the lean, and banking is D337 later. |
| C-046, C-047 | in plan | D411; backlog 4934-4940 | F2.3 (M2) | Clip time from distance walked is the shared gait phase. |
| C-048 | in plan | backlog 4928 | F2.3 (M2) | Ground speed per tick drives walk and run. |
| C-049 | later | D487 | R04 (Release 1) | Rider body yaw that follows the mount within ±85°: riding reference. |
| C-050 | in plan | D412 | M0.P2 (M0) | Block-entity animation time wrapped to avoid float drift: D412's GeckoLib 5.5.8 pin fixes the same trap. |
| C-051 | in plan | D381; backlog 4409-4415 | F2.1 part B (M2) | Foot raycasts with extra corner rays are the 5-point ground sampler; Astemir's stepUp 0.6 and stepDown 1.0 sit under the plan's reach 1.0 and 1.5. |
| C-052 to C-056 | in plan | backlog 5077-5089, 5106 | F2.3 (M2) | Physics chains with per-bone stiffness and off-switches during actions are the tail-lag springs, chain lag, keep-out and strike claim; the plan's exact damped springs replace Verlet. |
| C-057 | in plan | backlog 4928; `MovementGait.tick` | F2.3 (M2) | Window-averaged ground speed: Nublar's `MovementGait` already smooths the ground speed each tick and holds a gait change for a few ticks, with run hysteresis, so walk, run and idle do not flicker. |
| C-058 | in plan | D292 | F2.3 (M2) | Walk and run speeds per species are D292 values; Astemir's 0.15 blocks per tick is a default only. |
| C-059, C-060 | improves plan | D411; backlog 4934-4940 | F2.3 (M2) | The D411 walk-to-run band width is open. Start value from Astemir: band from 1.15 to 1.85 × walk speed, with smoothstep weights; and the idle-to-walk weight rises from 6 % to 70 % of walk speed instead of a hard switch at 0.05. Numbers for the task plan, set in playtest. |
| C-061 | in plan | D753 | F2.3 (M2) | Backing-up plays the walk backward from the synced `REVERSING` flag. |
| C-062 | in plan | D346; backlog 4933 | F2.3 (M2) | Turn on the spot counted as walked distance: 12.8 gave it as the D346 start value; the standing-turn rule uses it. |
| C-063 | in plan | D411 | F2.3 (M2) | Phase from speed over stride, blended walk to run. |
| C-064 | not a fit | — | — | Hand and arm helpers. |
| C-065, C-066 | not a fit | — | — | Goal base with cooldown and chance, and a lambda goal builder; Nublar's AI is SmartBrainLib behaviours. |
| C-067, C-068 | later | D487; backlog 8949 | R04 (Release 1) | A seat on a model bone or locator per passenger index is the reference R04 already names. |
| C-069 to C-074, C-077 | not a fit | — | — | Attaching any entity to another's bone, with cycle checks, UUID repair, collision off and sync packets; Nublar plans no carried entities, and R04 seats can use vanilla passengers. |
| C-075, C-076, C-078 to C-082 | later | D487 | R04 (Release 1) | Rider follows the animated seat, eye and view vectors, nested socket math, camera modes and render cache: riding reference. |
| C-083, C-084 | in plan | backlog 4347-4359 | F2.1 part B (M2) | Boxes bound to bones with damage multipliers are the section parts. |
| C-085 | in plan | backlog 4347 | F2.1 part B (M2) | Part layouts per species from the layout table. |
| C-086 | in plan | backlog 4354 | F2.1 part B (M2) | Consecutive IDs from a reserved block, `parentId + i + 1`, set before tracking. |
| C-087 | in plan | D794; backlog 4360 | F2.1 part B (M2) | A part forwards to the parent once and a strike damages each body once. |
| C-088 | in plan | backlog 4355-4359 | F2.1 part B (M2) | Use and attack forwarded, parts pickable, the parent box not. |
| C-089 | in plan | backlog 4359 | F2.1 part B (M2) | The parent box is not pickable; parts filter environmental damage. |
| C-090 | improves plan | D762; backlog 4382-4392 | F2.1 part B (M2) | The torso parts are solid to a standing player, but the plan never says a part must not collide with its own parent, its sibling parts or the animal's young. Vanilla 26.2 `Entity.canBeCollidedWith(Entity)` takes the other entity, so a part returns false for its own parent and siblings; add a GameTest that a walking T. rex is not blocked by its own back. |
| C-091 | in plan | backlog 4226 | F2.1 part A (M2) | Culling box built from the core and part boxes. |
| C-092 | in plan | backlog 4351 | F2.1 part B (M2) | Parts placed every tick from the pose. |
| C-093 to C-111 | not a fit | D165, D166; 12.8 | — | Territory terrain regions (Voronoi placement, density blending, border warp, aquifer, biome source, surface painter, volume and noise algebra): world generation, left out by the 12.8 study. |
| C-112 | not a fit | D355 | — | Per-biome fog and ambient light registry. |
| C-113, C-114 | not a fit | — | — | Custom item combat action and a simulated melee raycast; Nublar strikes use the baked striking bone (D335). |
| C-115, C-116 | not a fit | backlog 5218 | — | Server-sent particle emitter packets; Nublar runs effects on the client from synced state and clip events, with no packet per effect. |
| C-117 to C-121 | not a fit | BD-33; backlog 4373 | — | Raycast builder, precise block DDA, bone raycast and ray-box maths; vanilla `ClipContext` with the collider shape and the F2.0 loaded-line test do the planned hit and aim lines. |
| C-122 | not a fit | — | — | Sphere-versus-world collision for particles and props. |
| C-123 | in plan | backlog 4393-4395 | F2.1 part B (M2) | Reading entity sections directly is the planned chunk-section part buckets with a `Level.getEntities` mixin. |
| C-124, C-125 | not a fit | backlog 5078 | — | Verlet rope; the plan's exact damped springs do the tails. |
| C-126, C-127 | not a fit | D412 | — | Model, bone, locator and renderable interfaces; GeckoLib's. |
| C-128 | in plan | backlog 5048 | F2.3 (M2) | Bone masks are each layer's bone list. |
| C-129 | in plan | backlog 5107 | F2.3 (M2) | A per-rig bone name map is the plan's one bone map per species. |
| C-130 | not a fit | — | — | Texture flipbook; vanilla `.mcmeta` animation and GeckoLib cover animated textures. Naming trap noted ("fps" is ticks per frame). |
| C-131 to C-133 | not a fit | D412 | — | Vertex layout, transform system core and locator transforms; GeckoLib's. |
| C-134 | in plan | backlog 5222 | F2.3 (M2) | Client state dropped after a time unused is the 100-tick clean-up rule. |
| C-135 to C-137 | not a fit | D412 | — | Animation container, provider and bone pose state of the own engine. |
| C-138 | in plan | D341, D403 AZ2; backlog 5060 | F2.3 (M2) | Additive layers as deltas from the rest pose are the head overlay rule. |
| C-139 | not a fit | — | — | Generic animated weight; layer weights and fades are in the runner. |
| C-140 | improves plan | D753; backlog 4452-4457, 4930 | F2.3 (M2) | The reversed walk (D753) plays on a falling gait clock, but the plan's event rule only covers forward time and loops. Footstep keys (sound, dust, shake) must also fire when clip time runs backward, and a key at tick 0 must fire on the first tick; cap repeat fires per tick (Astemir: 4). Copy-and-adapt the event-window logic. |
| C-141 | improves plan | backlog 5054 | F2.3 (M2) | Muted ticking of a fading branch: same point as C-043. |
| C-142 | not a fit | D412 | — | Clip node of the own engine; GeckoLib controllers play clips. |
| C-143, C-144 | in plan | D411 | F2.3 (M2) | Crossfade and a 1D blend space are the 4-tick crossfade and the walk-to-run blend by speed. |
| C-145 | not a fit | — | — | 2D blend space; no planned motion needs two blend axes. |
| C-146, C-147 | in plan | D341, D403 | F2.3 (M2) | Override and additive layers masked to bones are the head overlay and layer bone lists. |
| C-148 | in plan | D333 | F2.3 (M2) | Modifiers on top of a pose are the code layers. |
| C-149 | not a fit | — | — | Animation state machine; Nublar picks clips from synced pose state and controllers. |
| C-150 | in plan | backlog 5053 | F2.3 (M2) | Crossfade from the pose on screen with capped fading layers (12.8 took this rule). |
| C-151 | in plan | D338, D347 | F2.3 (M2) | Code waves and bob are the breathing sway and footfall bounce. |

## Summary, group C

151 rows.

| Verdict | Count |
|---|---|
| in plan | 48 |
| improves plan | 6 |
| decision | 0 |
| later | 11 |
| waits for art | 0 |
| not a fit | 85 |
| plumbing | 1 |

Improves-plan rows, best first:

1. C-090: section parts must not collide with their own parent or siblings (use `canBeCollidedWith(Entity)`), with a GameTest.
2. C-140: footstep events fire on the reversed walk (D753) and at tick 0.
3. C-043, C-141: during a crossfade only the dominant clip fires events; the fix for the planned doubled-footstep check.
4. C-059, C-060: start values for the open D411 band (1.15 to 1.85 × walk speed) and an idle-to-walk weight ramp.

## Old research

Same sources and terms as group A.

| ID | Old research | Where |
|---|---|---|
| C-043, C-141 | mentioned | the study added the check "does a fading clip still fire its markers" (report 2.3; audit 09 line 27 confirms Astemir fires them); the muted-branch fix was not taken |
| C-059, C-060 | mentioned | note 01 line 298 describes the older run-weight ramp; no band numbers reached D411 |
| C-090 | missed | — |
| C-140 | mentioned | audit 08 line 49 notes that reverse-playback event handling was not established for GeckoLib; no rule followed |

Counts, group C (6 rows): covered 0, mentioned 5, missed 1.
