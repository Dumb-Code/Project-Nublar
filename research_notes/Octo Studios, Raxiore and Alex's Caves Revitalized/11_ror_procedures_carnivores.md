# XB: Raxiores Of Raxiore 0.6, carnivore procedures (Tyrannosaurus, Giganotosaurus, Spinosaurus)

**Scope.** Every file in `net/mcreator/raxioresagain/procedures/` whose name contains Tyran/Tyranno, Giga/Giganoto or Spino (case-insensitive).
**Files.** 188 matching files (21,071 lines), all 188 read whole. Not read: none. The ticked list is at the end.
**Also read, outside the filename scope, only where a mechanic needed it:** hit-shape and helper procedures (Attackable, RideableDinoAttackCondition, MaxVector, UpperBodyDistance, SwingEnd, TailRot, BreakTree, Unstuck2, DamageAndDelayCounter, RexExplode and related), ShakeScreen and ShakerMob, BossTargeterGoal, parts of the three entity classes, RaxioresUtil.createBallWithStep, two entity tags.
**Citations.** Paths are relative to `S/ror_src/`. `TyranBite:41` means `net/mcreator/raxioresagain/procedures/TyranBiteProcedure.java:41`. `entity/`, `init/`, `potion/` are under `net/mcreator/raxioresagain/`.
**Names re-checked.** After the decompiled method names in `S/ror_src` were corrected, the Mth, entity, level and damage calls behind the formulas, conditions and numbers were grepped again and the rows updated. "pd" means the entity persistent data. [inf] marks inference.
**Memory used:** none.

## 1. Body stats and shared numbers

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| XB1 | T. rex body stats | HP 260, armour 6, attack 30, speed 0.3, follow 45, knockback resist 1.0, swim speed 5, step height 1.5, XP 3 | entity/TyrannosaurusEntity.java:1075-1081, :296 | Baseline numbers for a large theropod |
| XB2 | Giganotosaurus body stats | HP 240, armour 20, attack 30, speed 0.3, follow 64, knockback resist 1.0, swim 3, step 1.5, XP 5 | entity/GiganotosaurusEntity.java:1403-1409, :429 | Armour as the species difference |
| XB3 | Spinosaurus body stats | HP 210, armour 0, attack 11, speed 0.25, follow 90, knockback resist 1.0, swim 7, step 1.5, XP 10 | entity/SpinosaurusEntity.java:1190-1196, :389 | Low base hit, high damage from charged moves |
| XB4 | Turn rate is an entity attribute, so status effects can slow a dinosaur's turning | `ror:turn_speed`, default 360, range -360..360, synced; added to 7 dinosaurs; "slow turning" effect multiplies base by -0.2 per level | init/RorModAttributes.java:23, :30-41; potion/SlowTurningMobEffect.java:12 | Strong: a turn-rate attribute that wounds and grips can modify |
| XB5 | Ridden rex carries its rider high and forward | rider at y+4.4 and 1.5 blocks forward along body yaw | entity/TyrannosaurusEntity.java:1084-1093 | Simple seat offset; better to follow a bone |
| XB6 | Cactus cannot hurt the Giga; fall and drowning cannot hurt the Spino | damage-type checks in hurt | entity/GiganotosaurusEntity.java:624; entity/SpinosaurusEntity.java:629-634 | Per-species immunities |
| XB7 | Friendly fire rule for ridden and tame attacks | no hit on same scoreboard team unless that team allows friendly fire; a tame attacker never hits its owner or a same-owner tame; never itself | (helper) RideableDinoAttackCondition; TyranBite:105-336 | Needed for any large-area attack |

## 2. Rider input and on-screen hints

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| XB8 | Rider attack and roar keys give tap versus hold actions from one key | pd LeftClicked/RightClicked (bool), LeftHold/RightHold (ticks, +1 per player tick); tap = 1..5 ticks (some 1..10) then released | TyranTick:15-608; GigaTick:122-368; SpinosaurusTick:38-600 | Two keys cover 6+ moves |
| XB9 | Code zeroes the hold counter to consume a hold so it cannot fire twice | RightHold/LeftHold set to 0 after use | GigaTick:158, :202-203, :299, :319 | Keep: consume input on use |
| XB10 | Movement keys reach the server as four booleans plus option flags | capability MoveForward/Left/Right/Backward, RiderHeadControl, WalkForwardOnly, TankControl; pd Backward, VehicleRun, RisingPressed, SinkPressed, CanUseRoar | TyranCrouchTurn:27-303; GigaPlaceTurn; SpinoSwimControl; GigaTick:121 | Use vanilla input packets first |
| XB11 | Control hints appear only when the move is possible | overlay predicates per species and pose; text "overlay.x: <bound key> (overlay.hold ...)" built from the live key name | ShowTyranControl:10; ShowTyranCrouch; ShowTyranRush; ShowSpinoControl; ShowSpinoSlash; ShowSpinoAmbush | Good onboarding: show the real keybind |
| XB12 | Eight hint strings: crouch, rise, rush, roar (rex); roar, slash, ambush, bite (Spino) | text overlay per move | TyranCrouchControl:7; TyranRiseControl; TyranRushControl; TyranRoarControl; SpinoRoarControl; SpinoSlashControl; SpinoAmbushControl; SpinoBiteControl | One hint-provider list instead of 8 classes |

## 3. Spawning, variants, skins

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| XB13 | Rex spawns with fight meters and a colour variant | pd LungePatience 180, Patience 250, GuardGauge 300; roll 0..100: <=0.5 → variant 4, <=1.5 → 3, <=2.5 → 2, else 1 | TyranSpawn:9-26 | Rare morphs at 0.5 / 1 / 1% |
| XB14 | Rex skin chosen by synced variant | Variant <=1, 2, 3, >=4 pick skins 1-4 | TyranSkin1; TyranSkin2; TyranSkin3; TyranSkin4 | Poor fit: Nublar plans its own genetics layers |
| XB15 | Giga variants, two of them common | roll <=20 → 3, <=50 → 2, else 1 | GigaSpawn | Variant weights |
| XB16 | A Christmas Giga skin appears once per world in November | month == 11 or 12 (12 never happens; 11 is December if the month is 0-based [inf]) and 20 < roll <= 50; world flag FirstGigaSpawn set false | GigaSpawn | Seasonal skin; poor fit otherwise |
| XB17 | Name tag "gigachad" turns a Giga into a joke form with music | name or type "gigachad": 120-tick GigachadAnim, unmoveable, music volume 5, gigachad skin | GigaNameTag; GigachadAnim; Gigachading; GigaSkinGigachad | Easter egg; poor fit |
| XB18 | Giga has a second "snake" pattern layer on variant 1 | SkinType >= 1 selects Skin1Snake | GigaSkin1; GigaSkin1Snake; GigaSkin2; GigaSkin3; GigaSkinChristmas | Pattern as a separate layer from colour |
| XB19 | Natural Spino spawns are throttled by a world-wide counter | MapVariables.spinoSpawnCool must reach 70; natural non-baby spawns are discarded until then (keeps 1 in 71), then reset. The flag name says "controlled" but tests natural spawn | SpinoSpawn | Cheap rarity gate; spawn weights are cleaner |
| XB20 | Spino variant depends on biome | <3% → 3, <6 → 4, <7 → 6, else swamp → 5, <40 → 2, else 1 | SpinoSpawn | Biome-linked morphs |
| XB21 | A second Spino variant table also runs at spawn and disagrees | <1 → 4, <2 → 5, <2.5 → 7, swamp → 6, deep ocean → 2, warm/lukewarm/deep lukewarm ocean → 3, else 1 | SpinoSpawned; entity/SpinosaurusEntity.java:641 | Do not copy: one table only |
| XB22 | Spino draws a base layer and a swim layer by layer index | Layer==0 adult, Layer==1 swim overlay | SpinoAdult; SpinoSwimMod | Layered renderer switch |
| XB23 | Spino skin predicates | 8 predicates; Skin7 tests <= 7 so it overlaps skins 1-6 | SpinoSkin1..SpinoSkin8 | Fault to avoid |
| XB24 | Half of naturally spawned Gigas start buried as an ambush | NATURAL/PATROL spawn: 50% Hidden + Sitting + HidingAnim 100, SitCool -1200 | entity/GiganotosaurusEntity.java:633-646 | Strong: ambush predator found by surprise |

