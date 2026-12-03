# Part 2. Animation as used per creature

## A. Animation graphs

The player can see a gait continue underneath an attack. Obsidiceratops is the clearest example. One hit action drives two clips. As the animal moves, the standing hit loses weight and the moving hit gains weight. Both sample the same action time. The moving clip leaves the legs to the gait. (`ObsidiceratopsClient.java:154–178`, `obsidiceratops.astemirmodel → animations[attack1_move].bones`)

**How to read the tables.** The stack runs from base to top. Within a state-machine row, read left to right. The first true condition wins from **any** previous state. A time after `@` is the destination’s blend time in seconds. An omitted time means **0 seconds**. All the state changes below use **linear** easing. The separately named sine curves shape **action weights**. They do not change the state-transition curve. (`StateMachineNode.java:55–71,98–127`, `State.java:10–20,47–66`, `ActionState.java:290–303,392–403`)

| Notation | Exact meaning |
|---|---|
| `A clip` | Sample the corresponding action clock. Select it while that action is active unless another condition is shown. Default action speed is 1. (`ClipNode.java:140–145,181–188`, `ActionEvaluator.java:17–21`, `ActionState.java:35–42,377–380`) |
| `Wn`, `Rn` | Walk or run distance clock multiplied by `n`. Other named clips use linear time at speed 1 unless marked `A`. (`EntityLocomotion.java:199–205,223–230`, `ClipNode.java:128–141,151–159`) |
| `w`, `sit`, `sum` | Interpolated walk weight, the indicated sitting weight, and a sum clamped to 0–1. An action contributes its eased weight. An ordinary Boolean contributes 0 or 1. (`EntityLocomotion.java:183–193`, `Weight.java:41–70`, `ActionState.java:290–303`) |
| `empty` | Unconditional fallback with identity pose and weight 0. A transition to it can fade out the preceding state. (`EmptyNode.java:12–23`, `TransitionNode.java:139–159,170–175`) |
| Layer ownership | Every `LayerNode` in these tables uses the default **override**, linear layer weight and **all-bones mask**. It writes only bones modified by its upper child. There is no additive creature clip layer here. A `BlendNode` also considers bones modified only by its first child. Exact named-bone procedural modifiers are in B. (`LayerNode.java:46–60,76–88,119–125`, `BlendNode.java:50–65,81–85,114–120`, `ModifierNode.java:91–97`; individual graph construction is cited below.) |

### Lushsaur

`idle → walk/run/charge → head actions → rest/burial/tail/death → head and visibility modifiers`. Action weights use sine-in on entry and sine-out on exit. (`LushsaurClient.java:106–181`)

| Layer | States in priority order | Upper weight | Source |
|---|---|---|---|
| Gait over `idle` | Running and charging → `run_attack R3.5 @.2`; running → `run R3.5 @.2`; otherwise `walk W3.5 @.2` | `w` | `LushsaurClient.java:168–181` |
| Head actions | `A attack1` headbutt, `A attack2` bite, `A roar @.1`, `A eat`, `empty @.5` | Sum of those four actions | `LushsaurClient.java:150–165` |
| Upper state | `A death`, `A up @.3`, sitting → `rest @.3`, `A down @.2`, emerge active → **linear** `emerge @.2`, bury active → **linear** `bury @.2`, buried → `hide @.3`, `A attack3` tail stomp, `A attack4 @.1` tail swing, `empty @.5` | Sum of sitting, buried and the seven listed actions including death | `LushsaurClient.java:119–147` |

### Therimoss

`idle → gait → climbing → mantle blend → body actions → jump/fall/land → wall and look modifiers`. Action weights use sine-out on entry and sine-in on exit. (`TherimossClient.java:133–217`)

| Layer | States in priority order | Upper weight | Source |
|---|---|---|---|
| Gait over `idle` | Running → `run R2.5 @.2`; otherwise `walk W2 @.2` | `w × grounded`, grounded smoothed at .2. Grounded means out of water and either on ground or fewer than 6 air ticks while not falling. | `TherimossClient.java:207–217`, `TherimossEntity.java:712–714` |
| Climb over gait | `A climb_start`, `A climb_stop`, climbing with `climbVelocity > .05` → `climb_up @.2`, climbing with `< −.05` → `climb_down @.2`, climbing → `climb_idle @.2`, `empty` | Sum of start, stop and climbing | `TherimossClient.java:146–162` |
| Mantle | Blend preceding movement with `A climb_finish` | Finish action weight smoothed at .3 | `TherimossClient.java:173–176` |
| Body over mantle | `A death`, `A up @.3` before fade-out, `A down @.3` before fade-out, sitting → `resting @.3`, `A eat`, `A attack2` bite, `A attack1` claw, `A attack3` throw, `empty @.5` | Sum of sitting smoothed at .3, mantle weight and all listed action weights | `TherimossClient.java:163–190` |
| Air over body | `A jump`, `A land`, falling → `fall_idle @.2`, `empty @.3` | Sum of jump, land and falling smoothed at .1 | `TherimossClient.java:191–204` |

### Coralosaur

`sleep/idle → swim → grab/drag/bury → wake/camouflage/special/bite/death → look and visibility`. Action weights use the animator’s linear defaults. (`CoralosaurClient.java:123–183`, `AnimatorModule.java:23–27`)

| Layer | States in priority order | Upper weight | Source |
|---|---|---|---|
| Still | Buried → `sleep`, unburied → `idle`, `empty @.5` | Base | `CoralosaurClient.java:177–183` |
| Swimming | `swim W3.5` over still pose | `w` | `CoralosaurClient.java:177–183` |
| Victim handling | `A grab`, `A drag_down`, `A bury`, `empty @.5` | Sum of those actions | `CoralosaurClient.java:160–174` |
| Upper state | `A death`, `A wake`, `A down` for camouflage, `A special`, `A bite`, `empty @.5` | Sum of those actions **plus sitting weight**. Sitting has no corresponding pose state here. | `CoralosaurClient.java:136–157` |

The camouflage action can sound and finish even though its requested `down` clip is absent. Both assets have `camo`. Lookup uses the exact name. A missing animation skips clip update and event dispatch. (`CoralosaurEntity.java:572–576`, `CoralosaurClient.java:137–143`, `AnimationContainer.java:17–21,43–45`, `ClipNode.java:34–46,50–71,77–82`, `coralosaur.astemirmodel` and `coralosaur_baby.astemirmodel → animations[].name`)

### Obsidiceratops

`idle → gait → standing hit → moving hit → tail/eat/warn/drink/death → sit and look`. Action weights use sine-in and sine-out. (`ObsidiceratopsClient.java:111–178`)

| Layer | States in priority order | Upper weight | Source |
|---|---|---|---|
| Gait over `idle` | Running and charging → `charge R4 @.2`; running → `run R4 @.2`; otherwise `walk W3.5 @.2` | `w × (1 − sit)` | `ObsidiceratopsClient.java:154–170` |
| Standing hit | `A attack1` | Hit weight × `(1 − w)` | `ObsidiceratopsClient.java:171–175` |
| Moving hit | `A attack1_move` | Same hit weight × `w` | `ObsidiceratopsClient.java:171–178` |
| Upper state | `A death`, `A attack2` tail, `A eat`, `A agro` warn, `A drink1`, `A drink2`, `empty` | Sum of the six actions | `ObsidiceratopsClient.java:129–151` |

### Chorusoatl

`blink underneath [ground/air → actions → death] → flight rotation, neck look and sit`. The blink remains visible wherever the upper pose leaves its eye bones alone. Action weights use sine-in-out in both directions. (`ChorusoatlClient.java:82–121`, `LayerNode.java:76–88`, `chorusoatl.astemirmodel → animations[blink].bones`)

| Layer | States in priority order | Upper weight | Source |
|---|---|---|---|
| Ground branch | `idle` with `walk W3.5` above it. Walk evaluator returns 0 while flying. | `w` | `ChorusoatlClient.java:150–156` |
| Air branch | Blend `fly_idle` with moving machine. Gliding → `fly2 @1`; otherwise `fly1 @1`. | `flyingMotion` | `ChorusoatlClient.java:157–162` |
| Movement machine | `A up @.15` and `A land @.15` only before their actions fade out; flying → air branch `@.25`; otherwise ground branch `@.25` | Selected branch | `ChorusoatlClient.java:163–167` |
| Actions | `A scream`, `A shake`, `A attack1` bite, `A attack2` hit, `A attack3` spit, `A fly_attack`, `empty` | Sum of the six actions | `ChorusoatlClient.java:125–147` |
| Death | Falling dead → linear `death_air_fall_idle @.1`; `A death_air_ground_impact @.1`; `A death_ground @.1`; `empty` | Sum of falling dead smoothed at .1 and both death actions | `ChorusoatlClient.java:104–119` |
| Blink base | `blink` below the entire preceding result | Upper result at 1 | `ChorusoatlClient.java:110–122` |

### Sculkraptor

`idle → gait → scream/sniff → death/bite/spit → look and sit`. Clip names below omit `animation.ec_ad.sculkraptor.`. Action weights use sine-in and sine-out. (`SculkraptorClient.java:39–48,63–125`)

| Layer | States in priority order | Upper weight | Source |
|---|---|---|---|
| Gait over `idle` | Running → `run R3.5 @.2`; otherwise `walk W3.5 @.2` | `w × (1 − sit)` | `SculkraptorClient.java:112–125` |
| Sensing and scream | `A scream` sonic boom, `A sniff`, `empty @.2` | Sum of boom and sniff | `SculkraptorClient.java:96–109` |
| Upper state | `A death`, `A bite` standing bite, `A ranged` spit, `empty @.2` | Sum of those three actions | `SculkraptorClient.java:76–93` |

### Sculksaur

`idle → gait → running bite/listen → major actions → tendrils → head and wart visibility`. Clip names below omit `animation.ec_ad.sculksaur.`. Action weights use sine-in and sine-out. (`SculksaurClient.java:49–60,72–150`)

