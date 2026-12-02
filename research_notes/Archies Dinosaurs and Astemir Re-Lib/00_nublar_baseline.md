# Nublar baseline: what exists and what is planned

Lookup sheet. Written 2026-12-02 on branch m1/fossil-to-egg. It reports only what the files say.
No proposals here.

Short names for paths:
- **BL** = `docs/plan/engineering-backlog.md` (line numbers as read on 2026-12-02)
- **FS** = `docs/plan/feature-specs.md`
- **AL** = `docs/plan/art-list.md`
- **PP** = `docs/project-plan.md`
- **J** = `common/src/main/java/net/dumbcode/projectnublar`
- **MOD** = `common/src/main/resources/assets/projectnublar`

## 0. Versions and state

| Item | Value | Source |
| --- | --- | --- |
| Minecraft | 26.2 (range [26.2, 26.3)) | `gradle.properties` |
| Java | 25 | `gradle.properties` |
| NeoForge | 26.2.0.93 | `gradle.properties` |
| Fabric API / loader | 0.161.0+26.2 / 0.20.1 | `gradle.properties` |
| GeckoLib | 5.5.6 on NeoForge. Fabric 5.5.5, because 5.5.6 was not published for Fabric | `gradle.properties` lines 43-46 |
| SmartBrainLib | 2.0.3 | `gradle.properties` |
| Architectury API / Balm | 21.1.12 / 26.2.0.9 | `gradle.properties` |
| Mod version | 0.0.27 | `gradle.properties` |
| Species | 6: Tyrannosaurus, Velociraptor, Dilophosaurus, Triceratops, Brachiosaurus, Gallimimus | `MOD/geckolib/animations/entity/*.animation.json` (6 files) |
| Milestone | M0 done. M1 in work (F1.1 and F1.10 merged). M2 Dinosaurs not started | PP "Milestones" |

- Dinosaurs never spawn naturally. Cloning is the only source. (BL "Global constraints", Spawning)
- Libraries first. Call SmartBrainLib 2, GeckoLib 5 and Balm hooks. Never fork them. (BL "Global constraints", "Libraries first")
- No GeckoLib additive controllers. They drop a keyed bone's model rotation (D341). (BL line 4069)
- Research on an outside mod ends in own code from a spec, never a dependency. (memory `no-new-dependencies-from-mod-research`)

## 1. Dinosaur AI

### 1a. Exists in code

| Class (under `J/entity/dinosaur/`) | What it does |
| --- | --- |
| `Dinosaur.java` | Base entity. `TamableAnimal`, `GeoEntity`, `SmartBrainOwner` (line 132). Registers sensors (`getSensors`), always-on behaviours, idle behaviours. SmartBrainLib 2 ticks the brain (class Javadoc) |
| `CarnivoreDinosaur`, `HerbivoreDinosaur` | Diet base classes |
| `carnivore/` Tyrannosaurus, Velociraptor, Dilophosaurus. `herbivore/` Brachiosaurus, Triceratops. `omnivore/` Gallimimus | The six species classes |
| `ai/sensor/NearestWaterSourceSensor`, `NearestFeederSensor`, `NearbyDinosaurSensor` | Block and entity sensors. Radius 20 for water and feeder. `Dinosaur.getSensors` also adds `NearbyBlocksSensor` (fence, radius 10, scan rate from config), `NearestItemSensor`, `NearbyLivingEntitySensor` |
| `ai/task/Eat`, `Drink`, `Rest`, `EatFromMeatFeeder`, `WalkToNearestFeeder`, `SetWalkTargetToWaterSource`, `SetWalkTargetToFoodItem`, `SetHunting`, `SetMateFromNearbyDinosaurs`, `StartTurfWar` | Needs and mating behaviours |
| `ai/behavior/need/SoloHuntingBehaviour`, `SoloHuntRoamBehaviour` | Solo hunt and roam (40 blocks out, 7 up or down) |
| `ai/behavior/action/ThreatDisplay` (`new ThreatDisplay<>(34)`), `DinosaurLookAtTarget`, `GettingUpFromRestBehaviour`, `IdleAnimationBehaviour`, `BreakFenceBehaviour` | Action behaviours |
| `ai/behavior/social/` `DinoGroup`, `GroupManager`, `JoinGroup`, `Dominance`, `ChallengeGroupLeader`, `FollowFormation`, `LeaderJourney`, `LeaderTrail`, `JourneyPolicy`, `GrazeSchedule`, `HerdState`, `HerdNeeds`, `HerdSpacing`, `HerdTimings`, `HerdArea`, `HerdBodies`, `LargeCarnivoreFight` | Herds, leader, journeys. Herd steps P1-P13 done and reviewed (BL line 4784) |
| `J/api/dinosaur/SpeciesData.java` | Datapack record, blocks: stats, group, breeding, growth, behaviour, diet, fossil, movement, look, carried_over. `Behaviour` holds `activityWindow`, `sleepWindows`, `shiftedSleepWindows`, `callIntervalTicks`, `stressThreshold`, `fleeOrStand`, `personalSpaceRadius` (lines 472-482). Six files in `common/src/main/resources/data/projectnublar/species/` |
| `J/api/dinosaur/ActivityWindow`, `SleepWindow` | Sleep window types |
| `J/util/DinoNeedsUtils.java` | Need maths. Known defects listed in BL lines 4414-4419 |

- Fence awareness: `ai/util/FenceAwareNavigation`, `FenceAwareNodeEvaluator`. Electric fence is `PathType.FENCE` (impassable) unless every need is zero (`FenceAwareNodeEvaluator` Javadoc). BL line 5689 plans to delete that trigger.
- One-shot actions (call, sentry, startled) go as one synced byte: `animation/OneShotAction`, `OneShotState`, `StartleWatch` (`OneShotAction` Javadoc).
- Debug tools: `J/item/DebugStick`, `HerdDebugVisuals` (sends vanilla particles to the holder, line 261).

### 1b. Plan