## 4. Animation control, pose channels and look

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| XB25 | Each clip has its own boolean predicate; vanilla AnimationState.updateWhen runs all of them each client tick | rex 17 states, Giga 29, Spino 14 updates per client tick | entity/TyrannosaurusEntity.java:982-998; entity/GiganotosaurusEntity.java:1089-1118; entity/SpinosaurusEntity.java:1095-1108 | Poor fit: GeckoLib controllers; do not poll all |
| XB26 | Server drives clips with countdown ints synced to the client; a clip plays while its counter is above 0 | BiteAnim, RoarAnim, ParryAnim, GrabAnim, DropAnim etc., minus 1 per server tick | TyranTick2:36-275; GigaTick2; SpinosaurusTickPart2 | Better: send one trigger, count on client |
| XB27 | Rex clip selection rules | Bite, Block (>1), Crouch, CrouchCancel (not crouching and CrouchAnim>0 and ParryAnim<=0), CrouchIdle, CrouchPose, FightBite, FightRoar, Idle, LittleBite, Parry, PlaceTurnL/R, Roar, Run, Walk, Swim | TyranBiteAnim, TyranBlockAnim, TyranCrouchAnim, TyranCrouchCancelAnim, TyranCrouchIdleAnim, TyranCrouchPose, TyranFightBiteAnim, TyranFightRoarAnim, TyranIdleAnim, TyranLittleBiteAnim, TyranParryAnim, TyranPlaceTurnLAnim, TyranPlaceTurnRAnim, TyranRoarAnim, TyranRunAnim, TyranWalkAnim, TyranSwimAnim | Checklist of clips a fighting theropod needs |
| XB28 | Giga clip selection rules | Ambush, Bite, Drop, GrabCharge, GrabPitch, Guillotine, HangCut, HangStart, Hanging, Hide, Idle, PlaceTurnL/R (side -1/1 and not unmoveable), Roar, Run, Show (hide reversed), ShowRoar (seated), Sit, SitIdle, Stand, StompL/R, Swim, Walk, WalkBack, WalkForward, Physical (not hanging), Gripping composite | GigaAmbushAnim, GigaBiteAnim, GigaDropAnim, GigaGrabChargeAnim, GigaGrabPitch, GigaGuillotineAnim, GigaHangCutAnim, GigaHangStartAnim, GigaHangingAnim, GigaHideAnim, GigaIdleAnim, GigaPlaceTurnLeftAnim, GigaPlaceTurnRightAnim, GigaRoarAnim, GigaRunAnim, GigaShowAnim, GigaShowRoarAnim, GigaSitAnim, GigaSitIdleAnim, GigaStandAnim, GigaStompLeftAnim, GigaStompRightAnim, GigaSwimAnim, GigaWalkAnim, GigaWalkBackAnim, GigaWalkForwardAnim, GigaPhysicalAnim, GigaGripping | Same checklist for grab moves and rest |
| XB29 | Spino clip selection rules | Attack, Idle, Left/Right turn, Mace, MaceAir, Roar, Roar2, Run, Slash left/right by SlashSide, SwimAnim, SwimIdle, Walk | SpinoAttackAnim, SpinoIdleAnim, SpinoLeftAnim, SpinoRightAnim, SpinoMaceAnim, SpinoMaceAirAnim, SpinoRoarAnim, SpinoRoar2Anim, SpinoRunAnim, SpinoSlashAnim, SpinoSlashLeftAnim, SpinoSlashRightAnim, SpinoSwimAnim, SpinoSwimIdleAnim, SpinoWalkAnim | Semi-aquatic clip list |
| XB30 | A Giga throw clip exists but can never play | ThrowAnim is counted down, never set | GigaThrowAnim; GigaTick2 | Fault: dead content |
| XB31 | Broken-guard rex can be shown through a separate predicate | visible and Broken | TyranShowDestroy | Visible injury state |
| XB32 | Head and neck lag behind the look target in a chain, so necks turn smoothly | target = clamp(1.5 x wrapped yaw error, ±180); A += (G-A)/5; B += (A-B)/10; synced C = clamp((A+B/2)/180x500, ±500), D = B/180x500 | TyranNeckRot | Strong: procedural neck turn over any clip |
| XB33 | Neck procedural turn freezes during heavy attacks so the clip owns the neck | frozen while parry, fight bite, gripping, unmoveable, hanging; rider key RiderHeadControl off holds the last value | TyranNeckRot | Essential gate for procedural layers |
| XB34 | Tail drags behind turns through virtual points that follow the head | per segment: aim 3 blocks behind along head angle, move by distance x speed, clamp angle, output = clamp(error x multiplier, ±max) | (helper) TailRot; TyranTailRot; GigaTailRot; SpinoTailRot | Strong: cheap tail physics |
| XB35 | Rex tail stiffness per segment, standing and crouched | standing (maxAngle, mult, maxRot, speed): (80,6000,70,.3), 2x(60,6000,50,.3), (70,6000,35,.15); crouched: (30,..,15,.5), 3x(20,..,15,.5) | TyranTailRot | Tune by pose |
| XB36 | Giga and Spino tail constants | Giga (65,6000,32,.1), (70,..,40,.2), 2x(90,..,40,.2); Spino (35,6000,40,.1), (40,..,40,.1), 3x(50,..,40,.1) | GigaTailRot; SpinoTailRot | Heavier tail = lower speed |
| XB37 | Body leans into turns, more when faster | turnSpeed = wrapped body yaw change (lowpass 0.3); I = clamp(clamp(turn,±2) x (walkSpeed x 4)^4 x 0.3, ±250), 0 crouched; Spino land x0.15, water lerp 0.1 x0.3 ±3; Giga E/F = clamp(turn x ±1600, 0..3000) when moving | TyranTailRot; SpinoTailRot; GigaTailRot | Strong: banking sells speed |
| XB38 | Rex head pitch follows the prey's height | A (up) or B (down) = min(dy/(horizDist+1) x 250, 250); zero when crouched | TyranWildPitch | Cheap aim blend |
| XB39 | Ridden head pitch follows where the rider looks | XRot <10°: A = min((pitch-10) x -6, 250); XRot >45° (Giga >35°): B = min((pitch-35) x 4, 250) (Giga (pitch-25) x 4); smoothing y += dy/3; frozen during attack and parry; RiderHeadControl off saves the value | TyranPitch | Rider aim also aims the bite (see XB71) |
| XB40 | Spino wild look-at picks something to watch | when its counter passes 10: scan box 16 for the nearest visible living thing (LOS, within 64); none: next scan in ~50..110 t (-100..-40); found: watch 100..300 t, next scan 200..500 t. Otherwise random glance ±90 for 40..300 t every ~100 t; none while turning | SpinoNeckRot:42-150 | Strong: idle aliveness |
| XB41 | Spino neck is a four-stage lag chain sent to four bone channels | A1→B1(/4)→C1(/9)→D1(/10), D2(/5); F = 0.6(1.5A1-1.2B1), E = (1.5B1-C1)/1.5, D = 0.7(C1-0.7D1)/1.5, C = 1.1(D2/3 - 0.01(B1+C1)); wild slew max 25°/t; pitch = clamp(dy/(d+1) x -250, ±250) | SpinoNeckRot:30-331 | S-curve neck for long-necked forms |
| XB42 | Each Spino neck value is synced twice, int and float | the float exists for smooth animation | SpinoNeckRot | Do not copy: compute on client |
| XB43 | Spino body pitches with its swim velocity and jump arc | idle → 0 (±15/t); moving: -300 x vy/(horiz x 15+1) x -8, x0.2, ±30/t; jumping from y change x70-50, ±120/t; clamp -270..250; bend channel H = (G-H2) x 8 (±250), H2 lerp 0.4; mace H1 = -H | SpinoWildPitch | Strong for any swimmer |
| XB44 | Walk blend direction while strafing is split into forward, right, left weights | J = cos x 250, K = max(0, sin x 250), L = max(0, -sin x 250); AI updates every 10 t | TyranCrouchTurn; TyranWildCrouchTurn | Directional walk blend from one angle |
| XB45 | Spino attack side picked from how the rider is turning | G1 >= 1 right, <= -1 left, else random | SpinosaurusTick:38-600 | Mirrored attacks feel intentional |
| XB46 | A hidden Giga fades through a synced value | B +10 per tick up to 2000, else 0 | GigaTick:399 | Cheap fade channel |