| Layer | States in priority order | Upper weight | Source |
|---|---|---|---|
| Gait over `idle` | Running → `run3 R3 @.2`; otherwise `walk W3.5 @.2` | `w` | `SculksaurClient.java:138–150` |
| Moving actions | `A run2` running bite, `A listen`, `empty @.5` | Sum of running bite, listen **and sense** | `SculksaurClient.java:122–135` |
| Major actions | `A spawn`, `A death`, `A attack` standing bite, `A tail_attack`, `A explosion` sonic boom, `A roar`, `empty @.5` | Sum of the six actions | `SculksaurClient.java:91–119` |
| Tendrils | `A tendrils` over the result | Sense action weight. The clip keys `tendril3`, `tendril4`, `tendril5`, `h_tendril1`, `h_tendril2`. | `SculksaurClient.java:83–88`, `sculksaur.astemirmodel → animations[animation.ec_ad.sculksaur.tendrils].bones` |

### Archie

`water/crouch/normal idle → water/crouch/run/walk → attack/hurt → look and riding pose`. Action weights use the linear defaults. (`ArchieClient.java:50–93`, `AnimatorModule.java:23–27`)

| Layer | States in priority order | Upper weight | Source |
|---|---|---|---|
| Still | Water predicate `method_5869` → `swim_idle @.3`; crouching → `sneak_idle @.3`; otherwise `idle @.3` | Base | `ArchieClient.java:82–87` |
| Moving | Same water predicate → `swim W3.5 @.3`; crouching → `sneak_walk W3.5 @.3`; running → `run R3.5 @.3`; otherwise `walk W3.5 @.3` | `w` | `ArchieClient.java:88–93` |
| Actions | `A attack`, `A hurt`, `empty @.5` | Attack + hurt | `ArchieClient.java:68–79` |

## B. Procedural motion

**Looking and turning.** The organic look takes negative head-minus-body yaw and negative head pitch, clamps each target, then moves each axis by `clamp(error × damping, −speed, +speed)` per tick. The rendered angles interpolate between ticks. The smooth body root chases `180° − bodyYaw` by angle interpolation. Ground turn roll targets `clamp(−wrappedBodyYawChange × intensity, ±limit)` when horizontal displacement squared exceeds `.00001`. Otherwise its target is zero. (`Modifier.java:192–221`, `CommonRootOperations.java:117–138,152–170`)

In the table, **standard look** means speed **10°/tick**, damping **.1**, yaw **±45°**, pitch **±65°**, full weight on the named bone. **Standard tail** means rest offset **(0,.15,1)**, stiffness **.15**, damping **.8**, gravity **−.03**, translation inertia **0**, turn inertia **.4**, default rotation axes **XY**. Damping and axes are library defaults. Turn-roll triples give **limit in degrees, intensity, chase fraction**. (`Modifier.java:192–220`, `PhysicsModule.java:66–83,112–146,384–394`; installations below)

| Creature | What moves and by how much | Source |
|---|---|---|
| Lushsaur | Head uses standard look. Body yaw .3. Turn roll `(15,.8,.2)`. Adult standard tail follows `tail1 → tail2 → mase`. A separate hanging chain follows `string → beetroot`, axes XZ, rest `(0,−2.071,0)`, stiffness .03, damping .97, gravity −.08, inertia `(0,1)`. Baby uses only `tail → tail2` with standard tail settings. Rest, down, up and hide are authored poses. Idle body scale alternates `(1,1,1)` and `(1.01,.99,1)` at whole seconds across 4 s. The eyebrows have their own keyed movement. | `LushsaurClient.java:82–93,106–129,184–214,223–225`, `lushsaur.astemirmodel → animations[idle].bones.{body,Eyebrows}` |
| Therimoss | Head uses full standard look. Neck gets another instance at .5 weight. Body yaw .3. Roll `(15,.8,.2)`. Root rotates on X and shifts on Z for the wall. Wall offset targets 1 while climbing and 0 otherwise at .1. A wall jump targets 45° at tick 1 and 0° at tick 10. Both ages request standard tail `tail1 → tail2`; both assets contain `tail2` and `tail`, but lack `tail1`. The chain skips an unresolved bone. Rest is `resting`. Body breath is a 2 s sine at ±1% scale. Adult idle eyelid Y reaches 0 at 2.1667 s and returns to 2 at 2.5833. Baby reaches 0 at 1.9167 and returns to 2 at 2.4583. | `TherimossClient.java:94–105,133–143,163–168,220–229,280–282`, `TherimossEntity.java:138–144`, `TherimossActions.java:152–160`, `PhysicsModule.java:97–109`, `therimoss.astemirmodel` and `therimoss_baby.astemirmodel → bones[].name, animations[idle].bones.{body,eyelids}` |
| Coralosaur | Head look uses speed 10, damping .1 and **±45° on both axes**. Body yaw .3. The baby asset names the bone `_head`; the exact `head` rule misses it. Adult idle body Y follows `sin(360t/3)` with a phase-shifted pitch and roll. Buried selects `sleep` and shows `eyebrow` where present. Sitting tweens toward 1 or 0 at .1 and contributes to the upper layer. The graph supplies no separate sit clip, spring chain or foot solver. | `CoralosaurClient.java:90–95,123–157,177–183,198–200`, `CoralosaurEntity.java:798–801,859`, `ModifierNode.java:91–97`, `coralosaur.astemirmodel → animations[idle].bones.body`, `coralosaur_baby.astemirmodel → bones[].name` |
| Obsidiceratops | Head uses standard look. Body yaw .3. Roll `(20,1.3,.3)`. Adult has standard tail `tail → tail2`. Baby skips physics setup. Sit weight chases at .4. At full sit, `body` pitches +5° and moves Y −1. Both left legs roll −75°, pitch +30°, move Y −.7. Both right legs roll +75° with the same pitch and drop. Adult idle body X/Z scale uses `1 + .0025(1 − sin θ)` and Y uses `1 − .005(1 − sin θ)`, with `θ = 360t/2 − 70°`. | `ObsidiceratopsClient.java:87–98,111–126,181–193,230–232`, `ObsidiceratopsEntity.java:203–205,278`, `obsidiceratops.astemirmodel → animations[idle].bones.body.scale` |
| Chorusoatl | Standard look goes to `neck1`. Body yaw .3. Flying root `chorusoatl` gets X `−flyingPitch`, Y 0, Z `flyingRoll`. Moving flight targets roll `clamp(−2.5 × yawChange, ±60°)` and pitch `atan2(−vy,horizontalSpeed)`, chasing at .05. Grounded or slow flight with expired glide timer returns toward neutral at .1. Motion weight chases at .1. Sit chases at .2. Full sit pitches `body` −22°, lowers it .5, pitches `neck1` +22°, `leg1/2` +42°, `kee1/2` −40°, and yaws `wing1/2` −30°/+30°. Both ages blink `eye2` first, Y scale 1→0→1 at 0/.16/.44 s, then `eye1` at .52/.68/.96 s, in a 2.48 s loop. Idle body Y goes 0→−1→0 at 0/.96/1.92 s. | `ChorusoatlClient.java:75–101,110–122,186–188`, `ChorusoatlEntity.java:229–231,274–303`, `chorusoatl.astemirmodel` and `chorusoatl_baby.astemirmodel → animations[blink].bones, animations[idle].bones.body` |
| Sculkraptor | Head uses standard look. Body yaw .3. Roll `(15,1.2,.3)`. Sit chases at .3, lowers `body` by .3 and pitches `leg_left` and `leg_right` −20°. Idle body scale follows `1 − .01 sin(360t−90°)`; neck and tail expand in the opposite phase. Adult and baby use the same graph. The client installs no tail chain or foot solver. | `SculkraptorClient.java:50–74,112–125,132–134`, `SculkraptorEntity.java:183–187,352`, `sculkraptor.astemirmodel → animations[animation.ec_ad.sculkraptor.idle].bones.{body,neck,tail}` |
| Sculksaur | Head uses standard look. Body yaw .3. Roll `(15,.8,.2)`. Standard tail `tail1 → tail2`. Feet follow the ground as described below. Idle body Y follows `(sin(187.5t+90°)−1)/2`. Six exact visibility groups cover `wart1–3`, `4–5`, `6–7`, `8–10`, `11–12`, `13–14`. The renderer selects one model. | `SculksaurClient.java:62–88,153–165,199–201`, `SculksaurEntity.java:132–137,357–365,936–939`, `sculksaur.astemirmodel → animations[animation.ec_ad.sculksaur.idle].bones.body.position` |
| Archie | `head` takes negative net yaw and pitch directly at factors 1 and 1. The modifier supplies no speed cap. Root uses `180° − bodyYaw` directly. Riding switches weight immediately to 1, lowers `root` .25 and pitches both legs +65°. `LeftLeg` yaws +15° and `RightLeg` −15°. Idle `Body` scales equally on all axes by `1 + .01 sin(360t/2)`. One model is selected. | `ArchieClient.java:50–65,103–105`, `Modifier.java:126–128,171–180`, `CommonRootOperations.java:22–24`, `archie.astemirmodel → animations[idle].bones.Body.scale` |

**Sculksaur’s foot placement.** Each `leg_left/right` uses its matching `foot_ground_left/right` locator and a radius of 1.5 blocks. On ground, outside the two excluded fluid states, it casts down at the centre and at ±1.5 on X and Z. Each ray starts at entity base Y +1.25 and travels 2.5 blocks. The highest accepted solid hit wins. A miss gives base Y. The target offset is clamped to ±1 block and chased at .25 per tick. The final pass translates the leg vertically above a .001 threshold. No root bone is assigned, so body offset stays zero. This solver supplies no terrain-normal body pitch. (`SculksaurClient.java:153–165`, `LegSolverModule.java:16–40,59–89,92–118,138–180`)

**Body control before rendering.** Lushsaur, Therimoss, Coralosaur, Obsidiceratops, Chorusoatl and Sculksaur configure body control with 35° maximum head yaw, 15 stable ticks, 10° change threshold and .07 body interpolation. Sculkraptor uses 45°, 15, 20° and .13. Moving on ground uses .15. Airborne follow uses the configured speed ×1.5. Quiet standing progressively reduces the allowed head angle and uses speed ×.6. These values act before the render-root yaw smoothing above. (`SmoothBodyControl.java:19–27,34–74`, `LushsaurEntity.java:349`, `TherimossEntity.java:226`, `CoralosaurEntity.java:808`, `ObsidiceratopsEntity.java:189`, `ChorusoatlEntity.java:511`, `SculksaurEntity.java:499`, `SculkraptorEntity.java:273,393–395`)

