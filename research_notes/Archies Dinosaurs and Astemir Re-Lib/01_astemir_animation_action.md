# Astemir Re-Lib 1.2.988: animation runtime, animation graph, actions, procedural modules

Source: decompiled, Mojang-mapped Astemir Re-Lib 1.2.988 (Fabric 1.21.1). Usage examples: Archie's Dinosaurs
(`LushsaurClient`, `LushsaurEntity`). Package prefix `com.astemir.astemirlib.re` is left out below.

Nublar side checked: GeckoLib 5.5.6 (NeoForge) / 5.5.5 (Fabric), SmartBrainLib 2.0.3, MC 26.2;
`entity/dinosaur/animation/*` (DinoAnimator, MovementGait, RestartableAnimationController, DinoOneShots,
IdleSway); `docs/plan/engineering-backlog.md` "Scope: procedural layers (D333)" (lines about 4040-4111),
F2.1 part B leg IK (about 3492-3583), D335, D341, D346, D397, D403, D416.

Verdict words: COVERED = GeckoLib / SBL / vanilla / loader has it, or Nublar has it in code or in an approved
plan item. TAKE = a real gap. LEAVE = not useful for Nublar.

---

## 1. Model and animation runtime

**Purpose:** load a custom model file, bake it, evaluate keyframe tracks into a per-bone pose buffer, compute
bone matrices, and draw pre-baked vertex arrays.

### Key classes

| Class | Role |
| --- | --- |
| `client.model.AstemirModelManager` | Reload listener. Registry of models. Owns the one shared `Molang` instance. |
| `client.model.AstemirModelLoader#reload`, `#readAstemirModel` | Reads `.astemirmodel` files off-thread, uploads textures on the render thread. |
| `client.model.AstemirModel` | Bones, locators, animations, render layers. `bake()` packs geometry. |
| `client.model.core.animation.Animation`, `AnimationTrack`, `AnimationChannel`, `keyframe.Keyframe` | Clip data and sampling. |
| `client.model.core.animation.BoneState` (+ `BoneState.Buffer`) | Local pose of one bone: translation, quaternion rotation, scale, visibility, attachment, global-rotation factor, step flags. |
| `client.model.core.system.TransformSystem`, `AbstractModelSystem`, `ModelSystem` | Per-instance runtime: tick at 20 Hz, update per frame, compute world bone transforms. |
| `client.model.core.system.module.*` | Pluggable modules: `AnimatorModule`, `PhysicsModule`, `LegSolverModule`, `VirtualAnimatorModule`. |
| `client.model.render.pipeline.QueuedModelVertexBatcher`, `VertexPacker` | CPU skinning of baked float arrays into the `BufferBuilder`. |
| `client.model.render.renderer.AstemirEntityRenderer` | Vanilla `EntityRenderer` that drives the system. |

### File format

- Not Bedrock geo. One binary file per model: header `ASTEMIR-MODEL-1`, a count of embedded PNG textures
  (little-endian lengths), then one JSON blob (`AstemirModelLoader#readAstemirModel`).
- JSON: `texture_width/height`, `bones[]` (name, parent, pivot, rotation, `mirror_bone`, cubes with per-face UV,
  `inflate`), `locators[]`, `animations[]`. The root bone must be named `Model$Root`.
- Animation JSON per bone: channels `position`, `rotation`, `scale`, `showing` (visibility), `attachment`
  (re-parent to another bone). Each key has `time`, `interpolation` (LINEAR, CATMULLROM, BEZIER, STEP),
  `easing`, `pre`/`post` or `value` (Molang allowed), Bezier handles `bezier_left_time/value`,
  `bezier_right_time/value`. Track flag `rotation_global`. Optional `effects` (sound, particle, timeline).
- Bones are sorted parent-first and get int ids. Clips bind bone names to ids once at bake (`Animation#bake`).

### Data flow

1. `AstemirModelManager.registerModel(id, layerLoader)` at client init.
2. Reload: background thread parses file, `bake()` packs each cube into a `float[]` (8 floats per vertex:
   pos, uv, normal); render thread uploads textures and builds render layers.
3. First render of an entity: `EntityExtension#getOrCreateTransformSystem` (mixin field on `Entity`) builds the
   per-entity `ModelSystem` and calls the listener to add modules and root operations.
4. Client entity tick (mixin `MixinEntity#tick`, `MixinLivingEntity`): `system.tick()` steps every module
   (graph weights, clip clocks, physics, leg rays) at 20 Hz.
5. Render: `AstemirEntityRenderer#render` calls `system.update(entity, partialTick)`: fill
   `AnimationState` (yaw, head yaw, ground speed, sneaking, ...), push Molang queries, run modules into
   `finalBuffer`, then `flushPose` (parent-first bone matrices, locators), then `lateUpdate` (events, leg
   offsets; a module that changes the pose calls `flushPose` again).