## 5. Movement, turning, footsteps, terrain

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| XB47 | Ridden large dinosaurs turn gradually, not instantly | step = yaw error/3 (Giga /10, place turn /2) clamped ±turn_speed; Spino x0.5 while running; rex x0.5 swim/run; Giga x0.7 swim; Spino frozen while jumping | SpinoTurn; GigaTurn | Core heavy-weight feel |
| XB48 | A large turn from standstill plays a turn-in-place clip | Giga: abs(rider yaw - body) > 25 after keys released, gamerule placeTurn (default true) | GigaTurn; GigaTick:105; init/RorModGameRules.java:14 | Strong: no foot sliding |
| XB49 | Ridden turn-in-place per species | anim flags when abs(step) >1 (rex/Spino), >2 (Giga), >3 (Spino wild); Spino x1.3, rex x1.4 (swim 0.6); Giga multipliers below; WalkForwardOnly option | SpinoPlaceTurn; GigaPlaceTurn; SpinoWildPlaceTurn | Thresholds stop anim flicker |
| XB50 | A Giga tracks the target quickly during bite wind-up and locks before the hit | turn multiplier x6 while BiteAnim >62, x1 while >50, 0 after (hit at tick 23 of 70); idle 1.7, swim 0.9 | TyranWildPlaceTurn:21-413; GigaPlaceTurn | Strong: fair, dodgeable attack |
| XB51 | Shared AI turning routine for five species | heading = target bearing unless fleeing (rex hp<60, panicking ceratops); Alioramus x1.8 with drift blend cos x 600 | TyranWildPlaceTurn:21-413 | One routine, per-species multipliers |
| XB52 | Ridden speed per species and medium | factor run/walk: Spino 1.15/0.55, rex 1.12/0.55, Giga 0.9/0.45; swim = swim_speed x 0.035; push multiplier water 0.17, ice (friction >0.6) 0.12, ground 0.47, air 0.15; rotation applied 1 t later | SpinoTurnWork:34-286 | Slippery ice for heavy animals |
| XB53 | WASD strafe while crouched keeps the body facing the rider's aim | MoveDirection ±45/±90/±135/180 from rider yaw; body step = error/3 clamp ±turn x5 (turn x0.1 during fight bite cooldown); push speed x0.15 ground, 0.05 else | TyranCrouchTurn:27-303 | Duel stance like a fighting game |
| XB54 | Walking or wandering only when free to | CanWalk and (not tame or rider is not owner) and standing/crouched as required; Giga also AttackCool==0, BiteAnim==0, not sitting; Spino chase also not Avoid | TyranCanWalk, TyranCanCrouchWalk, TyranCanWander, GigaCanWander, SpinoCanWalk, SpinoCanWander, SpinoCanChase | One "can move" predicate per species |
| XB55 | Rex footsteps match the clip and shake the camera | run (speed >0.9): steps at counter %25 = 3 and 15, volume 4, pitch .9..1.1; walk (>.05): %20 = 5, volume 3 (one step per 20 t); shake life 5, intensity 1, radius 32; only on ground; silent when crouched, turning, swimming | TyranWalk:26-240 | Use clip keyframe events instead of tick modulo |
| XB56 | Giga footsteps | run >0.6: %30 = 1 and 16, volume 4; walk >0.01: %20 = 2; shake (5,1,32) | GigaWalk | Same |
| XB57 | Spino footsteps | run >0.62: %25 = 12 and 24, volume 4; walk: %20 = 1, volume 3; shake (5,1,32) | SpinoWalk | Same |
| XB58 | Large dinosaurs flatten foliage as they move | server, gamerule mobGriefing, every 5 t; box width (int)(bbWidth+4), height (int)(bbHeight+2) from y-0.5; destroys logs, leaves, lily pads, no drops | (helper) BreakTree; TyranTick2:36-275; GigaTick2 | Tag-driven, grief-gated; must be enclosure-safe |
| XB59 | A second Spino tree breaker exists but is not called | perimeter scan height int(h+2), BreakCool -10, two identical branches | SpinoTreeBreak:21-170 | Fault: dead code |
| XB60 | Dinosaurs stuck against a block get nudged away | every 30 t: if block at side ±(width/2+0.01) is not air or water, push 0.01 away (W,E,N,S order) | (helper) Unstuck2; TyranWildTick; GigaWildTIck:649; SpinosaurusFIght | Cheap anti-suffocation |
| XB61 | Crouched rex pushes small entities out of its space softly | horizDist x 1.6 < sum of widths: push 0.3 x (1 - d/sum) outward; skips spectators | TyranTick2:153-182 | Soft collision for big bodies |

## 6. Swimming and water

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| XB62 | Big dinosaurs float with the head above water and climb out at banks | jaw height 2: every 16 t, if water at y+jaw-0.8 scan the four sides; a solid non-replaceable non-water block gives FloatTick 10; while FloatTick>0 push up 0.1; water at jaw+1.7 push +0.05; no water at jaw+1/+1.5 push -0.1 | TyranSwimming:13-135; SpinoFloat:13-172 | Strong: jaw-line buoyancy plus bank assist |
| XB63 | Spino buoyancy and states | jaw 1; water at y+jaw+2 → swimming; sink -0.06 when no water above and no dive; +0.01 when deeper; not swimming -0.07; Swim or SwimIdle by walk speed >0.1 | SpinoSwimming:30-288 | Semi-aquatic states |
| XB64 | Diving into water makes a splash and may chain a new jump | DiveTick = 15 x abs(vy), dived sound vol 3, fires an armed air strike, JumpCool -300..-60; fast entry (15vy < -5): 2/3 jump again at land target | SpinoSwimming:30-288 | Entry feedback scaled by speed |
| XB65 | Ridden Spino swims in 3D and can breach the surface | rising key near surface: JumpCharge +1 per tick while rising fast (y-VY >0.15); leaving water with charge >15: velocity = look x swim_speed x (0.015 + 0.002 x charge), sound vol 3, JumpTime 15 | SpinoSwimControl | Strong: charged breach |
| XB66 | Spino swim animation speed follows the move | channel R = 800 mace, 650 sprint, 350 else, +25 x JumpCharge | SpinoSwimControl; SpinoSwimAI | Drive clip speed from state |
| XB67 | Wild rex paddles to get out of long swims | after 100 t swimming with no target: every ~10 t cycle, move 15 blocks along a heading set once; stops when out | TyranTick2:224-275; GigaTick2 | Prevents drowning in place |
| XB68 | Wild Spino wanders while swimming | after 100 t; counter restarts at -200..-100 (cycle ~105..205 t), heading jitter ±45, aim point from a 50-block visual raycast; runs an invalid command each tick | SpinosaurusTickPart2:184-235 | Idea only; fault inside |
| XB69 | Leaving water or swimming forces the rex out of crouch | crouch cleared | TyranTick:15-608 | State sanity |

## 7. Tyrannosaurus attacks (tick by tick)

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| XB70 | Bite: telegraph 12 ticks, then a 5-tick active window | Attacking=31, BiteAnim=31, BiteCool=32; sound tyrannosaurus.bite vol 1.5 pitch 1.0..1.1; checks on ticks 12..16; damage x1 (30); recovery to tick 31 | TyranBite:41-57, :105-336 | Wind-up / active / recovery template |
| XB71 | Bite hits a small box at the jaws, not the whole front | cube side 2.0 at distance min(dist, 5+upper-body bonus) along body yaw + aim assist; height = eye + A/250x3 - B/250x4; search box half 12.5; line of sight; distSqr <=4096 | TyranBite:105-336 | Strong: hit point follows animation pose |
| XB72 | Each swing hits each victim once | victim UUIDs stored as pd "hit N", cleared when swing ticks reach 0 | TyranBite:105-336; (helper) SwingEnd | Use an in-memory set, not NBT |
| XB73 | Wild animals hit only their target; ridden ones hit everything non-allied | wild: target or its vehicle; ridden: all passing the friendly rule | TyranBite:105-336 | Fair: wild dinos do not splash bystanders |
| XB74 | Aim assist turns the hit point toward an upright target's thick part | offset = clamp(bearing to enemy - weapon yaw, ±abs(atan((UPL - cube)/reach))); only if target has upper body length UPL | (helper) MaxVector | Forgiving hits on long bodies |
| XB75 | Long animals are easier to reach along their length | extra reach = max(0, UPL x cos(clamp(relative bearing x targetWide, ±90))); Giga UPL 4 (0 while hanging) | (helper) UpperBodyDistance; GigaTick:378-380 | Strong: body-shape-aware reach |
| XB76 | Quick jab while crouched: fast, half damage | Attacking=20, BiteCool=21, weak_bite vol 2.0/1.2; one hit on tick 6; cube 3.0, reach 5+bonus, aim 2/5.5, damage x0.5; search box 45 | TyranLittleBite:43-310 | Light attack of the pair |
| XB77 | Lunge bite (charged): a leap, then a six-tick window | FightBiteAnim 36, cooldown 60, Rushing 35, GuardGauge refilled to 300; checks ticks 4..9; cube 2.0 at y+1, reach 5+bonus; damage x1.3 | TyranFightBite:35-301 | Heavy gap-closer |
| XB78 | Lunge movement: one impulse, then a driven run | while Rushing>33: push forward x speed x 8.0; after: velocity = forward x speed x 0.95 (not swimming); parry: look x speed x 1.12; counts down | TyranRush:13-128; TyranTick:146-185 | Root motion in code |
| XB79 | Parry: a head swipe that also knocks back | ParryAnim 30, Attacking 31; start tick 1 if QuickParry else 8; 6 checks; cube 7.0 at y+1, reach 3+bonus; damage x0.8; push 2.0 forward, 0.2 up; non-attackable entities get look x speed x 2.0; crouch and parry cooldowns 40..60; sound vol 2 x3 | TyrantParry:34-343 | Defensive move with crowd control |
| XB80 | Roar is a 91-tick performance with four shock pulses of growing size | t10 threat; t18 pulse(20 dmg, falloff 1.0, radius 32) + shake(5,3,64); t25 pulse(20,1.0); t37 pulse(30,0.7)+shake(8,5,64); t65 pulse(50,0.3)+explosion sound+shake(10,10,64); sounds at t33, 45, 54 | TyranRoar:24-560 | Strong: escalating sound, shake, particles, damage |
| XB81 | Roar damage falls off with distance and pushes | damage = base/(dist x falloff + 1); box half radius/2; if neither targets the other and dist<64, push out, y 0.1 | (helper) RexExplode | Area intimidation; drop the friendly damage |
| XB82 | Roar stages are cancelled if the roar is interrupted or the rex dies | each scheduled step re-checks roaring and alive (tick 37 sound block misses the alive check) | TyranRoar:24-560 | Always gate delayed effects |
| XB83 | Roar cooldown is random so roars stay rare | RoarCool -200; TyranRoarCool -1200..-200 | TyranRoar:24-30 | Cooldown jitter |
| XB84 | Roaring shows a particle wave that alternates | particle helper toggled at each pulse | TyranRoar:24-560 | Visible sound wave |
| XB85 | Crouched roar uses its own clip | FightRoarAnim 91 instead of RoarAnim | TyranRoar:24-560 | Pose-aware clips |