| Topic | Plan says | Where |
| --- | --- | --- |
| Activity ladder | SBL2 activities in order: CORE, AVOID, FIGHT, HUNT, FEED, REST, HERD_TRAVEL, BREED, SOCIAL, IDLE. Start and stop conditions use memories, no per-tick polling | BL line 2996 |
| Needs | Hunger, thirst, stamina, sleep, stress. Loneliness is a stress cause, not a need | BL lines 4400-4401 |
| Need bands | SATISFIED / WANTS / URGENT / HARMFUL. Hunger and thirst lines 0.75, 0.25, 0. Stamina 0.75, 0.33, 0 | BL line 3030 |
| Rates | Hunger empty in 2 days. Thirst 1 day. Stamina drain 60 s running. One bite per 60 ticks | BL lines 4404-4410 |
| Stress | Calm / uneasy / stressed. Threshold 50 per species. +2 per cause per 1,200-tick step. Causes: hungry, thirsty, alone | BL lines 4428-4440 |
| Contentment | Pure score, 7 parts (weights hunger 20, thirst 20, rest 10, company 15, stress 15, health 10, safety 10), bands 70 and 40, hysteresis 5. Growth x1.10 content, x0.75 distressed. Never a gate: stress stays the gate | BL lines 3170-3199, 3272 |
| Hover box | Players see a mood face and worst-need icon within 24 blocks. Exact numbers on the Debug Stick only | BL line 3188 |
| Idle pool | Weighted `OneRandomBehaviour` per species (weights 6,1,2,2,1,1,2). Stress band scales weights. A missing clip drops the act | BL lines 3081-3112 |
| Ambient calls | One scheduler per animal, interval per species (Velociraptor 1,200, T. rex 6,000 ticks), +-50 % jitter | BL lines 3051-3058, 3113 |
| Sleep | `SmartBrainSchedule.byDaytime`. Diurnal 16,000-24,000. Cathemeral windows per species. +-500 tick offset per animal. Drowsy 1/30, rouse 1/240 per second. Full sleep 6,000 ticks. Damage sets 200-tick wake lock and 6,000-8,000 tick cooldown. Starving or hunted animals stay awake | BL lines 3069-3078, 4477-4489 |
| Hunting | Solo, pair (T. rex), pack (Velociraptor, Dilophosaurus). Pack slots at 0, +-60, +-120, 180 degrees, radius 6. Chase ends at 0 stamina, cooldown, restart above 0.33 | BL lines 4467-4475, 4961-4973 |
| Stalk and ambush | Walk 0.5 beyond 8 blocks, sprint or pounce at 8. Ambush cover 600-1,200 ticks | BL lines 4976-4984 |
| Herds | Leader journey every 2-5 min, 156-314 blocks, legs of 24. Wedge 1-3 abreast, single file in corridors. Journey needs 75 % stamina. Herd water trip (D273) | BL lines 4789-4806, 4900 |
| Leader, dominance | Dominance from size, age, aggression gene. Contests use `ThreatDisplay`, no damage. Pack collapse and split rules | BL lines 4944-4959 |
| Shared feeding | `FeedingSpots`, claims on a feeder registry, wait queue, `FoodClaims` map (200 ticks). No fights at a source | BL lines 3126-3168 |
| Fear and flee | Temperament table (aggressive, neutral, passive, scared). Flee species run to a point 16 blocks away at speeds 1.25 and 1.4. Standing species warn then attack | BL lines 3060, 5251-5283 |
| Attack design | "Display and attack run as one track: display clip, one hit tick with the cone test, recovery." A `hit` marker in each attack clip sets the hit tick (D335). Arc 90 degrees. `attack_reach` counts from the striking bone | BL lines 5229, 3512-3517 |
| Detection | Sight sensor (20 ticks, view cone, sneak x0.8) and sound (`VibrationSystem`). Chance 25 / 40 / 60 / 85 % by activity. One roll per 200 ticks | BL lines 5203-5215 |
| Warnings | T. rex roar. Velociraptor roar. Triceratops roar, `ramwindup`, `ram`. Brachiosaurus roar, tail whip, stomp. Gallimimus calling, flees. Dilophosaurus intimidate, then `spit` | BL lines 5236-5249 |
| Spit | Target within 10 blocks, 20 ticks line of sight. Server event at tick 20 of 40. Projectile 1.5 blocks per tick. 4 damage, 600 ticks blindness | BL lines 5316-5324 |
| Taming | Trust 100 tames. +1 per minute within 16 blocks. Hand-feed +10. Only below stress 20. Commands: follow, stay, defend | BL lines 5285-5301 |
| Breeding | Five gates, mate search, gestation 24,000 ticks, clutch sizes, heredity function | BL lines 4992-5065 |
| Brain code rules | `shouldKeepRunning` override, cooldowns on the animal, one score scale, hysteresis, no log calls in tick paths | `docs/java-best-practices.md` lines 282-300; BL lines 4986-4990 |

### 1c. Deferred or ruled out

- Turf wars and false eggs: `StartTurfWar` and `LargeCarnivoreFight` stay disconnected (BL line 4765).
- Scent and scent trails. Movement-based vision. Taming by stun and calming food. (BL lines 5190-5195)
- Crouch before a pounce, until a crouch clip exists. (BL line 4766)
- Fully aquatic swimming and flight. (BL line 3015)
- Fence attacks from needs or stress. Overcrowding stress. Enclosure space and block comfort as stress. Shelter search before sleep. Disease. (BL lines 3235-3245, 4383-4387)
- Contentment as a gate for breeding, taming or aggression. (BL line 3237)
- Look-around clips on a second controller (D14). (BL line 3244)
- Pteranodon flight: Unassigned backlog. (BL line 6840)

### 1d. Open

- Values marked "proposal, lead decides" in F2.0 (idle weights, idle graze hunger 0.01). (BL lines 3085, 3255-3262)
- Two-rule ring prototype for packs (D431): keep only if it removes code. (BL line 4974)
- `breeding.cap_per_area` stays 0. (BL line 5003)

