# Raxiores Of Raxiore 0.6 (Forge 1.20.1, MCreator): movement, entities, client, network, init, world

**Scope.** `net/mcreator/raxioresagain`: root classes, `entity`, `client`, `mixins`, `network`, `command`, `potion`, `init`, `world`; `assets/ror` OptiFine CEM, geo, sounds.json, particle JSON. `procedures/`, `block/`, `item/` are not in scope; rows marked **[proc]** are selective reads of `procedures/` made only to explain follow, grab, wrestle and shake behaviour. They are not a catalogue of that folder.

**Files read: 138 Java files** (56 root, 10 entity, 8 entity models, 9 renderers, 5 particles, 5 overlays, 1 screen, 5 mixins, 14 network, 1 command, 5 potion, 16 init, 3 world) **and 8 assets** (1 .jem, 1 geo, sounds.json, 5 particle JSON). **Files not read: none.** Notes on method: 31 keyframe files are listed by class and clip name only (the main session analyses them). Model box data is generated Blockbench export (pattern described below). Imports, blank and brace lines were skipped. The nine key-press packets share one template and were read by their distinct lines. Block/item/sound registries were read by their register lines.

**Names re-checked.** The decompiled Minecraft method names were corrected during this pass; the Mth, entity, level and pose calls behind the formulas and numbers here were grepped again in the fixed files.

Paths are relative to `net/mcreator/raxioresagain/` unless they start with `assets/`. "Deg/tick" times 20 is degrees per second.

## 1. Turning and movement control

| # | Mechanic (in-game effect first) | Numbers and data | Where | Use for a dinosaur park mod |
|---|---|---|---|---|
| XA1 | Large animals turn at a capped rate, never snap, while walking a path | Per tick: yaw += clamp(wrap(wanted − yaw), ±maxTurn); wanted = atan2(dz,dx)·180/π − 90 | SlowRotMoveControl.java:74-115 | Core of the heavy feel |
| XA2 | A turn starts slow and builds up over half a second | factor = 0.1 + 0.9·ramp; ramp +0.1/tick to 1 while moving, −0.03/tick while idle | SlowRotMoveControl.java:65-70,76-78,112,134-136 | Cheap turn inertia |
| XA3 | Turn speed is an entity attribute, so effects and species change it without code | `ror:turn_speed`, range −360..360, default 360; negative read as 0 | init/RorModAttributes.java:22-24; SlowRotMoveControl.java:83-87 | Data-driven turn rate |
| XA4 | Species turn rates (deg/tick, at full ramp): Giga 2, Trex 2, Spino 2.5, Trike 4, Amarga 4, Alio 10 (4.5 sprinting), Brachio 1.5 (6 when angry) | Base set on world join: Spino 5, Giga 2, Trex 4, Brachio 1.5, Trike 4, Alio 10, Amarga 4; code multiplier Trex/Spino 0.5, Alio 0.45 at speed ≥0.18, angry Brachio 4 | procedures/SetDefaultTurnSpeedProcedure.java (EntityJoinLevel, line 23-26) [proc]; SlowRotMoveControl.java:88-110 | Starting tuning table |
| XA5 | Per-species multiplier is an `instanceof` chain that double-scales the attribute | Six `instanceof` branches | SlowRotMoveControl.java:89-110 | Poor fit: put it all in the attribute |
| XA6 | The animal keeps full speed while it turns, so it walks wide arcs | speed = modifier · MOVEMENT_SPEED, no angle term | SlowRotMoveControl.java:116 | Good for chase arcs, bad in enclosures |
| XA7 | Path step-ups still jump | dy > step height and horizontal² < max(1, width), or inside a non-empty shape that is not door/fence | SlowRotMoveControl.java:120-126 | Same as vanilla |
| XA8 | The wanted yaw is published for the neck code to read | persistentData `PureMoveAngle` (float) | SlowRotMoveControl.java:75; AnimationSwimmingMoveControl.java:49-50 | Head leads body: use a synced field, not loose NBT |
| XA9 | Water animal turns with the same ramp and pitches toward its target | SmoothSwimmingMoveControl(45,90,1,1,false); pitch −atan2(dy,horiz) clamped ±45; zza = cos(pitch)·speed, yya = −sin(pitch)·speed | AnimationSwimmingMoveControl.java:21-85 | Marine reptiles |
| XA10 | On land the same animal slows to a stop while it must turn a lot | speed × (1 − clamp((angle − 10)/50, 0, 1)): full under 10°, zero above 60° | AnimationSwimmingMoveControl.java:87-103 | Turn-before-walk in one line |
| XA11 | Two other move controls exist and are never used | TurnSpeedSmall: up to 41 deg/tick; TyranRotMove: 1-2 deg/tick; no references | TurnSpeedSmall.java:71; TyranRotMove.java:73-76 | Dead code, do not copy |
| XA12 | A custom body-rotation helper (body swings 55% of the way to the head, limit shrinks to 0 over 10-20 ticks) exists but is never installed | Head move >15° resets; after 10 idle ticks limit = max(1−(t−10)/10,0)·75; body = head + clamp(wrap(body−head),±limit)·0.55; two 10-slot position arrays never read | SmartBodyHelper.java:13-76 | Idle settle idea; wire it if used |
| XA13 | Instead, Giga and Alio force body yaw to head yaw every tick | yBodyRot = yHeadRot in aiStep | entity/GiganotosaurusEntity.java:1130-1134; entity/AlioramusEntity.java :899-902 | Keeps animation and path aligned |
| XA14 | Alioramus speeds up gradually | onGround: velocity = lerp(0.25, last tick, vanilla result) on x/z | entity/AlioramusEntity.java:574-589 | Acceleration in `travel` |
| XA15 | Alioramus skids when it stops and drifts sideways on command | Stop: forward velocity ×0.85 (0.2 sitting), side ×0.2 (0.85 while `Drift`) | entity/AlioramusEntity.java:590-606 | Brake/drift for raptors |
| XA16 | Client-only turn state in the move control is never saved | `additionalRot` field | SlowRotMoveControl.java:26 | Fine: transient |

## 2. Body, neck and tail follow (the "heavy" secondary motion)

