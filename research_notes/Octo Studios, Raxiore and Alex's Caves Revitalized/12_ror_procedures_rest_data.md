# Raxiores Of Raxiore 0.6: non-theropod procedures, blocks, items and data (XC)

Source: Forge 1.20.1 (MCreator), decompiled. Scope: every file in `ror_src/net/mcreator/raxioresagain/procedures` whose name does not contain tyran, giga, giganoto or spino; all of `block/` and `item/`; all of `ror_jar/data`.

- Files read: 313 procedures, 37 block classes, 18 item classes, 174 data files (structures parsed from NBT and listed by size, not by block position). Also read: `world/features/StructureFeature.java` and the `RorMod.java` work queue.
- Files not read: none.
- Method: the procedures are repetitive MCreator output, so they were read with a script that collapses the boilerplate; line numbers in this note are from the real source files.
- Names re-checked: after the decompiler's method names were fixed (Mth, entity, level, damage calls), the formulas, conditions and numbers were checked again against the fixed files and corrected.
- Some event-hook procedures concern Rex, Giga or Spino (damage hooks, riding, shake); they are in scope by file name, so they are listed.

Cites: `Name:line` = `net/mcreator/raxioresagain/procedures/NameProcedure.java`; `B/Name` = `.../block/Name.java`; `I/Name` = `.../item/Name.java`; `data/...` is relative to `ror_jar/`; `RorMod` = `.../RorMod.java`. [inf] = inference. ATK = attack damage attribute. t = ticks. "box N" = a search box extending N blocks each way.

## The repeated boilerplate, once

Every procedure is a static `execute(world, x, y, z, entity)` that null-checks, then reads and writes synced data or persistent data one key at a time behind an `instanceof` cast per access, plays sounds through a client/server branch, searches entities with a sorted stream, and schedules damage with `queueServerWork`. Predicate procedures (clip and goal gates) are the same shape returning one boolean.

## Shared frameworks and conventions

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| XC1 | Per-mob state is kept twice: synced entity data (client animation) and string-keyed persistent data; timers are decremented by hand every tick in one big per-species tick procedure | keys such as BiteCool, JebCool, LungeCool, Attacking, Rushing, PlaceAnimTime; doubles | TrikeTick:119,437; AlioTick:40 | poor fit as is (brain memories with expiry and attachments do this typed), but it lists every timer a fighting dino needs |
| XC2 | Delayed hit frames: an attack starts the clip, then queues closures on a global server queue that deal damage N ticks later | queue counts down once per server tick; not saved, not cancelled if the attacker dies or is stunned [inf] | RorMod:70,82; TrikeBite:93 | use the timing tables, but drive them from the entity's own saved attack clock |
| XC3 | Hit test is one axis-aligned cube in front of the attacker (distance clamped between a minimum and reach + target front length, at a set height); hit if the target's box intersects | cube side, height, reach are per-attack arguments; direction = body-yaw vector + aim-assist angle | Attackable:12,15; MaxVector:21 | simple, tunable per attack as data |
| XC4 | Body-length-aware reach: each species stores a front length and a width factor; reach grows by front length x cos(bearing from target to attacker x factor), so long bodies can be hit from nose distance | front length: Spino 3.5, Rex 4, Giga 4, Trike 4.5, Alio 2; factor 3, 2, 2, 2, 1; Trike wrestle spacing 1.4 | UpperBodyDistance:19,25; SetDefaultTurnSpeed:41 | strong: cheap oriented reach without multipart hitboxes |
| XC5 | Melee aim assist: the hit cube may swing toward the target by at most the angle the target's front length subtends at that reach | bound = abs(atan((targetFront - cube)/reach)) in degrees; addition = relative bearing clamped to it | MaxVector:21 | strong: fewer near-misses on big animals, dodging still works |
| XC6 | Multi-tick attacks hit each entity once: hit UUIDs are stored as hit 1..n strings with a HitList count and cleared when the swing ends | clears when swingTick 0 and HitList > 0 | SwingEnd:9; CeratopsLunge:65 | keep the rule, store a transient UUID set |
| XC7 | Victim search for every attack: all entities in a box around the hit point, sorted by distance, then filtered to living, line of sight, within 64 blocks | distSq <= 4096; all inflate() numbers in this mod are box half-sizes, not radii | CeratopsLunge:139,146 | filter order is sound; drop the sort |
| XC8 | One friendly-fire gate for dino and rider attacks | no hit on same scoreboard team (unless team allows friendly fire), own owner, same owner's pets, or self | RideableDinoAttackCondition:18,74 | strong: one shared predicate |
| XC9 | One incoming-damage hook cancels or edits hits for parry, block, team and rider rules | rider punching from a mount is cancelled unless config allows | DinosaurHurt:67,80 | one hook per rule family, not one mega method |
| XC10 | Turn speed is a custom attribute set at spawn and reused by every turn routine | deg/tick: Trike 4, Alio 10, Amarga 4, Brachio 1.5, Rex 4, Spino 5, Giga 2 | SetDefaultTurnSpeed:36,86 | strong: turn rate as species data |
| XC11 | Species body constants are re-written on every level join, so old saves pick up new tuning | front length, width factor, wrestle spacing | SetDefaultTurnSpeed:24,41 | keep tuning in data, not copied into entity NBT |
| XC12 | Shared helpers: flat and 3D distance, wrapped bearing of a target relative to body yaw | wrap -180..180; used for every angle gate | GetPlaceTurnChecker:12; DistanceXZ:10; GetDistance:11; Distance:12; ViewPointX:11; ViewPointZ:11 | one tested math helper |
| XC13 | Text parser extracts the n-th damage/delay pair from a comma string | returns the string Nan when absent | DamageAndDelayCounter:15 | poor fit: use a small record list |

## Damage, status effects, riding damage

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| XC14 | Shield-blocking the big slash still slows the blocker | slowness + slow_turning amp 4 for damage-many ticks | DinosaurHurt:201 | strong: blocking is not free against giants |
| XC15 | Giga bite applies bleed-while-moving; stomp applies slow, slow-turn and no-jump | bite: MOVE_DAMAGE 1200 t amp 2; stomp: slow turning 100 amp 4, slowness 100 amp 5, jump weakness 100 amp 5 | DinosaurHurt:213,231 | strong status vocabulary for big predators |
| XC16 | Unblocked parry hit from a Rex staggers: slow, weak, can't turn, body spun away for 40 t | slowness 60 amp 4, slow turning 60 amp 4, weakness 60 amp 5, StunRotTick 40, attacker's rush cleared | DinosaurHurt:257,264 | strong stagger feedback |
| XC17 | Unblocked Trike counter staggers 35 t; a blocked one still staggers in a wrestle parry window | parry clock > 40: amp 4/4/5 + stun 40; blocked in wrestle window: amp 3 + stun; blocked branch uses -90 x atan2 where the other uses -180 (bug) | DinosaurHurt:240,312 | strong: parry windows readable from the clip |
| XC18 | An animal held in jaws cannot suffocate in walls | cancels IN_WALL damage while gripped | CancelGrippedMobDamage:23 | needed for any grab/carry mechanic |
| XC19 | Stagger is shown by rotating the victim's body toward a stored direction | yaw moves by delta/10 per tick for 40 t; hook runs on every living entity every tick | StunRotTick:28,16 | cheap hit reaction with no clip; register only on affected mobs |
| XC20 | Jump-weakness effect shortens jumps | upward velocity -20 percent per amplifier level | StunJump:35 | good: effect that also works on players |
| XC21 | MOVE_DAMAGE bleed hurts only while you keep moving | adds (speed/base speed) x0.5 per tick moving; above 20 deals magic damage min(ratio x0.5, 1) x (amp+1) x0.5 | MoveDamageTick:13,42; MoveDamageStarted:8 | strong: flee and bleed, or hold your ground |
| XC22 | Honey bottle cures the bleed | drinking removes MOVE_DAMAGE | HealEffect:30 | good cheap counter-item |
| XC23 | Idle big dinos heal slowly | +1 HP every 40 t with no target: Giga, Rex, Spino, Trike | DinosaurNaturalHeal:37 | good; gate on fed/rested |
| XC24 | Taming raises Spino max health and fully heals | +60 max health | DinoTamed:35 | good tame reward |
| XC25 | Damage aimed at a rider goes to the mount; reduced against sauropods | rider mob-attack damage redirected for Spino, Rex, Giga; reduction = dmg x (1 - resistance/25) | DinoTanking:51,39; SauropodResistence:17 | strong: rider cannot be sniped off |
| XC26 | A Spino that is hit copies its target id into synced data | runs on every attack event; despite its name it blocks no placement | NoPlaceAttack:30 | client needs the target for head tracking; sync on target change instead |
| XC27 | Tamed dinos can tell that a target is another pet of the same owner | predicate used to reject that target | TameMobTargetor:13,18 | required hardening |
| XC28 | Leash ambush: a target within 6 that a player holds on a lead tames the predator to that player and takes 100 damage | 6 blocks, 100 damage | AmbushDamage:37 | taming-by-bait idea; numbers poor fit |
| XC29 | When a Trike dies, a Rex that was fighting it nearby heals | +120 HP, box half-size 22.5 | TrikeDeath:26 | good: eating the kill restores predators |
| XC30 | Heavy bites put a blocking shield on cooldown | 140 t; loops 100 inventory slots | ShieldCool:51,38 | good rule; call the item cooldown only |
| XC31 | Every finished attack writes CanAttack = 0 | one-line flag reset | AttackEnded:25 | poor fit: phase comes from the attack clock |
| XC32 | Random ranges with swapped bounds give a constant (vanilla nextInt returns min when min >= max) | Brachi tail cooldown rand(-20,-200) always -20; Ladro sit cooldown rand(-100,-600) always -100; neck watch cooldowns rand(-2,-100) and rand(-100,-400) always -2 and -100 | BrachTick:78; LadroStand:35; SetDinosaurNeckRot:94,145 | fault: symptom is clockwork timing where variety was meant |