## 2. Pathfinding and movement for large animals

### 2a. Exists in code

| Class | What it does |
| --- | --- |
| `J/entity/dinosaur/ai/util/FenceAwareNavigation`, `FenceAwareNodeEvaluator` | Dinosaur navigation and node evaluator. `Dinosaur.createNavigation` (line 1056) |
| `ai/behavior/social/HerdMoveControl` | Vanilla move plus a herd layer: context steering over 12 headings, cadence staggered by entity id, evaluation cap per tick (Javadoc) |
| `ContextSteering`, `BodyFit`, `ClearanceBox`, `GroundSupport`, `FallbackBudget`, `ProgressMonitor`, `TravelOrder`, `HerdSpacing`, `GroundSpeed`, `RunGait`, `TurnEasing` | Body-fit probes, cliff-edge rules (P12c), stuck and fallback paths, eased turning |
| `J/entity/dinosaur/DinoBodyRotationControl` | Eased body yaw (`Dinosaur.createBodyControl`, line 1112) |
| `Dinosaur.IS_SWIMMING_STATE` (line 268) | A synced swimming flag. No wade logic found in code |

- BL line 4785 says P12c (cliff edges, `GroundSupport`) is "not built, tested or reviewed". The class exists with Javadoc; its review state is unverified.

### 2b. Plan

| Topic | Plan says | Where |
| --- | --- | --- |
| Movement box | From render-scaled torso and legs. Gallimimus 0.80 x 2.39. Brachiosaurus adult 3.68 x 8.87, stays in open ground | BL lines 4826, 4859-4880 |
| Turning | Tight ground: stop, turn, walk. Open ground: slow while turning. No turning on the spot for any species (D346): turn rate falls with ground speed, a standing animal turns only while its legs step | BL lines 4863-4865 |
| Stuck ladder | Stuck at 60 counted ticks with trying >= a third of the window. Rung tests 8 directions, up to 8 steps. Last rung snaps to a clear spot | BL lines 4919-4927 |
| Path fixes | Arrival test, box-sweep shortcut. Path start at footprint cell (D387). Path out of cactus, fire, powder snow at cost >= 8. No search below world floor | BL lines 4857, 4915-4917 |
| Path budget | Node multiplier `min(1, cap / (max(follow range,16) x 16))`, cap 200. One large-species path per herd per tick. A second search in one tick after a failure is throttled. Column cache around `BodyFit` | BL lines 4881-4912 |
| Step height | `max(1, ceil(height/2)/2)`: Gallimimus 1.0, Brachiosaurus 2.5. Fence-like blocks set 0 | BL lines 4913-4914 |
| Leaves | Per-species pass, break or solid filter. Only the main box breaks leaves. Large species break logs only when charging | BL lines 4854-4872 |
| Wading, swimming | Wade while water <= 0.55 of body height (D382). Wade speed 90 % of land speed (D383). Deeper: swim. Brachiosaurus wades while most of its neck is above water | BL lines 3425-3439 |
| Water cost | Deep water costs more, scaled by the underwater gene. A cost, not a wall. Wadeable water costs less (D383) | BL lines 3425-3428 |
| Climb-out | Deep water: look for a dry ledge in a 12 x 4 area, at most 6 path tests, stop after 600 ticks (D384) | BL line 3436 |
| Water retry | A failed walk to food, water or feeder near water retries once with lower water cost (D384) | BL line 3437 |
| Speeds | Per-species walk, run and switch speed in `SpeciesData.Movement` (all optional today). Values open (D292) | `SpeciesData.java` lines 573-590; FS "Open questions" |
| Gait mix | Walk and run clips mix by speed around the switch speed (D411) | BL line 4361 |
| Fenced herd | Journey targets from the reachable area, bounded fill of 6,000 blocks | BL lines 4891-4893 |
| Far animals | Distance band 0 within 64 blocks, 1 within 128, 2 beyond. Far animals still walk at full speed | BL lines 6632-6641 |

### 2c. Deferred or ruled out

- Pathfinding on a thread pool. A presized visited-block set through a mixin. (BL lines 6688-6690)
- Leader's fight chase as an urgent trip. Leader's water and food detour on a journey. (BL lines 4772-4773)

### 2d. Open

- D297 (charge a search by node limit) and D298 (repair a stuck path near the agent): register rows with a default. (BL lines 7536-7537)
- D292 walk, run and switch speeds: value open. (BL line 7524)
- A nudge item if animals still stall at nodes (D388). (BL line 4918)
- Re-test spinning on block edges after the arrival fix. (BL line 3421)

## 3. Territory, home range, paddock, fence awareness, nesting

### 3a. Exists in code

- Fence awareness: `FenceAwareNavigation`, `FenceAwareNodeEvaluator`, `BreakFenceBehaviour`, and the fence `NearbyBlocksSensor` in `Dinosaur.getSensors`.
- Fence blocks and renderers: `J/block/ElectricFenceBlock`, `ElectricFencePostBlock`, `J/client/renderer/ElectricFenceRenderer`, `ElectricWireRenderer`.
- Species key `personalSpaceRadius` in `SpeciesData.Behaviour` (line 478).
- `HerdArea` is the herd's grazing area (BL line 4807), not a territory.
- No nest block and no territory class exist. `NestBlock` is "new" in BL line 4749.

### 3b. Plan