**Shared root and visibility details.** The dinosaur clients with separate baby assets apply `max(1/entityScale,0)` at the root. The listed clients also install the library shaking and upside-down-name operations. The tabled client setups contain no neck spring chain or general slope-pitch operation. Lushsaur gates `moss1/2`, `saddle` and `mase`. Therimoss gates its four saddle bones. Coralosaur switches harness/back coral and individual storage bones. Obsidiceratops gates saddle, harness and rope and hides the four spear bones in the base modifier. Chorusoatl gates its four saddle bones. (`ADRootOperations.java:7–10`, `CommonRootOperations.java:15–24,42–46`, `LushsaurClient.java:46–56,82–93,106–115`, `TherimossClient.java:53–58,94–105,133–143`, `CoralosaurClient.java:46–57,90–95,123–133`, `ObsidiceratopsClient.java:56–64,87–98,111–119`, `ChorusoatlClient.java:45–47,75–91`, `SculkraptorClient.java:50–74`, `SculksaurClient.java:62–80,153–165`, `ArchieClient.java:50–65`)

## C. Actions, gameplay ticks and locks

**Reading an action row.** `Clip / clock` gives the adult asset length and configured action length in seconds. A single value means both are equal. Baby length differences appear in the row or in D. `In/out/exit` gives fade-in duration, fade-out duration and the time fade-out starts, all in seconds. `end` means the configured clock length. `H` means the **action** holds its last frame; every unmarked action has hold false. Asset `hold` is recorded independently in D. The source column gives the action definition. Every clip length also cites the corresponding named asset and `animations[clip].length` in D. (`ActionState.java:23–52,118–145,201–204,281–287`, `Animation.java:17–21`)

**What the locks cover.** `M` blocks horizontal travel input, `T` blocks ordinary controlled turning, `MT` does both, and `—` means the action adds neither lock. Unless qualified, a lock lasts while the action is active, including its fade. A travel lock can coexist with gravity, a programmed impulse or a scripted position change. Sitting and other state-wide locks are stated with each creature. (`AbstractComplexMob.java:126–132`, `AbstractComplexMonster.java:95–102`, `AbstractComplexMount.java:147–155`, `ActionState.java:342–370`, `ClimbController.java:181–215`)

**Interruption and synchronization apply to every row.**

- Each action type has its own state. Ordinary play checks its condition and refuses an already-active instance of that type. Starting a different type does not stop the first clock. Every registered clock ticks. The visible winner is set by A. `stop()` clears a clock immediately. A failing action condition starts fade-out. Sculksaur sense explicitly permits a same-type restart. (`SyncedActionHolder.java:19–23,49–64,102–105`, `ActionState.java:70–106,138–176,191–199,276–283`, `SculksaurEntity.java:304–306`)
- Callers can prevent overlap. Examples include mounted attacks gated by `isNoActionActive`, target-gated AI and the default action behaviour. Ending an AI behaviour calls its own stop hook. That base hook does not stop the action clock. Archie can receive hurt during attack, and attack still has higher visual priority. (`LushsaurEntity.java:430–441`, `TherimossEntity.java:310–321`, `ObsidiceratopsAI.java:39–44,63–65`, `ActionBehaviour.java:35–43,52–80`, `ArchieEntity.java:425–435`, `ArchieClient.java:68–78`)
- The server starts the action and sends target kind, entity ID, numeric action type, tick offset 0 and hand to tracking players. A player who begins tracking receives each active action at its current tick count. The receiving client resolves the type and holder, then force-starts at that offset. Reload rebuilds states and invalidates the transform system. The network carries action state, not bone poses. (`SyncedActionHolder.java:25–60`, `FabricServerNetworkPlatformHelper.java:46–55,65–68`, `FabricALMod.java:20–24`, `PacketActionState.java:27–30,50–66,80–97`, `AstemirLibClient.java:175–179,186–216`)
- Length and fades round to integer ticks at 20 ticks/s. Tick numbers below are the **zero-based callback indices**. Dispatch advances through crossed indices up to `floor(nextProgress−.00001)` and only below action length. Finish fires once on reaching length. A held action clamps progress and calls its last tick again. A normal action can remain active through its fade after the nominal length. (`ActionState.java:44–52,86–106,109–177,201–204`)
- “Hit” means an attempted hit. The shared target helper attacks the stored target, clearing it on success, or uses a forward search if no target is stored. Sculksaur has its own stored-target implementation. Gameplay callbacks, AI timers and the client-side sound/particle tracks in D are distinct sources of cues. (`ActionTargetEntity.java:10–20`, `SculksaurEntity.java:328–334`, `AnimatorModule.java:59–87`)

### Lushsaur

Buried or sitting blocks both movement and turning independently of the action. Tail swing releases both at fade-out. Removing the mace rejects or fades both tail attacks. (`LushsaurEntity.java:166–176,198–201,456–478`, `ActionState.java:70–76,138–145`)

| Action → clip | Clip / clock | In/out/exit | Lock | Gameplay cue | Source |
|---|---:|---|---|---|---|
| Headbutt → `attack1` | .75 | .1/.4/.6 | — | Start headbutt sound. Tick 10 hit and break eligible blocks ahead. | `LushsaurEntity.java:149–157` |
| Bite → `attack2` | .7917 | .1/.4/.5 | — | Start bite sound. Tick 8 hit. | `LushsaurEntity.java:158–165` |
| Tail swing → `attack4` | 1.9583 | .3/.8/1.7 | MT before fade-out | Start swing sound. Tick 20 area hit, radius adult 4, baby 2. | `LushsaurEntity.java:166–174,456–472` |
| Tail stomp → `attack3` | 1.25 | .2/.4/1 | MT | Start stomp sound. Tick 18 explosion sound and area hit, radius adult 6, baby 3. Hit applies Dazed for 60 ticks. | `LushsaurEntity.java:175–201` |
| Roar → `roar` | 2.5 | .2/.8/2 | M | Tick 10 roar sound. | `LushsaurEntity.java:202–206` |
| Eat → `eat` | 4.75 | .2/1/4 | M | Tick 3 attempts to destroy the target block. Success plays eat sound and clears sheared state. | `LushsaurEntity.java:207–212` |
| Death → `death` | 3 | .1/0/end H | MT | Hold. Entity supplies its death sound separately. | `LushsaurEntity.java:213,594` |
| Emerge → `emerge` | 2.4583 | 0/.8/2.2 | MT | Start clears buried and plays emerge sound. Client clip has its own linear clock. | `LushsaurEntity.java:214–217`, `LushsaurClient.java:125` |
| Bury → `bury` | 2.5833 | .1/0/end | MT | Start bury sound. Finish sets buried. Client clip has its own linear clock. | `LushsaurEntity.java:218–220`, `LushsaurClient.java:126` |
| Rise → `up` | 3.5 | .2/.8/3 | M | Tick 64 sets idle. Sitting also locks turning until cleared. | `LushsaurEntity.java:221–225,456–478` |
| Sit down → `down` | 3.5 | .2/.2/end | M | Tick 64 sets sitting. Sitting then has priority over `down`. | `LushsaurEntity.java:226–230`, `LushsaurClient.java:122–124` |

### Therimoss

Sitting blocks both controls. Climbing blocks ordinary turning but allows the mount head exception. The climb controller freezes normal travel during start, stop and finish and holds grid yaw throughout those actions or climbing. Scripted mantle travel still runs. Partial `M` windows below use the action’s rounded length minus the stated offset. (`TherimossEntity.java:285–295,349–371`, `TherimossActions.java:75–77`, `ClimbController.java:44–76,147–149`, `ActionState.java:352–359`)

| Action → clip | Clip / clock | In/out/exit | Lock | Gameplay cue | Source |
|---|---:|---|---|---|---|
| Rise → `up` | 3.5 | .4/.6/3 | MT | Each callback sets idle. | `TherimossActions.java:31` |
| Sit down → `down` | 2.5 / 3 | .4/.6/2.4 | MT | Each callback sets sitting. Client selects this clip before fade-out, then can select resting. | `TherimossActions.java:32`, `TherimossClient.java:165–167` |
| Attach → `climb_start` | 1.1667 | .2/.2/.95 | MT | Start zeroes velocity and sets climbing. | `TherimossActions.java:33–36` |
| Detach → `climb_stop` | 1.3333; baby 1.5 | .2/.2/1.2 | MT | Tick 10 clears climbing. Controller still owns travel and yaw during the action. | `TherimossActions.java:37–41,75–77`, `ClimbController.java:44–76` |
| Mantle → `climb_finish` | 3 | .2/.2/2.8 | MT | Start records origin and zeroes velocity. Tick 10 clears climbing. Ticks 0–40 move along an eased arc; the arc adds `.11 × height × sin(π × progress)`. At tick 55 onward it settles at the target and resets climb/air bookkeeping. | `TherimossActions.java:42–51`, `ClimbController.java:176–221` |
| Eat → `eat` | 4.25 | .2/.6/3.9 | M | Tick 10 destroys target block and plays eat sound. | `TherimossActions.java:52–57` |
| Leap → `jump` | .75; baby .9583 | .2/.4/.7 | M until last .4 s | Tick 1 tilts if climbing. Tick 10 step sound, leap impulse and wall-pitch reset. | `TherimossActions.java:58,152–160`, `TherimossEntity.java:363–368` |
| Touch down → `land` | 1.25; baby 1.5 | .2/.4/1.1 | M until last .2 s | Fall handler plays land sound and starts action after a qualifying fall with at least 8 air ticks. | `TherimossActions.java:59`, `TherimossEntity.java:246–277,367–368` |
| Claws → `attack1` | 2 | .2/.8/1.5 | M until last .5 s | Start melee sound. Ticks 11, 20, 27 attempt hits at damage multiplier .5, knockback .8. | `TherimossActions.java:60–63,96–100`, `TherimossEntity.java:363–365` |
| Beak → `attack2` | 3.5 | .2/.8/3 | M | Start beak sound. Tick 35 forward hit, radius adult 5, baby 3. | `TherimossActions.java:64–67,103–108` |
| Throw → `attack3` | 2.75 | .2/.8/2.2 | M until last .5 s | Start throw sound. Tick 12 creates and holds a projectile server-side and triggers the block effect ahead. Tick 34 launches toward target or view at speed 1.75, spread 2, and clears the held reference. Client displays it at `rightItem`, Z offset −.5. | `TherimossActions.java:68–71,111–148`, `TherimossEntity.java:363–364`, `TherimossClient.java:108–119` |
| Death → `death` | 2.5 / 2.38 | .2/0/end H | MT | Held action stops its clock short of the asset endpoint. Entity supplies death sound. | `TherimossActions.java:72`, `TherimossEntity.java:298–306,647` |