## Triceratops: identity and attacks

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| XC33 | Every Trike rolls a personality that changes how it fights: guard pool, fear threshold, judgement, parry precision, patience, lunge patience, impulsiveness | GuardGauge 500, Scare rand(-15,4), Judge rand(0,50), ParryAccuracy rand(2,15), Patience rand(0,100), LungePatience rand(0,100), Sudden rand(0,70) | TrikeSpawned:12,18 | very strong: behaviour genes that can be inherited |
| XC34 | Skin variant is a synced integer checked by the render predicate | variant <= 1 is skin 1 | TrikeSkin1:8 | genetics skin hook only |
| XC35 | Short bite | 25 t clip, 26 t cooldown, hit at t=9: current target only, cube 3 at height +2, reach 5 + front length, damage ATK/2; trigger dist < 15; Rex bite sound played twice (vol 2 and 1.2, pitch 0.9-1.1) | TrikeBite:38,93 | timeline |
| XC36 | Head swing (side gore) | 20 t clip, 21 t cooldown, hit at t=6, height 2, range 4, max vector 4.5, ATK/2; ridden: hits every non-friendly, wild: target only | CeratopsJeb:40,107 | timeline for a horn sweep |
| XC37 | Two horned animals swinging into each other lock into a wrestle instead of damaging | target is a ceratops (not Rex), attacking and its swing cooldown > 10 | CeratopsJeb:207,40 | very strong: clash = two attack windows overlapping |
| XC38 | The swing learns its real range: a hit widens the trigger distance, a miss shrinks it by judgement | hit: max((measured + current)/2 + 0.6, vector/2); miss: -Judge x 0.01, floor vector/2; start 10 + target width | CeratopsJeb:194,329 | very strong: self-calibrating attack range for any body size |
| XC39 | Horn lunge | 44 t clip, 84 t cooldown, rush 14 t, hit window t=5..18, reach 3, vector 5.5, cube max(1, 1.8), ATK x1.5 once per entity; skips same type and pet-vs-pet unless already fighting | CeratopsLunge:40,97 | strong moving hit window |
| XC40 | Lunge into a lunging rival starts a wrestle | rival lunge clock > 20 | CeratopsLunge:259,48 | strong herd-duel trigger |
| XC41 | Lunge range learns like the swing | hit: max(vector/2, (dist + range)/2 + 0.4); miss at t=20: -Judge x 0.02; start 12 + target width | CeratopsLunge:125,126 | same technique as XC38 |
| XC42 | Guard-stance brain picks lunge, swing, wrestle push or parry from ranges, cooldowns, a rhythm clock and personality | lunge: bearing < 10, idle, dist < LungeRange, cooldown 0; swing: dist < JebRange, cooldown 0; random cooldown max(0, patience + rand(+-Sudden)) | CeratopsCrouchTick:93,130 | strong: utility chooser with per-animal jitter |
| XC43 | Wrestle push is chosen when off cooldown | cooldown rand(10,60) | CeratopsCrouchTick:152 | duel loop |
| XC44 | Armed parry fires when its fuse reaches 1 and the foe is in the facing window and close | window +-(abs(target rotation)+60), dist < width+10, bearing < 35; opens a 10 t parry window | CeratopsCrouchTick:173,76 | strong anticipatory counter |
| XC45 | After arming a parry the animal may be forced to stand | condition 30 > rand(0, ParryAccuracy) with accuracy 2-15 (+ learning) is effectively always true [inf] | CeratopsCrouchTick:178 | fault to note |
| XC46 | Frontal guard: player/mob hits from the front arc drain a guard pool instead of health | arc +-45 deg, pool 500; blocked hit cancelled, pool -= damage, block sound thrice (vol 2, 2, 1), block clip 11 t | CeratopsHurt:91,40 | very strong: guard bar for armoured herbivores |
| XC47 | A hit inside the just-parry window is nullified and marked | just-parry ticks > 0 cancels; parry clock > 30 is immune | CeratopsHurt:120,544 | rewards timing on both sides |
| XC48 | Getting hit teaches: judgement, lunge range and patience change with each hit | every hit Judge +0.005; unblocked +0.01; hit during own lunge LungePatience +dmg x0.01, Patience +dmg x0.005; during swing Patience +dmg x0.01; blocked LungeRange += rand(0, max(100-Judge,0)) x0.05, Patience -= (maxHP x0.1 - dmg) x0.0002 (lunge x0.0005) | CeratopsHurt:73,106 | strong: veterans fight differently |
| XC49 | Rhythm learning: the animal times gaps between the attacker's hits, remembers up to three damage signatures, and arms a parry for the predicted next hit | see How it works B | CeratopsHurt:194,233,296 | very strong: punishes metronome clicking |
| XC50 | Spinning parry sweep | 60 t clip, guard reset to 300; t=0..5: cube 5, height +1, ATK/3 once, push 1 + 0.2 up, own rush turns at target; repeat contacts pushed by look x1; t=23: cube 6, reach 3, ATK x1.5; t=37: ATK/3, knockback 2 + 0.2 up | TrikeParry:44,94,337 | strong multi-phase timeline |
| XC51 | Knockback meant to fall with knockback resistance is constant for resist <= 1: 2 (parry) or 3 (charge) | strength = a - 3 x max(resist, 1): max where min was meant | TrikeParry:436; TrikeCrash:119 | fault |
| XC52 | Wrestle counter | 45 t clip, rush 20, guard 300, 6 hit ticks, ATK x1.0 | TrikeWrestParry:44,95 | timeline |
| XC53 | Rex counter-sweep (shared ceratops parry helper) | clip 30 t, locked 31 t, cooldown rand(100,400), 6 hit ticks from t=1 (just-parry, window flag 28 t) or t=8; cube 5 at height +1, reach up to 3 + front length, ATK x0.8 once, push 2 + 0.2 up; other contacts shoved along look x speed x2 | CeratopsParry:60,142,149,243 | strong: perfect timing makes the counter come out faster |
| XC54 | Attack root motion is scripted per clip phase in server velocity, with an optional quick turn of the rush direction | parry clock > 45 0.6x speed, 39-41 2.0x, 22-24 1.0x, < 24 0.1x; quick turn > 10 t 0.6x; else 0.6x along yaw, ground only; turn <= TURN_SPEED x2.25/tick | CeratopsRush:27,51 | strong: phase-to-speed table keeps feet matching the clip |
| XC55 | Charge builds speed while running, then gores what it meets | +1 per tick above walk speed 0.5 else reset; speed effect amp round(min(t,60) x0.05) (0..3); hit cube 5 two ahead, height +2, ATK x1.0, knockback yaw +-45, 0.1 up; on the target: slowness 60 amp 4, 40 t recovery, guard stance | TrikeCrash:181; TrikeTick:536 | very strong: momentum-gated charge with recovery |
| XC56 | A missed charge drops into guard to turn round | dist < 15 and bearing > 90: guard 30 t | TrikeCrash:169 | good: no pinwheeling after a miss |
| XC57 | Wrestle lock: both animals store each other and play a start clip | mutual flag + partner UUID, start 10 t | CeratopsWrestStart:12,29 | strong duel |
| XC58 | While locked they face and keep a fixed head-to-head spacing | spacing = own width x1.4 + other width x1.4; corrected when error > 0.3 by push of error x -0.1 | CeratopsWrestTurn:17,28 | strong: cheap pair lock without joints |
| XC59 | The lock breaks when partners separate or stop reciprocating | within 12.5; on break swing and lunge cooldown 20 | TrikeTick:293,339 | needed exit rule |
| XC60 | Wrestle strike | 11 t lock, 10 t clip, ATK/6 to partner at once | CeratopsWrestAttack:24,47 | low-damage ritual combat for dominance fights |