## 8. Guard, parry, stagger and the learning duel AI

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| XB86 | Crouch stance is a block stance for duels | hold right >5 t; CrouchAnim 31; Slowness while changing; standing again also 31 t; not while swimming or guard broken | TyranTick:15-608; TyranTick2:36-275 | Readable stance change |
| XB87 | Frontal melee against a crouched rex is blocked | attacker within ±45° of body yaw and CanBlock: damage cancelled, BlockAnim 11 | TyranHurt:24-683 | Facing matters in fights |
| XB88 | Projectiles can be blocked from the front | find owner's projectile within 5; crouched ±45°, standing ±15°; GuardGauge -= damage; sound blocked vol 2; LungeRange +0..2 | TyranHurt:24-683 | Guard vs ranged |
| XB89 | A guard meter drains and can break | GuardGauge max 300, +0.5/t standing; at 0: Broken, forced up; Broken clears above 100 | TyranTick:15-608, :523-537 | Strong: stamina-like fight resource |
| XB90 | Attacks and blocking are exclusive, except early attack ticks | no block while Attacking, except little-bite anim 1..10 and fight-bite anim 1..9; never during parry | TyranTick:15-608 | Cancel window concept |
| XB91 | Timed counter: a hit just after pressing parry is negated and answered at once | ParryJustTick2 = 3 and QuickParry 3 on input; hit inside window → ParryJustTick 3, damage cancelled, parry starts at tick 1 (JustParryTime 28) | TyranTick:15-608; TyranHurt:24-683; TyrantParry:34-343 | Skill moment for riders |
| XB92 | First ticks of a parry are invulnerable | ParryAnim >20 ignores damage | TyranHurt:24-683 | i-frames |
| XB93 | Being hit cancels a roar | FightRoarAnim, RoarAnim, Attacking = 0 | TyranHurt:24-683 | Interrupt reward |
| XB94 | Interrupting an attack makes the opponent more cautious | on interrupt: LungePatience +50..120 (lunge) else Patience +50..100; intended cap 700 applies only to the random part | TyranHurt:145-160 | Stagger changes AI timing |
| XB95 | The wild rex learns the attacker's hit rhythm and pre-empts it | pd AttackList of 3 damage/delay pairs (damage value identifies the attack); delay averaged toward shorter; beat = weighted last 3 intervals (3,2,1)/6 | TyranHurt:257-578; (helper) DamageAndDelayCounter | Strong: a boss that adapts to button-mashing |
| XB96 | A confidence score rises when the guess was right | JustParryCharge 0..150: +5..20 when within a random ±5..10 of the stored delay, else -0..1; instant parry if inside that window, random(0..charge)>20 and blocked | TyranHurt:350-390 | Difficulty grows with repetition |
| XB97 | Per-attack confidence schedules a predictive parry | ParryCharge<n> max 50: +10..25 exact, +5..15 within ±2, +1..5 else, -0.08 x error outside -4..+5; ParryDelay<n> = (2 x GTimer + old)/3; if random(0..charge)>40: ParryFuse = delay - 2..3, remember approach angle | TyranHurt:400-500 | Anticipation with error margin |
| XB98 | The predictive parry fires only if the attacker is where expected | at ParryFuse 1: target within ±(abs(angle)+60), within 6+width+0.8 UPL+jitter+2, facing within 35° | TyranDueliore:16-131 | Keeps prediction fair |
| XB99 | Aggression accelerates if nothing happens | every 80 t without contact: PatienceDrainAddition +3, Patience and LungePatience -= that (floor 0); reset on contact | TyranDueliore:16-131 | Strong: stops stand-offs |
| XB100 | The AI forgets the learned rhythm after a fight | no target: beat random 20..50; after 20 t of counter, AttackList etc wiped | TyranDueliore:16-131 | Bounded memory |
| XB101 | Parry is also used as a finisher stance against ceratopsians or when weak | target ceratops in panic, or hp<60 and hp+70 < target | TyranDueliore:16-131 | Matchup-specific moves |

## 9. Giganotosaurus bite, stomp, roar

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| XB102 | Giga bite: slow and heavy | AttackCool 72, BiteAnim/unmoveable/Attacking 70; bite sound three layers (vol 3,3,2) pitch .95..1.05; one hit tick 23; cube 5.0 at 6 blocks ahead, y+eye/5; damage x1 | GigaBite:32-203 | Long commitment, big reward |
| XB103 | Stomp: an answer to anything that gets behind or beside it | StompAnim/AttackCool 41, StompCool 120, side by view; hit tick 15; within cube 10: damage ATTACK/5 (6); cube 20: knockback 2.0 x (1-kb resist) horizontal, 0.5 up | GigaStomp:39-424 | Strong: anti-flank move |
| XB104 | Stomp throws up ground dust | tick 16: 300 loops x 2 block particles of the ground block, ±10 blocks (600 packets) | GigaStomp:166-205 | Use one client-side burst, not 600 packets |
| XB105 | Knockback reaches players by a token hit | players get 0.01 mob_attack_no_aggro to sync velocity; skips gripped prey and uninvolved wild Gigas | GigaStomp:258-267 | Workaround; use hurtMarked |
| XB106 | The AI stomps targets that are off-angle and close | angle outside ±40°, dist <7, stomp ready, not swimming | GigaWildTIck:324-406 | Simple positional rule |
| XB107 | Giga roar: standing or seated version, cancellable by tapping again | Roaring 91, RoarCool -100, seated/swimming → ShowRoar (can still move); five stacked sounds vol 4; rider tap while roaring sets RoarAnim 0 | GigaRoar:21-147; GigaTick:209-260 | Rider can cancel performance clips |
| XB108 | A bored Giga roars by itself | no target: RoarCool climbs to 400, roar, reset -100 | GigaWildTIck:413-456 | Ambient life |

