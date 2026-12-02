# Minecraft 26.2 navigation and AI: platform facts for Project Nublar

Scope: ground truth of the platform that any pathfinding or AI proposal for the mod must respect. Research only. Date: 2026-12-01.

How to read the marks:
- Source tag `[MC 26.2 <Class>]` means the class was read through the Minecraft lookup MCP server (version 26.2, decompiled, Mojang names). Decompiled text can differ from the jar in naming. No asset files were opened. Method and constant names are exact.
- HIGH / MEDIUM / LOW is confidence. HIGH = read in the class. MEDIUM = derived by arithmetic from the class. LOW = inferred or from a secondary source.
- D-numbers refer to `docs/plan/engineering-backlog.md`. CONFIRMS / CONTRADICTS says how the platform fact relates to the plan.
- The project's current navigation code (graphify first, then lines): `FenceAwareNavigation` (`common/.../entity/dinosaur/ai/util/FenceAwareNavigation.java:10`, `createPathFinder` returns a plain `PathFinder`), `FenceAwareNodeEvaluator` (`.../ai/util/FenceAwareNodeEvaluator.java:52`, overrides `prepare`, `done`, `getPathTypeOfMob`, `getPathType`), `Dinosaur.createNavigation` (`.../dinosaur/Dinosaur.java:1056`), `Dinosaur` ctor sets `this.moveControl = new HerdMoveControl(this)` (`Dinosaur.java:379`), `HerdMoveControl extends MoveControl` raw type (`.../social/HerdMoveControl.java:76`, `tick()` at 685), `Dinosaur.createBodyControl` returns `DinoBodyRotationControl` (`Dinosaur.java:1112`, class `.../dinosaur/DinoBodyRotationControl.java:17`), `Dinosaur.setYRot` eased turn (`Dinosaur.java:1095`), `getMaxHeadYRot` returns 2 (`Dinosaur.java:1062`), attributes `FOLLOW_RANGE` 35 and `STEP_HEIGHT` 1.0 (`Dinosaur.java:1615,1622`), SmartBrainLib 2.0.3 (`gradle.properties:48`), `NearbyBlocksSensor` with `scanRate` (`Dinosaur.java:1166-1172`). The mod never calls `setRequiredPathLength`, `setMaxVisitedNodesMultiplier` or `createPath` directly (grep of `common/src/main/java`).

---

## 1. The vanilla navigation pipeline in 26.2

### Takeaway
A path request is a synchronous weighted A* on the game thread over a region of live chunk references, capped by `followRange * 16` visited nodes and by `followRange` walked distance. Re-path happens only on request, on a block-collision change near the path (throttled to once per 20 ticks per mob), or after a stuck stop that the caller reacts to.