## Triceratops: movement, stance, fear, horn

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| XC61 | In guard stance the animal circles, approaches or backs off by distance band while facing the foe | far (> 12+width): heading +-45, 40-80 t, cool 40-180; near (< 8+width): 90-270 (retreat); else +-120; strafe speed x0.1 (a third in air); turn TURN_SPEED x0.6 lunge-ready, x5 wrestling, x0.1 otherwise; step delta/3 clamped +-0.8 turn | CeratopsCrouchTurn:35,101,83 | very strong: territorial stand-off movement |
| XC62 | Strafe animation blends from three synced weights computed from move direction | forward/right/left = cos/sin x250, updated every 5 t | CeratopsCrouchTurn:241 | strong: additive directional walk blend with 3 ints |
| XC63 | Turn-in-place clips with hysteresis and cooldown | with target: stop < 10 deg, start > 25 when cool < 60, 100-160 t; idle +-25 / 90, cool 100-250; gamerule placeTurn; never while rushing | CeratopsPlaceTurnCondition:46,43 | strong: stops foot-sliding pivots |
| XC64 | A Trike decides to flee by comparing how many hits it can give and take | (own HP / foe ATK) - (foe HP / own ATK) below its Scare value = panic; tame or protecting never panic (sentinel -1972) | GetHitToKill:13; TrikeTick:202 | very strong: cheap threat assessment with per-animal courage |
| XC65 | Block and parry are only possible in named clip windows | block: swing 1-6, thrash 1-14, crouch 1-19, quick turn, wrestling, idle; parry: attack clock < 20 and no parry/crouch, or lunge 0-30 | TrikeTick:283,405 | strong fairness windows |
| XC66 | Guard pool at zero breaks the horn: item drops, horn hidden, animal panics and cannot block; horn regrows | pool <= 0: break, sound horn_break; regrow when pool > 70; full HP ends panic | TrikeTick:215,219,279; TrikeBroken:11; TrikeNotBroken:12 | very strong: non-lethal harvest plus visible injury |
| XC67 | Horn item can drop again every tick while the pool stays at or below zero in guard stance (no regen there) | symptom: pile of horns [inf] | TrikeTick:219,213 | fault: drop on the transition only |
| XC68 | Guard pool refills outside guard stance | +0.1 per tick, cap 500 | TrikeTick:276 | good slow stamina regen |
| XC69 | A new target initialises ranges and the rhythm clock | beat = 100 - min(80, Patience) | TrikeTick:422 | part of the learning model |
| XC70 | Territorial warning: enters a guard crouch before fighting and holds it | enter 30 t; quick turn 20 t if bearing > 100; stand up if dist > 20 while protecting, or panic/horn broken/parry stand-up (30 t); navigation stopped | TrikeTick:99,422 | very strong readable warning state |
| XC71 | Out of combat it forgets the fight rhythm | no target and counter > 20 clears learned data | TrikeTick:590 | needed reset |
| XC72 | Periodic wall nudge while walking | every 30 t | TrikeTick:745,410 | see XC180 |
| XC73 | Footsteps with screen shake timed to the gait | counter %25 at 3 and 15 (run, vol 4) or %20 at 5 (walk, vol 3), pitch 0.9-1.1, on ground, none in guard/parry/swim; shake entity life 5, intensity 1, radius 32 | TrikeWalk:30,73 | strong; use animation sound keyframes instead of a counter |
| XC74 | The shake entity is tamed to the rider so your own mount does not shake your screen | owner check in the camera handler | TrikeWalk:70; ShakeScreen:67 | good mount detail |
| XC75 | Tail swings out in turns from turn rate and speed | value = clamp(turn,+-2) x (walk x4)^4 x -12, clamp +-6000; follow point 4 behind | TrikeTailRot:113,112 | very strong: one synced int gives weight to turns |
| XC76 | Clip choice is one boolean predicate per state | idle, bite, swing, lunge, block, crouch, crouch idle, cancel, parry, wrestle start/attack/block/parry/wresting, quick turn, place left/right, swim, crash, panic | TrikeIdleAnim:12; TrikeCrouchAnim:10; TrikeWrestingAnim:10; TrikePanic:6; TrikeBiteAnim:11; TrikeBlockAnim:11; TrikeCrashAnim:10; TrikeCroCancelAnim:10; TrikeCrouchIdleAnim:12; TrikeJebAnim:11; TrikeLungeAnim:10; TrikeParryAnim:10; TrikePlaceLeftAnim:12; TrikePlaceRightAnim:12; TrikeQuickTurnAnim:11; TrikeSwimAnim:11; TrikeWrestAttackAnim:11; TrikeWrestBlockAnim:11; TrikeWrestParryAnim:10; TrikeWrestStartAnim:10 | clip list for a ceratopsian; use one state enum |

## Alioramus: pack stalking

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| XC77 | Pack hunt escalates in levels: none, stalk, harass (2-3), all-in | level 0..4 | AlioTick:97,223 | very strong visible escalation ladder |
| XC78 | A pack only starts a hunt when healthy | from level 0: own HP full and no packmate nearby (box 50) under 60 percent | AlioTick:107,101 | strong |
| XC79 | A packmate joining on the same prey copies the pack's level | matched by the synced Target string, box 50 | AlioTick:122,97 | strong: pack blackboard without a manager |
| XC80 | A patience clock raises the level | level 1: threat -= rand(1,5)/t, below -2400 the pack goes to 2; prey busy with another target drops threat by 1500 | AlioTick:255,245 | strong |
| XC81 | Harass levels also escalate over time | patience +1/t; > 2000, or threat < -10 (lvl 2) / < -15 (lvl 3): +1, cap 4, shared | AlioTick:296,290 | strong |
| XC82 | The pack gives up when hurt badly | HP <= 40 percent: level 0 for self and pack | AlioTick:223 | strong group morale |
| XC83 | Being hit makes the attacker back off and re-evaluate | threat -= (4 - dmg) x2; avoid time rand(0,20) at lvl >= 4, else rand(40,160); the lvl > 3 branch rand(20,100) is unreachable; fearless cleared; turn cooldown 40; friendly fire threat -1 | AlioHurt:30,40 | good; fix branch order |
| XC84 | Random nerve: an animal breaks ranks and commits | chance/tick 1/200 at lvl 3, always lvl 4, 1/500 lvl 2 if last damage < 10 | AlioTick:405,400,412 | strong unpredictability inside pack logic |
| XC85 | Ambush on a turned back: prey facing more than 120 deg away, or retreating long enough, ends the avoidance | or chase charge > 195 and damage < 6; else avoid 5-100 t | AlioTick:436,440 | very strong: flanking tied to player facing |
| XC86 | Chase pressure meter: fleeing prey raises it, approaching prey lowers it | +max(speed x3 or x1, 20), cap 200; approach -= speed x40 | AlioTick:117,296 | strong: rewards standing your ground |
| XC87 | Stalker backs off when looked at | prey facing within 80 deg, not fearless, charge < 150 sets avoid | AlioTick:66,392,245 | very strong gaze-based stalking |
| XC88 | Stalker crouches when close and prey not pressing | level 2, not fearless/avoiding, dist < width+15, charge < 11, not swimming; random hysteresis counter (cap 20) | AlioTick:565,245 | strong |
| XC89 | Attack trigger distance grows with closing speed | dist < width x0.5 + 3 + 5 x closing speed, bearing < 60, idle | AlioTick:40,91 | very strong predictive strike range |
| XC90 | Sneak bite | crouched: cube 2, damage x0.5, damage tick 5, reach 1..3, swing 2 ticks, locked 21 t, clip 20 t | AlioTick:642 | timeline |
| XC91 | Full bite | damage x1.0, reach 0.5..2, swing 3 ticks, locked 31 t, clip 30 t | AlioTick:642 | timeline |
| XC92 | Bite hit frames follow the animated head pose, then the biter breaks off | hit ticks damage tick + swing; aim yaw + headYaw/500 x25 deg, height eye + up/250 x len - down/250 x len; after: avoid rand(20,80) at lvl 2, rand(10,60) at lvl 3 | AlioBite:83,54 | very strong hit-and-run loop; see XC169 |
| XC93 | Frenzy mode deals contact damage every tick | dist < width x0.5+5, bearing < 60, full ATK, plays a meme sound | AlioTick:239,622 | poor fit: no frames, no counterplay |
| XC94 | Pathfinding follow is switched off once close enough | off while not fearless and dist <= width x0.5 + 10 + 20 x dist speed | AlioTick:735 | good stand-off rule |
| XC95 | Wounded stalker sits to heal between hunts | with target: HP <= 60 percent and dist > 0.4 x follow range; stand if < 0.3 x or full; no target: sit at <= 90 percent; +1 HP / 100 t | AlioTick:74,466 | strong visible recovery |
| XC96 | Idle and hunting calls share a cooldown | counter to 600; idle: scratch or sniff (type 1-2); avoiding: roar (vol 3) or head shake (3-4); 100 t, restart rand(0,300); on taking a new target at level >= 2 the counter is set to rand(500,600), so the next call comes within 5 s | AlioTick:90,162 | strong: fidgets and calls as intent tells |
| XC97 | Turn in place when travel direction and body differ | > 60 deg and cool 0: 60 t; < 5 clears; cool rand(10,60); slowness amp 5 during | AlioTick:438,794 | see XC63 |
| XC98 | Four-segment follow tail | max bend 80 first, 85 rest; mult 30; follow speed 0.2-0.3 | AlioTick:1014,228 | see XC165 |
| XC99 | Neck look-at, locked during the head-shake call | multiplier 1.2 | AlioTick:1015,1033 | see XC168 |
| XC100 | Movement goals gated by small predicates | stalk (lvl 1 and avoid), siege (lvl 2-3 and avoid), chase (lvl >= 2 or crazy, not avoid/crouch/sit), sneak, wander (not sitting) | AlioStalk:10; AlioSiege:10; AlioChase:11; AlioSneak:11; AlioCanWander:10 | maps to brain activities |
| XC101 | Alio clip predicates | idle, run, crazy run, crouch, down, raise, drift, sit, swim, weak and powerful bite, place left/right, call 1-5 | AlioIdle:10; AlioDriftAnim:8; AlioRoar5:10; AlioNormalRun:10; AlioSwimAnim:8; AlioCrazyRunAnim:12; AlioCrouchAnim:8; AlioDownAnim:11; AlioRaiseAnim:10; AlioSitAnim:11; AlioPlaceTurnLeft:11; AlioPlaceTurnRight:11; AlioWeakBiteAnim:10; AlioPowerfulBiteAnim:10; AlioRoar1:10; AlioRoar2:10; AlioRoar3:10; AlioRoar4:10 | clip inventory for a mid-size pack theropod |
| XC102 | Avoid flag and level readers used by goals | flag reads | AlioAvoid:6; GetAlioStalkLevel:6; AlioStalkLevel1:6; AlioStalkLevel2And3:6 | plumbing |
| XC103 | Spawn rule always passes | returns true | AlioSpawnCondition:5 | fault: no light/space rule |