## 10. Giganotosaurus grab, bite-and-hold, finisher

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| XB109 | Hold to charge a grab; release with attack to commit | right hold >5 starts; while charging >40 t GrabCharge climbs to 50; release with charge >30 and left click = hang attempt; Attacking 136; released early = cancelled | GigaGrabCharge:9-17; GigaTick:122-204; GigaTick2 | Charge meter with clear release |
| XB110 | Charge value drives the charge blend on screen | A = GrabCharge/50 x 1000 | GigaTick2 | HUD/clip from one number |
| XB111 | Prey size decides: carry it in the mouth, or bite and hang on | size = width x height x 3 compared with charge: small → mouth grab, big → hang; candidates width x own height >0.1 in cube 5 at 5 ahead | GigaGrab:28-280; GigaGrabWork; GigaWildGrabCheck | Strong: one rule, two behaviours |
| XB112 | Mouth grab: connects 3 ticks after the clip starts | GrabAnim/Attacking 41, delay 3; cube 6 at 4 ahead, y+eye/3; picks the largest free, unridden prey; sets Gripping and GrabTarget UUID | GigaGrab:154-164; GigaGrabWork:21-69 | Store target UUID |
| XB113 | Held prey is pinned to the mouth every tick | point = 7 ahead, eye x 0.5 (+ pitch terms that are always 0, see faults); players get velocity toward it, mobs are teleported and zeroed | GigaGrabTick:28-77 | Use a passenger on a mouth point instead |
| XB114 | A grabbed player escapes by shaking the mouse | GrabEscapeCharge += sqrt(dYaw²+dPitch²) each tick; threshold random 3000..7000 degrees; only when CanEscape (rider holds >1 t, or AI decides) | GigaGrabTick:97-120; GigaGrab:33 | Strong: input-based escape, no UI needed |
| XB115 | Held mobs thrash | random ±45 yaw, ±90 pitch while CanEscape; else forced to 0 | GigaGrabTick:121-170 | Cheap struggle motion |
| XB116 | Held prey changes the grip pose by its shape | tall prey (h>1.5w): GrabCharge = 15w, else 15wh | GigaGrabTick:88-93 | One blend for prey size |
| XB117 | Held prey with a vehicle or seat is dragged toward the mouth | with passenger push 0.1 x delta; else velocity = delta; flag GigaGripped | GigaGrabVehicleTick | Handles boats and mounts |
| XB118 | Gripped entities take no suffocation damage | GigaGripped cancels in_wall damage | (helper) DinosaurHurtProcedure.java:128-134 | Required for any grab |
| XB119 | A failsafe frees prey if the grabber vanishes | every LivingTickEvent: GigaGripped with no holding Giga in box 7.5 → clear | GigaGrabPreyCheck | Keep the idea, check only flagged entities |
| XB120 | Drop: release on tick 10 of a 31-tick clip | DropAnim/Attacking 31; prey teleported back to the Giga position if it is inside a wall; flags cleared; charge decays 0.2 per tick | GigaDrop:30-61; GigaTick2:217-239 | Safe release position |
| XB121 | Finisher: a five-times hit on held prey | left hold >60 t (AI after 65 t of holding): AttackCool/anim 56, Attacking 70; tick 18: cube 7 at 5 ahead, damage x5 (150), release at y+0.1 | GigaGuillotine:32-144; GigaTick:310-320; GigaWildTIck:283-290 | Strong: hold-then-execute |
| XB122 | Bite-and-hold on large prey: the two animals drag and turn each other | HangStartAnim 25, unmoveable 100 at start, mouth 6 x 0.7 ahead, grip distance from prey width x 0.7; prey must stay in box 32 | GigaGrab:165-280; GigaHangTick:25-304 | Strong: signature big-vs-big fight |
| XB123 | While holding on, damage and bleeding tick on | every 16 t damage ATTACK/6 (5); every 21 t "move damage" +100 t duration (cap 6000), level +1 (or 60 t level 1) | GigaHangTick:46-92 | Damage over time with escalation |
| XB124 | The mouth stays locked on the joint by moving the attacker | joint = prey pos + dir(prey yaw + joint offset) x distance; attacker turns at turn_speed x0.5, step = error/30; pushed by (joint - mouth) x 1 | GigaHangTick:128-185; GigaHangTurn | Constraint without teleport |
| XB125 | The hold breaks if the joint drifts | offset >1 block in x or z, or height difference >4 after the start clip | GigaHangTick:104-126 | Natural break condition |
| XB126 | Held prey can barely turn or walk | prey gets slow turning 5 t level 1 and Slowness II 5 t; holder CanWalk false, unmoveable 10 | GigaHangTick:95-100 | Refresh short effects each tick |
| XB127 | Rider circles the prey while holding on | left/right keys rotate grip angle 1°/t within ±45° | GigaHangTick:25-304 | Player agency during hold |
| XB128 | Both animals' walk blends during the hold | V/T/U = cos/sin x 500 x min(1, walk speed x 10) | GigaHangTick; GigaHangWalk | Strafe blend for grapples |
| XB129 | Tear off: end the hold with a wound | left hold >20 t, or 400 t of holding (auto): damage x1, "move damage" x1.5 duration (cap 6000) level +5 (or 1200 t level 5), cooldown -400..-60, clip 21 t | GigaHangCut; GigaTick:292-305; GigaWildTIck:200-216 | Lasting injury as payoff |
| XB130 | The AI ends a hold sooner when its attention moves | hang target no longer main target: charge floor 360 (ends in about 20 t) | GigaWildTIck:212-213 | Threat switching |
| XB131 | Grab cooldown is charged up, not down | GigaGrabCool negative then climbs to 10 (-136 after AI charge, -100 after attempt) | GigaTick2; GigaWildTIck:258, :371 | Single counter for cooldown |
| XB132 | AI attack choice with a target | angle ±35 and grab ready: charged grab (box (20+w)/2); else angle ±90: bite (box (8+w)/2 and line of sight); while charging, test grab every 6th tick | GigaWildTIck:249-406 | Utility by angle and range |

## 11. Spinosaurus land and water combat

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| XB133 | Spino bite: short and quick | Attacking 11 ridden / max(11, rand 1..20) wild; checks ticks 4..7; /playsound bite vol 2 pitch .8..1.1; cube 2.0; damage x1 (11) | SpinoAttack:26-563 | Jittered recovery breaks rhythm |
| XB134 | Turning the neck sideways shortens the bite | reach = 6 - min(abs(neck yaw),90)/120 x 3 (6 → 3.75) | SpinoAttack:26-563 | Strong: reach follows pose |
| XB135 | Ridden quick bite | AttackCool resets to 0, Attacking 10, same checks | SpinoAttack2 | Responsive rider attack |
| XB136 | Early bite press is buffered and fired when free | SpinoBiteCommand=1 if Attacking <=10 and AttackCool >=1; also chains out of a rush when Attacking <=15 | SpinosaurusTick:38-600 | Strong: input buffering |
| XB137 | Claw slash: long active window, charged by running | AttackCool 16, Attacking 40, Rushing 30, 13 checks ticks 12..24; yaw ±50° by side; reach 3.5..4+bonus, cube 3.5 at y+2; damage 2 x ATK + ATK x ClawCharge x 0.003 (up to 5 x), charge spent on hit | SpinoSlash:33-340 | Momentum-charged attack |
| XB138 | Sprinting charges the claws | ClawCharge +5/t to 1000 while running (10 s) | SpinoWalk | Strong: gameplay loop run → strike |
| XB139 | Running slash gets a short dash | Rushing 15..30, SlashCool -100..40 | SpinoJustRun:16-17 | Randomised dash length |
| XB140 | Rush movement locks the heading | yaw = RushDirect (1 t late); land velocity = forward x speed x 1.15; water forward x 1.5; breach wind-up: look x swim_speed x (0.015+0.001 charge) | SpinoRush | Committed charge |
| XB141 | Breach ambush from water: a charged leap ending in a strike | wind-up: MaceTime = swim_speed x (0.015+0.001 charge) x 20; Rushing = charge+60, Attacking = charge+61, SlashCool = -(charge+61) | SpinoMace | Signature aquatic ambush |
| XB142 | Air strike at the end of the leap | MaceAir 20 t, AttackCool/Attacking 21, checks ticks 3..17; tame cube 6 at 2 ahead, wild cube 5 at 4; damage 1.5 ATK + 0.001 ATK x claw + 0.12 ATK x jump charge | SpinoMaceAir | Charge scales damage |
| XB143 | AI fires the air strike when the target enters the arc, or if it overshot | target in cube 6 at 2 ahead, or angle >±90 and dist >5 | SpinoWildMaceAirCheck; SpinoSwimAI:38-566 | Whiff handling |
| XB144 | Spino avoids fights it will lose | score = hp/enemy attack - enemy hp/own attack <0: AvoidCool+1, >60 toggle avoid; counter restarts 40..50 when avoid starts, 0..50 when it ends | (helper) GetHitToKill; SpinosaurusFIght:43-90 | Strong: time-to-kill threat estimate |
| XB145 | Spino warns before it fights | RoarCool >=60, facing ±10°, range random 10..30 (or <20): new target → Slowness VI 20 t + roar; known target beyond 15 → second roar | SpinosaurusFIght:230-280 | Warning before aggression |
| XB146 | Land slash choice | angle <25+5 x targetWidth, 3+w < d < 15+w, running: 1/3 chance to skip (cooldown 40..50), side by angle ±8 else random | SpinosaurusFIght:330-360 | Randomised skip hides the pattern |
| XB147 | Bite choice land and water | water: height within ±3, d<10+w; land: y ±5, d<10+w, AttackCool >=11 | SpinosaurusFIght:43-521 | Range gates |
| XB148 | Water ambush choice | facing ±10, SlashCool >=60, AttackCool >=11, JumpCharge >10, swimming, within box 25 with sight → breach | SpinosaurusFIght:43-521 | Conditions for a set piece |
| XB149 | Wild Spino hunts in water by diving out of sight, then surfacing under the prey | dive time 80..200 t (if ambush ready) else 20..60; next dive = that + 60..150/180 (no target 10..100 / +80..300); needs dist x1.7 < follow range, target height <20; sprint unless close (w/1.5+3) or angle >±25; 2/3 (3/4 in one branch) jump chance if pitch > -20° | SpinoSwimAI:75-190, :485-520 | Strong: aquatic predator rhythm |
| XB150 | Water prey selection | target in water; not same species, turtle, dolphin, squid, glow squid; not both under 1x1; not same-owner tames | SpinoWaterHuntGoal; entity/SpinosaurusEntity.java:560-585 | Tag-based prey list is better |
| XB151 | A hit on a diving Spino makes it surface | melee or player attack sets SpinoDownTick 0 | SpinoRoarCancel | Counterplay |
| XB152 | A Spino roar can be interrupted only late | cancel if Roar and Roaring <25, or Roar2 and Attacking <25 (after 35 of 60 t) | SpinoRoarCancel | Partial super-armour |
| XB153 | Spino roar timings | roar 60 t: shakes (10,3,64) at t10..40, intensity 2 at t50, t60; RoarCool -400..-100; second roar: intensity 2 then 1, cooldown -1000..-100 | SpinoRoar:26-346; SpinoRoar2 | Two roar strengths |
| XB154 | Ridden roar gives an immediate big shake | life 45, intensity 5, radius 50, then the stages; moveable version intensity 2/1 | SpinoRoarControlled; SpinoRoar2Controlled | Instant response to the key press |
| XB155 | Riding roar dispatch goes through commands | right hold >5 → "dinoaction @s moveable_roar" in water, "place_roar" on land; tap → moveable | SpinosaurusTick:38-600 | Do not copy: call methods |
| XB156 | Spino ambience | ambient cooldown -1200..-600 t, swim sound vol 10 pitch .5..0.8 (plus land vol 1.5) | SpinosaurusTick:80-180 | Sparse deep ambience |