| # | Mechanic | Numbers and data | Where | Use |
|---|---|---|---|---|
| XA17 | Neck and tail bend into turns: each bend is a one-pose looping clip whose weight is the bend amount | Server computes an int, syncs it (`DATA_A..V`), client lerps and plays the pose clip with weight = value × a scale | client/model/Modeltyranno.java:387-483; entity/TyrannosaurusEntity.java:1008-1051 | Best idea here: additive poses, no bone maths in code |
| XA18 | Weight scales per bone group | neck 0.002; tail 1.6666666e-4; body yaw and neck pitch 0.004; Alio neck 1.6666666e-4; Brachio 0.002 | Modeltyranno.java:477-483; Modelgiganoto.java:536-562; Modelalioramus.java:394-399 | Int ±500 ↔ weight ±1; tail ±6000 ↔ ±1 |
| XA19 [proc] | Head leads a turn, neck follows in two lags | G1 = wrap(wanted − body)·1.5 clamped ±180; A1 += (G1−A1)/5; B1 += (A1−B1)/10; segment values from A1 and B1 (A1+0.5·B1 and B1)/180·500 | procedures/TyranNeckRotProcedure.java | Two exponential followers = a neck chain |
| XA20 [proc] | Triceratops second neck value is stuck at full | min(max(x, 500), 500) is always 500 | procedures/TyranNeckRotProcedure.java | Do not copy; test clamps |
| XA21 [proc] | Idle animals glance at nearby creatures and look around | Every 40-500 ticks pick nearest visible living thing (16 search box, 32 reach), watch 100-300 ticks; random ±90° look for 40-300 ticks; `nextInt(-2,-100)` and `nextInt(-100,-400)` have reversed bounds so always give −2 and −100 | procedures/SetDinosaurNeckRotProcedure.java | Ambient life; mind the bounds |
| XA22 [proc] | The gaze sorts every entity in range each tick while watching | getEntities(Entity, 32-wide box) + sort, then match by UUID string | procedures/SetDinosaurNeckRotProcedure.java | Poor fit: store the entity id |
| XA23 [proc] | N-neck follower with per-joint offsets (Alio 2, Amarga 3 joints) | goal[i] += (goal[i−1]−goal[i])·0.3; apply values ×33 clamped ±6000, yaw input ±90 | procedures/NeckRotProcedure.java | Generic chain for long necks |
| XA24 [proc] | Tail segments trail like a dragged rope, with a max bend per joint | Each segment: virtual point 3 blocks behind its parent, moves a fraction `speed` of the way to the target, clamped to MaxAngle from straight, re-placed at 3 blocks; output = wrap(straight − actual)·multiplier clamped ±6000 | procedures/TailRotProcedure.java | Strongest tail maths: handles circles without wrap errors |
| XA25 [proc] | Trex tail tuning: joints get looser toward the tip | (maxAngle, mult, speed): standing 80/70/0.3, 60/50/0.3, 60/50/0.3, 70/35/0.15; crouched 30/15/0.5 then 20/15/0.5 ×3 | procedures/TyranTailRotProcedure.java | Ready-made 4-joint values |
| XA26 [proc] | Body rolls into turns only when moving fast | clamp(clamp(yawRate,±2)·(walkSpeed·4)^4·0.3, ±250); 0 when crouched | procedures/TyranTailRotProcedure.java | Speed^4 keeps walking calm |
| XA27 [proc] | Amarga/others pitch the tail and body from vertical motion | BodyXrot = dy/(horizontal+1) from a half-lagged point; ×6000 | procedures/SetDinosaurNeckRotProcedure.java | Slope/jump tail lift |
| XA28 | Followers are kept client-side as prev/target pairs and lerped by partial tick | prev = follower; follower += (synced − follower)·k, k = 0.4 neck (Trex A-D, I-M), 1.0 tail, 0.2 (Giga/Alio E,F) | entity/TyrannosaurusEntity.java:1008-1051; entity/GiganotosaurusEntity.java:1189-1257 | Smooths 3-tick tracking updates |
| XA29 | Spino lerps some follow values as angles, so large jumps go the wrong way round | `Mth.rotLerp` on A, B, G, H, I, J, K, Q, R (values are not degrees) | client/model/Modelspino.java:569-608 | Do not copy: use plain lerp |
| XA30 | Giga adds a turn-on-the-spot lean that eases in | target ±1; current += (target − current)·partial·0.05 per frame | client/model/Modelgiganoto.java:502-503,540; entity/GiganotosaurusEntity.java:1258-1263 | Poor fit: frame-rate dependent, use per-tick |
| XA31 | A second, unused-mostly follower chain ("worm") lags yaw | a += (target − a)·speed (no wrap), bend = wrap(target − a)·amplitude; only Spino joint 1, speed 0.35, amp 0.1 of 5 | WormChain.java:14-40; entity/SpinosaurusEntity.java:1088-1092 | Poor fit: spins the long way at ±180 [inf] |
| XA32 | Helpers to drive ModelParts from the chain per bone | per-bone delta of bend, degrees to radians, optional pitch | RaxioresClientUtil.java (animateWorm*) | Poor fit: unused depth |
| XA33 | Brachio and Spino followers are advanced inside setupAnim by frame | current += (target − current)·partial·k (0.05-0.5) | client/renderer/BrachiosaurusRenderer.java:147-161; Modelspino.java:561-568 | Do not copy: speed depends on FPS and on how often it renders |

## 3. Turn in place, back walk, rider steering

| # | Mechanic | Numbers and data | Where | Use |
|---|---|---|---|---|
| XA34 [proc] | A wild animal stops and plays a turn-on-the-spot when the target is well off its heading | Angle = wrap(target yaw − body); in-place if it cannot clear ±25°/±15° (target) or ±12°/±8° (path); timed 60-160 ticks, cooldown +60-100; gamerule `placeTurn` | procedures/PlaceTurnConditionProcedure.java; init/RorModGameRules.java:14 | Hysteresis: enter wide, leave narrow |
| XA35 [proc] | A ridden animal turns in place when the camera is over 25° off body | gamerule-gated; turn = clamp((goal − yaw)/10, ±turnSpeed); turn speed ×1.7 idle, ×6 late in bite, ×1 mid, ×0 early | procedures/GigaTurnProcedure.java; procedures/GigaPlaceTurnProcedure.java | Attack phases lock or boost turning |
| XA36 [proc] | Rider WASD picks a heading offset from the camera | W 0, WD +45, D +90, SD +135, S +180, SA −135, A −90, WA −45; `WalkForwardOnly` forces 0 | procedures/GigaTurnProcedure.java | Third-person steering model |
| XA37 | A second "tank" steering mode exists as a player flag | `TankControl`; key Space | init/RorModKeyMappings.java:218-229; network/TankModeMessage.java:43-52 | Option for wide animals |
| XA38 | Back walk is its own clip, only Giga | State `walk_back`; true when `ToggleBackward` and rider persistentData `Backward` | entity/GiganotosaurusEntity.java:1122-1124; Modelgiganoto.java:525 | Needs a real clip |
| XA39 | Crouched fight stance walks in four directions by blending four clips | weight = state × clamp(value·0.004): forward >0, back <0, right, left; Trex, Trike, wrestling | Modeltyranno.java:407-474; Modeltrike.java:558-597 | Strafe blend without new controllers |

## 4. Animation state machine and blending

