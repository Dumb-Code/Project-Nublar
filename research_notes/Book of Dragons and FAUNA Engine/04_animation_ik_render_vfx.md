# Animation, inverse kinematics, rendering and effects

FAUNA Engine 1.3 and Book of Dragons 1.4.2, Minecraft 1.21.1. This is a static clean-room reading. I skipped `bookofdragons.core` and licence/key checks. No build, game, external source or timing measurement was used. A declared clip, bone or effect establishes a request by the mod. Successful resolution of a resource or the appearance of an individual dragon in game requires separate evidence.

## 1. System map and execution order

The [class and asset index](#source-index) covers 337 Java files and 49 scoped assets. The [tuning reference](#tuning-reference) gives parser defaults, species overrides and fixed solver/effect values. Nested types appear with their owning file. Java references use the filename in that index, qualified by directory where names collide. Paths beginning `animation_bindings/` and `rigs/` are under `bod/assets/bookofdragons/`. Paths beginning `particles/` and `shaders/core/` are under `fauna/assets/faunaengine/`. All mod source paths are relative to `.cache/mod-research/bod-fauna/`.

1. **Entity state.** The ten dragon entity classes inherit BoD's `DragonBase`, which inherits FAUNA's `FaunaBase`. The latter obtains events, rig and step definitions by binding key, joining body geometry to the binding. Entity tick advances grip and expression state, updates the state context (locally controlled clients evaluate transport, remote clients read synchronized transport, and both drive ready controllers from a snapshot), runs client breath/sleep/swim particles, fires the tick hook, advances vanilla entity state and client eyes, then handles flight effects and swimming wakes. Animation and entity simulation have different clocks. `DragonBase.java:93`, `NightfuryEntity.java:19`, `FaunaBase.java:1992`, `FaunaBase.java:2054`, `FaunaBase.java:2073`, `FaunaBase.java:2770`, `FaunaBase.java:2790`, `FaunaBase.java:2801`, `FaunaBase.java:2817`, `FaunaStateContext.java:31`, `AnimationBindingResolver.java:30`, `FaunaBase.java:2829`, `FaunaBase.java:2874`.
2. **Admission to rendering.** Check entity distance, first-person riding case and expanded frustum box. A visible body enters its species renderer, acquires animator, rig, skeleton, texture and render type, then runs the pre-render, model, layer and final hooks. Actual clip sampling happens here. `FaunaRenderer.java:886`, `FaunaRenderer.java:964`, `SkeletonRenderer.java:100`, `SkeletonRenderer.java:121`, `SkeletonRenderer.java:204`, `NightfuryRenderer.java:10`.
3. **Authored pose.** Set time and movement queries, interpolate controller weights, establish bone masks, mix the locomotion drive, apply ordered controller layers and sound callbacks, then settle unclaimed channels toward rest over 10 ticks. The resulting pose is the input for procedural writes. `FaunaAnimator.java:25`, `FaunaAnimator.java:52`, `FaunaAnimator.java:65`, `FaunaAnimator.java:84`, `FaunaAnimator.java:106`, `ClipAnimator.java:62`, `FaunaAnimator.java:116`.
4. **Procedural pose and constraints.** The dragon template orders size → attitude → extraction → body bank → swim → input witness → leg turn → look → eyes → body → axial chains → wings → limbs → grip → output witness → hitbox. The list is data. The default tick path actually executes the body-relative subset, captures and interpolates the pose, then executes the world-anchored subset in its relative order. Body, axial, wings, limbs, hitbox and output witness belong to the latter. Grip also registers as world-anchored. Chain bend limits run inside the chain solve and joint reach limits inside the leg solve. A repeated pass can replay recorded axis writes. `animation_bindings/templates/dragon.json:rig.passes`, `FaunaProceduralAnimator.java:37`, `FaunaProceduralAnimator.java:142`, `FaunaProceduralAnimator.java:164`, `FaunaProceduralAnimator.java:306`, `RigRunner.java:46`, `RigRunner.java:70`, `FaunaRenderer.java:355`, `AxialChain.java:385`, `LegReach.java:960`.
5. **Draw and extract.** Derive bone transforms/normals and helper matrices. The compiled-model path applies interested per-bone layers and emits model tables. The skeleton path can skin a baked mesh or recurse over bones/cubes. Post-render can draw cached wingtip trails. A client render-stage listener flushes deferred species batches. `BonePalettes.java:41`, `FaunaRenderer.java:374`, `FaunaRenderer.java:443`, `FaunaRenderer.java:493`, `FaunaRenderer.java:525`, `FaunaRenderer.java:1001`, `SpeciesBatches.java:42`.

## 2. Mechanics and species evidence

### Clips, state changes and markers

A dragon can keep walking through a head action, reverse its walk, interrupt a fidget for an attack, or switch to a swimming pose. A species chooses resources and the layer order. BoD registers all ten dragon renderers. Their common playback stack is FAUNA's own runtime. A FAUNA rig file (`.frig`) holds a rig and clip sources, and a model file (`.fmdl`) supplies drawable geometry. The alternative loader converts Bedrock geometry, animation and optional membrane JSON. Geometry uses bones with pivots, parents, cubes and UVs. An extension that resembles a GeckoLib export is insufficient evidence of a GeckoLib playback dependency. `BookOfDragons.java:115`, `DragonBase.java:285`, `FaunaBase.java:1997`, `CompiledFiles.java:18`, `CompiledBodies.java:68`, `CompiledBodies.java:90`, `RigFile.java:19`, `BedrockFiles.java:23`, `BedrockFiles.java:36`, `RigReader.java:36`, `BedrockConverter.java:32`, `FaunaAnimator.java:21`, `FaunaAnimator.java:129`.

- **Binding resolution.** Resolve up to eight distinct ancestor templates. The loader merges named containers recursively, replaces other arrays/values, deletes keys assigned null, filters removed controllers and prunes invalid transition targets. It expands whole-value parameters with their original type, interpolates inline parameters as text, remaps clip aliases, expands swim presets and derives rig-dependent information. The loader caches by binding, falls back to the host default, validates the result and invalidates on reload. Without a compiled inventory the validator can provisionally accept a clip name. Configuration alone cannot establish a playable clip. `BindingSource.java:26`, `BindingSource.java:54`, `BindingSource.java:120`, `BindingSource.java:143`, `BindingSource.java:270`, `BindingSource.java:302`, `BindingSource.java:357`, `BindingSource.java:378`, `BindingSource.java:406`, `AnimationBindingLoader.java:48`, `AnimationBindingLoader.java:97`, `AnimationBindingLoader.java:142`.
- **Locomotion.** The drive samples ground stance and motion, air flight, and water stance. Ordered entries consume fractions of the still-unclaimed weight. A clip's weight combines its medium, group and entry weights. Silent entries can govern stepping without drawing a clip. Default drive rise/fall are 5/8 ticks, smoothing 0 and tempo 1. The template sets ground to 6/10 ticks, smoothing 2, motion rise 4 and stance fall 6. Walking starts at 0.015 blocks/tick. Air uses 5/8, smoothing 3, water 10/10. Dive weight grows with nose pitch above 5° over a 65° range or absolute roll above 45° over 135°, with action gates. Ascending from hover can use horizontal speed <0.01 and upward speed >0.08 blocks/tick. The base wingbeat clock runs at 360°/s. `DriveSpec.java:31`, `Drive.java:172`, `ClipBlend.java:129`, `animation_bindings/templates/dragon.json:rig.drive`.
- **Speed and direction.** For a distance-paced entry, nominal rate is horizontal speed divided by authored blocks/tick, subject to the per-entry cap, with sign reversed for backward play. Other clips use a local clock or a shared, weighted flight phase. Drive time advances by at most four elapsed ticks per evaluation. The gait distance accumulator excludes discontinuities over three blocks and advances once per entity tick. Heading is a wrapped body-yaw difference, with left/right signals beyond ±1.5° per tick. Reverse stepping defaults to a 60° threshold, overridden to 120° in the fallback and Whispering Death. Silent procedural step permission needs at least half the weight and competing visible group weight below half. A clip can request contact handling as soon as its contribution exceeds 0.0001. `DriveStage.java:103`, `Drive.java:344`, `ClipBlend.java:182`, `ClipBlend.java:191`, `ClipBlend.java:228`, `GaitPhase.java:10`, `GaitPhase.java:19`, `AnimSignals.java:170`, `AnimSignals.java:239`, `AnimSignals.java:289`, `GaitSpec.java:31`, `animation_bindings/default.json:steps.gait`, `animation_bindings/whispering_death.json:steps.gait`.
- **Upper layers and interruption.** The template places grip first (weighted, grip-limb mask, four ticks), overlay next (excludes locomotor bones, ten ticks), attack next (override, two ticks), then blink (zero transition). Controllers support an initial state, activation predicate, ordered global transitions, rising edges, state-local transitions, inclusive random dwell, entry cooldown, conditional weighted pools, one-shot, loop and hold. An earlier global transition can interrupt a lower-priority unfinished state. Local transitions are materialized through a map, so the parser gives weaker ordering guarantees there. On a clip change, capture the currently visible transform before new layer writes, move toward frame zero of the incoming clip, then start its clock. A further interruption can use the intermediate pose. Override replaces, weight interpolates, additive offsets add and additive scales multiply. `animation_bindings/templates/dragon.json:layers`, `ControllerMachine.java:28`, `ControllerMachine.java:51`, `ControllerMachine.java:79`, `ControllerMachine.java:101`, `StateSpec.java:123`, `ClipPlayer.java:64`, `ClipPlayer.java:164`, `ClipPlayer.java:189`, `ClipPlayer.java:253`, `ClipPlayer.java:344`.
- **Controller weights.** State predicates combine enum choices, booleans, scalar limits and negation. One layer can suppress another, borrow its speed or resynchronize to a leader restart. Evaluated speed approaches its target by 0.2 of the difference. Default weight rises by 0.1 of the remaining error, falls by 1/20 per tick and zeroes below 0.005. A waking override can snap weight within five ticks. External requests use a one-shot and can reserve the keyed limb chains. Night Fury alone inserts a fidget layer before grip. Its stationary quiet dwell spans 1,200–3,000 ticks, and the selected flourish suppresses overlay. `AnimationPredicate.java:33`, `AnimationPredicate.java:106`, `LayerDriver.java:82`, `LayerDriver.java:124`, `LayerDriver.java:175`, `LayerDriver.java:213`, `LayerDriver.java:237`, `AnimationBindingResolver.java:166`, `animation_bindings/nightfury.json:controllers.fidget`.
- **Clip sampling.** Rotation, translation and scale can each have XYZ tracks. Scalar literals can fill three axes. Keys may have separate incoming and outgoing values, expressions and easing arguments. The reader represents an incoming value 0.001 s before its outgoing key when possible. Seconds become ticks at 20/s. It converts authored degrees to radians and reverses X/Y rotation signs. Missing duration uses the longest track, or an effectively unbounded duration with no timed track. The channel locates the interval by binary search. Curves include linear, step, Catmull–Rom and eased families. `ClipReader.java:44`, `ClipReader.java:64`, `ClipReader.java:92`, `ClipReader.java:127`, `ClipReader.java:164`, `ClipReader.java:225`, `ClipReader.java:257`, `Channel.java:41`, `Channel.java:59`, `Easing.java:78`, `Easing.java:142`.
- **Molang.** The internal evaluator parses expressions, assignments, returns, arithmetic, comparisons, boolean and ternary expressions, and folds constant subexpressions. It normalizes query, variable, temporary and context prefixes. Runtime queries read the bound state snapshot, including boolean signals for enum choices. Unbound names read as zero. Division by zero uses a divisor of one. Unknown callable names or too few inputs fail resolution. The parser has no string, indexed array or structured loop production. Invalid clip expressions report an error and fall back to zero. `Molang.java:103`, `Molang.java:219`, `Molang.java:358`, `Molang.java:499`, `Functions.java:70`, `ClipReader.java:257`. Sine/cosine accept degrees, while inverse trig returns the Java math result in radians. Reusing a forward and inverse expression without a unit conversion can produce a visible error (inferred). `Molang.java:44`, `Molang.java:79`, `Molang.java:157`, `Molang.java:172`, `Molang.java:189`, `AnimQueries.java:17`, `AnimQueries.java:42`, `Expression.java:24`, `Expression.java:70`, `Functions.java:110`, `Functions.java:121`.
- **Sounds and particles have distinct triggers.** The layer player visits timed sound markers once per cycle after reaching their time. A loop/stop check precedes dispatch, so a jump past the end can miss a final marker (inferred). Locomotion-drive sampling has no corresponding sound callback. Named expression events may independently play an available clip, voice, wash or particles. They support cooldown, repeat and linger, with a 6,000-tick expiry. Particle defaults are six, spread 0.35 blocks, rise 0.02 blocks/tick, with named bone positions or entity fallback. The dragon template uses these events on touch, courtship, landing and wall impact. A declared particle on a gameplay event does not establish an authored clip particle marker. `ClipPlayer.java:253`, `ClipPlayer.java:286`, `ClipBlend.java:228`, `EventRow.java:28`, `ExpressionEventClient.java:23`, `ExpressionSchedule.java:41`, `ExpressionSchedule.java:110`, `ExpressionPlayer.java:14`, `animation_bindings/templates/dragon.json:events`.

The default grip states rise toward weight 1 by a factor of 0.3 and decay over eight ticks. The awake quiet overlay dwells 160–360 ticks. Attack state can suppress it. BoD distinguishes a sustained attack breath from a projectile one-shot, independently of the cold breath emitter. `animation_bindings/templates/dragon.json:controllers.grip`, `animation_bindings/templates/dragon.json:controllers.overlay`, `animation_bindings/templates/dragon.json:controllers.attack`, `AttackMotion.java:20`, `FaunaBase.java:3040`.

### Species drive and contact settings

Speeds are blocks per simulation tick, caps are playback multipliers. The fallback is a distinct binding. The swim column selects a template, and the contact column counts configured limb chains. These values describe authored requests. The loaded skeleton must resolve the named bones. `DriveSpec.java:75`, `ClipBlend.java:191`, `BindingSource.java:270`, `LimbRig.java:81`.

| Binding | Walk / run at 1× | Run begins | Walk / run cap | Swim preset | Contact chains | Source |
|---|---:|---:|---:|---|---|---|
| deadly nadder | 0.0875 / 0.375 | 0.22 | 3 / 3 | duck | left leg, right leg | `animation_bindings/deadly_nadder.json:params`, `animation_bindings/deadly_nadder.json:steps.limbs`, `animation_bindings/deadly_nadder.json:rig.swim.preset` |
| default | 0.0575 / 0.2 | 0.18 | 1.8 / 2 | no preset | none | `animation_bindings/default.json:params`, `animation_bindings/default.json:steps.limbs` |
| gronckle | 0.0325 / 0.1275 | 0.18 | 10 / 10 | doggy | front left, front right, back left, back right | `animation_bindings/gronckle.json:params`, `animation_bindings/gronckle.json:steps.limbs`, `animation_bindings/gronckle.json:rig.swim.preset` |
| hideous zippleback | 0.05 / 0.0775 | 0.18 | 10 / 10 | serpent | front left, front right, back left, back right | `animation_bindings/hideous_zippleback.json:params`, `animation_bindings/hideous_zippleback.json:steps.limbs`, `animation_bindings/hideous_zippleback.json:rig.swim.preset` |
| hobgobbler | 0.0175 / 0.105 | 0.16 | 1.8 / 2 | cork | front left, front right, back left, back right | `animation_bindings/hobgobbler.json:params`, `animation_bindings/hobgobbler.json:steps.limbs`, `animation_bindings/hobgobbler.json:rig.swim.preset` |
| monstrous nightmare | 0.0875 / 0.3 | 0.22 | 1.8 / 2 | croc | left wing, right wing, left leg, right leg | `animation_bindings/monstrous_nightmare.json:params`, `animation_bindings/monstrous_nightmare.json:steps.limbs`, `animation_bindings/monstrous_nightmare.json:rig.swim.preset` |
| nightfury | 0.0575 / 0.2 | 0.2 | 4 / 4 | doggy | front left, front right, back left, back right | `animation_bindings/nightfury.json:params`, `animation_bindings/nightfury.json:steps.limbs`, `animation_bindings/nightfury.json:rig.swim.preset` |
| skrill | 0.065 / 0.22 | 0.22 | 1.8 / 2 | thrash | left wing, right wing, left leg, right leg | `animation_bindings/skrill.json:params`, `animation_bindings/skrill.json:steps.limbs`, `animation_bindings/skrill.json:rig.swim.preset` |
| speed stinger | 0.05 / 0.11 | 0.25 | 10 / 10 | wader | left leg, right leg | `animation_bindings/speed_stinger.json:params`, `animation_bindings/speed_stinger.json:steps.limbs`, `animation_bindings/speed_stinger.json:rig.swim.preset` |
| terrible terror | 0.01625 / 0.04875 | 0.15 | 10 / 10 | doggy | front left, front right, back left, back right | `animation_bindings/terrible_terror.json:params`, `animation_bindings/terrible_terror.json:steps.limbs`, `animation_bindings/terrible_terror.json:rig.swim.preset` |
| whispering death | 0.0575 / 0.2 | 0.18 | 1.8 / 2 | serpent | none | `animation_bindings/whispering_death.json:params`, `animation_bindings/whispering_death.json:steps.limbs`, `animation_bindings/whispering_death.json:rig.swim.preset` |

Speed Stinger deletes the air drive and adds event-only call/pounce layers. Nightmare permits the ground drive while climbing and aliases its bucking clips. Zippleback adds an ignition state. Hobgobbler can substitute drool. Whispering Death remaps cautious to idle and retains a reverse clip with an empty limb set. The effective layer set therefore cannot be read from the template alone. `animation_bindings/speed_stinger.json:layers`, `animation_bindings/speed_stinger.json:rig.drive`, `animation_bindings/monstrous_nightmare.json:clips`, `animation_bindings/monstrous_nightmare.json:rig.drive`, `animation_bindings/hideous_zippleback.json:controllers.attack`, `animation_bindings/hobgobbler.json:controllers.attack`, `animation_bindings/whispering_death.json:clips`, `animation_bindings/whispering_death.json:steps.limbs`.

### Feet, body, neck and wings

- **Planted versus swinging foot.** On terrain, a supporting foot can remain at the same contact as the body moves over it. The solver reads the animated foot first. It projects foot motion onto body travel to estimate stance. Near zero speed it has insufficient motion to classify a clip step. At stance share ≥0.5, lift below the default 0.15 blocks, valid support and available reach, the foot can pin. Raising, excessive twist (40°), lost support, overstretch, state change or a gap over two ticks can release it. Standing/procedural steps track distance from the pin, use side/diagonal support and stride timing, then swing toward a leading reachable target. Horizontal travel eases, the shaped arc can peak at 40% of swing, and the destination converges as landing approaches. A moving support supplies its own reference transform. `FootPlant.java:101`, `FootPlant.java:113`, `FootPlant.java:137`, `FootPlant.java:236`, `GaitPlan.java:27`, `GaitPlan.java:105`, `LegReach.java:274`, `LegReach.java:332`, `LegReach.java:426`, `LegReach.java:487`, `FootStep.java:203`, `FootStep.java:242`.
- **Terrain and bending.** Each limb supplies root/mid/foot and optionally another joint, contact zone, vertical bounds and high/low pose overrides. Trace from the current animated chain against the support surface, cap probing under ceilings, and verify an existing pin to within 0.1 block. Solve the two-link hinge analytically by the cosine rule using remembered bend side, cap extension at 98.5% of summed link length and cap the inner angle away from full collapse at 20°. The extra-joint Z leg has an 80° limit. Aim the hip, compensate the intermediate joints and restore the saved foot orientation. Gripping excludes overlapping limbs from ground IK. Two configured limbs on Deadly Nadder both set `reach:false`: a step is possible, but that limb skips terrain reach and support checks gated on it. Whispering Death provides no limbs. Nightmare and Skrill use wings as forefeet with bone-pose overrides. `LimbDef.java:6`, `LegReach.java:310`, `LegReach.java:350`, `LegReach.java:461`, `LegReach.java:847`, `LegReach.java:960`, `LegReach.java:1022`, `HingeLeg.java:9`, `HingeLeg.java:38`, `ZLeg.java:8`, `LimbReachComponent.java:120`, `animation_bindings/deadly_nadder.json:steps.limbs`, `animation_bindings/whispering_death.json:steps.limbs`, `animation_bindings/monstrous_nightmare.json:steps.limbs`, `animation_bindings/skrill.json:steps.limbs`.
- **Gait defaults.** Reverse onset 60°, zone 0.6, stride share 0.85, floor 0.4, stride/step 16/8 ticks, step speed 0.075 blocks/tick, lift share 0.25, lead 4 ticks. Leash/lead/pace factors 2/1/4, trigger/release/turn 6 ticks each, landing rate 0.5. Minimum swing sentinel −1 resolves to 2 ticks standing and 0 striding. Full-lift share 0 disables stride-based lift scaling, landing speed 0, impact multiplier 1 for 4 ticks, clip lift 0.15. Limb vertical defaults +1/−1.5. Night Fury specifies ±4, front/back zones 0.15/0.2, minimum swing 4 ticks and full lift at 0.4 leg length. Nightmare forewing zone 2 and bounds ±8 contrast with Skrill's 0.8 and ±4. The appendix lists the per-binding controls. `GaitSpec.java:7`, `GaitSpec.java:31`, `GaitSpec.java:41`, `GaitSpec.java:66`, `GaitSpec.java:74`, `LimbDef.java:6`, `animation_bindings/nightfury.json:steps`, `animation_bindings/monstrous_nightmare.json:steps.limbs`, `animation_bindings/skrill.json:steps.limbs`.
- **Torso fit and turning.** Players can see the torso pitch, lift or bank while its feet occupy different heights. The attitude solver probes the centre and fore/aft/side supports, extends the forward probe by four ticks of travel, distinguishes ledges and holes, and may reuse probes for under ten ticks if displacement and yaw sweep stay below 0.01 on static support. Default maximum slope 45°, pitch enabled, terrain roll opt-in. The attitude eases 0.35 with a maximum 4° turn per tick. Separate local leg-turn offsets decay independently per side; dead zone 0.8°, template strength/decay/cap 1.8/0.55/25° or 1.5/0.58/20°. Body-style channels use springs stepped at 0.05 s, then sample between ticks and remove their previous deltas before applying new ones. This supplies gait bob, nod and sway without accumulating rotation indefinitely. `AttitudeSolver.java:184`, `AttitudeSolver.java:233`, `AttitudeSolver.java:254`, `AttitudeSolver.java:292`, `AttitudeSolver.java:340`, `AttitudeSolver.java:478`, `AttitudeSolver.java:526`, `AttitudePass.java:76`, `LegTurn.java:50`, `LegTurn.java:72`, `animation_bindings/templates/dragon.json:steps.turn`, `animation_bindings/nightfury.json:steps.attitude`.
- **Head, spine and tail.** A neck distributes the requested gaze over resolved joints; the head takes the residual. Far off-axis ground gaze reduces accepted pitch down to 20%. Default look distribution is 0.25/0.30/0.35/0.40/0.45/0.50, head reach factor 1. The head-led neck anticipates obstacles using projected travel; lift defaults are share 0.75, cap 90°, lead 8 ticks, clearance 0.1 block, rise/fall 0.75/0.30 and ease 5. A modeled spine trunk is opt-in, separate from the head and tail branches. Resolver uses prefixes for split heads, requires resolved links or a measurable end for a one-bone branch. A tail follows damped previous positions under gravity (base 0.08), fluid drag and buoyancy, speed cap 0.6, fixed link lengths, a bend envelope around the authored pose, parent cone and a 40° per-update turning cap. It can slide, stick, jam or resume free motion after contact. Sleep after ten sufficiently still contact steps (<0.002 blocks) saves work. A discontinuity over six blocks per elapsed step resets history. The trunk bypasses world collisions; other branches can test voxels and selected body boxes. `LookStage.java:54`, `LookStage.java:110`, `AxialSpec.java:390`, `AxialSpec.java:394`, `AxialBranches.java:98`, `AxialBranches.java:128`, `AxialStep.java:186`, `AxialStep.java:226`, `AxialStep.java:238`, `AxialChain.java:287`, `AxialChain.java:334`, `AxialChain.java:385`, `AxialChain.java:443`, `AxialChain.java:489`, `AxialChain.java:539`, `AxialChain.java:1069`.
- **Wings, water and grip.** The flight pass adjusts left/right wing-root roll in opposite directions, using 0.65 body roll and 0.75 bank factors. It fades during inversion from 90° to 140°, rolls and dives, caps elapsed time at four ticks and ramps at 1/6 in, 1/12 out per tick. It needs a flight component and actual wing bones. Swim provides distinct cyclic roles for trunk, wings, neck and legs; it can fold/open wings or paddle/tuck limbs. The effect mixes over 0–1.5 blocks of depth, water entry/exit over eight ticks, speed over six and elapsed time at most four per update. Named floaters sample the waterline and estimate how much rotating or translating an ancestor moves a tracked point. Flying/swimming grippers aim the configured limb at offsets on a target box and curl digits. Night Fury supplies two forelimbs with reach 1.9 and air/water media. Speed Stinger supplies neither wing chain nor an air drive. `WingsPass.java:32`, `WingsPass.java:70`, `WingsStage.java:23`, `WingsStage.java:39`, `WingsStage.java:52`, `SwimStage.java:44`, `SwimStage.java:62`, `SwimStage.java:346`, `SwimStage.java:372`, `GripSolver.java:59`, `GripSolver.java:93`, `GripPose.java:54`, `animation_bindings/nightfury.json:rig.grip`, `animation_bindings/speed_stinger.json:rig.chains`, `animation_bindings/speed_stinger.json:rig.drive`.
- **Eyes, blink and breathing.** Independent pupil travel is bounded by the eye opening and yields to authored translation or scale. Mood eases by 0.15 of the error per tick. Darts use eight-tick cells, probability 0.35, yaw/pitch ranges 18°/10°, two-tick snap, reduced to a quarter when focused. Separately, the server draws a blink countdown of 100–400 ticks inclusive and emits an event on expiry when awake and capable. The template requests a blink clip, conditional on that clip existing. Nightmare, Speed Stinger and Whispering Death delete the event. No independent repeating chest-breath oscillator was established in this trace; visible cold exhalation is explicit, and an authored idle can only be characterized from readable keys. `Eyes.java:31`, `Eyes.java:43`, `Eyes.java:90`, `Eyes.java:110`, `EyeState.java:13`, `FaunaBase.java:2931`, `FaunaDispatcher.java:13`, `FaunaDispatcher.java:56`, `FaunaBase.java:2018`, `animation_bindings/templates/dragon.json:events.body.blink`, `animation_bindings/monstrous_nightmare.json:events.body.blink`, `animation_bindings/speed_stinger.json:events.body.blink`, `animation_bindings/whispering_death.json:events.body.blink`, `BodyStyle.java:79`, `ColdBreath.java:27`.

### Authority and lifetime

The hitbox pass observes rendered report slots. If a slot lacks its exact bone it tries a previous chain bone or the centre; the muzzle has a separate extraction fallback. The designated client reporter sends compact positions relative to the body at most once per entity tick. After more than five unobserved ticks client multipart placement falls back to rest. This is an important exception to treating every pose output as local. `HitboxPass.java:35`, `HitboxPass.java:71`, `HitboxPass.java:84`, `HitboxPass.java:119`, `FaunaMultipartComponent.java:349`, `FaunaMultipartComponent.java:371`.

The server publishes the animal's activity and social state. Six trait values use five bits each, wariness and activity have byte-sized fields, and regard uses a signed byte alongside stance. Pose changes can emit named raise/drop events to tracking clients. Riders have local prediction and a path that reports changed transport, dive, pitch and velocity quantized to 0.005. Clients derive controller choices, local clocks, selected pose, pin positions and springs. The animation player uses elapsed render time converted to ticks with pauses excluded; locomotion drive uses entity time plus partial tick. Entity saves contain the mind, components and transport data and conditional flight values. The inspected saved-state path does not serialize the animation pose arrays, per-layer playback cursor, contact cache or local particle histories. `FaunaMind.java:428`, `AnimSignalSync.java:28`, `AnimSignalSync.java:43`, `AnimSignalSync.java:71`, `FaunaBase.java:1835`, `FaunaBase.java:1855`, `FaunaBase.java:1883`, `FaunaBase.java:1909`, `FaunaStateContext.java:100`, `FaunaBase.java:3913`, `FaunaBase.java:3940`, `LayerDriver.java:21`, `ClipAnimator.java:72`, `DriveStage.java:103`, `ExpressionEventClient.java:14`, `PoseInterpolator.java:165`.

### Drawing the animal

**Body and skin.** The renderer resolves a species, optional alternate look or per-entity swap, and its rig, model and texture. A composed skin can change a dragon's base, gradient, body markings, dorsal, belly, membrane, wing bands, face, limb, glow and eyes, followed by saddle. Some species disable layers: Whispering Death disables gradient, dorsal, underwing, limb and eyes. Isolated red/green/blue and grayscale mask pixels select up to four palette channels. Each palette is a 6×1 strip with six shade bands at byte intervals 1–3, 50–52, 101–103, 152–154, 204–206 and 254–255. A recolored pixel takes the lower of source and palette alpha; an unmatched pixel keeps its source value. The compositor can interpolate two inherited swatches and composites visible layers in order. The glow layer in this compositor uses ordinary image composition; a fullbright effect needs its own render path. Genotype and palette choices persist in entity NBT and are synchronized to clients. Texture composition is local and cached. Custom names can select a preset or replacement texture. `CompiledBodies.java:38`, `FaunaRenderer.java:728`, `FaunaRenderer.java:742`, `GeneticsLayer.java:6`, `PaletteLayerResolver.java:73`, `PaletteLayerResolver.java:135`, `PaletteRecolorer.java:45`, `PaletteRecolorer.java:94`, `PaletteRecolorer.java:136`, `GeneticsTextureCompositor.java:40`, `GeneticsTextureCompositor.java:129`, `GeneticsTextureCompositor.java:159`, `GenotypeComponent.java:53`, `GenotypeComponent.java:101`, `FaunaBase.java:4067`, `bod/data/bookofdragons/fauna/genetics/whispering_death.json:disabled_layers`, `NametagSkinManager.java:66`.

Each named dragon supplies its own color and structure loci. The counts below describe the data that can feed the shared visual resolver; they do not imply that every channel appears on every spawned dragon. Multiple structural expressions can select more than one marking in a layer. `GeneticsTextureCompositor.java:40`, `GeneticsTextureCompositor.java:134`.

| Species | Color loci | Structure loci | Configured expression counts by structure locus | Evidence |
|---|---:|---:|---|---|
| deadly nadder | 11 | 10 | d 1, u 1, p 1, w 2, x 1, f 2, l 1, s 1, h 2, k 2 | `bod/data/bookofdragons/fauna/genetics/deadly_nadder.json:color_loci`, `bod/data/bookofdragons/fauna/genetics/deadly_nadder.json:structure_loci` |
| gronckle | 12 | 11 | d 1, u 1, p 1, w 1, x 1, f 1, l 1, s 1, h 1, k 1, q 1 | `bod/data/bookofdragons/fauna/genetics/gronckle.json:color_loci`, `bod/data/bookofdragons/fauna/genetics/gronckle.json:structure_loci` |
| hideous zippleback | 12 | 11 | d 1, u 2, p 2, w 2, x 1, f 2, l 1, s 1, h 1, k 1, q 1 | `bod/data/bookofdragons/fauna/genetics/hideous_zippleback.json:color_loci`, `bod/data/bookofdragons/fauna/genetics/hideous_zippleback.json:structure_loci` |
| hobgobbler | 12 | 11 | d 1, u 2, p 2, w 2, x 1, f 2, l 1, s 1, h 1, k 1, q 1 | `bod/data/bookofdragons/fauna/genetics/hobgobbler.json:color_loci`, `bod/data/bookofdragons/fauna/genetics/hobgobbler.json:structure_loci` |
| monstrous nightmare | 10 | 11 | d 1, u 1, p 1, w 1, x 1, f 2, l 1, s 1, h 1, k 1, q 1 | `bod/data/bookofdragons/fauna/genetics/monstrous_nightmare.json:color_loci`, `bod/data/bookofdragons/fauna/genetics/monstrous_nightmare.json:structure_loci` |
| nightfury | 12 | 10 | d 2, u 1, p 2, w 2, f 2, l 2, s 1, h 2, k 1, q 2 | `bod/data/bookofdragons/fauna/genetics/nightfury.json:color_loci`, `bod/data/bookofdragons/fauna/genetics/nightfury.json:structure_loci` |
| skrill | 12 | 10 | d 2, u 2, p 2, w 2, f 2, l 2, s 1, h 2, k 1, q 2 | `bod/data/bookofdragons/fauna/genetics/skrill.json:color_loci`, `bod/data/bookofdragons/fauna/genetics/skrill.json:structure_loci` |
| speed stinger | 10 | 11 | d 1, u 1, p 1, w 1, x 1, f 2, l 1, s 1, h 1, k 1, q 1 | `bod/data/bookofdragons/fauna/genetics/speed_stinger.json:color_loci`, `bod/data/bookofdragons/fauna/genetics/speed_stinger.json:structure_loci` |
| terrible terror | 10 | 11 | d 2, u 1, p 1, w 1, x 1, f 2, l 1, s 1, h 1, k 1, q 1 | `bod/data/bookofdragons/fauna/genetics/terrible_terror.json:color_loci`, `bod/data/bookofdragons/fauna/genetics/terrible_terror.json:structure_loci` |
| whispering death | 11 | 11 | d 1, u 1, p 1, w 2, x 1, f 1, l 1, s 1, h 1, k 2, q 1 | `bod/data/bookofdragons/fauna/genetics/whispering_death.json:color_loci`, `bod/data/bookofdragons/fauna/genetics/whispering_death.json:structure_loci` |

**Rigid skinning and compiled cubes.** CPU forward kinematics supplies a transform and normal matrix per bone. The baked skeleton path caches a static mesh with a bone index per vertex. GPU skinning here moves a vertex with its owning bone; the data does not establish weighted flesh deformation across adjacent bones. The palette occupies eight RGBA float texels per bone, 32 floats or 128 bytes, on sampler unit 3. The species texture array on unit 0 chooses each animal's composed skin. One instanced batch packs two additional rows per animal (model/view, normal, light, overlay, tint, texture layer and bone-row offset), then draws an indexed mesh for multiple instances. It flushes on incompatible canonical mesh or a row-height limit obtained from GL. The separate compiled-cube path caches corner/cube/face/profile lookup tables; one draw expands its vertex range across animals. It uses seven texels per cube, eighteen per face-table cube record and two per profile. The compiled path also supplies helper transforms and dynamic membrane heights. `BoneMatrices.java:123`, `BonePalettes.java:41`, `BonePaletteTexture.java:13`, `BonePaletteTexture.java:29`, `SkinnedFormat.java:10`, `SkinnedMesh.java:26`, `SpeciesTextureArrays.java:29`, `InstancedBatches.java:58`, `InstancedBatches.java:74`, `InstancedBatches.java:105`, `InstancedBatches.java:149`, `InstancedBatches.java:244`, `render/gpu/ModelTables.java:16`, `ModelBatches.java:272`, `ModelBatches.java:294`, `ModelSkin.java:203`.

**Alternate paths and attachments.** With a shader pack, transform feedback can produce the vertex layout consumed by the external renderer. Without deferred batching a viable ordinary skeleton can draw directly, or fall back to recursive CPU cube submission on refusal. Compiled models take their own branch and can refuse a draw on missing pose, incompatible rig or unavailable feedback. The CPU fallback for a skeleton therefore does not guarantee a visible compiled body. Layer dispatch still visits reachable bones, selects declared audiences and applies the same transforms to held items, arrows and extracted positions. A carried item uses model-pixel offsets divided by 16, per-item rotation and scale compensation. The plug-in points also support a fullbright muzzle mask and additive concentric squares. `GpuSkin.java:256`, `GpuSkin.java:315`, `SkinnedFeedback.java:141`, `FaunaRenderer.java:374`, `FaunaRenderer.java:415`, `ModelSkin.java:68`, `ModelSkin.java:136`, `FaunaRenderer.java:493`, `LayerAudience.java:14`, `CarriedItemLayer.java:67`, `MuzzleGlowLayer.java:84`, `MuzzleGlowLayer.java:131`.

**Wing membranes and species-only coats.** When a compiled model supplies membrane geometry, the wing layer hides legacy canvas bones. Its draw callbacks are empty. Membrane profiles take their positions from the moving wing supports. Folding changes the span-to-shaft ratio; crease height uses a 0.075 shaft-length fraction, doubled in flight. In glide a 0.035 baseline, speed reference 0.8, exponent 2.2 and frequency factor 0.35 govern ripple, with a speed factor capped at 3. The CPU mesher can form a 3×2 panel grid. Only Monstrous Nightmare's renderer explicitly adds the immolation coat. Its synchronized switch defaults off. Water extinguishes it, AI commitment is 60 ticks and cooldown 100 ticks. Its fullbright masked geometry and raised panels seed flames from upward-facing surfaces, 12% eligible face chance and up to three missed ticks of catch-up per draw. Server fire/damage/light and client coat particles are separate. No claim here about the panel contents of excluded models. `WingMembraneLayer.java:27`, `WingMembraneLayer.java:51`, `MembraneProfiles.java:36`, `MembraneFlex.java:14`, `MembraneFlex.java:35`, `MembraneFlex.java:68`, `MembraneMesher.java:13`, `MonstrousNightmareRenderer.java:11`, `MonstrousnightmareEntity.java:22`, `SelfImmolationAbility.java:36`, `SelfImmolationAbility.java:74`, `SelfImmolationAbility.java:114`, `NightmareImmolationLayer.java:68`, `NightmareImmolationLayer.java:95`.

### Ambient effects, surface water and wounds

- **Dust under feet and wings.** Solved down-contact triggers at most once per foot/tick; down share reaches 0.5, with an eight-tick initial stride interval. Walk dust starts at 0.02 blocks/tick. Run strength grows from 0.15 to 0.30. Five body-size tiers have base walking budgets 0/0/0.45/1.1/1.8 and running budgets 0.5/1/2/3.2/4.5 particles per contact. Scale by stride ticks / 8 clamped to 0.4–1.6, apply material shares and stochastic rounding. A flying dragon's left/right wing motion peaks independently trigger wash. Within eight blocks of source water it makes a ring and spray at each side, displaced by 0.45 body width. Otherwise the ground wash reaches 16 blocks, fades approximately with squared proximity and changes dust/debris with surface. Grounded multiplier 1.3, starting count 12 times 1.6. A small flying animal can therefore produce a different effect from a large walking animal on the same block. `Footfalls.java:25`, `Footfalls.java:45`, `FootDust.java:13`, `FootDust.java:26`, `FootDust.java:55`, `WingWashGround.java:12`, `WingWashParticle.java:146`, `ExtractPass.java:71`, `ExtractPass.java:87`, `FaunaFlightParticleHelper.java:88`, `FaunaFlightParticleHelper.java:124`, `FaunaFlightParticleHelper.java:154`.
- **Cold and sleeping animals.** Snow-temperature conditions, a dry mouth and a viewer within 48 blocks enable faint breath. A RELEASE/FIRE attack suppresses it. Periods are 56 ticks calm, 34 sprinting/flying and 90 sleeping. Emit once per resolved nose bone, or twice at the mouth fallback; forward drift is 0.045 blocks/tick. Cold sprites begin at alpha 0.32 and last 18–25 ticks. Within 32 blocks a sleeper emits 1–3 bubbles in the first 36 ticks of a 90-tick cycle, offset by entity ID. Submerging the nose changes the effect. An awake submerged animal can produce 5–8 bubbles during the first 40% of a breath cycle. The translucent sleep particle swells, wobbles and fades after 65% of its lifetime. The switches cold_breath, flight_wake, wing_trails, sleep_bubbles, swim_bubbles and run_dust all default true. Entity, range, weather and motion gates still determine actual emission. `VfxSpec.java:7`, `FaunaBase.java:2801`, `NoseRule.java:21`, `ColdBreath.java:29`, `ColdBreath.java:48`, `ColdBreath.java:66`, `BreathPuffParticle.java:25`, `SleepBubbles.java:32`, `SleepBubbles.java:49`, `SleepBubbles.java:79`, `SwimBubbles.java:33`, `SwimBubbles.java:50`, `SleepBubbleParticle.java:53`.
- **Wake, spray and trail.** Within 96 blocks a swimmer and its intersecting body parts disturb the water surface. Valid displacements from 0.03 to 8 blocks leave a wake, a stationary hull pulses every 12 ticks, and an entry faster than 0.5 can spray. Low flight moving over 0.08 blocks/tick connects successive cuts unless the jump reaches 24 blocks. Width is 0.9 body width, depth 0.45 times closeness. Hover produces a ring on a six-tick cadence. Paired sheets start at 0.45 of reference flight speed, peak at 1.6, and add a centre plume above 1. Wake spray caps at 24 particles, beat spray at 36. Separately, airborne wingtips can leave two 30-point histories sampled once per tick once throttle or relative speed reaches 0.90 and the boost/brake gates permit. Target opacity starts at a minimum of 0.10, reaches 1 at 1.30 and stays capped above it. Alpha eases 0.15 per tick. The drawn feather-edged ribbon is 0.30 blocks wide. `SwimWake.java:35`, `SwimWake.java:68`, `SwimWake.java:96`, `FaunaFlightParticleHelper.java:45`, `FaunaFlightParticleHelper.java:66`, `WaterSpray.java:21`, `WaterSpray.java:45`, `WaterSpray.java:59`, `FaunaWingTrailManager.java:19`, `FaunaWingTrailManager.java:32`, `FaunaWingTrailRenderer.java:56`, `FaunaRenderer.java:1001`.
- **Water relief.** A disturbance makes a central trough, side ridges and spreading crests over water that remains ordinary Minecraft water. The client maintains tiles by chunk X/Z and actual water Y. Tile width 16 blocks, resolution 64×64 at quarter-block spacing, bordered arrays 66×66, eight-neighbour propagation, damping 0.935 and speed factor 0.42. Wet/air exposure rebuild uses an 18×18 block footprint. Adjacent tile edges exchange motion. Height 0.6 marks a crest, ±0.04 a swell/trough. Render lift caps at 0.6 blocks; small peak below 0.02 skips drawing. Dirty visible tiles update textures within six chunks per horizontal axis. Crest spray has a 16-per-tick budget within three chunks. Sleep/expiry thresholds 25/100 ticks; unload clears local state. `WaveConstants.java:4`, `WaveSimulationChunk.java:8`, `WaveSimulationChunk.java:86`, `WaveSimulationChunk.java:151`, `FaunaWaveManager.java:60`, `FaunaWaveManager.java:89`, `FaunaWaveManager.java:126`, `FaunaWaveManager.java:167`, `FaunaWaveManager.java:313`, `WaveDynamicTexture.java:75`, `WaveRelief.java:11`, `WaveRenderer.java:82`, `LibraryClientEvents.java:100`.
- **Visible arrows and actual wounds.** A stuck arrow is fixed to a real bone and a seeded, area-weighted cube face, oriented on its normal and compensated for animal scale. Up to 24 are retained, a removal interval is 20 × max(1, 30 − count) ticks, and the synchronized record holds bone and seed. Tridents/piercing shots are excluded. Night Fury separately has a gameplay wound on tail7: damage limit 6, repair 0.01 per tick, grounded for 2,400 ticks. The dragon saves damage and timer, synchronizes grounded status and tells rider/owner. Incapacitation adds a status effect and book feedback. I found no persistent blood, wound or scar decal in the ten body renderers or their common layer installation. An arrow attachment, an effect icon and a disabling injury are three distinct results. `StuckArrowLayer.java:61`, `StuckArrowLayer.java:90`, `StuckArrowLayer.java:126`, `StuckArrows.java:23`, `StuckArrows.java:70`, `StuckArrows.java:99`, `bod/data/bookofdragons/fauna/wounds/nightfury.json:part`, `bod/data/bookofdragons/fauna/wounds/nightfury.json:limit`, `bod/data/bookofdragons/fauna/wounds/nightfury.json:mend_per_tick`, `bod/data/bookofdragons/fauna/wounds/nightfury.json:grounded_ticks`, `DragonBase.java:474`, `DragonBase.java:509`, `DragonBase.java:523`, `InjuryEffect.java:6`, `DragonPageSpread.java:445`, `FaunaRenderer.java:147`, `MonstrousNightmareRenderer.java:11`.

### Combat effects and ancillary renderers

The attack renderer supports beam, textured billboard, cuboid, model and pixel-quad descriptions. Per-emitter curves can change visual parameters over particle age. A server message carries the entity, tick, phase, progress, mouth and direction for client replay; attack definitions are synchronized independently. Actual projectile entities synchronize their attack/emitter/charge state and save flight age, distance, bounce and alpha. The handler persists fuel and cooldowns. Impact particles use a different network path from ambient wing/foot effects. `RenderConfig.java:7`, `CurveSet.java:10`, `ProjectileRenderer.java:181`, `BreathEmitMessage.java:39`, `BreathReplay.java:15`, `SyncOmniAttackDefinitionsPacket.java:52`, `AttackProjectileEntity.java:51`, `AttackProjectileEntity.java:473`, `OmniAttackHandler.java:596`, `AttackInvoker.java:139`.

- **Deadly Nadder.** 4-tick windup, rapid spark billboards and small quads; the name does not select the beam renderer. `bod/data/bookofdragons/fauna/species/deadly_nadder.json:identity.attack_id`, `bod/data/bookofdragons/attacks/precise_beam.json:emitters`.
- **Gronckle.** 40-tick charge, rolling magma model, ember trail and two sizes of burst. `bod/data/bookofdragons/fauna/species/gronckle.json:identity.attack_id`, `bod/data/bookofdragons/attacks/magmaball.json:emitters`.
- **Hideous Zippleback.** lingering gas sprites with 300/400-tick lifetimes; secondary ignition can clear local gas. `bod/data/bookofdragons/fauna/species/hideous_zippleback.json:identity.attack_id`, `bod/data/bookofdragons/attacks/gas_breath.json:emitters`.
- **Hobgobbler.** 8-tick windup, disc projectiles plus source droplets. `bod/data/bookofdragons/fauna/species/hobgobbler.json:identity.attack_id`, `bod/data/bookofdragons/attacks/flaming_drool.json:emitters`.
- **Monstrous Nightmare.** 8-tick windup, flame tongue, soot and embers. `bod/data/bookofdragons/fauna/species/monstrous_nightmare.json:identity.attack_id`, `bod/data/bookofdragons/attacks/standard_flame.json:emitters`.
- **Night Fury.** 40-tick charge, violet-white plasma projectile, bursts, shockwave, sparks and smoke. `bod/data/bookofdragons/fauna/species/nightfury.json:identity.attack_id`, `bod/data/bookofdragons/attacks/fury_bolt.json:emitters`.
- **Skrill.** 4-tick windup, electrical beam at 5-tick intervals. `bod/data/bookofdragons/fauna/species/skrill.json:identity.attack_id`, `bod/data/bookofdragons/attacks/lightning_beam.json:emitters`.
- **Speed Stinger.** Species identity declares a melee-only primary. `bod/data/bookofdragons/fauna/species/speed_stinger.json:identity.attack_id`.
- **Terrible Terror.** Four-tick windup followed by short flickering flame sprites. `bod/data/bookofdragons/fauna/species/terrible_terror.json:identity.attack_id`, `bod/data/bookofdragons/attacks/terror_flame.json:delivery`, `bod/data/bookofdragons/attacks/terror_flame.json:emitters`.
- **Whispering Death.** Eight-tick windup, charge and release rings followed by smoke. A separate ring definition in the pack is insufficient to identify the primary. `bod/data/bookofdragons/fauna/species/whispering_death.json:identity.attack_id`, `bod/data/bookofdragons/attacks/whispering_fire.json:delivery`, `bod/data/bookofdragons/attacks/whispering_fire.json:emitters`, `bod/data/bookofdragons/attacks/wd_rings.json:emitters`.

Plush toys select a rig by the plush model key, expose it via the rig-only interface, squash and turn on render, and can use a dyed wool texture. Their eight JSON rigs are axial-only. They establish toy motion separately from dragon locomotion. The wandering Hooligan uses a custom trader skin; the simple projectile renderer chooses an arrow texture. Debug mode has an independent 1,500 ms snapshot window and selectable layer masks. It can draw recorded foot targets and 12-segment diagnostic spheres. `PlushKind.java:84`, `PlushEntity.java:432`, `RiggedRenderer.java:19`, `PlushRenderer.java:43`, `PlushRenderer.java:62`, `PlushTints.java:48`, `rigs/fury_plush.json:passes`, `HooliganDrifterRenderer.java:16`, `SimpleProjectileRenderer.java:9`, `FaunaDebugClient.java:14`, `FaunaLayers.java:40`, `LegReachDebugRenderer.java:42`.

The electrical beam rebuilds its strike after more than two ticks, while seeded arrow positions follow their selected surface on every rendered pose. A Nightmare coat sprite starts fullbright and returns to ordinary lighting after frame four. The eight-frame coat particle is registered explicitly. BoD also supplies Bedrock-format Fury particle descriptions; the presence of those files alone does not prove a Java call. `LightningBoltRenderer.java:67`, `StuckArrowLayer.java:74`, `JacketFlameParticle.java:39`, `JacketFlameParticle.java:56`, `bod/assets/bookofdragons/particles/nightmare_jacket_flame.json:textures`, `ModParticles.java:12`, `bod/assets/bookofdragons/particles/fury_charge.json:particle_effect.description`, `bod/assets/bookofdragons/particles/fury_fire.json:particle_effect.description`.

## 3. Cost and scaling

| Work | Frequency, limits and scaling |
|---|---|
| Pose sampling | Default TICK mode evaluates when the entity tick or bone count changes, otherwise interpolates nine position/rotation/scale floats per bone. Two snapshots plus scratch and write flags cost approximately 109 bytes per bone in primitive payload alone (inferred: 3 × 9 × 4 + 1). Animals carrying a passenger force evaluation each render. FRAME mode can evaluate on every render. The world-anchored group still runs after interpolation on unpaused draws. `PoseCadence.java:19`, `PoseCadence.java:23`, `PoseInterpolator.java:12`, `PoseInterpolator.java:43`, `PoseInterpolator.java:165`, `FaunaProceduralAnimator.java:164`. |
| Distance scheduling | Initial camera-to-box-centre bands <32, <64, <128 and ≥128 blocks. Changing bands requires a four-block margin. A local passenger receives full detail while the procedural rig is enabled. Axial cadence is every 1/2/4 updates or off. ID modulo cadence distributes due updates. Leg reach is allowed only in the first two bands; the rung alone does not establish a half-rate leg solve. Rung is memoized per frame. `RigLod.java:39`, `RigLod.java:63`, `RigLod.java:74`, `RigLod.java:98`, `RigLod.java:118`, `AxialPass.java:43`, `LimbsPass.java:18`. |
| Off-screen work | Ordinary distance rejection exits first. After expanding bounds by 0.5 block, a normal off-frustum body can still render once every third tick, staggered by ID. Vehicles, positive visible grip, invalid bounds and no-cull cases can pass earlier. The first-person camera-vehicle case exits. Off-screen is therefore neither a general zero-cost tier nor a promise that emitting entity ticks stop. `FaunaRenderer.java:886`, `FaunaRenderer.java:896`, `FaunaRenderer.java:905`, `FaunaRenderer.java:913`, `FaunaBase.java:2801`. |
| Terrain and chains | Grows with active animals × resolved feet/chain links × contact work. The solver caches probes, can rest supported segments, bounds its directional contact search (16 azimuths, 12 rings, 6 bisections), and reuses gathered boxes/voxel views until local or contextual changes invalidate them. Block sampler's window limit is 65,536 cells; recent change ring has 256 entries. Inferred: a crowd all moving through recently changed terrain exercises the expensive case. `AttitudeSolver.java:233`, `AxialChain.java:61`, `AxialChain.java:489`, `GatherCache.java:53`, `GatherCache.java:108`, `BlockSampler.java:25`, `BlockChanges.java:4`. |
| Draw submission | Deferred window begins after sky and flushes after entities. Material changes, incompatible skeletons, hardware maximum texture rows and overlays can split draws. Canonical mesh sharing checks names, quad and bone counts. For 100 animals of 80 bones, palette plus two headers per instance is 1,049,600 bytes per submission (inferred, 100 × 82 × 128). Uploading palettes and evaluating chains on CPU remain costs even with one compatible draw. Masked/worn pieces can add geometry and passes. `SpeciesBatches.java:42`, `SkinnedMesh.java:72`, `InstancedBatches.java:64`, `InstancedBatches.java:74`, `InstancedBatches.java:244`, `ModelSkin.java:110`, `BonePaletteTexture.java:13`. |
| Skin and topology caches | Cache composed textures by appearance, including genes, palettes and saddle; synchronized CPU composition, access-ordered target 64 with referenced entries retained. Species texture arrays start with eight layers and grow by doubling up to a hardware limit. Layer misses can load pixels or rebuild an array. Bone-palette state is per entity, baked meshes use weak keys, and removal/reload releases caches. A herd of 100 distinct visible skins can exceed 64 live textures (inferred). `GeneticsTextureCache.java:36`, `GeneticsTextureCache.java:51`, `CacheEviction.java:18`, `SpeciesTextureArrays.java:30`, `SpeciesTextureArrays.java:216`, `SpeciesTextureArrays.java:252`, `SkinnedMesh.java:18`, `FaunaRenderer.java:797`, `FaunaRenderer.java:828`. |
| Particles, water and observers | Particle simulation still ticks individual live particles on CPU; the GPU expands the draw records into quads. At the per-batch cap the oldest particle is removed. `GpuParticles.java:245`, `GpuParticles.java:258`, `GpuParticles.java:428`. Particle GPU batches use six texels/24 floats per record, limit 16,384 per batch, idle limit 100 ticks and lost anchor timeout 1,000 ms. A moving water tile can visit 4,096 cells per simulation/render pass, plus borders, with three 66×66 height grids. Work follows disturbed surface area and occupied Y levels as well as animals. Wing trail textures update on draw. Impact dispatch can multiply particle count by observers: one fully qualifying Fury impact requests 127 particles per eligible viewer across nine emitters (1+1+3+1+36+50+24+8+3). No timing or frame-rate result follows from those counts. `GpuParticles.java:52`, `GpuParticles.java:369`, `WaveSimulationChunk.java:8`, `WaveSimulationChunk.java:151`, `WaveRenderer.java:101`, `FaunaWingTrailTexture.java:36`, `FaunaWingTrailRenderer.java:18`, `AttackInvoker.java:139`, `AttackInvoker.java:160`, `bod/data/bookofdragons/attacks/fury_bolt.json:emitters`. |

## 4. Faults and limits

1. **Ambiguous decompilation at an important call.** The supplied `of(FaunaBase)` overload visibly calls `of(body)` with the same static type; the separate `of(Entity)` holds the distance implementation. Limb passes call the former. Read literally as Java, this would recurse. The source establishes the intended thresholds and the apparent defect, but no observed crash or actual bytecode invocation target. `RigLod.java:35`, `RigLod.java:39`, `LimbsPass.java:20`.
2. **Geometry can disappear on the compiled path.** That branch returns before ordinary recursive drawing. A missing matching palette or unavailable feedback is a refused draw. The feedback subpath returns success after calling draw without checking its result. Inferred failure mode: a skipped drawable can be counted as handled. `FaunaRenderer.java:374`, `ModelSkin.java:68`, `ModelSkin.java:133`, `ModelSkin.java:136`, `ModelSkin.java:178`, `ModelSkin.java:203`, `ModelBatches.java:62`.
3. **Canonical mesh compatibility is coarse.** The test accepts a matching sequence of bone names and matching counts of bones/quads. Those do not prove matching vertex positions or UVs. A same-species alternate shape with matching counts could inherit the wrong canonical geometry (inferred). `SkinnedMesh.java:72`, `SkinnedMesh.java:87`, `InstancedBatches.java:58`.
4. **Content declarations can outlive their assets.** Missing clip inventory weakens validation, a missing target can silently reduce a branch, and final sound markers are vulnerable to a large time jump. Absolute write conflicts warn; additive/corrective writes do not establish exclusive ownership. Tests should interrupt mid-blend, replace a skeleton and cross a frame boundary before relying on any of these paths (inferred). `AnimationBindingLoader.java:142`, `AxialBranches.java:128`, `ClipPlayer.java:253`, `ClipPlayer.java:286`, `RigWrite.java:45`, `RigWrite.java:58`, `RigRunner.java:95`.
5. **Several costs follow draw count or audience size.** Trail texture updates are draw-driven; water simulates tiles even if only a small part of a tile is visibly moving; impact packets can scale with particles × viewers. A projectile lightning cache uses projectile UUIDs while body removal forgets the body UUID, a possible retention issue (inferred, no heap measurement). The two render branches also differ in which authored parameters they honor: the cuboid material is fixed, and the projectile pixel-quad path computes its own rotation. `FaunaWingTrailRenderer.java:18`, `FaunaWingTrailTexture.java:36`, `WaveSimulationChunk.java:151`, `AttackInvoker.java:168`, `LightningBoltRenderer.java:19`, `ProjectileRenderer.java:181`, `FaunaRenderer.java:852`, `CubeStrategy.java:17`, `ProjectileRenderer.java:228`.
6. **The packed data sets an evidence limit.** A look or bone name, blend setting, fallback path and sound/event request do not establish the shape of a hidden model, its exported animation keys or what fired during a playthrough. The eight readable standalone rigs belong to plush kinds. The dragons' readable behavior configuration lives under animation bindings. `PlushKind.java:84`, `rigs/nightmare_plush.json:passes`, `animation_bindings/monstrous_nightmare.json:rig`, `FaunaAnimator.java:129`, `CompiledBodies.java:90`.

## 5. Comparison with Project Nublar

“Nublar today” means the current plan, including its explicitly proposed or deferred work. The November GeckoLib survey is historical evidence about earlier clips/controllers; the current F2.3 status and engineering tasks take precedence. The clip guide distinguishes authored floor contact from runtime fitting and assigns gait clips to the artist. Search included IK, planted feet, soft reach, look, tail, blend, interrupt, pose, pupil, dart, blink, phase, stagger, distance gap, off-screen, LOD, instancing, palette, wake, ripple, wound, decal and particle in feature-specs, engineering-backlog and art-list. Verdicts and landing packages are design judgments. No new dependencies, shader programs or changes to the fossil–DNA–egg–paddock progression are proposed. References: `docs/animation-clip-guide.md` §§1–2, `reports/GeckoLib creature animation survey.md` §§1–3, `docs/plan/engineering-backlog.md:3716`, `docs/plan/engineering-backlog.md:3985`, `docs/plan/feature-specs.md:2612`, `docs/plan/feature-specs.md:2889`, `docs/plan/art-list.md:140`.

| Item | What the mod does | Nublar today | Verdict | Why it matters in game | Nublar package |
|---|---|---|---|---|---|
| Terrain IK and foot planting | Hinge/Z-leg solve with contact memory, stance release and capped extension. `HingeLeg.java:38`, `FootPlant.java:113`, `ZLeg.java:36`. | F2.1 D381/D393/D403/D426 specify five-point ground sampling, FABRIK, clipped lift, knee-side guards, soft reach and 32/48/64-block tiers. `docs/plan/engineering-backlog.md:3716`. | Nublar equal or stronger | Protects both a planted sole and an authored raised foot when crossing a step. | F2.1 |
| Decimated solves across a herd | Distributes due chain work by entity ID and adds a ±4-block band. `RigLod.java:74`, `RigLod.java:98`, `AxialPass.java:43`. | F2.1 D393 sets IK frequency. F2.2 D299/D326 already proposes a distance gap for small cubes and size-adjusted pose evaluation. `docs/plan/engineering-backlog.md:3721`, `docs/plan/engineering-backlog.md:3987`. | worth adding onto Nublar's version | Phase-offset the existing lower-rate solves so 50–100 animals do not all become due on one tick. | F2.1 and BH.1 |
| Off-screen exceptions | Some rejected bodies draw once per three ticks; ridden or gripping bodies bypass that reduction. `FaunaRenderer.java:905`, `FaunaRenderer.java:918`. | F2.1 D328 proposes skipping the last frame's unseen IK and solving immediately on return; F2.2 D343 budgets per-animal render allocation. `docs/plan/engineering-backlog.md:3727`, `docs/plan/engineering-backlog.md:3998`. | Nublar equal or stronger | A paddock behind the player should incur little pose work and still look correct on the first frame back. | F2.1/F2.2 |
| Rendered hitbox reports | Designated client sends observed, body-relative part positions up to once per tick. `HitboxPass.java:119`, `FaunaMultipartComponent.java:371`. | F2.1 D380/D403 keeps server body bend and explicitly excludes client-authoritative hitbox synchronization. `docs/plan/engineering-backlog.md:3730`, `docs/plan/engineering-backlog.md:8143`. | does not fit Nublar | Collision should stay consistent when keepers view a paddock from different angles or no one renders it. | F2.1 |
| Gait speed and blends | Species bind nominal speeds, caps, reverse rules and overlapping medium fades. `ClipBlend.java:182`, `animation_bindings/gronckle.json:params`. | F2.3 D292/D411 already names per-species speeds and a phase-matched blend around the gait threshold; D14 parks size-based speed. `docs/plan/feature-specs.md:2889`. | Nublar equal or stronger | Avoids foot slide and walk/run phase jumps while retaining species-specific gait. | F2.3 |
| Partial-body actions and interrupts | Per-layer masks, weights and interruptible global transitions keep locomotion beneath gestures. `ClipPlayer.java:189`, `LayerDriver.java:124`, `ControllerMachine.java:79`. | F2.3 D333/D341/D348/D403 already covers head clips over walking, authored layer weight and easing on interruption. `docs/plan/feature-specs.md:2612`. | Nublar equal or stronger | A canceled roar should release the head smoothly while the feet keep walking. | F2.3 |
| Attention between head turns | Deterministic eye darts and dilation respect gaze and keyed pupil channels. `Eyes.java:31`, `Eyes.java:90`, `Eyes.java:110`. | F2.3 D333 covers head/neck gaze. Independent pupil darts: **not in plan** after searching pupil, eye movement, eye dart, blink, gaze and eye track. F2.2 keeps eye coloration fixed. `docs/plan/feature-specs.md:2474`, `docs/plan/feature-specs.md:2612`. | gap in Nublar | On a compatible cuboid eye, a resting animal could acknowledge movement before its long neck turns. Requires a movable pupil on that model. | F2.3 |
| Tail contact and rest | Chain links can rest after ten nearly still contact updates and wake on changed support/targets. `AxialChain.java:489`, `AxialChain.java:1069`, `GatherCache.java:108`. | F2.3 D333/D403 already requires tail-tip lag, mass-dependent settle and avoiding ground/legs. `docs/plan/feature-specs.md:2612`. | worth adding onto Nublar's version | Resting a supported chain can save repeated contact work in a quiet paddock. Invalidate on a changed block or moving support. | F2.3 and BH.1 |
| Body bank and wing grip | Wings act as ground forelimbs on two dragons; airborne grip and roll correction require named bones and flight state. `WingsStage.java:23`, `animation_bindings/skrill.json:steps.limbs`, `animation_bindings/nightfury.json:rig.grip`. | F2.3 D337 defers turn lean until after Beta. D487 limits later riding to three species. Pteranodon flight is later-release scope. | does not fit Nublar | A flying dragon carrying prey does not model a Beta terrestrial dinosaur walking in an enclosure. | Later Pteranodon scope only |
| Genome colors and markings | Builds one CPU texture from a choice of masks/palettes and caches by appearance. `GeneticsTextureCompositor.java:40`, `PaletteRecolorer.java:94`, `GeneticsTextureCache.java:51`. | F2.2 D69/D179/D180/D290 already covers CPU bake, tint-based morphs, fossil-biome skin set, horn set and inherited color. `docs/plan/engineering-backlog.md:3893`, `docs/plan/feature-specs.md:2456`. | Nublar equal or stronger | Preserves genome readability and compatibility with cuboid assets without changing the genetics loop. | F2.2 |
| GPU skinning and instancing | Custom shader programs read per-bone transform textures and share geometry between compatible bodies. `InstancedBatches.java:74`, `FaunaShaders.java:95`. | F2.2 D69 and F2.3 D355 retain CPU-baked skins, batchable vanilla-compatible materials and fullbright glow. `docs/plan/engineering-backlog.md:3997`, `docs/plan/engineering-backlog.md:84`. | does not fit Nublar | Reuse cached mesh/texture decisions and profile herd draw calls; importing the renderer would violate the shader constraint. | F2.2 and BH.1 |
| Dust, breath, bubbles and event placement | Actual foot contact generates material-dependent dust; nostril/mouth state drives breath and bubbles. `Footfalls.java:45`, `ColdBreath.java:48`, `SleepBubbles.java:79`. | F2.3 D339/D340/D405/D409/D500/D502/D514 already specifies contact-local effects, mouth/nostril sites, pooled herd footsteps, breath and sleep FX. `docs/plan/feature-specs.md:2817`, `docs/plan/art-list.md:1471`. | Nublar equal or stronger | Keeps effect origin, size and count legible even in a herd. | F2.3 |
| Wakes | Disturbed tiles integrate waves and edge transfer; swim body parts seed the surface. `FaunaWaveManager.java:126`, `SwimWake.java:96`. | F2.3 D503 includes drink ripples; F2.3 also specifies surface intersections by leg, snout or tail. Art has a water-ripple row. `docs/plan/engineering-backlog.md:4370`, `docs/plan/art-list.md:1469`. | Nublar equal or stronger | The paddock needs visible crossings and drinking ripples; it does not require a simulated water field. | F2.3 |
| Wounds, scars and arrows | Seeded arrows stick to bone faces. Night Fury tail damage affects flight and saves a timer. `StuckArrowLayer.java:126`, `DragonBase.java:474`, `DragonBase.java:523`. | F2.3 D485 specifies up to eight localized, scaled, fading bite/scratch/bruise decals, wraparound and scars after healing. `docs/plan/feature-specs.md:2860`, `docs/plan/art-list.md:1443`. | Nublar equal or stronger | A keeper sees where an injury landed and whether it healed. | F2.3 |
| Dragon attack spectacle | A single high-power impact can generate 127 particle sends per viewer. `AttackInvoker.java:160`, `bod/data/bookofdragons/attacks/fury_bolt.json:emitters`. | F2.3 D404/D489–D504 has specific impact dust, shake and Dilophosaurus venom, with their own scale and location. `docs/plan/feature-specs.md:2817`. | does not fit Nublar | Dragon breath weapons and per-particle network traffic would obscure ordinary dinosaur behavior. | F2.3, existing species effects only |

## Source index

337 Java files in the requested directories. Each row identifies the file and role. Parentheses list named nested types. A second citation identifies a source-level consumer, which can be a type reference, registration or diagnostics. “Unused” records a missing external Java reference in the inspected trees. Compiler-inlined constants, tooling entry points and excluded internals have separate labels.

### Book of Dragons · `client/render/dragon`

- **DeadlyNadderRenderer** — Selects the species key for the shared FAUNA creature renderer. `DeadlyNadderRenderer.java:8`, `BookOfDragons.java:117`.
- **GronckleRenderer** — Selects the species key for the shared FAUNA creature renderer. `GronckleRenderer.java:8`, `BookOfDragons.java:119`.
- **HideousZipplebackRenderer** — Selects the species key for the shared FAUNA creature renderer. `HideousZipplebackRenderer.java:8`, `BookOfDragons.java:120`.
- **HobgobblerRenderer** — Selects the species key for the shared FAUNA creature renderer. `HobgobblerRenderer.java:8`, `BookOfDragons.java:124`.
- **MonstrousNightmareRenderer** — Selects the species key for the shared FAUNA creature renderer and installs the immolation layer. `MonstrousNightmareRenderer.java:9`, `BookOfDragons.java:118`.
- **NightfuryRenderer** — Selects the species key for the shared FAUNA creature renderer. `NightfuryRenderer.java:8`, `BookOfDragons.java:116`.
- **NightmareImmolationLayer** — Draws the Nightmare-specific immolation coat and upward flame sprites. `NightmareImmolationLayer.java:36`, `MonstrousNightmareRenderer.java:11`.
- **SkrillRenderer** — Selects the species key for the shared FAUNA creature renderer. `SkrillRenderer.java:8`, `BookOfDragons.java:121`.
- **SpeedStingerRenderer** — Selects the species key for the shared FAUNA creature renderer. `SpeedStingerRenderer.java:8`, `BookOfDragons.java:125`.
- **TerribleTerrorRenderer** — Selects the species key for the shared FAUNA creature renderer. `TerribleTerrorRenderer.java:8`, `BookOfDragons.java:123`.
- **WhisperingDeathRenderer** — Selects the species key for the shared FAUNA creature renderer. `WhisperingDeathRenderer.java:8`, `BookOfDragons.java:122`.

### Book of Dragons · `client/render/misc`

- **HooliganDrifterRenderer** — Selects the wandering trader's drifter skin. `HooliganDrifterRenderer.java:9`, `ClientEvents.java:95`.
- **PlushRenderer** — Applies plush rotation, squish, skin and name display. `PlushRenderer.java:27`, `BookOfDragons.java:128`.
- **PlushTints** — Caches dyed plush textures. `PlushTints.java:20`, `PlushRenderer.java:36`.

### Book of Dragons · `client/render/projectile`

- **SimpleProjectileRenderer** — Selects the projectile texture on the arrow renderer. `SimpleProjectileRenderer.java:8`, `BookOfDragons.java:126`.

### FAUNA · `anim`

- **ExpressionEventClient** — Routes incoming and local expression events to client schedules. `ExpressionEventClient.java:13`, `AnimationBindingResolver.java:68`.

### FAUNA · `anim/api`

- **AnimatedBody** — Body interface for resolving clips, bone sites, effects and voices. `AnimatedBody.java:7`, `ExpressionEventClient.java:26`.

### FAUNA · `anim/binding`

- **AnimationPredicate** (`BoolEntry`, `EnumEntry`, `Op`, `ScalarEntry`) — Parses and evaluates boolean, enum and scalar state conditions. `AnimationPredicate.java:14`, `ControllerMachine.java:79`.

### FAUNA · `anim/clip`

- **BoneMask** — Tests layer ownership along the bone ancestry. `BoneMask.java:7`, `ClipPlayer.java:39`.
- **BoneMemory** — Remembers written pose channels and eases abandoned channels to rest. `BoneMemory.java:8`, `ClipAnimator.java:23`.
- **ClipAnimator** — Connects rig, clips, sampling clock and procedural update. `ClipAnimator.java:13`, `FaunaAnimator.java:21`.
- **ClipPlayer** (`Layer`, `State`) — Advances ordered playback layers and dispatches timed sound. `ClipPlayer.java:21`, `ClipAnimator.java:20`.

### FAUNA · `anim/core/axial`

- **AxialChain** (`Air`, `Breeze`, `Fluid`, `Params`, `Water`, `World`) — Integrates linked points with length, contact and bend constraints. `AxialChain.java:9`, `AxialBody.java:31`.
- **AxialSpec** (`DriveGroup`, `DriveRow`, `Gains`, `Head`, `Lift`, `Look`, `Section`) — Reads axial sections, gaze, lift, drive and head stabilization. `AxialSpec.java:14`, `AxialBranch.java:31`.
- **AxialTuning** — Named axial physics constants. No external reference by class name; literal constants can be inlined. `AxialTuning.java:3`.
- **Drives** (`Row`) — Filters per-bone turn drive with limits and decay. `Drives.java:5`, `AxialBody.java:13`.
- **EulerZyx** — Selects a nearby equivalent Euler solution for continuity. `EulerZyx.java:6`, `AxialGeometry.java:149`.
- **HeadSteady** — Applies damped head stabilization. `HeadSteady.java:7`, `AxialBranch.java:50`.

### FAUNA · `anim/core/axial/stage`

- **AxialBody** — Holds per-body branch status and working state. `AxialBody.java:10`, `AxialBranches.java:26`.
- **AxialBranch** — Resolved chain and its solver state. `AxialBranch.java:17`, `AxialBody.java:11`.
- **AxialBranches** — Resolves configured chains, prefixes, heads and spine. `AxialBranches.java:19`, `AxialPass.java:55`.
- **AxialDrive** — Applies weighted chain drive in each medium. `AxialDrive.java:9`, `AxialStage.java:32`.
- **AxialGeometry** — Converts world/model points and constructs arc poses. `AxialGeometry.java:15`, `AxialBranches.java:134`.
- **AxialHead** — Calculates and applies head compensation. `AxialHead.java:13`, `AxialStep.java:254`.
- **AxialHost** (`Blocks`, `Clock`) — Defines host motion, state and environment inputs. `AxialHost.java:10`, `AxialBranch.java:54`.
- **AxialStage** — Coordinates look backups, head solve and chain updates. `AxialStage.java:11`, `AxialDrive.java:50`.
- **AxialStep** — Advances or interpolates each branch and reconstructs the posed joints. `AxialStep.java:21`, `AxialStage.java:40`.
- **AxialWorld** — Queries depth, crossings and contact against local obstacles. `AxialWorld.java:11`, `AxialStep.java:226`.
- **ChainForce** — Selects the diagnostic chain forcing mode. `ChainForce.java:3`, `AxialStage.java:26`.
- **ChainStatus** — Reports the state of a solved branch. `ChainStatus.java:5`, `AxialBody.java:27`.
- **LookStage** (`Body`) — Distributes tracked look over neck and head. `LookStage.java:13`, `AxialLook.java:22`.

### FAUNA · `anim/core/binding`

- **BindingCheck** (`Names`, `Problem`) — Audits binding paths and value types against the schema. Unused in the inspected Java reference graph. `BindingCheck.java:13`.
- **BindingSchema** (`Entry`, `Kind`, `Ref`) — Declares recognized binding fields, including wildcard paths. `BindingSchema.java:12`, `BindingCheck.java:84`.
- **SignalTable** (`Kind`, `Signal`) — Describes available animation state signals. `SignalTable.java:9`, `BindingCheck.java:238`.

### FAUNA · `anim/core/clip`

- **Channel** — Locates a key interval and evaluates a channel. `Channel.java:5`, `ClipReader.java:97`.
- **Clip** (`Loop`, `Sound`) — Holds named tracks, loop behavior, duration and sound markers. `Clip.java:3`, `ClipReader.java:30`.
- **ClipReader** (`ClipFile`, `Entry`, `SourceFile`) — Parses and builds clips from animation data. `ClipReader.java:16`, `BedrockConverter.java:104`.
- **ClipSource** (`Key`, `TrackSource`) — Intermediate named track, key and sound data. `ClipSource.java:6`, `ClipReader.java:29`.
- **Easing** — Resolves interpolation curves by name. `Easing.java:10`, `Channel.java:59`.
- **Keyframe** — Stores an interpolation segment and its endpoints. `Keyframe.java:5`, `Channel.java:7`.
- **Track** — Groups rotation, translation and scale channels by bone. `Track.java:3`, `Clip.java:3`.

### FAUNA · `anim/core/engine`

- **EngineMain** — Standalone animation tooling entry point, unused by the game path. `EngineMain.java:32`.

### FAUNA · `anim/core/eyes`

- **Eyes** (`Body`, `Eye`, `Shape`, `Spec`) — Fits pupil translation and dilation to the eye geometry. `Eyes.java:21`, `EyesPass.java:33`.

### FAUNA · `anim/core/flow`

- **ClipBlend** (`Behavior`, `Clock`, `Sink`, `Source`) — Tracks entry weight, phase and layered per-bone blend. `ClipBlend.java:16`, `Drive.java:26`.
- **Drive** (`Base`) — Evaluates medium, group and clip conditions and stepping permissions. `Drive.java:20`, `DriveStage.java:49`.
- **DriveSpec** (`Entry`, `Group`, `Medium`) — Reads drive groups, entry order, gates and speed controls. `DriveSpec.java:12`, `Drive.java:24`.

### FAUNA · `anim/core/joint`

- **JointMeasure** (`Joint`) — Measures bind geometry, joint frames and angular cones for tooling. Unused in the inspected Java reference graph. `JointMeasure.java:19`.

### FAUNA · `anim/core/limb`

- **Attitude** (`Applied`, `Axis`, `Cross`, `Edges`, `Probe`, `Rule`, `Write`) — Evaluates pose channels and support-driven body rotation/translation. `Attitude.java:11`, `AttitudeSolver.java:71`.
- **AttitudeBody** — Exposes torso motion, support and rig inputs. `AttitudeBody.java:3`, `AttitudeSolver.java:122`.
- **AttitudeSolver** — Samples terrain, updates attitude and applies spring channels. `AttitudeSolver.java:23`, `AttitudePass.java:96`.
- **AttitudeState** — Retains probe, pose and interpolation history. `AttitudeState.java:8`, `AttitudeSolver.java:52`.
- **DampedSpring** — Integrates damped spring value and velocity. `DampedSpring.java:3`, `PlushEntity.java:81`.
- **Ease** — Computes bounded easing and lag. `Ease.java:3`, `AttitudeSolver.java:210`.
- **FootPlant** (`Release`) — Recognizes authored stance and holds or releases the contact. `FootPlant.java:5`, `LegReach.java:311`.
- **FootStep** (`Mode`, `Trigger`) — Plans foot release, swing arc, landing and retarget. `FootStep.java:5`, `FootPlant.java:117`.
- **GaitPlan** — Coordinates support and order across leg pairs. `GaitPlan.java:7`, `LimbRig.java:23`.
- **GaitQueries** (`Var`) — Publishes gait values to expressions. `GaitQueries.java:6`, `AttitudeSolver.java:373`.
- **GaitSpec** — Reads and blends gait settings and computes lift. `GaitSpec.java:7`, `FootStep.java:101`.
- **GripPose** (`Box`, `Hold`) — Fits limbs and curls digits around a held target. `GripPose.java:13`, `GripSolver.java:94`.
- **Ground** — Abstracts surface probes, columns, edges and clearance. `Ground.java:5`, `Stand.java:27`.
- **HingeLeg** — Solves a two-segment hinge from length and bend side. `HingeLeg.java:8`, `LegReach.java:428`.
- **LegBody** — Exposes a body and its stepping context to the solver. `LegBody.java:6`, `LegReach.java:62`.
- **LegGait** — Carries sampled gait and support signals. `LegGait.java:3`, `AttitudeBody.java:32`.
- **LegProbe** — Exposes optional per-leg debugging samples. `LegProbe.java:6`, `LegBody.java:35`.
- **LegReach** — Solves grounded limb targets and writes joint corrections. `LegReach.java:19`, `GripPose.java:32`.
- **LegTurn** (`Leg`) — Adds side-dependent leg motion during a turn. `LegTurn.java:13`, `LegTurnComponent.java:14`.
- **Limb** — Holds resolved chain geometry and contact state. `Limb.java:9`, `GripPose.java:21`.
- **LimbDebug** (`Plant`) — Limits and resets limb diagnostics. `LimbDebug.java:6`, `AttitudeSolver.java:67`.
- **LimbDef** — Describes a limb, its reach and alternative poses. `LimbDef.java:6`, `LegReach.java:67`.
- **LimbRig** — Resolves named limb joints and contact overrides. `LimbRig.java:18`, `GripPose.java:20`.
- **LimbState** — Holds moving-support state for the limb solver. `LimbState.java:6`, `LegProbe.java:17`.
- **LimbTrace** — Carries a limb trace for diagnostics. `LimbTrace.java:5`, `LegProbe.java:21`.
- **LimbTuning** — Named leg, attitude and contact tuning constants. No external reference by class name; literal constants can be inlined. `LimbTuning.java:3`.
- **MotionTrack** — Tracks support-relative movement across ticks. `MotionTrack.java:3`, `AttitudeState.java:22`.
- **PairTurns** — Coordinates turn-taking between paired feet. `PairTurns.java:3`, `LimbRig.java:52`.
- **Smoothing** — Controls optional smoothing. `Smoothing.java:3`, `Ease.java:20`.
- **Stand** — Provides a moving or stationary support reference. `Stand.java:6`, `AttitudeBody.java:8`.
- **ZLeg** (`Circle`) — Solves a chain with an additional folding joint. `ZLeg.java:7`, `LegReach.java:764`.

### FAUNA · `anim/core/math`

- **Box** — Axis-aligned box and sweep geometry. `Box.java:3`, `AxialBranch.java:53`.
- **GameMath** — Scalar interpolation, clamp and integer rounding. `GameMath.java:3`, `AxialDrive.java:44`.
- **LookFrame** — Composes gaze and rotation frames. `LookFrame.java:5`, `AttitudeSolver.java:570`.
- **Trig** — Angle wrapping and trig helpers. `Trig.java:3`, `Vec3.java:79`.
- **Vec3** — Immutable three-component vector arithmetic. `Vec3.java:3`, `Box.java:20`.

### FAUNA · `anim/core/model`

- **CompileReport** — Accumulates compile warnings, failures and totals. `CompileReport.java:11`, `FaunaCompiler.java:20`.
- **FaunaCompiler** (`ModelResult`, `RigResult`) — Compiles the rig and separate model representation. `FaunaCompiler.java:15`, `BedrockFiles.java:58`.
- **Helpers** — Builds auxiliary transforms. `Helpers.java:11`, `BonePalettes.java:85`.
- **Model** (`Material`, `Profile`) — Stores packed drawable geometry and lookup metadata. `Model.java:6`, `FaunaCompiler.java:135`.
- **ModelCompiler** (`Point`, `Work`) — Converts faces, corners and membranes to runtime tables. `ModelCompiler.java:28`, `FaunaCompiler.java:38`.
- **ModelFile** — Reads a compiled model against a rig. `ModelFile.java:6`, `ModelAssets.java:187`.
- **ModelMath** — Calculates corners and membrane geometry. `ModelMath.java:10`, `JointMeasure.java:187`.
- **Names** — Hashes model names. `Names.java:5`, `RigCompiler.java:301`.
- **RigCompiler** (`Mutable`) — Resolves rig sources and collapses geometry hierarchy. `RigCompiler.java:23`, `FaunaCompiler.java:21`.
- **RigFile** (`Compiled`) — Reads a compiled rig and builds its embedded clip file. `RigFile.java:9`, `FaunaCompiler.java:142`.

### FAUNA · `anim/core/model/codec`

- **ByteSink** — Binary output writer used inside the codec. Internal codec call paths excluded from the caller census. `ByteSink.java:6`.
- **ByteSource** — Binary input reader used inside the codec. Internal codec call paths excluded from the caller census. `ByteSource.java:8`.
- **JavaCodec** — Java implementation declared for the model codec; internals excluded. Internal codec call paths excluded from the caller census. `JavaCodec.java:25`.
- **ModelCodec** — Boundary used by model and rig readers. `ModelCodec.java:9`, `FaunaCompiler.java:28`.
- **ModelKey** — Excluded key-related class; declaration only. Internal codec call paths excluded from the caller census. `ModelKey.java:12`.
- **ModelTables** — Converted mesh tables including packed corner and UV values. `ModelTables.java:7`, `FaunaCompiler.java:38`.
- **SplitMix** — Deterministic indexed mixing helper. `SplitMix.java:3`, `ModelCompiler.java:65`.

### FAUNA · `anim/core/model/convert`

- **BedrockConverter** (`Converted`, `Geo`, `GeoBone`) — Converts Bedrock geometry and clip data into engine sources. `BedrockConverter.java:25`, `BedrockBodies.java:53`.
- **MembranePanels** — Reads and pairs membrane panel definitions. `MembranePanels.java:14`, `BedrockConverter.java:55`.

### FAUNA · `anim/core/model/membrane`

- **MembranePanel** — Describes a four-corner membrane patch and its crease. `MembranePanel.java:3`, `MembraneSeams.java:15`.
- **MembraneSeams** (`Pins`) — Finds shared seams and tapers the edge deflection. `MembraneSeams.java:8`, `MembraneMesher.java:142`.

### FAUNA · `anim/core/model/source`

- **ModelSource** (`CornerSource`, `CubeSource`, `Follow`, `MaterialSource`, `MembraneSource`) — Describes source geometry, materials and follow points. `ModelSource.java:6`, `SourceJson.java:253`.
- **RigSource** (`BoneSource`, `HelperSource`, `Removal`, `SocketSource`) — Describes input bones, helpers, removals and sockets. `RigSource.java:6`, `SourceJson.java:21`.
- **SourceJson** — Reads/writes the source representation for rigs, clips and models. `SourceJson.java:17`, `EngineMain.java:166`.

### FAUNA · `anim/core/molang`

- **AnimQueries** — Installs named queries and binds the current signal view. `AnimQueries.java:8`, `AnimationBindingResolver.java:47`.
- **Expression** — Wraps a parsed expression, fallback value and errors. `Expression.java:9`, `SpringChannelSpec.java:129`.
- **Functions** (`Body`, `Function`) — Implements the numeric function library. `Functions.java:7`, `Molang.java:132`.
- **Molang** (`Constant`, `Parser`, `Value`, `Variable`) — Tokenizes, parses, folds and evaluates the expression language. `Molang.java:11`, `AnimQueries.java:24`.
- **Namespace** — Installs a named group of variables and binds their values. `Namespace.java:8`, `SpringChannelSpec.java:19`.
- **Node** (`Assign`, `Binary`, `Block`, `Call`, `Name`, `Num`, `Ternary`, `Unary`) — Represents literal, variable, call, assignment and operator nodes. `Node.java:5`, `Molang.java:34`.
- **SignalView** — Exposes enum, boolean and scalar state. `SignalView.java:3`, `AnimQueries.java:10`.
- **SpringChannels** — Steps per-channel spring state and exposes values. `SpringChannels.java:10`, `AttitudeState.java:20`.
- **SpringChannelSpec** (`Channel`, `Names`, `Spring`, `Vars`) — Parses spring-channel defaults and validates inputs. `SpringChannelSpec.java:18`, `SpringChannels.java:23`.

### FAUNA · `anim/core/rig`

- **Bone** — Bone façade over rig topology and pose channels. `Bone.java:5`, `BoneFk.java:25`.
- **BoneAxis** — Identifies rotation, offset and scale axes. `BoneAxis.java:5`, `BoneSink.java:4`.
- **BoneFk** — Calculates local and ancestor transforms for bones. `BoneFk.java:12`, `RootScale.java:16`.
- **BoneSink** — Abstracts named axis reads and writes. `BoneSink.java:3`, `RigWrite.java:11`.
- **CubeUv** (`Face`) — Represents box or per-face UV mapping. `CubeUv.java:3`, `RigReader.java:164`.
- **Pose** — Stores mutable per-bone pose and write flags. `Pose.java:5`, `Bone.java:77`.
- **PoseFk** — Computes forward kinematics from a pose. `PoseFk.java:7`, `BoneFk.java:26`.
- **Rig** — Indexed topology, geometry, helpers and sockets. `Rig.java:7`, `Pose.java:16`.
- **RigBone** — Immutable bone definition. `RigBone.java:5`, `Bone.java:7`.
- **RigCube** — Cuboid geometry and optional baked quad data. `RigCube.java:5`, `Bone.java:49`.
- **RigCubes** — Measures cuboid bounds, centre and farthest extent. `RigCubes.java:6`, `BedrockConverter.java:209`.
- **RigHelper** — Auxiliary rig transform. `RigHelper.java:3`, `Rig.java:14`.
- **RigQuad** — Baked quad positions, texture coordinates and normal. `RigQuad.java:3`, `RigCube.java:22`.
- **RigReader** — Parses a bone hierarchy from Bedrock geometry. `RigReader.java:17`, `BedrockConverter.java:193`.
- **RigSocket** — Named rig attachment point. `RigSocket.java:3`, `Rig.java:15`.
- **RigWrite** — Records per-pass axis writes, conflicts and replay. `RigWrite.java:10`, `RootScale.java:10`.
- **RootScale** — Applies scale at the root. `RootScale.java:6`, `SizePass.java:30`.
- **Skeleton** — Pairs indexed rig and mutable pose behind bone handles. `Skeleton.java:9`, `Bone.java:6`.

### FAUNA · `anim/core/wings`

- **WingsStage** (`Body`, `State`) — Applies flight-state-gated wing correction. `WingsStage.java:8`, `WingsPass.java:16`.

### FAUNA · `anim/core/world`

- **GatherCache** (`Index`, `Source`) — Reuses gathered collision boxes until invalidated. `GatherCache.java:10`, `AxialBranch.java:51`.
- **Penetration** (`Push`, `Solids`) — Tests spheres and segments against obstacles. `Penetration.java:9`, `VoxelView.java:8`.
- **TargetLift** — Raises or redirects a target to clear obstacles. `TargetLift.java:8`, `AxialGeometry.java:53`.
- **VoxelView** — Indexes collision boxes for local voxel queries. `VoxelView.java:8`, `GatherCache.java:22`.

### FAUNA · `anim/event`

- **EventRow** — Parses clip, voice, particle, wash and timing of one event. `EventRow.java:8`, `EventTable.java:11`.
- **EventTable** — Maps event names to actions. `EventTable.java:11`, `ExpressionSchedule.java:18`.
- **ExpressionPlayer** — Fires the resolved clip, sound and particles. `ExpressionPlayer.java:10`, `ExpressionEventClient.java:33`.
- **ExpressionSchedule** — Tracks cooldowns, repeats and paired opening/closing edges. `ExpressionSchedule.java:10`, `ExpressionEventClient.java:14`.

### FAUNA · `anim/mask`

- **BoneMask** — Parses named glob-based allow/exclude bone groups. `BoneMask.java:13`, `AnimationBindingLoader.java:163`.

### FAUNA · `anim/rig`

- **BlendMemory** — Blends and relinquishes procedural pose channels. `BlendMemory.java:10`, `SwimStage.java:577`.
- **BlockChanges** — Records recent terrain changes for cache invalidation. `BlockChanges.java:3`, `AxialGame.java:75`.
- **BlockSampler** — Collects collision shapes within a bounded local window. `BlockSampler.java:24`, `AxialGame.java:58`.
- **BoneMatrices** — Computes pose/normal palettes from hierarchical bones. `BoneMatrices.java:18`, `BonePalettes.java:47`.
- **BonesSpec** — Configures head and nostril names. `BonesSpec.java:7`, `RigSpec.java:28`.
- **CarrySpec** — Sets the held-item bone, offset, scale and rotation. `CarrySpec.java:8`, `RigSpec.java:23`.
- **EntityFooting** — Adapts an entity to the footing coordinate system. `EntityFooting.java:10`, `Footing.java:55`.
- **Footing** — Defines ground/support transforms and collision access. `Footing.java:9`, `EntityFooting.java:10`.
- **FootingStand** — Adapts game footing to the core solver's support interface. `FootingStand.java:9`, `FaunaLegBody.java:37`.
- **GroundOracle** — Defines height and collision queries over a support. `GroundOracle.java:6`, `EntityFooting.java:68`.
- **LevelGroundOracle** — Implements ground queries through the Minecraft level. `LevelGroundOracle.java:15`, `EntityFooting.java:59`.
- **PoseSink** — Adapts skeleton channels for recorded rig writes. `PoseSink.java:7`, `RigRunner.java:27`.
- **RigFrame** — Packages one procedural solve's inputs and coordinate transforms. `RigFrame.java:9`, `RigPass.java:6`.
- **RiggedBody** — Defines inputs required by a fully rigged animal. `RiggedBody.java:7`, `RigFrame.java:10`.
- **RigOnlyBody** — Defines the lighter rig-only body contract. `RigOnlyBody.java:8`, `PlushEntity.java:41`.
- **RigPass** — Defines a named solve/repeat operation. `RigPass.java:3`, `RigRunner.java:24`.
- **RigReport** — Checks rig names and missing or overlapping configuration. `RigReport.java:12`, `RigRunner.java:58`.
- **RigRunner** — Runs the requested passes and replays writes. `RigRunner.java:16`, `FaunaProceduralAnimator.java:61`.
- **RigSpec** — Holds ordered passes, chains and per-pass settings. `RigSpec.java:15`, `RigFrame.java:13`.
- **RigTuning** — Named distance, gap and off-screen settings. No external reference by class name; literal constants can be inlined. `RigTuning.java:3`.
- **SizeSpec** — Parses species size adjustments. `SizeSpec.java:5`, `RigSpec.java:22`.
- **StepsSpec** — Parses contact chains, attitude, body and gait. `StepsSpec.java:21`, `RigFrame.java:14`.
- **SwimRoles** (`Along`, `Place`, `Role`, `Shape`, `Term`) — Resolves functional swimming roles on model bones. `SwimRoles.java:19`, `SwimSpec.java:22`.
- **SwimSpec** (`Floater`, `Legs`, `Track`, `Wave`, `Wings`) — Reads swim oscillation, tuck, fold and floating points. `SwimSpec.java:14`, `RigSpec.java:24`.
- **SwimStage** (`Body`, `Frame`, `Laid`, `Regime`, `Stroke`) — Produces aquatic pose deltas and waterline corrections. `SwimStage.java:27`, `SwimPass.java:21`.
- **VfxSpec** — Reads independent visual-effect switches. `VfxSpec.java:6`, `RigSpec.java:27`.
- **WingsSpec** — Chooses the wing control layer. `WingsSpec.java:5`, `RigSpec.java:25`.

### FAUNA · `anim/sample`

- **PoseCadence** — Keeps consecutive nine-channel poses and interpolates at render time. `PoseCadence.java:3`, `PoseInterpolator.java:166`.

### FAUNA · `anim/v2`

- **Ambit** — Supplies time, random selection and clip availability to a controller. `Ambit.java:6`, `ControllerMachine.java:28`.
- **BindingsV2** — Holds controllers indexed by layer. `BindingsV2.java:11`, `LayerDriver.java:28`.
- **ControllerMachine** (`Step`) — Runs state selection, dwell, interrupts and pool picks. `ControllerMachine.java:11`, `LayerDriver.java:27`.
- **ControllerSpec** (`Transition`) — Defines a controller, global transitions and named states. `ControllerSpec.java:13`, `BindingsV2.java:11`.
- **LayerDriver** (`Host`, `Play`) — Ticks controllers and applies playback, suppression and weights. `LayerDriver.java:17`, `AnimationBindingResolver.java:24`.
- **LayerSpec** (`Mode`) — Defines mask, mixing mode, easing and transition duration. `LayerSpec.java:10`, `BindingsV2.java:11`.
- **PoolEntry** — Represents one gated weighted clip choice. `PoolEntry.java:7`, `ControllerMachine.java:127`.
- **StateSpec** — Defines one state's playback, dwell, transitions and synchronization. `StateSpec.java:15`, `ControllerMachine.java:41`.

### FAUNA · `anim/validate`

- **BindingReport** (`Builder`) — Collects binding diagnostics. `BindingReport.java:6`, `AnimationBindingLoader.java:43`.
- **BindingValidator** — Validates referenced states, layers, clips, expressions and rig names. `BindingValidator.java:22`, `AnimationBindingLoader.java:64`.

### FAUNA · `attack/client/render`

- **AttackRenderTypes** — Selects render material for an attack effect. `AttackRenderTypes.java:13`, `BillboardStrategy.java:32`.
- **BlendMode** — Enumerates attack blending choices. `BlendMode.java:3`, `ProjectileRenderer.java:118`.
- **ProjectileRenderer** — Draws the active projectile render description. `ProjectileRenderer.java:38`, `LiberAnimalium.java:166`.
- **QuadSink** — Submits textured or colored quad vertices. `QuadSink.java:8`, `ProjectileRenderer.java:60`.
- **RenderInput** — Bundles input pose, time, light and geometry for a draw. `RenderInput.java:8`, `ProjectileRenderer.java:122`.
- **RenderStrategy** — Defines an effect drawing strategy. `RenderStrategy.java:3`, `BeamStrategy.java:8`.

### FAUNA · `attack/client/render/builtin`

- **BeamStrategy** — Draws beam geometry. `BeamStrategy.java:8`, `ProjectileRenderer.java:184`.
- **BillboardStrategy** — Draws a camera-facing sprite. `BillboardStrategy.java:16`, `ProjectileRenderer.java:223`.
- **CubeStrategy** — Draws a cuboid effect. `CubeStrategy.java:15`, `ProjectileRenderer.java:105`.
- **ModelBodyRenderer** — Draws a model-backed projectile. `ModelBodyRenderer.java:19`, `ProjectileRenderer.java:58`.
- **PixelQuadStrategy** — Draws a pixel quad. `PixelQuadStrategy.java:16`, `MuzzleGlowLayer.java:165`.

### FAUNA · `attack/data/render`

- **BeamRender** — Beam appearance parameters. `BeamRender.java:7`, `RenderConfig.java:6`.
- **BillboardRender** — Billboard size, texture and appearance. `BillboardRender.java:8`, `RenderConfig.java:6`.
- **CubeRender** — Cuboid appearance parameters. `CubeRender.java:7`, `RenderConfig.java:6`.
- **CurveSet** (`Curve`, `Point`) — Age-dependent render curves. `CurveSet.java:10`, `BillboardRender.java:15`.
- **ModelRender** — Model id, texture and draw parameters. `ModelRender.java:8`, `RenderConfig.java:6`.
- **PixelQuadRender** — Pixel-quad size and orientation parameters. `PixelQuadRender.java:9`, `RenderConfig.java:6`.
- **RenderConfig** — Tagged render-description codec. `RenderConfig.java:6`, `BeamRender.java:7`.

### FAUNA · `body/anim/binding`

- **AnimationBindingLoader** — Loads, validates, caches and invalidates species bindings. `AnimationBindingLoader.java:37`, `AnimationBindingResolver.java:32`.
- **AnimationBindingResolver** (`Host`) — Connects entity state and event requests to layer controllers. `AnimationBindingResolver.java:23`, `FaunaBase.java:2091`.
- **AnimationBindingTable** — Resolved species binding, masks, rig and steps. `AnimationBindingTable.java:11`, `AnimationBindingLoader.java:41`.
- **AnimSignals** (`BoolFn`, `EnumFn`, `ScalarFn`) — Reads game state through named signals. `AnimSignals.java:26`, `AnimationBindingLoader.java:65`.
- **AnimSignalSync** — Packs and unpacks network animation signals. `AnimSignalSync.java:7`, `AnimSignals.java:277`.
- **BindingSource** (`Model`) — Resolves templates, parameters, presets and derived model fields. `BindingSource.java:23`, `AnimationBindingLoader.java:113`.
- **BodyStyle** (`Line`) — Derives torso motion channels from style and morphology. `BodyStyle.java:19`, `BindingSource.java:409`.
- **PlayBehavior** — Enumerates loop, play-once and hold choices. `PlayBehavior.java:5`, `ClipPlayer.java:99`.
- **StateSnapshot** — Captures entity signals for consistent evaluation. `StateSnapshot.java:8`, `AnimationBindingResolver.java:26`.

### FAUNA · `debug/client`

- **FaunaDebugClient** — Keeps recent network snapshots and selects the looked-at subject. `FaunaDebugClient.java:13`, `FaunaLayers.java:41`.
- **FaunaLayers** — Toggles diagnostic layers individually or in solo mode. `FaunaLayers.java:7`, `AttitudePass.java:119`.
- **GripWatch** — Holds transient grip inspection settings. `GripWatch.java:3`, `GripPass.java:29`.
- **LegReachDebugRenderer** (`Line`) — Draws recorded lines, crosses and spheres for foot targets. `LegReachDebugRenderer.java:22`, `AttitudePass.java:184`.

### FAUNA · `genetics/client`

- **CacheEviction** — Evicts the oldest unreferenced entry. `CacheEviction.java:9`, `GeneticsTextureCache.java:40`.
- **GeneticsTextureCache** (`CachedTexture`) — Owns composed textures and their reference counts. `GeneticsTextureCache.java:23`, `DragonPortrait.java:160`.
- **GeneticsTextureCompositor** — Composes enabled recolored layers in order. `GeneticsTextureCompositor.java:21`, `GeneticsTextureCache.java:27`.
- **PaletteLayerResolver** (`PaletteBlendResult`) — Chooses mask, palette and visibility per layer. `PaletteLayerResolver.java:16`, `GeneticsTextureCompositor.java:23`.
- **PaletteRecolorer** — Converts encoded mask shades into palette colors. `PaletteRecolorer.java:15`, `GeneticsTextureCompositor.java:129`.

### FAUNA · `render`

- **AttitudePass** — Applies interpolated torso attitude. `AttitudePass.java:26`, `AxialGame.java:252`.
- **AxialGame** — Adapts world and motion inputs to axial simulation. `AxialGame.java:35`, `AxialPass.java:49`.
- **AxialLook** (`Tracker`) — Reads gaze and runs look distribution. `AxialLook.java:12`, `FaunaProceduralAnimator.java:48`.
- **AxialPass** (`Entry`) — Resolves and advances or decimates axial branches. `AxialPass.java:20`, `FaunaProceduralAnimator.java:53`.
- **BedrockBodies** (`Converted`) — Applies banking correction. `BedrockBodies.java:22`, `CompiledBodies.java:79`.
- **BodyBankPass** — Converts fallback Bedrock assets and caches both hits and misses. `BodyBankPass.java:12`, `FaunaProceduralAnimator.java:45`.
- **BodyPass** — Applies body pose from the attitude solver. `BodyPass.java:6`, `FaunaProceduralAnimator.java:50`.
- **BodyWatch** (`Frame`, `Pose`, `Stats`) — Records selected torso and pose diagnostics. `BodyWatch.java:33`, `FaunaProceduralAnimator.java:119`.
- **BonePalettes** (`Frame`, `State`) — Builds and exposes per-body pose, normals and helper palettes. `BonePalettes.java:16`, `FaunaProceduralAnimator.java:156`.
- **BoneSpots** (`Spot`) — Caches extracted body-relative bone locations. `BoneSpots.java:8`, `FaunaRenderer.java:849`.
- **ChainForceSwitch** — Selects diagnostic chain forcing. `ChainForceSwitch.java:5`, `AxialPass.java:68`.
- **ChainWatch** (`History`, `Particle`, `Stats`, `Step`) — Captures selected chain state for debugging. `ChainWatch.java:22`, `AxialGame.java:315`.
- **CompiledBodies** (`Body`, `Look`) — Chooses rig/model/texture and caches compiled bodies. `CompiledBodies.java:13`, `FaunaRenderer.java:172`.
- **CubeMesh** — Bakes cuboid geometry and caches measured bounds. `CubeMesh.java:12`, `FaunaRenderer.java:808`.
- **DetachedBodies** (`Seen`) — Releases transient render records for detached animals. `DetachedBodies.java:9`, `FaunaRenderer.java:934`.
- **ExtractPass** — Extracts tracked data and detects wingbeat extrema. `ExtractPass.java:13`, `FaunaProceduralAnimator.java:44`.
- **EyesPass** (`Look`) — Binds mood, gaze and authored channels for pupil rendering. `EyesPass.java:18`, `FaunaProceduralAnimator.java:49`.
- **FaunaLayer** — Defines whole-body and per-bone rendering callbacks. `FaunaLayer.java:6`, `FaunaRenderer.java:136`.
- **FaunaProceduralAnimator** — Registers and dispatches relative/world procedural passes. `FaunaProceduralAnimator.java:31`, `BodyBankPass.java:25`.
- **FaunaRenderer** (`HeadExtractionLayer`, `RiderSeat`, `LayeredContext`, `SeatStandIn`, `Skin`, `WingTipPositionCache`) — Runs FAUNA animal draw, pose, textures, layers and culling. `FaunaRenderer.java:86`, `DetachedBodies.java:31`.
- **FaunaRenderTypes** (`Kind`, `Sort`) — Builds materials and species render types. `FaunaRenderTypes.java:24`, `FaunaRenderer.java:239`.
- **GripPass** — Applies the grip solver to held targets. `GripPass.java:14`, `FaunaProceduralAnimator.java:306`.
- **HitboxPass** — Extracts multipart positions from the rendered pose. `HitboxPass.java:18`, `FaunaProceduralAnimator.java:56`.
- **LegTurnPass** — Applies local turning-leg deltas. `LegTurnPass.java:8`, `FaunaProceduralAnimator.java:47`.
- **LimbsPass** — Runs the reach solver when the rig and LOD permit. `LimbsPass.java:11`, `FaunaProceduralAnimator.java:52`.
- **ModelAssets** (`Compiled`) — Loads compiled assets and constructs drawable rigs. `ModelAssets.java:26`, `BedrockBodies.java:30`.
- **ModelMesh** — Constructs drawable mesh geometry with bone and face references. `ModelMesh.java:18`, `FaunaRenderer.java:824`.
- **PinRecorder** (`Recording`) — Records input/output pose witnesses. `PinRecorder.java:27`, `FaunaProceduralAnimator.java:54`.
- **PoseInterpolator** (`Path`, `State`) — Caches authoritative poses and interpolates draw frames. `PoseInterpolator.java:11`, `AttitudePass.java:111`.
- **RenderContext** — Supplies body, material, stack and light to draw callbacks. `RenderContext.java:10`, `FaunaLayer.java:7`.
- **RenderPassContext** — Tracks extraction scope and entry transform. `RenderPassContext.java:6`, `FaunaRenderer.java:970`.
- **RiderMatrixDataflow** — Holds current rider matrix and its render timestamp. `RiderMatrixDataflow.java:9`, `FaunaRenderer.java:850`.
- **RigAttitudeBody** — Adapts a game animal to the torso solver. `RigAttitudeBody.java:16`, `AttitudePass.java:96`.
- **RiggedRenderer** — Runs procedural poses on lighter rig-only entities. `RiggedRenderer.java:11`, `PlushRenderer.java:27`.
- **RigGeometry** — Obtains bone bounds and endpoints. `RigGeometry.java:11`, `AxialPass.java:62`.
- **RigLod** (`Rung`) — Selects a distance rung with hysteresis. `RigLod.java:13`, `AxialGame.java:320`.
- **SizePass** — Applies configured body size. `SizePass.java:12`, `FaunaProceduralAnimator.java:42`.
- **SkeletonRenderer** — Implements skeleton draw and recursive cuboid traversal. `SkeletonRenderer.java:43`, `FaunaRenderer.java:86`.
- **SwimPass** (`Swimmer`) — Runs the aquatic solver on a body. `SwimPass.java:20`, `FaunaProceduralAnimator.java:46`.
- **WatchFiles** (`Opened`) — Opens and closes optional diagnostic output. `WatchFiles.java:14`, `BodyWatch.java:81`.
- **WingsPass** (`Flier`) — Applies the wing stage to a flying animal. `WingsPass.java:15`, `FaunaProceduralAnimator.java:51`.
- **WornModels** — Draws extra worn models and samples their surfaces. `WornModels.java:14`, `NightmareImmolationLayer.java:84`.

### FAUNA · `render/gpu`

- **BonePaletteTexture** — Packs and uploads transform/normal rows. `BonePaletteTexture.java:12`, `GpuSkin.java:156`.
- **DrawRefusals** — Deduplicates reasons for refused draws. `DrawRefusals.java:10`, `FaunaShaders.java:94`.
- **FaunaShaders** — Registers programs and tracks capability and shader-pack state. `FaunaShaders.java:24`, `FeedbackOutputs.java:31`.
- **FeedbackOutputs** (`Output`, `Slots`) — Reuses transform-feedback output buffers. `FeedbackOutputs.java:15`, `ModelFeedback.java:50`.
- **GpuParticle** — Defines a GPU particle that emits a per-instance record. `GpuParticle.java:8`, `GpuParticles.java:74`.
- **GpuParticles** (`Anchor`, `Batch`, `Quad`) — Owns particle batches, uploads records and generates camera quads. `GpuParticles.java:46`, `FaunaShaders.java:107`.
- **GpuSheetParticle** — Supplies sprite and size handling for GPU sheet particles. `GpuSheetParticle.java:9`, `BreathPuffParticle.java:12`.
- **GpuSkin** (`Decline`, `Drawn`, `Mode`) — Chooses immediate, instanced or feedback mesh draw. `GpuSkin.java:23`, `InstancedBatches.java:254`.
- **InstancedBatches** (`Batch`, `Overlay`) — Groups compatible skinned instances and packs rows. `InstancedBatches.java:27`, `GpuSkin.java:110`.
- **IrisEntityFormat** — Describes the shader-pack-compatible entity vertex layout. `IrisEntityFormat.java:10`, `FaunaShaders.java:104`.
- **IrisQuad** — Computes normals, tangents and UV centres. `IrisQuad.java:3`, `ModelMesh.java:131`.
- **LayeredConsumer** — Writes the texture-array layer into vertices. `LayeredConsumer.java:14`, `SpeciesBatches.java:35`.
- **LayeredEntityFormat** — Defines the vertex layout with layer index. `LayeredEntityFormat.java:9`, `FaunaShaders.java:97`.
- **ModelBatches** (`Batch`) — Batches compiled geometry by material and table identity. `ModelBatches.java:23`, `ModelFeedback.java:171`.
- **ModelCheck** — Compares generated model coordinates in a diagnostic request. `ModelCheck.java:20`, `ModelSkin.java:133`.
- **ModelFeedback** (`Deferred`) — Emits compiled-mesh vertices into feedback buffers. `ModelFeedback.java:34`, `FaunaShaders.java:106`.
- **ModelSkin** — Selects direct or feedback draw for compiled bodies/worn pieces. `ModelSkin.java:21`, `DrawRefusals.java:22`.
- **ModelTables** — Caches GPU geometry lookup tables per model. `ModelTables.java:15`, `ModelBatches.java:27`.
- **RenderPasses** — Counts camera and shadow stages/draws. `RenderPasses.java:3`, `ModelFeedback.java:261`.
- **SkinnedFeedback** (`Iris`) — Emits skinned vertices for compatible external pipelines. `SkinnedFeedback.java:30`, `FaunaShaders.java:105`.
- **SkinnedFormat** — Defines baked skinned vertex attributes. `SkinnedFormat.java:9`, `FaunaShaders.java:95`.
- **SkinnedMesh** (`Canonical`) — Caches baked VBOs, worn variants and canonical species meshes. `SkinnedMesh.java:17`, `GpuSkin.java:61`.
- **SpeciesBatches** — Opens and flushes deferred batches at client render stages. `SpeciesBatches.java:16`, `GpuSkin.java:284`.
- **SpeciesTextureArrays** (`Pixels`, `SpeciesArray`) — Manages per-species texture-array layers and uploads. `SpeciesTextureArrays.java:28`, `FaunaRenderTypes.java:99`.

### FAUNA · `render/layer`

- **BoneAudience** — Lets a layer declare which bones it needs. `BoneAudience.java:6`, `CarriedItemLayer.java:21`.
- **BoneNames** — Caches names matching per-bone criteria. `BoneNames.java:12`, `CarriedItemLayer.java:57`.
- **CarriedItemLayer** — Draws an item at the carrying bone. `CarriedItemLayer.java:21`, `FaunaRenderer.java:151`.
- **LayerAudience** (`Declarer`) — Restricts per-bone layer callbacks to declared audiences. `LayerAudience.java:8`, `FaunaRenderer.java:109`.
- **MuzzleGlowLayer** (`Frame`) — Draws a muzzle charge overlay and additive geometry. `MuzzleGlowLayer.java:27`, `FaunaRenderer.java:152`.
- **StuckArrowLayer** (`Surface`) — Attaches embedded arrows to selected cube faces. `StuckArrowLayer.java:29`, `FaunaRenderer.java:153`.
- **WingMembraneLayer** — Hides redundant legacy wing canvas bones. `WingMembraneLayer.java:12`, `FaunaRenderer.java:150`.
- **WornMembranes** — Draws and samples membrane panels on worn surfaces. `WornMembranes.java:33`, `NightmareImmolationLayer.java:87`.

### FAUNA · `render/limbs`

- **FaunaLegBody** — Adapts game state to the leg solver. `FaunaLegBody.java:29`, `LimbReachComponent.java:172`.
- **Footfalls** — Converts a solved contact into footfall effects. `Footfalls.java:11`, `LimbReachComponent.java:174`.
- **GripSolver** — Fits limbs and digits to a held body. `GripSolver.java:37`, `LimbReachComponent.java:114`.
- **LimbReadout** — Formats joint and contact readouts. `LimbReadout.java:20`, `FaunaLegBody.java:139`.
- **LimbWatch** (`Second`) — Records selected limb diagnostics. `LimbWatch.java:26`, `FaunaLegBody.java:129`.

### FAUNA · `render/membrane`

- **MembraneFlex** (`FrameParams`) — Computes fold- and speed-dependent crease displacement. `MembraneFlex.java:13`, `MembraneProfiles.java:43`.
- **MembraneMesher** — Tessellates or samples a deflected membrane panel. `MembraneMesher.java:12`, `WornMembranes.java:34`.
- **MembraneProfiles** — Computes dynamic heights for compiled membrane profiles. `MembraneProfiles.java:11`, `ModelCheck.java:34`.

### FAUNA · `render/nametag`

- **NametagLooks** — Draws and caches a named genetic preset. `NametagLooks.java:14`, `NametagSkinManager.java:30`.
- **NametagSkinConfig** — Describes a named skin or composed look. `NametagSkinConfig.java:7`, `NametagSkinManager.java:22`.
- **NametagSkinManager** — Loads per-species custom-name texture/preset maps. `NametagSkinManager.java:19`, `FaunaRenderer.java:739`.

### FAUNA · `render/vfx`

- **ColdBreath** — Gates and emits cold exhalation. `ColdBreath.java:17`, `SwimBubbles.java:33`.
- **FaunaFlightParticleHelper** (`SurfaceDetectionResult`, `SurfaceType`) — Converts low flight and wingbeats to dust, spray and waves. `FaunaFlightParticleHelper.java:29`, `ExtractPass.java:80`.
- **FaunaWingTrail** — Stores a bounded wingtip point history. `FaunaWingTrail.java:5`, `FaunaWingTrailManager.java:10`.
- **FaunaWingTrailManager** — Tracks left and right trails and their strength. `FaunaWingTrailManager.java:8`, `FaunaBase.java:441`.
- **FaunaWingTrailRenderer** — Draws tapered trailing ribbons. `FaunaWingTrailRenderer.java:15`, `FaunaRenderer.java:1017`.
- **FaunaWingTrailTexture** — Updates the procedural trail texture. `FaunaWingTrailTexture.java:8`, `FaunaWingTrailRenderer.java:19`.
- **FootDust** — Emits substrate-dependent puffs on solved contacts. `FootDust.java:12`, `Footfalls.java:45`.
- **LightningBoltRenderer** (`LightningSegment`, `LightningStrike`, `QuadCache`) — Draws seeded electrical strike segments. `LightningBoltRenderer.java:18`, `BeamStrategy.java:15`.
- **NoseRule** — Resolves nose/nostril bones for effects. `NoseRule.java:10`, `ColdBreath.java:48`.
- **SleepBubbleParticle** (`Provider`) — Simulates a swelling, fading or submerged bubble. `SleepBubbleParticle.java:16`, `SwimBubbles.java:72`.
- **SleepBubbles** — Times sleeping nose bubbles. `SleepBubbles.java:19`, `FaunaBase.java:2804`.
- **SwimBubbles** — Times submerged awake exhalations. `SwimBubbles.java:17`, `FaunaBase.java:2805`.
- **SwimWake** — Cuts swimming wakes and handles water entry. `SwimWake.java:19`, `FaunaBase.java:2880`.
- **WaterSpray** — Emits spray at wakes, beats and crests. `WaterSpray.java:12`, `FaunaFlightParticleHelper.java:58`.
- **WaterSprayParticle** (`Provider`) — Animates a water spray sprite. `WaterSprayParticle.java:15`, `LiberAnimalium.java:162`.
- **WingWashGround** — Selects a surface material and debris family. `WingWashGround.java:11`, `FaunaFlightParticleHelper.java:170`.
- **WingWashParticle** (`DebrisProvider`, `DustProvider`) — Animates ground-colored wing wash particles. `WingWashParticle.java:19`, `LiberAnimalium.java:159`.

### FAUNA · `render/waves`

- **FaunaWaveManager** — Owns client wave tiles, impulses, exchange and expiry. `FaunaWaveManager.java:25`, `FaunaFlightParticleHelper.java:57`.
- **WaveConstants** — Named surface-simulation settings. No external reference by class name; literal constants can be inlined. `WaveConstants.java:3`.

### FAUNA · `render/waves/render`

- **WaveDynamicTexture** — Updates per-tile wave color/opacity texture. `WaveDynamicTexture.java:10`, `WaveRenderer.java:36`.
- **WaveRelief** — Converts surface height/slope into visible relief and shading. `WaveRelief.java:3`, `WaveRenderer.java:95`.
- **WaveRenderer** — Culls and draws active water tiles. `WaveRenderer.java:27`, `LibraryClientEvents.java:30`.
- **WaveRenderTypes** — Creates the wave-surface material. `WaveRenderTypes.java:11`, `WaveDynamicTexture.java:33`.

### FAUNA · `render/waves/simulation`

- **WaveSimulationChunk** — Advances a bordered height field and distributes impulses. `WaveSimulationChunk.java:3`, `FaunaWaveManager.java:27`.

### Binding, rig and particle assets

- **animation_bindings/deadly_nadder.json** — Species override extending dragon; declared chain lengths: neck 3, head 1, tail 8, spine 3, left wing 1, right wing 1, root 1. Local controller sections: grip, overlay, attack. `animation_bindings/deadly_nadder.json:rig.chains`, `animation_bindings/deadly_nadder.json:controllers`, `animation_bindings/deadly_nadder.json:extends`.
- **animation_bindings/default.json** — Fallback binding extending dragon; no local named chain entries. Local controller sections: overlay, attack, grip. `animation_bindings/default.json:rig.chains`, `animation_bindings/default.json:controllers`, `animation_bindings/default.json:extends`.
- **animation_bindings/gronckle.json** — Species override extending dragon; declared chain lengths: neck 1, head 1, tail 2, spine 3, left wing 1, right wing 1, root 1. Local controller sections: grip, attack. `animation_bindings/gronckle.json:rig.chains`, `animation_bindings/gronckle.json:controllers`, `animation_bindings/gronckle.json:extends`.
- **animation_bindings/hideous_zippleback.json** — Species override extending dragon; declared chain lengths: neck 7, head 1, tail 4, tail fork 9, spine 3, left wing 1, right wing 1, root 1. Local controller sections: grip, attack. `animation_bindings/hideous_zippleback.json:rig.chains`, `animation_bindings/hideous_zippleback.json:controllers`, `animation_bindings/hideous_zippleback.json:extends`.
- **animation_bindings/hobgobbler.json** — Species override extending dragon; declared chain lengths: neck 1, head 1, tail 4, spine 3, left wing 1, right wing 1, root 1. Local controller sections: overlay, attack, grip. `animation_bindings/hobgobbler.json:rig.chains`, `animation_bindings/hobgobbler.json:controllers`, `animation_bindings/hobgobbler.json:extends`.
- **animation_bindings/monstrous_nightmare.json** — Species override extending dragon; declared chain lengths: neck 5, head 1, tail 10, spine 3, left leg 5, right leg 5, left wing 3, right wing 3, root 1. Local controller sections: grip, attack. `animation_bindings/monstrous_nightmare.json:rig.chains`, `animation_bindings/monstrous_nightmare.json:controllers`, `animation_bindings/monstrous_nightmare.json:extends`.
- **animation_bindings/nightfury.json** — Species override extending dragon; declared chain lengths: neck 2, head 1, tail 7, spine 3, left wing 1, right wing 1, root 1. Local controller sections: grip, fidget, overlay, attack. `animation_bindings/nightfury.json:rig.chains`, `animation_bindings/nightfury.json:controllers`, `animation_bindings/nightfury.json:extends`.
- **animation_bindings/skrill.json** — Species override extending dragon; declared chain lengths: neck 2, head 1, tail 7, spine 3, left wing 1, right wing 1, root 1. Local controller sections: grip, overlay, attack. `animation_bindings/skrill.json:rig.chains`, `animation_bindings/skrill.json:controllers`, `animation_bindings/skrill.json:extends`.
- **animation_bindings/speed_stinger.json** — Species override extending dragon; declared chain lengths: neck 2, head 1, tail 8, spine 3, root 1. Local controller sections: overlay, attack, grip. `animation_bindings/speed_stinger.json:rig.chains`, `animation_bindings/speed_stinger.json:controllers`, `animation_bindings/speed_stinger.json:extends`.
- **animation_bindings/templates/dragon.json** — Shared layer stack, medium drives, event defaults, masks and pass order. `animation_bindings/templates/dragon.json:rig.drive`.
- **animation_bindings/templates/swim.json** — Preset definitions: croc, doggy, duck, serpent, thrash, wader, cork, fish; fish is unused by the ten named dragon presets. `animation_bindings/templates/swim.json:fish`.
- **animation_bindings/terrible_terror.json** — Species override extending dragon; declared chain lengths: neck 2, head 1, tail 8, spine 3, left wing 1, right wing 1, root 1. Local controller sections: attack, grip. `animation_bindings/terrible_terror.json:rig.chains`, `animation_bindings/terrible_terror.json:controllers`, `animation_bindings/terrible_terror.json:extends`.
- **animation_bindings/whispering_death.json** — Species override extending dragon; declared chain lengths: neck 2, head 1, tail 17, spine 3, left wing 1, right wing 1, root 1. Local controller sections: attack, grip. `animation_bindings/whispering_death.json:rig.chains`, `animation_bindings/whispering_death.json:controllers`, `animation_bindings/whispering_death.json:extends`.
- **rigs/fish_plush.json** — axial-only plush rig, chain joint counts: fin_top (1), fin_bottom (1), tail_top (1), tail_bottom (1), eye_top (1), eye_bottom (1). `rigs/fish_plush.json:passes`, `rigs/fish_plush.json:chains`, `rigs/fish_plush.json:axial`, `PlushKind.java:84`.
- **rigs/fury_plush.json** — axial-only plush rig, chain joint counts: head_chain (1), left_ear (1), right_ear (1), tail (4), leftArm (1), rightArm (1), leftLeg (1), rightLeg (1), leftWing (1), rightWing (1). `rigs/fury_plush.json:passes`, `rigs/fury_plush.json:chains`, `rigs/fury_plush.json:axial`, `PlushKind.java:84`.
- **rigs/nightmare_plush.json** — axial-only plush rig, chain joint counts: neck (3), l_wing (3), r_wing (3), l_leg (2), r_leg (2), tail (5). `rigs/nightmare_plush.json:passes`, `rigs/nightmare_plush.json:chains`, `rigs/nightmare_plush.json:axial`, `PlushKind.java:84`.
- **rigs/sheep_plush.json** — axial-only plush rig, chain joint counts: head_chain (1), left_ear (1), right_ear (1), tail (1), l_arm (1), r_arm (1), l_leg (1), r_leg (1). `rigs/sheep_plush.json:passes`, `rigs/sheep_plush.json:chains`, `rigs/sheep_plush.json:axial`, `PlushKind.java:84`.
- **rigs/skrill_plush.json** — axial-only plush rig, chain joint counts: neck (3), l_wing (2), r_wing (2), l_leg (3), r_leg (3), tail (4). `rigs/skrill_plush.json:passes`, `rigs/skrill_plush.json:chains`, `rigs/skrill_plush.json:axial`, `PlushKind.java:84`.
- **rigs/speedstinger_plush.json** — axial-only plush rig, chain joint counts: neck (2), l_arm (3), r_arm (3), l_leg (3), r_leg (3), tail (5). `rigs/speedstinger_plush.json:passes`, `rigs/speedstinger_plush.json:chains`, `rigs/speedstinger_plush.json:axial`, `PlushKind.java:84`.
- **rigs/steak_plush.json** — axial-only plush rig, chain joint counts: tail (1). `rigs/steak_plush.json:passes`, `rigs/steak_plush.json:chains`, `rigs/steak_plush.json:axial`, `PlushKind.java:84`.
- **rigs/terror_plush.json** — axial-only plush rig, chain joint counts: neck (3), r_arm (1), l_arm (1), r_leg (1), l_leg (1), RightWing (1), LeftWing (1), tail (4). `rigs/terror_plush.json:passes`, `rigs/terror_plush.json:chains`, `rigs/terror_plush.json:axial`, `PlushKind.java:84`.
- **particles/attack_particle.json** — white pixel for data-driven effects, 1 sprite reference. `particles/attack_particle.json:textures`.
- **particles/breath_puff.json** — vanilla generic puff sequence, 8 sprite references. `particles/breath_puff.json:textures`.
- **particles/sleep_bubble.json** — vanilla bubble, 1 sprite reference. `particles/sleep_bubble.json:textures`.
- **particles/water_spray.json** — vanilla splash sequence, 4 sprite references. `particles/water_spray.json:textures`.
- **particles/wing_debris.json** — six substrate families of six frames, 36 sprite references. `particles/wing_debris.json:textures`.
- **particles/wing_dust.json** — custom dust sequence, 8 sprite references. `particles/wing_dust.json:textures`.

### Shader assets and D355 alternatives

The last column is an inferred route to the visible effect using Nublar’s cuboid GeckoLib models and standard Minecraft materials. A CPU alternative preserves the look without promising the same throughput. Each cutout descriptor below has the same parsed JSON as its non-cutout companion; material state is selected in Java. `FaunaRenderTypes.java:51`, `FaunaRenderTypes.java:67`, `FaunaShaders.java:95`.

| Asset | Purpose and evidence | Route without custom shaders |
|---|---|---|
| `shaders/core/fauna_cubes.json` | Expand compact cube, face, corner and membrane tables into posed geometry. Selects `faunaengine:fauna_cubes` and `faunaengine:fauna_instanced`. `shaders/core/fauna_cubes.json:vertex`, `shaders/core/fauna_cubes.json:fragment`, `ModelBatches.java:272`. | Use the cuboid model directly; omit compiled tables. |
| `shaders/core/fauna_cubes.vsh` | Expand compact cube, face, corner and membrane tables into posed geometry. Vertex stage transforms/forwards only the attributes needed for this pass. `ModelBatches.java:272`, `shaders/core/fauna_cubes.json:vertex`, `shaders/core/fauna_cubes.vsh:112`. | Use the cuboid model directly; omit compiled tables. |
| `shaders/core/fauna_cubes_cutout.json` | Expand compact cube, face, corner and membrane tables into posed geometry. Selects `faunaengine:fauna_cubes` and `faunaengine:fauna_instanced`. `shaders/core/fauna_cubes_cutout.json:vertex`, `shaders/core/fauna_cubes_cutout.json:fragment`, `ModelBatches.java:272`. | Use the cuboid model directly; omit compiled tables. |
| `shaders/core/fauna_cubes_feedback.vsh` | Emit compiled cube/membrane geometry into a feedback buffer. `ModelFeedback.java:66`. | Use normal entity buffers and ordinary cuboid wing pieces. |
| `shaders/core/fauna_feedback.vsh` | Emit posed mesh vertices with UV, normals and tangents for shader-pack compatibility. `SkinnedFeedback.java:55`. | Submit the same cuboids through Minecraft’s normal entity buffers. |
| `shaders/core/fauna_instanced.fsh` | Sample the array skin, discard alpha below 0.1, apply tint, overlay, lighting and fog. `InstancedBatches.java:244`, `shaders/core/fauna_instanced.json:fragment`, `shaders/core/fauna_instanced.fsh:32`. | Share cached model topology and vanilla render types; draw each pose normally. |
| `shaders/core/fauna_instanced.json` | Select animal-specific transforms, color, light and skin from shared instance data. Selects `faunaengine:fauna_instanced` and `faunaengine:fauna_instanced`. `shaders/core/fauna_instanced.json:vertex`, `shaders/core/fauna_instanced.json:fragment`, `InstancedBatches.java:244`. | Share cached model topology and vanilla render types; draw each pose normally. |
| `shaders/core/fauna_instanced.vsh` | Select animal-specific transforms, color, light and skin from shared instance data. Vertex stage transforms/forwards only the attributes needed for this pass. `InstancedBatches.java:244`, `shaders/core/fauna_instanced.json:vertex`, `shaders/core/fauna_instanced.vsh:52`. | Share cached model topology and vanilla render types; draw each pose normally. |
| `shaders/core/fauna_instanced_cutout.json` | Select animal-specific transforms, color, light and skin from shared instance data. Selects `faunaengine:fauna_instanced` and `faunaengine:fauna_instanced`. `shaders/core/fauna_instanced_cutout.json:vertex`, `shaders/core/fauna_instanced_cutout.json:fragment`, `InstancedBatches.java:244`. | Share cached model topology and vanilla render types; draw each pose normally. |
| `shaders/core/fauna_membrane.fsh` | Sample the array skin, discard alpha below 0.1, apply tint, overlay, lighting and fog. `FaunaShaders.java:97`, `shaders/core/fauna_membrane.json:fragment`, `shaders/core/fauna_membrane.fsh:31`. | For a later wing, pose cuboid panels and use an ordinary cutout or translucent material. |
| `shaders/core/fauna_membrane.json` | Draw already-positioned membrane vertices with light, fog and the selected array layer. Selects `faunaengine:fauna_membrane` and `faunaengine:fauna_membrane`. `shaders/core/fauna_membrane.json:vertex`, `shaders/core/fauna_membrane.json:fragment`, `FaunaShaders.java:97`. | For a later wing, pose cuboid panels and use an ordinary cutout or translucent material. |
| `shaders/core/fauna_membrane.vsh` | Draw already-positioned membrane vertices with light, fog and the selected array layer. Vertex stage transforms/forwards only the attributes needed for this pass. `FaunaShaders.java:97`, `shaders/core/fauna_membrane.json:vertex`, `shaders/core/fauna_membrane.vsh:54`. | For a later wing, pose cuboid panels and use an ordinary cutout or translucent material. |
| `shaders/core/fauna_membrane_cutout.json` | Draw already-positioned membrane vertices with light, fog and the selected array layer. Selects `faunaengine:fauna_membrane` and `faunaengine:fauna_membrane`. `shaders/core/fauna_membrane_cutout.json:vertex`, `shaders/core/fauna_membrane_cutout.json:fragment`, `FaunaShaders.java:97`. | For a later wing, pose cuboid panels and use an ordinary cutout or translucent material. |
| `shaders/core/fauna_outline.json` | Configure the vanilla outline program for this vertex layout. Selects `minecraft:rendertype_outline` and `minecraft:rendertype_outline`. `shaders/core/fauna_outline.json:vertex`, `shaders/core/fauna_outline.json:fragment`, `FaunaShaders.java:104`. | Use the vanilla outline buffer. |
| `shaders/core/fauna_overlay.fsh` | Discard alpha below 0.1 and fog-fade the tinted overlay. `GpuSkin.java:165`, `shaders/core/fauna_overlay.json:fragment`, `shaders/core/fauna_overlay.fsh:27`. | Use a normal GeckoLib render layer and a fullbright mask where required. |
| `shaders/core/fauna_overlay.json` | Pose and texture an extra colored overlay on the skin. Selects `faunaengine:fauna_overlay` and `faunaengine:fauna_overlay`. `shaders/core/fauna_overlay.json:vertex`, `shaders/core/fauna_overlay.json:fragment`, `GpuSkin.java:165`. | Use a normal GeckoLib render layer and a fullbright mask where required. |
| `shaders/core/fauna_overlay.vsh` | Pose and texture an extra colored overlay on the skin. Vertex stage transforms/forwards only the attributes needed for this pass. `GpuSkin.java:165`, `shaders/core/fauna_overlay.json:vertex`, `shaders/core/fauna_overlay.vsh:31`. | Use a normal GeckoLib render layer and a fullbright mask where required. |
| `shaders/core/fauna_particle_feedback.vsh` | Expand interpolated particle records into colored, lit sprite corners. `GpuParticles.java:105`. | Use vanilla particle sheets or CPU-emitted camera-facing quads. |
| `shaders/core/fauna_skinned.fsh` | Sample the array skin, discard alpha below 0.1, apply tint, overlay, lighting and fog. `FaunaShaders.java:95`, `shaders/core/fauna_skinned.json:fragment`, `shaders/core/fauna_skinned.fsh:32`. | Submit posed GeckoLib cubes and a cached CPU-composed skin. |
| `shaders/core/fauna_skinned.json` | Draw a lit, textured animal from a rigid bone palette. Selects `faunaengine:fauna_skinned` and `faunaengine:fauna_skinned`. `shaders/core/fauna_skinned.json:vertex`, `shaders/core/fauna_skinned.json:fragment`, `FaunaShaders.java:95`. | Submit posed GeckoLib cubes and a cached CPU-composed skin. |
| `shaders/core/fauna_skinned.vsh` | Draw a lit, textured animal from a rigid bone palette. Vertex stage transforms/forwards only the attributes needed for this pass. `FaunaShaders.java:95`, `shaders/core/fauna_skinned.json:vertex`, `shaders/core/fauna_skinned.vsh:56`. | Submit posed GeckoLib cubes and a cached CPU-composed skin. |
| `shaders/core/fauna_skinned_cutout.json` | Draw a lit, textured animal from a rigid bone palette. Selects `faunaengine:fauna_skinned` and `faunaengine:fauna_skinned`. `shaders/core/fauna_skinned_cutout.json:vertex`, `shaders/core/fauna_skinned_cutout.json:fragment`, `FaunaShaders.java:95`. | Submit posed GeckoLib cubes and a cached CPU-composed skin. |

## Tuning reference

### Parser defaults and units

- **Torso and limbs.** Step solving defaults enabled. Each declared chain defaults to reach enabled, splay disabled, reach up/down +1/−1.5 blocks, zone inherited from gait, no inward limit (NaN), empty high/low override. Probes default to the solver's size-derived arm lengths, add four times horizontal tick travel to the forward arm, and use geometry-derived slope bands unless set. World ray queries use solid colliders, ignore fluids and reject an inside ray hit; the separate point-inside test uses the collision shape's bounding box. Inferred limit: a point in an empty part of a nonrectangular shape may be treated as solid. `StepsSpec.java:93`, `StepsSpec.java:150`, `StepsSpec.java:165`, `AttitudeSolver.java:183`, `AttitudeSolver.java:261`, `LevelGroundOracle.java:22`, `LevelGroundOracle.java:27`, `LevelGroundOracle.java:33`.
- **Axial chain.** Default root→tip stiffness 0.1→0.01, bend 20→45°, collision radius 0.5→0.1, cone twice bend, damping 0.25, sleeping stiffness 0.2, friction 0.9, flow 0.9→0, buoyancy 1.05 and water drag 0.1/0.45. Weight defaults to 1, synthetic tip length override to 0, twist stiffness to 1 and twist limit to 180°. Optional world cone is capped at 150°. Separate trunk defaults: stiffness 1, bend 15°, radius 0.4, twist 10°. A scalar is constant down the chain; two samples interpolate root to tip; three or more use joint index and hold the last sample past the supplied array. `AxialSpec.java:15`, `AxialSpec.java:438`, `AxialBranches.java:251`, `AxialBranches.java:296`, `AxialBranches.java:306`, `AxialBranches.java:317`, `AxialBranches.java:338`.
- **Gait springs and gaze.** A body spring defaults to target 0, frequency 2 Hz clamped 0.05–10, damping ratio 0.5 clamped 0–4, limit 0 (nonnegative). The body-style generator uses lateral speed and acceleration for lean, default generated cap 8°, forward acceleration for pitch with cap 6°. Body channels target translation or rotation only. Empty eye configuration has no pupils. When the eyes pass is enabled and model metadata is available, the loader can discover bones whose names contain pupil. Whispering Death omits the eyes pass. `BindingSource.java:418`, `animation_bindings/whispering_death.json:rig.passes`. With declared pupils, range defaults to 30°, travel 1, narrow scale 0.3/1 and wide scale 2/1.15. Fore/aft eye opening is measured from the actual geometry. `SpringChannelSpec.java:61`, `AttitudeSolver.java:515`, `BodyStyle.java:83`, `BodyStyle.java:91`, `Eyes.java:300`, `Eyes.java:445`, `Eyes.java:464`.
- **Swimming.** Default low/high rate 0.3/0.8 cycles per second, amplitude 0.35/1. Phase advance in degrees is 360 × rate × elapsed ticks / 20. Empty leg paddle threshold 0.15, tuck band 0.5/0.8. Wing open/turn shares default 0, fold threshold 0.5. Floater target depth defaults 0 model pixels; maximum travel defaults 48 position units for a translating bone or 40° for a rotating one. Limb role phases and amplitudes in the preset are authored motion samples, distinct from those physical thresholds. `SwimSpec.java:29`, `SwimSpec.java:105`, `SwimSpec.java:285`, `SwimSpec.java:304`, `SwimStage.java:59`, `SwimStage.java:245`, `SwimStage.java:377`.
- **Clip and controller schema.** A binding can define `extends`, `params`, `clips`, `layers`, `controllers`, `events`, `bone_groups`, `steps`, `rig` and `wall_hit`. Layer transition defaults to zero ticks. State defaults are loop, cooldown 0 ticks and dwell min 0 with max equal to min. A drive entry without a nominal speed uses its time-based clock. Group/entry smoothing inherits from its enclosing level. A layer can select a mask, easing and mode; a state can select a clip or pool, behavior, speed/weight expression, suppression, leader sync and entry/exit events. `animation_bindings/default.json:params`, `animation_bindings/templates/dragon.json:wall_hit`, `BindingSource.java:26`, `LayerSpec.java:19`, `StateSpec.java:49`, `StateSpec.java:80`, `StateSpec.java:89`, `DriveSpec.java:32`, `DriveSpec.java:95`, `ClipBlend.java:191`.
- **Attack render defaults.** Beam inner/outer RGB 255/255/255 and 200/200/255. Billboard defaults to one frame, frame tick setting 0, alpha blending, size pair 0.5/0, spin and flat off, full emissive life, shader alpha 1 and no age curves. Cube defaults to size 0.5/1, start/end white, alpha 1, elongation 1/1, pulse off, additive. Model uses one frame, two ticks/frame, size 1/1, emissive, roll 0°/tick. Pixel quad size 0.25/0, spin on, snap 0, no curves, emissive and alpha 1. Lightning inner/outer widths 0.12/0.30 blocks, outer alpha multiplier 0.35, branching probability 0.25. `BeamRender.java:10`, `BillboardRender.java:24`, `CubeRender.java:9`, `ModelRender.java:18`, `PixelQuadRender.java:14`, `LightningBoltRenderer.java:38`, `LightningBoltRenderer.java:83`, `LightningBoltRenderer.java:206`.

### Per-binding numeric controls

Values below are the local resource's assignments before inheritance, grouped by the object whose citation ends the line. A missing local value inherits or takes its parser default. Rates and durations use the units above. In particular, gait distances, pose link reach and probe distances use blocks, spring damping and blend weights are dimensionless, bend/cone/turn/phase use degrees, swim rate uses cycles/s, and a carry-bone offset uses model pixels. Tuple order follows the cited key; repeated bilateral values are grouped when possible. Render geometry, hitbox damage multipliers and individual authored swim-wave samples are outside this numerical control list. `BindingSource.java:120`, `LegReach.java:335`, `AttitudeSolver.java:185`, `SwimStage.java:59`, `SwimStage.java:250`, `CarriedItemLayer.java:76`.

**animation_bindings/deadly_nadder.json**

- **controllers.overlay** — `states.quiet.dwell.min` 160 · `states.quiet.dwell.max` 360 · `states.flourish.dwell.min, states.flourish.dwell.max` 5 · `states.flourish.exit_on_clip_end, states.flourish.pool[0].when.isStationary, states.flourish.pool[1].when.isStationary, states.flourish.pool[2].when.isStationary, states.flourish.pool[3].when.is_sitting, states.flourish.pool[4].when.is_sitting, states.flourish.pool[5].when.is_sitting, states.flourish.pool[6].when.not.isDiveBreaking, states.flourish.pool[7].when.not.isDiveBreaking, states.flourish.pool[8].when.not.isDiveBreaking` on · `states.flourish.pool[0].when.is_sitting, states.flourish.pool[0].when.is_incapacitated, states.flourish.pool[1].when.is_sitting, states.flourish.pool[1].when.is_incapacitated, states.flourish.pool[2].when.is_sitting, states.flourish.pool[2].when.is_incapacitated` off · `states.flourish.pool[6].when.not.normalized_y.<, states.flourish.pool[7].when.not.normalized_y.<, states.flourish.pool[8].when.not.normalized_y.<` -0.94. `animation_bindings/deadly_nadder.json:controllers.overlay`.
- **steps.gait** — `swing_min_ticks` 5 · `lift_full_share` 0.4. `animation_bindings/deadly_nadder.json:steps.gait`.
- **steps.limbs** — `left_leg.reach_up, right_leg.reach_up` 0.5 · `left_leg.reach_down, right_leg.reach_down` -0.5 · `left_leg.reach, right_leg.reach` off · `left_leg.zone, right_leg.zone` 0.3. `animation_bindings/deadly_nadder.json:steps.limbs`.
- **steps.attitude** — `probes.forward, probes.back` 0.5 · `probes.side` 0.9 · `band` 5 · `pitch` 0.25 · `translation` on · `lean` 0.7. `animation_bindings/deadly_nadder.json:steps.attitude`.
- **steps.body** — `springs.trunk_yaw.frequency` 3 · `springs.trunk_yaw.damping, springs.neck_lag.damping` 0.5 · `springs.trunk_yaw.limit, springs.neck_lag.limit, springs.tail_lag.limit` 12 · `springs.balance.frequency` 2.4 · `springs.balance.damping` 0.7 · `springs.balance.limit, springs.bob.damping, springs.lean.damping, springs.pitch.damping` 0.6 · `springs.bob.frequency` 3.4 · `springs.bob.limit` 2.5 · `springs.lean.frequency` 1.65 · `springs.lean.limit` 8 · `springs.pitch.frequency, springs.neck_lag.frequency` 1.8 · `springs.pitch.limit` 6 · `springs.tail_lag.frequency` 1.6 · `springs.tail_lag.damping` 0.4. `animation_bindings/deadly_nadder.json:steps.body`.
- **rig.drive** — `ground.stance.clips.eat.hold, ground.motion.clips.walk_takeoff.clip_steps` on · `ground.motion.clips.walk_takeoff.speed` 0.0875 · `ground.motion.clips.walk_takeoff.max` 3 · `air.beat.fly, air.beat.flyup` 480 · `air.beat.hover, air.beat.boost` 560. `animation_bindings/deadly_nadder.json:rig.drive`.
- **rig.swim** — `float[0].depth` 5.8 · `float[0].move` on · `float[0].max` 53.5. `animation_bindings/deadly_nadder.json:rig.swim`.
- **rig.axial** — `look.distribution` 0.12/0.29/0.24/0.15 · `tail.stiffness` 0.85/0.8/0.75/0.7/0.6/0.5/0.4 · `tail.bend` 27.86/30.71/33.57/36.43/39.29/42.14/45 · `tail.cone` 55.71/61.43/67.14/72.86/78.57/84.29/90 · `tail.asleep_stiffness, tail.tip` 1 · `tail.buoyancy` 1.3 · `tail.water_follow` 1/1/0 · `tail.weight` 1.2 · `neck.stiffness` 0.7/0.7/1 · `neck.bend` 30 · `neck.cone` 60 · `neck.asleep_stiffness` 0.5 · `neck.flow` 0.3/0 · `neck.head_led` on. `animation_bindings/deadly_nadder.json:rig.axial`.
- **rig.grip** — `grippers[0].at` -0.51/2/-1.35 · `grippers[0].reach, grippers[1].reach` 2.2 · `grippers[1].at` 0.51/2/-1.35 · `hold` 0/0.53/-1.05 · `limits.forward` 20 · `limits.back` 35 · `limits.side` 50. `animation_bindings/deadly_nadder.json:rig.grip`.

**animation_bindings/default.json**

- **controllers.overlay** — `any[0].when.fauna_startled, any[0].edge, any[1].edge, any[2].when.fauna_alert, any[2].edge, any[3].edge, states.flourish.exit_on_clip_end, states.flourish.pool[0].optional, states.flourish.pool[1].optional, states.flourish.pool[2].optional, states.flourish.pool[3].optional, states.flourish.pool[4].optional, states.flourish.pool[5].optional, states.flourish.pool[6].optional, states.flourish.pool[6].when.is_sitting, states.flourish.pool[7].optional, states.flourish.pool[7].when.is_sitting, states.flourish.pool[8].optional, states.flourish.pool[8].when.is_sitting, states.flourish.pool[9].optional, states.flourish.pool[9].when.is_sitting, states.flourish.pool[10].optional, states.flourish.pool[10].when.not.isDiveBreaking, states.flourish.pool[11].optional, states.flourish.pool[11].when.not.isDiveBreaking, states.flourish.pool[12].optional, states.flourish.pool[12].when.not.isDiveBreaking, states.flourish.pool[13].optional, states.flourish.pool[13].when.fauna_playful, states.surprised.optional, states.surprised.exit_on_clip_end, states.angry.optional, states.angry.exit_on_clip_end, states.side_eye.optional, states.side_eye.exit_on_clip_end` on · `states.quiet.dwell.min` 160 · `states.quiet.dwell.max` 360 · `states.flourish.dwell.min, states.flourish.dwell.max` 5 · `states.flourish.pool[0].when.is_sitting, states.flourish.pool[0].when.is_incapacitated, states.flourish.pool[1].when.is_sitting, states.flourish.pool[1].when.is_incapacitated, states.flourish.pool[2].when.is_sitting, states.flourish.pool[2].when.is_incapacitated, states.flourish.pool[3].when.is_sitting, states.flourish.pool[3].when.is_incapacitated, states.flourish.pool[4].when.is_sitting, states.flourish.pool[4].when.is_incapacitated, states.flourish.pool[5].when.is_sitting, states.flourish.pool[5].when.is_incapacitated, states.flourish.pool[13].when.is_sitting, states.flourish.pool[13].when.is_incapacitated` off · `states.flourish.pool[0].when.temper_energy.>=, states.flourish.pool[1].when.temper_energy.<, states.flourish.pool[2].when.temper_aggression.>=, states.flourish.pool[3].when.temper_bravery.>=, states.flourish.pool[4].when.temper_dominance.>=, states.flourish.pool[5].when.temper_nervousness.>=, states.flourish.pool[6].when.temper_sympathy.>=` 0.5 · `states.flourish.pool[10].when.not.normalized_y.<, states.flourish.pool[11].when.not.normalized_y.<, states.flourish.pool[12].when.not.normalized_y.<` -0.94 · `states.surprised.dwell.min, states.surprised.dwell.max` 30 · `states.surprised.cooldown` 60 · `states.angry.dwell.min, states.angry.dwell.max, states.side_eye.dwell.min, states.side_eye.dwell.max` 40 · `states.angry.cooldown` 200 · `states.side_eye.cooldown` 300. `animation_bindings/default.json:controllers.overlay`.
- **steps.attitude** — `enabled` off · `probes.forward, probes.back, probes.side` 1 · `band` 5. `animation_bindings/default.json:steps.attitude`.
- **steps.gait** — `reverse_from` 120. `animation_bindings/default.json:steps.gait`.
- **steps.body** — `springs.hips_yaw.frequency, springs.chest_yaw.frequency` 3.5 · `springs.hips_yaw.damping, springs.chest_yaw.damping, springs.hips_roll.damping, springs.chest_roll.damping, springs.bob.damping` 0.7 · `springs.hips_yaw.limit` 14 · `springs.chest_yaw.limit, springs.hips_roll.limit` 10 · `springs.hips_roll.frequency, springs.chest_roll.frequency` 2.5 · `springs.chest_roll.limit, springs.lean.limit` 8 · `springs.bob.frequency` 4 · `springs.bob.limit` 3 · `springs.lean.frequency` 1.4 · `springs.lean.damping, springs.pitch.damping` 0.6 · `springs.pitch.frequency` 1.6 · `springs.pitch.limit` 6. `animation_bindings/default.json:steps.body`.
- **rig.drive** — `ground.rise, ground.stance.fall` 6 · `ground.fall, water.rise, water.fall` 10 · `ground.smooth` 2 · `ground.stance.clips.ground_bucking.optional, ground.motion.clips.prowl.clip_steps, ground.motion.clips.walk_back.clip_steps, ground.motion.clips.walk_back.reverse, ground.motion.clips.run.clip_steps, ground.motion.clips.walk.clip_steps, ground.motion.clips.still.silent, ground.motion.clips.still.steps, air.flight.clips.air_bucking.optional` on · `ground.motion.rise` 4 · `air.rise` 5 · `air.fall` 8 · `air.smooth, air.flight.clips.dive.rise` 3 · `air.beat.fly, air.beat.flyup, air.beat.hover, air.beat.boost` 360 · `air.flight.clips.dive.fall` 16. `animation_bindings/default.json:rig.drive`.

**animation_bindings/gronckle.json**

- **steps.gait** — `swing_min_ticks` 7 · `lift_full_share` 0.45. `animation_bindings/gronckle.json:steps.gait`.
- **steps.limbs** — `front_left.reach_up, front_right.reach_up, back_left.reach_up, back_right.reach_up` 4 · `front_left.reach_down, front_right.reach_down, back_left.reach_down, back_right.reach_down` -4 · `front_left.zone, front_right.zone` 0.25 · `back_left.zone, back_right.zone` 0.35. `animation_bindings/gronckle.json:steps.limbs`.
- **steps.attitude** — `probes.forward` 1 · `probes.back` 0.9 · `probes.side` 0.8 · `band` 5 · `roll, translation` on · `lean` 0.5. `animation_bindings/gronckle.json:steps.attitude`.
- **steps.body** — `style.chest` 9/16 · `style.hips` 9/14 · `style.frequency` 1.5 · `style.damping` 0.7/0.7 · `style.bob` 3 · `style.nod` 4 · `style.neck_hold, style.tail_whip` 0.6 · `style.neck_centre, style.slither` 0 · `style.slither_lag` 1.5/1.2 · `style.tail_lag` 1.2 · `style.side` 0.56. `animation_bindings/gronckle.json:steps.body`.
- **rig.drive** — `air.beat.fly` 5760 · `air.beat.flyup, air.beat.hover, air.beat.boost` 5000. `animation_bindings/gronckle.json:rig.drive`.
- **rig.carry** — `offset` -4/-4.17/-14.05 · `rotation` 0/30/0 · `scale` 1. `animation_bindings/gronckle.json:rig.carry`.
- **rig.grip** — `grippers[0].at` 0.62/1/0.46 · `grippers[0].reach, grippers[1].reach` 2 · `grippers[1].at` -0.62/1/0.46 · `hold` 0/0.36/0.59 · `limits.forward` 20 · `limits.back` 35 · `limits.side` 50. `animation_bindings/gronckle.json:rig.grip`.
- **rig.swim** — `rate` 0.6/1.1 · `amplitude` 0.85/1 · `float[0].depth` 7.3 · `float[0].move` on · `float[0].max, float[1].max` 35 · `float[1].depth` -2. `animation_bindings/gronckle.json:rig.swim`.
- **rig.axial** — `look.head_reach` 0.4 · `tail.stiffness` 0.7 · `tail.bend, neck.bend` 30 · `tail.cone, neck.cone` 60 · `tail.asleep_stiffness, neck.stiffness` 1 · `tail.tip` 0.8 · `tail.buoyancy` 1.2 · `tail.weight` 1.8 · `neck.asleep_stiffness` 0.5 · `neck.flow` 0.3/0 · `neck.head_led` on. `animation_bindings/gronckle.json:rig.axial`.

**animation_bindings/hideous_zippleback.json**

- **controllers.attack** — `any[3].when.isAbilityActive` on · `any[4].when.isMeleeSwinging` off. `animation_bindings/hideous_zippleback.json:controllers.attack`.
- **steps.gait** — `swing_min_ticks` 6 · `lift_full_share` 0.45. `animation_bindings/hideous_zippleback.json:steps.gait`.
- **steps.limbs** — `front_left.reach_up, front_right.reach_up, back_left.reach_up, back_right.reach_up` 4 · `front_left.reach_down, front_right.reach_down, back_left.reach_down, back_right.reach_down` -4 · `front_left.zone, front_right.zone` 0.45 · `back_left.zone, back_right.zone` 0.15. `animation_bindings/hideous_zippleback.json:steps.limbs`.
- **steps.attitude** — `probes.forward` 1 · `probes.back` 1.7 · `probes.side` 0.6 · `band` 5 · `roll, translation` on · `lean` 0.5. `animation_bindings/hideous_zippleback.json:steps.attitude`.
- **steps.body** — `style.chest, style.hips` 14/5 · `style.frequency, style.slither` 2 · `style.damping` 0.45/0.5 · `style.bob, style.tail_whip` 2.5 · `style.nod` 4 · `style.neck_hold` 0.85 · `style.neck_centre` 0.5 · `style.slither_lag` 2.2/1.7 · `style.tail_lag` 1.4 · `style.side` 0.47. `animation_bindings/hideous_zippleback.json:steps.body`.
- **rig.drive** — `air.beat.fly, air.beat.flyup, air.beat.hover, air.beat.boost` 432. `animation_bindings/hideous_zippleback.json:rig.drive`.
- **rig.grip** — `grippers[0].at` -0.59/1.09/0.32 · `grippers[0].reach, grippers[1].reach` 2 · `grippers[1].at` 0.59/1.09/0.32 · `hold` 0/0.39/0.47 · `limits.forward` 20 · `limits.back` 35 · `limits.side` 50. `animation_bindings/hideous_zippleback.json:rig.grip`.
- **rig.swim** — `rate` 0.4/0.8 · `amplitude` 0.15/1 · `legs.paddle` 0.2 · `legs.tuck` 1.2/1.6 · `legs.splay.L_F_upperarm` -22.47/14.95/-6.47 · `legs.splay.L_F_forearm` 2.2/20.49/8.66 · `legs.splay.L_F_paw` 1.24/3.34/16.41 · `legs.splay.L_B_thigh` -25.59/0.22/2.5 · `legs.splay.L_B_metatarsals` 1.15/0.96/0.51 · `legs.splay.L_B_lowerleg` 7.65/0.2/-2.02 · `legs.splay.L_B_paw` 0.99/1.07/0.39 · `legs.splay.R_F_upperarm` -21.12/-15.86/4.06 · `legs.splay.R_F_forearm` 2.6/-17.28/-5.29 · `legs.splay.R_F_paw` 1.8/-4.03/-17.02 · `legs.splay.R_B_thigh` -25.26/-0.61/-1.98 · `legs.splay.R_B_metatarsals` 2.45/-1.8/-1.03 · `legs.splay.R_B_lowerleg` 12.49/-2.54/-0.57 · `legs.splay.R_B_paw` 0.88/-1.17/-0.4 · `wings.open` 0.25 · `wings.fold` 0.45 · `bone_scale.lower_torso` 0.5 · `float[0].depth` 3 · `float[0].move` on · `float[0].max` 32.6 · `float[1].depth, float[2].depth` -2 · `float[1].max, float[2].max` 35. `animation_bindings/hideous_zippleback.json:rig.swim`.
- **rig.axial** — `look.distribution` 0.17/0.16/0.15/0.13/0.12/0.1/0.08/0.09 · `tail.stiffness` 0.8/0.75/0.7 · `tail.bend` 18.33/21.67/25 · `tail.cone` 36.67/43.33/50 · `tail.asleep_stiffness, tail_fork.asleep_stiffness, tail_fork.tip` 1 · `tail.weight, tail_fork.weight, neck.buoyancy` 1.3 · `tail_fork.stiffness` 0.65/0.6/0.55/0.5/0.45/0.4/0.35/0.3 · `tail_fork.bend` 16.88/18.75/20.62/22.5/24.38/26.25/28.12/30 · `tail_fork.cone` 33.75/37.5/41.25/45/48.75/52.5/56.25/60 · `neck.stiffness` 0.85/0.73/0.66/0.66/0.73/0.85/1 · `neck.bend` 30 · `neck.cone` 60 · `neck.asleep_stiffness` 0.5 · `neck.flow` 0.3/0 · `neck.head_led` on. `animation_bindings/hideous_zippleback.json:rig.axial`.

**animation_bindings/hobgobbler.json**

- **controllers.overlay** — `states.quiet.dwell.min` 160 · `states.quiet.dwell.max` 360 · `states.flourish.dwell.min, states.flourish.dwell.max` 5 · `states.flourish.exit_on_clip_end` on · `states.flourish.pool[0].when.is_sitting, states.flourish.pool[0].when.is_incapacitated` off. `animation_bindings/hobgobbler.json:controllers.overlay`.
- **controllers.attack** — `any[4].when.isMeleeSwinging` off. `animation_bindings/hobgobbler.json:controllers.attack`.
- **steps.gait** — `swing_min_ticks` 5 · `lift_full_share` 0.4. `animation_bindings/hobgobbler.json:steps.gait`.
- **steps.limbs** — `front_left.reach_up, front_right.reach_up, back_left.reach_up, back_right.reach_up` 4 · `front_left.reach_down, front_right.reach_down, back_left.reach_down, back_right.reach_down` -4 · `front_left.zone, front_right.zone, back_left.zone, back_right.zone` 0.1. `animation_bindings/hobgobbler.json:steps.limbs`.
- **steps.attitude** — `probes.forward, probes.back, lean` 0.5 · `probes.side` 0.4 · `band` 5 · `roll, translation` on. `animation_bindings/hobgobbler.json:steps.attitude`.
- **steps.body** — `style.chest` 14/16 · `style.hips` 12/16 · `style.frequency` 2 · `style.damping` 0.4/0.4 · `style.bob` 3 · `style.nod` 6 · `style.neck_hold` 0.4 · `style.neck_centre, style.slither` 0 · `style.slither_lag` 2/1.6 · `style.tail_whip` 0.8 · `style.tail_lag` 1.4 · `style.side` 0.56. `animation_bindings/hobgobbler.json:steps.body`.
- **rig.axial** — `look.head_reach` 0.4 · `tail.stiffness` 0.7/0.6/0.5 · `tail.bend` 20/25/30 · `tail.cone` 40/50/60 · `tail.radius` 0.15/0.15/0.11/0.1 · `tail.asleep_stiffness, neck.stiffness` 1 · `tail.tip` 0.6 · `tail.buoyancy, tail.weight` 1.3 · `tail.water_follow` 1/1/0 · `neck.bend` 30 · `neck.cone` 60 · `neck.asleep_stiffness` 0.5 · `neck.flow` 0.3/0 · `neck.head_led` on. `animation_bindings/hobgobbler.json:rig.axial`.
- **rig.swim** — `float[0].depth` 4.6 · `float[0].move` on · `float[0].max` 14.5. `animation_bindings/hobgobbler.json:rig.swim`.
- **rig.drive** — `air.beat.fly, air.beat.flyup, air.beat.hover` 60. `animation_bindings/hobgobbler.json:rig.drive`.

**animation_bindings/monstrous_nightmare.json**

- **steps.gait** — `swing_min_ticks` 6 · `lift_full_share` 0.45. `animation_bindings/monstrous_nightmare.json:steps.gait`.
- **steps.turn** — `right_leg[1], left_leg[1]` 1.8 · `right_leg[2], left_leg[2]` 0.55 · `right_leg[3], left_leg[3]` 25. `animation_bindings/monstrous_nightmare.json:steps.turn`.
- **steps.limbs** — `left_wing.reach_up, right_wing.reach_up` 8 · `left_wing.reach_down, right_wing.reach_down` -8 · `left_wing.splay, right_wing.splay` on · `left_wing.zone, right_wing.zone, left_leg.reach_up, right_leg.reach_up` 2 · `left_wing.plant_high.L_wing_eighthfinger` 4/1.5/9 · `left_wing.plant_high.L_wing_humerus` 0/0/-104 · `left_wing.plant_high.L_winghand` 71/40.5/12.5 · `left_wing.plant_low.L_wing_eighthfinger` 28/-94/-24 · `right_wing.plant_high.R_wing_eighthfinger` 4/-1.5/-9 · `right_wing.plant_high.R_wing_humerus` 0/0/104 · `right_wing.plant_high.R_winghand` 71/-40.5/-12.5 · `right_wing.plant_low.R_wing_eighthfinger` 28/94/24 · `left_leg.reach_down, right_leg.reach_down` -4. `animation_bindings/monstrous_nightmare.json:steps.limbs`.
- **steps.attitude** — `probes.forward` 2.1 · `probes.back` 1.6 · `probes.side` 1.75 · `band` 5 · `roll, translation` on · `lean` 0.5. `animation_bindings/monstrous_nightmare.json:steps.attitude`.
- **steps.body** — `style.neck_hold` 0.85 · `style.neck_centre, springs.hips_yaw.damping, springs.hips_roll.damping` 0.5 · `style.slither, style.tail_whip, style.tail_lag` 1.5 · `style.slither_lag` 2.5/2 · `style.side` 0.56 · `springs.hips_yaw.frequency, springs.chest_yaw.frequency, springs.hips_roll.frequency, springs.chest_roll.frequency` 2.6 · `springs.hips_yaw.limit` 22 · `springs.chest_yaw.damping, springs.chest_roll.damping` 0.45 · `springs.chest_yaw.limit` 20 · `springs.hips_roll.limit` 14 · `springs.chest_roll.limit` 16 · `springs.bob.frequency, springs.bob.limit` 3 · `springs.bob.damping, springs.lean.damping, springs.pitch.damping` 0.6 · `springs.nod.frequency` 2.5 · `springs.nod.damping` 0.55 · `springs.nod.limit, springs.pitch.limit` 6 · `springs.lean.frequency` 1.4 · `springs.lean.limit` 8 · `springs.pitch.frequency` 1.6. `animation_bindings/monstrous_nightmare.json:steps.body`.
- **rig.drive** — `air.beat.fly` 332.8 · `air.beat.flyup` 330.4 · `air.beat.hover` 432 · `air.beat.boost` 406.6. `animation_bindings/monstrous_nightmare.json:rig.drive`.
- **rig.grip** — `grippers[0].at` -0.64/1.78/-0.5 · `grippers[0].reach, grippers[1].reach` 2.17 · `grippers[1].at` 0.64/1.78/-0.5 · `hold` 0/0.34/-0.21 · `limits.forward` 20 · `limits.back` 35 · `limits.side` 50. `animation_bindings/monstrous_nightmare.json:rig.grip`.
- **rig.carry** — `offset` -4.5/-3.92/-11.3 · `rotation` 75/-45/105 · `scale` 1. `animation_bindings/monstrous_nightmare.json:rig.carry`.
- **rig.swim** — `legs.splay.left_thigh` -25/0/-35 · `legs.splay.right_thigh` -25/0/35 · `legs.splay.left_lowerleg, legs.splay.right_lowerleg` 30/0/0 · `float[0].depth` 11 · `float[0].move` on · `float[0].max` 48 · `float[1].depth` 1 · `float[1].max` 35 · `float[2].depth, float[3].depth` 0 · `float[2].max, float[3].max` 45. `animation_bindings/monstrous_nightmare.json:rig.swim`.
- **rig.axial** — `look.distribution` 0.22/0.2/0.18/0.15/0.13/0.12 · `tail.stiffness` 0 · `tail.cone` 45/55/65/75/85/90 · `tail.asleep_stiffness` 1 · `tail.tip` 2.6 · `tail.bend` 22.78/25.56/28.33/31.11/33.89/36.67/39.44/42.22/45 · `tail.weight` 1.4 · `neck.stiffness` 0.79/0.67/0.67/0.79/1 · `neck.bend` 30 · `neck.cone` 60 · `neck.asleep_stiffness` 0.5 · `neck.flow` 0.3/0 · `neck.head_led, drives.groups[0].lead` on · `neck.buoyancy` 1.3 · `drives.groups[0].strength` 0.32/0.8 · `drives.groups[0].decay` 0.53/0.35 · `drives.groups[0].max_bend` 6/20 · `drives.groups[0].rows.upper_torso` 0.32/0.53/6 · `drives.groups[0].rows.neck1` 0.4/0.5/8 · `drives.groups[0].rows.neck2` 0.45/0.47/10 · `drives.groups[0].rows.neck3` 0.52/0.44/12 · `drives.groups[0].rows.neck4` 0.58/0.41/14 · `drives.groups[0].rows.neck5` 0.65/0.38/16 · `drives.groups[0].rows.head0` 0.8/0.35/20 · `drives.groups[1].strength` 0.38/0.48 · `drives.groups[1].decay` 0.8/0.95 · `drives.groups[1].max_bend` 6/15 · `drives.groups[1].rows.lower_torso` 0.38/0.8/6 · `drives.groups[1].rows.tail1` 0.4/0.82/8 · `drives.groups[1].rows.tail2` 0.42/0.84/10 · `drives.groups[1].rows.tail3` 0.43/0.86/11 · `drives.groups[1].rows.tail4` 0.44/0.87/12 · `drives.groups[1].rows.tail5` 0.45/0.88/12 · `drives.groups[1].rows.tail6` 0.46/0.89/13 · `drives.groups[1].rows.tail7` 0.47/0.9/13 · `drives.groups[1].rows.tail8` 0.47/0.92/14 · `drives.groups[1].rows.tail9` 0.48/0.93/14 · `drives.groups[1].rows.tail10` 0.48/0.95/15. `animation_bindings/monstrous_nightmare.json:rig.axial`.
- **events.body.breath.end** — `repeat_every` 3 · `linger` 60 · `particle_count` 1 · `particle_spread` 0.06 · `particle_rise` 0.035. `animation_bindings/monstrous_nightmare.json:events.body.breath.end`.

**animation_bindings/nightfury.json**

- **controllers.fidget** — `active_when.isStationary, states.flourish.exit_on_clip_end` on · `active_when.is_sitting, active_when.is_incapacitated, active_when.isBegging, active_when.isEating, active_when.fauna_sleeping, active_when.fauna_bucking, active_when.fauna_inviting, active_when.fauna_posturing, active_when.fauna_stalking, active_when.is_charging_takeoff` off · `states.quiet.dwell.min` 1200 · `states.quiet.dwell.max` 3000 · `states.flourish.dwell.min, states.flourish.dwell.max` 5. `animation_bindings/nightfury.json:controllers.fidget`.
- **controllers.overlay** — `any[0].when.fauna_startled, any[0].edge, any[1].when.fauna_alert, any[1].edge, any[2].edge, states.flourish.exit_on_clip_end, states.flourish.pool[0].when.isStationary, states.flourish.pool[1].when.isStationary, states.flourish.pool[2].when.isStationary, states.flourish.pool[3].when.isStationary, states.flourish.pool[4].when.isStationary, states.flourish.pool[5].when.isStationary, states.flourish.pool[6].when.isStationary, states.flourish.pool[7].when.isStationary, states.flourish.pool[8].when.is_sitting, states.flourish.pool[9].when.is_sitting, states.flourish.pool[10].when.is_sitting, states.flourish.pool[11].when.is_sitting, states.flourish.pool[12].when.is_sitting, states.flourish.pool[13].when.is_sitting, states.flourish.pool[14].when.is_sitting, states.flourish.pool[15].when.is_sitting, states.flourish.pool[16].when.not.isDiveBreaking, states.flourish.pool[17].when.not.isDiveBreaking, states.flourish.pool[18].when.not.isDiveBreaking, states.flourish.pool[19].when.not.isDiveBreaking, states.flourish.pool[20].when.not.isDiveBreaking, states.flourish.pool[21].when.not.isDiveBreaking, states.surprised.exit_on_clip_end, states.side_eye.exit_on_clip_end` on · `states.quiet.dwell.min` 160 · `states.quiet.dwell.max` 360 · `states.flourish.dwell.min, states.flourish.dwell.max` 5 · `states.flourish.pool[0].when.is_sitting, states.flourish.pool[0].when.is_incapacitated, states.flourish.pool[1].when.is_sitting, states.flourish.pool[1].when.is_incapacitated, states.flourish.pool[2].when.is_sitting, states.flourish.pool[2].when.is_incapacitated, states.flourish.pool[3].when.is_sitting, states.flourish.pool[3].when.is_incapacitated, states.flourish.pool[4].when.is_sitting, states.flourish.pool[4].when.is_incapacitated, states.flourish.pool[5].when.is_sitting, states.flourish.pool[5].when.is_incapacitated, states.flourish.pool[6].when.is_sitting, states.flourish.pool[6].when.is_incapacitated, states.flourish.pool[7].when.is_sitting, states.flourish.pool[7].when.is_incapacitated` off · `states.flourish.pool[0].weight, states.flourish.pool[1].weight, states.flourish.pool[2].weight, states.flourish.pool[3].weight` 3 · `states.flourish.pool[4].weight, states.flourish.pool[5].weight, states.flourish.pool[6].weight, states.flourish.pool[7].weight` 2 · `states.flourish.pool[16].when.not.normalized_y.<, states.flourish.pool[17].when.not.normalized_y.<, states.flourish.pool[18].when.not.normalized_y.<, states.flourish.pool[19].when.not.normalized_y.<, states.flourish.pool[20].when.not.normalized_y.<, states.flourish.pool[21].when.not.normalized_y.<` -0.94 · `states.surprised.dwell.min, states.surprised.dwell.max` 30 · `states.surprised.cooldown` 60 · `states.side_eye.dwell.min, states.side_eye.dwell.max` 40 · `states.side_eye.cooldown` 300. `animation_bindings/nightfury.json:controllers.overlay`.
- **steps.gait** — `swing_min_ticks` 4 · `lift_full_share` 0.4. `animation_bindings/nightfury.json:steps.gait`.
- **steps.limbs** — `front_left.reach_up, front_right.reach_up, back_left.reach_up, back_right.reach_up` 4 · `front_left.reach_down, front_right.reach_down, back_left.reach_down, back_right.reach_down` -4 · `front_left.zone, front_right.zone` 0.15 · `back_left.zone, back_right.zone` 0.2. `animation_bindings/nightfury.json:steps.limbs`.
- **steps.attitude** — `probes.forward` 0.2 · `probes.back` 1.6 · `probes.side` 0.4 · `band` 5 · `translation` on · `lean` 0.5. `animation_bindings/nightfury.json:steps.attitude`.
- **steps.body** — `style.chest` 8/10 · `style.hips` 10/8 · `style.frequency` 2.2 · `style.damping` 0.5/0.5 · `style.bob, style.tail_whip` 2 · `style.nod` 5 · `style.neck_hold` 0.9 · `style.neck_centre` 0.5 · `style.slither` 0.6 · `style.slither_lag` 2.2/1.8 · `style.tail_lag` 1.4 · `style.side` 0.375. `animation_bindings/nightfury.json:steps.body`.
- **rig.drive** — `ground.motion.clips.run_prowl.max` 2 · `air.beat.hover, air.beat.boost` 480. `animation_bindings/nightfury.json:rig.drive`.
- **rig.carry** — `offset` -1/0.08/-11.8 · `rotation` 95/0/-45 · `scale` 1. `animation_bindings/nightfury.json:rig.carry`.
- **rig.grip** — `grippers[0].at` -0.4/1.24/-0.17 · `grippers[0].reach, grippers[1].reach` 1.9 · `grippers[1].at` 0.4/1.24/-0.17 · `hold` 0/0.43/-0.01 · `limits.forward` 20 · `limits.back` 35 · `limits.side` 50. `animation_bindings/nightfury.json:rig.grip`.
- **rig.swim** — `float[0].depth` 3 · `float[0].move` on · `float[0].max` 44.6 · `float[1].depth` -3 · `float[1].max` 35. `animation_bindings/nightfury.json:rig.swim`.
- **rig.axial** — `look.distribution` 0.4/0.35/0.25 · `tail.stiffness` 0.5/0.3/0.1/0/0/0.5 · `tail.bend` 17.5/20/22.5/25/27.5/30 · `tail.cone` 20/25/35/45/55/60 · `tail.asleep_stiffness` 1 · `tail.tip` 0.6 · `tail.buoyancy` 1.3 · `tail.water_follow` 1/1/0 · `neck.stiffness` 0.65/1/1 · `neck.bend` 30 · `neck.cone` 60 · `neck.asleep_stiffness` 0.5 · `neck.flow` 0.3/0 · `neck.head_led` on. `animation_bindings/nightfury.json:rig.axial`.

**animation_bindings/skrill.json**

- **controllers.overlay** — `states.quiet.dwell.min` 120 · `states.quiet.dwell.max` 280. `animation_bindings/skrill.json:controllers.overlay`.
- **steps.gait** — `swing_min_ticks` 4 · `lift_full_share` 0.4. `animation_bindings/skrill.json:steps.gait`.
- **steps.limbs** — `left_wing.reach_up, right_wing.reach_up, left_leg.reach_up, right_leg.reach_up` 4 · `left_wing.reach_down, right_wing.reach_down, left_leg.reach_down, right_leg.reach_down` -4 · `left_wing.splay, right_wing.splay` on · `left_wing.zone, right_wing.zone` 0.8 · `left_wing.plant_high.L_wing_humerus` 0/0/-129.5 · `left_wing.plant_high.L_wing_fifthfinger` 0/-5/-10 · `left_wing.plant_low.L_wing_fifthfinger` 49.5/-58.5/-15 · `left_wing.plant_low.L_wing_fourthfinger` 0/-33/0 · `left_wing.plant_low.L_wing_thirdfinger` 0/-20.5/0 · `right_wing.plant_high.R_wing_humerus` 0/0/129.5 · `right_wing.plant_high.R_wing_fifthfinger` 0/5/10 · `right_wing.plant_low.R_wing_fifthfinger` 49.5/58.5/15 · `right_wing.plant_low.R_wing_fourthfinger` 0/33/0 · `right_wing.plant_low.R_wing_thirdfinger` 0/20.5/0 · `left_leg.zone, right_leg.zone` 0.35. `animation_bindings/skrill.json:steps.limbs`.
- **steps.attitude** — `probes.forward, probes.side` 1.2 · `probes.back` 1.6 · `band` 5 · `roll, translation` on · `lean` 0.5. `animation_bindings/skrill.json:steps.attitude`.
- **steps.body** — `style.chest` 8/13 · `style.hips` 8/10 · `style.frequency` 1.8 · `style.damping` 0.8/0.8 · `style.bob` 3 · `style.nod` 4 · `style.neck_hold` 0.7 · `style.neck_centre` 0.2 · `style.slither` 0.3 · `style.slither_lag` 1.8/1.5 · `style.tail_whip` 0.8 · `style.tail_lag` 1.3 · `style.side` 0.56. `animation_bindings/skrill.json:steps.body`.
- **rig.drive** — `ground.motion.clips.run_takeoff.clip_steps, ground.motion.clips.walk_takeoff.clip_steps` on · `air.beat.fly, air.beat.flyup` 340 · `air.beat.hover` 420 · `air.beat.boost` 460. `animation_bindings/skrill.json:rig.drive`.
- **rig.carry** — `offset` 0/-1.67/-12.8 · `rotation` 90/0/-30 · `scale` 1. `animation_bindings/skrill.json:rig.carry`.
- **rig.grip** — `grippers[0].at` -0.23/1.19/-1.62 · `grippers[0].reach, grippers[1].reach` 1.23 · `grippers[1].at` 0.23/1.19/-1.62 · `hold` 0/0.37/-1.46 · `limits.forward` 20 · `limits.back` 35 · `limits.side` 50. `animation_bindings/skrill.json:rig.grip`.
- **rig.swim** — `float[0].depth` 15.7 · `float[0].move` on · `float[0].max` 22.8 · `float[1].depth` -6 · `float[1].max` 35. `animation_bindings/skrill.json:rig.swim`.
- **rig.axial** — `look.distribution` 0.4/0.35/0.25 · `tail.stiffness` 0.4/0.35/0.3/0.25/0.2/0.15 · `tail.bend` 23.33/26.67/30/33.33/36.67/40 · `tail.cone` 46.67/53.33/60/66.67/73.33/80 · `tail.asleep_stiffness, tail.tip` 1 · `tail.buoyancy` 1.3 · `tail.water_follow` 1/1/0 · `neck.stiffness` 0.65/1/1 · `neck.bend` 30 · `neck.cone` 60 · `neck.asleep_stiffness` 0.5 · `neck.flow` 0.3/0 · `neck.head_led` on. `animation_bindings/skrill.json:rig.axial`.

**animation_bindings/speed_stinger.json**

- **controllers.overlay** — `states.quiet.dwell.min` 160 · `states.quiet.dwell.max` 360 · `states.flourish.dwell.min, states.flourish.dwell.max` 5 · `states.flourish.exit_on_clip_end, states.flourish.pool[0].when.isStationary` on · `states.flourish.pool[0].when.is_sitting, states.flourish.pool[0].when.is_incapacitated` off · `states.flourish.pool[0].weight` 2 · `states.flourish.pool[0].cooldown` 1200. `animation_bindings/speed_stinger.json:controllers.overlay`.
- **controllers.attack** — `any[0].when.isMeleeFallback` on · `any[2].when.isMeleeSwinging` off. `animation_bindings/speed_stinger.json:controllers.attack`.
- **steps.gait** — `swing_min_ticks` 4 · `lift_full_share` 0.4. `animation_bindings/speed_stinger.json:steps.gait`.
- **steps.limbs** — `left_leg.reach_up, right_leg.reach_up` 4 · `left_leg.reach_down, right_leg.reach_down` -4 · `left_leg.zone, right_leg.zone` 0.4. `animation_bindings/speed_stinger.json:steps.limbs`.
- **steps.attitude** — `probes.forward, lean` 0.7 · `probes.back` 0.5 · `probes.side` 0.4 · `band` 5 · `pitch` 0.25 · `translation` on. `animation_bindings/speed_stinger.json:steps.attitude`.
- **steps.body** — `springs.trunk_yaw.frequency` 2.8 · `springs.trunk_yaw.damping, springs.neck_lag.damping` 0.5 · `springs.trunk_yaw.limit, springs.neck_lag.limit, springs.tail_lag.limit` 17.4 · `springs.balance.frequency` 2.4 · `springs.balance.damping` 0.7 · `springs.balance.limit` 0.3 · `springs.bob.frequency` 3.2 · `springs.bob.damping, springs.lean.damping, springs.pitch.damping` 0.6 · `springs.bob.limit` 1.5 · `springs.lean.frequency` 1.54 · `springs.lean.limit` 8 · `springs.pitch.frequency` 1.68 · `springs.pitch.limit` 6 · `springs.neck_lag.frequency` 2.6 · `springs.tail_lag.frequency` 1.8 · `springs.tail_lag.damping` 0.4. `animation_bindings/speed_stinger.json:steps.body`.
- **rig.swim** — `float[0].depth` 9.1 · `float[0].move` on · `float[0].max` 30 · `float[1].depth` -5 · `float[1].max` 35. `animation_bindings/speed_stinger.json:rig.swim`.
- **rig.drive** — `ground.motion.clips.beg_prowl.speed` 0.055 · `ground.motion.clips.beg_prowl.max` 10. `animation_bindings/speed_stinger.json:rig.drive`.
- **rig.axial** — `look.distribution` 0.4/0.35/0.25 · `tail.stiffness` 0.7/0.65/0.6/0.55/0.5/0.45/0.4 · `tail.bend` 17.14/19.29/21.43/23.57/25.71/27.86/30 · `tail.cone` 34.29/38.57/42.86/47.14/51.43/55.71/60 · `tail.asleep_stiffness` 1 · `tail.tip` 0.8 · `tail.buoyancy` 1.1 · `neck.stiffness` 0.65/1/1 · `neck.bend` 30 · `neck.cone` 60 · `neck.asleep_stiffness` 0.5 · `neck.flow` 0.3/0 · `neck.head_led` on. `animation_bindings/speed_stinger.json:rig.axial`.
- **events.drive.threat.begin** — `cooldown` 60. `animation_bindings/speed_stinger.json:events.drive.threat.begin`.
- **events.drive.enmity.begin** — `cooldown` 60. `animation_bindings/speed_stinger.json:events.drive.enmity.begin`.
- **events.drive.pack.begin** — `cooldown` 60. `animation_bindings/speed_stinger.json:events.drive.pack.begin`.

**animation_bindings/terrible_terror.json**

- **steps.gait** — `swing_min_ticks` 3 · `lift_full_share` 0.35. `animation_bindings/terrible_terror.json:steps.gait`.
- **steps.limbs** — `front_left.reach_up, front_right.reach_up, back_left.reach_up, back_right.reach_up` 4 · `front_left.reach_down, front_right.reach_down, back_left.reach_down, back_right.reach_down` -4 · `front_left.zone, front_right.zone` 0.2 · `back_left.zone, back_right.zone` 0.25. `animation_bindings/terrible_terror.json:steps.limbs`.
- **steps.attitude** — `probes.forward` 0.6 · `probes.back, lean` 0.5 · `probes.side` 0.25 · `band` 5 · `roll, translation` on. `animation_bindings/terrible_terror.json:steps.attitude`.
- **steps.body** — `style.chest` 16/8 · `style.hips` 18/8 · `style.frequency` 4.5 · `style.damping` 0.4/0.4 · `style.bob, style.slither` 1 · `style.nod` 6 · `style.neck_hold` 0.8 · `style.neck_centre` 0.3 · `style.slither_lag` 4/3.2 · `style.tail_whip` 2.5 · `style.tail_lag` 2.8 · `style.side` 0.19 · `springs.bob.frequency` 4.9 · `springs.bob.damping` 0.6 · `springs.bob.limit` 4. `animation_bindings/terrible_terror.json:steps.body`.
- **rig.swim** — `rate` 1/2.2 · `float[0].depth` 3.8 · `float[0].move` on · `float[0].max` 27.7 · `float[1].depth` -2.5 · `float[1].max` 35. `animation_bindings/terrible_terror.json:rig.swim`.
- **rig.drive** — `air.beat.fly, air.beat.flyup, air.beat.hover` 540. `animation_bindings/terrible_terror.json:rig.drive`.
- **rig.size** — `multiplier` 0.5. `animation_bindings/terrible_terror.json:rig.size`.
- **rig.carry** — `offset` -5/-6.75/-12 · `rotation` 55/0/-30 · `scale` 1. `animation_bindings/terrible_terror.json:rig.carry`.
- **rig.axial** — `look.distribution` 0.4/0.35/0.25 · `tail.stiffness` 0.6/0.55/0.5/0.45/0.4/0.35/0.3 · `tail.bend` 22.86/25.71/28.57/31.43/34.29/37.14/40 · `tail.cone` 45.71/51.43/57.14/62.86/68.57/74.29/80 · `tail.asleep_stiffness` 1 · `tail.tip` 0.3 · `tail.buoyancy` 1.3 · `tail.water_follow` 1/1/0 · `neck.stiffness` 0.65/1/1 · `neck.bend` 30 · `neck.cone` 60 · `neck.asleep_stiffness` 0.5 · `neck.flow` 0.3/0 · `neck.head_led` on. `animation_bindings/terrible_terror.json:rig.axial`.
- **events.behavior.pilfer.rung.snatch.enter** — `cooldown` 20. `animation_bindings/terrible_terror.json:events.behavior.pilfer.rung.snatch.enter`.
- **events.behavior.pilfer.rung.escape.enter** — `optional` on · `cooldown` 40. `animation_bindings/terrible_terror.json:events.behavior.pilfer.rung.escape.enter`.

**animation_bindings/whispering_death.json**

- **steps.attitude** — `probes.forward, probes.back` 1.5 · `probes.side` 0.7 · `band` 5 · `roll, translation` on · `lean` 0.5. `animation_bindings/whispering_death.json:steps.attitude`.
- **steps.gait** — `reverse_from` 120. `animation_bindings/whispering_death.json:steps.gait`.
- **rig.carry** — `offset` -10/3.08/-8.8 · `rotation` 0/-15/-90 · `scale` 1. `animation_bindings/whispering_death.json:rig.carry`.
- **rig.swim** — `float[0].depth` 5 · `float[0].move` on · `float[0].max` 30.1 · `float[1].depth` -5 · `float[1].max` 35. `animation_bindings/whispering_death.json:rig.swim`.
- **rig.drive** — `air.beat.fly, air.beat.flyup, air.beat.hover, air.beat.boost` 480. `animation_bindings/whispering_death.json:rig.drive`.
- **rig.axial** — `look.distribution` 0.4/0.35/0.25 · `tail.stiffness` 0.2/0.18/0.16/0.14/0.12/0.1/0.08/0.06/0.05/0.04/0.03/0.02/0.01/0 · `tail.bend` 21.25/22.5/23.75/25/26.25/27.5/28.75/30/31.25/32.5/33.75/35/36.25/37.5/38.75/40 · `tail.cone` 42.5/45/47.5/50/52.5/55/57.5/60/62.5/65/67.5/70/72.5/75/77.5/80 · `tail.asleep_stiffness` 1 · `tail.tip` 1.5 · `neck.stiffness` 0.65/1/1 · `neck.bend` 30 · `neck.cone` 60 · `neck.asleep_stiffness` 0.5 · `neck.flow` 0.3/0 · `neck.head_led` on · `neck.buoyancy` 1.3. `animation_bindings/whispering_death.json:rig.axial`.
- **events.drive.spar.begin** — `cooldown` 100. `animation_bindings/whispering_death.json:events.drive.spar.begin`.

**animation_bindings/templates/dragon.json**

- **controllers.grip** — `states.hold.weight_in, states.reach.weight_in` 0.3 · `states.hold.weight_out_ticks, states.reach.weight_out_ticks` 8. `animation_bindings/templates/dragon.json:controllers.grip`.
- **controllers.overlay** — `active_when.fauna_sleeping, active_when.is_incapacitated` off · `states.quiet.dwell.min` 160 · `states.quiet.dwell.max` 360. `animation_bindings/templates/dragon.json:controllers.overlay`.
- **controllers.attack** — `any[6].when.isMeleeSwinging` off. `animation_bindings/templates/dragon.json:controllers.attack`.
- **steps.turn** — `right_leg[1], left_leg[1], R_F_arm[1], L_F_arm[1]` 1.8 · `right_leg[2], left_leg[2], R_F_arm[2], L_F_arm[2]` 0.55 · `right_leg[3], left_leg[3], R_F_arm[3], L_F_arm[3]` 25 · `R_B_leg[1], L_B_leg[1]` 1.5 · `R_B_leg[2], L_B_leg[2]` 0.58 · `R_B_leg[3], L_B_leg[3]` 20. `animation_bindings/templates/dragon.json:steps.turn`.
- **rig.drive** — `ground.rise, ground.stance.fall` 6 · `ground.fall, water.rise, water.fall` 10 · `ground.smooth` 2 · `ground.motion.rise` 4 · `ground.motion.clips.hand_prowl.clip_steps, ground.motion.clips.beg_prowl.clip_steps, ground.motion.clips.run_cautious.clip_steps, ground.motion.clips.walk_cautious.clip_steps, ground.motion.clips.run_prowl.clip_steps, ground.motion.clips.walk_prowl.clip_steps, ground.motion.clips.stepping.silent, ground.motion.clips.stepping.steps, ground.motion.clips.stepping.steps_moving, ground.motion.clips.walk_back.clip_steps, ground.motion.clips.walk_back.reverse, ground.motion.clips.run.clip_steps, ground.motion.clips.walk.clip_steps, ground.motion.clips.still.silent, ground.motion.clips.still.steps` on · `air.rise` 5 · `air.fall` 8 · `air.smooth, air.flight.clips.dive.rise` 3 · `air.beat.fly, air.beat.flyup, air.beat.hover, air.beat.boost` 360 · `air.flight.clips.dive.fall` 16. `animation_bindings/templates/dragon.json:rig.drive`.
- **rig.axial** — `drives.groups[0].lead` on · `drives.groups[0].strength` 0.32/0.8 · `drives.groups[0].decay` 0.53/0.35 · `drives.groups[0].max_bend` 6/20 · `drives.groups[0].rows.upper_torso` 0.32/0.53/6 · `drives.groups[0].rows.neck1` 0.4/0.5/8 · `drives.groups[0].rows.neck2` 0.45/0.47/10 · `drives.groups[0].rows.neck3` 0.52/0.44/12 · `drives.groups[0].rows.neck4` 0.58/0.41/14 · `drives.groups[0].rows.neck5` 0.65/0.38/16 · `drives.groups[0].rows.neck6` 0.72/0.35/18 · `drives.groups[0].rows.head0` 0.8/0.35/20 · `drives.groups[1].strength` 0.38/0.48 · `drives.groups[1].decay` 0.8/0.96 · `drives.groups[1].max_bend` 6/15 · `drives.groups[1].rows.lower_torso` 0.38/0.8/6 · `drives.groups[1].rows.tail, drives.groups[1].rows.tail1` 0.4/0.82/8 · `drives.groups[1].rows.tail2` 0.42/0.84/10 · `drives.groups[1].rows.tail3` 0.43/0.86/11 · `drives.groups[1].rows.tail4` 0.44/0.87/12 · `drives.groups[1].rows.tail5` 0.45/0.88/12 · `drives.groups[1].rows.tail6` 0.46/0.89/13 · `drives.groups[1].rows.tail7` 0.47/0.9/13 · `drives.groups[1].rows.tail8` 0.47/0.92/14 · `drives.groups[1].rows.tail9` 0.48/0.93/14 · `drives.groups[1].rows.tail10` 0.48/0.95/15 · `drives.groups[1].rows.tail11` 0.48/0.96/15. `animation_bindings/templates/dragon.json:rig.axial`.
- **events.pose.wall_hit.raise** — `cooldown, wash` 10. `animation_bindings/templates/dragon.json:events.pose.wall_hit.raise`.
- **events.mode.air.ground** — `cooldown` 10 · `wash` 8. `animation_bindings/templates/dragon.json:events.mode.air.ground`.
- **events.body.touch.rebuff** — `cooldown` 20. `animation_bindings/templates/dragon.json:events.body.touch.rebuff`.
- **events.body.touch.accept** — `optional` on · `particle_count` 4 · `particle_spread` 0.6 · `cooldown` 100. `animation_bindings/templates/dragon.json:events.body.touch.accept`.
- **events.body.touch.decline** — `optional` on · `cooldown` 20 · `particle_count` 3. `animation_bindings/templates/dragon.json:events.body.touch.decline`.
- **events.body.courtship.rung** — `particle_count` 14 · `particle_spread` 0.8 · `particle_rise` 0.05. `animation_bindings/templates/dragon.json:events.body.courtship.rung`.
- **events.body.courtship.tamed** — `particle_count` 18 · `particle_spread` 1.1 · `particle_rise` 0.06. `animation_bindings/templates/dragon.json:events.body.courtship.tamed`.
- **events.body.hunt.notice** — `optional` on · `cooldown` 60 · `particle_count` 3. `animation_bindings/templates/dragon.json:events.body.hunt.notice`.
- **events.body.play.invite** — `optional` on · `cooldown` 40. `animation_bindings/templates/dragon.json:events.body.play.invite`.
- **events.body.play.caught** — `optional` on. `animation_bindings/templates/dragon.json:events.body.play.caught`.
- **events.body.play.won** — `particle_count` 12 · `particle_spread` 0.6. `animation_bindings/templates/dragon.json:events.body.play.won`.
- **events.drive.warn.begin** — `cooldown` 100. `animation_bindings/templates/dragon.json:events.drive.warn.begin`.
- **events.behavior.space.rung.warn.enter** — `cooldown` 100. `animation_bindings/templates/dragon.json:events.behavior.space.rung.warn.enter`.
- **events.behavior.rival.rung.display.enter** — `cooldown` 1200. `animation_bindings/templates/dragon.json:events.behavior.rival.rung.display.enter`.
- **events.drive.threat.begin** — `optional` on · `cooldown` 40. `animation_bindings/templates/dragon.json:events.drive.threat.begin`.
- **events.behavior.rival.rung.duel.enter** — `optional` on · `cooldown` 40. `animation_bindings/templates/dragon.json:events.behavior.rival.rung.duel.enter`.
- **events.behavior.space.rung.escalate.enter** — `optional` on · `cooldown` 40. `animation_bindings/templates/dragon.json:events.behavior.space.rung.escalate.enter`.
- **events.drive.noise.begin** — `optional` on · `cooldown` 100. `animation_bindings/templates/dragon.json:events.drive.noise.begin`.
- **events.drive.play.begin** — `optional` on · `cooldown` 100. `animation_bindings/templates/dragon.json:events.drive.play.begin`.
- **wall_hit** — `push_off_ticks` 8. `animation_bindings/templates/dragon.json:wall_hit`.

**animation_bindings/templates/swim.json**

- **croc** — `rate` 0.3/0.667 · `amplitude` 0.35/1 · `legs.paddle` 0.15 · `legs.tuck` 0.5/0.85 · `wings.open, wings.fold` 0.5 · `wings.turn` 0.4. `animation_bindings/templates/swim.json:croc`.
- **doggy** — `rate` 0.7/1.4 · `amplitude` 0.6/1 · `legs.paddle, wings.open` 0.15 · `legs.tuck` 5/6 · `wings.turn` 0.3 · `wings.fold` 0.4. `animation_bindings/templates/swim.json:doggy`.
- **duck** — `rate` 0.6/1.3 · `amplitude` 0.5/1 · `legs.paddle` 0.15 · `legs.tuck` 5/6 · `wings.open` 0 · `wings.turn` 0.2 · `wings.fold` 0.4. `animation_bindings/templates/swim.json:duck`.
- **serpent** — `rate` 0.35/1 · `amplitude` 0.55/1 · `wings.open` 0.2 · `wings.turn` 0.3 · `wings.fold` 0.5. `animation_bindings/templates/swim.json:serpent`.
- **thrash** — `rate` 0.45/0.8 · `amplitude` 0.85/1 · `legs.paddle` 0.15 · `legs.tuck` 5/6 · `wings.open, wings.turn` 0 · `wings.fold` 0.5. `animation_bindings/templates/swim.json:thrash`.
- **wader** — `rate` 0.6/1.2 · `amplitude` 0.7/1 · `legs.paddle` 0.15 · `legs.tuck` 5/6. `animation_bindings/templates/swim.json:wader`.
- **cork** — `rate` 0.8/1.7 · `amplitude` 0.5/1 · `legs.paddle` 0.15 · `legs.tuck` 5/6 · `wings.open` 0 · `wings.turn` 0.2 · `wings.fold` 0.4. `animation_bindings/templates/swim.json:cork`.
- **fish** — `rate` 0.5/1.6 · `amplitude` 0.4/1 · `legs.paddle` 0.1 · `legs.tuck` 0.2/0.5 · `wings.open` 0 · `wings.turn, wings.fold` 0.2. `animation_bindings/templates/swim.json:fish`.

**rigs/fish_plush.json**

- **axial.eye_top** — `stiffness` 0.2 · `damping` 0.04 · `bend` 40 · `radius` 0.03 · `flow` 0. `rigs/fish_plush.json:axial.eye_top`.
- **axial.eye_bottom** — `stiffness` 0.2 · `damping` 0.04 · `bend` 40 · `radius` 0.03 · `flow` 0. `rigs/fish_plush.json:axial.eye_bottom`.
- **axial.fin_top** — `stiffness` 0.4 · `damping` 0.08 · `bend` 45 · `radius` 0.03 · `flow` 0. `rigs/fish_plush.json:axial.fin_top`.
- **axial.fin_bottom** — `stiffness` 0.4 · `damping` 0.08 · `bend` 45 · `radius` 0.03 · `flow` 0. `rigs/fish_plush.json:axial.fin_bottom`.
- **axial.tail_top** — `stiffness` 0.4 · `damping` 0.08 · `bend` 50 · `radius` 0.03 · `flow` 0. `rigs/fish_plush.json:axial.tail_top`.
- **axial.tail_bottom** — `stiffness` 0.4 · `damping` 0.08 · `bend` 50 · `radius` 0.03 · `flow` 0. `rigs/fish_plush.json:axial.tail_bottom`.

**rigs/fury_plush.json**

- **axial.head_chain** — `stiffness` 0.6 · `damping` 0.12 · `bend` 30 · `radius` 0.15 · `flow` 0. `rigs/fury_plush.json:axial.head_chain`.
- **axial.left_ear** — `stiffness` 0.4 · `damping` 0.08 · `bend` 50 · `radius` 0.05 · `flow` 0. `rigs/fury_plush.json:axial.left_ear`.
- **axial.right_ear** — `stiffness` 0.4 · `damping` 0.08 · `bend` 50 · `radius` 0.05 · `flow` 0. `rigs/fury_plush.json:axial.right_ear`.
- **axial.tail** — `stiffness` 0.48/0.37/0.25 · `damping` 0.08 · `bend` 31.67/38.33/45 · `radius` 0.07/0.03 · `flow` 0. `rigs/fury_plush.json:axial.tail`.
- **axial.leftArm** — `stiffness` 0.45 · `damping` 0.1 · `bend` 50 · `radius` 0.08 · `flow` 0. `rigs/fury_plush.json:axial.leftArm`.
- **axial.rightArm** — `stiffness` 0.45 · `damping` 0.1 · `bend` 50 · `radius` 0.08 · `flow` 0. `rigs/fury_plush.json:axial.rightArm`.
- **axial.leftLeg** — `stiffness` 0.5 · `damping` 0.1 · `bend` 40 · `radius` 0.08 · `flow` 0. `rigs/fury_plush.json:axial.leftLeg`.
- **axial.rightLeg** — `stiffness` 0.5 · `damping` 0.1 · `bend` 40 · `radius` 0.08 · `flow` 0. `rigs/fury_plush.json:axial.rightLeg`.
- **axial.leftWing** — `stiffness` 0.5 · `damping` 0.08 · `bend` 35 · `radius` 0.04 · `flow` 0. `rigs/fury_plush.json:axial.leftWing`.
- **axial.rightWing** — `stiffness` 0.5 · `damping` 0.08 · `bend` 35 · `radius` 0.04 · `flow` 0. `rigs/fury_plush.json:axial.rightWing`.

**rigs/nightmare_plush.json**

- **axial.neck** — `stiffness` 0.4/0.3/0.3 · `damping` 0.08 · `bend` 47.5/55/55 · `radius` 0.1/0.12 · `flow` 0. `rigs/nightmare_plush.json:axial.neck`.
- **axial.l_wing** — `stiffness` 0.33/0.25/0.25 · `damping` 0.08 · `bend` 52.5/60/60 · `radius` 0.05/0.03 · `flow` 0. `rigs/nightmare_plush.json:axial.l_wing`.
- **axial.r_wing** — `stiffness` 0.33/0.25/0.25 · `damping` 0.08 · `bend` 52.5/60/60 · `radius` 0.05/0.03 · `flow` 0. `rigs/nightmare_plush.json:axial.r_wing`.
- **axial.l_leg** — `stiffness` 0.35 · `damping` 0.08 · `bend` 55 · `radius` 0.07 · `flow` 0. `rigs/nightmare_plush.json:axial.l_leg`.
- **axial.r_leg** — `stiffness` 0.35 · `damping` 0.08 · `bend` 55 · `radius` 0.07 · `flow` 0. `rigs/nightmare_plush.json:axial.r_leg`.
- **axial.tail** — `stiffness` 0.35/0.3/0.25/0.2 · `damping` 0.08 · `bend` 45/50/55/60 · `radius` 0.07/0.03 · `flow` 0. `rigs/nightmare_plush.json:axial.tail`.

**rigs/sheep_plush.json**

- **axial.head_chain** — `stiffness` 0.6 · `damping` 0.12 · `bend` 30 · `radius` 0.18 · `flow` 0. `rigs/sheep_plush.json:axial.head_chain`.
- **axial.left_ear** — `stiffness` 0.35 · `damping` 0.08 · `bend` 60 · `radius` 0.05 · `flow` 0. `rigs/sheep_plush.json:axial.left_ear`.
- **axial.right_ear** — `stiffness` 0.35 · `damping` 0.08 · `bend` 60 · `radius` 0.05 · `flow` 0. `rigs/sheep_plush.json:axial.right_ear`.
- **axial.tail** — `stiffness` 0.45 · `damping, radius` 0.1 · `bend` 50 · `flow` 0. `rigs/sheep_plush.json:axial.tail`.
- **axial.l_arm** — `stiffness` 0.45 · `damping, radius` 0.1 · `bend` 55 · `flow` 0. `rigs/sheep_plush.json:axial.l_arm`.
- **axial.r_arm** — `stiffness` 0.45 · `damping, radius` 0.1 · `bend` 55 · `flow` 0. `rigs/sheep_plush.json:axial.r_arm`.
- **axial.l_leg** — `stiffness` 0.45 · `damping, radius` 0.1 · `bend` 55 · `flow` 0. `rigs/sheep_plush.json:axial.l_leg`.
- **axial.r_leg** — `stiffness` 0.45 · `damping, radius` 0.1 · `bend` 55 · `flow` 0. `rigs/sheep_plush.json:axial.r_leg`.

**rigs/skrill_plush.json**

- **axial.neck** — `stiffness` 0.4/0.3/0.3 · `damping` 0.08 · `bend` 47.5/55/55 · `radius` 0.1/0.12 · `flow` 0. `rigs/skrill_plush.json:axial.neck`.
- **axial.l_wing** — `stiffness` 0.33/0.25 · `damping` 0.08 · `bend` 52.5/60 · `radius` 0.05/0.03 · `flow` 0. `rigs/skrill_plush.json:axial.l_wing`.
- **axial.r_wing** — `stiffness` 0.33/0.25 · `damping` 0.08 · `bend` 52.5/60 · `radius` 0.05/0.03 · `flow` 0. `rigs/skrill_plush.json:axial.r_wing`.
- **axial.l_leg** — `stiffness` 0.35/0.3/0.3 · `damping` 0.08 · `bend` 55/55/55 · `radius` 0.07/0.05 · `flow` 0. `rigs/skrill_plush.json:axial.l_leg`.
- **axial.r_leg** — `stiffness` 0.35/0.3/0.3 · `damping` 0.08 · `bend` 55/55/55 · `radius` 0.07/0.05 · `flow` 0. `rigs/skrill_plush.json:axial.r_leg`.
- **axial.tail** — `stiffness` 0.35/0.3/0.25/0.2 · `damping` 0.08 · `bend` 45/50/55/60 · `radius` 0.07/0.03 · `flow` 0. `rigs/skrill_plush.json:axial.tail`.

**rigs/speedstinger_plush.json**

- **axial.neck** — `stiffness` 0.4/0.3 · `damping` 0.08 · `bend` 47.5/55 · `radius` 0.08/0.12 · `flow` 0. `rigs/speedstinger_plush.json:axial.neck`.
- **axial.l_arm** — `stiffness` 0.35/0.3/0.3 · `damping` 0.08 · `bend` 55/55/55 · `radius` 0.06/0.04 · `flow` 0. `rigs/speedstinger_plush.json:axial.l_arm`.
- **axial.r_arm** — `stiffness` 0.35/0.3/0.3 · `damping` 0.08 · `bend` 55/55/55 · `radius` 0.06/0.04 · `flow` 0. `rigs/speedstinger_plush.json:axial.r_arm`.
- **axial.l_leg** — `stiffness` 0.35/0.3/0.3 · `damping` 0.08 · `bend` 55/55/55 · `radius` 0.07/0.05 · `flow` 0. `rigs/speedstinger_plush.json:axial.l_leg`.
- **axial.r_leg** — `stiffness` 0.35/0.3/0.3 · `damping` 0.08 · `bend` 55/55/55 · `radius` 0.07/0.05 · `flow` 0. `rigs/speedstinger_plush.json:axial.r_leg`.
- **axial.tail** — `stiffness` 0.35/0.3/0.25/0.2 · `damping` 0.08 · `bend` 45/50/55/60 · `radius` 0.07/0.03 · `flow` 0. `rigs/speedstinger_plush.json:axial.tail`.

**rigs/steak_plush.json**

- **axial.tail** — `stiffness` 0.6 · `damping` 0.12 · `bend` 25 · `radius` 0.08 · `flow` 0. `rigs/steak_plush.json:axial.tail`.

**rigs/terror_plush.json**

- **axial.neck** — `stiffness` 0.4/0.3/0.3 · `damping` 0.08 · `bend` 47.5/55/55 · `radius` 0.08/0.12 · `flow` 0. `rigs/terror_plush.json:axial.neck`.
- **axial.r_arm** — `stiffness` 0.35 · `damping` 0.08 · `bend` 55 · `radius` 0.06 · `flow` 0. `rigs/terror_plush.json:axial.r_arm`.
- **axial.l_arm** — `stiffness` 0.35 · `damping` 0.08 · `bend` 55 · `radius` 0.06 · `flow` 0. `rigs/terror_plush.json:axial.l_arm`.
- **axial.r_leg** — `stiffness` 0.35 · `damping` 0.08 · `bend` 55 · `radius` 0.06 · `flow` 0. `rigs/terror_plush.json:axial.r_leg`.
- **axial.l_leg** — `stiffness` 0.35 · `damping` 0.08 · `bend` 55 · `radius` 0.06 · `flow` 0. `rigs/terror_plush.json:axial.l_leg`.
- **axial.RightWing** — `stiffness` 0.3 · `damping` 0.08 · `bend` 60 · `radius` 0.03 · `flow` 0. `rigs/terror_plush.json:axial.RightWing`.
- **axial.LeftWing** — `stiffness` 0.3 · `damping` 0.08 · `bend` 60 · `radius` 0.03 · `flow` 0. `rigs/terror_plush.json:axial.LeftWing`.
- **axial.tail** — `stiffness` 0.33/0.27/0.2 · `damping` 0.08 · `bend` 46.67/53.33/60 · `radius` 0.06/0.03 · `flow` 0. `rigs/terror_plush.json:axial.tail`.

### Fixed solver and effect settings

The following are named source constants, kept separate from values overridden by the bindings. A constant declaration establishes a value; the mechanics and species rows above identify active call paths. Angle keys in degrees are shown as degrees, distances are in world blocks unless a model/pixel unit is specified, velocities are per tick, and fractional gates, opacity and blend factors are dimensionless. Lookup sizes, sprite indices, iteration counts and particle budgets are counts.

- **AxialChain** — `REST_SPEED` 0.01 · `EDGE_RATE` 0.25 · `AZIMUTH_HALVINGS` 4 · `AZIMUTHS` 16 · `RINGS` 12 · `BISECTIONS` 6. `AxialChain.java:10`.

- **AxialTuning** — `GRAVITY` 0.08 · `TELEPORT` 6.0 · `SLEEP_MOTION` 0.002 · `SLEEP_TICKS` 10 · `CONTACT_SLOP` 0.01 · `CONTACT_KEEP_DEG` 3.0 · `ABSOLUTE_CAP_FACTOR` 2.0 · `NECK_UP_BIAS` 0.5 · `TERMINAL_SPEED` 0.6 · `TURN_MAX_DEG` 40.0 · `FLOW_RATE` 0.3 · `PROBE_DOWN` 1.0 · `MUSCLE_RATE` 0.1 · `SLEEP_EASE_TICKS` 8.0 · `RIDDEN_GROUND_GAZE_DAMP` 0.8 · `RIDDEN_GAZE_FULL_SPEED` 0.1 · `RIDDEN_GAZE_RATE` 0.15. `AxialTuning.java:4`, `AxialTuning.java:10`, `AxialTuning.java:16`.

- **LimbTuning** — `TURN_LIMB_DEAD_ZONE_DEG` 0.8 · `ATTITUDE_PROBE_HEADROOM` 1.0 · `ATTITUDE_START_SHARE` 0.5 · `ATTITUDE_LEAD_TICKS` 4.0 · `ATTITUDE_HOLD_TICKS` 3.0 · `ATTITUDE_MAX_SLOPE_DEG` 45.0 · `ATTITUDE_STILL_MOVE` 0.01 · `ATTITUDE_STILL_REPROBE_TICKS` 10 · `ATTITUDE_EPSILON` 0.001 · `ATTITUDE_STALE_TICKS` 2 · `ATTITUDE_RATE` 0.35 · `ATTITUDE_FALL_RATE` 1.0 · `ATTITUDE_MAX_TURN_DEG` 4.0 · `ATTITUDE_MAX_LIFT` 0.2 · `ATTITUDE_MAX_FALL` 1.0 · `FOOT_RATE` 0.4 · `FOOT_MAX_STEP` 0.3 · `STEP_TRIGGER_STILL` 0.6 · `STEP_TRIGGER_TICKS` 6 · `STEP_STAND_SPEED` 0.01 · `STEP_CLIP_LIFT` 0.15 · `STEP_LEASH_SHARE` 2.0 · `STEP_SPEED` 0.075 · `STEP_LIFT_SHARE` 0.25 · `STEP_LEAD_TICKS` 4 · `STEP_LEAD_SHARE` 1.0 · `STEP_TURN_TICKS` 6 · `STEP_TURN_SWING_TICKS` 2 · `STEP_SWING_TRAIL_SHARE` 0.4 · `STRIDE_SHARE` 0.85 · `LEAD_DROP_SHARE` 0.5 · `STRIDE_TICKS` 16 · `STRIDE_FLOOR_SHARE` 0.4 · `LIMB_STRAIGHT_SHARE` 0.985 · `PLANT_IN_SHARE` 0.5 · `PLANT_OUT_SHARE` 0.0 · `PLANT_LEASH_SHARE` 0.5 · `PLANT_HOP_LIFT` 0.25 · `PLANT_RELEASE_TICKS` 3 · `PLANT_LEAD_SHARE` 0.6 · `PLANT_TWIST_DEG` 40.0 · `PROBE_RISE` 1.1 · `STEP_PACE_HOME_SHARE` 4.0 · `STEP_TICKS` 8 · `STEP_PAIR_COOLDOWN` 1 · `STEP_ASKED_SHARE` 0.35 · `IMPACT_TICKS` 4 · `STEP_SUPPORT_TOLERANCE` 0.1 · `STEP_RELEASE_TICKS` 6 · `SWING_LOOK_TICKS` 3 · `SWING_RISE_RATE` 0.5 · `SWING_FALL_RATE` 0.6 · `STEP_LANDING_RATE` 0.5 · `CURL_SCAN` 8 · `CURL_STEPS` 8 · `FALL_CATCH_BLOCKS` 6.0 · `ONE_G` 0.08 · `LOAD_SMOOTHING_TICKS` 1.5. `LimbTuning.java:4`, `LimbTuning.java:10`, `LimbTuning.java:16`, `LimbTuning.java:22`, `LimbTuning.java:28`, `LimbTuning.java:34`, `LimbTuning.java:40`, `LimbTuning.java:46`, `LimbTuning.java:52`, `LimbTuning.java:58`.

- **RigTuning** — `LOD_FULL_BLOCKS` 32.0 · `LOD_HALF_BLOCKS` 64.0 · `LOD_QUARTER_BLOCKS` 128.0 · `LOD_BAND_BLOCKS` 4.0 · `WING_VELOCITY_GAP_TICKS` 5 · `OFFSCREEN_RENDER_TICKS` 3. `RigTuning.java:4`.

- **AttitudeSolver** — `JITTER_DECAY` 0.9 · `CARRY_MAX_STEP` 2.0 · `FALL_SHARE_OUT` 0.125 · `FALL_RAY_HEADROOM` 0.5. `AttitudeSolver.java:27`.

- **FootPlant** — `MAX_STEPS` 1. `FootPlant.java:7`.

- **GaitPlan** — `PAIR_WITHIN_PX` 16.0. `GaitPlan.java:8`.

- **Ground** — `PROBE_UNDER` 0.01 · `EDGE_RESOLUTION` 0.0625. `Ground.java:6`.

- **WingsStage** — `UPSIDE_DOWN_DEGREES` 140.0 · `ROLL_SHARE` 0.65 · `BANK_SHARE` 0.75 · `IN_TICKS` 6.0 · `OUT_TICKS` 12.0 · `SHAPE_TICKS` 6.0 · `DODGE_TICKS` 3.0 · `SMOOTH_TICKS` 2.5 · `MAX_STEP_TICKS` 4.0. `WingsStage.java:9`, `WingsStage.java:15`.

- **SwimStage** — `FADE_TICKS` 8.0 · `SMOOTH_TICKS` 6.0 · `MAX_STEP_TICKS` 4.0 · `SURFACE_DEPTH` 1.5 · `FLOAT_TICKS` 5.0 · `FLOAT_REACH` 4 · `NUDGE_MOVE` 1.0 · `NUDGE_TURN` 0.02 · `FULL_TURN` 2.0. `SwimStage.java:28`, `SwimStage.java:34`.

- **LayerDriver** — `WAKE_TICKS` 5 · `WEIGHT_EPSILON` 0.005 · `ANIM_SPEED_SMOOTHING` 0.2. `LayerDriver.java:22`.

- **MembraneFlex** — `CREASE_FRAC` 0.075 · `FLIGHT_FRAC_MULT` 2.0 · `BASELINE_FRAC` 0.035 · `TURB_FREQ` 0.35 · `TURB_SPEED_REF` 0.8 · `TURB_FREQ_EXP` 2.2 · `TURB_FREQ_SPEED_CAP` 3.0. `MembraneFlex.java:14`, `MembraneFlex.java:20`.

- **MembraneMesher** — `GU` 3 · `GV` 2 · `CREASE_BOW` 0.18. `MembraneMesher.java:13`.

- **ColdBreath** — `PERIOD_CALM` 56 · `PERIOD_WORKING` 34 · `PERIOD_ASLEEP` 90 · `DRIFT` 0.045 · `MAX_DISTANCE_SQ` 2304.0. `ColdBreath.java:18`.

- **FaunaFlightParticleHelper** — `MAX_GROUND_DISTANCE` 16.0 · `MAX_WATER_DISTANCE` 8.0 · `BASE_PARTICLE_COUNT` 12 · `WASH_AMOUNT` 1.3 · `WASH_RADIUS` 1.1 · `BURST_GROUND_REACH` 3.0. `FaunaFlightParticleHelper.java:30`.

- **FaunaWingTrailManager** — `TRAIL_LENGTH` 30 · `THROTTLE_THRESHOLD` 0.9 · `MAX_OPACITY_THROTTLE` 1.3. `FaunaWingTrailManager.java:12`.

- **FootDust** — `MOVING` 0.02 · `FROM` 0.15 · `FULL` 0.3 · `FLOOR` 0.35 · `RUN` 0.5, 1.0, 2.0, 3.2, 4.5 · `WALK` 0.0, 0.0, 0.45, 1.1, 1.8 · `STRIDE` 8 · `KICK` 0.45 · `KICK_WALK` 0.25. `FootDust.java:13`, `FootDust.java:19`.

- **LightningBoltRenderer** — `STRIKE_LIFESPAN` 2. `LightningBoltRenderer.java:20`.

- **SleepBubbleParticle** — `ALPHA` 0.6 · `FADE_FROM` 0.65 · `SWIM_SIZE` 1.4 · `SWIM_FRICTION` 0.9 · `SWIM_BUOYANCY` -0.12. `SleepBubbleParticle.java:17`.

- **SleepBubbles** — `EXHALE_TICKS` 36 · `MOST_PER_BREATH` 3 · `LIFT` 0.01 · `LIFT_SPREAD` 0.006 · `ALONG` 0.003 · `MAX_DISTANCE_SQ` 1024.0. `SleepBubbles.java:20`.

- **SwimBubbles** — `EXHALE_SHARE` 0.4 · `FEWEST_PER_BREATH` 5 · `MORE_PER_BREATH` 4 · `LIFT` 0.03 · `LIFT_SPREAD` 0.03 · `ALONG` 0.03 · `MAX_DISTANCE_SQ` 1024.0. `SwimBubbles.java:18`, `SwimBubbles.java:24`.

- **SwimWake** — `MOVING` 0.03 · `DEPTH` 0.12 · `DEPTH_BY_SPEED` 0.6 · `PART_DEPTH` 0.7 · `REST_RIPPLE_TICKS` 12 · `RANGE` 96.0. `SwimWake.java:20`.

- **WaterSpray** — `WAKE_FROM` 0.45 · `WAKE_FULL` 1.6 · `WAKE_BUDGET` 24 · `BEAT_BUDGET` 36. `WaterSpray.java:13`.

- **WaterSprayParticle** — `ALPHA` 0.8 · `FADE_FROM` 0.7. `WaterSprayParticle.java:16`.

- **WingWashParticle** — `DUST_LIFT` 0.35 · `DEBRIS_LIFT` 0.15 · `WALL_REACH` 0.75. `WingWashParticle.java:20`.

- **FaunaWaveManager** — `CREST` 0.6 · `CREST_CHANCE` 0.04 · `CREST_BUDGET` 16 · `CREST_RANGE_CHUNKS` 3 · `RIDGE` 0.9 · `RIDGE_STEP` 0.25 · `BREAKS_FROM` 0.6 · `BREAK_WHOLE` 0.35. `FaunaWaveManager.java:31`, `FaunaWaveManager.java:37`.

- **WaveConstants** — `BLOCKS_PER_CHUNK` 16 · `PIXELS_PER_BLOCK` 4 · `SIMULATION_RESOLUTION` 64 · `DAMPING` 0.935 · `WAVE_SPEED` 0.42 · `CREST` 0.6 · `SWELL` 0.04 · `TROUGH` -0.04 · `LIFT_MOST` 0.6 · `LIFT_GAIN` 0.26 · `LIFT_HEIGHT` 0.25 · `LIFT_LEVEL` 0.2 · `LIFT_SLOPE` 0.5 · `LIFT_SKEW` 0.35 · `LIFT_RISE` 0.12 · `WATER_HEIGHT_OFFSET` 0.89088887 · `MIN_ENERGY_THRESHOLD` 0.0015 · `IDLE_TICKS_BEFORE_SLEEP` 25 · `IDLE_TICKS_BEFORE_REMOVAL` 100. `WaveConstants.java:4`, `WaveConstants.java:10`, `WaveConstants.java:16`, `WaveConstants.java:22`.

- **WaveRelief** — `SIDE` 65 · `FLAT` 0.012 · `CELL` 0.25. `WaveRelief.java:4`.

**Wing wash by ground surface.** Shares multiply the available emission count, so dust and debris can coexist. Out/up ranges are the configured random launch components before the rest of the burst calculation. `WingWashGround.java:22`, `FaunaFlightParticleHelper.java:173`, `FaunaFlightParticleHelper.java:198`.

| Surface | Dust share / alpha | Debris share / first sprite | Outward min–max | Upward min–max | Source |
|---|---|---|---|---|---|
| grass | 0.67 / 0.75 | 0.75 / 0 | 0.2–0.38 | 0.06–0.14 | `WingWashGround.java:12` |
| soil | 0.67 / 0.75 | 0 / -1 | 0–0 | 0–0 | `WingWashGround.java:13` |
| sand | 1 / 0.8 | 1.33 / 6 | 0.26–0.46 | 0.04–0.11 | `WingWashGround.java:14` |
| stone | 0.42 / 0.5 | 0.58 / 12 | 0.22–0.4 | 0.05–0.13 | `WingWashGround.java:15` |
| leaves | 0 / 0 | 0.92 / 18 | 0.18–0.32 | 0.04–0.1 | `WingWashGround.java:16` |
| snow | 1 / 0.85 | 1 / 24 | 0.2–0.38 | 0.06–0.16 | `WingWashGround.java:17` |
| pine | 0 / 0 | 0.92 / 30 | 0.18–0.32 | 0.04–0.1 | `WingWashGround.java:18` |
| dust | 1 / 0.75 | 0 / -1 | 0–0 | 0–0 | `WingWashGround.java:19` |