## 12. Wild AI, targeting, warnings

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| XB157 | Fight spacing: circle, close in or back off | dist >12+w: heading -45..45; <5+w: 90..270; else -120..120; hold 40..80 t, next 40..180 | TyranWildTick:90-106 | Strong: circling duels |
| XB158 | Wild rex chooses to guard | vs calm ceratops (hp>=60 or >= target) or when hp < half vs others, within width+16: crouch; cooldown 100..200 | TyranWildTick:150-160 | Self-preservation stance |
| XB159 | Weak rex flees from stronger prey | hp<60 and weaker: flee heading; avoid goal at speed 1.45 from chasers in ceratops tag with max hp >=60 within 50 | TyranAvoid; entity/TyrannosaurusEntity.java:362-425 | Retreat on low health |
| XB160 | Turn-in-place scheduling with rest periods | abs angle <10 reset, cool 60..100; <15 and dist <4: 100..160; <90: 60..160 + 30..70; large: 100..160 + 20..50; no target: time 60..160 or 100..160 with cool 100..250, window 25/5 | TyranWildTick:260-355; GigaWildTIck:90-168 | Stops constant pivoting |
| XB161 | A first sighting triggers a roar warning | new target UUID, angle ±15, roar ready: Slowness II 90 t, cooldown -600..-100; else RoarCool >=60 and target not within box 6.5 → roar, cooldown -300..100 | TyranWildTick:385-410 | Strong: warning before attack |
| XB162 | Lunge is chosen by patience and learned rhythm | dist <6+w+0.8UPL+jitter(-1..2), ready, (delay >40 or beat window and cooldown <=0), angle ±5; then cooldown = LungePatience ±30% | TyranWildTick:460-480 | Cooldowns with variance |
| XB163 | Jab and standing bite choice | jab: dist <5+w+0.8UPL+1..4, cooldown Patience ±30%; standing bite: target within box (13+w)/2 with sight | TyranWildTick:510-590 | Range bands per move |
| XB164 | Low-health wild predators show tameable particles | hp < max/5 and wild: 3 particles, spread width/2, y+3..5 | TyranWildTick:600-640; SpinosaurusFIght:490-530 | Strong: visible window for capture |
| XB165 | Big rex will go after bigger prey only when healthy | hunt big if hp >40; ceratopsians only if hp >=100; retaliation on ceratops only if hp >=60 | TyranHuntBig; entity/TyrannosaurusEntity.java:446-578 | Health-gated boldness |
| XB166 | Big predators switch targets toward who hurts them | switch chance = damage x chance-per-damage (rex 1.0, others 0.05), at most once per 15..30 t; keeps valid targets; can alert same-species neighbours | BossTargeterGoal.java:105-121; entity/TyrannosaurusEntity.java:446; entity/SpinosaurusEntity.java:503 | Good threat logic |
| XB167 | Rex and Spino are natural enemies | cross-species nearest-target goals, skipping same-owner tames | entity/TyrannosaurusEntity.java:484-513; entity/SpinosaurusEntity.java:527-556 | Predator rivalry |
| XB168 | Giga only hunts victims marked by a sauropod effect | target needs "sauropod essence" level >=3 (amplifier >=2); not while hidden; tempted by beef | entity/GiganotosaurusEntity.java:567-605 | Lure-based aggression |

## 13. Rest, ambush burying, hunger, feeding, taming

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| XB169 | Idle Giga lies down after a long quiet time and stands when disturbed | SitCool counts up past config gigaSitTime 6000 → sit, then SitCool = -400 (the code asks for -400..-1200 but the bounds are reversed); stands on target or SitTime >= gigaStandTime 6000; busy states reset SitCool to -100 | GigaWildTIck:181-197, :495-601; RaxioresConfig.java:21-22 | Rest cycle with config |
| XB170 | Sit and stand are full clips that lock movement | sit 51 t, stand 81 t, unmoveable for the same time, sounds vol 3 | GigaSit:24-57; GigaStand | Lock movement through transitions |
| XB171 | Lying on sand, the Giga buries itself and waits | sitting on sand over solid ground: Hidden, HidingAnim 100, hide sound vol 3; entity event 99 and a growing shell of real blocks (scale 8 - anim/10, height 2.5) from the ground block. Desert worldgen: 50% start buried (scale 7 → -1.5, step 0.5) | GigaWildTIck:518-565; RaxioresUtil.java:53-73; entity/GiganotosaurusEntity.java:653-680, :1083-1087 | Ambush, but render the mound, do not place blocks |
| XB172 | A buried Giga erupts in a spreading sand wave | ring radius +0.1/t up to 10, destroys sand 4 high without drops | (entity) entity/GiganotosaurusEntity.java:1152-1186 | Reveal effect; visual-only version |
| XB173 | Water delays resting | when due to sit in water, SitCool = -200 (asked -200..-1200, reversed bounds) | GigaWildTIck:597 | Sensible rest rule |
| XB174 | No hunger, thirst, sleep need or carcass feeding in these procedures | only sit/hide timers | all 188 files | Gap Nublar can fill |
| XB175 | Healing by hand-feeding | rex: cooked beef heals its food value; Spino: salmon or cod heals 3 | entity/TyrannosaurusEntity.java:932-937; entity/SpinosaurusEntity.java:1038-1046 | Feed to heal |
| XB176 | Taming by a special food only when badly hurt | rex: "spizzano" item when hp < max/5; Spino: burger item, same rule; creative potion always; tame = full heal | entity/TyrannosaurusEntity.java:926-965; entity/SpinosaurusEntity.java:1030-1070 | Capture after weakening |
| XB177 | Owner right-click mounts | tame, owner, not already riding | entity/TyrannosaurusEntity.java:941-943 | Standard |

## 14. Screen shake, sound, particles (feedback)

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| XB178 | Screen shake is carried by a short-lived invisible entity | ShakerMob with radius, intensity, maxLifeTime; discards itself at end of life | ShakerMobOnEntityTickUpdateProcedure.java:8-30; TyranWalk; TyranRoar | Poor fit: send a small packet instead |
| XB179 | Shake strength falls off with distance and stacks between sources | within 5 blocks 2 x intensity; else intensity x (1 - (d-5)/(radius-5)); summed; times player option ScreenShakeValue/100 | (helper) ShakeScreenProcedure.java:55-95 | Strong: falloff curve plus player slider |
| XB180 | Shake moves yaw, pitch and roll toward a new random offset and eases | new target every 5 frames, range ±intensity/2, lerp 0.15; release lerp 0.1 to zero below 0.005 | ShakeScreenProcedure.java:90-130 | Make it time-based |
| XB181 | A rider does not feel their own mount's footsteps | tamed shaker is ignored by its owner's camera | ShakeScreenProcedure.java:60; TyranWalk | Good comfort rule |
| XB182 | Loudness by layering copies of one sound | bite x3 (vol 3,3,2), Giga roar x5 (vol 4), parry x3 | GigaBite:50-98; GigaRoar; TyrantParry | Make one louder asset instead |
| XB183 | Distance reach through volume | volumes 4..10 carry 64..160 blocks (16 x volume) [inf] | TyranRoar; SpinosaurusTick | Big animals heard far off |
| XB184 | Pitch jitter on every call | about ±5..15% | all sound calls | Keep |
| XB185 | Sound ids used | ror:entity.tyrannosaurus.bite / weak_bite / rush_bite / threat / threat_loud / threat2 / threat_expload / blocked; ror:entity.giganoto.bite, .hide; ror:entity.spino.bite, .roar, .dived, .jump, .dive_attack; ror:entity.large_walk | TyranBite; TyranRoar; GigaBite; SpinoSwimming | Sound list checklist |