### Cited findings
- Entry points on `Mob`: field `navigation`, `createNavigation(Level)` (default `new GroundPathNavigation(this, level)`), `getNavigation()`. `Mob.serverAiStep()` is `final` and runs: `sensing.tick`, goal selectors (full `tick()` on ticks where `(tickCount + id) % 2 == 0`, else `tickRunningGoals(false)`), `navigation.tick()`, `customServerAiStep(ServerLevel)`, then `moveControl.tick()`, `lookControl.tick()`, `jumpControl.tick()`. HIGH. [MC 26.2 Mob]
- Brain mobs tick their brain from their own `customServerAiStep` (Camel, Sniffer, HappyGhast each call `getBrain().tick(level, this)` there). HIGH. [MC 26.2 Camel, Sniffer, HappyGhast] The mod does not call it; SmartBrainLib 2's mixin ticks the brain after `customServerAiStep` (comment `Dinosaur.java:122-123,1135`). MEDIUM (mod comment).
- `PathNavigation` constants: `MAX_TIME_RECOMPUTE = 20` (unused literal; the code uses `20L`), `STUCK_CHECK_INTERVAL = 100`, `STUCK_THRESHOLD_DISTANCE_FACTOR = 0.25F`, field defaults `maxDistanceToWaypoint = 0.5F`, `maxVisitedNodesMultiplier = 1.0F`, `requiredPathLength = 16.0F`. HIGH. [MC 26.2 PathNavigation]
- Budget: constructor builds `createPathFinder(Mth.floor(FOLLOW_RANGE base value * 16.0))`. `updatePathfinderMaxVisitedNodes()` sets `floor(getMaxPathLength() * 16)` where `getMaxPathLength() = max(FOLLOW_RANGE value, requiredPathLength)`. `Mob.onAttributeUpdated` calls it when `FOLLOW_RANGE` or `TEMPT_RANGE` changes. So the node cap = `16 * max(followRange, requiredPathLength)`. The mod: follow range 35, required length default 16 gives 560 nodes. HIGH (MEDIUM for the 560, it assumes no species override of `FOLLOW_RANGE`; grep found only `Dinosaur.java:1615`). [MC 26.2 PathNavigation, Mob; mod grep]
- `PathFinder.findPath` loop: `maxVisitedNodesAdjusted = (int)(maxVisitedNodes * maxVisitedNodesMultiplier)`; `if (++count >= maxVisitedNodesAdjusted) break`. Pop lowest-f node from `BinaryHeap openSet` (starts at capacity 128, doubles). A node stops expanding when `current.distanceTo(from) >= maxPathLength` (Euclidean from start). A neighbour is accepted only while `neighbor.walkedDistance < maxPathLength` (walked distance, edge lengths summed). Heuristic: `neighbor.h = getBestH(...) * 1.5F` (`FUDGING = 1.5F`), so it is a weighted (greedy) A*, not optimal. Edge cost `distance(current, neighbor)` (protected, default `Node.distanceTo` Euclidean) plus `neighbor.costMalus`. HIGH. [MC 26.2 PathFinder, BinaryHeap]
- Target test: `current.distanceManhattan(target) <= reachRange` marks the target reached; the search stops at the first reached target. If none reached, the path ends at the node with the best h (`Path.canReach()` false = partial path); choice by `min(Path::getDistToTarget).thenComparingInt(Path::getNodeCount)`. HIGH. [MC 26.2 PathFinder, Path]
- Region: `PathNavigation.createPath(Set,...)` builds `new PathNavigationRegion(level, from.offset(-radius..), from.offset(+radius..))` with `radius = (int)(maxPathLength + radiusOffset)` and `radiusOffset` 8 (16 for entity targets). One region per search, a cube of side `2*radius+1`. HIGH. [MC 26.2 PathNavigation]
- Request guards in `createPath`: null when targets empty, `mob.getY() < level.getMinY()` (CONFIRMS D387 "no search below the world floor" is a vanilla 26.2 rule, not an addition), `!canUpdatePath()`. If `path != null && !path.isDone() && targets.contains(targetPos)` it returns the existing path with no new search. HIGH. [MC 26.2 PathNavigation]
- Public overload `createPath(BlockPos, int reachRange, int maxPathLength)` exists in 26.2. HIGH. [MC 26.2 PathNavigation]
- `GroundPathNavigation.createPath(BlockPos, reachRange)` returns null when the target chunk is not loaded (`getChunkSource().getChunkNow(...) == null`); unless `canPathToTargetsBelowSurface` it moves the target to the surface through `findSurfacePosition`. `canUpdatePath()` = `onGround() || isInLiquid() || isPassenger()`. `getTempMobPos()` = `(x, floor(y + 0.5) or water surface, z)`. HIGH. [MC 26.2 GroundPathNavigation]
- `moveTo(Path, speed)` returns false for a null path; otherwise stores the path, calls `trimPath()` (cauldron fix; ground nav also trims at sun when `avoidSun`), resets the stuck sample (`lastStuckCheck`, `lastStuckCheckPos`). A partial path is accepted (only `getNodeCount() <= 0` fails). HIGH. [MC 26.2 PathNavigation, GroundPathNavigation]
- `PathNavigation.tick()`: `tick++`, run delayed recompute, `followThePath()` if `canUpdatePath()`, then `moveControl.setWantedPosition(target.x, getGroundY(target), target.z, speedModifier)` every tick for `path.getNextEntityPos(mob)`. The MoveControl therefore needs this call each tick (see item 3). HIGH. [MC 26.2 PathNavigation]
- Recompute triggers: (a) `ServerLevel.sendBlockUpdated` always calls `pathTypesByPosCache.invalidate(pos)`; if the old and new collision shapes differ (`Shapes.joinIsNotEmpty(oldShape, newShape, BooleanOp.NOT_SAME)`) it loops over `navigatingMobs` and calls `navigation.shouldRecomputePath(pos)` then `recomputePath()` for each match, synchronously inside the block update (guard `isUpdatingNavigations`). (b) `shouldRecomputePath(BlockPos)` is false if `hasDelayedRecomputation`; true if the changed pos is within `nodeCount - nextNodeIndex` blocks of the midpoint between the mob and the path end (`closerToCenterThan`). (c) `recomputePath()` throttles: if `gameTime - timeLastRecompute <= 20` or `!canUpdatePath()`, it sets `hasDelayedRecomputation = true` and `tick()` retries; otherwise it nulls the path and calls `createPath(targetPos, reachRange)`. `navigatingMobs` gets each Mob in `onTrackingStart`. HIGH. [MC 26.2 ServerLevel (sendBlockUpdated at ~1132-1162, field at 212, add at ~1948), PathNavigation] Paper documents the same behaviour as an option, `update-pathfinding-on-block-update`: disabling it "can improve the server performance significantly" ([Paper per-world configuration](https://docs.papermc.io/paper/reference/paper-per-world-configuration)).
- Stuck detection (`doStuckDetection`, protected, called from `followThePath`): (1) every 100 ticks (`tick - lastStuckCheck > 100`): `effectiveSpeed = speed >= 1 ? speed : speed * speed`; `threshold = effectiveSpeed * 100 * 0.25`; if the mob moved less than `threshold` since the last sample, `isStuck = true` and `stop()` (path set to null); the sample resets. (2) per node: `timeoutLimit = speed > 0 ? distToNode / speed * 20 : 0` ticks when the next node changes; if time on the same node exceeds `3 * timeoutLimit`, `timeoutPath()` calls `stop()`. `stop()` only nulls the path; nothing re-requests it. The `speed * speed` term shows Mojang treats ground speed as roughly quadratic in the attribute (see item 3). HIGH. [MC 26.2 PathNavigation]
- Waypoint following (`followThePath`): `maxDistanceToWaypoint = width > 0.75 ? width / 2 : 0.75 - width / 2`. The next node counts as reached when `|mob.x - (node.x + 0.5)| < r` and `|mob.z - (node.z + 0.5)| < r` and `|mob.y - node.y| < getMaxVerticalDistanceToWaypoint()` (default 1.0F; added as an overridable method in 26.2 per the NeoForge 26.2 primer additions list). Strict `<`. Else, if `canCutCorner(nextNode.type)` (false for `FIRE_IN_NEIGHBOR`, `DAMAGING_IN_NEIGHBOR`, `WALKABLE_DOOR`) and `shouldTargetNextNodeInDirection(mobPos)` it advances. That test needs the mob within 2 blocks of the current node (`atBottomCenterOf`, node centre, not the wide-body aim point), then `canMoveDirectly(mobPos, nextEntityPos)` or a geometric test (mob closer to the next node than the current, or within the current block, and the vectors to both nodes point opposite ways). HIGH. [MC 26.2 PathNavigation; primer: [NeoForge 26.2 primer, Additions](https://docs.neoforged.net/primer/docs/26.2/)]
- `canMoveDirectly` returns `false` in `PathNavigation` and is not overridden in `GroundPathNavigation` (so ground mobs have no line-of-sight shortcut). Water, amphibious and flying navigation override it with `isClearForMovementBetween(mob, start, stop, blockedByFluids)`, which is one `level.clip(ClipContext(start, stop + height*0.5, COLLIDER, ...))` ray, not a box sweep. HIGH. [MC 26.2 PathNavigation, WaterBoundPathNavigation, AmphibiousPathNavigation, FlyingPathNavigation]
- `Path.getEntityPosAtNode(entity, i)` = `(node.x + (int)(width + 1.0F) * 0.5, node.y, node.z + (int)(width + 1.0F) * 0.5)`: the aim point is the centre of the evaluation footprint (see item 2). `isStableDestination(pos)` ground: block below `isSolidRender()`. HIGH. [MC 26.2 Path, PathNavigation]
- Path cache classes: `PathTypeCache` is one instance per `ServerLevel` (`getPathTypeCache()`), a direct-mapped array of `SIZE = 4096` entries (`long[] positions`, `PathType[] pathTypes`, index `HashCommon.mix(pos) & 4095`), caches only the pure per-position type from `WalkNodeEvaluator.getPathTypeFromState`, invalidated per block update. `PathfindingContext(CollisionGetter, Mob)` holds the region, that cache (server only) and `mobPosition`. `Node.createHash` packs `y & 0xFF`, so two nodes 256 blocks apart in Y share a hash key in the evaluator's `Int2ObjectMap<Node> nodes` (aliasing only in very tall open columns; LOW relevance). HIGH. [MC 26.2 PathTypeCache, PathfindingContext, Node, NodeEvaluator]
- Stateful objects: each `PathNavigation` owns one `PathFinder` (with `Node[32] neighbors` and a `BinaryHeap`) and one `NodeEvaluator` (node map, per-search caches). One mob's search must not overlap another's on the same instance. HIGH. [MC 26.2 PathFinder, NodeEvaluator, WalkNodeEvaluator]
- Debug capture: `PathFinder.setCaptureDebug(BooleanSupplier)` is wired to `DebugSubscriptions.ENTITY_PATHS`; when a client subscribes, the search also builds a `HashSet` closed set (extra cost only in debug). HIGH. [MC 26.2 PathNavigation, PathFinder]
- 26.1 and 26.2 changes seen in the NeoForge primers: `PathType.BIG_MOBS_CLOSE_TO_DANGER` (new malus for mobs wider than 1; 26.1 primer, section "Mob and Pathfinding"); `GroundPathNavigation#hasValidPathType` removed (26.2 primer); `PathNavigation#getMaxVerticalDistanceToWaypoint` added (26.2 primer); `FlyingMoveControl`, `MoveControl`, `SmoothSwimmingMoveControl` became generic in the mob type (26.2 primer); subclass constructors of vanilla navigations and move controls made `public` (Turtle, Frog, Strider, Creaking, FishMoveControl; 26.2 primer). MEDIUM (primer text via WebFetch summary; class reads confirm `MoveControl<T extends Mob>`). [NeoForge 26.1 primer](https://docs.neoforged.net/primer/docs/26.1/), [NeoForge 26.2 primer](https://docs.neoforged.net/primer/docs/26.2/)

Plan tags:
- D387 (no search below the world floor) CONFIRMS: vanilla `createPath` already has `mob.getY() < level.getMinY()`; the plan line may be redundant (check before building it).
- D388 (waypoint nudge as fallback) CONFIRMS the need only at integer widths; see item 2 arrival analysis.
- D297 (charge a search by its node limit) CONFIRMS that the platform exposes the number: node cap = `16 * max(followRange, requiredPathLength)`, scaled by `maxVisitedNodesMultiplier`; vanilla has no global per-tick path budget or queue (nothing in `PathNavigation`, `PathFinder` or `ServerLevel` counts searches). HIGH.
- D298 (short repair path first) CONFIRMS that vanilla supports it: `createPath(BlockPos, reachRange, maxPathLength)` plus `setMaxVisitedNodesMultiplier`; `GameTestHelper.walkTo` and vanilla `Bee` already use the same API shape.
- Plan line 4852 ("The arrival-test defect is a 1.20.1 fact only") PARTLY CONTRADICTED: in 26.2 the aim point and window are consistent for non-integer widths, but the strict `<` fails at exact integer widths and the margin shrinks to `(w - floor(w)) / 2`; see item 2.

### Inferences
- The only vanilla throttle on search load is `recomputePath`'s 20-tick gap and the node cap. A herd of 20 large animals all asking at once is bounded only by the mod's own budget (D297).
- A block change that alters collision near many paths runs all matching re-paths inside the block update call (one tick); a piston or fence break near a herd can cluster searches.

### Gaps
- No Mojang changelog entry on navigation internals for 26.1/26.2 was found by search; the facts above are from the classes.

---

## 2. Large bodies

### Takeaway
Vanilla evaluates a square footprint of `floor(width + 1)` by `floor(height + 1)` by `floor(width + 1)` blocks anchored at the node's min corner, with the path aim point at the footprint centre. This is consistent for any non-integer width. Cost per evaluated position grows with `W * H * W`. Vanilla has no non-square body model, no entity-aware search, and no local avoidance.

### Cited findings
- `NodeEvaluator.prepare` sets `entityWidth = floor(bbWidth + 1.0F)`, `entityHeight = floor(bbHeight + 1.0F)`, `entityDepth = floor(bbWidth + 1.0F)` (protected `int` fields). An integer width n gives n+1 blocks (w 1.0 gives 2, w 2.0 gives 3, w 3.0 gives 4). HIGH. [MC 26.2 NodeEvaluator]
- `WalkNodeEvaluator.getPathTypeWithinMobBB(context, x, y, z)` loops `dx < entityWidth`, `dy < entityHeight`, `dz < entityDepth` from the node's `(x, y, z)` upward and in +x/+z (min-corner anchored) and collects `getPathType` of each cell into an `EnumSet`; closed wood door becomes `WALKABLE_DOOR` when `canOpenDoors() && canPassDoors()`; `DOOR_OPEN` becomes `BLOCKED` without `canPassDoors`; `RAIL` becomes `UNPASSABLE_RAIL` if the mob is not on rails. `getPathTypeOfMob` returns: the single type if only one; `FENCE` if present; `UNPASSABLE_RAIL`; else the worst malus type, with a `-1` malus type returned at once. For `entityWidth > 1` (`isLargeMob`) it may return `PathType.BIG_MOBS_CLOSE_TO_DANGER` (malus 4.0F) when the node itself is cheaper than the body's worst type and `BIG_MOBS_CLOSE_TO_DANGER`'s malus is below that worst. HIGH. [MC 26.2 WalkNodeEvaluator, PathType]
- Footprint and aim point: footprint blocks `[x, x + W)` have centre `x + W/2`; the aim point is `x + (int)(width + 1) * 0.5`, the same centre. So evaluation and aim agree. HIGH.
- Start node: `getStart()` uses `mob.getBlockX/getBlockZ` (floor of the body centre). The footprint then extends +x/+z from that cell, so it can be up to one block off the real body. If `canStartAt` fails it tries the four corners of the mob's `AABB` at `startY`. HIGH. [MC 26.2 WalkNodeEvaluator] CONFIRMS the premise of D387 ("wide-body start node").
- Arrival margin (MEDIUM, derived): the acceptance window is `|x - (node.x + 0.5)| < w/2`; the aim point is `node.x + floor(w + 1)/2`, offset `floor(w)/2` from the window centre. Aim is inside the window iff `floor(w) < w`. Margin on each axis = `(w - floor(w))/2`: 0 for integer widths (never reached by the distance rule; the corner-cut rule or the 3x stuck timeout resolve it), 0.025 for w = 2.05, 0.4 for w = 2.8. Mobs approaching from the -x side enter the window long before the aim point. So the "never arrives" defect of 1.20.1 is reduced to integer and near-integer widths. The Brachiosaurus movement box 3.68 (design doc) has margin 0.34. Gallimimus 0.80 is above 0.75, so `r = 0.40`; its footprint is 1 block (`floor(1.8)`), the aim point is `node + 0.5` and the window centre is the same, so the margin is the full 0.40. Do not rely on these without a test (see Gaps).
- Vertical acceptance is `|mob.y - node.y| < 1.0F` (default); node `y` for a path over a slab or carpet is the block y not the floor height. `getFloorLevel` is used for neighbours' step test only. HIGH.
- Step/jump in node generation: `getNeighbors` uses `jumpSize = floor(max(1.0F, mob.maxUpStep()))` when the cell above is passable and the current type is not `STICKY_HONEY`; `findAcceptedNode` rejects a neighbour whose floor is more than `getMobJumpHeight() = max(1.125, maxUpStep())` above the node floor; `tryJumpOn` retries one cell higher (and for `bbWidth < 1.0F` also tests an `AABB` for headroom). `tryFindFirstGroundNodeBelow` scans down while `y - currentY <= mob.getMaxFallDistance()`; `Mob.getMaxFallDistance()` = `getComfortableFallDistance(0)` without a target and larger with a target and spare health (`sacrifice` formula). Each downward cell is a full-footprint `getCachedPathType` call. HIGH. [MC 26.2 WalkNodeEvaluator, Mob]
- Diagonals: `isDiagonalValid(pos, ew, ns)` rejects a diagonal if either orthogonal neighbour is missing, higher than `pos.y`, a `WALKABLE_DOOR`, or (when `mob.getBbWidth() > 1.0F`) has `costMalus > 0`. It never tests the swept area directly; the safety comes from both orthogonal footprints and the diagonal footprint being valid. For bodies narrower than 0.5 two `FENCE` posts can be passed (`canPassBetweenPosts`). HIGH. [MC 26.2 WalkNodeEvaluator]
- Partial-collision blocks: after standing on `FENCE`, `DOOR_WOOD_CLOSED` or `DOOR_IRON_CLOSED`, `canReachWithoutCollision` sweeps the mob `AABB` in `ceil(length / bb.getSize())` steps (uses `level.noCollision(mob, aabb)`; `collisionCache` keyed by `AABB`). Fence (`FENCE`, malus -1) is blocked unless `canWalkOverFences()` (set by `GroundPathNavigation.setCanWalkOverFences`, Camel does). HIGH. [MC 26.2 WalkNodeEvaluator, Camel]
- Cost per evaluated position (MEDIUM, derived): `W*H*W` calls of `getPathType`, each `getPathTypeStatic`: one `PathfindingContext.getPathTypeFromState` (shared `PathTypeCache` hit or `getPathTypeFromState` block-state read); if that is `OPEN` and `y >= minY + 1`, a second read for the block below; if the block below is neither `OPEN`, `WATER`, `LAVA`, `WALKABLE`, `FIRE`, `DAMAGING`, `STICKY_HONEY`, `POWDER_SNOW`, `DAMAGE_CAUTIOUS` nor `TRAPDOOR`, `checkNeighbourBlocks` reads the 3x3x3 neighbourhood without the centre column (24 more reads). Results per `(x, y, z)` are cached for one search in `pathTypesByPosCacheByMob`. Examples with the design doc sizes: Gallimimus 0.80 x 2.39 gives W = 1, H = 3 (3 cells); Brachiosaurus movement box 3.68 x 8.87 gives W = 4, H = 9 (144 cells), of which 16 sit on the floor layer and may trigger the 24-read neighbourhood: about 144 * 2 + 16 * 24 = 672 type reads against about 30 for the Gallimimus, a ratio near 20. Nothing here is measured; `D297` quotes "5 ms Brachiosaurus search, 1 to 2 ms Gallimimus" as plan estimates.
- Hard caps that bite wide bodies: nothing in vanilla limits width; `PathNavigationRegion` and the follow range limit reach. `getMaxFallDistance` limits drops. `maxUpStep()` (attribute `STEP_HEIGHT`, default 0.6, range 0 to 10, `Attributes.STEP_HEIGHT`) limits rises; the mod sets 1.0 (`Dinosaur.java:1622`). `Entity.collide` applies step-up when `maxUpStep() > 0` and a horizontal collision occurs on the ground (`Entity.java:~1153`). `MoveControl` also forces a jump when `yd > maxUpStep()` and horizontal distance squared < `max(1.0F, width)`, or when the current block's collision top is above the feet and the block is not a door or fence. HIGH. [MC 26.2 Entity, MoveControl, Attributes]
- Vanilla precedent for big mobs (all read in 26.2):
  - Ravager (1.95 x 2.2 by memory of `EntityTypes`, not read; UNVERIFIED size): stock `GroundPathNavigation`, `FOLLOW_RANGE` 32, `STEP_HEIGHT` 1.0, `setPathfindingMalus(PathType.LEAVES, 0.0F)` in its constructor (walks through leaves; it breaks blocks by its own AI). No custom evaluator. HIGH. [MC 26.2 Ravager]
  - Camel: `GroundPathNavigation` with `setCanFloat(true)` and `setCanWalkOverFences(true)`, `STEP_HEIGHT` 1.5, own `CamelMoveControl` (stand up before moving) and `CamelLookControl`, brain via `Brain.provider`. HIGH. [MC 26.2 Camel]
  - Sniffer: stock navigation, `setPathfindingMalus` WATER, `ON_TOP_OF_POWDER_SNOW`, `DAMAGE_CAUTIOUS` to -1, brain mob. HIGH. [MC 26.2 Sniffer]
  - Warden: `GroundPathNavigation` subclass whose `PathFinder` overrides `distance(from, to)` to `from.distanceToXZ(to)` so vertical distance is free. HIGH. [MC 26.2 Warden]
  - Creaking: `CreakingPathNavigation` + `HomeNodeEvaluator extends WalkNodeEvaluator` overriding `getPathType` to return `BLOCKED` beyond `MAX_DISTANCE_TO_HOME_SQ = 1024` from home unless already farther; navigation `tick()` and `CreakingMoveControl.tick()` skip when `!canMove()`. HIGH. [MC 26.2 Creaking]
  - Happy ghast: `FlyingPathNavigation` subclass for babies with `setRequiredPathLength(48.0F)`, `Ghast.GhastMoveControl` or `FlyingMoveControl<>(this, 180, true)`, own `LookControl` and `BodyRotationControl` subclasses, brain mob. HIGH. [MC 26.2 HappyGhast]
  - Ender dragon does not use `PathNavigation`: a fixed `Node[24]` graph in the entity, own A* (`findClosestNode`, `findPath(startIndex, endIndex, finalNode)`) over a `BinaryHeap`, reusing `Node`, `Path`, `BinaryHeap`. HIGH. [MC 26.2 EnderDragon]
  - Vanilla never gives a ground mob a footprint wider than the stock evaluator; the largest stock land mobs (Ravager, Camel, Sniffer, Iron Golem) rely on `STEP_HEIGHT` and stock navigation. MEDIUM.
- Local avoidance: `PathNavigationRegion.getEntityCollisions` returns `List.of()`: entities are invisible to the search. `LivingEntity.pushEntities()` finds pushables with `Level.getPushableEntities` and calls `doPush`; `Entity.push(Entity)` applies only a horizontal impulse of at most `0.05F` per axis per tick, skipping vehicles, passengers of the same vehicle and non-pushables; `isPushable()` = alive, not spectator, not climbing. Cramming damage via `GameRules.MAX_ENTITY_CRAMMING`. This is the only built-in avoidance. HIGH. [MC 26.2 PathNavigationRegion, LivingEntity, Entity]

Plan tags:
- D346 (no turning on the spot): see item 3.
- D387 (wide-body start node, slabs/carpets keep step) CONFIRMS each fault is real in 26.2: start node min-corner (above), floor-height node y (above).
- Plan section "Paths and stuck: Box-aware nodes" and "symmetric footprint" CONFIRMS the cause: vanilla footprint is `floor(w + 1)` (one block more than `ceil(w)` for integer widths) and min-corner anchored; a symmetric, ceil-based footprint cannot be had by changing only `entityWidth` (the loop stays `[x, x + W)`); it needs the anchor shifted in an overridden `getStart` and in neighbour position mapping, or an own evaluator.

### Inferences
- The cheapest sound large-body change inside the vanilla pipeline is to override `prepare` in the evaluator subclass and set the protected `entityWidth`, `entityHeight`, `entityDepth` from the movement box (not the visual or the multipart union). That is what drives both cost and clearance; no loop override is needed.
- Height dominates cost for tall bodies (H = 9 for the Brachiosaurus box). A shorter evaluated height than the real height skips head-clearance blocks; the mod's torso-and-legs box (design doc "Clearance split") already does this.

### Gaps
- Exact `EntityTypes` sizes of Ravager and other vanilla mobs were not read (search for the sized lines did not return). Only the facts above about their navigation were read.
- Arrival behaviour for the actual species widths was not run; the margin formula must be tested in a GameTest (item 10).

---

## 3. Movement and turning

### Takeaway
Vanilla turns the yaw by up to 90 degrees per tick in `MoveControl` while moving, so it effectively snaps; the head and body controls only add visual lag. Speed is applied through `zza * speed` acceleration, so ground speed grows roughly with the square of the attribute times the modifier. Turning on the spot cannot be prevented by configuration; it needs a `MoveControl` override (the mod already does this).

### Cited findings
- `MoveControl<T extends Mob>` (generic in 26.2): `MAX_TURN = 90`, `MIN_SPEED = 5.0E-4F`, `MIN_SPEED_SQR = 2.5000003E-7F`; `Operation { WAIT, MOVE_TO, STRAFE, JUMPING }` (protected static enum, protected field `operation`). `setWantedPosition(x, y, z, speedModifier)` sets `MOVE_TO` (unless `JUMPING`). `tick()` in `MOVE_TO`: resets `operation = WAIT`; if `dd < 2.5000003E-7F` sets `zza = 0` and returns; else `yRotD = atan2(zd, xd) - 90`, `setYRot(rotlerp(getYRot(), yRotD, 90.0F))`, `setSpeed(speedModifier * MOVEMENT_SPEED)` then jump test (see item 2). Because it returns to `WAIT` each tick, `PathNavigation.tick()` must call `setWantedPosition` every tick. `rotlerp(a, b, max)` is `protected`. HIGH. [MC 26.2 MoveControl]
- `Mob.setSpeed(s)` = `super.setSpeed(s)` (field `speed`) and `setZza(s)`. `LivingEntity.aiStep` calls `applyInput()` (`xxa`, `zza` times 0.98) then `serverAiStep()`, jump logic, then `travel(new Vec3(xxa, yya, zza))`. `travelInAir`: `moveRelative(getFrictionInfluencedSpeed(friction), input)` where on ground with block friction not above 0.6 the speed is `getSpeed()`; `Entity.getInputVector` scales the input vector by that speed and rotates by yaw. So per tick the acceleration is about `zza * speed` = `speed^2` (since `zza = speed`). Then `move()`, then velocity times `blockFriction * airDrag` (0.6 * 0.91 = 0.546 on normal ground; `FRICTION_MODIFIER` and `AIR_DRAG_MODIFIER` attributes exist in 26.2). Velocity components below 0.003 are zeroed for non-players. Steady displacement per tick on normal ground is about `a * (1 + 0.546/0.454) = 2.20 * a` with `a = (speedModifier * movementSpeedAttribute)^2` (MEDIUM, derived; not measured in game). The `speed * speed` term in `doStuckDetection` is consistent with this. HIGH for code, MEDIUM for numbers. [MC 26.2 Mob, LivingEntity, Entity]
- Water: `travelInWater` uses `speed = 0.02F` plus `WATER_MOVEMENT_EFFICIENCY` blend, `slowDown = getWaterSlowDown()` (0.8F default; 0.9 sprinting), `movement.multiply(slowDown, 0.8F, slowDown)`, gravity via `getFluidFallingAdjustedMovement`, and `jumpOutOfFluid`. `getFluidJumpThreshold()` = `eyeHeight < 0.4 ? 0.0 : 0.4` (a fixed 0.4 blocks of water, not a share of body height). `jumping && isAffectedByFluids()` in `aiStep` pushes the mob up (`jumpInLiquid`: +0.04 velocity) when fluid height exceeds the threshold. Lava is separate (`travelInLava`, 0.02F, 0.5 scale). HIGH. [MC 26.2 LivingEntity, Entity]
- `LookControl`: `setLookAt(...)` uses `mob.getHeadRotSpeed()` (default 10 degrees per tick) and `getMaxHeadXRot()` (40); `lookAtCooldown = 2`; head rotation clamped to `getMaxHeadYRot()` (default 75) from the body when navigating. `BodyRotationControl`: while moving (`xd*xd + zd*zd > 2.5000003E-7F`) it sets `yBodyRot = getYRot()`; standing it turns the body when the head leaves the `HEAD_STABLE_ANGLE = 15` band and eases the head back after `DELAY_UNTIL_STARTING_TO_FACE_FORWARD = 10` ticks. It runs from `Mob.tickHeadTurn`, so on both sides. `JumpControl.tick()` sets `mob.setJumping(jump)` and clears it. HIGH. [MC 26.2 LookControl, BodyRotationControl, JumpControl, Mob]
- Preventing turn-on-the-spot with controls only: `MoveControl.tick` rotates and sets speed in the same call, so a mob that must turn 180 degrees both turns (up to 90 per tick) and accelerates along the new yaw. To stop it, override `MoveControl.tick` (or `rotlerp` and the speed set) and hold `setSpeed(0)` until the angle error is within a gate, and/or override `setYRot` as the mod does (`Dinosaur.java:1095`, `TurnEasing.yawStep`). `LivingEntity`'s collision box does not rotate (axis-aligned), so turning has no collision effect. HIGH/MEDIUM.
- Step height: attribute `Attributes.STEP_HEIGHT` default 0.6, range 0 to 10, synced; `LivingEntity.maxUpStep()` returns it (at least 1.0 with a player controlling passenger). Other mobs: Camel 1.5, Creaking 1.0625, Axolotl, Frog, Iron Golem, Copper Golem, Turtle, Drowned, Ravager, Enderman 1.0, horse 1.0. HIGH. [MC 26.2 Attributes, LivingEntity, species classes]
- Leash and vehicles: `Mob.leashTooFarBehaviour()` disables the goal MOVE flag; `Mob.getMoveControl()` returns the vehicle mob's move control when riding a `Mob`; `Mob.getPathfindingMalus` inherits the vehicle's malus only if `shouldPassengersInheritMalus()`; `GroundPathNavigation.canUpdatePath()` allows passengers. `updateControlFlags` runs every 5 ticks. HIGH. [MC 26.2 Mob]
- Speed attribute defaults used elsewhere: `Attributes.FOLLOW_RANGE` default 16 in `Mob.createMobAttributes()`. HIGH.

Plan tags:
- D346 CONFIRMS the platform gap: vanilla cannot be configured to stop turning in place; the mod's `HerdMoveControl` plus `Dinosaur.setYRot` is the required route.
- D292 (per-species walk and run speeds): CONFIRMS that body speed is `(modifier * attribute)^2`-shaped in code, so a per-species walk speed must be set by calibration in game (also D "calibrate real speeds"), not by a linear blocks-per-second conversion. The conversion number is UNVERIFIED until measured.

### Inferences
- Because `PathNavigation.tick()` rewrites the wanted position each tick and the stuck detector reads `speed^2`, a custom speed model should keep the attribute meaning intact or override both.

### Gaps
- Real blocks-per-second for a given attribute was not measured (no game run in scope). The minecraft.wiki Mob AI page gave no conversion ([Mob AI](https://minecraft.wiki/w/Mob_AI), search of the first 100000 characters).

---

## 4. Water and other media

### Takeaway
Ground mobs treat water as passable with malus 8 and do not float unless `setCanFloat(true)` plus a `FloatGoal` (or an own rule) pushes them up; amphibious and swim navigations exist but assume small bodies; lava and powder snow are blocked by default.

### Cited findings
- Default maluses (`PathType` constants): `BLOCKED -1`, `OPEN 0`, `WALKABLE 0`, `WALKABLE_DOOR 0`, `TRAPDOOR 0`, `POWDER_SNOW -1`, `ON_TOP_OF_POWDER_SNOW 0`, `FENCE -1`, `LAVA -1`, `WATER 8`, `WATER_BORDER 8`, `RAIL 0`, `UNPASSABLE_RAIL -1`, `FIRE_IN_NEIGHBOR 8`, `FIRE 16`, `DAMAGING_IN_NEIGHBOR 8`, `DAMAGING -1`, `DOOR_OPEN 0`, `DOOR_WOOD_CLOSED -1`, `DOOR_IRON_CLOSED -1`, `BREACH 4`, `LEAVES -1`, `STICKY_HONEY 8`, `COCOA 0`, `DAMAGE_CAUTIOUS 0`, `ON_TOP_OF_TRAPDOOR 0`, `BIG_MOBS_CLOSE_TO_DANGER 4`. `Mob.getPathfindingMalus(PathType)` reads a per-mob `Map` override else the default; `setPathfindingMalus` writes it. HIGH. [MC 26.2 PathType, Mob]
- Block classification `WalkNodeEvaluator.getPathTypeFromState`: air `OPEN`; trapdoors, lily pad, big dripleaf `TRAPDOOR`; powder snow; cactus and sweet berry bush `DAMAGING`; honey; cocoa; wither rose and speleothems `DAMAGE_CAUTIOUS`; lava fluid `LAVA`; burning blocks (`NodeEvaluator.isBurningBlock`: fire tag, lava, magma block, lit campfire, lava cauldron) `FIRE`; doors (`DOOR_OPEN`, `DOOR_WOOD_CLOSED`, `DOOR_IRON_CLOSED`); rails; leaves `LEAVES`; fences, walls and closed gates `FENCE`; otherwise `!isPathfindable(PathComputationType.LAND)` gives `BLOCKED`, water gives `WATER`, else `OPEN`. `getPathTypeStatic` then maps an `OPEN` cell by the block below (fire, damaging, honey, powder snow, trapdoor) or `checkNeighbourBlocks` (adjacent damaging, fire or lava, water, damage-cautious). HIGH. [MC 26.2 WalkNodeEvaluator]
- Ground navigation in water: with `canFloat()` the start node moves up to the water surface; without it `tryFindFirstNonWaterBelow` extends the node down to the first non-water cell (the mob walks along the bottom). `GroundPathNavigation.getSurfaceY` caps its water scan at 16 steps. A ground mob "floats" only through `setCanFloat(true)` (path evaluation) plus a `FloatGoal` or equivalent that sets jumping; vanilla `LivingEntity.aiStep` then applies `jumpInLiquid` (+0.04) when fluid height is above `getFluidJumpThreshold()` (0.4). HIGH. [MC 26.2 WalkNodeEvaluator, GroundPathNavigation, LivingEntity]
- `WaterBoundPathNavigation` + `SwimNodeEvaluator(allowBreaching)`: `canUpdatePath()` is `allowBreaching || mob.isInLiquid()`; breach is only enabled for the dolphin (`mob.is(EntityTypes.DOLPHIN)`); six-direction neighbours plus horizontal diagonals; node valid only if every cell of the footprint holds water (`entityWidth` x `entityHeight` x `entityDepth`, anchored at the node) else `BLOCKED` or `BREACH` (+8 malus when the cell holds no fluid); `getMaxVerticalDistanceToWaypoint()` 0.5F; `canMoveDirectly` uses the clip ray. HIGH. [MC 26.2 WaterBoundPathNavigation, SwimNodeEvaluator]
- `AmphibiousPathNavigation` + `AmphibiousNodeEvaluator`: `prepare` temporarily sets mob maluses (`WATER 0`, `WALKABLE 6`, `WATER_BORDER 4`) and `done` restores them (mutates per-mob state during a search); adds up and down neighbours (water only); `canUpdatePath()` always true; `isStableDestination` = block below non-air. HIGH. [MC 26.2 AmphibiousPathNavigation, AmphibiousNodeEvaluator]
- `FlyingPathNavigation` + `FlyNodeEvaluator extends WalkNodeEvaluator` (343 lines; not read in full); `canUpdatePath()` is `canFloat() && isInLiquid() || !isPassenger()`. MEDIUM.
- Powder snow and lava: `POWDER_SNOW -1`; `tryJumpOn` skips `POWDER_SNOW`; `getStart` and the start-corner fallback do not rescue a mob already inside a blocked cell (the project handled this: "animals walk out of cactus and powder snow", plan line 5170). Lava malus -1; `FIRE_IN_NEIGHBOR 8` and `canCutCorner` false for fire and damaging neighbours. HIGH.
- Wading versus swimming (D291/D382, "wade then swim by depth to height ratio", "no vanilla floating"): vanilla has no height-share rule. The vanilla threshold is the constant 0.4 blocks of fluid. A share-of-height rule needs an own check (for example in an overridden `travelInWater` or a goal) and `setCanFloat(false)` plus removing `FloatGoal`. `LivingEntity.travelInFluid` and `Mob.canStandOnFluid` are overridable hooks (`travelInFluid` became `protected` in 26.2, per the primer list). MEDIUM. CONFIRMS D291's description of vanilla ("sinks to the bottom") only when `canFloat` is false and no jump is applied.

### Inferences
- A large body evaluated by `SwimNodeEvaluator` needs its whole footprint in water at every node; tall bodies in shallow water cannot swim-path, so the mixed wade-then-swim model has to stay in ground navigation with an own depth rule.

### Gaps
- `FlyNodeEvaluator` internals were not read.
- Dolphin-style breach for large bodies not tested.

---

## 5. Threading and world access

### Takeaway
Navigation and AI run on the server game thread. Chunk, block, entity-list and collision reads are not safe elsewhere, `PathNavigationRegion` is not a snapshot (it holds references to live chunks), and `ServerChunkCache` itself blocks or returns null off-thread. An off-thread path search must copy block data first. The project already lists thread-pool pathfinding as out of scope.

### Cited findings
- `ServerChunkCache.getChunk(x, z, status, loadOrGenerate)`: when `Thread.currentThread() != mainThread` it does `CompletableFuture.supplyAsync(..., mainThreadProcessor).join()`, so an off-thread caller blocks until the game thread services the task (deadlock risk if the game thread waits on the caller). `getChunkNow(x, z)` returns `null` off the main thread. The chunk cache arrays `lastChunkPos`, `lastChunkStatus`, `lastChunk` are plain arrays shifted without locks (`storeInCache`). HIGH. [MC 26.2 ServerChunkCache]
- `PathNavigationRegion` constructor: for each chunk in the range it stores `chunkSource.getChunkNow(xc, zc)` (nullable) in a `ChunkAccess[][]`. `getBlockState` reads `chunk.getBlockState(pos)` from the live chunk; a missing chunk becomes `new EmptyLevelChunk(...)` whose `getBlockState` is `Blocks.VOID_AIR` (so it reads as air, `PathType.OPEN`; the ground scan below then finds no ground and marks the cell blocked). `getEntityCollisions` returns `List.of()`. It copies no block data. Built off-thread it would get an all-null chunk array (all air). HIGH. [MC 26.2 PathNavigationRegion, EmptyLevelChunk, ServerChunkCache]
- `PathfindingContext` reads the shared `ServerLevel` `PathTypeCache` (plain arrays, no synchronisation) and `mob.blockPosition()`; `WalkNodeEvaluator.prepare` calls `entity.onPathfindingStart()` and `done()` calls `entity.onPathfindingDone()`, so mob code runs inside the search. Evaluator checks call `mob.getPathfindingMalus`, `mob.maxUpStep()` (attribute lookup), `mob.getMaxFallDistance()` (reads target and health), `level.noCollision(mob, aabb)` (entity-aware collision query). HIGH. [MC 26.2 PathfindingContext, WalkNodeEvaluator]
- What an off-thread search would have to copy first: (1) the block states (or a precomputed `PathType` per cell, plus collision top height for `getFloorLevel` and partial-collision shape for fences, doors, slabs) for the whole region cube, taken on the game thread; (2) the mob's immutable inputs (position, `AABB`, width, height, `maxUpStep`, max fall distance, malus table, `canOpenDoors`, `canPassDoors`, `canFloat`, `canWalkOverFences`, follow range); (3) own node and heap structures instead of the shared `PathFinder`, `NodeEvaluator` and `PathTypeCache`; (4) a result handed back by game-thread callback, validated against block changes made meanwhile. The copy itself reads blocks on the game thread, so the saving is the A* loop only. MEDIUM (design inference from the class reads).
- Loader documentation: NeoForge says client code runs on a separate Render Thread and that game logic belongs to the logical server; it gives no thread-safety guidance for the level ([NeoForge sides](https://docs.neoforged.net/docs/concepts/sides/)). Payload handlers run on the networking thread by default and must use `enqueueWork` to touch game state; many mod-bus events fire in parallel and need `enqueueWork` ([NeoForge events](https://docs.neoforged.net/docs/concepts/events/); search summary of [NeoForge payload registration](https://docs.neoforged.net/docs/networking/payload)). Fabric's networking page gave no thread statement in the fetched text ([Fabric networking](https://docs.fabricmc.net/develop/networking)). The project's own rule: "touch world, entity and block entity state only there [the game thread]" (`docs/java-best-practices.md`, section "Threads (EJ 78-84)").
- Known pitfall: Mojang's own guard `ServerLevel.isUpdatingNavigations` (volatile) logs and pauses in an IDE on a recursive `sendBlockUpdated` while navigations recompute; a recompute that changes blocks would recurse. HIGH. [MC 26.2 ServerLevel]

Plan tags:
- "Pathfinding on a thread pool. Measure first." (Out of scope list, backlog line ~6688) CONFIRMS: nothing in vanilla supports it; every vanilla read path is game-thread-bound.
- D70 (mixin on hot path allowed only if tests show lag) CONFIRMS: no navigation need found that requires a mixin; see item 9.

### Inferences
- The only safe parallelism is game-thread-copy plus off-thread compute plus game-thread-apply, with its own data structures, and the copy cost approximately equals the cost of a normal node evaluation pass over the region, so the gain exists only for long searches.

### Gaps
- No official NeoForge or Fabric page found that states a rule about async reads of the level; the statements above are the class evidence plus the loaders' guidance on event and payload threads.

---

## 6. Cost drivers

### Takeaway
In vanilla the dominant navigation costs are the footprint type reads per evaluated node, full searches on first request and on every stuck re-request, block-change re-paths, and sensor scans; optimisation projects cut the per-node cost, throttle far entities, or bound re-search frequency.

### Cited findings
- Per search cost drivers in the classes: node cap `16 * max(followRange, requiredPathLength)`; per expanded node up to 8 neighbour evaluations plus `tryJumpOn` and `tryFindFirstGroundNodeBelow` loops; per new position `W*H*W` type reads (item 2); `getBestH` over all targets per neighbour; `HashSet` and lists for debug only when subscribed; `Lists.newArrayList` plus `add(0, ...)` in `reconstructPath` (O(n^2) in path length, small). HIGH/MEDIUM. [MC 26.2 PathFinder, WalkNodeEvaluator]
- `PathNavigationRegion` construction per search: one `getChunkNow` per chunk column in the cube of side `2 * (maxPathLength + 8) + 1` (about 87 blocks for follow range 35, so up to 36 columns) plus `isYSpaceEmpty` per column. MEDIUM.
- Per tick: `Brain.tick` runs `forgetOutdatedMemories` (ticks every `MemorySlot`), every sensor's countdown, `startEachNonRunningBehavior` (iterates all behaviours by priority, checks start conditions) and `tickEachRunningBehavior`. Vanilla `Sensor` default `DEFAULT_SCAN_RATE = 20` ticks, with a random start delay (`randomlyDelayStart`). Goal selectors tick fully every other tick per mob (`(tickCount + id) % 2`). HIGH. [MC 26.2 Brain, Sensor, Mob]
- Entities outside the entity-ticking range are not ticked: in `ServerLevel.tick`, `entity.checkDespawn()` runs for every entity in the tick list, but `tickNonPassenger` runs only for players and for entities whose chunk is in `DistanceManager.inEntityTickingRange` (the simulation-distance area). `MobCategory` despawn distances: all categories `despawnDistance` 128 except `WATER_AMBIENT` 64; `noDespawnDistance` 32; `MONSTER` and others not persistent by category (`CREATURE`, `AMBIENT`... flags per enum). `Mob.checkDespawn` discards non-persistent mobs beyond 128 blocks of the nearest player (`removeWhenFarAway`) and with `noActionTime > 600` and a 1/800 roll beyond 32; persistent mobs reset `noActionTime`. A mob in a chunk that is loaded but outside the simulation distance does not move, path or tick its brain. HIGH. [MC 26.2 ServerLevel, MobCategory, Mob, DistanceManager]
- Paper documents `update-pathfinding-on-block-update` (disable "can improve the server performance significantly" with "almost no noticeable effect"), `stuck-entity-poi-retry-delay` ("will reduce pathfinding performance impact"), `max-entity-collisions` ("stop processing collisions after this value is reached"), and `inactive-mob-goal-selector-throttle-rate` (throttle goal selectors of inactive mobs) ([Paper per-world configuration](https://docs.papermc.io/paper/reference/paper-per-world-configuration)). A third-party mirror lists activation range defaults of 32 for animals and monsters and 16 for misc ([mintlify mirror](https://mintlify.wiki/PaperMC/Paper/optimization/entity-performance); not official). The Airplane "DEAR" design describes configurable decision rates for far entities ([blog](https://airplaneblog.pages.dev/dear-configuration); secondary).
- Lithium published change notes: "improved PathNode caching" in 0.10.0, `ai.nearby_entity_tracking` disabled in 1.19.3 because it reduces performance in normal worlds, and a split into `ai.nearby_entity_tracking.goals` and `util.entity_movement_tracking` ([Lithium changelog on Modrinth](https://modrinth.com/mod/lithium/changelog)). The per-option text in Lithium's `lithium-mixin-config.md` could not be fetched (HTTP 503 and 404); only these changelog lines were seen. An unrelated pathfinding limiter mod describes an unreachable-target cache (skip retries for 10 seconds after a search exhausts its budget), a per-tick cap on searches and a 400-node depth cap ([All Roads Lead to Rome](https://www.curseforge.com/minecraft/mc-mods/all-roads-lead-to-rome); search snippet, LOW). Published descriptions only; no code was read.
- SmartBrainLib `MoveToWalkTarget` (main branch): when the first `createPath(pos, 0)` returns null it tries a second `createPath` to a fallback position from `DefaultRandomPos.getPosTowards(... radius 10, vertical 7 ...)`, so a failed request costs up to two searches; it re-paths in `tick` when the target moved more than 4 (squared distance) from `lastTargetPos`. See item 7. MEDIUM (main branch, version caveat).

Plan tags:
- D297 and D298 CONFIRM the cost drivers (full re-path per stuck rung, 2 searches on failure in SmartBrainLib's stock behaviour).
- D70 CONFIRMS: nothing above requires a vanilla mixin; the hot spots have overridable hooks.

### Inferences
- A search that cannot reach its target runs to the node cap every time. An "unreachable target" memory with an expiry (the Brain memory system supports expiry) is the platform-native way to bound that.

### Gaps
- Lithium's per-optimisation text and Paper's activation-range page were not retrievable; no measured vanilla timings were found. The 1.5 ms and 5 ms values in the plan are estimates.

---

## 7. The brain system in 26.x

### Takeaway
Confirmed: 26.1 replaced the old serialised brain with `Brain.Packed`, `ActivityData`, `MemorySlot` and `Brain.ActivitySupplier`; `makeBrain(Brain.Packed)` replaces the old brain provider hook. Sensors default to a 20-tick scan. The project's SmartBrainLib checklist matches SmartBrainLib's `ExtendedBehaviour` lifecycle.

### Cited findings
- `LivingEntity`: field `Brain<?> brain`; constructor `this.brain = makeBrain(Brain.Packed.EMPTY)`; `protected Brain<? extends LivingEntity> makeBrain(Brain.Packed)` (default `new Brain<>()`); read path `input.read("Brain", Brain.Packed.CODEC).ifPresent(p -> this.brain = makeBrain(p))`; write path `output.store("Brain", Brain.Packed.CODEC, brain.pack())`. HIGH. [MC 26.2 LivingEntity]
- `Brain` fields: `Map<MemoryModuleType<?>, MemorySlot<?>> memories`, `sensors` (linked map), `availableBehaviorsByPriority` (`TreeMap` by priority, then `Activity`), `activityRequirements`, `activityMemoriesToEraseWhenStopped`, `coreActivities`, `activeActivities`, `defaultActivity = Activity.IDLE`, `SCHEDULE_UPDATE_DELAY = 20`. API: `Brain.provider(sensorTypes)`, `provider(sensorTypes, ActivitySupplier)`, a `@Deprecated` three-argument provider, `addActivity(Activity, ImmutableList<Pair<Integer, BehaviorControl>>, Set<Pair<MemoryModuleType, MemoryStatus>>, Set<MemoryModuleType>)`, `setMemory`, `setMemoryWithExpiry`, `getMemory` (Optional), `getTimeUntilExpiry`, `checkMemory`, `tick(ServerLevel, E)` (order: `forgetOutdatedMemories`, `tickSensors`, `startEachNonRunningBehavior`, `tickEachRunningBehavior`), `stopAll`, `removeAllBehaviors` (`@VisibleForTesting`). `record Packed(MemoryMap memories)`; `Packed.CODEC`. `ActivityData` is a record `net.minecraft.world.entity.ai.ActivityData`; `MemorySlot` is `net.minecraft.world.entity.ai.memory.MemorySlot`. HIGH. [MC 26.2 Brain, ActivityData (found), MemorySlot (found)]
- Primer confirmation: "Activities are now stored and passed around through `ActivityData`"; "`Brain.provider` takes a `Brain$ActivitySupplier`"; "`Brain` is no longer directly serializable. A `Brain$Packed` record stores its current memories instead"; "`LivingEntity#brainProvider` is removed. Brains are now built in `makeBrain`, which takes a `Brain$Packed`"; "`ExpirableValue` becomes `MemorySlot`"; `MemoryMap`; `MemoryModuleType` indicates serializability; `Sensor#randomlyDelayStart`; `addActivityAndRemoveMemoryWhenStopped` and `addActivityWithConditions` merged into `addActivity`. ([NeoForge 26.1 primer, "Activities and Brains"](https://docs.neoforged.net/primer/docs/26.1/)). HIGH (primer via WebFetch summary, matches the class read).
- `Sensor` (vanilla): `DEFAULT_SCAN_RATE = 20`, `DEFAULT_TARGETING_RANGE = 16`; `tick(level, body)` runs `doTick` when `--timeToTick <= 0` then resets to `scanRate`; `updateTargetingConditionRanges` sets the shared `TargetingConditions` ranges from the body's `FOLLOW_RANGE` before each scan (static shared objects: not thread-safe). HIGH. [MC 26.2 Sensor]
- SmartBrainLib (public source, GitHub `main`; the mod uses 2.0.3, `gradle.properties:48`; main may be newer, so UNVERIFIED for 2.0.3):
  - `ExtendedBehaviour`: `tryStart` runs `doStartCheck` = `cooldownFinishedAt <= gameTime`, `hasRequiredMemories`, `startCondition`, `checkExtraStartConditions`; `shouldKeepRunning(entity)` defaults to `false`; `stopIf(Predicate)` default `entity -> false`; `runFor` default `entity -> 60` ticks; `cooldownFor` default `entity -> 0`; `stop` sets `cooldownFinishedAt = gameTime + cooldownProvider` for every stop. `noTimeout()` = `runFor(MAX_VALUE)`. ([ExtendedBehaviour.java](https://raw.githubusercontent.com/Tslat/SmartBrainLib/main/common/src/main/java/net/tslat/smartbrainlib/api/core/behaviour/ExtendedBehaviour.java)) CONFIRMS the project checklist bullets ("shouldKeepRunning default false", "cooldownFor starts on every stop").
  - `ExtendedSensor`: `scanRate` is a `ToIntFunction<E>` defaulting to `entity -> 20`, sampled per scan, gated by `nextTickTime < level.getGameTime()` ([ExtendedSensor.java](https://raw.githubusercontent.com/Tslat/SmartBrainLib/main/common/src/main/java/net/tslat/smartbrainlib/api/core/sensor/ExtendedSensor.java)). The mod's comment says SmartBrainLib 2 uses 30 for `NearbyBlocksSensor` (`Dinosaur.java:1168`): subclass default, MEDIUM.
  - `SetRandomWalkTarget`: requires `noMemory(WALK_TARGET)`; defaults `SquareRadius(10, 7)`, speed 1, avoids water; picks with `LandRandomPos.getPos` or `DefaultRandomPos.getPos`; writes `new WalkTarget(pos, speed, 0)`; no pathability check ([SetRandomWalkTarget.java](https://raw.githubusercontent.com/Tslat/SmartBrainLib/main/common/src/main/java/net/tslat/smartbrainlib/api/core/behaviour/custom/path/SetRandomWalkTarget.java)).
  - `SetWalkTargetToAttackTarget`: memory `ATTACK_TARGET`, uses `WALK_TARGET`, `LOOK_TARGET`; clears the walk target when line of sight and within attack range 1, else sets `WalkTarget(new EntityTracker(target, ...), speed, closeEnough)`; no reachability check ([file](https://raw.githubusercontent.com/Tslat/SmartBrainLib/main/common/src/main/java/net/tslat/smartbrainlib/api/core/behaviour/custom/path/SetWalkTargetToAttackTarget.java)).
  - `MoveToWalkTarget` (in `.../custom/move/`): needs `WALK_TARGET`, no `PATH`; start: `createPath(pos, 0)`, reached when Manhattan distance `<= closeEnoughDist`; keeps running while the navigation is not done and the target is not reached; re-paths in `tick` when the target block moved more than 4 (squared); `runFor` is `nextInt(100) + 150` (150 to 249 ticks), `cooldownFor` is `nextInt(40)`; on stop clears `WALK_TARGET` and `PATH` and calls `getNavigation().stop()`, keeping the cooldown if `isStuck()` ([file](https://raw.githubusercontent.com/Tslat/SmartBrainLib/main/common/src/main/java/net/tslat/smartbrainlib/api/core/behaviour/custom/move/MoveToWalkTarget.java)). MEDIUM (summary by a small model; not line-read).
- Vanilla 26.1 also carries `MemoryCondition` (SmartBrainLib 26.1.2 release notes say `getMemoryRequirements` moved to it; search snippet only). LOW.

Checklist confirmation (`docs/java-best-practices.md`, "Brain behaviours (SmartBrainLib)"): bullets 1 to 3 CONFIRMED against `ExtendedBehaviour` main. Bullets about scoring and hysteresis are design rules, not platform facts. One correction to consider: the checklist says checks happen "only when a behaviour starts"; `MoveToWalkTarget` re-runs `attemptNewPath` from `tick`, so a behaviour can re-search without a restart (a cost the checklist does not list).

### Inferences
- Because `MoveToWalkTarget` stores no unreachable-target memory, a target that never becomes reachable costs one or two searches every cooldown (0 to 39 ticks) until the run ends (150 to 249 ticks); the mod's own budget (D297) is what bounds this.

### Gaps
- SmartBrainLib 2.0.3 sources were not read (the GitHub default branch `main` was). Version-specific defaults (scan rates, `MoveToWalkTarget` timings) must be checked against the 2.0.3 jar through the lookup server (`dependency` target) before relying on them. The file summaries come from WebFetch's small-model summaries.

---

## 8. Collision and pushing between mobs of different sizes

### Takeaway
All mob collision is axis-aligned boxes of one width. Pushing is a small symmetric impulse with no mass; vanilla has no local avoidance, confirmed.

### Cited findings
- `Entity.getBbWidth()` is `final` and returns `dimensions.width()`; boxes are `width x height x width`. `Dinosaur.getDefaultDimensions` is overridden because `LivingEntity.getDimensions(Pose)` is final in 26.2 and scales by the `SCALE` attribute (`Dinosaur.java:503-528`). HIGH.
- `LivingEntity.pushEntities()` per tick: `Level.getPushableEntities(this, getBoundingBox())` (uses `EntitySelector.pushableBy`), cramming check from `GameRules.MAX_ENTITY_CRAMMING`, then `doPush` for each; `doPush` calls `entity.push(this)`; `Entity.push(Entity)`: skips same-vehicle and `noPhysics`; computes the larger of the x or z offset `dd`, ignores `dd < 0.01`, uses `sqrt(dd)` normalisation, caps `pow` at 1, scales by `0.05F`, pushes each unless `isVehicle()` or not `isPushable()`. `LivingEntity.push` returns early when sleeping. Mass and size do not enter. Shulker and `AbstractBoat` override `push`. HIGH. [MC 26.2 LivingEntity, Entity]
- Multipart hitboxes do not change this: parts are separate unspawned hit boxes for picking (design doc, "Part"); `pushEntities` uses the parent bounding box only. MEDIUM (design doc statement; the dragon's multipart path was not read).
- Vanilla offers no local avoidance, formations, or reservation: the search ignores entities (`getEntityCollisions` returns an empty list in `PathNavigationRegion`), and `WalkNodeEvaluator.hasCollisions` uses `level.noCollision(mob, aabb)` on the region (which ignores entities) only for partial-collision blocks. HIGH.

Plan tags:
- Plan "Vanilla pushing keeps bodies apart" (backlog ~4826) CONFIRMS the vanilla mechanism but note its limit: impulse at most 0.05 per tick per pair, no pass-through.
- D75 (slow vehicle pushes mobs aside) is a separate vehicle rule; not a navigation fact.

### Inferences
- A body wider than another gets pushed apart only by the 0.05 impulse, so blocking in corridors is resolved only by the mod's own steering (`HerdMoveControl`, `ContextSteering`).

### Gaps
- Multipart-entity push behaviour of the ender dragon parts was not read.

---

## 9. Extension points (safe versus unsafe), cost and risk

### Takeaway
Vanilla itself overrides navigation by subclassing `GroundPathNavigation`, the evaluator, the `PathFinder` and the `MoveControl`; these need no access widener or mixin on 26.2. The cheapest correct use is the smallest hook that expresses the rule.

### Cited findings

Extension points (all HIGH from the 26.2 class reads; costs are derived from the same reads and are "not measured" in game):

| Extension point | Cheapest correct use | Cost (class evidence) | Risk of breaking vanilla, others, or chunk loading |
|---|---|---|---|
| `Mob.createNavigation(Level)` returning a `GroundPathNavigation` subclass | Override only `createPathFinder(int)` to install an evaluator; keep the rest | One extra object set per mob (evaluator maps, `PathFinder` with `Node[32]`, `BinaryHeap` 128). No per-tick cost. | Low. Vanilla does it for Warden, Creaking, Strider, Frog; constructors are public in 26.2. Do not share one evaluator or `PathFinder` between mobs (stateful). |
| `PathNavigation.setRequiredPathLength(float)` | Raise to the longest journey step; vanilla uses 40 (Llama), 32 (Fox), 48 (Villager, Allay, Bee, Copper Golem, happy ghast baby) | Node cap `16 * max(followRange, len)` and region radius `len + 8` grow; worst-case search cost grows with the cap (not measured) | Low. Also the correct way to avoid raising `FOLLOW_RANGE`. |
| `FOLLOW_RANGE` attribute | Only for awareness range; not for path length | Updates the node cap through `Mob.onAttributeUpdated`; also the range of vanilla `Sensor` targeting conditions and `TargetingConditions` | Medium: coupled to every sensor that reads `FOLLOW_RANGE` (shared static `TargetingConditions` in `Sensor`). |
| `setMaxVisitedNodesMultiplier(float)` / `resetMaxVisitedNodesMultiplier()` | Per-request budget (Bee uses 0.5F for random pathing) | Scales the node cap linearly | Low, but state persists on the navigation until reset (leaks to later requests if not reset). |
| `createPath(BlockPos, reachRange, maxPathLength)` | Short repair or bounded path; the third argument bounds distance and walked distance | Region radius `maxPathLength + 8`; node cap is NOT scaled by it (cap still `maxVisitedNodes`); combine with the multiplier | Low. Returns an existing path when the same target is still active (`path != null && !isDone()`); call `stop()` first to force a fresh search. |
| `setPathfindingMalus(PathType, float)` | Per-mob cost tweaks (Ravager `LEAVES 0`; Sniffer `WATER -1`) | A `HashMap` lookup per read; read often in the evaluator (cheap) | Low. `AmphibiousNodeEvaluator` overwrites `WATER`, `WALKABLE`, `WATER_BORDER` temporarily during a search. `getPathfindingMalus` can inherit from a vehicle mob. Negative malus is "blocked". |
| Evaluator subclass: `prepare`, `getPathTypeOfMob`, `getPathType`, `canStartAt`, `isNeighborValid`, `isDiagonalValid` (all protected or public, non-final) | `prepare` to reset `entityWidth/Height/Depth`; `getPathTypeOfMob` for a footprint rule; keep results per search in the evaluator's own map (`getCachedPathType`) | Runs once per new position per search; a rule that scans extra blocks multiplies the `W*H*W` cost | Medium. Never write mob-specific results into `PathfindingContext`'s shared `PathTypeCache` (one array per level, key is position only). `PathfindingContext` caches only the pure block type, so reading `context.getBlockState` stays uncached, as the mod's javadoc says. A mixin is not needed. |
| `PathFinder` anonymous subclass overriding `distance(Node, Node)` | A cheap cost-shaping hook (Warden uses XZ distance) | None beyond the original | Low. Heuristic stays `* 1.5F`; `distance` affects both cost and `walkedDistance`, so it also changes which paths exceed `maxPathLength`. |
| `PathNavigation.followThePath`, `canMoveDirectly`, `canCutCorner(PathType)`, `getMaxVerticalDistanceToWaypoint()`, `doStuckDetection(Vec3)`, `trimPath()` (protected or public, non-final) | Replace only the arrival test or the shortcut; for wide bodies replace the clip ray with an `AABB` sweep | Per tick per mob with a path; a sweep of the movement box is a few `noCollision` calls (not measured) | Medium. `isClearForMovementBetween` is a single ray at half height. `doStuckDetection` sets `isStuck` and calls `stop()`; callers (SmartBrainLib `MoveToWalkTarget`) read `isStuck()`. |
| `Mob.moveControl` (protected field assigned in ctor) with a `MoveControl<T>` subclass | Override `tick()` to gate speed and turn; reuse `rotlerp` | Per tick; trivial arithmetic | Medium. `MoveControl` also performs jumps; in 26.2 the class is generic (raw `extends MoveControl` compiles with a warning, as `HerdMoveControl` does). `getMoveControl()` returns the vehicle's when riding. |
| `Mob.createBodyControl()` | Visual yaw smoothing only (`DinoBodyRotationControl`) | Per tick on both sides | Low: no server logic. |
| `Entity.setYRot` override (mod) | Turn-rate limit | Per call | Medium: called from many places (`rotlerp` in `MoveControl`, `Mob.lookAt`); keep it idempotent per tick (the mod stores `turnTick`). |
| `LivingEntity.makeBrain(Brain.Packed)` and `customServerAiStep` | Brain creation and tick | Brain per entity: memories map, sensors, behaviour sets | Low. Do not call `Brain.tick` twice per tick (SmartBrainLib already ticks it). |
| `PathType` and `LandPathTypeRegistry` (Fabric API 0.150.1+26.2): `DynamicPathTypeProvider.getPathType(BlockState, BlockGetter, BlockPos, boolean neighbor)` | Per-block type for mod blocks | One call per uncached position (results land in the shared `PathTypeCache`) | Medium: no `Mob` parameter ([javadoc](https://maven.fabricmc.net/docs/fabric-api-0.150.1%2B26.2/net/fabricmc/fabric/api/registry/LandPathTypeRegistry.DynamicPathTypeProvider.html)), CONFIRMS backlog ~481. So per-mob rules belong in the evaluator override. NeoForge has a block-extension route that was not confirmed (UNVERIFIED). |
| `GameTestHelper`-visible hook `Mob.onPathfindingStart/onPathfindingDone` | Per-search setup and teardown | Per search | Low. Called by `WalkNodeEvaluator` only. |

Unsafe or risky (class evidence):
- Sharing a `PathFinder`, `NodeEvaluator` or `PathNavigation` between mobs, or calling `findPath` from a second thread: stateful fields (`openSet`, `neighbors`, `nodes`, caches). HIGH.
- Building a `PathNavigationRegion` or reading `ServerChunkCache.getChunk` off the game thread (block or null). HIGH.
- Calling `getChunk(..., loadOrGenerate = true)` from AI code: it blocks the game thread and loads or generates chunks (`getChunkFutureMainThread`); AI should use `getChunkNow` or the region. HIGH.
- Recursive block changes inside a navigation recompute (`isUpdatingNavigations` guard in `sendBlockUpdated`). HIGH.
- Mutating a mob's maluses outside `prepare` and `done` while a search might run on it (no concurrency in vanilla, but `AmphibiousNodeEvaluator` expects restore). MEDIUM.
- Mixins on `PathNavigation`, `WalkNodeEvaluator` or `ServerLevel.sendBlockUpdated`: not required by anything above; any would sit on a hot path (D70). HIGH.
- Access wideners: none found necessary for navigation (all overridden members are `public` or `protected`; `PathNavigation.path`, `nodeEvaluator`, `tick`, `lastStuckCheck*` are protected). `Mob.bodyRotationControl`, `Mob.pathfindingMalus`, `Mob.sensing` are private (use the factory and the getters). HIGH.

Loader events relevant to AI ticking (name-level; only the NeoForge events page was read): `MobDespawnEvent`, `LivingChangeTargetEvent` are on the NeoForge game bus ([events](https://docs.neoforged.net/docs/concepts/events/)); an `EntityTickEvent` and `EntityJoinLevelEvent` exist in NeoForge to my knowledge but were not on the fetched page (UNVERIFIED). No NeoForge or Fabric event for path costs was found; Fabric's route is the `LandPathTypeRegistry` registry above. The mod's recorded decision keeps the evaluator override on both loaders (backlog ~481).

### Inferences
- Everything the plan needs from navigation can be reached with subclassing in `common` code, with no mixin and no access widener.

### Gaps
- NeoForge's own block-state extension for path types in 26.2 (name and signature) was not verified; the lookup server could not open the NeoForge dependency jar (no binary jar for that artifact).

---

## 10. GameTest support for navigation and AI tests

### Takeaway
Both loaders run Mojang's GameTest framework. A test can spawn a mob, call `walkTo`, assert entity presence at a position, and succeed on a condition each tick with a tick limit. AI determinism is not guaranteed by the framework.

### Cited findings
- `GameTestHelper` (26.2) has `spawn`, `spawnMob(EntityType, ...)` returning a `GameTestMobBuilder` with `withNoFreeWill().spawn()`, `spawnWithNoFreeWill`, `walkTo(Mob, BlockPos, float speedModifier)`, `findOneEntity`, `findClosestEntity`, `assertEntityPresent` (type, position, AABB, radius forms), `assertEntityNotPresent`, `assertEntityTouching`, `assertEntityData`, `assertEntityProperty`, `succeed`, `succeedIf`, `succeedWhen(Runnable)`, `succeedOnTickWhen(int, Runnable)`, `succeedWhenEntityPresent`, `runAtTickTime`, `runAfterDelay`, `onEachTick`, `failIf`, `failIfEver`, `fail`, `getTick`, `absolutePos`, `relativePos`. HIGH. [MC 26.2 GameTestHelper]
- `walkTo` implementation: after 2 ticks `mob.getNavigation().createPath(absolutePos(target), 0)` then `moveTo(path, speedModifier)`. So a test asserts reach with `succeedWhen(() -> assertEntityPresent(type, target, radius))` inside the test's `max_ticks`. `Path.canReach()` and `getDistToTarget()` assert "a path exists". HIGH. [MC 26.2 GameTestHelper, Path]
- `removeFreeWill()` removes all goals and calls `getBrain().removeAllBehaviors()`; `spawnWithNoFreeWill` uses it, so it also removes every SmartBrainLib behaviour of a brain mob (the test then drives movement by `walkTo` only). HIGH. [MC 26.2 Mob, GameTestMobBuilder]
- NeoForge (26.1 documentation, current): test instances are data files `data/<ns>/test_instance/<path>.json` with `TestData` (`environment`, `structure`, `max_ticks`, `setup_ticks`, `required`, `rotation`, `manual_only`, `max_attempts`, `required_successes`, `sky_access`); built-in types `minecraft:function` (`FunctionGameTestInstance`, runs a registered `Consumer<GameTestHelper>`) and `minecraft:block_based`; environments (`minecraft:default`, `game_rules`, `clock_time`, `timeline_attributes`, `weather`, `function`, `all_of`) are batched so instances with the same environment run at the same time; structures are `.nbt` templates in `data/<ns>/structure`; in code, `RegisterGameTestsEvent` with `registerEnvironment` and `registerTest`; run with `gradlew runGameTestServer` (exit code equals failed required tests) or `/test run|runall|runclosest|runthese|runfailed`; the `client` and `gameTestServer` run configurations enable tests (`neoforge.enableGameTest`). The page says nothing about determinism or entity AI. ([NeoForge Game Tests](https://docs.neoforged.net/docs/misc/gametest)) HIGH.
- Fabric: `fabric-gametest` entrypoint in `fabric.mod.json`, test methods annotated `@GameTest` (or `@FabricGameTest`) taking a context argument, structure via annotation or SNBT, `-Dfabric-api.gametest` to run, `fabric-api.gametest.report-file` for results ([Fabric API gametest javadoc, 1.21.8](https://maven.fabricmc.net/docs/fabric-api-0.129.0+1.21.8/net/fabricmc/fabric/api/gametest/v1/package-summary.html), via search snippet; 26.2 page not fetched). MEDIUM.
- Determinism limits (class evidence): `Mob.serverAiStep` staggers goal selectors by entity id parity; `Sensor.randomlyDelayStart` randomises sensor phase from a `RandomSource`; `GroundPathNavigation` results depend on chunk load state (`getChunkNow`); weighted A* ties depend on neighbour order (deterministic given the same world); brain sensors and `SetRandomWalkTarget` use randomness. Tests should assert outcomes (reached within N ticks, path `canReach()`) and not tick-exact positions. HIGH/MEDIUM.
- The project already has the GameTest set-up: `common/.../gametest/` (`HerdGameTests`, `DinosaurNeedGameTests`, `DinosaurSaveGameTests`, `FossilGameTests`, `MachineGameTests`, `GameTestInit`); the repo grep found no `walkTo` or `removeFreeWill` use outside those helper imports. LOW (grep only).

Plan tags:
- Plan row "GameTest time limits follow the real ground speeds" CONFIRMS: `max_ticks` is a hard fail limit in the test data; because ground speed is `~2.2 * (modifier * attribute)^2` per tick (item 3), set limits from measured speeds.

### Inferences
- A navigation test needs three assertions: `createPath(...)` is non-null and `canReach()`, the mob is within N blocks of the target by tick T, and `Path`/`isStuck()` were never reported.

### Gaps
- Fabric's 26.2 GameTest documentation page and its structure-template loading rules were not read; the NeoForge page is the only 26.x primary page read.

---

## 11. Limits for large bodies (summary table)

| # | Limit | Where in 26.2 | Effect for a wide or tall body | Confidence |
|---|---|---|---|---|
| 1 | Footprint is `floor(w+1)` x `floor(h+1)` x `floor(w+1)` (integer width n gives n+1) | `NodeEvaluator.prepare` (`entityWidth`, `entityHeight`, `entityDepth`) | Over-conservative by up to one block at integer widths; Gallimimus 1 x 3, Brachiosaurus box 4 x 9 | HIGH |
| 2 | Footprint anchored at min corner of the node; start node is the floor of the body centre | `WalkNodeEvaluator.getPathTypeWithinMobBB`, `getStart` | Start footprint may be up to a block off the real body; the aim point is the footprint centre (consistent) | HIGH |
| 3 | Square footprint; no body length | `Entity.getBbWidth`, `EntityDimensions` | Long bodies cannot be tested by vanilla; need own spine or box test | HIGH |
| 4 | Cost per evaluated position `W*H*W` type reads (+24 neighbour reads on floor layer cells) | `getPathTypeWithinMobBB`, `getPathTypeStatic`, `checkNeighbourBlocks` | About 20 times a Gallimimus for the Brachiosaurus box (derived, not measured) | MEDIUM |
| 5 | Arrival window `|d| < w/2` strict, vs aim at `floor(w)/2` from the window centre | `PathNavigation.followThePath`, `Path.getEntityPosAtNode` | Margin `(w - floor(w))/2`; integer widths never pass by distance | MEDIUM |
| 6 | Waypoint vertical test `< 1.0F` | `getMaxVerticalDistanceToWaypoint` | Tall bodies on stairs and slabs pass on the node y, not floor height | HIGH |
| 7 | Diagonals blocked near danger for `w > 1`; sweep not tested | `isDiagonalValid` | Safe corners, but no body sweep for the straight segments between nodes | HIGH |
| 8 | Line-of-sight shortcut off on ground; ray not box when on | `canMoveDirectly`, `isClearForMovementBetween` | No cut-through; a ray would clip corners if enabled | HIGH |
| 9 | Step rise `max(1.125, maxUpStep)`, jump size `floor(max(1, maxUpStep))` | `getMobJumpHeight`, `getNeighbors` | Attribute `STEP_HEIGHT` sets both | HIGH |
| 10 | Drops limited by `Mob.getMaxFallDistance()` | `tryFindFirstGroundNodeBelow` | Each scanned cell costs a full footprint read | HIGH |
| 11 | Search cap `16 * max(followRange, requiredPathLength)` nodes and `followRange` walked distance | `PathNavigation`, `PathFinder` | 560 nodes at follow range 35; large bodies burn the cap faster in tight ground | HIGH |
| 12 | No entity awareness in search; push impulse 0.05 | `PathNavigationRegion.getEntityCollisions`, `Entity.push` | Herd collisions need own steering | HIGH |
| 13 | Yaw turn up to 90 degrees per tick in `MoveControl`; head 10; max head angle 75 | `MoveControl.MAX_TURN`, `Mob.getHeadRotSpeed`, `getMaxHeadYRot` | A big body turns instantly unless overridden | HIGH |
| 14 | Water jump threshold fixed 0.4 blocks | `Entity.getFluidJumpThreshold` | Not tied to body height | HIGH |
| 15 | Region cube `2*(len+8)+1` of live chunk refs; unloaded chunks read as air | `PathNavigationRegion` | A path near a loaded edge can plan into void and mark drops | HIGH |

## 12. Safe to override versus unsafe (summary table)

| Item | Verdict | Reason |
|---|---|---|
| Subclass `GroundPathNavigation.createPathFinder` and `WalkNodeEvaluator` | Safe | Vanilla precedents (Warden, Creaking, Strider, Frog); public constructors |
| `PathFinder.distance` override | Safe | Protected hook used by Warden |
| `setRequiredPathLength`, `setMaxVisitedNodesMultiplier`, `createPath(pos, reach, maxLen)` | Safe | Public API used by vanilla mobs |
| `setPathfindingMalus` | Safe | Public; beware amphibious temporary overwrite |
| `followThePath`, `doStuckDetection`, `canCutCorner`, `getMaxVerticalDistanceToWaypoint`, `canMoveDirectly` | Safe with care | Protected hooks; keep the `isStuck()` and `stop()` contract used by brain behaviours |
| `MoveControl` subclass (generic in 26.2) | Safe | Vanilla precedents (Camel, Fox, Rabbit); must be fed every tick |
| `createBodyControl` | Safe | Visual only |
| Writing mob-specific results into the shared `PathTypeCache` | Unsafe | One array per level keyed by position only |
| Sharing evaluator, `PathFinder` or navigation between mobs | Unsafe | Stateful |
| Any search off the game thread | Unsafe | `getChunkNow` is null off-thread; `getChunk` blocks; region holds live chunks; caches unsynchronised |
| `ServerChunkCache.getChunk(..., true)` from AI | Unsafe | Loads or generates chunks, blocks the game thread |
| Mixins on navigation or on `sendBlockUpdated` | Avoid | Hot path; not required (D70) |
| Calling `Brain.tick` yourself in a SmartBrainLib mob | Unsafe | Double tick |
| `Mob.removeFreeWill` outside tests | Avoid | Removes all goals and behaviours (`@VisibleForTesting`) |

---

## 13. What vanilla already does well enough for large bodies with a small fix, and where it cannot

### Takeaway
Most of the path engine is reusable. The parts that cannot be repaired by overriding a hook are: a non-square body, entity-aware planning, global search budgeting, steering between mobs, and anything off-thread.

### Works with a small fix (evidence)
1. Footprint size and shape: override `prepare` and set `entityWidth`, `entityHeight`, `entityDepth` from the movement box. Evidence: protected fields set in `NodeEvaluator.prepare`; loops read only these fields (`WalkNodeEvaluator.getPathTypeWithinMobBB`). A symmetric ceil-based footprint also needs the node-to-body mapping changed (start node and aim point), since the loop is `[x, x + W)`.
2. Arrival and waypoint acceptance: `maxDistanceToWaypoint` and `getMaxVerticalDistanceToWaypoint()` are overridable; the vanilla window and aim are consistent except at integer widths (item 2). A small fix is a tolerance or an aim-point test inside `followThePath`.
3. Step and rise: attribute `STEP_HEIGHT` (the mod already sets 1.0) drives node generation, collision step-up and the move control's jump rule.
4. Search budget: `setRequiredPathLength`, `setMaxVisitedNodesMultiplier`, `createPath(pos, reach, maxLen)` cover long journeys, cheap repair paths and tests. The 20-tick `recomputePath` throttle and the block-change trigger exist already.
5. Stuck handling: vanilla detects (`isStuck`, 100-tick sample, per-node timeout) and stops; the project only adds reaction rungs on top (behaviour level, not engine level).
6. Hazards: `PathType` maluses, `BIG_MOBS_CLOSE_TO_DANGER`, diagonal rules for `w > 1` and corner-cut denial next to fire and damage already exist.
7. Block-change invalidation of paths and of the `PathTypeCache` is built in.
8. Large mobs on stock navigation exist in vanilla (Ravager, Camel, Sniffer, Iron Golem) with `STEP_HEIGHT` as the main tuning knob.

### Cannot be made to work without replacement (evidence)
1. Bodies longer than wide: `EntityDimensions` has one width; the evaluator is a square-column test (the mod's `BodyFit` and the design doc's movement box plus spine).
2. Entity-aware planning and local avoidance: `PathNavigationRegion.getEntityCollisions` returns `List.of()`; pushing is a 0.05 impulse without mass (own steering: `HerdMoveControl`, `ContextSteering`).
3. A per-level search budget or queue: no counter exists in `PathNavigation`, `PathFinder` or `ServerLevel` (own counter, D297).
4. Turn-rate and no-turn-on-the-spot: `MoveControl.MAX_TURN = 90`; own `MoveControl` and `setYRot` (D346, already built).
5. Wading depth rule as a share of body height: the threshold is the constant 0.4 (own rule, D291).
6. An off-thread search: needs its own copied data and own search code (all vanilla classes are game-thread bound).
7. Unreachable-target memory and repair corridors: no vanilla equivalent beyond partial paths (`canReach()` false); a SmartBrainLib memory with expiry is the natural home.
8. Box-sweep shortcuts: vanilla offers only a ray (`isClearForMovementBetween`).

### Inferences
- Rule of thumb for the design review: any new idea that can be expressed as one of the "small fix" hooks above should use it; an idea that needs entity positions, body length, a global budget or another thread belongs in project code, not in a vanilla subclass.

### Gaps
- No measured cost numbers; all cost statements are derived from class structure.

---

## UNVERIFIED statements (could not confirm in 26.2)

1. Measured blocks per second for any speed attribute value (formula in item 3 is derived, not measured).
2. Ravager, Camel, Sniffer, Iron Golem exact `EntityTypes` dimensions.
3. SmartBrainLib 2.0.3 behaviour defaults: the sources read are the GitHub `main` branch. `MoveToWalkTarget` timing values (150 to 249 ticks run, 0 to 39 cooldown) and the 30-tick default of `NearbyBlocksSensor` need a check against 2.0.3.
4. NeoForge's block-state extension for path types in 26.2 (existence, name, signature).
5. NeoForge `EntityTickEvent` and `EntityJoinLevelEvent` in 26.2 (not on the fetched page).
6. Fabric 26.2 GameTest documentation (read only a 1.21.8 javadoc snippet through search).
7. Lithium per-option descriptions (`lithium-mixin-config.md` returned 503 and 404; only changelog lines seen) and Paper activation-range defaults from an official page.
8. `FlyNodeEvaluator` internals.
9. That arrival margins of the real species widths work in game (GameTest needed).
10. Multipart-part push behaviour of the vanilla dragon.
11. Whether the Fabric loader runs the same brain-tick mixin timing as NeoForge for SmartBrainLib 2 (mod comment only).
12. The cost ratio of about 20 between Brachiosaurus and Gallimimus node evaluation (derived arithmetic on the box sizes in `docs/dinosaur-hitboxes-and-movement-design.md`, assuming the movement box width and height feed `prepare`).