## Ladrostalker: thief creature

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| XC104 | Five skins and random starting body clock | variant rand(0,4); sit cooldown rand(-600,-10); sleep cooldown rand(-1200,-600); jump strength 2.0 | LadroSpawned:18,26; LadroSkin1:10; LadroSkin2:10; LadroSkin3:10; LadroSkin4:10; LadroSkin5:10 | genetics hook; random phase stops synchronised herds |
| XC105 | Left-handed spawns are undone by running a data-merge command | checked in the tick | LadroTickUpdate:38,55 | fault: use setLeftHanded |
| XC106 | Stalks by day, not by night | day time 1..11999 sets stalking; attack cooldown refill rand(100,2400) | LadroTickUpdate:238 | daily activity cycle |
| XC107 | Sits down now and then | cooldown counts up past 20; sit 200-1600 t, sit clip 20; stand clip 10 with 10 t slowness; after standing cooldown is a constant 100 (see XC32), other paths 100-600 | LadroTickUpdate:299,65; LadroSit:12; LadroStand:27 | strong idle life |
| XC108 | Sleeps with enter and wake clips | needs empty hands, can sit, no chased prey, sleep cooldown > 20: sit first, sleep 600-4800 t (clip 35); wake clip 15, cooldown 600-4800; not near water or food | LadroTickUpdate:295,64; LadroSleep:12; LadroWake:12 | strong full sleep state with transitions |
| XC109 | Tiered wariness radii by state and sneaking | awake: 25 (idle-targeting), 10 stand and flee with loot, 1; eating: 10 non-sneak run, 4 drop food; asleep: 15 non-sneak, 2.5 non-sneak, 1 any; ignores creative, spectator, invisible; line of sight within 30 | LadroTickUpdate:728,458,212 | very strong: sneaking matters, radii as data |
| XC110 | What it fears is a data tag | spinosaurus, brachiosaurus, wolf, cat, tyrannosaurus | LadroTickUpdate:262 | strong: fear lists as entity tags |
| XC111 | Cornered thief drops the loot and hops back | faces intruder within 5, push -0.5, 0.05 up, clip 25, scared 100 t, pickup delay 10, slowness 15 t, no attack rand(600,1200) | LadroDrop:42,77 | very strong recoverable theft |
| XC112 | Fetches dropped food | edible item in box 5; walk 1.0 if >= 6 away else 0.4; within 1: pick-up clip 20 t, takes whole stack at tick 11 | LadroFindItem:102,91; LadroPickUp:10 | strong visible foraging with a take frame |
| XC113 | Thieves steal from each other | nearest other Ladro in box 10 carrying food; within 3 while it eats: clip, take at tick 11 | LadroFindItem:149 | very strong social food competition |
| XC114 | The robbed one reacts and the thief flees | range 2; victim looks, hops back, clip 25, scared rand(0,20); thief flees rand(60,200); victim cooldown rand(600,1200) | LadroSteal:60,80 | strong |
| XC115 | Item moves to the off hand while being eaten | main to off hand during eat ticks 1..134, back if interrupted | LadroTickUpdate:131 | good: held item renders the food |
| XC116 | Eats a meal at a time from a stack | cooldown rand(150,600), clip 140; at tick 45 a bite counter +1 on the stack; after more than 5 meals the stack is gone | LadroEat:16; LadroTickUpdate:1372 | strong: food visibly eaten in portions |
| XC117 | Non-food in hand is dropped | at tickCount % 60 == 50 | LadroTickUpdate:295 | hardening |
| XC118 | A bite can steal from a player's inventory | roll nextDouble(1,10): <= 2 (about 11 percent) takes 1 item from a random slot, <= 8 (about 67 percent) the first food, else nothing; loops 42 slots; needs empty hand | LadroBite:50,53 | very strong mechanic; limit to food or tagged items |
| XC119 | Blocking with a shield stops the next theft | block sets a flag cleared by the next bite | LadroBlocked:27; LadroBite:49 | strong counterplay |
| XC120 | Bite writes a random 10-100 thief cooldown onto the victim | no effect on players (no reader) [inf] | LadroBite:45 | fault: wrong entity argument |
| XC121 | Quick nip | 11 t clip, cooldown rand(1,5), hit at tick 3 within 1.0, ATK; after hit rand(1,40) | LadroAttack:24,31; LadroBiteAnim:10 | timeline |
| XC122 | Extra reach against wolves never applies | checks the attacker instead of the target for Wolf | LadroAttack:62 | fault |
| XC123 | Hit while eating makes it drop everything and wake | attack cooldown 100, scared 40 | LadroHurt:36,40 | good interrupt rule |
| XC124 | Walk or run clip from actual speed | walk speed > 0.6 = run | LadroWalking:10 | cheap gait switch |
| XC125 | Stalking follow stops at distance | off within 22.5 of the target | LadroTickUpdate:212; LadroStalkingFollow:6 | stand-off stalking |
| XC126 | Goals gated by predicates | attack (off cooldown, empty hands, not sitting/stalking), fight, circle (cooling down), stalking, wander, run (scared > 0), flee after theft, targeting (both hands empty), gripping, run with loot (should_run and not sitting) | LadroCanAttack:13; LadroCanFight:15; LadroSiege:13; LadroCanStalking:6; LadroCanWander:10; LadroRun:10; LadroStold:9; LadroTargeting:13; LadroGripping:14; LadroHaveFood:10 | brain activity gates |
| XC127 | Ladro clip predicates | idle, walk, run, sit, sitting, stand, sleep, sleeping, wake, eat, pick up, drop, bite; the dead predicate is empty | LadroIdleAnim:10; LadroRunAnim:11; LadroWalk:11; LadroSitAnim:10; LadroSittingAnim:11; LadroStandAnim:10; LadroSleepAnim:10; LadroSleepingAnim:11; LadroWakeAnim:10; LadroEatAnim:10; LadroPickUpAnim:10; LadroDropAnim:10; LadroDead:3 | clip inventory with enter/loop/exit triplets |

## Amargasaurus: aquatic grazer with defence sacs

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| XC128 | Flees when someone comes close | box 7.5 (survival/adventure players or other non-amarga mobs; while eating only in front < 90 deg): run 140 t | AmargaTick:90,136 | good: grazers notice from the front |
| XC129 | Defence burst: a neck sac explodes and dazzles everything near | cooldown 80 t, clip 60 t, entities in box 10 get flash_bang 80 t + flash particle; always the right side | AmargaTick:80,161 | very strong non-damaging herd defence |
| XC130 | Seven sacs are finite, visible ammunition; each burst or shearing removes one at random | Bac0..Bac6 booleans; bone visibility per sac | AmargaRemoveRandomBac:65,14; AmargaBac0:6; AmargaBac1:6; AmargaBac2:6; AmargaBac3:6; AmargaBac4:6; AmargaBac5:6; AmargaBac6:6 | very strong: visible, depletable, harvestable defence |
| XC131 | Random removal fails once sacs are missing | index variables come from post-increment and missing sacs default to 0, so they alias | AmargaRemoveRandomBac:32 | fault: pick from a list of present sacs |
| XC132 | Sacs never regrow in these procedures | no writer sets them back [inf] | AmargaRemoveRandomBac:11 | add timed regrowth |
| XC133 | Shear the sacs for bacteria | only when not fleeing: drops bacteria (pickup delay 5), shear sound, 1 durability, burst cooldown 40, flees 100 t | AmargaClicked:40,120 | strong risky harvest with a flee cost |
| XC134 | Grazes seagrass with a fill meter, then eats one block | every free tick scans 6x6x6 (216 blocks); meter +1 on ground, > 100: cooldown rand(2400,6000), eat rand(400,1200); last eat tick breaks one seagrass, no drop | AmargaTick:213,215; AmargaFindFood:10 | good grazing; scan on an interval, respect mobGriefing |
| XC135 | Walks on the sea floor instead of swimming | walking flag = on ground and in water; out-of-water clip on dry ground | AmargaTick:174,176; AmargaOutWaterAnim:6 | cheap aquatic look |
| XC136 | Tail, neck and body lean | 4 tail segments (90 deg, mult 30, speed 0.2), 3 neck segments, body pitch from smoothed tail position x6000 with overshoot | AmargaTick:268,215 | see XC165 |
| XC137 | Amarga clip predicates | eat, flat water, idle in water, left/right burst, out of water, run, wander, avoid; left burst is never triggered | AmargaEatAnim:10; AmargaLeftExplodeAnim:10; AmargaRightExplodeAnim:10; AmargaFlatWaterAnim:11; AmargaIdleInWater:10; AmargaRunAnim:10; AmargaWander:10; AmargaAvoid:10 | clip list; side should come from threat bearing |