## 15. Effects, data, performance, structure

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| XB186 | Custom wound effect from grabs slows movement and stacks | "move damage" duration and level rise, cap 6000 t | GigaHangCut; GigaHangTick:63-92 | Injury system |
| XB187 | Short Slowness refreshed every tick freezes a body during clips | Slowness VI or X for 1 t | TyranTick2; GigaWildTIck:607; SpinosaurusTickPart2 | Better: stop the navigation |
| XB188 | Server delayed tasks sequence attacks and roars | RorMod.queueServerWork(n ticks, lambda) | TyranBite:105; TyranRoar; GigaGrab:164 | Use a per-entity timeline, not a global queue |
| XB189 | State lives in synced data ints and persistent data doubles | pd keys: GuardGauge, Patience, LungePatience, AttackList, GTimer, GDelayTimer, GBeat, GSave0..2, ParryCharge<n>, ParryDelay<n>, ParryFuse, TargetParryRot, ClawCharge, JumpCharge, SlashCool, AttackCool, RoarCool, SitCool, SitTime, GrabEscapeCharge, GigaGripped, Hang_*, Tail<n>.0PosX/PosZ/Result/Apply | TyranHurt; TyranDueliore; GigaHangTick; TailRot | List of state a fight system needs |
| XB190 | One master tick per species calls the sub-systems | master → rider or wild branch → swim, walk, neck, tail, tick2, swing end | TyranTick:15-608; GigaTick:16-425; SpinosaurusTick:38-600 | Use components, not 600-line files |
| XB191 | Gamerules and config switch griefing and turning | placeTurn, mobGriefing, gigaSitTime, gigaStandTime | init/RorModGameRules.java:14; RaxioresConfig.java:21-22 | Expose tuning |
| XB192 | Ridden variants share helpers | VehiclePitch, TankControlWork called from ticks | SpinosaurusTick; GigaTick:117 | Shared ride code |

## How it works

**Attack timeline (all melee).** State: `Attacking` (ticks busy), a clip counter, a cooldown, `swingTick`, a victim list. Start: set counters, play sound, schedule one check per active tick (rex bite: ticks 12..16). Each check: skip if dead; compute the weapon point; gather entities in a coarse box; filter by line of sight, not already listed, allied rules, and intersection with a small cube at the weapon point; hurt; list the UUID. When `swingTick` reaches 0, clear the list.

**Weapon point.** `yaw = bodyYaw + assist`, `dist = min(distanceToTarget, reach + upperBodyBonus)`, `pos = self + dir(yaw) * dist`, `y = eye + A/250*up - B/250*down` where A and B are the synced head-up and head-down pose values, so the hit cube goes where the head visibly is. `assist = clamp(wrap(bearing - yaw), ±atan((UPL - cube)/reach))`. `bonus = max(0, UPL*cos(clamp(relBearing*targetWide, ±90°)))`.

**Chain smoothing for necks.** Each tick: `goal = clamp(1.5*wrap(desired - body), ±180)`; `a += (goal-a)/5`; `b += (a-b)/10`; output channels mix a and b. Longer chains add stages with divisors 4, 9, 10, so each neck section arrives later.

**Tail follower.** Per segment keep a virtual point. Target = head position minus 3 blocks along the head yaw. Move the point toward the target by `distance * speed`. Clamp its angle to ±maxAngle from straight behind, put it back at 3 blocks from the head. Segment output = `clamp(wrap(targetYaw - pointYaw) * multiplier, ±maxRot)`. The next segment starts from the previous point.

**Jaw-line buoyancy.** `jaw` = species height of the head above the feet. Water at `y + jaw + 1.7`: push up 0.05. No water at `y + jaw + 1..1.5`: push down 0.1. Every 16 ticks, if water is at `y + jaw - 0.8`, scan the columns around the body; a solid block there sets `FloatTick = 10`, and while that is positive push up 0.1, which lifts the animal over the bank.

**Roar shock pulse.** For each living thing within half the radius: `damage = base / (distance*falloff + 1)`; if neither side targets the other, add an outward push that weakens with distance. Bigger falloff number = weaker at range. Pulses get larger and reach further as the roar goes on.

**Rhythm learning (rex).** On each hit: `interval = GTimer`, `GTimer = 0`. Attack identity = damage value. Keep the last 3 (damage, expected interval) pairs. On a repeat, blend the stored interval toward the observed one, taking the smaller. Beat = `(3*i0 + 2*i1 + i2)/6`. Each pattern has a confidence 0..50 that rises when the prediction was close and falls when wrong. When a random draw below the confidence passes 40, start a fuse of `predicted - 2..3` ticks. When the fuse ends, parry only if the attacker stands near the recorded angle, in range and facing the rex. A separate global confidence (0..150) can grant an instant counter.

**Patience.** Two counters set the gap between attacks (`Patience` for jabs, `LungePatience` for lunges; next cooldown = value ±30%). Every 80 ticks of no contact both drop by a step that grows by 3 each time. Interrupting the rex adds 50..120.

**Spino threat estimate.** `score = myHP/theirAttack - theirHP/myAttack`. Negative means the fight is losing. Count up while negative; past 60 flip between fight and avoid and restart the counter at a random value.

**Grab decision.** Charge while the key is held (max 50). `bulk = width*height*3` of the prey. Bulk below charge: mouth grab, prey is carried. Bulk above charge (and charge >30): bite-and-hold. Mouth grab holds the prey at a fixed point ahead of the head; escape = total look rotation above a random 3000..7000 degrees.

**Bite-and-hold constraint.** Joint = point on the prey at `preyYaw + offset`, distance `prey width*0.7`. Mouth = point 6 ahead of the holder. Each tick the holder rotates slowly toward the joint (error/30, limited) and moves by `joint - mouth`, so the mouth stays on the joint while the prey moves. Release on large drift, height difference, death, or the tear-off move.

**Camera shake.** Sum over sources in radius: full double strength within 5 blocks, linear fade to 0 at the radius. Multiply by the player's slider. Every few frames pick a new random offset of that size and lerp the current offset toward it; ease back to zero when no source remains.

## Faults not to copy

| # | Fault and in-game symptom | Where (file:line) |
|---|---|---|
| XB193 | NaN guards written as `x == Double.NaN` / `!=`, always false / true: a NaN angle is never caught | TyranTick:15-608; SpinoNeckRot |
| XB194 | Victim lists and combat state written to persistent data every swing; saved to disk, wasteful | TyranBite:105-336 |
| XB195 | Hit checks search boxes far larger than the reach (12.5, 35, 45) and sort by distance on every active tick: lag with many mobs | TyranLittleBite:43-310; TyranFightBite:35-301 |
| XB196 | Delayed attack tasks do not check interruption: a cancelled bite can still deal damage | TyranBite:105-336; GigaBite:123-203 |
| XB197 | Sounds called more than once per action stack and clip | TyranBite:41-57; GigaBite:50-98 |
| XB198 | Footsteps timed by tick modulo, not clip keyframes: feet and sound drift apart | TyranWalk:26-240 |
| XB199 | Rex walk gives one footstep per 20 ticks for a biped that lands twice per cycle [inf] | TyranWalk:26-240 |
| XB200 | One invisible mob entity (category MONSTER) spawned per footstep and roar step for shake: entity churn | TyranWalk; init/RorModEntities.java:31-37 |
| XB201 | Camera shake scans a 100-block box and sorts all entities every frame: client frame drops | ShakeScreenProcedure.java:55-65 |
| XB202 | Shake changes target every 5 frames: speed depends on frame rate | ShakeScreenProcedure.java:90-100 |
| XB203 | Shake strength jumps from 1x to 2x when crossing 5 blocks | ShakeScreenProcedure.java:75-85 |
| XB204 | Combat timers as synced data counted down per tick: constant network traffic | TyranTick2:36-275; GigaTick2 |
| XB205 | Buried ambush places real blocks and ignores mobGriefing: permanent terrain damage | GigaWildTIck:551-564; entity/GiganotosaurusEntity.java:653-680 |
| XB206 | Random ranges written with reversed bounds: `Mth.nextInt` then returns the first number every time, so sit and glance delays never vary | GigaWildTIck:593, :597; SpinoNeckRot:91, :142 |
| XB207 | 600 particle packets per stomp | GigaStomp:166-205 |
| XB208 | Grab candidate search keeps the farthest, not the nearest (comparison reversed) | GigaGrab:50-153 |
| XB209 | Held-prey pitch reads the rex class on a Giga, so the offset is always 0 | GigaGrabTick:33-46 |
| XB210 | Guillotine loops 100 inventory slots to add a 1-tick shield cooldown, on a test that needs a Player: dead code | GigaGuillotine:54-78 |
| XB211 | A LivingTickEvent hook runs for every living entity to free grabbed prey | GigaGrabPreyCheck |
| XB212 | Sit procedure runs the meaningless command "2" | GigaSit:24-30 |
| XB213 | Invalid command run every tick while a Spino auto-swims: log spam, cost | SpinosaurusTickPart2 |
| XB214 | Sounds and actions dispatched by building command strings | SpinoAttack:26-563; SpinosaurusTick |
| XB215 | Air-strike charge is reset inside the hit loop, so later ticks hit weaker; hit counter incremented twice per victim; duplicate test uses a flag never set | SpinoMaceAir:125, :160, :177, :212 |
| XB216 | Two spawn procedures assign Spino variants with different odds | SpinoSpawn; SpinoSpawned |
| XB217 | Global spawn counter shared by all players and dimensions: one area can starve another | SpinoSpawn |
| XB218 | Christmas skin test uses month 12, which does not exist in a 0-based calendar [inf] | GigaSpawn |
| XB219 | Patience cap applied to the random bonus only, so patience grows without limit: rex attacks less and less in long fights | TyranHurt:150-155 |
| XB220 | Neck channel clamp typo (Trike branch) gives a constant 500: neck stuck turned | TyranNeckRot |
| XB221 | Some Spino neck channels have only a lower clamp | SpinoNeckRot:30-331 |
| XB222 | Roar knockback divides x by 40 and z by 75: push direction is skewed | (helper) RexExplode |
| XB223 | Strafe key branch order makes left+right together inconsistent | TyranCrouchTurn:27-303 |
| XB224 | Clearing the grab target checks the rex class inside Giga code (copy and paste) | GigaWildTIck |
| XB225 | Master ticks of 400-600 lines with repeated casts: hard to change | TyranTick; GigaTick; SpinosaurusTick |
| XB226 | Client runs every animation predicate every tick for every dinosaur | entity/GiganotosaurusEntity.java:1089-1118 |