### Coralosaur

Buried or sitting blocks both controls. Drag-down blocks ordinary movement but deliberately sets vertical velocity. The ground check at the end of drag decides whether the victim sequence continues. (`CoralosaurEntity.java:386–397,475–509,949–966`)

| Action → clip | Clip / clock | In/out/exit | Lock | Gameplay cue | Source |
|---|---:|---|---|---|---|
| Grab → `grab` | 2.25 | .3/1/2 | — | Tick 13 checks head-to-target squared distance `<12.25`, target eligibility and successful damage. Mounts and records the victim. Finish starts drag only if that victim is still aboard. | `CoralosaurEntity.java:457–485` |
| Drag → `drag_down` | 1.5 | .2/.6/1 | M | Every tick sets velocity `(0,−.5,0)`. Finish repeats the descent. Suitable block below victim → start bury; otherwise dismount, clear target and victim. | `CoralosaurEntity.java:486–509` |
| Bury victim → `bury` | 4.7917 / 4.79 | .2/.6/4.5 | — | Tick 15 dismounts the recorded victim, moves it down 1 block, clears references and replaces eligible blocks in the surrounding box server-side. | `CoralosaurEntity.java:510–533` |
| Bite → `bite` | 3 | .2/.4/2.7 | — | Start bite sound. Tick 20 server wall check and forward hit. | `CoralosaurEntity.java:534–542` |
| Special → `special` | 3.5 | .2/.8/3.2 | MT | Tick 25 makes nearby marine mobs aggressive within 16 and attempts guardian-minion spawns near the animal. The random loop bound is evaluated in the loop condition. | `CoralosaurEntity.java:543–558` |
| Death → `death` | 3 | .1/0/end H | MT | Hold. Entity supplies death sound. | `CoralosaurEntity.java:559,1076` |
| Wake → `wake` | 15; baby 9.5 | 0/.8/14.7 | MT | Start clears buried and plays wake. Ticks 30 and 80 place break structures for phases 1 and 2. Baby reaches its held asset endpoint earlier. | `CoralosaurEntity.java:560–571,580–585` |
| Camouflage → requested `down` | absent / 2.5833 | .1/0/end | MT | Start bury sound. Finish removes the entity. The differently named `camo` asset lasts 3 s. | `CoralosaurEntity.java:572–576`, `CoralosaurClient.java:137–143`, `coralosaur.astemirmodel → animations[camo].length` |

### Obsidiceratops

Sitting blocks both controls. The ordinary horn hit leaves both available. The drink AI turns toward lava for 15 goal ticks, chooses a drink action, then advances the lava state at drinking timer 70 for either clip. (`ObsidiceratopsEntity.java:392–409,446–448`, `ObsidiceratopsGoalDrinkLava.java:105–121`)

| Action → clip | Clip / clock | In/out/exit | Lock | Gameplay cue | Source |
|---|---:|---|---|---|---|
| Death → `death` | 1.5 | .1/.1/end H | MT | Hold. Entity supplies death sound. | `ObsidiceratopsEntity.java:241,536` |
| Eat → `eat` | 8 | .1/.5/end | MT | No indexed action callback. Jaw effects are in D. | `ObsidiceratopsEntity.java:242`, `ObsidiceratopsEffects.java:34–37` |
| Horn → `attack1`, `attack1_move` | 2.625 each | .1/.4/2.3 | — | Start attack sound. Tick 10 hit, damage multiplier 1.75, knockback .2. | `ObsidiceratopsEntity.java:243–250`, `ObsidiceratopsClient.java:171–178` |
| Tail → `attack2` | 3.2917; absent in baby | .2/.5/3.1 | MT | Start attack sound. Tick 20 hit, damage multiplier 1.5, knockback .8. Baby AI can select the action. | `ObsidiceratopsEntity.java:251–258`, `ObsidiceratopsAI.java:30–33,43`, `obsidiceratops_baby.astemirmodel → animations[].name` |
| Short drink → `drink1` | 4 | .2/.6/3.5 | MT | Start drink sound. AI drinking timer 70 advances lava state. | `ObsidiceratopsEntity.java:259–261,446–448`, `ObsidiceratopsGoalDrinkLava.java:108–120` |
| Long drink → `drink2` | 8 | .2/1.5/7.5 | MT | Same sound and AI timer as short drink. The remaining visual recovery is longer. | `ObsidiceratopsEntity.java:262–264`, `ObsidiceratopsGoalDrinkLava.java:108–120` |
| Warn → `agro` | 4 | .2/.6/3.6 | M | Start aggression sound. Charge AI uses warn before the charge. | `ObsidiceratopsEntity.java:265–267`, `ObsidiceratopsAI.java:31–41` |

### Chorusoatl

Sitting blocks both controls. The base movement predicate includes flying attack, but actual airborne travel branches directly to `travelFlying`, which processes rider input. A flying attack therefore has a declared `M` gate without a general airborne freeze. (`ChorusoatlEntity.java:347–359,372–389,520–534`)

| Action → clip | Clip / clock | In/out/exit | Lock | Gameplay cue | Source |
|---|---:|---|---|---|---|
| Shake → `shake` | 2.8 | .2/.6/2 | — | No indexed callback. Can be selected by the idle goal. | `ChorusoatlEntity.java:110`, `ChorusoatlAI.java:113–115` |
| Scream → `scream` | 5.56 | .2/.6/5 | — | Start scream sound. Ticks 23–90 apply forward push each tick. Adult radius/push 15/.15, baby 6/.05. Tick 27 recruits nearby untamed, targetless Chorusoatl to its target. | `ChorusoatlEntity.java:111–132,567–580` |
| Bite → `attack1` | 1.52 | .2/.6/1.1 | — | Tick 5 bite sound. Tick 14 hit. | `ChorusoatlEntity.java:133–141` |
| Hit → `attack2` | 2.8 | .2/.6/2 | — | Tick 22 hit. This is the clip that receives the client `BITE_EFFECTS` track. | `ChorusoatlEntity.java:142–146`, `ChorusoatlClient.java:129–131` |
| Spit → `attack3` | 1.68 | .2/.6/1.1 | — | Tick 5 spit sound. Tick 16 server release. Rider aims at speed 2.5; unridden target/view aim uses 2. | `ChorusoatlEntity.java:147–179` |
| Flying bite → `fly_attack` | 1.56 | .4/.6/1.1 | M predicate | Tick 5 bite sound. Tick 16 hit. Air travel exception above applies. | `ChorusoatlEntity.java:180–188,347–359,529–534` |
| Takeoff → `up` | .88 | .2/.2/.85 | T | Start clears flight phase. Tick 10 sets glide timer 120 and starts flying. Flight entry can add a takeoff boost. | `ChorusoatlEntity.java:189–197,347–369` |
| Land → `land` | .68 | .4/.5/.58 | MT | Start stops navigation, clears flight phase and clears flying. | `ChorusoatlEntity.java:198–202` |
| Ground death → `death_ground` | 2 / 1.7 | .1/.1/end H | MT | Grounded death starts this action. Clock holds before the asset endpoint. | `ChorusoatlEntity.java:203,435–442,658–660` |
| Air impact → `death_air_ground_impact` | 1.5833 | .1/.1/end H | MT | Air death first sets falling-dead. Ground contact zeroes velocity and starts impact; start clears falling-dead. | `ChorusoatlEntity.java:204,435–455` |

### Sculkraptor

All five actions suppress horizontal travel in `method_6091`. The separate `canRotate` gate locks turning only for death or sitting. Ranged and standing bite explicitly stare at the remembered target. (`SculkraptorEntity.java:160–177,379–385,398–407`)

| Action → clip | Clip / clock | In/out/exit | Lock | Gameplay cue | Source |
|---|---:|---|---|---|---|
| Sonic boom → `scream` | 2.25 | .1/.4/2.1 | M | Start explosion sound. AI requires a target, no active action and ready nearby raptors. AI starts a delay of `ceil(17.6)` = 18 ticks. After expiry, a valid target receives beam particles, damage, 60 ticks of Dazed on successful damage, and knockback. This is a memory timer, not an indexed clip callback. | `SculkraptorEntity.java:157–159`, `SculkraptorSonicBoom.java:25–31,51–71,78–112` |
| Spit → `ranged` | 2.1667 / 2.17 | .1/.4/2 | M | Start ranged sound. Tick 30 launches spit at speed 1.5. A target within 1 block gets an immediate hit check. | `SculkraptorEntity.java:160–168,512–539` |
| Standing bite → `bite` | 1.25 | .1/.4/1.1 | M | Start attack sound. Tick 15 hit. | `SculkraptorEntity.java:169–177` |
| Death → `death` | 1.875 / 1.88 | .1/0/end H | MT | Hold. Entity supplies death sound. | `SculkraptorEntity.java:178,443` |
| Sniff → `sniff` | 4.75 | .2/.6/4.6 | M | AI start plays sniff sound. On behaviour stop it clears sniff memory and can update anger and disturbance location. | `SculkraptorEntity.java:179`, `SculkraptorSniffing.java:49–73` |

### Sculksaur

Emerging blocks movement and turning. Spawn, death, tail and standing bite also block both. The running bite preserves travel. Sense can restart on a vibration while a different action continues below it. (`SculksaurEntity.java:304–306,645–662,901–908`, `SculksaurClient.java:83–88`)