| Topic | Plan says | Where |
| --- | --- | --- |
| Territory | **No home territory** (D166). "Territory" became a personal-space radius by body size (D165): T. rex 10, Brachiosaurus 10, Triceratops 8, Dilophosaurus 6, Velociraptor 6, Gallimimus 5 blocks. `territory_radius` and `Mob.restrictTo` are removed | BL lines 7343-7344, 5192-5193, 5263-5272 |
| Roam | A hungry carnivore group journeys for prey. Otherwise the leader roams its home area near its spot. "Beta has no home territory." Roam radius is a config value | BL lines 4896-4899 |
| Herd area | 6 x graze-square area (radius x sqrt 6). Gallimimus 14.4 blocks for 5 animals | BL line 4807 |
| Paddock | "First paddock" advancement fires on a closed powered loop around a dinosaur (D203). No paddock block or enclosure marker | BL lines 6157-6192, 6881 |
| Fence rules | Only the T. rex breaks a fence, only an unpowered one, 50 % rule (F29). No animal breaks a live fence. Other animals climb an unpowered wire (F26, F29). Vanilla fences and walls hold dinosaurs and cannot be broken | BL lines 5656, 5692, 4873 |
| Escape | A hyper-intelligent animal that notices a dead fence section walks there and climbs out | FS F2.0 "At a glance" (line 1502 on) |
| Nest | Female builds a nest from local vanilla blocks (leaves in forest, sand in desert, gravel by water) by block tag per biome group. Nest stays after hatch and is reused. Nest eggs hatch after 72,000 ticks. Adults guard nest and young | BL lines 5016-5052 |
| Young provoke | A player noticed near a baby or egg provokes the parents at any distance they can see | BL line 5275 |
| Fence height | The species page lists the fence height that body and jump need. A strong jump edit clears the 3-block fence, stays below the 8-block fence | BL lines 3490, 3217 |

### 3c. Deferred or ruled out

- Home territory (D166). Turf wars. Enclosure space as a stress input. Gates and the overhanging fence. Decorative fences. The enclosure marker and park signs. (BL lines 5192, 5551-5553, 6881)

### 3d. Open

- Roam radius for carnivore groups: "a config value in the task plan". (BL line 4899)

## 4. Animation

### 4a. Exists in code

| Class (under `J/entity/dinosaur/animation/`) | What it does |
| --- | --- |
| `DinoAnimator` | Picks clips on the client. Two controllers: `movement` (stand, walk, run) and `main` (priority: dead, flinch, roar, attack, one-shot, sit, get up, rest, drink, eat, swim, idle). Blends over `MOVEMENT_TRANSITION_TICKS`, `MAIN_TRANSITION_TICKS`, shorter `REACTION_TRANSITION_TICKS` for flinch and attack (Javadoc) |
| `AnimationChoice` | Ordered candidate clips. First one the species has wins, or random for variants |
| `RestartableAnimationController` | GeckoLib controller subclass. Hands over the pose when a clip stops. Uses 5.5.6 internals (BL line 4359). Test `ControllerHandOverTest` |
| `MovementGait` | Stand, walk or run from smoothed ground speed. Hold time. Leg-cycle rate against stride |
| `IdleSway` | Always-on breathing sway on `hips, neck1, head, tail1-3`, Gallimimus amounts for all species |
| `OneShotAction`, `OneShotState`, `StartleWatch`, `DinoOneShots` | Server-timed call, sentry, startled |
| `J/util/DinoAnimationUtils`, `DinoAnimationAvailability`, `DinoAnimationLengths` | State flags, clip lookup, clip lengths read from the classpath |
| `J/client/model/DinosaurGeoModel` | Adds sway in `adjustModelBonesForRender` (`IdleSway` Javadoc) |
| `J/client/renderer/DinosaurRenderer`, `renderer/dinosaurs/*Renderer`, `DinoColourLayer`, `renderer/layer/DinoLayer` | Renderer and colour layers |

- Clip files `MOD/geckolib/animations/entity/<species>.animation.json` (6). Models `MOD/geckolib/models/entity/<species>.geo.json` (6).
- Not in code today (BL "Today in the code", lines 4346-4359): head look, tail lag, foot IK, body pose, neck reach, footfall bounce, control bones, wired keyframe-event sounds. "No bone turns the head: the brain turns the vanilla head, and nothing reads it." (BL line 4354)
- Known clip faults: 7 clips with 0 bones, about 25 clips key older rig bones, Gallimimus `move.walk` slides feet 5-7.5 px. (BL lines 4351-4356)

### 4b. Plan