| # | Mechanic | Numbers and data | Where | Use |
|---|---|---|---|---|
| XA40 | Every clip fades in and out, and a fading clip holds its last frame | factor lerps to 1/0 at 0.5 per tick, lerped by partial tick; state stops at once but elapsed time stays, so the pose holds while weight falls | SmoothAnimationState.java:20-39,122-125 | Very cheap crossfade on vanilla keyframes |
| XA41 | Invisible clips are not evaluated | animateCustom skips weight ≤0.001 only; `animate` has no skip | SmoothAnimationState.java:127-133,122-125 | Add the skip to every path |
| XA42 | Idle, walk and run weights come from limb swing, with a narrow walk-run cross | a = swing (Trex: swing·0.8); idle = max(0,1−2a); walk = min(1,k·a) below threshold t, else max(0,1−5(a−t)); run = min(1,5(a−t)). (k,t): Trex 3/0.6, Giga 3/0.7, Spino 2/0.6, Trike 2/0.6, Alio 2/0.75, Amarga 3/0.7 | Modeltyranno.java:416-430; Modelgiganoto.java:504-520; Modelspino.java:611-627 | Speed blend table |
| XA43 | Run playback speeds up less steeply than ground speed, to limit foot slide | b = swing up to t, then t + (swing − t)·m (Trex t 0.87 m 1.15; Giga 0.47; Spino 0.6; Trike/Alio 0.8; Amarga 2.2); walk rate = base·b (Trex 1.5, Giga 1.85, Spino 2, Trike 3 walk/1.1 run, Alio 2.5/2.8) | Modeltyranno.java:431-439; Modelgiganoto.java:515-526; Modelamarga.java:253-256 | Tune stride per species |
| XA44 | Helpers: idle weight drops with movement and overrides; walk weight = product of (1 − each override) | walk time = swing·50·maxSpeed ms | SmoothAnimationState.java:57-119 | Override priority without if-chains |
| XA45 | Every state is updated every client tick from a procedure that reads synced flags | ~30 states per Giga, ~40 unused plain `AnimationState` fields | entity/GiganotosaurusEntity.java:157-243,1085-1119 | Poor fit: one synced action enum |
| XA46 | Brachio and Ladrostalker use vanilla AnimationState inside a private HierarchicalModel wrapper (no fade) | animationState0-18 | client/renderer/BrachiosaurusRenderer.java:138-217; LadrostalkerRenderer.java:179-219 | Poor fit: two systems |
| XA47 | Actions are synced countdown ints (`*Anim`, cooldowns) | Giga ~100 accessors, Spino ~110 incl. duplicate int and float sets | entity/GiganotosaurusEntity.java:111-187; entity/SpinosaurusEntity.java:78-174 | Do not copy: send action + start tick |
| XA48 | A player animation system is half built and does nothing | capability NBT `AnimationTick/AnimationState/PrevAnimationState`; packet handler body empty; model interface implemented by no class (would throw ClassCastException) | UpdatePlayerAnimationPacket.java:26; KeyframePlayerAnimations.java:23 | Do not copy |
| XA49 | That player state would hit everything near a moving player | state 1 and speed >0.15: 5 damage, mob-attack source, 3-block inflate, skips allies, every tick | PlayerAnimationCapabilityImpl.java (tick, lines ~50-75) | Poor fit |
| XA50 | Vanilla keyframes can be applied to the player model by bone name | binary search of keyframes, posVec flips Y, pairs base and overlay parts | KeyframePlayerAnimations.java:18-62 | Rider poses, if wired |

## 5. Grab, carry, hang, wrestle

| # | Mechanic | Numbers and data | Where | Use |
|---|---|---|---|---|
| XA51 | Prey is drawn inside the jaws by re-rendering it at the jaw bone | Walk 10 bones to `jaw`, translate (0,0.5,−1.4), X 180°, Y 90°; if height > 1.8·width: Y −90, Z +90, translate (0.5,−1,0), minus giga yaw (lies sideways) | GigaGrabLayer.java (render) | Carry without a custom victim model |
| XA52 | Victim is identified by a synced UUID string and found by scanning all rendered entities each frame | `DATA_GrabTarget`; skips local first-person player; calls setupAnim again after (shared model); swallows exceptions | GigaGrabLayer.java (render) | Sync the entity id instead |
| XA53 [proc] | Charging the grab decides which prey sizes fit | charge window: prey width × giga height × 3 compared with `GrabCharge`; search 7.5 box, point 4-5 blocks ahead; grab resolves 3 ticks later | procedures/GigaGrabProcedure.java; GigaGrabWorkProcedure.java | Size-gated grab |
| XA54 [proc] | The held body is pulled to a point 7 blocks ahead at half eye height | push 0.1·offset if prey has a rider, else set velocity = offset | procedures/GigaGrabVehicleTickProcedure.java | Physics carry, no teleport |
| XA55 [proc] | A held prey that loses its holder frees itself | checks each tick that a Giga within 7.5 names its UUID, flag `GigaGripped` | procedures/GigaGrabPreyCheckProcedure.java | Good fail-safe against stuck victims |
| XA56 [proc] | A grabbed player breaks free by shaking the mouse | charge += sqrt(Δpitch² + Δyaw²) each tick; free above random 3000-7000; AI victims flail ±45° yaw, ±90° pitch | procedures/GigaGrabTickProcedure.java:96-140; GigaGrabProcedure.java | Great struggle mechanic |
| XA57 [proc] | Instead of the jaw grab, some prey is hung from the mouth and swings | mouth point 6·0.7 blocks ahead; 100 ticks no-move; hang clips blended by three synced values ×0.002 | procedures/GigaGrabProcedure.java; Modelgiganoto.java:574-582 | Physics swing from clips |
| XA58 [proc] | Two ceratopsians lock horns when both jab at once | tag `ror:ceratops`, other has `Attacking` >0 and `JebCool` >10; sets both `WrestTarget`, 10-tick start | procedures/CeratopsJebProcedure.java; CeratopsWrestStartProcedure.java | Mutual-state duel |
| XA59 [proc] | Wrestlers hold a set distance and shove each other back into it | wanted = w1·d1 + w2·d2; if error >0.3 push 0.1·error along heading | procedures/CeratopsWrestTurnProcedure.java | Keeps paired clips aligned |
| XA60 [proc] | Wrestle jab and parry | jab: 10-tick anim, cooldown 11, damage = attack/6 to partner; parry: 45-tick anim, breaks the lock, guard gauge back to 300, 20-tick rush, pitch 1.0-1.1 sound | procedures/CeratopsWrestAttackProcedure.java; TrikeWrestParryProcedure.java | Duel loop |
| XA61 [proc] | Trex has a guard gauge and timed parry | gauge 300, +0.5/tick; parry window flags `ParryJustTick/2` 3 ticks | procedures/TyranTickProcedure.java | Timed block feedback |

## 6. Riding and camera