## Brachiosaurus: warning tiers, anger, herd-scale attacks

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| XC138 | Three skins with weighted roll | rand(1,7): 1/7, 2/7, 4/7; skin predicates choose texture layer | BrachiSpawn:11,13; BrachiSkin1:11; BrachiSkin2:11; BrachiSkin3:11 | weighted colour genetics |
| XC139 | A giant ignores small or unfair damage sources | cancels wither, sting, sonic boom, hot floor, arrow, dragon breath | BrachiHurt:41,43 | poor fit for arrows; sting/hot-floor immunity is reasonable |
| XC140 | Anger is a counter of real hits with its own i-frame | player/mob/projectile/trident hit +1, counted once per 10 t; 30 = enraged | BrachiHurt:57,68 | very strong: tolerance before a gentle giant turns |
| XC141 | Warning tier: the tail starts lashing before rage | tail motion only when anger > 5 | BrachTick:92 | very strong readable pre-aggression tell |
| XC142 | Rage ends after enough kills | 10 kills | BrachTick:146,122 | add a time-based calm too |
| XC143 | Each kill counts; rare taunt | +1; 1/20 laugh sound | BrachiKills:17,22 | flavour |
| XC144 | Tail swat at predators standing close (a warning, not anger) | gate: swing cooldown >= 80 and tail cooldown > 80 (reset -150; after a swat -20 constant, see XC32); predator tag, player or aggressor in box 7.5; 80 t clip, hit t=25 at 5 blocks yaw +-150, box 5, ATK/6 with sauropod resist, ordinary mob-attack damage, push 1.5 toward yaw +-120, 0.1 up | BrachTick:77; BrachiTailSwing:37; BrachiSwing:96,114 | very strong herd-defence swat |
| XC145 | Rage opener: stands, roars, ground shakes in waves | locked 85 t; walk sound x4 at t=17, mad roar x3 at t=4 (vol 5); shake entities t=20/30/40 (life 10,10,5; intensity 12; radius 70), t=48/58/68 (intensity 20,25,30; radius 100); wave cooldown rand(400,1200) negated | BrachiAngryStart:209,172 | very strong cinematic telegraph |
| XC146 | Opening roar damages everything near while it lasts | between counter 60 and 5: 2 sonic-boom damage/tick to all living in box 32 | BrachTick:173,267 | give a windup and line-of-sight cover |
| XC147 | Repeat rage roar is near-instant death up close | every wave cooldown > 100 while angry: per tick damage = victim max HP / (dist x0.5 + 1), box 32 | BrachTick:273,291; BrachiAngryStart:19 | poor fit: percent-HP ticking is unfair |
| XC148 | Angry attack chooser | attack cooldown +1/t; > 60 and free: random swing (target in box 10) or stomp (box 5); reroll only after use, so it can stall between 5 and 10 | BrachTick:182,127 | fault: reroll when the choice is out of range |
| XC149 | Stomp | lock 50 t, stomp sound x2 vol 3, faces target; t=23 dust of the floor block and ATK to living in box 5 around a point 3 ahead; shake intensity 7 radius 64 at t=23 and 33; flag off t=50 | BrachiStomp:96,103 | strong timeline, dust from the floor block |
| XC150 | Stomp dust is sent as 2000 separate particle packets | loop of 1000, two calls each | BrachiStomp:100 | fault: one sendParticles with a count |
| XC151 | Neck sweep | 35 t clip; t=13: everything in box 10 around a point 4 ahead, ATK with sauropod resist, push 2 along yaw + 0.1 up (hits behind too) | BrachiSwing:103,122 | use an arc gate |
| XC152 | Calm song heals the herd | calm, wave cooldown > 600, not swimming: 140 t, song vol 4; at t=60 self regen 400 t amp 5, all in box 32 regen 400 t amp 0 | BrachiWave:28,58; BrachTick:134 | very strong herd-support call |
| XC153 | Cannot be ridden: kills passengers | 40 t clip, at tick 25 passenger killed outright | BrachiKillRiderAnim:6; BrachTick:54 | poor fit: dismount and knock back instead |
| XC154 | Sauropod footsteps and shake | angry: every 20 t at phase 4, vol 4, shake 5/2/64; calm: 25 t cycle at phases 9 and 24, vol 3 and 2, radius 32 intensity 2 | BrachioWalk:34,73 | strong footfall weight; use keyframes |
| XC155 | Procedural turn lean while walking | lerp 0.25 toward clamp(yaw diff x200, +-1000), step +-100 at 0.5, zero while acting | BrachiWalkRot:44,36 | strong smooth bank without clips |
| XC156 | Long-neck look-at with social glances | angry: face target; else watch nearest living in box 32 every 40-100 t (2/3 bias to other Brachios), 60-200 t, cool 200-600; pitch clamp(dy/(dxz+1) x -550, <= 500) | BrachiNeckRot:46,127 | strong: herd feels aware |
| XC157 | Two looking at each other "talk" | talk clip 30, sets the other's watch target | BrachiNeckRot:135 | very strong cheap social behaviour |
| XC158 | Neck smoothing as a lagging chain | 5 stages, step = clamp((goal - current)/k, +-10), k = 4,4,6,7,8,10; synced differences clamp +-250 | BrachiNeckRot:221 | very strong ripple along the neck from one goal |
| XC159 | Turn in place | > 25 deg: rand(60,160) t, cool rand(60,600); > 90 idle: rand(100,160), cool rand(100,800); slowness amp 5 | BrachTick:387,416 | see XC63 |
| XC160 | Big animals plough through vegetation | mobGriefing; every 5 t destroy logs, leaves, lily pads in (width+4) x (height+2) x (width+4), no drops | BreakTree:19,32 | keep the gamerule; limit volume to the moving front |
| XC161 | Tree-breaking cadence by species | counter runs to 6, so every 7th tick, for Spino and Brachio | CanBreakBlock:25 | interval per species |
| XC162 | Sauropod floats or sinks to a jaw height | probe every 16 t; float height 3; push +0.1/+0.05/-0.1 | BrachiSwimming:61,25 | cheap buoyancy controller |
| XC163 | Idle water wandering | no target: after 100 t pick a heading, path 20 ahead, re-issue every 160 t | BrachiAutoSwim:36,28 | good water wander |
| XC164 | Goal gates and clip predicates | run when angry-walking and past the opener, default texture when visible, chase when angry and free, set-target when angry; clips: idle, angry idle, walk, run, turn walk, swim, stomp, neck swing, tail left/right, talk, wave, roar 1/2, place turn L/R, kill rider | BrachiCanRun:10; BrachiRun:11; BrachiCanChase:20; BrachiCanWalk:18; BrachiSetTarget:10; BrachiTrace:12; BrachioIdle:11; BrachioIdleAngry:11; BrachioWalk:25; BrachioSwim:10; BrachiWalkAnim:11; BrachiWalkTurnAnim:10; BrachiStompAnim:10; BrachiNeckSwingAnim:10; BrachiTailLeft:10; BrachiTailRightAnim:10; BrachiTalkAnim:10; BrachiWaveAnim:8; BrachiRoarAnim:10; BrachiRoar2Anim:10; BrachiPlaceTurnAnim:10; BrachiPlaceTurnL:11; BrachiPlaceTurnR:11; BrachiAngryShow:6; BrachiDefaultShow:7 | angry texture layer is a cheap rage tell |

## Animation and procedural rotation (shared)

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| XC165 | Follow-the-leader tail: each segment chases a point behind the one in front, then converts to a bone angle | target 3 back along parent yaw; move toward it by distance x speed; clamp to max bend; re-project to radius 3; output clamp(wrap(parent - seg) x mult, +-max) | TailRot:11,12; SetDinosaurTailRot:8; TailApply:17; BodyXRot:11 | very strong inertia from a few numbers; compute client-side |
| XC166 | N-joint neck follow with per-joint differences | g1 = yaw, g_i += (g_(i-1) - g_i) x speed; bone_k = (g_k/n - weighted neighbour difference) x33, clamp +-6000 | NeckRot:32,33 | very strong: S-curves without IK |
| XC167 | Wrapped-angle lerp helper | current to target by factor | TurnMotion:15 | utility |
| XC168 | One head/neck goal with priorities: rider, target, movement + curiosity, random glance | curiosity every 40-100 t among 16 nearest, watch 100-300, cool 200-500, pitch +-250 = dy/(dxz+1) x -250; glance rand(40,300) t, +-90, cooldown constant 100 (see XC32); yaw clamp +-180; goal also feeds attack aim; body yaw forced to head yaw | SetDinosaurNeckRot:46,147,189 | very strong look-at priority stack |
| XC169 | The animated head pose is used server-side to place bite hits | pose values stored as synced ints (/250) added to yaw and height | AttackTest:88; AlioBite:83 | strong: per-attack head offset table as data |
| XC170 | Toggle to freeze head direction while riding | saved goal yaw held | SetDinosaurNeckRot:190; HeadTurnOnOff:8; HeadTurnOffButton:8; VehicleHeadControl:7 | good rider option |
| XC171 | Ridden swimmer/jumper pitches body from vertical speed with overshoot | goal = -300 vy/(15 horizontal + 1) x -8, step 0.2 clamp +-30, range -270..250; jump uses a lagging height follower (1/3); overshoot = (goal - smoothed 0.4) x8 clamp +-250 | VehiclePitch:187,403 | strong jump/dive pitch for swimmers and flyers |
| XC172 | Generic turn-in-place condition for the large theropod | thresholds 5/15/25/90 deg; 60-160 or 100-160 t; idle 8/12; no walking and slowness amp 5 during | PlaceTurnCondition:87,85 | see XC63 |

## Attacks tested here, AoE, throwables

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| XC173 | Debug-named Spino bite used as a real attack | lock 10 t, bite sound vol 2 pitch 0.8-1.1, hit t=5, neck reach 6 - min(head yaw,90)/120 x3, aim from water/land head pose, cube 2, full ATK to all non-friendly in box 12.5, flag off t=10 | AttackTest:171,69 | reach shortens when head is turned: good detail |
| XC174 | Big swimmer has a separate avoid-goal gate | can walk, avoid flag set, not ridden | AIDodge:14 | avoid state never applies to a ridden animal |
| XC175 | Roar/explosion shockwave | damage/(dist x far + 1) explosion damage in box radius/2 to all passing the friend filter; push scaled 1 - d/40 or /75 inside 64, 0.1 up | RexExplode:31,53 | good knockback roar |
| XC176 | Throwable flash bottle | throws with splash-potion sound (pitch 0.8), speed 0.8, no spread, consumes 1 even in creative | FlashBangClicked:27,61,65 | strong predator interrupt; fix creative |
| XC177 | Flash bottle impact | flash_bang 100 t on the hit entity and others in box 5, flash particle and sound; same on block hit | FlashBangHit:25; FlashBangHitGround:52 | very strong non-lethal counterplay |
| XC178 | Eating raw bacteria punishes you | flash_bang 200, nausea 400, poison 200 amp 1 | AteFlashBangBacteria:39,43 | good risk item |

## Shared navigation and water

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| XC179 | Older unstuck: scan the body perimeter and nudge away from solid blocks | 0.01 per contact over height x width | Unstuck:138 | poor fit: fix path node size instead |
| XC180 | Cheap unstuck: four probes at half width | every 30 t, nudge 0.01 away from anything not air/water | Unstuck2:12 | cheap fallback for wide mobs |
| XC181 | Water probe helper for the float controllers | true when a sampled block holds water fluid | DetectInWater:11; BrachiSwimming:26 | small utility |
| XC182 | AI swimming with 3D intercept and circling approach | see How it works C | WildSwimTurn:39,363 | strong for aquatic predators |
| XC183 | Large mobs can use nether portals | each tick samples a width x height x width grid at 0.5 step for portal blocks; cooldown > 5 (cap 50); coordinates /8 or x8; scans y 30..120 for a destination portal, else Nether: current y clamped 32..100, else heightmap; custom teleporter; players get respawn packets | PortalDetect:42,90 | poor fit: one column scanned, can drop a mob into lava or a wall |