| Action → clip | Clip / clock | In/out/exit | Lock | Gameplay cue | Source |
|---|---:|---|---|---|---|
| Sonic boom → `explosion` | 7.76 | .4/.8/7 | M | Start clears hit IDs and plays explosion sound. Before 100, stare at target. Tick 100 drops toxin. Ticks 100–115 expand the hit radius by `lerp((tick−99)/16,3,22)`. Each eligible target is recorded once. Successful damage adds the effect and resistance-scaled knockback. | `SculksaurEntity.java:224–264` |
| Running bite → `run2` | 1.2 / .5 | .2/.6/end | — | Start bite sound. Track target. Tick 8 hit. The .5 s action length differs materially from the 1.2 s art. | `SculksaurEntity.java:265–272` |
| Tail → `tail_attack` | 2.28 / 2 | .4/.4/1.9 | MT | Start tail sound. Track target. Tick 18 forward area hit. | `SculksaurEntity.java:273–281` |
| Standing bite → `attack` | 1.375 | .4/.4/1.2 | MT | Start attack sound. Track target. Tick 8 hit. | `SculksaurEntity.java:282–290` |
| Roar → `roar` | 5.72 | .2/.8/5 | M | Start roar sound. Stare at roar target each tick. AI start adds anger; stop promotes the target and sets enraged. | `SculksaurEntity.java:291–294`, `SculksaurRoar.java:23–43` |
| Death → `death` | 6.6 | .4/0/end H | MT | Hold. Entity supplies death sound. | `SculksaurEntity.java:295,741` |
| Emerge → `spawn` | 11.04 | 0/.8/10.5 | MT | Start spawn sound. Tick 1 clears the flag set by `method_5648(true)` at the special spawn path. | `SculksaurEntity.java:296–303,713–719` |
| Sense → `tendrils` | .64 | .2/.4/end | — | Start tendril clicks. Vibration handler requests a fresh play. | `SculksaurEntity.java:304–306,901–908` |
| Listen → `listen` | 6.72 | .4/.8/6.2 | M | Start sniff sound. Clicks at 30, 40, 50, 60, 70, 80, 90 and 100. AI stop can update anger and disturbance location. | `SculksaurEntity.java:307–314`, `SculksaurListening.java:43–56` |

### Archie

| Action → clip | Clip / clock | In/out/exit | Lock | Gameplay cue | Source |
|---|---:|---|---|---|---|
| Attack → `attack` | 2 | .2/.3/1.9 | M | Tick 17 hit. Horizontal travel input is zero for the active action. | `ArchieEntity.java:261–266,275–280` |
| Damage reaction → `hurt` | .75 | .2/.3/.7 | — | Damage handler requests hurt. No indexed action callback. Attack takes visual priority while both are active. | `ArchieEntity.java:267–268,425–435`, `ArchieClient.java:68–78` |

## D. Measured clip inventory and event markers

I read the binary containers with `python -I`. The reader checks the 15-byte header, skips each length-prefixed texture name and payload, and parses the length-prefixed JSON. The count is the number of named bones with at least one nonempty key array in the clip. A single time-zero expression counts. This measures animation tracks only. (`AstemirModelLoader.java:91–119`, `Animation.java:17–35,49–66`, `work/anim/read.py:4–12`, `work/anim/inventory.py:5–17`)

**How to cite and read an inventory row.** Each species heading names its source files under `archies_jar/assets/ec_ad/models/entity/`. Each row refers to `animations[name = row name].{length,loop,bones,effects}` in those files. `L` means loop, `H` hold, `O` once, `—` absent. A slash gives adult/baby values; a single duration or mode applies to both present versions. The two sculk species use the full prefixes given in A. An empty event cell means neither an embedded marker nor a Java track was found for that clip in its client graph. Java times below are seconds on the **clip evaluator**, including distance-driven clips. (`Animation.java:17–35`, `ClipNode.java:34–46,63–71`, `AnimationEventTrack.java:75–111`)

### Lushsaur — `lushsaur.astemirmodel`, `lushsaur_baby.astemirmodel`

| Clip | Seconds | Mode | Bones adult/baby | Runtime events in seconds |
|---|---:|---|---:|---|
| `idle` | 4 | L | 10/9 | |
| `death` | 3 | H | 25/19 | 1 grounded adult impact shake. `LushsaurEffects.java:49–55` |
| `walk` | 2 | L | 15/12 | 0, .5, 1, 1.5 grounded step sound, adult shake. `LushsaurEffects.java:71–75,95–104` |
| `run` | .6667 | L | 19/16 | 0, .2, .3 steps; 0 conditional ground/moss trail. `LushsaurEffects.java:76–104` |
| `run_attack` | .6667 | L | 19/15 | Same run track. `LushsaurClient.java:172–177`, `LushsaurEffects.java:76–104` |
| `attack1` | .75 | O | 14/11 | |
| `attack2` | .7917 | O | 15/12 | |
| `attack3` | 1.25 | H/O | 17/14 | .88 grounded slam shake, stronger adult shake and block particles. `LushsaurEffects.java:37–48` |
| `attack4` | 1.9583 | O | 21/16 | 1 grounded step sound and adult shake. `LushsaurEffects.java:56–65` |
| `bury` | 2.5833 | H | 20/19 | .95 ground particles. `LushsaurEffects.java:32–33` |
| `hide` | 0 | L | 16/15 | |
| `emerge` | 2.4583 | H | 22/19 | .33 ground particles; 1.45 particles at `ground2`. `LushsaurEffects.java:29–31` |
| `roar` | 2.5 | O | 15/11 | .58 jaw and .625 head particles. `LushsaurEffects.java:66–68` |
| `eat` | 4.75 | H | 16/12 | .28 jaw particles. `LushsaurEffects.java:69–70` |
| `up` | 3.5 | H | 17/13 | |
| `down` | 3.5 | H | 17/12 | |
| `rest` | 4 | L | 15/13 | Embedded at 0: particle `lushsaur_rest` on adult `head` or baby `baby_head`, sound `rest`. Java replaces both with rest particle on `head` and registered rest sound at 0. `animations[rest].effects`, `LushsaurClient.java:123`, `LushsaurEffects.java:34–36` |

### Therimoss — `therimoss.astemirmodel`, `therimoss_baby.astemirmodel`

| Clip | Seconds adult/baby | Mode | Bones adult/baby | Runtime Java events in seconds |
|---|---:|---|---:|---|
| `idle` | 4 | L | 24/21 | 0 flies at head. `TherimossEffects.java:25–26` |
| `walk` | 1/1.0833 | L | 26/21 | 0, .6 grounded steps. `TherimossEffects.java:27,57–68` |
| `run` | .75 | L | 27/22 | 0, .5 grounded steps. `TherimossEffects.java:28,57–68` |
| `down` | 2.5 | H | 27/24 | |
| `up` | 3.5 | H | 27/24 | |
| `resting` | 2 | L | 27/24 | |
| `climb_idle` | 4 | L | 29/26 | |
| `climb_up` | .75 | L | 29/26 | 0 climb-up sound. `TherimossEffects.java:36–37` |
| `climb_down` | .75 | L | 29/26 | 0 also uses climb-up sound. `TherimossEffects.java:38–39` |
| `climb_start` | 1.1667 | H | 29/26 | |
| `climb_stop` | 1.3333/1.5 | H | 29/26 | |
| `climb_finish` | 3 | H | 29/26 | |
| `eat` | 4.25 | H | 29/24 | 1.8333, 2.4167 jaw particles. `TherimossEffects.java:40–42` |
| `jump` | .75/.9583 | H | 30/25 | |
| `fall_idle` | 1 | L | 31/26 | Baby embedded sound below. `therimoss_baby.astemirmodel → animations[fall_idle].effects` |
| `land` | 1.25/1.5 | H | 31/26 | 0 impact particle at `land`. `TherimossEffects.java:43–44` |
| `attack1` | 2 | H | 28/22 | .5, .875, 1.1667 alternating claw particles. `TherimossEffects.java:45–48` |
| `attack2` | 3.5 | H | 27/22 | 1.7917 beak particle, ground particle and shake. `TherimossEffects.java:49–55` |
| `attack3` | 2.75 | H | 28/23 | |
| `death` | 2.5 | H | 28/24 | 1.85 grounded adult impact shake. `TherimossEffects.java:29–35` |

**Embedded baby markers.** The Java track replaces the entire embedded track wherever the client calls `.events(...)`. `fall_idle` retains its embedded track. A sound marker attempts a registry lookup and plays if the sound resolves. (`ClipNode.java:34–46`, `TherimossClient.java:163–171,191–195`, `AnimationEvent.java:445–464`)

| Baby clip | Embedded markers in seconds | JSON source |
|---|---|---|
| `eat` | 0 sound `eat`; 1.75 particle `therimoss_eat` at `jaw` | `therimoss_baby.astemirmodel → animations[eat].effects` |
| `fall_idle` | 0 sound `fall` | `therimoss_baby.astemirmodel → animations[fall_idle].effects` |
| `land` | .4167 particle `therimoss_beak_attack` at `land`; .4583 sound `land` | `therimoss_baby.astemirmodel → animations[land].effects` |
| `attack1` | 0 sound `melee`; .5 `therimoss_attack_2b` at `claw_attack`; .875 `therimoss_attack_1b` at `claw_attack2`; 1.1667 `therimoss_attack_2b` at `claw_attack` | `therimoss_baby.astemirmodel → animations[attack1].effects` |
| `attack2` | 0 sound `beak`; 1.8333 `therimoss_beak_attack_b` at `beak_attack` | `therimoss_baby.astemirmodel → animations[attack2].effects` |
| `death` | 0 sound `death` | `therimoss_baby.astemirmodel → animations[death].effects` |

### Coralosaur — `coralosaur.astemirmodel`, `coralosaur_baby.astemirmodel`

| Clip | Seconds adult/baby | Mode | Bones adult/baby | Runtime Java events in seconds |
|---|---:|---|---:|---|
| `look_at_target` | 0 | L | 2/1 | Outside graph. `CoralosaurClient.java:123–183` |
| `breathable_bubbles` | 1 | L | 0/0 | Outside graph. `CoralosaurClient.java:123–183` |
| `body_yaw` | 0/— | L | 4/— | Outside graph. `CoralosaurClient.java:123–183` |
| `open_eyes` | 0 | L | 1/0 | Outside graph. `CoralosaurClient.java:123–183` |
| `idle` | 3 | L | 28/11 | |
| `sleep` | 3 | L | 18/10 | 0 particles at three head and two age-specific body locators. `CoralosaurEffects.java:38–43` |
| `wake` | 15/9.5 | H | 25/13 | 0 body particles; .0833 body and tail particles. `CoralosaurEffects.java:44–54` |
| `swim` | 3/2 | L | 41/11 | 0 body and leg particles; .0417 conditional surface splash; .0833 leg water particles. `CoralosaurEffects.java:55–66,75–89` |
| `bite` | 3 | H | 29/12 | |
| `grab` | 2.25 | H | 30/13 | |
| `drag_down` | 1.5 | L | 30/11 | |
| `bury` | 4.7917 | H | 29/10 | |
| `special` | 3.5 | H | 31/14 | .5417 jaw and .625 left-leg particles. `CoralosaurEffects.java:67–69` |
| `camo` | 3 | H | 25/12 | Outside graph. A 1.4167 body particle is bound to missing `down`. `CoralosaurClient.java:140`, `CoralosaurEffects.java:70–71`, `ClipNode.java:50–70` |
| `death` | 3 | H | 29/11 | 0 particle at `body_adult`. `CoralosaurEffects.java:72–73` |
| `remove_corals` | 0/— | L | 3/— | Outside graph. `CoralosaurClient.java:123–183` |