6. `AstemirModel#render` → layers → each bone's baked array is multiplied by its matrix and written in bulk.

### Numbers

| Value | Where |
| --- | --- |
| Model unit 1/16 (`DEFAULT_MODEL_SCALE = 0.0625`) | `AstemirModel` |
| Rotation unit: degrees in file, × π/180 at load (`AnimationChannel.ROTATION`) | |
| Root lift +0.015 blocks | `TransformSystem#applyRootOperations` |
| System discarded after 120 rendered frames unseen; "active" = seen within 1 frame | `TransformSystem#shouldBeDiscarded`, `#isActive` |
| Vertex scratch buffer starts at 8192 floats, doubles | `QueuedModelVertexBatcher` |
| Weight epsilon 1e-4 everywhere | `Weight.EPSILON` |

### Design ideas worth noting

- **Non-uniform Catmull-Rom** (`core.math.AMath#catmullRomNonUniform`): tangents are scaled by the real key
  spacing (Hermite form with `(p2-p0)/(t2-t0) * dt`). Ends get mirrored phantom keys.
- **Additive pose = delta from rest**: `BoneState#add` computes `conj(restRotation) * rotation` before it adds,
  so a bone's model rotation is never added twice.
- **Step-aware blending**: when either pose has a STEP key on a channel, a blend snaps at t ≥ 0.5 instead of
  lerping (`BoneState#lerp`, step flags 1/2/4).
- **Attachment channel**: a keyframe can re-parent a bone to another bone for a time span
  (`TransformSystem#evaluateBone` follows `attachmentId`, with a cycle guard via evaluation-session counters).
- **Global rotation channel**: a bone can drop its parents' rotation by a factor (slerp toward the root
  rotation) — for example a head that stays level while the body pitches (`TransformSystem#applyBoneTransform`).
- **Runtime mirroring**: `mirror_bone` pairs let one clip play mirrored (negate X translation, Y and Z rotation,
  swap bones) (`AnimationChannel`, `ClipNode.Definition#mirror`).
- **Pre-baked geometry**: no per-cube PoseStack push/pop; one matrix per bone, unrolled multiply.

### Weaknesses and bugs

- `AnimationTrack` stores keys in `TreeMap<Float, Keyframe>`; every sample does `floorEntry`/`higherEntry`/
  `lowerEntry` with float boxing (allocation and log n per channel per bone per frame).
- `AnimationTrack#applyChannel` takes the interpolation for the step flag from the first key only.
- `AMath#safeSlerp` flips to the short path only when `cosom < -0.4`; between -0.4 and 0 it slerps the long way.
- System lifetime is counted in rendered frames (120), so it depends on frame rate, not time.
- Off-screen entities still tick their graph until discarded; events queued in tick are only handled when
  rendered (`AnimatorModule#lateUpdate`).
- Keyframe Molang has no constant folding: a plain number key is still a lambda call times a multiplier lambda.

### Performance

- Per frame: no allocation in the pose path (temp buffers from a per-system pool, `AbstractModelSystem#getTempStateBuffer`),
  except the TreeMap boxing above.
- CPU vertex transform of all baked vertices per frame per entity; bulk write path for `BufferBuilder`.

---

## 2. Animation graph

**Purpose:** combine clips by code-built node trees with weights, masks, layers and state machines.
Authored in Java only (builder `Definition` objects); there is no data file for graphs.

### Key classes (`client.model.core.animation.node`)

| Node | What it does |
| --- | --- |
| `ClipNode` | Plays one clip. Clock from a `ProgressEvaluator` (`LinearEvaluator`, `ActionEvaluator`, `WalkEvaluator`, `ItemUseEvaluator`, or a locomotion phase). Options: `loop()`, `keepPhaseOnZeroWeight()`, `mirror(...)`, `events(...)`, `startAt(...)`. |
| `BlendNode` | Lerp first → second by a weight, optional bone mask. |
| `LayerNode` | Second over first: OVERRIDE (lerp), ADD (delta from rest), SUB. Weight × child weight. Optional mask. |
| `TransitionNode` | Cross-fade from the last node, or from a frozen pose snapshot if a fade is interrupted. |
| `state.StateMachineNode`, `state.State` | Ordered states; the first state whose condition is true wins. Per-state enter time, previous state's exit time, easing. |
| `BlendSpace2DNode` | N samples at (x, y); weights by inverse squared distance. |
| `modifier.ModifierNode`, `modifier.Modifier` | Procedural per-bone changes after the child (look-at, lean, sway, scale, ...). |
| `EmptyNode` | Identity, weight 0. |
| `Weight` | Weight sources: constant, condition, smoothed (`ChasingFloat`), inverted, product, sum (`combine`), `onlyIf`. |
| `core.BoneMask` | Name predicates: exact, exclude, prefix, suffix, contains, regex, and/or/negate. Resolved to int id arrays at build. |