| Topic | Plan says | Where |
| --- | --- | --- |
| Controllers | Two controllers: movement and action. Head overlay is not a controller (D341). The no-op `dino_secondary_Controller` goes | BL lines 4046, 3797 |
| Blend | Clips crossfade over 4 ticks through GeckoLib transition length | BL line 3576 |
| Clip API | A request fails if the species lacks the clip or the current clip is exclusive. "Start if not playing" and "restart". Hold clips stay on the last frame | BL lines 3567-3569 |
| Events | Clips carry events (name, tick, side). Server runs hit tick and spit release. Clients run client events from the synced start tick. GeckoLib 5 triggered animations and keyframe events | BL lines 3570-3575 |
| Layer order (D333) | 1 clips, 2 head overlay, 3 breathing sway, 4 footfall bounce, 5 body pose (server), 6 leg IK, 7 neck and tail bend (server), 8 head look, 9 neck reach, 10 tail lag. One layer runner, scratch pose, weight 0-1 and fade per layer | BL lines 4040-4063 |
| Head overlay | Short head, neck, jaw, tail clips over walk and idle through a Nublar bone updater, not GeckoLib additive | BL lines 4064-4070 |
| Head look | Brain look target sets server head yaw and pitch. Per-species limits, weight curve over neck bones, critically damped spring | BL lines 4071-4077 |
| Tail lag | Exact damped spring per tail bone, chained, keep-out from legs and ground. Visual only | BL lines 4081-4092 |
| Breathing | Per-species amounts. Rate rises below a third stamina (D338). Per-animal phase from id (D360). Runs before leg IK (D342) | BL lines 4093-4099 |
| Footfall bounce | Light damped spring dip at each foot contact (D347), before leg IK | BL lines 4100-4103 |
| Leg IK | FABRIK solver from the CHAOS branch kept (Mowzie's Mobs terms). Bone writing rewritten for GeckoLib 5 (D334). Ground sampler: 5 points per foot. Full IK within 32 blocks, every other tick 32-48, root-only 48-64, none past 64 (D393). Weight full standing, 30 % running | BL lines 3533-3557 |
| Body pose | Server lifts, pitches and rolls the body to fit ground (D380). Caps: pitch 12 degrees, roll 6 or 8 | BL lines 3583-3591 |
| Neck and tail bend | Server tick within joint limits, synced bend-side byte, GeckoLib updater lerps | BL line 3530 |
| Control bones | One empty bone per model, keyed 0-1 in a clip to scale a layer (D348) | BL lines 4104-4108 |
| Clip checks | Unit test over every clip file (bones exist, no static bones, loops end on first pose, no step over 180 degrees). Pose check with GeckoLib 5 evaluation (D344): foot sink or skid, loop mismatch, poke-through. Bend-budget table per species. Joint fix per species model (D332) | BL lines 3974-4027 |
| Clip bake | Gradle task bakes clip lengths, event ticks, hit ticks and moved bones into tables. Build fails if the animation is newer than the bake | BL lines 3524-3529 |
| Who makes clips | Artist, unless the lead gives a row to an agent (D331). Agent stops after two trade-off rounds | BL lines 4029-4038 |
| Clip list | 2020 board list plus clips Beta behaviours need. Master: spec F2.3 per-species lists | BL lines 3890-3915 |
| Footstep events | Every walk and run clip carries footstep keys naming the foot (D409). Code, not clip keys, starts T. rex breath and growl sounds (D394) | BL lines 4119-4138 |
| Render cost | Far animals hold last pose beyond 32 blocks and skip frames by distance. Layers run within 32 blocks | BL lines 3800-3806, 4110 |
| Input rule | Read entity state once per client tick, keep previous and current, blend by partial tick (D416) | BL line 4111 |

### 4c. Deferred or ruled out

- Animation speed that follows body size (D14). The lead parked it. (PP "Waiting on you" item 2)
- Turn lean (D337): after Beta. (BL line 3886)
- `tranqed` clip (F4.3). Crouch before a pounce. A play clip. Aquatic breach and dive. (BL lines 3881-3886)
- Moving to AzureLib: the lead said no (D403). Its techniques are references only. (BL line 7695)
- GeckoLib additive mode. (BL line 4069)

### 4d. Open

- Fade length, tail thickness, spring values, breathing amounts: "value open, set in the task plan". (BL lines 4060, 4091-4092, 4096)
- D321 (Blender mcblend for clips) and D320 (agent export of 55 rows): lead decision pending. (BL lines 7587-7588)
- GeckoLib issue 917: smooth keyframes may play as linear on 26.2. In-game check D427. (BL line 4000)
- D292 per-species speeds. D411 gait band width. D328 skip leg IK for animals not drawn (default: solve all within 32 blocks). (BL line 7607)

## 5. Particles and VFX

### 5a. Exists in code

- **No Nublar particle type exists.** No `particles/` folder in `MOD`. Particle use today is vanilla only:
  - `J/block/ElectricFenceBlock.java` line 71: `ELECTRIC_SPARK`.
  - `J/machine/FaultSmoke.java` line 108: vanilla `LARGE_SMOKE` through `sendParticles`.
  - `HerdDebugVisuals.java` line 261: debug particles.
- FS F2.3 "Today in the code": "No dinosaur effect exists."
- `DinoColourLayer` draws colour layers per genome. Snow, blood and coat overlays do not exist.
- `MOD/shaders/` holds a dead `incubator_bed` shader that cannot compile on 26.2. (BL line 6595)

### 5b. Plan

All Dino VFX are in Beta. "Every row of Art list → Dinosaur effects is Beta." (BL line 4277)

| Effect | Rule | Where |
| --- | --- | --- |
| Footprints | Client particles or decals. Soft ground only (tag `projectnublar:ground/soft`, D407). Never change blocks | BL lines 4272-4273 |
| Dust trail | Custom particle type, agent-made grey sprites, 4 frames 16x16 (D340). Tint from block under the foot, 30 % paler (D357). Fades near the camera: full at 3 blocks, none at 1 (D398). Start puffs per foot: Velociraptor 4, T. rex 6, Brachiosaurus 7 | BL lines 4211-4227 |
| Walk dust | Every species, every ground, much weaker than run (D374) | BL line 4224 |
| Ground strength | Loose x1.5, hard x0.5 start values (D406, D410) | BL lines 4228-4230 |
| Body-impact dust | Death, Triceratops ram, Brachiosaurus stomp (D404). Uses a `body_impact` clip key | BL lines 4232-4248 |
| Mouth and body | Spit, breath rings on roar (D399), drink drips and splash, blood drips, plant bits, foggy breath, yawn, sneeze, snort, Zzz and bubbles | BL lines 4157-4178, 4193-4198 |
| Water | Splash rings and ripples where a bone crosses the surface. Wet skin darkens and dries in 20-60 s (D368) | BL lines 4175-4176, 4267-4271 |
| Overlays and coats | Snow, bloody mouth, bloody claws, sand, dirt, mud. Coverage 0-1 per animal, client side, no packet. 4 steps (25-100 %) from grey fill-order masks. Bone masks. Patchy on bare skin (D367, D373). Open sky needed (D408) | BL lines 4249-4266 |
| Effect start point | Jaw or snout bone. `RenderPassInfo#addBonePositionListener` on 5.5.5 and 5.5.6, added only on frames where an effect can start (D339, D343) | BL lines 4200-4205 |
| Screen shake | One level 0-1 per client. Camera moves by level squared times smooth noise. Roll 4 degrees, tilt 2.5 at level 1. Never turns player yaw or pitch. Scaled by the vanilla Distortion Effects setting (D324, D395, D396). T. rex, Triceratops, Brachiosaurus only | BL lines 4185-4192 |
| Herd footstep pool | The 4 nearest animals of a species voice every step. The rest add to a herd level (D405). Dust, prints and shake stay per step | BL lines 4139-4147 |
| Long-lived particles | Update every 5th tick when 2+ blocks away, none when out of view (D359) | BL line 4274 |
| Effects quality preset | Low, Medium, High (D356). Default High. Low: particles reduced, shake off, short footprints, glow stays on. Cost label next to each switch. Three single switches: particles (all, reduced, none), screen shake, glow layers. Keys `effects_quality`, `particles`, `screen_shake`, `glow_layers` | BL lines 6663-6672, 6696 |
| Shader policy | **No shader.** No core shader. Textures bake on the CPU. Glow is a plain full-bright texture, no bloom (D355). One `RenderType` per texture, cached | BL line 84, 3708, 3812 |
| Pack-friendly ids | Every particle type, sound event and block has a `projectnublar:` id. Each particle type has `particles/<id>.json` (D362) | BL line 85 |
| Art rule | Dust style: campfire smoke, 16x16, no shine, no dense lumps, no centre dot (D340). Agents make effect art (D330) | `docs/minecraft-art-style-guide.md` lines 113-117; `.claude/rules/art-assets.md` |
| Machine effects | Fault smoke on machines (`FaultSmoke`), glow masks, Sequencer helix light (D316) | BL "Fault mask and feedback" (line 2552), line 7576 |

### 5c. Bedrock particle format and Blockbench tooling

- **No Bedrock-format particle plan was found** in `docs/plan/`, `docs/project-plan.md`, `docs/codebase-analysis.md` or `.claude/rules/`. A search for "bedrock", "molang" and "particle_effect" found only GeckoLib clip Molang notes in `docs/superpowers/plans/2026-10-25-m0.p2-port-to-26.2.md` (lines 1139, 1851).
- The plan names the Java-format `particles/<id>.json` (BL line 85).
- Blockbench tools exist on the dev machine (session tool list, not plan text): `bbmodel_particle_effect`, `bbmodel_particle_pack`, `list_particle_presets`. No plan row uses them for particles. Memory note: `blockbench-mcp-setup.md`.
- Blockbench 5.2.2 with GeckoLib plugin 4.2.5. (`.claude/rules/animations.md`)

### 5d. Deferred or ruled out

- Aquatic breach and dive effects. (BL line 3881)
- Core shader and tint-table shader (D69, BL line 7212). Dead `incubator_bed` shader goes in BH.1 (D364). Pose replay for overlay passes. (BL lines 3708-3709, 6595)

### 5e. Open

- D329: should the particle switch follow vanilla's Particles setting? Default keeps the three-way switch. Decision pending. (BL line 7608)
- Medium preset contents: "set in the task plan (proposal)". (BL line 6667)
- All dust, shake, ring and coat strengths are "set in playtest".
- Check on 26.2: Distortion Effects setting, vanilla rain test. (BL lines 4191, 4269)

## 6. Attachables-like features, riding, taming

### 6a. Exists in code

- `Dinosaur` extends `TamableAnimal` (line 132). Taming logic is planned (F2.6), not found as a feature.
- Bone-bound drawing: `DinoColourLayer` (colour layers). Triceratops horns: `J/client/TriceratopsHorns.java`.
- No saddle, collar, tracker, armor or held-item code for dinosaurs was found.

### 6b. Plan

| Topic | Plan says | Where |
| --- | --- | --- |
| Riding dinosaurs | **No plan found.** The only "ridden" mention is the body-pose fade for "a sleeping, dead, ridden or swimming animal" | BL line 3589 |
| Vehicles | Jeep Wrangler and Ford Explorer have seats and a driver. No dinosaur mounts | BL F4.2 (line 6333) |
| Taming | Trust, follow, stay, defend. Owner safe. Bond breaks on hunger or stress | BL lines 5285-5301 |
| Tracking beacon | Unassigned backlog | BL line 6855 |
| Identification Tag | A DNA-state item (D83), not an animal tag | BL line 7235 |
| Item carrying | F2.7 "item carrying" quirk plays now and then | BL F2.7 "At a glance" (line 5383 on) |
| Overlays on bones | Overlay layers with bone masks (blood, snow, coats, wet skin) through GeckoLib 5 bone visibility | BL lines 3785-3791, 4249 |
| Hover box | Name, mood face, need icons over a looked-at dinosaur | BL line 3188 |

### 6c. Deferred or ruled out

- Riding, saddles, collars, armor on dinosaurs: not mentioned in BL, FS or PP. That is absence, not a ruling.
- The tracking beacon and the tablet: Unassigned backlog. (BL lines 6845, 6855)

### 6d. Open

- Triceratops horn set and colour for an unedited clone: "value open, lead decides". (FS "Open questions", F2.2)

## 7. Gameplay loop and progression

### 7a. Exists in code

- M1 merged: F1.1 fossils and amber, F1.10 shared machine framework (PP "Milestones").
- `J/machine/*`, `J/client/machine/*`. Screens in `J/client/screen/`: Processor, Sequencer, EggPrinter, Incubator, Generator, FossilPouch. Widgets in `J/client/widget/` (GeneSlider, DNASlider and others).
- `J/registry/GeneInit.java`. Fossil sets in `common/src/main/resources/data/projectnublar/fossil_sets`.

### 7b. Plan

| Topic | Plan says | Where |
| --- | --- | --- |
| Core loop | Fossil and amber, extract DNA, edit, synthesise, print egg, incubate, hatch, grow, keep in a powered fenced fed park | PP intro; BL line 700 |
| M1 | F1.1 fossils, F1.2 DNA from animals, F1.3 Fossil Processor, F1.4-F1.6 Sequencer, F1.7 Egg Printer, F1.8 Incubator, F1.9 eggs, F1.10 framework, F1.11 lab power, F1.12 recipes and advancements | BL lines 718-744 |
| M1 exit gate | Fresh survival world to hatched baby with no creative item. About 50 minutes from a 100 % tube at base tier | BL lines 705-716 |
| M2 | Six species live (F2.0-F2.7). Exit: 20 Gallimimus at >= 30 fps (min PC), paddock tick under 25 ms | BL lines 2936-2946 |
| M3 | Fences (1:1 with 1.12.2), power grid, feeders, park recipes | PP "Milestones" |
| M4 | Digsites, Paleo-Illager sites, maps, Jeep, Ford Explorer tours, guns (blocked, D08) | PP; BL F4.1-F4.3 |
| Beta hardening | BH.1 cleanup and performance, BH.2 balance and release | BL lines 6577, 6713 |
| Release 1 | R01 plants and wood sets, R02 four new species, R03 systems | BL lines 6761-6816 |
| Growth | Smooth growth from `growth_days` (T. rex 45, Velociraptor 29, Dilophosaurus 31, Gallimimus 31, Triceratops 47, Brachiosaurus 57). Clock = game time + `skippedTicks` | BL lines 3399-3414, 3599-3606 |
| Special genes | Seven: poison, gender swapping, lysine contingency, camouflage, bioluminescence, hyper intelligence, thermal detection. Quirks. DNA from own dinosaurs | BL F2.7 (line 5383) |
| Advancements | Lab chain, first fossil, DNA, egg, hatch, fully upgraded machine (D137). First amber, species at 50 %, edit, embryo (D148). Park advancements (D203) | BL lines 2905, 7303, 7314, 7388 |
| Screens | Machine screens are in-game Java screens (`nublar-gui`), Material 3 Expressive mock-ups (D309). Hover box on machines and dinosaurs | `.claude/rules/gui.md`; BL line 7563 |
| Species page | A species page template with a stat box (health, attack, hitbox, speed, groups, fence height) | BL line 3490 |

### 7c. In-game documentation

- **No guidebook, encyclopedia or tablet plan in Beta.**
  - "The tablet, the DNA server, hybrids, false eggs": Unassigned backlog (BL line 6845).
  - "JEI or similar recipe integration, a guide book, the tracking beacon": Unassigned backlog (BL line 6855).
  - "Ponder tutorials or a guide book, Create integration": Candidates, not decided (BL line 6873).
- The recipe book unlocks on the first fossil or amber. (BL line 2933)
- D34: a ComputerCraft peripheral after F3.1. Create and Ponder guides wait for 26.2 builds. (BL line 7172)
- The species page template (BL line 3490) has no screen or art described.

### 7d. Deferred or ruled out

- Hybrids, disease, tablet, DNA server, skeleton exhibits, JEI, aircraft, boats, gyrosphere, monorail. (BL lines 6841-6883)
- Gene mutation and sibling-breeding mutation. (BL line 6857)
- Licence and art terms (D09) and guns (D08): Blocked.

### 7e. Open

- PP "Waiting on you": guns (D08), animation speed by body size (D14), artist questions (D91 and Art list questions 1, 4, 5, 7, 9-14, 19, 20, 22). "Nothing blocks the M1 build."
- Lead in-game checks for F1.1: pouch sprite, ore look, overlay flicker, pickup feel and sound, NeoForge client. (PP M1 row)

## 8. Art asset rules

| Rule | Value | Where |
| --- | --- | --- |
| Models | All models stay cuboid. Never polymesh. Mesh tools out for shipped models | memory `cuboid-models-only`; `docs/minecraft-art-style-guide.md` line 19 |
| Entity textures | One texture pixel covers one model unit. No stretching, no mixed resolutions. Top and front lighter, bottom and back darker. As few cubes as possible | `docs/minecraft-art-style-guide.md` lines 105-111 |
| Item and block textures | Item 16x16. Hard alpha 0 or 255. Items 3-9 colours, blocks 4-7 | `docs/minecraft-art-style-guide.md` lines 36-40, 75-76 |
| Bone naming | No project-wide naming rule found. Names differ per species. The plan wants "one bone map per species" (head, neck, tail, leg, foot, jaw or snout, control). Example: `head1` on Brachiosaurus, `legUpperRight` and `thighLeft` on Velociraptor | BL line 4109 |
| Bone splits | A cube inside a larger bone is moved into its own bone by a developer: no new art, no UV change, row is Done | AL line 62 |
| Joint fix | 0.5-1 px overlap at joints, pivot on the joint, hidden filler cube, no texture change. Edit a copy, lead approves, then mod and REPO | BL lines 4014-4019 |
| Species layers | Layer textures per gender. `_glowmask.png` per species through `AutoGlowingGeoLayer`, no `_e` suffix (ETF) | BL lines 3722-3724 |
| Overlay masks | Grey fill-order mask on the species UV map: body, mouth, claw masks per species. Code makes 4 step textures | BL lines 4262-4263 |
| Glow | Plain full-bright texture. Only lights go in the mask. The colour must be in the texture. No state by colour alone (D354) | `docs/minecraft-art-style-guide.md` lines 129-135; BL line 84 |
| Sounds | Under about 10 s: no `"stream": true`. One loudness target per class. True peak <= -1 dBFS. World sounds mono. Block and machine variety from `sounds.json` pitch variants. Dinosaur variety in code (pitch +-0.2, hatchling 1.5) | BL lines 83, 4149-4151 |
| Sound sourcing | New dinosaur sounds from Jurassic World Evolution 3 (lead exception). Sound tool and work folder in `Documents\Minecraft Modding\Sound Files` | BL lines 4124-4125; memory `jwe3-sound-extraction` |
| Subtitles | Roars, calls, threats, hurt, death have `subtitles.projectnublar.<event>` keys. Footsteps, eating, breathing have none (D352) | BL line 4152 |
| No stand-ins | A clip, sound or texture of another species, a copied file, or an empty clip (0 bones) counts as missing | AL "No stand-ins"; BL line 61 |
| Who makes art | Agents: GUI sprites (D310), effect art (D330), joint-fix mock-ups (D332), clips the lead assigns (D331). Never significant new art from scratch | `.claude/rules/art-assets.md`; AL "Rules for all art" |
| Art status | Lives only in the Art list | AL line 5; BL line 87 |
| Style guide | `docs/minecraft-art-style-guide.md`. A pass/fail check list, not a design brief. Every art brief names it. Tags: [measured], [source], [trial], [unsourced] | `.claude/rules/art-assets.md`; guide header |
| GUI | Sprites drawn with `blitSprite`, vanilla `Font`, narration on every widget. Each machine screen follows its own mock-up | `.claude/rules/gui.md` |
| Species texture size | **Not stated** in the files read | none found |
| Clip bones | A clip may key only bones the model has. A keyed bone that never moves is left out | BL lines 3983-3984 |

Gaps the style guide lists: no source or measurement for particle size and fade, tool direction, ore shape, vanilla button states, eye layers, liquids (`docs/minecraft-art-style-guide.md` lines 148-152).

## 9. Performance rules for AI, animation and VFX

| Rule | Value | Where |
| --- | --- | --- |
| Target PCs | Mojang minimum (4 cores, 8 GB, 30 fps Fast) and recommended (60 fps Fancy). Never the developer PC | `docs/performance-baseline.md` lines 5-18 |
| Gate settings | 1920x1080, render distance 12, no shaders, no optimization mods | `docs/performance-baseline.md` lines 20-30 |
| M2 gates | 20 Gallimimus on screen: >= 30 fps (min), >= 60 fps (recommended). 20 animals in one paddock: server tick under 25 ms. 20 animals with all effects: within 10 % of the F2.2 baseline frame time | BL lines 2946, 4344 |
| Full park | 100 dinosaurs at 20 TPS. Load B estimate about 28 ms, target 9-15 ms. Nobody has profiled 26.2 | BL lines 6586, 6604-6606 |
| Brain scans | `onlyScanIf`, scan rate per entity. No always-on block scan | BL "Libraries first" |
| Slow-work intervals | One class. Due when game time + entity id mod interval = 0. Needs 20, group join 40 or 200, grazing 40, water 60, fence sensor 100 ticks (estimates) | BL lines 6619-6630 |
| Distance band | Band 0 within 64 blocks, 1 within 128, 2 beyond. Scan rate `base + band x base + (id & 15)`. Idle cooldown 100 ticks at band 2. A target, threat or fence contact sets band 0 | BL lines 6632-6641 |
| Path cost | Cap 200 nodes. Brachiosaurus search about 5 ms (estimate), Gallimimus 1-2 ms. One large path per herd per tick | BL lines 4880-4882, 4904, 7536 |
| Herd tick | Evaluation cap per group per tick (`DinoGroup.MAX_EVALUATIONS_PER_TICK`). Less garbage per herd tick | BL lines 4885-4886; `HerdMoveControl` Javadoc |
| Animation LOD | Head overlay, bounce, head look, neck reach, tail lag within 32 blocks. IK bands 32, 48, 64. Pose holds past 32 | BL lines 4110, 3538-3543, 3800-3806 |
| Render cost | No garbage per frame (no streams, boxing, Optional). One exception: GeckoLib bone-listener objects (D343). Layer colours baked into one texture. Bone masks | BL lines 3763-3770, 3813-3816 |
| Culling box | Under 204,800 blocks^3 for Sodium | BL line 3422 |
| Part hitboxes | 11-17 parts per species. Fewer parts for far animals (switch at 64 blocks, gap proposed in D326). Chunk-section buckets | BL lines 3502, 3521-3523 |
| Effects | Client side from synced state. No server packet per effect. Long-lived particles update every 5th tick when 2+ blocks away | BL lines 4199, 4274 |
| Packets | Validate on the server. Under 32,767 bytes client to server, 1 MiB server to client | BL "Global constraints" |
| Sync | On change only. Two bytes for need and activity. 12 need floats stay on the server | BL lines 3476-3478 |
| Game time | Timers use game time, not tick counts | BL "Global constraints" |
| Server safety | Per-level maps cleared on unload. No static `Entity` or `Level`. No tick mixin on vanilla bases except the `Entity.collide` filter and part-query mixins. Queued work 8 units per tick (estimate) | BL lines 6643-6653 |
| Fast-path switches | Off switch, compare switch, JVM break property for each fast path | BL lines 6655-6661 |
| Profiling | JFR events (D415), spark (D417), `/tick query` worst ticks (D323 pending), SmartBrainLib profiler sections | BL lines 6600-6617 |
| Machines | Four lab machines add under 2 ms server tick. Client keeps >= 90 % of frame rate | BL line 6615 |
| Other mods | No agent or lead runs Nublar beside another mod (D472) | BL line 6684 |
| Code rule | Never leave known per-tick or per-frame waste. Measure first. Hoist allocations | `docs/java-best-practices.md` lines 245-257 |

### Open performance rows

- D299 skip small cubes far away. Default "skip no cubes". (BL line 7538)
- D323 worst-tick method. D326 hysteresis gaps. D328 IK skip. D329 vanilla particle switch. All "Lead decision pending" with a default. (BL lines 7602-7608)
- BH.1 simpler distance band (one distance 128, factor 4): "the task plan picks one". (BL line 6641)
- Client frame time to draw 100 animals: not yet measured. (BL line 6613)

## 10. Where to look next

| Need | File |
| --- | --- |
| Per-feature rules | `docs/plan/feature-specs.md` (F2.0 line 1502, F2.3 line 2501, F2.5 line 2914, F2.6 line 3030) |
| Decision register | `docs/plan/engineering-backlog.md` from line 7121 |
| Art rows | `docs/plan/art-list.md` |
| Design history | `docs/codebase-analysis.md` section 11 |
| Herd design | `docs/superpowers/plans/2026-10-08-herd-movement-redesign.md` |
| Hitbox and IK design | `docs/dinosaur-hitboxes-and-movement-design.md` |
| Reference mod reviews | `docs/reference-recommendations-review.md`, `research_notes/` |