### Obsidiceratops — `obsidiceratops.astemirmodel`, `obsidiceratops_baby.astemirmodel`

| Clip | Seconds adult/baby | Mode | Bones adult/baby | Runtime Java events in seconds |
|---|---:|---|---:|---|
| `idle` | 4 | L | 16/10 | |
| `death` | 1.5 | H | 27/16 | 1 grounded adult shake. `ObsidiceratopsEffects.java:57–63` |
| `walk` | 2.125 | L | 24/12 | .125, .5417, 1.125, 2.125 steps and leg particles, subject to ground/block check. `ObsidiceratopsEffects.java:50–56,100–112` |
| `run` | .8333/.6667 | L | 23/11 | .0417 particles on all four legs plus step and ground particles; .125 nose steam; .1667, .2917, .5833 steps. `ObsidiceratopsEffects.java:64–85` |
| `charge` | .8333/.6667 | L | 24/11 | 0, .2, .3 steps; .125 nose steam. `ObsidiceratopsEffects.java:86–94` |
| `eat` | 8 | L | 16/10 | .9167, 1.375 food and drink particles at jaw; 2.125 two food particles. `ObsidiceratopsEffects.java:34–37` |
| `agro` | 4 | H | 20/12 | .5833 jaw; 2.0417 and 2.5417 leg particles and nose steam. `ObsidiceratopsEffects.java:38–45` |
| `attack1` | 2.625 | H | 20/12 | .875 nose steam. `ObsidiceratopsEffects.java:27,92–94` |
| `attack1_move` | 2.625 | H | 10/8 | Same .875 track on a separate clip node. `ObsidiceratopsClient.java:171–178`, `ObsidiceratopsEffects.java:27` |
| `attack2` | 3.2917/— | H | 23/— | 0 nose steam; .5 and 1 steps; .625 and 1.1667 ground strikes. `ObsidiceratopsEffects.java:28–33,92–97` |
| `drink1` | 4 | H | 16/10 | 2.6667 jaw drink particle. `ObsidiceratopsEffects.java:46–47` |
| `drink2` | 8 | H | 16/10 | 6.5417 jaw drink particle. `ObsidiceratopsEffects.java:48–49` |

### Chorusoatl — `chorusoatl.astemirmodel`, `chorusoatl_baby.astemirmodel`

| Clip | Seconds | Mode | Bones adult/baby | Runtime Java events in seconds |
|---|---:|---|---:|---|
| `idle` | 1.92 | L | 8/8 | |
| `blink` | 2.48 | L | 2/2 | |
| `knock` | .96 | O | —/2 | Baby only, outside graph. `ChorusoatlClient.java:104–167` |
| `shake` | 2.8 | O | 7/7 | |
| `walk` | 1.92 | L | 15/15 | 0 adult claw stomp and light step; .36 heavy step; .88 light step; 1.04 opposite claw stomp; 1.36 heavy step. `ChorusoatlEffects.java:46–56` |
| `scream` | 5.56 | H | 18/18 | Adult: 0 head particle; .9 camera shake; 1.16 head particle group. `ChorusoatlEffects.java:37–45` |
| `attack1` | 1.52 | H | 13/13 | |
| `attack2` | 2.8 | H | 8/8 | 1.2 bite particle. `ChorusoatlEffects.java:33–34` |
| `attack3` | 1.68 | H | 18/18 | |
| `up` | .88 | H | 22/20 | .52 grounded foot and ground particles. `ChorusoatlEffects.java:26–32` |
| `fly1` | 2.96 | L | 18/16 | 0 glide plus flap-up sounds; .5 flap-down. `ChorusoatlEffects.java:60–62` |
| `fly2` | 5.76 | L | 19/17 | 0 and 2.56 glide sound. `ChorusoatlEffects.java:57–59` |
| `fly_idle` | 1.32 | L | 19/17 | 0 flap-up, .5 flap-down. `ChorusoatlEffects.java:63–65` |
| `land` | .68 | H | 22/19 | .2 adult landing particle. `ChorusoatlEffects.java:35–36` |
| `fly_attack` | 1.56 | H | 23/23 | |
| `death_ground` | 2 | H | 26/27 | |
| `death_air_initial` | 3.5 | H | 33/29 | Outside graph. Falling death starts with `death_air_fall_idle`. `ChorusoatlClient.java:104–109`, `ChorusoatlEntity.java:435–453` |
| `death_air_fall_idle` | 2 | L | 28/25 | |
| `death_air_ground_impact` | 1.5833 | H | 31/28 | |

### Sculkraptor — `sculkraptor.astemirmodel`, `sculkraptor_baby.astemirmodel`

JSON names use `animation.ec_ad.sculkraptor.` followed by the row name. Both walking and running call the same step callback. It actually plays sound only when **run weight > .5**, including on the walk track. (`SculkraptorClient.java:39–47,114–122`, `SculkraptorEffects.java:21–25,36–44`)

| Clip | Seconds | Mode | Bones adult/baby | Runtime Java events in seconds |
|---|---:|---|---:|---|
| `idle` | 8 | L | 19/15 | |
| `walk` | .8333 | L | 25/21 | .13, .54 conditional step sound. `SculkraptorEffects.java:21,36–44` |
| `run` | .5833 | L | 25/23 | .08, .33 conditional step sound. `SculkraptorEffects.java:22,36–44` |
| `sniff` | 4.75 | H | 23/19 | |
| `bite` | 1.25 | H | 23/19 | |
| `ranged` | 2.1667 | H | 24/20 | 1.5 head particle. `SculkraptorEffects.java:24–25` |
| `scream` | 2.25 | H | 24/20 | |
| `death` | 1.875 | H | 24/20 | |

### Sculksaur — `sculksaur.astemirmodel`

JSON names use `animation.ec_ad.sculksaur.` followed by the row name. The effects can be dense well before damage. The explosion’s final visual burst is at **4.68 s**; the first gameplay wave index is **100**, equivalent to **5 s** on the action clock. (`SculksaurClient.java:49–60,91–105`, `SculksaurEffects.java:64–70,151–169`, `SculksaurEntity.java:229–252`, `ActionState.java:377–380`)

| Clip | Seconds | Mode | Bones | Runtime Java events in seconds |
|---|---:|---|---:|---|
| `idle` | 1.92 | L | 12 | |
| `walk` | 1.92 | L | 20 | 0 right foot, 1 left foot. Grounded callbacks play steps, shake and spawn particles. `SculksaurEffects.java:45–47,122–135` |
| `run1` | .8 | L | 20 | Outside graph. `SculksaurClient.java:122–150` |
| `run2` | 1.2 | H | 15 | |
| `run3` | .8 | L | 20 | 0 left foot, .44 right foot. Grounded steps add block particles. `SculksaurEffects.java:48–50,122–135` |
| `listen` | 6.72 | H | 20 | .84 and 3.92 first head tendril; 1.84 and 3.52 second; 1.32, 3, 4.56 both vibrate. `SculksaurEffects.java:101–108,182–187` |
| `roar` | 5.72 | H | 22 | .64 foot particles; .72 jaw particles and shake; .92, 2.76, 4.32 tendril vibrations. `SculksaurEffects.java:95–100,182–201` |
| `attack` | 1.375 | H | 19 | |
| `tail_attack` | 2.28 | H | 17 | .33 tail splash. `SculksaurEffects.java:51–52` |
| `death` | 6.6 | H | 22 | 1.92 ground particles; 2 grounded impact shake; 2.4 body particles; 2.76 two ground emitters; 4.32 ground particles. `SculksaurEffects.java:80–94` |
| `spawn` | 11.04 | H | 21 | .1 shake; .36, 1.48, 1.8, 4.44 ground particles; 5.04 multiple ground particles; 7.76 ground-locator particle; 10.36 left-foot ground particle. `SculksaurEffects.java:71–79,111–120` |
| `explosion` | 7.76 | H | 23 | 1.12, 1.56, 1.96, 2.32, 2.64 alternating foot particles and shake; 2.92 abdomen; 3.32, 3.68 warts; 4.16 tendrils; 4.52 jaw; 4.6 left feet; 4.64 ground burst; 4.68 light and shockwave or fallback jaw particles, plus shake; 5.12 tendrils. `SculksaurEffects.java:53–70,139–187` |
| `warts` | 1.92 | L | 14 | Outside graph. Wart visibility uses modifiers. `SculksaurClient.java:72–88` |
| `tendrils` | .64 | L | 5 | 0 sensing particles on both head tendrils. `SculksaurEffects.java:109,204–208` |

### Archie — `archie.astemirmodel`

The Archie graph attaches no Java event track, and these JSON clips have no `effects` entries. No creature clip inventoried above contains an embedded `timeline` script marker. The library does support that key. (`ArchieClient.java:55–93`, `archie.astemirmodel → animations[].effects`, all D model files `→ animations[].effects.timeline`, `AnimationEventTrack.java:127–132`)

| Clip | Seconds | Mode | Bones |
|---|---:|---|---:|
| `look_at_target` | 0 | L | 1 |
| `idle` | 2 | L | 7 |
| `walk` | 1 | L | 9 |
| `run` | .5833 | L | 8 |
| `swim` | 1.2083 | L | 7 |
| `swim_idle` | 4 | L | 6 |
| `hurt` | .75 | O | 9 |
| `attack` | 2 | H | 8 |
| `sneak_idle` | 8 | L | 8 |
| `sneak_walk` | 1.5 | L | 7 |
| `swim_idle_transition` | 1.2083 | L | 7 |

`look_at_target` and `swim_idle_transition` are outside Archie’s graph. Head look comes from a modifier, and swimming changes through the state machines in A. (`ArchieClient.java:55–58,82–93`)