| # | Mechanic | Numbers and data | Where | Use |
|---|---|---|---|---|
| XA62 | The rider is drawn on the animated back, so they rise and roll with the gait | Layer walks bones to the upper body, translate (0, H − bbHeight, z): Giga 4.1/−1.2, Trex 4.1/−1.2, Spino 4.85/−1.6, Trike 4.85/−1.6; then −bodyYaw, X 180; hidden for own first person | GigaRider.java; TyranRider.java; SpinoRider.java; TrikeRider.java | Seat follows animation |
| XA63 | The normal passenger render is cancelled | RenderLivingEvent.Pre cancel unless the re-render flag is set | ClientEvents.java | Needed with XA62; static flag, keep in try/finally |
| XA64 | Every living entity render searches 64 blocks for a grabbing Giga | getBoundingBox().inflate(64) per rendered entity per frame | ClientEvents.java:38-39 | Do not copy: FPS drops with many mobs |
| XA65 | Four near-identical rider layers | ~85 lines each | GigaRider.java and 3 siblings | One layer with a bone path |
| XA66 | Server seat position is a fixed offset | Giga y+5, 3.7 forward; Trex y+4.4, 1.5; Spino y+3.9, 2.5 plus client bob values (currentA/350 − currentB/500 + rootSwim/35; forward −currentA/400 − currentG·0.008) | entity/GiganotosaurusEntity.java:1412-1420; entity/TyrannosaurusEntity.java:1084-1092; entity/SpinosaurusEntity.java:1199-1218 | Server has no client bob values: desync [inf] |
| XA67 | Third-person camera pulls back and shifts up per mount, with collision | player values `cameraDistance` (≤0 = 4), `cameraDistanceAddition`, `cameraYaxis`; lerp 0.1 per frame into static fields; vertical raycast keeps 0.2 clearance; getMaxZoom | mixins/CamDistMixin.java:36-101 | Good; use per-tick lerp, no statics |
| XA68 [proc] | Footsteps and roars shake the screen, weaker with distance | Invisible entity with `intensity`, `radius`, `lifeTime`; ≤5 blocks 2×, then linear to radius; summed; × `ScreenShakeValue`/100; new random target every 5 frames, lerp 0.15; yaw, pitch, roll | procedures/ShakeScreenProcedure.java:62-118; entity/ShakerMobEntity.java:39-65 | Falloff formula good |
| XA69 | The shake source is a full tameable mob, registry `it_will_cause_game_crash_dont_spawn_it` | MONSTER, track 128, size 0×0, pig model hidden; e.g. walk: life 5, intensity 1, radius 32 | entity/ShakerMobEntity.java:175-183; init/RorModEntities.java:31-39; client/renderer/ShakerMobRenderer.java | Do not copy: send a packet |
| XA70 | Camera shake scans a 100-block box and sorts it every frame | getEntitiesOfClass + sort in ComputeCameraAngles | procedures/ShakeScreenProcedure.java:62 | Do not copy |

## 7. Part entities and bone positions

| # | Mechanic | Numbers and data | Where | Use |
|---|---|---|---|---|
| XA71 | Amarga has two tail hitboxes that forward damage and interaction | PartEntity 1.5×2.0 and 2.2×2.0; not saved; ids reserved from ENTITY_COUNTER and re-based in setId | AmargasaurusPartEntity.java:18-57; entity/AmargasaurusEntity.java:185-234 | Long necks and tails |
| XA72 | Hitboxes follow the animated tail bones | Client renderer walks bone chain to world position once per tick (`lastPartPacketTick`), sets parts, sends packet | client/renderer/AmargasaurusRenderer.java:245-270; RaxioresClientUtil.java (getWorldPosition) | Accurate but only while someone watches |
| XA73 | The server accepts hitbox positions from any client | sender within 64, points within 12; no owner check; packet every tick per viewer | UpdateAmargaPartsPacket.java | Do not copy: players can drag hitboxes |
| XA74 | A server-side fallback placement exists but is never called | ±0.8 along body yaw at half height | entity/AmargasaurusEntity.java:236-260 | Use a server fallback |
| XA75 | Particle anchors are read from named bones each frame | translate to lerped position, scale(−1,−1,1), translate(0,−1.501,0), walk path; map entityId→left-hand pos never cleared | ModelPartUtils.java:14-54; client/renderer/TyrannosaurusRenderer.java:75-117; HandPositionStore.java | Locators for vanilla models |
| XA76 | Bone lookups are cached per ModelPart | cached part list and name map; getAllParts overwritten | mixins/MixinModelPartMixin.java | Cache yes, `@Overwrite` no (mod conflicts) |

## 8. AI goals and targeting

| # | Mechanic | Numbers and data | Where | Use |
|---|---|---|---|---|
| XA77 | Big animals switch target only when really hurt | on new hurt stamp: switch chance = min(1, damage · c) (c 0.05 default, Trex 1.0); cooldown 15-30 ticks; optional same-class alert (32, 10 high) | BossTargeterGoal.java:47-165 | Anti ping-pong |
| XA78 | Alioramus prefers prey tag, ignores riders on strong mounts | tag `ror:alioramus_target` (first, not nearest), else player; mount health ≥100 = ignored; box follow×4×follow | AlioTargetGoal.java:21-75 | Threat-by-mount rule |
| XA79 | Tamed Triceratops defends its owner and herd | mobs targeting owner, owner's last hurt/hurt-by, allies' fights; radius 24 (Trike 20) | TrikeTargetGoal.java:30-98 | Bodyguard loop |
| XA80 | One timestamp field dedupes two different event clocks | `lastProcessedTimestamp` | TrikeTargetGoal.java | Keep one per source |
| XA81 | Tall predators find targets high and low | target box inflates follow range vertically | VerticalAttackableTargetGoal.java:25 | For large eye heights |
| XA82 | Alioramus circles: flees if too close, gets behind a target that faces it, pulses speed | radius adds 2×target width; retreat getPosAway(10,5), speed × turnSlow if angle <90 else ×1.25; speed flips to speedC every 40-100 ticks; repath 5; stalk set (1.0, 64, 64.5, 1.0, 80, 20, 0.5), siege (1.0, 9.5, 9.5, 1.0, 30, 8, 0.5) | MaintainDistanceGoal.java:63-133; entity/AlioramusEntity.java:412-572 | Pack-stalker rhythm |
| XA83 | Fish-like flight from anything near in water | every 5 ticks; detect range, flee distance; getPosAway(32,4); repath 10 | SwimAvoidGoal.java:43-105 | Unused here; idea only |
| XA84 | Amargasaurus flees players and mobs | tickCount%5, 25-block search, speed 1.7/1.45, getPosAway(16,7) | entity/AmargasaurusEntity.java:313-381 | Simple prey |
| XA85 | Amargasaurus swims to seagrass to eat | cube scan r=32, y ±16 every 40 ticks (~139k reads), repath 10, stop 2 | FindBlockGoal.java:30-98; entity/AmargasaurusEntity.java:404 | Need yes, scan no |
| XA86 | Trex backs off from a healthier ceratopsian charging it | chaser tag `ror:ceratops`, max health ≥60, within 50; flee 16 blocks in a ±90° cone, speed 1.45 | entity/TyrannosaurusEntity.java:360-426 | Fear of bigger prey |
| XA87 | Trike panics when a stronger chaser appears | chaser health+50 > own; 24 blocks, speed 1.45, 80 ticks | entity/TriceratopsEntity.java:398-460 | Health-based flee |
| XA88 | Trex has two melee goals, one with speed 0 while crouch-walking | 1.3 and 0.0 | entity/TyrannosaurusEntity.java:579-624 | Stance switches goal |
| XA89 | Two near-identical tag ids are used | `ror:ceratops` and `ror:ceratopsians` | entity/TyrannosaurusEntity.java:360-578 | Do not copy: one tag is silently empty [inf] |
| XA90 | Giga buries in sand and bursts out at prey that walks on it | spawn 50% ambush; in desert re-hide; trigger on push: tag `ror:sauropod`, or animal/player/pathfinder with Sauropod Essence; others wake it in 20 ticks | entity/GiganotosaurusEntity.java:628-650,1317-1335 | Ambush predator |
| XA91 | The burst | +2.5 up, 300 sand particles (event 100), sound volume 5, damage after 10 ticks, 60-tick no-move and attack cooldown | entity/GiganotosaurusEntity.java:1294-1310,1356-1376 | Telegraphed pounce |
| XA92 | Hiding really places sand blocks around the body | needs sand under and 3 ahead; fills a disc of radius ≤7 at foot level with copies of the block below into non-full spaces | entity/GiganotosaurusEntity.java:653-683 | Do not copy: permanent world edit, player-buildable farm |
| XA93 | Standing up clears sand in an expanding ring | radius +0.1/tick to 10; each tick 20 rings × ~4πr points × 4 heights (about 6,000+ block reads at mid radius), destroyBlock without drops | entity/GiganotosaurusEntity.java:1152-1186 | Do not copy: tick spike, griefing |
| XA94 | A hidden Giga cannot be targeted by the crosshair or pushed | isPickable false, isPushable false | entity/GiganotosaurusEntity.java:1313-1339 | Real concealment |
| XA95 | Villagers are meant to flee Trex and Spino, but the check is broken | adds AvoidEntityGoal (32, 1.0, 1.3) if none; `isAvoidingDino` always true, so any avoid goal blocks it; runs a stream every villager tick | VillagerAIHandler.java:14-30 | Use EntityJoinLevel once |
| XA96 | Ladrostalker is a thief with 25 goals | avoid players 50, Brachio 30, big predators 15; synced item sit/eat/drop/pickup states; targets small animals | entity/LadrostalkerEntity.java:161-573 | Poor fit: goal soup, use a brain |
| XA97 | Goals written but never added | BetterNavigation, FollowMember, SwimAvoidGoal | BetterNavigation.java:11-41; FollowMember.java:18-64 | Dead code |

