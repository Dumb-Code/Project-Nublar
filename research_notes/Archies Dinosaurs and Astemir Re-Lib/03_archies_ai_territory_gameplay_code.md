# Archie's Dinosaurs 1.0.8: server AI, territory and gameplay code

Scope: server-side AI and gameplay of Archie's Dinosaurs 1.0.8 (Fabric 1.21.1) on Astemir Re-Lib. Read-only study of the decompiled source. Nublar side checked with `graphify query`, the Nublar baseline note (`00_nublar_baseline.md`) and the plan.

Short names used below:

- `ad.` = `com.eternal_creations.archies_dino_mod.` (Archie's)
- `rl.` = `com.astemir.astemirlib.re.` (Astemir Re-Lib)
- BL = `docs/plan/engineering-backlog.md`. HM = `docs/dinosaur-hitboxes-and-movement-design.md`.
- Vanilla method names are given in Mojang names. The decompiled jar shows intermediary names (`method_5643` = `hurt`).
- Damage numbers are "multiplier × attack damage attribute". A baby divides the multiplier by 3 (`ad.common.entity.utils.EntityUtils#multiplyDamage`).

The Re-Lib action system (`ActionState`, `ActionSequence`, `SyncedActionHolder`) is in `01_astemir_animation_action.md` section 3. This file covers only how the AI drives it.

---

## 1. AI architecture

**Purpose:** two AI stacks side by side. Five species use vanilla `GoalSelector` goals. Two Warden-like species (Sculkraptor, Sculksaur) use a vanilla `Brain`, not SmartBrainLib. Attacks are timed "actions", not vanilla `doHurtTarget` swings.

### Key classes

| Class | Role |
| --- | --- |
| `ad.common.entity.base.AbstractComplexMob` | Base for tameable species. Extends `Animal`. Holds the action map, locomotion, a component holder, owner UUID, a state byte and a flag byte |
| `ad.common.entity.base.AbstractComplexMount` | Adds a saddle slot, a mount component and rider attacks |
| `ad.common.entity.base.AbstractComplexMonster` | Base for the wild boss (Sculksaur). Extends `Monster` |
| `ad.common.entity.component.EntityComponent`, `EntityComponentHolder` | Composition: `PetComponent`, `MountComponent`. Hooks: tick, aiStep, travel, tickRidden, mobInteract, save, positionRider |
| `ad.common.entity.ai.goal.action.GoalActionSelector` | Base goal. Picks a `WrappedAction` by weight among those valid for the target distance |
| `ad.common.entity.ai.goal.action.WrappedAction` | One attack choice: an action supplier or a runnable, weight, min and max range, own cooldown, condition |
| `ad.common.entity.ai.goal.action.GoalActionMeleeAttack` | Chase and attack. Repath throttle, global attack interval, weighted pick |
| `ad.common.entity.ai.goal.action.GoalChargeMeleeAttack` | Charge state machine: align, warn, charge, attack |
| `ad.common.entity.ai.goal.action.GoalRandomAction`, `GoalActionBlockInteract`, `GoalFlyMeleeAttack` | Random idle actions, eat a block, air attack with retreat |
| `ad.common.entity.ai.behaviour.ActionBehaviour` | Brain behaviour that plays an action and runs while it is active |
| `ad.common.entity.ai.behaviour.CustomMoveSink` | Copy of vanilla `MoveToTargetSink` with a `WALK_COMMAND` memory for owner orders |
| `ad.common.entity.ai.control.SmoothMoveControl`, `SmoothLookControl`, `SmoothBodyControl` | Eased move, look and body yaw |
| `ad.common.entity.ai.goal.GoalHurtByTarget`, `GoalOwnerHurtByTarget`, `GoalOwnerHurtTarget` | Target goals. They switch off while the owner rides the animal |

### Flow of one attack (goal species)

1. `GoalActionMeleeAttack#canUse` runs at most once per 20 game ticks. It needs a live target and a path, or an action that is valid at the current distance.
2. `tick` looks at the target (30°, 30°) and repaths every 4 to 10 ticks, +10 beyond 32 blocks, +5 beyond 16, +15 when the path fails. This is the vanilla `MeleeAttackGoal` cadence.
3. Distance is box-to-box, horizontal only (`EntityUtils#getHorizontalDistanceSqr`). A big body attacks from its edge, not its centre.
4. When the goal interval is over (60 to 80 ticks per species) and the `canAttack` condition is true (usually "no action is active"), `GoalActionSelector#getWeightedAction` picks one valid `WrappedAction` by weight.
5. The action is sent with `SyncedActionHolder#playActionSynced`: one packet to all trackers at the start.
6. The action's `onTick(tick)` callback deals damage at a fixed tick. This is the hit frame (for example Lushsaur headbutt at tick 10 of 15).
7. While the action is active, `isMovementBlocked()` zeroes horizontal travel and `canRotate()` stops the move, look and body controls. `exitTime` starts the fade-out early, so the next move can begin before the clip ends.

```java
WrappedAction tail = WrappedAction.of(() -> mob.actionAttackTail, 0.8F)
    .maxRange(() -> mob.isBaby() ? 4.0 : 7.0);          // weight 0.8, valid up to 7 blocks
GoalActionMeleeAttack.of(headbutt, bite, tail, stomp)
    .speed(1.8).interval(60)                              // one attack per 60 ticks at most
    .canAttack(() -> isNoActiveAction(mob)).build(mob);
```

### Hit resolution

- `EntityUtils#attackTarget`: single target. Checks `isWithinMeleeAttackRange` (box distance to `getAttackRange()`), then hurts and knocks back.
- `EntityUtils#attackForward(mob, radius, cosAngle, kb, dmg, effect)`: area hit. Box inflated by radius, then a flat dot-product cone from the body yaw. `cosAngle -1` = all around, `-0.75` ≈ 139° each side, `0.5` = 60° each side.
- `EntityUtils#breakBlocksForward`: raycast from the eyes, then breaks blocks in a sphere at the impact point (Lushsaur headbutt: reach 3, radius 3).

### Target selection and senses

- Goal species: vanilla `TargetGoal`s. Owner-hurt-by, owner-hurt, hurt-by, then one species "warn" goal (Chorusoatl scream within 15 blocks, Obsidiceratops hunger aggression). `canAttack` blocks same-species untamed pairs and pets of the same owner.
- Brain species: vanilla `NEAREST_LIVING_ENTITIES` sensor plus one custom sensor, the Warden `AngerManagement` map, and a `VibrationSystem` listener (radius 16, per-state game-event tags).
- Player targeting is config-gated per species: `untamed_can_target_players`, `tamed_can_target_other_players` (`AbstractComplexMob#canAttackType`).

### Move, look and body controls (turning large bodies)

| Control | Numbers | Effect |
| --- | --- | --- |
| `SmoothMoveControl#smoothRotlerp` | yaw step = delta × 0.15 to 0.45 per species, min 2.5°, max 45° per tick | No snap turns, no slow crawl at the end of a turn |
| `SmoothMoveControl#tickWalker` | yaw error over 60° scales speed down to 0.3 at 180°. Speed ramps with lerp 0.06 per tick up, 0.25 per tick down | Big animals slow in hard turns and accelerate and brake |
| `SmoothMoveControl#tick3DMovement` | slow-down within max(3, width × 3) of the target, yaw deadzone width × 0.5 | Flyers do not orbit the target |
| `SmoothLookControl` | target point lerp 0.2 to 0.6 per tick, max 15° to 45° per tick | Head eases to the look point |
| `SmoothBodyControl` | moving: body yaw lerps 0.15 to the move yaw. Standing: body follows the head when the head moves over 10° (lerp 0.07 to 0.13). After 15 stable ticks the head-body limit shrinks to 0 | Head leads, body follows, head re-centres |
| `AbstractComplexMob#alignBodyRotationToGrid` | rounds body yaw to 90° | Used by burrowing and wall climbing |

### Numbers

- Default attack range 2 blocks box-to-box. Lushsaur and Obsidiceratops 3, Chorusoatl 3.
- `canUse` throttle 20 ticks. Repath 4 to 10 ticks (+5/+10/+15 rules above).
- Goal intervals: Chorusoatl, Lushsaur, Obsidiceratops, Coralosaur 60 ticks. Therimoss 80.

### Design ideas worth taking

- Range-band attack menu with weights and per-move cooldowns. The selector skips moves whose band does not fit.
- `isMovementBlocked` and `canRotate` as one place that freezes travel and yaw during a sweep, a stomp or a death.
- Box-edge distance for reach, so large bodies do not need a fudge factor.
- `AbstractComplexMob#hurt`: in-wall damage is cancelled. The mob is pushed 0.05 blocks per hit away from the summed centres of the solid blocks around its eyes (box width × 0.8).

```java
if (hurt && source.is(DamageTypes.IN_WALL)) {          // AbstractComplexMob#hurt
    AABB eyes = AABB.ofSize(getEyePosition(), getBbWidth() * 0.8, 1.0E-6, getBbWidth() * 0.8);
    Vec3 walls = Vec3.ZERO;                            // sum of solid block centres it overlaps
    for (BlockPos p : BlockPos.betweenClosed(eyes)) { /* if suffocating: walls = walls.add(p.getCenter()) */ }
    if (walls != Vec3.ZERO) push(walls.normalize().scale(-0.05));
    return false;                                      // no suffocation damage
}
```

### Weaknesses

- Two AI stacks with copied code. `CustomMoveSink` is a vanilla copy. Sculkraptor and Sculksaur AI are near copies of `WardenAi`, variables still named `warden`.
- `WrappedAction` cooldowns only count down while their goal runs (`GoalActionSelector#tick`). A goal that stops freezes every per-move cooldown.
- `AbstractComplexMob#customServerAiStep` calls `componentHolder.tick()`, not `componentHolder.customServerAiStep()`. `PetComponent#customServerAiStep` (the baby health modifier) never runs. Components also tick twice per server tick.
- `ServerConfig.EntityStats#build` never sets `Attributes.ARMOR`. The `armor` config value has no effect.
- `SculkraptorEntity#attackActionTargetEntity` has a `System.out.println` in the hit path.
- Hit ticks are hard-coded numbers per action, apart from the clip files.
- Two goals ship unused: `GoalNearestTargetAction`, `GoalFollowOwner`.
- A Debug Stick right-click tames and saddles any animal (`AbstractComplexMob#mobInteract`).

---

## 2. Pathfinding

**Purpose:** one navigation class for all species that swaps the node evaluator per movement mode, plus a body-wide path shortcut.

### Key classes

| Class | Role |
| --- | --- |
| `ad.common.entity.ai.control.pathfinder.SmoothPathNavigation` | Navigation for every species. Holds one evaluator per mode, picks the mode each tick |
| `ad.common.entity.ai.control.pathfinder.NavigationType` | `GROUND`, `SWIM`, `FLIGHT`, `CLIMB`. Each gives an evaluator, `canUpdatePath`, `canMoveDirectly`, `checkForGround`, `createPath` |
| `ad.common.entity.ai.control.pathfinder.SmartPathFinder` | A* that asks the navigation for the current evaluator |
| `ad.common.entity.ai.control.pathfinder.evaluator.ClimbWallNodeEvaluator` | `FlyNodeEvaluator` that keeps only nodes next to a solid wall or floor |
| `ad.common.entity.mob.sculksaur.ai.SculksaurPathNavigation` | Warden-style override for the boss |

### Flow

1. Each tick `SmoothPathNavigation#tick` asks a supplier for the mode: flying → `FLIGHT`, climbing → `CLIMB`, swimming in liquid → `SWIM`, else `GROUND`.
2. `GROUND.createPath` moves each target to the ground: down through air to the floor, or up out of a solid block (`NavigationType#adjustGroundTargetPos`).
3. `SmartPathFinder#findPath` runs vanilla A* with the mode's evaluator.
4. `followThePath`: node-reached radius = width × 0.5 for bodies wider than 0.75. Vertical tolerance = height × 0.5 for bodies taller than 2 (vanilla: always 1.0).
5. Shortcut (not for `SWIM`): look up to 4 nodes ahead. Skip to the furthest node that `canMoveDirectly` allows.
6. `GROUND.canMoveDirectly`: sweep from here to the node in 0.5-block steps. At each step test every block of a ceil(width) × ceil(height) column set. Any solid block fails the shortcut.
7. `FLIGHT` and `SWIM.canMoveDirectly`: one raycast at half body height.
8. `CLIMB`: if no path exists, it stores `pathToPosition` and steers straight at it.

### Numbers

| Item | Archie's | Vanilla 1.21.1 |
| --- | --- | --- |
| Max visited nodes | min(2048, follow range × 16). Follow range 48 → 768. Chorusoatl 96 → 1536 | follow range × 16, no cap |
| Heuristic weight | 1.5 | 1.5 (same, checked in `PathFinder#findPath`) |
| Node reached (horizontal) | width × 0.5 if width > 0.75, else 0.5 | width / 2 if width > 0.75, else 0.75 − width / 2 |
| Node reached (vertical) | height × 0.5 if height > 2, else 1.0 | 1.0 |
| Shortcut look-ahead | up to 4 nodes, body-wide voxel sweep | next node only, corner-cut test within 2 blocks |
| Repath cadence | goal side: 4 to 10 ticks (+5/+10/+15) | same in `MeleeAttackGoal` |
| Path malus (Sculkraptor) | water 0, lava 8, danger fire 8, damage fire 8, danger other 0, damage other 0 | species default |
| Stuck handling | vanilla `doStuckDetection` only | same |

- No path cache, no per-tick search budget, no repath throttle in the navigation itself. Throttling lives in the goals.
- Wall avoidance: none in paths. Lushsaur and Obsidiceratops break tagged blocks in their box + 1 while charging. Untamed Lushsaur and Coralosaur run `CommonUtil#checkWalls` every 10 ticks, which deletes tagged vegetation inside the box (or turns it to water under water).

### Design ideas

- One navigation, many evaluators, chosen per tick by state. Same idea as SBL's `SmoothAmphibiousPathNavigation`.
- Body-wide sweep shortcut with a short look-ahead.
- Vertical node tolerance from body height, so tall animals do not stall on steps.

### Weaknesses

- `SmartPathFinder#findPath` is a copy of vanilla A*. It drops vanilla's null check on `getStart()`, so a null start node can throw.
- The ground sweep tests a square of ceil(width) blocks around the centre, not the real box. A 3.2-wide body tests a 3 × 3 square (radius 1), so it can still clip corners.
- `ClimbWallNodeEvaluator` allocates a `MutableBlockPos` per node.
- `ObsidiceratopsGoalDrinkLava#findTargetLava` scans 33 × 9 × 33 = 9,801 blocks every 60 ticks. Then it runs one full path search per lava block, nearest first, with no cap.

---

## 3. Territory system

**Finding: Archie's Dinosaurs 1.0.8 has no territory system in its AI.** The word appears only in Archie's dialogue ("We're in dino territory") and in one config key.

### What carries the name

| Where | What it is | Used by Archie's 1.0.8? |
| --- | --- | --- |
| `rl.common.world.gen.Territory`, `TerritoryManager`, `TerritoryBiomeSource`, `TerritorySurfacePainter`, `rl.common.command.TerritoryCommand` | Re-Lib **world-generation** regions: custom terrain cells with spacing, radius, blend width, warp, height band, spawn chance, own biomes, density, fluids, surface and structures. `/territory regen` and `/territory regen chunk` rebuild them | **No.** No Archie's class imports `rl.common.world.gen`. No territory data in the jar |
| `ArchieSettings.should_spawn_near_players_in_dino_territory` + `ad.util.handlers.ArchieHandler#tick` | Spawns the NPC Archie near a player whose biome is in tag `ec_ad:spawns_archie` | Yes. "Territory" = that biome tag |

### The real home-range mechanic: the Sculkraptor nest

`ad.common.entity.mob.sculkraptor.SculkraptorNestEntity`, `SculkraptorEntity#tick`, `SculkraptorEntity.VibrationUser`.

1. **Claim.** Every 80 ticks each untamed Sculkraptor counts other raptors (same owner, alive) within 32 blocks. If there are 3 or more and no nest within a 64-block cube, it tries 20 random spots (±5 blocks, 6 up or down) with `SpawnUtil.Strategy.ON_TOP_OF_COLLIDER`.
2. **Store.** On success every counted raptor calls `restrictTo(nestPos, 32)`. The restriction centre and radius are saved in the raptor's NBT. The nest is a plain `Entity` (1.5 × 1.0) with one synced `HAS_EGG` flag.
3. **Size.** Fixed: home radius 32. No growth, no overlap rule.
4. **Defend.** The nest ticks over every server player. A player within 4 blocks (it compares squared distance to 16) trips it once per 12,000 ticks per player UUID. A trip emits game event `ec_ad:sculkraptor_nest_aggro` (radius 64). Each raptor that hears it adds 200 anger to the player and attacks.
5. **Shown to the player.** No UI. The nest model and the raptors' tendril-click sound when they hear the trip.
6. **Spawning.** Raptors spawn in packs. The nest appears only after 4 raptors meet.
7. **Wandering.** `restrictTo` limits vanilla random-stroll positions (`GoalUtils#isRestricted` in `LandRandomPos`). Brain behaviours that ignore the restriction can leave it.
8. **Taming.** A player takes the egg only when no raptor homed on this nest is within 16 blocks. Players cannot break the nest until it has seen no action for 6,000 ticks. A placed egg hatches tamed to the placer.

Other "home" ideas: Coralosaur nests are world-gen structures (`ADStructures.CORALOSAUR_NEST`). An untamed Coralosaur with no player within 128 blocks for 1,200 ticks buries and despawns. A Sculksaur spawns next to a Warden that has lived 600 to 1,800 ticks, with a world cooldown of 18,000 ticks. Both run from handlers saved in the level data by mixin.

### Fit

- Home territory: **LEAVE.** Nublar ruled it out (D165, D166, BL 7343-7344; "Beta has no home territory", BL 4898). Nublar uses personal space by body size and paddocks.
- Nest guarding: **COVERED.** F2.5 part B: adults guard nests and young, eggs count as young, parents warn then attack a player near eggs (BL 5041-5042). Detection rolls per episode (F2.6, BL 5203-5215) do the job of the per-player trip cooldown.
- Re-Lib world-gen territories: outside this brief (see NEEDS_CONTEXT in the summary).

---

## 4. Per-species AI

Stats: speed, health, knockback resistance, follow range, attack damage, attack knockback (armor is ignored, see section 1). Sizes are width × height.

### Lushsaur (tameable herbivore tank, burrower)

- **Stats:** 0.2, 120 HP, 0.9, 48, 6, 1.0. 3.2 × 3.0, step 1.0. Parts: head and tail 1.5 × 1.2 at ±2.5.
- **Temperament:** flees players who are not sneaking within 15 blocks (`GoalAvoidEntity`: best of 10 escape points). Hides from raiders within 10 blocks. Fights back when hurt.
- **Attacks:**

| Move | Clip | Hit tick | Damage | Range | Notes |
| --- | --- | --- | --- | --- | --- |
| Headbutt | 0.75 s | 10 | ×1.83 | 5 | breaks tagged blocks: reach 3, radius 3 |
| Bite | 0.79 s | 8 | ×1.17 | 5 | |
| Tail swing | 1.96 s | 20 | ×1.5, kb ×1 | 7 | cone r4, cos −0.75. Locks yaw and travel |
| Tail stomp | 1.25 s | 18 | ×0.83 | 7 | 360°, r6, Dazed 60 ticks |

- **Charge:** speed 2.5, only when the target is ≥ 6 blocks away. Roar warning 46 ticks. Charge for up to 140 ticks. Cooldown 100 ticks. Ends with a headbutt or bite.
- **Special:** bury (chance 0.33, cooldown 800). Buried: 3 hits before it erupts with emerge + tail stomp (`ActionSequence`). 75 % of arrows deal no damage. Warden and Iron Golem damage ×0.1. Eats tagged blocks (interval 400). Drops a "mace" (tail club); while missing, tail moves are off.
- **Taming:** glow berries. 5 feeds, then 1 in 5 per feed. Baby health ×0.375 (never applied, see the bug in section 1).

### Obsidiceratops (tameable lava ceratopsian)

- **Stats:** 0.3, 100 HP, 0.9, 48, 8, 1.5. 3.2 × 3.0, fire immune.
- **Attacks:** horn hit (2.625 s, tick 10, ×1.75, range 3), tail (3.29 s, tick 20, ×1.5, kb 0.8, range 3). Interval 60, speed 1.8.
- **Charge:** speed 1.5, ≥ 6 blocks, warn clip 81 ticks, up to 180 ticks, cooldown 100. Breaks tagged blocks while charging.
- **Need (lava):** states NORMAL, LOW, EMPTY. After 1,800 ticks in a state below full, each tick has a 1 in 10 chance to drop one step. Drinks lava: scans 16 × 4 every 60 ticks, turns 15 ticks, drinks 70 ticks.
- **Hunger aggression** (`ObsidiceratopsTargetGoal`): NORMAL never targets. LOW targets any living thing within 10 blocks after it stays near for 200 ticks. EMPTY targets within 16 at once. Then it plays its warning.
- **Taming:** magma blocks. 14 feeds, then 1 in 10 per feed. Starving resets the count. Tamed: stores up to 15 lava buckets that the player can take back. Tamed health ×1.1.

### Therimoss (tameable therizinosaur, wall climber)

- **Stats:** 0.3, 98 HP, 0.9, 48, 10, 0.5. 2.4 × 3.5. Neck parts 1 × 2 and 1 × 1. No fall damage under 50 blocks.
- **Attacks:** claw combo hits at ticks 11, 20, 27 (×0.5 each, kb 0.8, range 2). Slam at tick 35 (360°, r5, kb 2). Throw at tick 34: projectile, range 4 to 36, cooldown 160, adults only. Interval 80, speed 1.4.
- **Climbing:** `ClimbController`: yaw locked to the nearest 90°, start only within 35° of the wall. Probes three columns (centre and shoulders at 0.68 × half width), reach 0.35 to 0.55. Mantles onto ledges.
- **Feeding and taming:** `GoalTherimossEatPile` looks for a pile of 15 or more edible blocks within 20 × 8, eats one per 60 ticks, gives up after 100 stuck ticks. While it eats from a pile it can be tamed. A hand-feed after 2 pile blocks has a 14 % chance. Breaking blocks near it: 25 % chance it targets the player.

### Chorusoatl (tameable flyer, spitter, loose flock)

- **Stats:** 0.2, fly 1.0, 140 HP, 0.8, follow 96, 6, 0. 3.6 × 5.2.
- **Attacks:** bite (1.52 s, tick 14, ×1.67, range 5), hit (2.8 s, tick 22, ×1.33, range 5), spit (tick 16, range 12 to 45, cooldown 120), air strike (tick 16, ×1.67, range 8). Air attack: speed 2.5, retreat 40 to 80 ticks at 2.0, cooldown 120.
- **Flight:** take-off or land roll 0.15, cooldown 400. Roams 64 blocks, aims for 25 blocks over ground, at least 15.
- **Flock:** `ChorusoatlGoalFollowPack`: follow the nearest live ally 8 to 48 blocks away. No leader. Repath every 120 ticks on land, 250 in the air, to a ±5 random offset.
- **Temperament:** screams at and targets any living thing within 15 blocks, unless it holds a chorus fruit.
- **Taming:** 50 % per feed. A failure makes it target the player and scream.

### Coralosaur (tameable sea serpent, grabber)

- **Stats:** 0.2, 224 HP, 0.9, 48, 10, 1.5. 3.6 × 3.6. Seven parts (2 × 2): 3 neck, 4 tail, pitched with the body.
- **Attacks:** bite (3.0 s, tick 20, cone r4, ×0.9, range 3), grab (2.25 s, tick 13; target within 3.5 blocks of the head tip is hurt ×1 and made a passenger). Grab → drag down (velocity −0.5 per tick, 1.5 s) → bury (tick 15: victim set 1 block down, solid blocks around it turned to sand).
- **Special roar:** turns marine mobs within 16 hostile, spawns 3 to 5 Guardian minions owned by it.
- **Buried state:** players within the box + 2 get an effect every 20 ticks.
- **Taming:** feed 5 coral stews to the buried head part.

### Sculkraptor (small pack hunter, brain AI)

- **Stats:** 0.4, 34 HP, 0, 48, 3, 0. 0.8 × 1.2.
- **Brain:** activities FLEE, SCREAM, FIGHT, INVESTIGATE, SNIFF, IDLE (priority order). Core: swim, look, two move sinks (owner command first).
- **Attacks:** bite (1.25 s, tick 15, ×1.0), spit (2.17 s, tick 30, velocity 1.5, range 3 to 15), sonic scream (2.25 s, 15 × 20 range, ×0.33 min 1, kb 2.5 horizontal). Scream cooldown 120 to 240 ticks.
- **Pack logic:**
  - On any heard vibration, each raptor shares the higher anger value toward the source with every raptor within 32.
  - Courage by numbers: with fewer than 3 mates near, a raptor that hears a player flees. The flee memory lasts 80 − 20 × mates ticks.
  - Scream sync: a raptor screams only when every raptor within 32 is ready. Others' cooldowns are cut to 1 tick so the pack screams together.
- **Nest:** section 3.

### Sculksaur (wild boss, brain AI)

- **Stats:** 0.4, 500 HP, 1.0, 48, 8, 1.5. 2.8 × 4.8. Boss bar option.
- **Brain:** Warden copy plus CHASE (enraged). Sonic boom range 10 to 25 (7.76 s, fires at tick 100), cooldown 1,000. Bite ×1.75. Tail cone r4, cos 0.5, ×1.5. Max anger 150.
- **Special:** 6 wart groups. The client tells the server which wart bone an arrow hit (`AskShooterIfHitBoneMessage` → `PopZitMessage`). All warts popped → enraged.
- **Spawn:** next to a Warden (5 × 5 flat solid footprint with clear space above).

### Archie (human companion NPC)

- 30 HP, 0.6 × 1.8. Spawns near a player in tagged biomes when none exists, every 1,200 ticks. Forgotten after 3,000 ticks unloaded.
- Follow: starts at 10 blocks, stops at 5, sprints over 6 until under 4, teleports over 12. Trades, voiced lines, fights the friend's attacker.

### Fit for per-species items

- All species: **LEAVE** (fantasy biome-fused creatures, boss mechanics, flying, wall climbing, burrowing, sea serpent grab, NPC companion).
- Mechanics that map to Nublar species are in the Ideas table: charge state machine (Triceratops ram), sneak-to-calm (covered), pack courage and shared alarm (covered), hunger aggression (covered).

---

## 5. Gameplay mechanics

### Taming (`ad.common.entity.component.PetComponent`)

1. A right-click with the species food, while untamed with no target, calls `Pet#eatFromHand`, then `Pet#tryToTame` (rules per species in section 4).
2. Success: owner set, navigation stopped, target cleared, heart particles (entity event 7). Failure: smoke (event 6).
3. Owner sneak + empty hand toggles sit. The vanilla tame trigger fires.
4. A tamed health bonus is an attribute modifier.
5. Tamed pets share the owner's team and allies (`getTeam`, `isAlliedTo`).
- **Fit:** COVERED. F2.6 trust taming, follow / stay / defend, owner safe (BL 5285-5301). The tamed-health modifier fits growth stats (F2.1). Hatchlings get no owner (D17, BL 7155).

### Riding (`MountComponent`, `AbstractComplexMount`)

1. Owner of an adult, saddled, not sitting animal right-clicks to mount. Saddle in slot 0 of a 1-slot container. `DinoMenu` shows it.
2. `travel`: strafe × 0.3, backward × 0.25. Speed lerps to max with inertia 0.05, decays with friction 0.3. Flyers and swimmers pitch from the player's look.
3. Body yaw follows the player at 0.01 to 0.1 per tick, head at 0.03 to 0.4.
4. Mounted attacks: key → `MountControlMessage(entityId, PRIMARY|SPECIAL)` → `Mount#onRiderAttack` plays an action. 20-tick cooldown after mounting.
5. No stamina system. Lushsaur has a timed speed boost.
- **Fit:** LEAVE for Beta. Nublar has no dinosaur riding plan (baseline 6b, 6c: absence, not a ruling). See NEEDS_CONTEXT.

### Breeding, eggs, growth

1. `GoalBreedWithEgg`: in love, finds the nearest partner within 12 to 15 blocks, walks to it, breeds after 60 ticks within 4 blocks. The female gets `hasEgg`, both get age 6,000 (5-minute cooldown).
2. `GoalLayEgg` walks to a block in the species tag and places the egg block.
3. `DinoEggBlock#randomTick`: 5 stages. Grows on every random tick while the time of day is 0.65 to 0.69, else 1 in 36. Honeycomb waxing freezes it, an axe removes the wax.
4. Hatch: a baby at age −24,000 (one in-game day to adult), tamed to the player who placed the egg.
5. Growth: vanilla `AgeableMob`. Baby health multiplier per species (not applied, bug in section 1).
- **Fit:** COVERED or LEAVE. Nublar eggs are lab eggs in machines (F1.7 to F1.9), nest eggs wait 72,000 ticks (BL 5023), no owner on hatch (D17), growth is smooth over `growth_days` (F2.1).

### Needs

- Only Obsidiceratops has a need (lava, section 4). No hunger, thirst or stamina for others.
- **Fit:** COVERED. F2.4 has hunger, thirst, stamina, sleep, stress, and "a starving animal turns aggressive" (BL 4380).

### Effects (`ad.common.effect`)

| Effect | Behaviour |
| --- | --- |
| Dazed | On apply: three vanilla effects for (amplifier + 1) × 100 ticks, ear-ringing sound for players |
| Tracker | Every 80 ticks: the marked entity emits a game event that Sculkraptors hear, plus a sound |
| Fall negation, hunger reduction | Armour-set effects |

- **Fit:** LEAVE. Nublar's spit blinds with a vanilla effect (BL 5316-5324).

### Items, weapons, armour

- Weapons and bows have stats in the server config. Armour sets have a set ability on a key (`UseArmorAbilityMessage`), with a cooldown on all four pieces.
- Two-handed: item tag `ec_ad:two_handed`. Mixins block the swap-hands packet (`ServerGamePacketListenerImplMixin`), block clicks into the offhand slot (`AbstractContainerMenuMixin`), and each tick drop or stow any offhand item (`PlayerMixin`).
- **Fit:** LEAVE. Guns are blocked (D08). If F4.3 ever opens, the two-handed rule set is a small spec.

### Menus

`DinoMenu` (saddle plus inventory), `CoralosaurMenu` (chests on the body), `TherimossMenu`, `ArchieMenu` (trades). LEAVE.

### Advancement triggers

- `ad.common.trigger.SpottedEntityTrigger`. `PlayerMixin#tick`: every 40 ticks per player, entities within 25 blocks (scaled by visibility), in a cone with dot > 0.85 (about 32°), with line of sight, trigger "spot" advancements.
- Advancements per species: spot, tame, kill, master.
- **Fit:** LEAVE. Nublar animals come from the lab, not the wild. Nublar's advancements follow the lab and park chain (D137, D148, D203).

### Networking

| Packet | Direction | Sent | Check on the server |
| --- | --- | --- | --- |
| `rl...PacketActionState` | S→C | once per action start, to trackers | n/a |
| `MountControlMessage` | C→S | per rider attack key | **none:** no rider or distance check |
| `TeleportPetMessage` | C→S | pet menu | owner UUID. Force-loads the pet's chunk |
| `PopZitMessage` | C→S | after an arrow hit | **none:** client sends the wart, position and shooter |
| `CoralosaurChestMessage` | C→S | chest add or open | **none:** no owner or distance check |
| `TalkToArchieMessage` | C→S | dialogue | **none:** any player can befriend any Archie by id |
| `UseArmorAbilityMessage` | C→S | key | full set worn, cooldown |
| `SyncSettingsMessage` | S→C | on join | server config to client |
| `ArchieSpeechMessage`, `ScorchingHornScreenMessage`, `AskShooterIfHitBoneMessage` | S→C | events | n/a |

Synced entity data: state byte, flag byte, owner, saddle, plus per-species values. Several are tick counters (`SpeedBoostTicks`, `DigCooldownTicks`, `NoMaceTicks` on Lushsaur) that the server lowers every tick. Each change marks the data dirty, so the entity sends a data packet every tick while a counter runs.

- **Fit:** COVERED for packet checks (F2.6: owner UUID, distance, one packet per tick, BL 5301). The counter-sync lesson is a TAKE (Ideas).

### `server/` and `util/handlers`

- `ServerConfig`: one NBT config with per-species stats and switches. Synced to clients on join.
- `ArchieHandler`, `SculksaurHandler`: world-wide state saved in `PrimaryLevelData` by mixin, ticked from `MinecraftServerMixin`.
- **Fit:** COVERED. Nublar has `NublarConfig` and species data (M0.B00). Vanilla `SavedData` replaces level-data mixins.

---

## 6. Performance in the AI

| Measure | Where | Number |
| --- | --- | --- |
| `canUse` throttle | `GoalActionMeleeAttack`, `GoalTherimossEatPile` | once per 20 game ticks |
| Repath cadence | melee and charge goals | 4 to 10 ticks, more when far or failing |
| Path node cap | `SmoothPathNavigation` | min(2048, follow range × 16) |
| Nest check | `SculkraptorEntity#tick` | every 80 ticks per raptor |
| Anger decay | `AngerManagement#tick` | every 20 ticks |
| Wall clearing | `CommonUtil#checkWalls` | every 10 ticks |
| Spot advancement scan | `PlayerMixin#tick` | every 40 ticks per player |
| Lava search | `ObsidiceratopsGoalDrinkLava` | every 60 ticks, 9,801 blocks |
| Distance LOD | none | AI runs at full rate at any distance |
| Path cache | none | |

### Scaling to 50 and 100 animals

- Pack anger sharing: each heard event makes each raptor query a 64-block cube and update every mate. Cost grows with n². At 50 raptors one event ≈ 2,500 pair updates and 50 box queries. At 100 ≈ 10,000.
- Scream sync: a cube query of all raptors per check. Also n².
- `ChorusoatlGoalFollowPack#canUse` scans a 96-block box for allies. With 100 flyers this is 100 scans of up to 99 allies.
- Coralosaur checks `hasNearbyPlayer(128)` every tick per animal.
- Synced tick counters send one entity-data packet per tick per animal while they run.
- Multipart lookup (`mixin.multipart.LevelMixin`): every `getEntities` call loops over all part entities in the level. With 100 animals × 7 parts that is 700 box tests per query. Nublar plans chunk-section part buckets instead (F2.1 part B, BL 3521).

---

## Ideas

| Idea | Where | Verdict | Nublar counterpart or gap | Effort |
| --- | --- | --- | --- | --- |
| In-wall damage becomes a small push out of the wall (no suffocation for big bodies) | `AbstractComplexMob#hurt` | **TAKE** | Gap. Parts drop in-wall (HM line 298), but the movement box takes it as usual. Spec: in `Dinosaur#hurtServer`, for `IN_WALL` return false and add a 0.05-block push away from the summed centres of the suffocating blocks at eye height. Log it. If it repeats for 60 ticks, hand off to the stuck ladder's clearance snap (BL 4919). Per-animal cost only while in a wall, so it scales to 100 animals | S |
| Charge as a state machine: align, warn, charge, hit, cooldown | `GoalChargeMeleeAttack` | **TAKE** | Partial gap. Plan has `roar` → `ramwindup` → `ram` (BL 5242, 5360) but no gates. Spec for the Triceratops ram: start only if the target is ≥ 6 blocks away and a path exists. ALIGN: stop and turn until yaw error < 15° or 15 ticks. WINDUP: the `ramwindup` clip. CHARGE: sprint, repath every 4 to 8 ticks, stop after a set time or when the target leaves follow range. HIT: the `ram` hit tick (D335). COOLDOWN: about 100 ticks. Build on SBL `SequentialBehaviour` + `cooldownFor`. Per animal, no group cost | S |
| Never put a per-tick countdown in synced entity data | Lushsaur counters | **TAKE** (code rule) | Gap in `docs/java-best-practices.md` (no rule found). Rule: sync an end game-time or a boolean once. Clients count down themselves. At 100 animals this avoids up to 100 packets per tick | S |
| Server switches: wild dinosaurs target players; tamed dinosaurs attack other players | `TameableDinoSettings` | **TAKE** (game-facing, lead decides) | Gap: no such switch found in BL. Useful for peaceful or PvP servers. Two booleans in the server config, read in `canAttack` | S |
| Catch-up sprint with hysteresis when following (start over 6 blocks, stop under 4) | `FollowFriendGoal` | **TAKE** (technical default) | Gap for tame follow: F2.6 sets start 7, stop 2, teleport 18 (BL 5299) but no speed rule. Herds already match speed in `HerdMoveControl` | S |
| Trust from food that a player set out (feeder or pile) | `GoalTherimossEatPile` | **TAKE** (game-facing, lead decides) | Gap: F2.6 trust comes from nearness and hand-feeding only. Proposal: eating from a feeder adds a small trust to the player who filled it, with the same cooldown rule | S |
| Weighted attack menu by range band with per-move cooldowns | `GoalActionSelector`, `WrappedAction` | COVERED | SBL `OneRandomBehaviour` (weights), `startCondition`, `cooldownFor` (SBL 2.0.3 jar checked) | — |
| Hit frame at a fixed tick of the attack clip | `ActionState#onTick` | COVERED | D335 hit markers in clips, reach from the striking bone (BL 3512-3517). SBL `DelayedBehaviour` / `AnimatableMeleeAttack` | — |
| Area hit with a cone from the body yaw | `EntityUtils#attackForward` | COVERED | F2.1 cone test, half arc from body yaw (BL 3515) | — |
| Freeze travel and yaw during sweeps and stomps | `isMovementBlocked`, `canRotate` | COVERED | F2.6 display and attack as one track (BL 5229). D346 turning rules | — |
| Eased yaw with min and max step; slow down in hard turns; speed ramp | `SmoothMoveControl` | COVERED | `HerdMoveControl`, `GroundSpeed`, `TurnEasing`, `DinoBodyRotationControl`; D346 (BL 4865) | — |
| Head leads, body follows, head re-centres | `SmoothBodyControl` | COVERED | `DinoBodyRotationControl`; F2.3 head look (D333) | — |
| One navigation with per-mode evaluators | `SmoothPathNavigation`, `NavigationType` | COVERED | SBL `SmoothAmphibiousPathNavigation`, `SmoothWallClimberNavigation`; wade and swim plan D382-D384 | — |
| Body-wide sweep shortcut, 4-node look-ahead | `NavigationType.GroundNavigation#canMoveDirectly` | COVERED | HM "Sweep shortcut" (line 432) and BL 4858. Nublar sweeps the real movement box, Archie's only a ceil-width square | — |
| Vertical node tolerance from body height | `SmoothPathNavigation#followThePath` | COVERED | F2.5 arrival test (BL 4858). Check the vertical tolerance for Brachiosaurus in the task plan | — |
| Path node cap | `SmoothPathNavigation` | COVERED | Node multiplier with cap 200 and per-tick budget (BL 4881-4912, 4578) | — |
| Bounded search for a resource | `ObsidiceratopsGoalDrinkLava` (unbounded) | COVERED | F2.4: at most 6 path tests per search (BL 4605). Nublar is better | — |
| Hunger-graded aggression with a tolerance timer | `ObsidiceratopsTargetGoal` | COVERED | F2.4 starving animal turns aggressive (BL 4380); F2.6 personal space and warning | — |
| Sneaking lets a player approach a skittish animal; holding food calms | `GoalAvoidEntity` (Lushsaur), `ChorusoatlTargetGoalWarn` | COVERED | F2.6 sneak detection and `taming.sneak_feed_approach` (BL 5367) | — |
| Pack courage by numbers (flee when under 3 mates) | `SculkraptorEntity.VibrationUser` | COVERED | F2.4 pack threat (BL 4500); F2.6 "a lone raptor retreats from a T. rex, a pack of four stands" | — |
| Shared pack alarm and anger | `SculkraptorEntity.VibrationUser` | COVERED | F2.5 herd alarm and leader target push (BL 4963). Nublar's group manager avoids Archie's n² mate scan | — |
| Nest that alarms the pack when a player comes near | `SculkraptorNestEntity` | COVERED | F2.5 nest guarding, eggs count as young (BL 5041-5042) | — |
| Home range via `restrictTo` around a nest | `SculkraptorEntity#tick` | LEAVE | Ruled out: no home territory, `restrictTo` removed (D165, D166) | — |
| Grab prey as a passenger, drag and bury | `CoralosaurEntity` | LEAVE | Fantasy sea serpent move; no grab in the plan | — |
| Burrow, emerge after 3 hits; arrow immunity | `LushsaurEntity` | LEAVE | Fantasy creature | — |
| Lava as a need; lava bucket storage | `ObsidiceratopsEntity` | LEAVE | Fantasy creature | — |
| Wall climbing controller | `ClimbController` | LEAVE | No climbing species in Beta | — |
| Flight, air strikes, flock of nearest ally | Chorusoatl goals | LEAVE | Flying flocks out of Beta (baseline 1c) | — |
| Warden-spawned boss with weak-point warts | `SculksaurEntity`, `SculksaurHandler` | LEAVE | Boss-fight mechanic | — |
| Riding, saddle, mounted attacks | `MountComponent`, `MountControlMessage` | LEAVE for now | No riding plan (absence, not a ruling). See NEEDS_CONTEXT | — |
| Egg waxing pauses hatching; hatchling tamed to the placer | `DinoEggBlock` | LEAVE | Lab eggs in machines; no owner on hatch (D17) | — |
| "Spot a species" advancement by view cone | `PlayerMixin`, `SpottedEntityTrigger` | LEAVE | Lab-bred animals; lab and park advancements only | — |
| Two-handed item rule | `twohanded` mixins | LEAVE | Guns blocked (D08) | — |
| Components for pet and mount | `EntityComponentHolder` | LEAVE | No need: SBL behaviours hold the logic; a refactor would be rework | — |