## Riding, input, camera, controls

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| XC184 | Client sends input only on change | one message per press/release edge | RiderControl:39 | very strong cheap input sync |
| XC185 | Server stores pressed flags and hold time per player | forward/back/left/right, clicks, rising, sink, run; click hold counted while on own mount | ForwardPressed:5; ForwardRelease:5; BackwardPressed:6; BackwardReleased:6; MoveLeftPress:8; MoveLeftRelease:5; MoveRIghtPress:13; MoveRightRelease:5; AttackPress:13; AttackReleased:8; RoarPress:13; RoarReleased:8; PlayerTick:33 | hold time enables charged attacks |
| XC186 | Separate ascend, descend and sprint keys for mounts | stored as player flags | RisingPress:8; RisingRelease:5; VehicleSinkPress:5; VehicleSinkRelease:5; VehicleRunPressed:5; VehicleRunReleased:5 | standard 3D mount controls |
| XC187 | Tank-style steering toggle for heavy mounts | tag tank_controlable_mob (Giga); turn TURN_SPEED x1.7 idle, during bite x6 above 62, x1 above 50, else 0; A/D +-45 deg goal, step delta/2; step > 2 plays pivot clip; walk +-0.45 speed, push x0.12 or x0.47 by friction, water x0.17, air x0.15; reverse flag | TankControlWork:46,181; TankModeKeyPressed:12 | very strong: heavy animals that cannot strafe; biting locks turning |
| XC188 | Ridden swimming: 8-way heading relative to rider yaw, look pitch with dead zone | dead zone -5..35 deg (above (x-35) x1.6, below x+5); up/down blend 0.5 to -+90; thrust SWIM_SPEED x look x0.007 (run 0.011) + 0.001 x jump charge; rotation applied next tick | SwimTurn:63,245 | strong comfortable level-swim dead zone |
| XC189 | Option: walk forward only (look steers) | client config toggle plus button | ForwOnlyOnOff:9; ForwOnlyOnOffButton:8; ForwOnlyOnOffShow:7; SwimTurn:92 | accessibility option |
| XC190 | Mount camera pulls out per species with turn sway | distance Spino 12, Rex 11, Giga 11, else 4; sway (abs(goal)/180 x2 - 1) x3; lerp 0.2; hides mount hearts; computed server-side and synced every tick | Camera:57,62; ApplyCameraClicked:8 | strong idea; compute on client |
| XC191 | Config toggles with label text | camera zoom-out, rider attack | CamZoomEnabled:8; EnableCameraZoom:7; EnablePassengerAttack:7; EnableRiderAttackClick:8; ShowRAChecked:8; ShowRAUnchecked:8 | settings plumbing |
| XC192 | Mounted roar can be locked with a key | toggles CanUseRoar, reset true on login; lock icon | LockPressed:8; LockReset:23; ShowRoarLock:11; ShowRoarLocked:7 | good: no accidental roars |
| XC193 | On-screen control help while riding, dismissable by key | shown when riding own controlable mount | ControlDescPressed:8; ShowCSH:19; ShowAndHideControl:7 | strong mount onboarding |
| XC194 | Predicates for rider-is-owner and tame/vehicle state | booleans, several registered as entity tick subscribers | DetectOwnerRiding:12; IsTamedAI:11; IsTamedVehicle:11; NotSitting:11; Wild:23; DinoCanChase:11; CanChase:22; CanAttack:11 | goal gates |
| XC195 | Mount health bar as a 169 px gauge | width round(hp/max x169), synced to the player capability every tick (Spino, Rex, Giga) | WawBarGauge:49; WawShow:20 | read health client-side instead |
| XC196 | Debug/scripted commands | Bitten sets the Giga grab target; MoveableRoar and PlaceRoar act on Spino targets but pass the caller instead of the iterated entity; Testing plays a sound | Bitten:23; MoveableRoar:15; PlaceRoar:15; Testing:18 | fault: command argument ignored |
| XC197 | Grab clip predicate | grab counter > 0 | GrabGrabAnim:6 | plumbing |

## Screen shake, sky, UI

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| XC198 | Screen shake is an invisible short-lived entity carrying life, intensity and radius | discarded at max life; natural spawn disabled; registry name warns against spawning it | ShakerMobOnInitialEntitySpawn:8; ShakerMobOnEntityTickUpdate:12; ShakerMobSpawnCondition:5 | poor fit: send a small packet or game event |
| XC199 | Client camera shake with falloff, smoothing, decay and user strength | box 100; within 5 blocks 2x intensity, else 1 - (d-5)/(radius-5); skips own tamed; sum x option/100; new random offset every 5 frames, lerp 0.15, decay lerp 0.1, cutoff 0.005; yaw, pitch and roll | ShakeScreen:23,100 | very strong falloff curve + accessibility slider; make it tick-based |
| XC200 | Shake strength is a typed number in a settings screen | unparsable input saves 0 | ScShEntered:14; ShowScreenShakeValue:8; RorScreenShakeText:7; CloseGUI:10 | use a clamped slider |
| XC201 | Custom sky renderer copied into event classes | black skybox in deep ocean, reflection into the dimension effects map, static vertex buffers for abyss, sky, 1500 stars (seed 10842), sun 60, moon 40; errors swallowed | Fog:273,526,519 | poor fit: fragile reflection, breaks sky mods |
| XC202 | Two more fog copies do nothing | same boilerplate with empty body (about 1100 lines) | Fog2:18; Fog3:69 | fault: dead code on render events |

## Blocks (procedures and block classes)

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| XC203 | Axe strips redwood log and wood | copies properties, strip sound, damages axe in survival; no off-hand or adventure check | RedwoodlogOnBlockRightClicked:59,110; RedwoodWoodOnBlockRightClicked:59 | use the loader strip registry |
| XC204 | Ferns and bush drop themselves to shears | survival only, pickup delay 10, spawned by a break-event handler | Redwoodbushloot:50; Ribfernloot:50; Rollfernloot:50; Whipfernloot:50; Widefernloot:50 | use a loot-table tool condition |
| XC205 | Redwood leaves drop themselves to shears, else a cone | 10 percent, survival, procedure not loot table | Pinecornloottable:59,62 | loot table with fortune |
| XC206 | Wall mushrooms are thin shelf blocks facing the placer | 16 x 8 x 8 px against a side; strength 0.5/10; light block 0; bamboo sound; no collision; drop food mushroom | B/BrownmushroomBlock:22,37; B/GoldmushroomBlock:22 | strong trunk set-dressing |
| XC207 | Seven low plants share one template: flower block, instant break, no collision, XZ offset, piston-destroy, flammable | suspicious-stew effect speed 100 t; flammability 100, spread 60; four are replaceable; snowflower renders emissive | B/RedwoodbushBlock:18,35; B/RibfernBlock:18; B/RollfernBlock:18; B/WhipfernBlock:18; B/SnowflowerBlock:18; B/StreamvioletBlock:18; B/TrilliumBlock:18 | period-plant template |
| XC208 | Two tall plants | greathorsetail and widefern as double plants, plains type, flammable 100/60 | B/GreathorsetailBlock:15; B/WidefernBlock:15 | ancient understory pieces |
| XC209 | Full redwood wood family | log, wood, stripped log/wood, plank, stairs, slab, fence, gate, door, trapdoor, button (20 t), pressure plate (mobs); strength 20/30 | B/RedwoodlogBlock:21,18; B/RedwoodwoodBlock:18; B/StrippedRedwoodLogBlock:18; B/StrippedRedwoodWoodBlock:18; B/RedwoodPlankBlock:12; B/RedwoodStairsBlock:11; B/RedwoodSlabBlock:9; B/RedwoodFenceBlock:9; B/RedwoodFenceDoorBlock:8; B/RedwoodDoorBlock:8; B/RedwoodTrapDoorBlock:8; B/RedwoodButtonBlock:8; B/RedwoodPlateBlock:11 | hardness 20 is ten times vanilla: fault |
| XC210 | Palm wood family with no recipes and no worldgen path | log, stripped, plank, stairs, slab, fence, gate, door, trapdoor, leaves; strength 2 | B/PalmtreeBlock:21; B/PalmtreelogBlock:18; B/StrippedpalmtreeBlock:18; B/StrippedpalmtreelogBlock:18; B/PalmtreeplankBlock:12; B/PalmtreestairsBlock:9; B/PalmtreeslabBlock:7; B/PalmtreefenceBlock:7; B/PalmtreefencegateBlock:8; B/PalmtreedoorBlock:10; B/PalmtreetrapdoorBlock:10; B/PalmtreeleavesBlock:10 | unfinished content |
| XC211 | Leaves pass light and are thin | light block 1, strength 0.25/1 | B/RedwoodleavesBlock:15,24 | standard |
| XC212 | Wooden doors and trapdoors use the stone block-set type; stairs delegate to air | stone door sounds; stair base state is air | B/RedwoodDoorBlock:10; B/RedwoodStairsBlock:11 | fault |