## 9. Pathfinding

| # | Mechanic | Numbers and data | Where | Use |
|---|---|---|---|---|
| XA98 | Wide animals aim at the middle of their footprint | node + floor(width+1)·0.5 | CMPathFinder.java (PatchedPath) | Stops corner snagging |
| XA99 | Path skips ahead to the farthest node on the same height | advance at 0.5, or width/2 when a height change is within ceil(width/2)+1 nodes | CMPathNavigateGround.java:28-82 | Fewer zigzags |
| XA100 | The collision check for that shortcut is missing | sweep sets up a voxel walk then returns true without looping | CMPathNavigateGround.java:84-112 | Do not copy: cuts through walls and over drops [inf symptom] |
| XA101 | Large animals pass doors and refuse water, lava, open nodes | canPassDoors true | CMPathNavigateGround.java:23,116-120 | Enclosure caution: doors |
| XA102 | A species spawns in only some 64×64 regions | splitmix64(seed ^ rx·341873128712 ^ rz·132897987541 ^ salt) floorMod denom = 0: Trex (1002, 1/3), Trike (1003, 1/2), Alio (1001, 1/4) | ChunkSpawnControl.java:7-20 | Stateless rarity |

## 10. Species, spawning, interaction, genetics

| # | Mechanic | Numbers and data | Where | Use |
|---|---|---|---|---|
| XA103 | Attributes (speed, HP, armor, damage, follow, KB resist, swim) | Giga .3/240/20/30/64/1/3; Trex .3/260/6/30/45/1/5; Spino .25/210/0/11/90/1/7; Trike .3/200/6/30/32/1/4; Brachio .24/1024/20/60/64/2/3.5; Amarga 5.0(water)/30/0/3/16/–/5; Alio .6/50/0/7/100/.8/–; Ladro .6/15/–/1/64 | entity/*Entity.java createAttributes | Balance reference |
| XA104 | Hitboxes and tracking | Brachio 5×17 (124); Spino 3.5×5 (128); Trex/Giga/Trike 4×5 (64); Alio .9×2.5; Amarga .6×1.8; update interval 3 | init/RorModEntities.java:40-111 | 64 tracking pops in big animals |
| XA105 | Step heights | Trex/Spino/Giga 1.5; Trike/Alio/Brachio 1.0; Ladro 2.0 | entity constructors | |
| XA106 | Spawn rules | brightness >8 (+ tag animals_spawnable_on); Trex none other within 64, Trike within 32; Spino y ≥ sea−5, no rarity gate | entity/TyrannosaurusEntity.java:1060-1071; entity/SpinosaurusEntity.java:1177-1185 | Spacing by neighbour check |
| XA107 | Health cap removed globally by reflection | RangedAttribute maxValue → 1e9 | RemoveHealthCapReflection.java:16-42 | Do not copy: affects every mod |
| XA108 | Each species has its own taming food and gate | Trex: spizzano item only under 1/5 HP (heals when tame), cooked beef heals; Spino: T-Rax burger under 20% HP, salmon/cod heal 3; Trike: redwood salad (heal by nutrition, else 4); creative potion tames/full-heals; Brachio/Amarga via procedures | entity/TyrannosaurusEntity.java:920-967; entity/SpinosaurusEntity.java:1027-1079; entity/TriceratopsEntity.java:874-939 | Tame-when-weak loop |
| XA109 | Trike feed counter is dead | first salad always tames | entity/TriceratopsEntity.java:910-920 | |
| XA110 | Wild animals drop body parts | Trex thigh, Spino sail, Trike horn item exists | entity/TyrannosaurusEntity.java:972-976; entity/SpinosaurusEntity.java:1081-1085 | Loot → food/craft |
| XA111 | Breeding makes a fresh random animal | getBreedOffspring = new + finalizeSpawn(BREEDING); nothing inherited | entity/GiganotosaurusEntity.java:1267-1271; entity/TyrannosaurusEntity.java:1054-1057 | No genetics to take |
| XA112 [proc] | Skin rarity and biome skins | Trex: albino 0.5%, mela 1%, luci 1%, else default. Spino: 1%, 1%, 0.5% rare; swamp, deep ocean, warm ocean skins. Alio 1+rand(3) | procedures/TyranSpawnProcedure.java:12-27; SpinoSpawnedProcedure.java:13-32; entity/AlioramusEntity.java:403-409 | Biome-tied colour morphs |
| XA113 | Any animal can wear a resource-pack skin by name | synced `customSkin`, lowercased, [^a-z0-9_-] stripped, `ror:skins/<species>/<name>.png` if present; resource lookup and regex every frame | client/renderer/TyrannosaurusRenderer.java:124-135 (same in 6 others) | Good hook; cache it |
| XA114 | Variants drawn as blank base plus full-model overlay layers | Amarga 7 removable sacs `Bac0-6` = 7 extra passes; Brachio and Ladro colours as layers over blank.png | client/renderer/AmargasaurusRenderer.java:32-227; BrachiosaurusRenderer.java:33-135 | Do not copy: up to 8 draws |
| XA115 | Emissive eyes and rage glow | RenderType.eyes layer | client/renderer/AlioramusRenderer.java:20-38; BrachiosaurusRenderer.java:105-126 | Night eyes |
| XA116 | Damage overlay texture | translucent second pass when a procedure says so | client/renderer/TyrannosaurusRenderer.java:37-59 | Wounds layer |
| XA117 | Render scale differs from model | Alio 0.7, Brachio 1.5; shadow 3/2/2/2/1/1/0.6 | AlioramusRenderer.java:43-45; BrachiosaurusRenderer.java:130-132 | |

## 11. Save data, sync, network, config

| # | Mechanic | Numbers and data | Where | Use |
|---|---|---|---|---|
| XA118 | Every synced value is saved, including animation timers | keys `Data<Name>` (Giga skin key `Skin`) | entity/GiganotosaurusEntity.java:687-1047; entity/TyrannosaurusEntity.java:693-918 | Do not copy: save state, not frames |
| XA119 | Cooldowns and maths live in persistentData as doubles | e.g. `TyranRoarCool`, `Rushing`, `GuardGauge`, `SitTime`, `A1/B1/G1`, `Tail1.0PosX`; `== Double.NaN` checks never true | procedures/TyranTickProcedure.java [proc] | Typed fields; use isNaN |
| XA120 | Player settings and input are one capability, resent whole | `ror:player_variables`: cameraDistance, showMountHealth, RorBar, cameraDistanceAddition, cameraYaxis, ScreenShakeValue 100, EnableRiderAttack, ApplyCameraZoomOut, RoarLocked, TankControl, WalkBackKeyPressed, RiderHeadControl, Move×4, WalkForwardOnly, ForwardOnly; copied on clone | network/RorModVariables.java:197-342 | Split input from settings |
| XA121 | World saved data | `ror_mapvars` (spinoSpawnCool, overworld), `ror_worldvars` (FirstGigaSpawn) | network/RorModVariables.java:159-420 | |
| XA122 | Keys send press and release with held milliseconds | type 0/1 + ms; C sink, Space rise, LCtrl run, W, S, A, D, G attack, R roar, Tab lock, Insert help; also run on the client | init/RorModKeyMappings.java:30-229; network/AttackMessage.java:23-57 | Hold-to-charge; don't trust client ms |
| XA123 | Held WASD sent as four booleans | PlayerInputMessage, id 100 | PlayerInputMessage.java; NetworkRegistryHandler.java:17 | Vanilla input already exists |
| XA124 | Client config is pushed to the server when it changes | compare 5 values each client tick, send on change | RorConfigSyncHandler.java; RorClientConfig.java | Cheap, but never sent on login if unchanged from defaults [inf] |
| XA125 | Client options | riderHeadControl true, walkForwardOnly false, screenShakeValue (0-100), enableRiderAttack true, applyCameraZoomOut true | RorClientConfig.java | Shake slider, forward-only toggle |
| XA126 | A common config is declared but never registered | cameraShakes, gigaSitTime 6000, gigaStandTime 6000; reader falls back to 6000 in try/catch | RaxioresConfig.java; procedures/GigaWildTIckProcedure.java:495-505 | Register configs |
| XA127 | Two channels for one mod; no packet direction checks | `ror:ror` and `ror:amarga_network`, protocol "1" | RorMod.java; RaxioresNetwork.java | Declare directions |
| XA128 | A packet can set any mob's target | UpdateTargetPacket: two UUIDs, reflective lookup | UpdateTargetPacket.java; RaxioresUtil.java (GET_ENTITY) | Do not copy [inf: exploitable if sent by client] |
| XA129 | Delayed actions queue | list of (ticks, runnable), decremented at server tick end; lambdas hold entities; lost on restart; ticks ≤0 never run [inf] | RorMod.java (queueServerWork) | Store a tick deadline |

## 12. GUI, HUD, commands, effects, items

| # | Mechanic | Numbers and data | Where | Use |
|---|---|---|---|---|
| XA130 | Riding shows a key-help panel per species with locked-action icons | 124×124 gradient bottom-left, lines every 10 px, `disabled.png` on roar when locked | client/screens/TyranControlOverlay.java:33-85; SpinoControlOverlay.java | Contextual control hints |
| XA131 | Hint to toggle the panel | text at (5, h−17) | client/screens/ControlShowHideOverlay.java:20-35 | |
| XA132 | A charge/guard bar next to the hotbar | 169×5, fill width = `RorBar`, at (w/2+9, h−35) | client/screens/WawOverlay.java:45-64 | One reusable mount gauge |
| XA133 | Flashbang whites out the screen and fades | alpha = clamp(duration/20, 0, 1) | client/screens/FlashBangGUIOverlay.java:36-39 | Stun feedback; add a photosensitivity option |
| XA134 | Flashbang also stops the victim turning | `turn_speed` −100 while active | potion/FlashBangMobEffect.java:12 | Stun that reads well |
| XA135 | Other effects | slow_turning ×(1−0.2) turn; jump_weakness −20% jump (milk); move_damage (totem, honey cure, logic in procedures); sauropod_essence marker | potion/*.java | Crippling hits |
| XA136 | Scent potion lures predators | 2500 ticks, amplifier 0-2; level III makes Giga target you, any level springs ambush | init/RorModPotions.java; entity/GiganotosaurusEntity.java:587-600 | Lure item |
| XA137 | Thrown flashbang | arrow entity, speed power×2; mob throw arc dy + 0.2·distance, speed 1, spread 12; `@OnlyIn` on the ItemSupplier interface strips it on server | entity/FlashBangBottleProjectileEntity.java:96-130 | |
| XA138 | Settings screen opened from the Controls menu | button 100×20 at (5,5); container menu with checkboxes, shake text box; pauses | mixins/VideoSettingsScreenMixin.java; client/gui/RorSettingScreen.java | Use a plain screen, no server menu |
| XA139 | Mount health bar can be hidden | cancel MOUNT_HEALTH when `showMountHealth` false | VanillaOverlayHider.java | |
| XA140 | Debug command forces actions on animals | `/dinoaction <targets> break_tree|moveable_roar|place_roar`; no permission requirement seen | command/DinoactionCommand.java:24-81 | Good test tool; gate by op |
| XA141 | Creative tabs: items added to vanilla tabs | OP tab needs permissions; Trex egg also in Combat | init/RorModTabs.java:20-112 | |
| XA142 | Items and blocks | taming potion, redwood salad, spizzano, T-rax burger, trike horn, thigh raw/cooked, spino sail raw/cooked, flashbang bottle + bacteria, mushrooms, redwood and palm wood sets, ferns | init/RorModItems.java; RorModBlocks.java | Reference only; no recipes or advancements in my scope |

## 13. Particles, sounds, CEM, geo

| # | Mechanic | Numbers and data | Where | Use |
|---|---|---|---|---|
| XA143 | Threat flash at the Trex fist | size ×10, 5 ticks, 6 frames, fullbright; fires once per change of a clip-driven counter | client/particle/TyrannosaurusThreatParticle.java:21-46; TyrannosaurusRenderer.java:79-92 | Keyframe-timed VFX |
| XA144 | Parry sparks on both sides | 8 frames in 7 ticks, ×2, spawned every frame while `JustParryTime`>0 | TyrannosaurusParryParticle.java; TyrannosaurusRenderer.java:94-117 | Spawn per tick, not per frame |
| XA145 | Other particles | parry_sub: 5-14 ticks, gravity .01, fullbright (registered); slash: 7-13 ticks, ×2.5; tameable: 11 ticks, 4 frames ×3 size | client/particle/*.java | "Ready to tame" marker |
| XA146 | A clip bone positions effects | clip `tyranno_particleAnimation.position` played at weight 1 moves helper bones | Modeltyranno.java; client/model/animations/tyranno_particleAnimation.java | Animator-authored locators |
| XA147 | Dust uses the block underfoot | BlockParticleOption(getBlockStateOn), 150 or 300 | entity/GiganotosaurusEntity.java:1275-1310 | Terrain-matched dust |
| XA148 | 77 sound events, mono files by species, with subtitles | pools: large_walk 8, huge_walk 5, amarga eat 6, alio circling 5; none streamed; id `entity.amargasaurus.` has an empty last part; two alio events have no subtitle | assets/ror/sounds.json | Shared walk pools by size class |
| XA149 | Loud events carry far | Giga ambush volume 5, hide 3, parry 2 | entity/GiganotosaurusEntity.java:683,1365 | Volume = range |
| XA150 | Stalking call only with a target | `alioramus.circling` (also used as death sound) | entity/AlioramusEntity.java | Audio warning |
| XA151 | An OptiFine Spino model adds lag to head and tail with expressions only | 64 parts, 43 expressions; formulas below; file name is not a vanilla entity so OptiFine would never load it [inf] | assets/ror/optifine/cem/modelspinosaurus.jem | Lag-chain formulas |
| XA152 | A GeckoLib Trex geo and 26 clips ship but no code uses GeckoLib | 43 bones, 68 cubes, 512×512; `not_sin*` pivot bones between every tail segment | assets/ror/geo/tyrannosaurus.geo.json; assets/ror/animations/ | Empty offset bones let code add rotation on top of clips |
| XA153 | Entity models are generated Java | Blockbench export: one field per bone, nested addOrReplaceChild boxes, 512 textures; setupAnim = reset all parts, lerp followers, play clips | client/model/*.java (223-670 lines) | |

## 14. Terrain, biome, structures, structure of code

| # | Mechanic | Numbers and data | Where | Use |
|---|---|---|---|---|
| XA154 | A rare redwood biome is injected in round patches | 4000-block Voronoi cells, warp x + sin(z·.015)·70 + sin(z·.06)·15 (z with cos x), radius 1000, y≥10, not within 100 of origin, continentalness ≥0 at centre and ±500; the rarity roll floorMod(h,100)<100 always passes | ACBiomeRarity.java; VoronoiGenerator.java | Region biomes without datapack noise |
| XA155 | A `Random` is allocated per cell per biome lookup | new Random in the noise path | VoronoiGenerator.java | Hash instead |
| XA156 | Biome forced by mixins | getNoiseBiome HEAD override; possibleBiomes RETURN adds it with a new HashSet each call, priority 10000 | mixins/BiomeSourceMixin.java; BiomeSourceListMixin.java | Cache the set; prefer Fabric/NeoForge APIs |
| XA157 | Shared static generator and seed | ACBiomeRarity fields | ACBiomeRarity.java | Do not copy: wrong across worlds [inf] |
| XA158 | Biome colour blending code that always returns white | 5×5 kernel .05/.1/.4/.1/.05, 4-block spacing | BiomeSampler.java; ACBiomeRegistry.java | Dead |
| XA159 | Chunk load "flattens" redwood ground, on every load | grid of 4, scan y 100→45, target 66+(h−66)·0.3 in 64..90, if off by ≥4 writes grass at target and dirt under it; logs/leaves skip | RedwoodTerrainModifier.java:20-93 | Do not copy: corrupts builds, floating blocks |
| XA160 | Datapack NBT structure feature | codec: structure, random_rotation, random_mirror, ignored_blocks, offset (≤48); flag 4 | world/features/StructureFeature.java; configurations/StructureFeatureConfiguration.java | Small reusable feature |
| XA161 | Code shape: logic in ~500 static procedures taking `Entity`, state in NBT strings and UUID strings, client classes referenced from shared code | RaxioresClientUtil static `Minecraft` field used by SmoothAnimationState.factor | SmoothAnimationState.java:36-39; RaxioresClientUtil.java | Do not copy |
| XA162 | Empty event classes | GigaRotMove, Yea | GigaRotMove.java; Yea.java | |
| XA163 | Spino and Trike sample the ground under left and right foot for stair poses that are never played | 2 points (±0.6 side, 1.3/0.2 forward), up to 5 blocks each, per frame; eased at partial·0.5 | client/model/Modelspino.java:517-568; client/model/Modeltrike.java:426-477 | Uneven-ground poses: do it per tick |
| XA164 | Local-space offset helper | (rotation, pos, left, up, forward) → world point | RaxioresUtil.java (getLookPos) | Handy for mouths, feet |

## How it works

**Capped turn with ramp (XA1, XA2).** State: ramp ∈ [0,1]. Each tick with a move order: ramp = min(1, ramp + 0.1); wanted = heading to the wanted point; limit = turnAttribute × speciesFactor × (0.1 + 0.9·ramp); yaw = yaw + clamp(wrap(wanted − yaw), −limit, limit); speed stays full. With no order: ramp falls 0.03 per tick.

**Additive follow poses (XA17, XA19, XA24).** Authoring: one clip per direction of bend whose keys are the full bend; weight negative mirrors it. Server: turns a yaw error or a trailing-point chain into an int (neck ±500, tail ±6000). Client: prev/current pair per value, lerp by partial tick, play the pose clip with weight = value × scale, on top of the gait clips. Empty pivot bones keep it separate from authored rotation.

**Tail rope (XA24).** Per joint keep a world point P, 3 blocks behind its head point H (first head = body, heading = body yaw; next head = previous point, heading = previous result). Straight point S = H − 3·forward(headAngle). Move P toward S by fraction `speed`. Measure the angle H→P against H→S, clamp to ±maxAngle, put P back at 3 blocks on that angle. result = heading P→H. apply = clamp(wrap(yaw(H−S) − result) × mult, ±maxRot). Order of tuning: loose tip = low speed.

**Neck lag (XA19).** e = clamp(wrap(wanted − bodyYaw)·1.5, ±180); a += (e − a)/5; b += (a − b)/10; near joint = clamp((a + 0.5·b)/180·500, ±500); far joint = clamp(b/180·500, ±500). Attack states set wanted = body = current yaw so the neck straightens. A rider's yaw replaces the path heading; with head control off, the last value is held.

**Crossfade (XA40).** Each state keeps factorOld, factor. Tick: factorOld = factor; factor += (on?1:0 − factor)·0.5. Render: weight = lerp(partial, factorOld, factor) × blend weight. The clip clock stops when the condition ends, so the outgoing pose is frozen while it fades.

**Gait blend (XA42, XA43).** See rows; all three clips run together, weights sum about 1 except near standstill.

**Turn in place (XA34, XA35).** Timer `PlaceTurnTime` and cooldown `PlaceTurnCool`. When the heading error is small, both clear. When it is large and cooldown allows, start a timed turn state (L or R by sign), during which the walk is held and a turn clip plays. The ridden form compares camera heading with body heading (over 25°) and rotates by at most the turn speed per tick.

**Stalk ring (XA82).** r = 2·targetWidth. If distance < min + r: retreat to a point away from the target; slow by turnSlow if already facing it, else 1.25×. Else if the target faces the mob: go to the nearer of the left/right points at behind + r; else go to target − look·(behind + r). Between distances A and B, speed alternates max and max·speedC every 40-100 ticks. Repath every 5 ticks.

**Grab escape (XA56).** Store last victim yaw and pitch. Each tick add the length of the change to a counter; past a random threshold the grip ends.

**Shake falloff (XA68).** s = 2I for d ≤ 5, else I·(1 − clamp((d−5)/(R−5),0,1)), 0 past R. total = Σs × userSetting. Camera offsets ease toward random values in ±total/2 degrees that change every 5 frames.

**OptiFine lag chain (XA151).** Variables persist between frames; `frame_time` is seconds. Target t = rot_y − All2.ry, unwrapped to within 180° of the current a; a += (t − a)·3·frame_time, then reset if outside 0..2π (`if a>2π 0; if a<0 2π`, a jump fault). A second copy a2 tracks rot_y + head_yaw and is used when limb_speed < 0.001. b follows a at rate 3; c follows b, d follows c, e follows d, f follows e at rate 10. Outputs, using moving (a,b,…) or standing (a2,b2,…) variants: whole body ry = a − (rot_y − All2.ry) + clamp(−0.5(a−b),±1); neck joints ry/rz = clamp(k·(a−b),±1) with k = 0.7, 0.6, 0.7 (rz), 0.7, 0.4 (rz), 0.7; tail 1 = clamp(−0.8(a−b),±1); tails 2-5 = −3(b−c), −4(c−d), −5(d−e), −6(e−f): growing gain toward the tip makes a whip.

## Keyframe classes and clip names (names only)

- alio_basic: idle scrach sniff roar rage_roar headshaking walking run rage_fw weak_bite powerful_bite placeturn_left placeturn_right swim
- alio_more: crouch_walking run2 rage_fw sit sit2 sitting break_forward break_backward break_right break_left
- alio_motions: neck_1 neck_2 tail_1..4 body_y_run body_y_walk neck_up neck_down
- alio_roar: scrach sniff roar rage_roar head_shake
- amarga (amargaAnimation): swim_fast run idle idle_flatwater eat bomb_left bomb_right walk swim walk_flatwater
- amarga_motion: neck_1..3 body_y_rot body_y_rot2 tail_1..4 land_idle
- brachio_basic: idle wave walk light
- brachio_more: angered angered2 idle_angry neck_swing stomp run
- brachio_motions: kill_rider walk_rot neck_y_rot(1..5) neck_x_rot tail_swing_right tail_swing_left place_turn_right place_turn_left place_turn_left_tail place_turn_right_tail talk swim
- giganoto_basic: walk roar roar2 bite idle run
- giganoto_grab: grab_charge grab gripping guillotine_grip drop gigachad gigachading guillotine hang hang_cut hang_forward hang_right hang_left hang_start
- giganoto_motions: neck_up neck_down idle2 idle3 idle4 walk_turn_right walk_turn_left chase neck_y neck_y2 tail1..4 run_turn_left run_turn_right
- giganoto_placeturn: place_turn_right place_turn_left place_turn_pos
- giganoto_sit: stand sit_idle ambush sit breath open_mouth close_mouth hide stomp_right stomp_left swim hide_y
- giganoto_walk_back: walk_back
- ladrostalker: sit siting drop stand sleep idle gripping gripping2 walk eat
- ladrostalker_more: bite kill run turn_r turn_l sleeping wake idle2 idle3 pickup
- spino_basic: down sit raise idle walk scent attack run
- spino_mace: mace mace_air mace_ground
- spino_more: place_turn_r place_turn_l eat roar2 roar_swim swim swim2 swim_idle roar walk_turn_right walk_turn_left slash_left slash_left2 slash_right slash_right2
- spino_motions: body_x_rot body_x_rot2 neck_x_rot_blocker swim_body_y_rot body_y_rot neck_y1 neck_y2 neck_y3 neck_y3_swim neck_y4 tail_y1..5 neck_x_up neck_x_down root_swim on_stair_left on_stair_right on_stair_high_left on_stair_high_right
- trike_basic: run idle shake bite block walk eat quick_turn swim
- trike_fight: parry fight_idle fight_walk fight_walk_front fight_walk_right fight_walk_left fight_walk_back
- trike_horn: normal broken
- trike_more: rush crash roar place_turn_right place_turn_left crouch_cancel crouch head_swing fight_attack
- trike_motions: neck_up neck_down neck_1 neck_2 tail_1 run_turn walk_turn
- trike_wrest: wrest wresting wrest_defence wrest_attack wrest_backward wrest_forward wrest_left wrest_right parry2
- tyranno_basic: idle walk swim roar bite place_turn_left place_turn_right run idle2
- tyranno_fight: crouch roar_fight fight_pose fight_idle blocked fight_walk fight_walk_right fight_walk_left fight_walk_forward fight_walk_backward crouch_cancel fight_bite fight_attack_turn_r fight_attack_turn_l fight_attack parry
- tyranno_motions: neck_1 neck_2 tail_1..4 body_y_rot neck_up neck_down
- tyranno_particle: position

## Faults not to copy

- Spino and Trike sample ground height under each foot every frame (up to 10 block reads) and ease stair/void values that no clip uses (Modelspino.java:517-568, Modeltrike.java:426-477). Symptom: wasted frame time, no foot placement. (XA163)
- Unchecked shortcut sweep (XA100): animals walk into walls on skipped path nodes.
- Terrain edit on chunk load (XA159) and Giga sand placing/destroying (XA92, XA93): player builds change.
- Per-frame entity scans for riders, grabs and shake (XA64, XA52, XA70): FPS falls in crowded areas.
- ~100 synced accessors per animal, all saved to NBT (XA47, XA118): packet and save bloat.
- Client-authoritative hitboxes (XA73) and target packet (XA128).
- Reflection on attribute limits (XA107) and `@Overwrite` on ModelPart (XA76): mod conflicts.
- Frame-rate dependent smoothing (XA33, XA67): motion differs between 30 and 144 FPS.
- Always-true and reversed-bound maths (XA20, XA21, XA95): behaviour silently missing.

## Ten strongest ideas

1. Capped turn with a 0.1/tick ramp, rate from an attribute. XA1 XA2 XA3
2. Neck, tail and roll bends as weighted one-pose additive clips driven by small synced ints. XA17
3. Rope-like tail joints: trailing points with per-joint max angle, speed and gain. XA24
4. Two-stage neck lag from one heading error, head leading the body. XA19
5. Fading animation states that freeze the outgoing pose. XA40
6. Gait blend table with a playback rate that rises less above the run point. XA42 XA43
7. Mouse-shake escape from a grab, plus the holder-gone auto release. XA56 XA55
8. Carried prey and riders drawn at animated bones. XA51 XA62
9. Turn-in-place with enter/leave hysteresis and attack-phase turn scaling. XA34 XA35
10. Turn-before-walk factor on land (full under 10°, stop above 60°). XA10