## E. How the library evaluates the graph

| Component | Rules in evaluation order |
|---|---|
| **Clip** | ① Resolve the animation by exact name. Missing animation skips tick and pose application. (`ClipNode.java:34–46,50–52,77–80`)<br>② Ordinary linear time advances `.05 × speed` per tick and interpolates for rendering. (`LinearEvaluator.java:19–37`)<br>③ Action time reads interpolated progress divided by 20. A distance evaluator can supply the sample time directly. (`ActionEvaluator.java:17–21`, `ActionState.java:377–380`, `EntityLocomotion.java:199–205,223–230`)<br>④ A positive-length loop wraps with floor division. Both once and hold clamp to `[0,length]`. Zero-length clips receive raw time. (`ClipNode.java:113–125`)<br>⑤ Set animation time, length, lifetime and normalized progress queries, then apply the tracks. By default an active clip resets when its weight falls to `.0001` or below. (`ClipNode.java:50–71,77–102,148–159`) |
| **Blend** | ① Compile the two children, weight, easing and mask. Defaults are linear and all bones. (`BlendNode.java:17–32,114–120`)<br>② Tick child B at `parent × ownWeight`. (`BlendNode.java:37–45`)<br>③ Let `alpha = ownWeight × B.weight`. With the all-bones mask, tick A at `parent × (1−alpha)`. A masked blend keeps A ticking at parent weight. (`BlendNode.java:39–47,91–97`)<br>④ Render A first. Above `.0001` alpha, render B into a temporary buffer. (`BlendNode.java:50–65`)<br>⑤ Interpolate every selected bone modified by **either** child. The reported node weight is the larger of A’s weight and alpha. (`BlendNode.java:75–85`) |
| **State machine** | ① Compile states in insertion order. Start at index −1. (`StateMachineNode.java:14–23`)<br>② Each tick, scan from the beginning and take the first true predicate. (`StateMachineNode.java:25–29,55–64`)<br>③ A different winning index requests a transition. With no true predicate, no switch is requested. (`StateMachineNode.java:55–71`)<br>④ Use the old state’s explicit exit duration if nonnegative, otherwise the new state’s entry duration. The new state owns the easing. (`State.java:12–20,63–66`, `StateMachineNode.java:65–70`)<br>⑤ First selection and selection at parent weight ≤.0001 switch immediately. Reset clears the index and resets the states. (`StateMachineNode.java:25–35,45–52,65–69`) |
| **Transition and interrupted snapshot** | ① Nonpositive time or no usable old state makes a hard switch. Reset the arriving node. (`TransitionNode.java:35–40,67–99`)<br>② In an ordinary crossfade the old node remains live. Advance progress by .05 s per tick, capped at duration; tick old and new with complementary eased weights. (`TransitionNode.java:58–75,122–135`)<br>③ Rendering captures the composed pose. A capture is fresh for at most 1 tick. Negligible contributing weight invalidates freshness. (`TransitionNode.java:103–110,161–167,200–210`)<br>④ On an interrupted fade with a fresh capture and previous weight >.0001, copy that visible pose and its weight, reset old live nodes, then fade from the snapshot. `alwaysSnapshot` defaults false. (`TransitionNode.java:35–69,230–235`)<br>⑤ Render alpha is `p × currentWeight / ((1−p) × fromWeight + p × currentWeight)` when the denominator exceeds .0001. At ≥.9999 use the new pose directly. (`TransitionNode.java:139–159,213–224`) |
| **Layer** | ① Resolve all bones or the explicit target IDs. Default operation is override. (`LayerNode.java:18–35,119–125`)<br>② Tick the base at full parent weight, even when the overlay is fully visible. (`LayerNode.java:38–43`)<br>③ Tick the overlay at parent weight times its own eased weight if there are targets. (`LayerNode.java:38–43,91–100`)<br>④ Render the base, then the overlay when `ownWeight × overlay.weight > .0001`. (`LayerNode.java:46–60,95–100`)<br>⑤ On selected bones modified by the overlay, override interpolates, add adds, and sub subtracts. Untouched overlay bones preserve the base. (`LayerNode.java:76–88`) |
| **Weights and separate in/out speeds** | ① A condition gives 0 or 1. A supplied float can be sampled at partial tick. (`Weight.java:30–50`)<br>② Combine sums then clamps to `[0,1]`. Multiply takes a product. Invert gives `1−w`. (`Weight.java:53–77,128–158`)<br>③ `smoothed(in,out)` initializes at the current base weight and picks `in` when target ≥ current, otherwise `out`. (`Weight.java:105–123`)<br>④ Each tick advances `value += (target−value) × step`; at error ≤.00001 it snaps. Render interpolates old and new values. These are chase fractions, not durations. (`ChasingFloat.java:18–36`)<br>⑤ `smoothOut(out)` uses entry step 1. Action fades instead use tick durations; animator defaults shape entry and `1−easeOut(1−raw)` shapes exit. (`Weight.java:101–106`, `ActionState.java:147–171,294–303,392–403`) |
| **Event dispatch** | ① A Java `.events(track)` replaces the embedded track. Registration sorts by event time. (`ClipNode.java:34–46,161–164`, `AnimationEventTrack.java:52–69`)<br>② A contributing clip ticks its evaluator, then scans from previous raw time to current raw time. A fresh start includes the starting instant. (`ClipNode.java:50–71,106–111`)<br>③ Forward travel uses `(previous,current]`. Reverse uses `[current,previous)` and visits events in reverse order. Nonfinite times are ignored. (`AnimationEventTrack.java:75–107`)<br>④ A loop checks `eventTime + k × length` for `k ≥ 0`, capped at **4 fires per event per tick**. Unchanged time fires nothing except on an included start. (`AnimationEventTrack.java:19,75–96`)<br>⑤ Events enter a queue. Late update evaluates each event’s instance predicate, executes it, then clears the queue. Sound resolves a registry entry, particle resolves a locator and emitter, timeline invokes a registered script. (`AnimatorModule.java:47–56,73–87`, `AnimationEvent.java:361–365,390–403,434–436,445–464`) |

## F. Timing patterns

### Anticipation and recovery

For a single hit or release, the first percentage is `callback index / (20 × adult clip seconds)`. The second is the authored time after it. For a burst or multi-hit attack, recovery starts after the **last** indexed effect. The middle of such a clip is its active window. Values are calculated from the cited asset lengths and rounded to one decimal percentage point. They measure authored timing, not time to contact with a moving target. (`ActionState.java:44–52,122–135,377–380`, `TherimossActions.java:96–108,128–147`, `SculksaurEntity.java:236–252`)

| Creature | Clip or action | First cue / final cue, ticks | Before first / after final | Sources for numerator and denominator |
|---|---|---|---|---|
| Lushsaur | Headbutt; bite; tail stomp; tail swing | 10; 8; 18; 20 | 66.7/33.3%; 50.5/49.5%; 72.0/28.0%; 51.1/48.9% | `LushsaurEntity.java:149–196`, `lushsaur.astemirmodel → animations[attack1,attack2,attack3,attack4].length` |
| Therimoss | Triple claw; beak; throw release | 11/27 with middle hit 20; 35; 34 | 27.5/32.5%; 50.0/50.0%; 61.8/38.2% | `TherimossActions.java:96–107,128–147`, `therimoss.astemirmodel → animations[attack1,attack2,attack3].length` |
| Coralosaur | Grab; bite; bury-victim placement; summon | 13; 20; 15; 25 | 28.9/71.1%; 33.3/66.7%; 15.7/84.3%; 35.7/64.3% | `CoralosaurEntity.java:457–470,510–528,534–555`, `coralosaur.astemirmodel → animations[grab,bite,bury,special].length` |
| Obsidiceratops | Horn; tail | 10; 20 | 19.0/81.0%; 30.4/69.6% | `ObsidiceratopsEntity.java:243–258`, `obsidiceratops.astemirmodel → animations[attack1,attack1_move,attack2].length` |
| Chorusoatl | Bite; hit; spit release; flying bite; sustained scream push | 14; 22; 16; 16; 23/90 | 46.1/53.9%; 39.3/60.7%; 47.6/52.4%; 51.3/48.7%; 20.7/19.1% | `ChorusoatlEntity.java:111–146,147–186`, `chorusoatl.astemirmodel → animations[attack1,attack2,attack3,fly_attack,scream].length` |
| Sculkraptor | Bite; spit release | 15; 30 | 60.0/40.0%; 69.2/30.8% | `SculkraptorEntity.java:160–176`, `sculkraptor.astemirmodel → animations[animation.ec_ad.sculkraptor.{bite,ranged}].length` |
| Sculkraptor | Sonic boom | AI delay 18, target and memory dependent | Nominal delay 40.0% of the clip. A fixed callback recovery is unavailable. | `SculkraptorSonicBoom.java:28–31,78–93`, `sculkraptor.astemirmodel → animations[animation.ec_ad.sculkraptor.scream].length` |
| Sculksaur | Running bite; standing bite; tail; sonic wave | 8; 8; 18; 100/115 | 33.3/66.7%; 29.1/70.9%; 39.5/60.5%; 64.4/25.9% | `SculksaurEntity.java:236–252,265–290`, `sculksaur.astemirmodel → animations[animation.ec_ad.sculksaur.{run2,attack,tail_attack,explosion}].length` |
| Archie | Attack | 17 | 42.5/57.5% | `ArchieEntity.java:261–266`, `archie.astemirmodel → animations[attack].length` |

The denominator changes the design reading. Sculksaur’s running bite occurs **80% through its configured .5 s action** but **33.3% through its 1.2 s clip**. Therimoss’s claw windows span **40% of the clip** from first hit to last. Both results follow directly from the separate clocks. (`SculksaurEntity.java:265–272`, `sculksaur.astemirmodel → animations[animation.ec_ad.sculksaur.run2].length`, `TherimossActions.java:96–100`, `therimoss.astemirmodel → animations[attack1].length`)

### Blend times and idle variation