### Data flow

1. Client listener builds a `Definition` tree and `AnimatorModule#setRoot` instantiates it once per entity.
2. Tick: `root.tick(1.0)`. Each node passes the **effective weight** down. A `ClipNode` with weight ≤ 1e-4
   resets (default) and fires no events; otherwise it advances its clock and scans its event track.
3. Weights and transition progress keep `prev`/`current` and are lerped by partial tick.
4. Frame: `root.update(pt, finalBuffer)`; nodes that mix get a pooled temp buffer, sample the second child, and
   lerp/add only masked bone ids.
5. `TransitionNode` captures the last output pose every frame; on an interrupted fade it fades from that snapshot.
6. Modules after the animator (physics, leg solver) write on top; `lateUpdate` handles queued events.

Usage in Archie's Dinosaurs (`LushsaurClient#buildRootState`): idle base → locomotion state machine layered by
walk weight → action state machine layered by the sum of action weights → full-body state machine layered by
the sum of its action weights → `ModifierNode` with `lookAtOrganic` on `head` and visibility toggles.

### Numbers

| Value | Where |
| --- | --- |
| Transition progress +0.05 s per tick (times in seconds) | `TransitionNode#tick` |
| Snapshot valid for at most 1 tick old (`MAX_SNAPSHOT_AGE_TICKS = 1`) | `TransitionNode` |
| Archie's transition times 0.1-0.5 s; default easing SINE_IN / SINE_OUT | `LushsaurClient` |
| `Weight.ONE_MINUS_EPSILON = 0.9999` short-cuts a full blend | `Weight` |
| BlendSpace exact-hit radius² 1e-4 | `BlendSpace2DNode#calculateWeights` |

### Design ideas

- Effective-weight ticking: a clip that does not show does not advance or fire events.
- Interrupt-safe cross-fade from a pose snapshot.
- Action weight drives both the layer weight and (through `ActionEvaluator`) the clip clock, so one object
  controls a one-shot's fade and timing.

### Weaknesses

- Graph is code only; no tooling, no debug view.
- `BlendSpace2DNode` inverse-distance weights never give a sample full weight between samples; it is not a
  triangulated blend space.