## Items, food, crafting

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| XC213 | Meat ladder: raw then cooked | raw rex 4 (sat 0.3), cooked rex 7 (1.0), raw sail 2 (0.2), cooked sail 4 (0.3), all meat | I/RawTyrannosaurusThighMeatItem:10; I/CookedTyrannosaurusThighMeatItem:10; I/SpinosaurusSailItem:10; I/CookedSpinosaurusSailItem:10 | dino meat tiers |
| XC214 | Mushrooms are quick snacks | nutrition 3, saturation 1.0, eat time 20 t | I/MushroomBrownItem:11,15; I/MushroomGoldItem:11 | fast combat food |
| XC215 | Forest salad returns its bowl | nutrition 8, sat 0.3, always edible; returns or adds a bowl | I/RedwoodSaladItem:19,15 | use the craft-remainder component |
| XC216 | Edible bacteria and throwable bottle | food 0/0 always edible runs the punish effect; bottle throws | I/FlashBangBacteriaItem:17; I/FlashBangBottleItem:20 | ties loot to a defence tool |
| XC217 | Taming foods are rare non-edible items | burger and spizzano (rare), creative taming potion (epic) | I/TRaxBurgerItem:9; I/SpizzanoItem:9; I/CreativeTamingPotionItem:9 | very strong: each species has a crafted recipe as its tame key |
| XC218 | Raw part items | rex thigh, trike horn (stack 16), pinecorn, piraterus fish (no source found), two wall-mushroom items (no source found) | I/TyrannosaurusThighItem:7; I/TriceratopsHornItem:9; I/PinecornItem:7; I/PiraterusItem:7; I/WallmushroombrownItem:7; I/WallmushroomgoldItem:7 | parts economy |
| XC219 | The big joint is cut into meat on the stonecutter | thigh to 1 raw meat | data/ror/recipes/cut_tyrannosaurus_thigh.json:2 | strong butchering station with no new block |
| XC220 | Cooking times and XP | rex smelt 400 / smoke 100 / campfire 600 (xp 0, 0, 4); sail smelt 200 / smoke 100 / campfire 600 (xp 1) | data/ror/recipes/cook_tyrannosaurus_thigh_meat.json:2; data/ror/recipes/cook_tyrannosaurus_thigh_meat_2.json:2; data/ror/recipes/camp_fire_tyrannosaurus_thigh_meat.json:2; data/ror/recipes/cook_spinosaurus_sail.json:2; data/ror/recipes/cook_spinosaurus_sail_2.json:2; data/ror/recipes/camp_fire_spinosaurus_sail.json:2 | keep XP consistent across stations |
| XC221 | T-Rax burger recipe | 4 bread + any fish (tag ror:fish = salmon, cod, piraterus) + cooked rex meat | data/ror/recipes/make_t_rax_burger.json:14; data/ror/tags/items/fish.json:6 | strong: tame food needs hunting another dino |
| XC222 | Spizzano recipe | 2 gold wall mushrooms + trike horn + cooked sail; no source for the mushroom item, so uncraftable [inf] | data/ror/recipes/make_spizzano.json:10 | strong chain idea; fault to avoid |
| XC223 | Salad recipe asks for the whole biome | horsetail, gold and brown mushroom, snowflower, streamviolet, trillium, widefern, bowl, pinecorn | data/ror/recipes/salad.json:35 | strong exploration collection recipe |
| XC224 | Wood family recipes (16 files) | planks 4 from log, wood, stripped log, stripped wood; door 3 from 6; stairs 4; slab 6; fence 3; gate 1; trapdoor 2; wood and stripped wood 3; plate 1; button 1 | data/ror/recipes/redwood_planks_recipe.json:13; data/ror/recipes/redwood_planks_3.json:9; data/ror/recipes/redwood_planks_4.json:9; data/ror/recipes/redwood_plank_recipe_2.json:9; data/ror/recipes/redwood_door_recipe.json:15; data/ror/recipes/redwood_stairs_recipe.json:15; data/ror/recipes/redwood_slab_recipe.json:13; data/ror/recipes/redwood_fence_recipe.json:17; data/ror/recipes/redwood_fence_gate_recipe.json:17; data/ror/recipes/redwood_trap_door_recipe.json:14; data/ror/recipes/redwood_wood_recipe.json:14; data/ror/recipes/stripped_redwood_wood_recipe.json:10; data/ror/recipes/redwood_plate_recipe.json:13; data/ror/recipes/redwood_button_recipe.json:13 | standard |

## Loot, tags, data format

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| XC225 | Block loot tables (37 files) | self-drop with survives-explosion; double plants and doors lower half only; slabs x2 when double with explosion decay; mushrooms drop their food item; four ferns, bush and redwood leaves empty | data/ror/loot_tables/blocks/greathorsetail.json:21; data/ror/loot_tables/blocks/redwood_slab.json:18 | generate with datagen |
| XC226 | Entity tags drive behaviour | predator, sauropod, ceratops (trike + rex), controlable_dinosaur, tank_controlable_mob, alioramus_target (villager, illagers, traders, llamas, horse, goat), ladrostalker_avoid | data/ror/tags/entity_types/alioramus_target.json:4; data/ror/tags/entity_types/predator.json:5; data/ror/tags/entity_types/ceratops.json:4; data/ror/tags/entity_types/sauropod.json:4; data/ror/tags/entity_types/controlable_dinosaur.json:4; data/ror/tags/entity_types/tank_controlable_mob.json:4; data/ror/tags/entity_types/ladrostalker_avoid.json:6 | very strong: diet and fear lists as data |
| XC227 | Block/item tags | inwater (corals, replaceable, kelp_plant); mineable axe/hoe; fences, leaves, slabs, stairs, replaceable, planks item; redwood biome gets mineshaft and stronghold | data/ror/tags/blocks/inwater.json:6; data/minecraft/tags/blocks/mineable/axe.json:15; data/minecraft/tags/blocks/mineable/hoe.json:4; data/minecraft/tags/items/planks.json:4; data/minecraft/tags/worldgen/biome/has_structure/stronghold.json:4 | tag discipline |
| XC228 | Missing and empty tags | #logs, doors, buttons, dirt, signs tags are empty and there is no planks block tag, so logs are not logs (no charcoal, tree-fellers ignore them) | data/minecraft/tags/blocks/logs.json:3 | fault |
| XC229 | No advancements at all | no advancements folder in the data | data/ror/tags/entity_types/predator.json:3 | gap: we must design progression ourselves |

## Worldgen and structures

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| XC230 | One custom biome | temperature 0.5, downfall 1; grass #9BBB39, foliage #AABB69, sky #C6D9EF, fog #C2DDDF, water #549C8C; no monsters, no carvers; ores, geodes, dripstone, forest grass plus modifiers | data/ror/worldgen/biome/redwood.json:3 | monster-free dino biome |
| XC231 | Redwood spawns are listed twice (biome file and add-spawns modifiers) | alio w1 3-4, rex w1 1, trike w1 1-3, effectively doubled [inf] | data/ror/worldgen/biome/redwood.json:13; data/ror/forge/biome_modifier/alioramus_biome_modifier.json:2; data/ror/forge/biome_modifier/tyrannosaurus_biome_modifier.json:2; data/ror/forge/biome_modifier/triceratops_biome_modifier.json:2 | fault |
| XC232 | Spawn table by habitat | amarga w3 1 warm/lukewarm oceans; brachio w4 1-2 plains/meadow; giga w2 1 desert; spino w1 1 beaches, oceans, swamp; ladro w6 3-6 forests and jungle | data/ror/forge/biome_modifier/brachiosaurus_biome_modifier.json:4; data/ror/forge/biome_modifier/amargasaurus_biome_modifier.json:4; data/ror/forge/biome_modifier/giganotosaurus_biome_modifier.json:3; data/ror/forge/biome_modifier/spinosaurus_biome_modifier.json:4; data/ror/forge/biome_modifier/ladrostalker_biome_modifier.json:4 | habitat table with group sizes |
| XC233 | Giant trees are saved structures placed by a custom feature with random rotation and mirror, air ignored | random selector over 10 trees; 4-6 per chunk; corner solidness checks at -4/+3 and grass below | data/ror/worldgen/configured_feature/redwoodtree.json:3; data/ror/worldgen/placed_feature/redwoodtree.json:10; world/features/StructureFeature.java | very strong: authored giant trees as datapack features |
| XC234 | Tree templates | 1-6: 43-48 tall, 10-12 wide, 700-900 blocks; 7-10: 21-23 tall, about 120 blocks; leaves saved persistent=true | data/ror/structures/1redwood.nbt, data/ror/structures/2redwood.nbt, data/ror/structures/3redwood.nbt, data/ror/structures/4redwood.nbt, data/ror/structures/5redwood.nbt, data/ror/structures/6redwood.nbt, data/ror/structures/7redwood.nbt, data/ror/structures/8redwood.nbt, data/ror/structures/9redwood.nbt, data/ror/structures/10redwood.nbt | size ladder for variety |
| XC235 | Snags and fallen logs as a second feature | rarity 1/6, count 0-1; 11-13 are 15x20x16 hollow stumps with shelf mushrooms (11 holds a water pool); 14-15 fallen trunks 24x7x9 and 34x7x9; flat at +-8 and dry at +-5 | data/ror/worldgen/placed_feature/redwooddeadtree.json:6; data/ror/worldgen/configured_feature/redwooddeadtree.json:10 | very strong: deadfall as cover and forage |
| XC236 | Waterside-only horsetail with no custom code | 1/10 chunks, 200-250 tries, grass below and water at any of 5 sample offsets | data/ror/worldgen/placed_feature/horsetail.json:6,37; data/ror/worldgen/configured_feature/horsetail.json:8 | very strong datapack trick |
| XC237 | Fern and flower patches | ferns: count 10, rarity 1/32, 64 tries; violet/trillium count 4, 40 tries; snowflower count 2, 2 tries (rare) | data/ror/worldgen/placed_feature/widefern.json:10; data/ror/worldgen/configured_feature/snowflower.json:4; data/ror/worldgen/configured_feature/trillium.json:4; data/ror/worldgen/configured_feature/streamviolet.json:4; data/ror/worldgen/configured_feature/ribfern.json:4; data/ror/worldgen/configured_feature/rollfern.json:4; data/ror/worldgen/configured_feature/whipfern.json:4; data/ror/worldgen/configured_feature/redwoodbush.json:4; data/ror/worldgen/configured_feature/widefern.json:4 | density table |
| XC238 | Riverbed dressing | mud disks radius 4, 6/chunk over dirt/gravel/sand; seagrass 20-40 and tall seagrass 20-30 with water-above checks | data/ror/worldgen/placed_feature/mud_disk.json:6; data/ror/worldgen/configured_feature/mud_disk.json:21; data/ror/worldgen/placed_feature/seagrass.json:11; data/ror/worldgen/placed_feature/tall_seagrass.json:11; data/ror/worldgen/configured_feature/tall_seagrass.json:5; data/ror/worldgen/configured_feature/seagrass.json:7 | wetland feel |
| XC239 | Shipped but unreferenced templates | 14 palm trees (two identical sets, about 93 percent saved air), seagrass1 and 3-5 (kelp columns up to 12), giga_hidden 15x15x20 (378 sand, 1 dead bush; reads as a buried ambush mound [inf]) | data/ror/structures/palmtree_1.nbt, data/ror/structures/palmtree_2.nbt, data/ror/structures/palmtree_3.nbt, data/ror/structures/palmtree_4.nbt, data/ror/structures/palmtree_5.nbt, data/ror/structures/palmtree_6.nbt, data/ror/structures/palmtree_7.nbt, data/ror/structures/1_palmtree.nbt, data/ror/structures/2_palmtree.nbt, data/ror/structures/3_palmtree.nbt, data/ror/structures/4_palmtree.nbt, data/ror/structures/5_palmtree.nbt, data/ror/structures/6_palmtree.nbt, data/ror/structures/7_palmtree.nbt, data/ror/structures/seagrass1.nbt, data/ror/structures/seagrass3.nbt, data/ror/structures/seagrass4.nbt, data/ror/structures/seagrass5.nbt, data/ror/structures/giga_hidden.nbt | ambush-pit structure idea; strip air from templates |