## The ten strongest ideas

1. Hit cube placed where the posed head is, with aim assist and body-length reach (XB71, XB74, XB75, XB134).
2. Fast tracking in wind-up, then a locked heading before the hit, so attacks are dodgeable (XB50).
3. Adaptive duel AI: learns hit rhythm, predicts with error, parries only if the attacker is where expected (XB95).
4. Guard meter, frontal block and just-timed counter for rider and AI (XB89, XB87, XB91).
5. One size rule picks carry-in-mouth or bite-and-hold, with mouse-shake escape and a finisher (XB111, XB114, XB121).
6. Bite-and-hold joint constraint where two large animals drag and turn each other (XB122).
7. Warnings before violence: first-sight roar, intimidation range, escalating roar pulses with shake (XB145, XB80).
8. Time-to-kill threat estimate decides avoid versus fight, plus patience that shrinks during stand-offs (XB144, XB99).
9. Procedural neck, tail and lean layers that freeze during heavy attacks (XB32, XB34).
10. Momentum resources: run to charge claws, charge a breach strike, dive-and-surface hunting (XB138, XB142, XB149).

## Files read (188 of 188, all ticked)

Each name below is `<name>Procedure.java`.

**Giga (65):** [x] GigaAmbushAnim, [x] GigaBiteAnim, [x] GigaBite, [x] GigaCanWander, [x] GigaDropAnim, [x] GigaDrop, [x] GigaGrabChargeAnim, [x] GigaGrabCharge, [x] GigaGrabPitch, [x] GigaGrabPreyCheck, [x] GigaGrab, [x] GigaGrabTick, [x] GigaGrabVehicleTick, [x] GigaGrabWork, [x] GigaGripping, [x] GigaGuillotineAnim, [x] GigaGuillotine, [x] GigaHangCutAnim, [x] GigaHangCut, [x] GigaHangStartAnim, [x] GigaHangTick, [x] GigaHangTurn, [x] GigaHangWalk, [x] GigaHangingAnim, [x] GigaHideAnim, [x] GigaIdleAnim, [x] GigaNameTag, [x] GigaPhysicalAnim, [x] GigaPlaceTurnLeftAnim, [x] GigaPlaceTurn, [x] GigaPlaceTurnRightAnim, [x] GigaRoarAnim, [x] GigaRoar, [x] GigaRunAnim, [x] GigaShowAnim, [x] GigaShowRoarAnim, [x] GigaSitAnim, [x] GigaSitIdleAnim, [x] GigaSit, [x] GigaSkin1, [x] GigaSkin1Snake, [x] GigaSkin2, [x] GigaSkin3, [x] GigaSkinChristmas, [x] GigaSkinGigachad, [x] GigaSpawn, [x] GigaStandAnim, [x] GigaStand, [x] GigaStompLeftAnim, [x] GigaStomp, [x] GigaStompRightAnim, [x] GigaSwimAnim, [x] GigaTailRot, [x] GigaThrowAnim, [x] GigaTick2, [x] GigaTick, [x] GigaTurn, [x] GigaWalkAnim, [x] GigaWalkBackAnim, [x] GigaWalkForwardAnim, [x] GigaWalk, [x] GigaWildGrabCheck, [x] GigaWildTIck, [x] GigachadAnim, [x] Gigachading

**Other names containing a species (6):** [x] ShowSpinoAmbush, [x] ShowSpinoControl, [x] ShowSpinoSlash, [x] ShowTyranControl, [x] ShowTyranCrouch, [x] ShowTyranRush

**Spino (65):** [x] SpinoAdult, [x] SpinoAmbushControl, [x] SpinoAttack2, [x] SpinoAttackAnim, [x] SpinoAttack, [x] SpinoBiteControl, [x] SpinoCanChase, [x] SpinoCanHunt, [x] SpinoCanWalk, [x] SpinoCanWander, [x] SpinoFloat, [x] SpinoIdleAnim, [x] SpinoJustRun, [x] SpinoLeftAnim, [x] SpinoMaceAirAnim, [x] SpinoMaceAir, [x] SpinoMaceAnim, [x] SpinoMace, [x] SpinoNeckRot, [x] SpinoPlaceTurn, [x] SpinoRightAnim, [x] SpinoRoar2Anim, [x] SpinoRoar2Controlled, [x] SpinoRoar2, [x] SpinoRoarAnim, [x] SpinoRoarCancel, [x] SpinoRoarControl, [x] SpinoRoarControlled, [x] SpinoRoar, [x] SpinoRunAnim, [x] SpinoRush, [x] SpinoSkin1, [x] SpinoSkin2, [x] SpinoSkin3, [x] SpinoSkin4, [x] SpinoSkin5, [x] SpinoSkin6, [x] SpinoSkin7, [x] SpinoSkin8, [x] SpinoSlashAnim, [x] SpinoSlashControl, [x] SpinoSlashLeftAnim, [x] SpinoSlash, [x] SpinoSlashRightAnim, [x] SpinoSpawn, [x] SpinoSpawned, [x] SpinoSwimAI, [x] SpinoSwimAnim, [x] SpinoSwimControl, [x] SpinoSwimIdleAnim, [x] SpinoSwimMod, [x] SpinoSwimming, [x] SpinoTailRot, [x] SpinoTreeBreak, [x] SpinoTurn, [x] SpinoTurnWork, [x] SpinoWalkAnim, [x] SpinoWalk, [x] SpinoWaterHuntGoal, [x] SpinoWildMaceAirCheck, [x] SpinoWildPitch, [x] SpinoWildPlaceTurn, [x] SpinosaurusFIght, [x] SpinosaurusTickPart2, [x] SpinosaurusTick

**Tyran (52):** [x] TyranAvoid, [x] TyranBiteAnim, [x] TyranBite, [x] TyranBlockAnim, [x] TyranCanCrouchWalk, [x] TyranCanWalk, [x] TyranCanWander, [x] TyranCrouchAnim, [x] TyranCrouchCancelAnim, [x] TyranCrouchControl, [x] TyranCrouchIdleAnim, [x] TyranCrouchPose, [x] TyranCrouchTurn, [x] TyranDueliore, [x] TyranFightBiteAnim, [x] TyranFightBite, [x] TyranFightRoarAnim, [x] TyranHuntBig, [x] TyranHurt, [x] TyranIdleAnim, [x] TyranLittleBiteAnim, [x] TyranLittleBite, [x] TyranNeckRot, [x] TyranParryAnim, [x] TyranPitch, [x] TyranPlaceTurnLAnim, [x] TyranPlaceTurnRAnim, [x] TyranRiseControl, [x] TyranRoarAnim, [x] TyranRoarControl, [x] TyranRoar, [x] TyranRunAnim, [x] TyranRushControl, [x] TyranRush, [x] TyranShowDestroy, [x] TyranSkin1, [x] TyranSkin2, [x] TyranSkin3, [x] TyranSkin4, [x] TyranSpawn, [x] TyranSwimAnim, [x] TyranSwimming, [x] TyranTailRot, [x] TyranTick2, [x] TyranTick, [x] TyranWalkAnim, [x] TyranWalk, [x] TyranWildCrouchTurn, [x] TyranWildPitch, [x] TyranWildPlaceTurn, [x] TyranWildTick, [x] TyrantParry