- `Modifier.Procedural.lookAtOrganic` keeps state inside the modifier object; a `Definition` shared across
  entities would share that state (Archie's builds one per entity, so it works there).
- `BlendNode#tick` ticks the first child with `weight * (1 - alpha)`, so a full-weight second child resets the
  first child's clock (default `resetOnZeroWeight`): a hidden walk restarts from frame 0 when it shows again
  unless `keepPhaseOnZeroWeight()` is set.

---

## 3. Action system (`common.action`)

**Purpose:** a server-authoritative one-shot "action" that holds the gameplay timeline (damage ticks, sounds)
and the animation envelope (fade in, sustain, fade out) in one object that exists on both sides.

### Key classes

| Class | Role |
| --- | --- |
| `ActionType` | Registered id (ResourceLocation) + sequential int id for the network. |
| `ActionState` | Length, fade-in ticks, fade-out ticks, phase IDLE/FADE_IN/SUSTAIN/FADE_OUT, progress, weight, speed, `exitTime`, `holdOnLastFrame`, `forcePlay`, `condition`, `onStart`, `onTick(tick)`, `onFinish`. |
| `SyncedActionHolder` | Interface on an entity or block entity: map type → state, `playActionSynced`, `tickActionStates`, late-join sync. |
| `ActionSequence` | Chain of actions and timed tasks. |
| `common.network.PacketActionState` | SYNC (target kind, target id, action int id, tick offset, hand) and RELOAD. |
| `client.model.core.animation.evaluator.ActionEvaluator` | Clip clock = `ActionState#getTime(pt)`. |
| `common.world.entity.ai.AdvancedGoal`, `SimpleGoal` | Vanilla `Goal` with cooldown and chance. |

### Lifecycle

1. Entity builds its `ActionState`s in `setupActionStates()` (both sides). Example: bite = 0.7917 s, fade in
   0.1 s, fade out 0.4 s, `exitTime(0.5)`, `onTick(tick == 8 → damage)`.
2. Server AI calls `playActionSynced(action)`: `play()` checks `condition` and IDLE (or `forcePlay`), then sends
   SYNC with tick offset 0 to all trackers.
3. Client handler calls `playForce(hand, tickOffset)`. `START_TRACKING` (Fabric `EntityTrackingEvents`) sends
   every active action with its current tick, so a late viewer joins mid-clip.
4. Both sides call `tick()` each game tick: `progress += speed`; every integer tick passed is dispatched to
   `onTick` (catch-up loop, never skips at speed > 1); `onFinish` once at the end; weight steps
   `1/fadeTicks × speed`; at `exitTime` the phase goes to FADE_OUT before the clip end; a failed `condition`
   forces FADE_OUT at speed ≥ 1.
5. Client graph: `ClipNode.of("bite", action)` uses the action clock; `action.weight()` is the layer weight;
   `action::isActive` is the state condition.
6. Player-initiated actions: client `playActionToServer` plays locally and sends C2S; server replays and
   broadcasts.

### Numbers

| Value | Where |
| --- | --- |
| Seconds → ticks: `round(s × 20)`, length ≥ 1 tick | `ActionState` constructor |
| `getTime(pt) = lerp(prevProgress, progress) / 20` | `ActionState#getTime` |
| Eased weight: ease-in curve in FADE_IN, `1 − easeOut(1 − w)` in FADE_OUT | `ActionState#getEasedWeight` |

### Design ideas

- One envelope object for timing and blending, readable on both sides (no separate client timer).
- `exitTime`: the fade-out starts before the clip ends, so the blend finishes as the clip finishes.
- Late-join sync with the elapsed tick.
- Speed-aware tick dispatch that cannot skip a gameplay tick.

### Weaknesses and bugs

- **C2S trust gap:** `AstemirLib.PacketHandler#handlePacket` checks the target id only for `ENTITY`. For
  `BLOCK_ENTITY` any client can play any action on any block entity by position, with no distance check
  (`Level#getBlockEntity` may also load the chunk).
- `ActionType` int ids depend on registration order; client and server must register in the same order.
  `ActionType#equals` compares ids with `==`.
- No STOP packet: a server-side `stop()` is not sent; clients run out the clip on their own.
- `ActionSequence.TaskStep#ticks` is never reset, so a re-used sequence finishes its task steps at once.
- Gameplay hit ticks are hard-coded numbers in Java (`tick == 8`), not taken from the clip.

---

## 4. Virtual animators (`client.model.virtual`, `VirtualAnimatorModule`)

**Purpose:** play Astemir clips on **vanilla** models (the player `HumanoidModel`), not on Astemir models. It is
not IK, not look-at and not tail physics.

- A hidden skeleton (`assets/astemirlib_re/models/virtual/player.astemirmodel`, `player_slim`) mirrors vanilla
  part names. `VirtualModelManager` registers holders per `EntityType` and loads `.astemiranim` files.
- `VirtualAnimatorModule#loadAnimationTree` stacks registered nodes by priority as `LayerNode`s; `lateUpdate`
  decodes each animated bone's world matrix back into the vanilla `ModelPart` (via mixin `ModelPartExtension`)
  with separate position and rotation weights, modes OVERRIDE or HYBRID.
- `VirtualHumanoidAdjustment`: fades out the animation on an arm that vanilla needs (swing, item use, arm pose):
  +0.35 per tick in, −0.2 per tick out; crouch fade +0.35/−0.25 per tick; crouch offsets 4.2 px (head) and
  3.2 px (body) ÷ 16.
- Used for item and combat animations on players.

---

## 5. Molang and tween/easing (`core.math`)

### Molang (`core.math.molang.Molang`, `EvaluationContext`, `Expression`)

- Hand-written recursive-descent parser → tree of lambdas and records. Supports arithmetic, comparisons,
  `&&`/`||`/`!`, ternary, `??`, assignment to `v.`/`t.`, sequences with `;`, string literals as pooled int ids.
- Names resolve at **compile** time to int ids per namespace (query, variable, temp); evaluation reads flat
  `float[]` arrays (start 32, grow ×2). No map lookups at run time.
- Values are **pushed**: the system writes `q.ground_speed`, `q.anim_time`, and so on, into the context before
  sampling (`AbstractModelSystem#evaluateMolang`, `ClipNode#update`).
- Dynamic variables are lazy expressions with a recursion guard.
- Functions: Bedrock `math.*` set (trig in degrees), `math.die_roll*`, `math.triangle_wave`, all
  `math.ease_*` (Back 1.70158, Bounce 7.5625, Elastic 1.0/0.3).
- Weak points: no constant folding; one global Molang instance shared by all models (ids grow globally);
  `math.random` uses `ThreadLocalRandom` (not deterministic per entity).

### Easing (`core.math.Easing`)

- Simple enum set plus data-driven parametric types by `id`: Back, Bezier, Bounce, Elastic, Spring
  (`1 − cos(t·bounces·π)·e^(−t·damping)`, defaults 4.5 / 6.0), Step (5), Wiggle (amplitude 0.2, frequency 7),
  Custom (piecewise points). Instances are interned in a pool.
- Keyframe Bezier: Newton solve of the time curve, 5 iterations, numeric derivative step 0.001 (`AMath#bezier`).

### Tween utilities (`core.math.tween`, `core.math.LerpedFloat`)

| Class | Rule (per 20 Hz tick, read with partial tick) |
| --- | --- |
| `ChasingFloat` | `v += (target − v) × step` (default step 0.1). |
| `SpringFloat` | `vel = (vel + (target − v) × k) × damping; v += vel`. |
| `TweenFloat` | Eased 0→1 progress; re-target starts from the current value. |
| `LerpedFloat#stepExp(tau, target, cutoff)` | `k = 1 − e^(−0.05/tau)`: time-constant smoothing in seconds. `LocomotionController#smoothing(share)` converts a per-tick share: `tau = −0.05 / ln(1 − share)`. |

---

## 6. Locomotion, procedural modules, world physics

### Locomotion drivers (`common.world.entity`)

Two generations exist; Archie's uses the older one.

**`EntityLocomotion` (older, used by Archie's):** per client tick from position delta.

- Smoothed signed speed (backward when the move direction is > 90° from body yaw), `responsiveness` 0.1 per tick.
- Turn in place counts as speed: `(|turnSpeed| − 1.5°/tick) × turnFactor 0.012`.
- `walkPos` accumulates `min(visualSpeed, minSpeed)`: the walk clip clock is distance, not time.
- `runPos` accumulates `visualSpeed × minSpeed/maxSpeed`.
- Walk weight `visualSpeed / minSpeed`; run weight ramps from `transitionLimit` to `maxSpeed`.
- Defaults: `minSpeed = maxSpeed = 0.15` blocks/tick; vertical 0.05 / 0.5.
- Local movement vector in body space feeds the tail physics.

**`locomotion.LocomotionController` + `GaitChannel` + `Gait` + `DirectionLatch` (newer):**

- Channels WALK, RUN, SWIM, FLY, VERTICAL, each with a `LocomotionSource` (ground, swim, flight, vertical).
- `Gait(enter, full, exit, blocksPerCycle, turnDriven)`: weight ramps from `enter` to `full` and uses `exit`
  once active (hysteresis); `active` when weight > 0.5.
- Phase = accumulated distance; `GaitChannel#evaluator(clipSeconds)` gives clip time
  `phase × clipSeconds / blocksPerCycle` (stride-matched).
- Smoothing by time constant, default 0.25 s.
- `DirectionLatch`: forward if the cosine to body forward is > cos 75° (0.2588), backward if < −0.2588; a change
  needs 2 ticks (1 tick when turning is free).

`client.model.core.animation.evaluator.WalkEvaluator` (vanilla `WalkAnimationState` position × 0.25 = blocks)
saturates at 0.25 blocks/tick because vanilla caps the walk speed input at 1.

### Procedural modules

**`PhysicsModule` (tail, ropes, antennae):**

- One chain = an anchor joint + one joint per bone.
- Each tick per joint:
  - gravity −0.04 × decay^depth;
  - inertia: `−localMovement × 0.4`;
  - turn: `turnSpeed(rad) × 0.08`;
  - spring `0.2 × (parent + restOffset − pos)`;
  - damping × 0.8;
  - integrate;
  - optional rigid length constraint that removes the radial velocity.
- Render: joint positions are lerped by partial tick; bone yaw and pitch come from the joint-to-joint vector,
  relative to the parent's angle.
- Rotation axes per bone: X, Y, Z, XY, XZ, YZ.
- Snap to rest on the first tick or an anchor jump > 16 blocks (256 squared).
- Archie's tail values: rest offset (0, 0.15, 1), gravity −0.03, stiffness 0.15, inertia (0, 0.4).
- All joints share one `restOffset` (a straight rest line).
- `Supplier<Float>` boxing each tick.

**`LegSolverModule` (foot planting, not IK):**

- Per foot: up to 5 downward block rays (centre + 4 at `footRadius`) from `y + range + 0.25` with length
  `2·range + 0.5`, against solid non-air blocks.
- Leg height = clamp(groundY − entityY, ±range), lerped 0.25 per tick.
- Root bone drops by the lowest leg offset. Each leg bone is translated by `(legHeight − bodyOffset)`: a
  translation only, no knee bend.
- Active only on ground, not in water, not riding.
- Reads the locator transform from the last frame during the tick, so it lags one frame and needs the entity to
  be rendered.

**Root operations (`client.model.CommonRootOperations`):**

- `SmoothBodyRotation(speed)`: lerps the body yaw. Archie's uses 0.3.
- `RollOnRotation(maxRoll, intensity, speed)`: rolls by body turn speed. Archie's uses 15°, 0.8, 0.2.
- `PitchOnSlope(maxPitch, speed)`: pitch = `clamp(dy/dxz, ±1) × maxPitch`, lerped.
- Others: SHAKING, DEATH_FLIP, GRUMM, SLEEPING.

**Procedural modifiers (`Modifier.Procedural`):**

- `lookAtOrganic(entity, maxDegPerTick, damping, maxYaw, maxPitch)`: Archie's uses 10, 0.1, 45, 65 on the head.
- `speedLean`, `sneakOffset`, `torsoFollow`, `turnBanking`, `tailDrag`.
- `hurtTilt`: pitch × hurtTime/10.
- `bobbing`: sin of limb swing.
- `breathing`: sin, only when still.
- `landSquash`.

### `common.world.physics`

- Allocation-light block ray march (Amanatides-Woo DDA) and entity rays (`Raycast`).
- Sphere/AABB tests (`CollisionHelper`).
- **Bone-precise ray hits:** `Raycast#rayCastBone` tests posed bone AABBs from the client `TransformSystem`.
  It is client only. Item combat uses it.
- Feeds animation only through `LegSolverModule` rays. There is no multipart entity system here.

---

## 7. Fit check against Nublar

What Nublar already has or has planned, so most Astemir ideas are covered:

- **Code today:**
  - Two GeckoLib controllers. `DinoAnimator.movement`: stride-matched rate, hold 8 ticks, run hysteresis.
    `DinoAnimator.main`: priority list.
  - `RestartableAnimationController`: restart, blend from rest, hand-over from the other controller's pose,
    blend to rest on stop.
  - `IdleSway`: additive breathing.
  - Server one-shots through the synced byte `Dinosaur.ONE_SHOT` (`DinoOneShots`, `OneShotState`).
- **Approved plan (D333 layer table, D403 layer runner):**
  - head overlay with rest-correct additive (D341, AZ2);
  - breathing damper;
  - footfall bounce (D347);
  - server body pose (D380);
  - CHAOS FABRIK leg IK with a block-top sampler (D381, D393);
  - neck and tail bend;
  - head look with a damped spring and a neck weight curve;
  - neck reach;
  - tail lag with chain springs and keep-out (AZ3, AZ4);
  - restart rule (D397, 16-block jump);
  - control bones (D348);
  - distance tiers;
  - one input rule (D416);
  - hit tick from a `hit` marker in each attack clip (D335);
  - turn lean after Beta (D337);
  - a standing animal steps as it turns (D346).

Measured on Nublar clips (`assets/projectnublar/geckolib/animations/entity/*.animation.json`):

- Nearly every key uses `catmullrom`. There are 0 Bezier keys.
- Share of interior keys whose two neighbour gaps differ by more than 2×:

  | Species | Share |
  | --- | --- |
  | Velociraptor | 23 % |
  | Triceratops | 21 % |
  | Brachiosaurus | 17 % |
  | Gallimimus | 9 % |
  | Dilophosaurus | 7 % |
  | T. rex | 1 % |

GeckoLib 5.5.6 `EasingType.CatmullRomEasing#getPointOnSpline(delta, p0, p1, p2, p3)` is the uniform form: it gets
no key times. So at those keys GeckoLib's curve overshoots or undershoots compared with a time-correct spline.
Whether this shows in game is not checked.

### TAKE specs (build in Nublar code on GeckoLib; no new dependency)

1. **Time-correct Catmull-Rom (M).**
   - GeckoLib registers easings by name with `putIfAbsent`, so `catmullrom` cannot be replaced at run time.
   - Option A: register a new easing (for example `catmullrom_t`) whose `modifyKeyframes` stores the two
     neighbour values and their times. Its `apply` uses
     `m1 = (p2 − p0)/(t2 − t0)·dt` and `m2 = (p3 − p1)/(t3 − t1)·dt` with Hermite bases, and mirrors phantom
     keys at the ends (as `AMath#catmullRomNonUniform`).
   - The clip bake renames the easing in shipped clips. Source clips stay as the artist made them.
   - Option B: the bake resamples uneven catmullrom spans to even spacing.
   - Gate: first render a few uneven spans both ways and let the lead judge whether the difference is visible.
     If it is not visible, drop this item.
2. **One-shot start tick for late viewers (S).**
   - `Dinosaur.ONE_SHOT` carries only the action id. A player who starts tracking mid-action sees the clip from
     frame 0, and the server clears it before that client's clip ends.
   - Spec: sync the start game time (or ticks elapsed) with the id. The client starts the clip at
     `now − start`, as `SyncedActionHolder#sendSyncActionStateToClient` does with its tick offset.
   - Not observed in game; check with two clients before building.
3. **Early blend-out ("exit time") for one-shots (S), only if a gap exists.**
   - `ActionState#exitTime` starts the fade before the clip end, so the blend ends with the clip and no frozen
     last frame shows.
   - I did not check whether a Nublar PLAY_ONCE clip holds its last frame during the 5-tick main transition.
     Check `DinoAnimator` and `RestartableAnimationController` first.
   - If it holds, end the server countdown `transitionTicks` early, or start the next state's blend that much
     earlier.
4. **Speed-safe gameplay tick dispatch (S), only if one-shot speed ever scales.**
   - `ActionState#tick` dispatches every integer tick that progress passes, so a hit tick is never skipped when
     speed > 1.
   - Nublar's D335 hit tick comes from a clip marker. If a clip's play speed ever changes (age, stamina,
     limp), compare the marker against the passed range `(prev, now]`, not with `==`.
5. **Gate clip events by blend weight (S), check first.**
   - Astemir fires a clip's events only while its effective weight > 1e-4, and scans crossings with loop wrap
     (at most 4 per tick).
   - I did not check whether GeckoLib 5.5.6 fires sound and particle keyframes of a clip that is fading out.
     If it does, Nublar footstep markers can play twice in a walk → idle blend.
   - Spec: the Nublar sound handler skips a marker when its controller is in a blend-out.

---

## Ideas

| idea | where in Astemir | verdict | Nublar counterpart or gap | effort |
| --- | --- | --- | --- | --- |
| Custom binary model file with embedded PNGs | `AstemirModelLoader#readAstemirModel` | LEAVE | GeckoLib `.geo.json` + Blockbench plugin 4.2.5 is the pipeline | - |
| Pre-baked per-bone vertex arrays, CPU skinning | `ModelBone#bake`, `QueuedModelVertexBatcher` | LEAVE | Would fork GeckoLib 5's render path | - |
| Locators (named points on bones) | `ModelLocator`, `TransformSystem#updateLocators` | COVERED | GeckoLib `RenderPassInfo#addBonePositionListener`; plan D343 effects from bone positions | - |
| Time-correct (non-uniform) Catmull-Rom | `AMath#catmullRomNonUniform`, `Keyframe#interpolate` | TAKE | GeckoLib 5.5.6 catmullrom is uniform; 1-23 % of Nublar keys are unevenly spaced. Visual check first | M |
| Bezier keyframe interpolation | `AMath#bezier` | LEAVE | No Nublar clip has a Bezier key | - |
| Step-aware blending (snap at t ≥ 0.5) | `BoneState#lerp` step flags | LEAVE | Minor; Nublar clips are catmullrom | - |
| Additive = delta from rest rotation | `BoneState#add` | COVERED | Plan: head overlay, rest rotation never added twice (D341, D403 AZ2) | - |
| Bone masks by name and regex | `core.BoneMask` | COVERED | Plan: one bone map per species; each layer has a bone list | - |
| Attachment channel (keyed re-parent) | `AnimationTrack#applyAttachmentChannel`, `TransformSystem#evaluateBone` | LEAVE | No planned feature carries an object from bone to bone; GeckoLib has no such channel | - |
| Global-rotation channel (head ignores body pitch) | `TransformSystem#applyBoneTransform` | LEAVE | Head look and body pose layers set head angles in code; no clip asks for it | - |
| Runtime mirrored clips | `AnimationChannel`, `ClipNode.Definition#mirror` | LEAVE | Left and right clips exist (`lookleft`, `lookright`) | - |
| Effective-weight ticking (hidden clip does not advance or fire) | `ClipNode#tick`, `BlendNode#tick` | COVERED | Plan D403: a layer at weight 0 reads and writes nothing; restart after weight 0 | - |
| Interrupt-safe fade from a pose snapshot | `TransitionNode#transitionTo` | COVERED | `RestartableAnimationController` hand-over and GeckoLib blend from the current pose | - |
| Priority state machine, first true condition wins | `StateMachineNode#checkTransitions` | COVERED | `DinoAnimator.main` priority order | - |
| Weight smoothing with separate in and out speeds | `Weight.Definition#smoothed` | COVERED | Plan D403: each layer has a weight and a fade | - |
| 2D blend space (inverse distance²) | `BlendSpace2DNode` | LEAVE | No directional clip sets; walk and run blend is planned (D411) | - |
| Graph authored in code | `AbstractNode.Definition` | COVERED | GeckoLib controllers + `DinoAnimator` | - |
| One action envelope on both sides (length, fades, exit time, hold) | `ActionState` | COVERED | `OneShotState` + synced byte + GeckoLib controller transitions | - |
| Late-join start tick for one-shots | `SyncedActionHolder#sendSyncActionStateToClient`, `FabricALMod` START_TRACKING | TAKE | `Dinosaur.ONE_SHOT` has no start time; a late viewer starts at frame 0. Check with two clients first | S |
| Exit time: blend out before clip end | `ActionState#exitTime` | TAKE | Only if a Nublar one-shot holds its last frame during the 5-tick blend; not checked | S |
| Speed-safe gameplay tick dispatch | `ActionState#tick` catch-up loop | TAKE | Only if one-shot play speed ever changes; D335 hit marker should test a passed range | S |
| Hit ticks hard-coded in Java | `LushsaurEntity#makeActionSet` (`tick == 8`) | COVERED | D335: hit tick from a `hit` marker in each clip, bake fails without it (better) | - |
| Clip events: sound, particle, script | `AnimationEventTrack`, `AnimationEvent.Sound/Particle/Script` | COVERED | GeckoLib sound, particle and custom-instruction keyframe handlers | - |
| Fire events only while the clip shows | `ClipNode#tick` + `AnimationEventTrack#tick` | TAKE | Unknown whether GeckoLib fires markers of a fading clip; check before building | S |
| Event crossing scan with loop wrap, cap 4 per tick | `AnimationEventTrack#tick` | COVERED | GeckoLib keyframe markers | - |
| Action sequence (chain actions and tasks) | `ActionSequence` | COVERED | SBL `SequentialBehaviour` (2.0.3) | - |
| Goal with cooldown and chance | `AdvancedGoal`, `SimpleGoal` | COVERED | SBL `ExtendedBehaviour` cooldown and start conditions; Nublar uses SBL brains | - |
| Client→server action packet | `AstemirLib.PacketHandler` | LEAVE | Dinosaurs are not player-driven this way; note the block-entity trust gap if anyone copies it | - |
| Virtual animators (clips on vanilla player model) | `VirtualAnimatorModule`, `VirtualHumanoidAdjustment` | LEAVE | No planned player animation feature | - |
| Molang compiled to int-indexed arrays, pushed queries | `Molang`, `EvaluationContext` | COVERED | GeckoLib `MathParser`, custom queries and functions | - |
| Data-driven easings (Wiggle, Spring, Step, Custom points) | `Easing` | LEAVE | GeckoLib can register custom easings; artists use Blockbench easings; no ask | - |
| Tween types (chase, spring, tween) with prev/current + partial tick | `core.math.tween.*`, `LerpedFloat` | COVERED | D416 input rule; planned exact springs for tail and head | - |
| Time-constant smoothing `1 − e^(−dt/τ)` | `LerpedFloat#stepExp` | COVERED | `MovementGait.SMOOTHING` per tick (same at fixed 20 Hz) | - |
| Distance-driven leg phase (stride match) | `EntityLocomotion#walkPos`, `GaitChannel#evaluator` | COVERED | `MovementGait` rate = smoothed speed ÷ authored stride | - |
| Gait hysteresis (enter, full, exit) | `Gait#weight` | COVERED | `MovementGait` run hysteresis + 8-tick hold | - |
| Turn on the spot advances the leg phase | `EntityLocomotion` turn deadzone 1.5°/tick × 0.012 | COVERED | Plan D346: a standing animal steps as it turns. Start values to try: deadzone 1.5°/tick, 0.012 blocks per degree | - |
| Backward walk latch (cos 75°, 2-tick hold) | `DirectionLatch` | LEAVE | AI dinosaurs face their travel direction; knockback slides are handled in `DinoAnimator` | - |
| Tail and rope spring chain | `PhysicsModule.PhysicsChain` | COVERED | Plan: tail lag, chain springs, keep-out, D397 reset (same 16-block snap) | - |
| Foot planting by 5 rays per foot, body drop | `LegSolverModule` | COVERED | Plan: CHAOS FABRIK leg IK, block-top sampler (D381), body pose (D380) | - |
| Organic head look (rate-limited, damped, clamped) | `Modifier.Procedural#lookAtOrganic` | COVERED | Plan: head look with damped spring and neck weight curve | - |
| Body roll on turn | `CommonRootOperations.RollOnRotation` | COVERED | Plan D337 turn lean (after Beta) | - |
| Body pitch on slope | `CommonRootOperations.PitchOnSlope` | COVERED | Plan D380 body pose (server, from feet) | - |
| Smoothed body yaw | `CommonRootOperations.SmoothBodyRotation` | COVERED | Vanilla body rotation control + head-rotation speed overrides in the head look item | - |
| Breathing, bobbing, land squash, hurt tilt | `Modifier.Procedural` | COVERED | `IdleSway`, footfall bounce D347, flinch clip in `DinoAnimator` | - |
| Per-entity system created at first render, dropped when unseen | `TransformSystem#shouldBeDiscarded` | COVERED | Plan distance tiers and D397 restart after 10 ticks unseen | - |
| Client ray against posed bone boxes | `Raycast#rayCastBone` | COVERED | F2.1 part B section hitboxes (server parts); client-only bone hits do not suit server combat | - |