## How it works

**A. Melee hit volume** (XC3, XC4, XC5)
- State: attacker yaw; per species front length F and width factor W; per attack cube side s, height h, minimum and maximum reach.
- Steps: (1) bearing a of attacker relative to the target's body yaw. (2) extra = max(0, F x cos(a x W, clamped to +-90)). (3) bound = abs(atan((F - s) / reach)); yaw correction = bearing to target clamped to +-bound. (4) centre = attacker position + direction(yaw + correction) x clamp(distance, min, reach + extra), raised by h. (5) every living entity whose box meets the s-sized cube, passing the friend filter, line of sight and the hit-once list, takes damage.

**B. Rhythm-learning parry** (XC49)
- State: a timer since the last hit; three recent intervals; a smoothed beat; up to three "weapon signatures" (keyed by damage amount), each with a learned delay, a charge and a random term; accuracy; a fuse.
- On each hit taken: store the interval in slot n mod 3; beat = (3 x newest + 2 x previous + 1 x oldest) / 6.
- Find the signature for this damage amount (add if fewer than three). If the observed interval is within 8 t of the learned delay, charge += random(0 .. accuracy/2), capped at accuracy + 12; else charge -= min(half the error, 20). New delay = (2 x interval + old delay) / 3.
- A random draw in 0..charge above 10 arms the parry: fuse = clamp(round(delay - random(1..4) + random(-10..10)/(1 + accuracy)), 1, 2 x delay); accuracy rises by 1.
- The fuse counts down; at 1, if the attacker is in front and close, the parry window opens. Out of combat the memory is cleared.
- In game: clicking at a steady tempo gets countered more and more often; breaking tempo or switching weapon resets the advantage.

**C. AI swim intercept** (XC182)
- State: target position and motion, a ticks-below-target counter, a turn speed.
- Steps: lead the target sideways by width x 30 / (distance - width) degrees. In ambush (counter > 60) approach on an offset heading up to 108 degrees, scaled by how close it is (180 x min(0.6, (50 - d)/30)), which makes a closing circle. Pitch = atan toward the target's eyes, eased by 0.6 or 2 degrees per tick up to 90. Far (> 80) switch to fast swim. Thrust = SWIM_SPEED x (0.007 / 0.009 / 0.010 / 0.011 by mode) + 0.001 x jump charge; a steep upward pitch (<= -31) allows a breach.

**D. Pack stalking ladder** (XC77)
- State per animal, copied between packmates on the same prey: level 0-4, threat (negative = bolder), harass patience, chase charge, avoid timer, fearless flag.
- 0 to 1: pack healthy. 1 to 2: threat clock runs out, or prey is busy. 2/3: circle; advance when the prey looks away or flees, retreat when looked at; patience and threat push the level up. 4: always commit. Any level: hit means step back; below 40 percent health the whole pack stands down.
- Each bite ends in an avoid period, so the pack takes turns without any scheduler.

**E. Follow-the-leader tail** (XC165)
- Each segment keeps a world point. Every tick: aim point = 3 blocks behind the parent along the parent's yaw; move the stored point toward it by distance x stiffness; limit its angle from the parent to the joint maximum; put it back at length 3; bone rotation = wrapped angle difference x gain, clamped.

**F. Threat arithmetic** (XC64)
- mine = my health / foe attack; theirs = foe health / my attack; flee if mine - theirs is below the animal's courage value (rolled once per animal, -15 to +4).

## Faults not to copy

| Fault | In-game symptom | Row |
|---|---|---|
| Damage is queued as server closures, not tied to the attack state | hits land after the attacker is dead, stunned or interrupted; lost on reload [inf] | XC2 |
| Timers and per-tick values held in synced entity data and string NBT | constant packets, typo-prone keys, casts everywhere | XC1 |
| `== Double.NaN` used as "not initialised" (always false), e.g. BrachTick:77 | the intended first-time value is never set | XC32 |
| Swapped random bounds | fixed cooldowns where variety was meant | XC32 |
| max() used where min() was meant | knockback resistance has no effect | XC51 |
| Horn drop not edge-triggered | horn items pile up [inf] | XC67 |
| Missing sacs alias index 0 | shearing or bursting removes nothing or the wrong sac | XC131 |
| Wrong entity in Wolf check and steal cooldown | rule silently never applies | XC122, XC120 |
| Living-tick subscribers that only return booleans or serve one species | every living entity pays for them every tick | XC194 |
| 50 to 100 block entity searches with sorting, some every tick or every frame | frame and tick cost grows with mob count | XC7 |
| Sounds and tweaks run through `/playsound` and `/data merge` | command parsing per call, odd permissions, log noise | XC105 |
| Same sound played 2 to 4 times for loudness | clipping, extra packets | XC145 |
| 2000 particle packets per stomp | network spike | XC150 |
| Client class use inside procedures that also run on the server (game-mode checks) | dedicated-server class loading risk [inf] | XC128 |
| Camera distance and health bar synced from server every tick | constant player-data packets | XC190, XC195 |
| Shake re-rolls every 5 frames | shake speed depends on frame rate | XC199 |
| Reflection into sky effects, exceptions swallowed; dead fog copies | breaks silently with shader or sky mods | XC201, XC202 |
| Portal helper scans one column | mob can arrive in lava, void or rock | XC183 |
| Instant passenger kill; percent-health roar | unavoidable deaths | XC153, XC147 |
| Spawn rule always true; spawns listed twice | mobs in bad places; double rate | XC103, XC231 |
| Logs outside #logs, hardness 20, stone sounds on wooden doors, air-based stairs | other mods ignore the wood; very slow chopping | XC228, XC209, XC212 |
| Unobtainable ingredient, unused templates shipped | dead recipe, jar bloat | XC222, XC239 |

## Ten strongest ideas

1. Rhythm-learning parry: the animal times your hits and counters the next one (XC49).
2. Guard pool on the frontal arc that breaks a horn, drops it and regrows it: non-lethal harvest plus visible injury (XC66).
3. Pack stalking ladder tied to where the player looks: freeze when watched, strike a turned back, stand down when hurt (XC87).
4. Courage-weighted hits-to-kill comparison decides fight or flight per animal (XC64).
5. Per-animal personality rolls that drive combat timing, ready to become inherited genes (XC33).
6. Attack ranges that calibrate themselves from hits and misses (XC38).
7. Anger counter with a visible warning tier and a warning tail swat before a gentle giant turns (XC141).
8. Finite visible defence sacs that burst to dazzle, and can be sheared at a risk (XC130).
9. Thief with tiered wariness, food theft, recoverable loot and shield counterplay (XC118).
10. Waterside and deadfall worldgen from plain datapack files: offset water predicates and authored log structures (XC236).

## Structure inventory (`data/ror/structures`, name: bytes, size x*y*z)

- Giant trees: 1redwood 2417, 12x43x12; 2redwood 2395, 10x45x11; 3redwood 2268, 10x43x10; 4redwood 2559, 11x47x10; 5redwood 2831, 11x48x10; 6redwood 2571, 11x48x10.
- Small trees: 7redwood 579, 7x22x7; 8redwood 584, 6x23x7; 9redwood 561, 7x21x7; 10redwood 561, 7x22x7.
- Stumps: 11redwood 2544, 15x21x16; 12redwood 2232, 15x20x16; 13redwood 1462, 15x20x16. Fallen logs: 14redwood 1524, 24x7x9; 15redwood 1815, 34x7x9.
- Palms (palmtree_N and N_palmtree are pairs of the same size): 1: 4584, 10x19x9; 2: 3385, 8x17x9; 3: 4556, 10x19x9; 4: 4897, 10x19x10; 5: 2398, 9x10x9; 6: 2379, 9x10x9; 7: 2591, 9x11x9.
- Water plants: seagrass1 130, 1x1x1; seagrass2 173, 1x2x1; seagrass3 183, 1x8x1; seagrass4 191, 1x10x1; seagrass5 194, 1x12x1.
- giga_hidden 11981, 15x15x20.