| What the player sees | Measured pattern | Evidence |
|---|---|---|
| Land gaits change quickly | Walk/run destination time is .2 s for Lushsaur, Therimoss, Obsidiceratops, Sculkraptor and Sculksaur. Archie uses .3 s. Chorusoatl gives flap/glide a much longer 1 s transition. | `LushsaurClient.java:170–179`, `TherimossClient.java:209–216`, `ObsidiceratopsClient.java:157–169`, `SculkraptorClient.java:114–125`, `SculksaurClient.java:140–150`, `ArchieClient.java:84–93`, `ChorusoatlClient.java:157–167` |
| Actions generally enter faster than they leave | Across all 64 definitions, median configured fade-in .2 s, median fade-out .5 s. Most frequent entry .2 s, 35 actions. Most frequent exit duration .6 s, 15 actions. These include held deaths whose configured exit fade is normally bypassed. | `LushsaurEntity.java:148–242`, `TherimossActions.java:30–93`, `CoralosaurEntity.java:456–577`, `ObsidiceratopsEntity.java:240–268`, `ChorusoatlEntity.java:109–216`, `SculkraptorEntity.java:156–180`, `SculksaurEntity.java:223–325`, `ArchieEntity.java:261–268`, `ActionState.java:129–145` |
| Reactions have different releases | Archie hurt uses .2/.3 s action fades and a .5 s empty-state transition. Sculkraptor’s empty transitions are .2 s. Chorusoatl’s death destinations are .1 s. There is no shared reaction duration in these graphs. | `ArchieEntity.java:267`, `ArchieClient.java:68–72`, `SculkraptorClient.java:76–84,96–100`, `ChorusoatlClient.java:104–109` |
| Idle varies inside a repeating clip | Lushsaur staggers eyebrow keys against breathing. Therimoss puts an eyelid excursion inside idle. Chorusoatl runs a separate blink loop beneath a body loop of different length. Archie changes the entire idle by water/crouch state. | `lushsaur.astemirmodel → animations[idle].bones.{body,Eyebrows}`, `therimoss.astemirmodel → animations[idle].bones.eyelids`, `chorusoatl.astemirmodel → animations[idle,blink].length`, `ChorusoatlClient.java:110–121`, `ArchieClient.java:82–87` |
| Longer idle changes can come from behaviour | Targetless Chorusoatl can shake with chance .25 and cooldown 300 ticks. Takeoff/land has .15 and 400. Eligible Lushsaur bury/emerge has .33 and 800. The goal checks cooldown and eligibility first, records failed rolls, and selects a weighted eligible action on success. | `ChorusoatlAI.java:85,113–115`, `LushsaurAI.java:43–44,83,114–121`, `GoalRandomAction.java:19–26,31–54` |
| Flying varies without selecting a random clip | Client glide is true when flying, `glideTicks ≤ 0` and `age % 240 > 140`. Flap/glide selection and the hover-to-motion blend are separate controls. | `ChorusoatlEntity.java:274–303`, `ChorusoatlClient.java:157–167` |

### Matching feet to ground speed

The gait advances from **measured displacement**. Backward travel can reverse its phase. Turning can make the feet step even when the creature has little translation. (`EntityLocomotion.java:52–77,80–121`)

| Step | Formula |
|---|---|
| Measure | Let `d` be horizontal displacement this tick and `ε = min(.001,minSpeed × .005)`. Above ε, signed target speed is `min(d,maxSpeed)` forwards or its negative when the movement direction differs from body yaw by at least 90°. Chase target speed by responsiveness `r`. (`EntityLocomotion.java:80–95`) |
| Add turning | Chase wrapped yaw change by `r`. Add `max(0,abs(smoothedTurn)−1.5) × turnFactor` unless turns are suppressed. Visual speed `v = abs(smoothedSpeed) + turnContribution`. (`EntityLocomotion.java:63–76,97–111`) |
| Advance phase | `walkPos += sign × min(v,minSpeed)`. `runPos += sign × v × minSpeed/maxSpeed` for these nonzero configurations. A pure turn advances forward. Rendered clip seconds equal interpolated position × the clip multiplier. (`EntityLocomotion.java:106–118,223–230`) |
| Choose visibility | Walk weight chases `min(v/minSpeed,1)` by `r`. Run selection tests `abs(smoothedSpeed) ≥ transitionLimit`. The separate continuous run weight is available to effects and rises across the range from transition limit to max speed. (`EntityLocomotion.java:119–141,183–193,266–268`) |

| Creature | Min / max / run threshold | Responsiveness / turn factor | Clip multipliers | Source |
|---|---|---|---|---|
| Lushsaur | .02/.24/.2 | .3/.012 | Walk 3.5, run and charge 3.5 | `LushsaurEntity.java:247–248`, `LushsaurClient.java:170–179`, `EntityLocomotion.java:282–289` |
| Therimoss | .02/.24/.2 | .3/.012 | Walk 2, run 2.5 | `TherimossEntity.java:204–205`, `TherimossClient.java:209–216`, `EntityLocomotion.java:282–289` |
| Coralosaur | .02/.24/.2 | .3/.012 | Swim uses walk 3.5. No run branch. | `CoralosaurEntity.java:724–725`, `CoralosaurClient.java:177–183`, `EntityLocomotion.java:282–289` |
| Obsidiceratops | .02/.24/.2 | .3/.012 | Walk 3.5, run and charge 4 | `ObsidiceratopsEntity.java:167–168`, `ObsidiceratopsClient.java:157–169`, `EntityLocomotion.java:282–289` |
| Chorusoatl | .02/.24/.2 | .3/.012; suppress turn contribution while flying | Ground walk 3.5. Air clips use linear time. | `ChorusoatlEntity.java:488–489`, `ChorusoatlClient.java:150–167`, `EntityLocomotion.java:282–289` |
| Sculkraptor | .02/.24/.2 | .6/.012 | Walk and run 3.5 | `SculkraptorEntity.java:277–278`, `SculkraptorClient.java:114–125`, `EntityLocomotion.java:282–289` |
| Sculksaur | .02/.4/.3 | .4/.003 | Walk 3.5, run 3 | `SculksaurEntity.java:503–504`, `SculksaurClient.java:140–150` |
| Archie | .02/.24/.2 | .3/.012 | Walk, crouch walk, swim and run 3.5 | `ArchieEntity.java:271–272`, `ArchieClient.java:88–93`, `EntityLocomotion.java:282–289` |

## Rules a maker can follow

1. Give each attack a gameplay clock and record its authored clip length separately. Sculksaur’s running bite shows how far the two can diverge. (`SculksaurEntity.java:265–272`, `sculksaur.astemirmodel → animations[animation.ec_ad.sculksaur.run2].length`)
2. Write down the hit, release, sound and particle times individually. Chorusoatl spit sounds at tick 5 and releases at 16. (`ChorusoatlEntity.java:147–156`)
3. For a multi-hit action, measure anticipation to the first hit and recovery from the last. Therimoss has three distinct claw callbacks. (`TherimossActions.java:96–100`)
4. Put locomotion underneath actions that can be performed while moving. Key only the bones the moving attack needs. (`ObsidiceratopsClient.java:168–178`, `obsidiceratops.astemirmodel → animations[attack1_move].bones`)
5. Sample standing and moving versions of the same hit from one clock so their contact poses stay aligned through a speed change. (`ObsidiceratopsClient.java:171–178`)
6. Specify travel and turning separately. Lushsaur can turn during a roar and releases its tail-swing lock at fade-out. (`LushsaurEntity.java:456–478`)
7. Inspect special travel paths as well as lock predicates. Sculkraptor’s travel override and Chorusoatl’s flying branch materially change the result. (`SculkraptorEntity.java:379–385,398–407`, `ChorusoatlEntity.java:347–359,529–534`)
8. Make state priority explicit when reactions overlap. Archie’s attack wins over hurt; Sculksaur’s spawn wins over death in their shared machine. (`ArchieClient.java:68–72`, `SculksaurClient.java:91–105`)
9. Preserve the last visible pose when interrupting a crossfade. Then start the next blend from that pose and its weight. (`TransitionNode.java:35–57,139–158`)
10. Drive foot phase from actual displacement and validate reverse travel. Run selection and foot phase use different calculations. (`EntityLocomotion.java:80–118,223–230,266–268`)
11. Put foot sounds on crossed phase markers. Check their predicates too. A walk marker can be present yet silent at ordinary walking speed. (`AnimationEventTrack.java:75–111`, `SculkraptorEffects.java:21–22,36–44`)
12. Keep visual contact and gameplay contact independently measurable. Sculksaur’s final burst and first damaging wave have different times. (`SculksaurEffects.java:68–70,151–169`, `SculksaurEntity.java:236–252`)
13. Give secondary motion its own weight or clock. Chorusoatl blinks independently; Sculksaur can restart its sensing tendrils over another action. (`ChorusoatlClient.java:104–121`, `SculksaurClient.java:83–88`, `SculksaurEntity.java:304–306`)
14. Check requested clip, bone and locator names against every age variant. The baby Obsidiceratops tail clip, baby Coralosaur head modifier and Therimoss tail chain demonstrate three different binding failures. (`ObsidiceratopsClient.java:131–133`, `CoralosaurClient.java:127–131`, `TherimossClient.java:223–229`, `obsidiceratops_baby.astemirmodel → animations[].name`, `coralosaur_baby.astemirmodel`, `therimoss.astemirmodel` and `therimoss_baby.astemirmodel → bones[].name`)
15. Check which event track reaches the player. Installing a Java track replaces all embedded markers on that clip, including sounds. (`ClipNode.java:34–46`, `TherimossClient.java:168–170`, `therimoss_baby.astemirmodel → animations[attack1].effects`)
16. Test late observers partway through a long action. Send the current action tick, and sample the presentation from that offset where phase agreement matters. (`FabricALMod.java:20–24`, `SyncedActionHolder.java:25–35`, `AstemirLibClient.java:186–205`, `LushsaurClient.java:125–126`)

## Could not determine

The supplied implementation establishes authored cue times and predicates. It does not establish the frame at which a particular player actually heard a sound, saw a particle, or received damage under network and render delay. Client effects run in late update, and several gameplay callbacks require a valid target or successful hit. (`AnimatorModule.java:73–87`, `ActionTargetEntity.java:11–20`, `FabricServerNetworkPlatformHelper.java:46–55`)

Therimoss has a `climb_down` branch requiring `climbVelocity < −.05`, but the controller assignment found here takes the velocity vector’s magnitude. The baby Therimoss `fall` marker requests a bare sound ID, while the mod registers `therimoss.fall`. Actual playback of those two cases from the supplied files alone: Could not determine