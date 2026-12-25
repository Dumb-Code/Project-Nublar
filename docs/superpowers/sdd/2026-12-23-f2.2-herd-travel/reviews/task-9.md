# Review of Task 9: one block filter, and the leaf rule in the shape of a leaf block (round 1)

Reviewed: the uncommitted diff and the new files of the task. Short names as in the brief (`E`, `S`, `P`, `G`).

Verdict: three MUST FIX. The filter, the mixin, the path type and the readers of the task's list are built as written, with one reader left out (finding 1). Findings 2 and 3 are gaps of the plan that the leaf rule opens; the builder's code follows the plan there.

What I ran (scratch folder, plain javac 25, no Gradle): the whole common tree and all unit tests of the worktree compile. `BlockFilterTest`, `WaterNodesTest`, `WaterProbeTest`, `StepRuleTest`, `JumpEdgeTest`, `ClimbOutTest` pass. A small program of mine with the real blocks gave the numbers in findings 1 to 3. No GameTest was run, and no mixin in a real game.

## Findings

### 1. MUST FIX: the path search still takes a leaf in the flight for a wall
`P/FenceAwareNodeEvaluator.java` 448 (`addJumpsTo`) calls `JumpEdge.isWayFree(level, FenceJump.IN_WORLD, plan)`. That form uses `BlockFilter.VANILLA` (`P/JumpEdge.java` 585). The launch in `PathFollow.java` 287 gives the filter, the search does not.

Unmet line: "Give the filter by hand to each reader ...: `JumpEdge` ... else a leaf closes a jump that the animal can make."

How it fails: a Gallimimus at an oak fence with leaves over it. `findTargets` gives the jumps OVER and ONTO. `isWayFree` with no filter answers false for both, with the filter true for both (run with the real blocks). So the search has no way over, and the launch is never asked. The task's own GameTest `aGallimimusJumpsAFenceUnderLeaves` must fail at "there is no way to".

Fix: give `this.filter` (or `this.jumper.filter()`) as the fourth argument.

### 2. MUST FIX (asked by the dispatch; a gap of the plan's sight rule): under a low tree a hunter never bites
`E/LeafShapes.java` 88 to 102. The rule is built as the plan has it. But a zombie can never have its eyes in a leaf, and since this package a dinosaur can. The look then starts in a full block and stops at once. The same holds for the other end: a target whose eyes are in a leaf is seen by nobody.

How often: the crown of an oak has its lowest leaves 1, 2 or 3 blocks over the ground (log 4, 5, 6) and is 5 wide. Eyes: Velociraptor 1.79, Gallimimus 2.21, Triceratops 2.55, Dilophosaurus 2.56, Tyrannosaurus 3.40, Brachiosaurus 10.57. I placed a hunter at each place under the crown and a player 2 blocks beside it, 72 cases for each tree:

| Hunter | Oak with 5 logs, sees the player | Oak with 6 logs |
| --- | --- | --- |
| Dilophosaurus | 0 of 72 | 72 of 72 |
| Tyrannosaurus | 0 of 72 | 0 of 72 |
| Velociraptor | 72 of 72 (blind only at 4 logs) | 72 of 72 |

What in play reads the sight:

| Reader | Effect when the eyes are in a leaf |
| --- | --- |
| The bite: `BiteAttack` 35 and the start test of the library (`BrainUtil.canSee`) | It does not begin, and one that began does no damage |
| The run at the prey: `SetWalkTargetToAttackTarget` | It never counts as arrived: the hunter goes on pushing at the prey |
| The end of a hunt or a fight: `Dinosaur.isValidTarget` | Reads no sight, so the hunter does not give up either |
| The choice of prey: `SoloHuntingBehaviour` through `NEAREST_VISIBLE_LIVING_ENTITIES` | It finds none; also none whose own eyes are in a leaf (a Gallimimus under an oak with 4 or 5 logs) |
| The calf: `CalfFollow` through the library's `FollowParent` (the same memory of visible animals) | A calf that follows nobody yet, or after a load, does not find a parent whose head is in or over a crown. One that follows already keeps its parent (`lastParent`) |
| Not touched | Joining a herd (`JoinGroup` scans by itself), feeders, water, food on the ground (the mod's predicate replaced the library's), the look target, the one-shot clips |
| Later tasks | 21 (`hasFoodInReach`: prey that it sees), 24 (newcomer look), 31 (the nearest adult that it sees) |

Would a player notice? For the Brachiosaurus itself no: it hunts nothing, and nothing in play reads what it sees. Its calf is the one case. For the hunters yes: a Dilophosaurus runs under a tree to the player, stands against him and never bites, for as long as he stays there. In F2.1 the leaves stopped the hunter outside, so the case is new. A running Tyrannosaurus will break the leaves at its eyes (Task 15); one that walks, is tired, or has `mob_griefing` off is blind.

Proposal, the smallest rule that I found: **an animal with leaves round its neck or head also looks from just under them.** When the look from the eyes is stopped, and a leaf that the animal passes lies in its own column between its feet and its eyes, it looks once more, from just under the lowest such leaf. For a target that is a dinosaur the look ends at the same height of the target's column. The second look is stopped by leaves as the first is, so no line of sight goes through a leaf. With it the zeros of the table become 72 of 72. An animal with leaves down to its feet (inside a hedge) stays blind, as the plan wants. Cost: the blocks of its own column (at most 11) and one more look, only after a look that was stopped; `Sensing` keeps the answer for the tick.

Tests to add: `aDilophosaurusWithItsHeadInTheCrownBitesThePigUnderIt`, `aCalfFindsAParentWhoseHeadIsInACrown`, and in `aDinosaurDoesNotSeeThroughLeaves` a second place with the eyes in a crown and a leaf wall before the pig (it still sees nothing).

Whether this goes to the lead is for the controller: it changes what a player sees.

### 3. MUST FIX: a goal inside leaves is moved on top of the leaves, where no dinosaur can stand
Vanilla's `GroundPathNavigation.createPath(BlockPos, int)` puts a goal in a solid block on the first place over it (`findSurfacePosition`, `isSolid()`). `isSolid()` reads the shape of the state with no context, and it is true for leaves (checked). `P/FenceAwareNavigation.java` (`createPath(BlockPos, int)`) passes the goal on unchanged. The plan names no such reader; no builder saw it, and no report names it.

How it fails: prey, a feeder place, a trail point or a graze spot in leaves at floor level. Until now nothing stood there, now every dinosaur can. The goal goes up by the height of the leaves, the canopy is no floor, so the path never "reaches". Species one block wide (Velociraptor, Gallimimus, Dilophosaurus) have a reach of 0, so one layer of leaves is enough.
- `CANT_REACH_WALK_TARGET_SINCE` is set, and a hunter whose prey stays in leaves gives up after 10 seconds.
- `ChaseWalk.isNearTheEnd` and each reader of `Path.canReach()` see a failed way. With Task 14 the search also counts as failed for the throttle.
- Each such search runs through its whole node budget.
It is not rare: nearly half of the trees that vanilla draws in a jungle are bushes with leaves on the ground, up to 5 wide, and a jungle is where the leaf rule matters most.

Fix: in `FenceAwareNavigation.createPath(BlockPos, int)`, when the chunk is there (`getChunkNow`, as vanilla) and the block at the goal reads as air for the animal's filter, search to the goal itself (`createPath(Set.of(pos), 8, false, reachRange)`). `FenceAwareNavigation.java` is not in the task's list, and in group 2 Task 11 has it for one Javadoc link: the controller names the owner now, or it goes to Task 14 with its test `aGallimimusFindsAWayToAGoalInsideLeaves` (leaves 3 high, `path.canReach()`, and it stands there).

### 4. NOTE: in water the hop rule is narrower than the task, and the report does not say so
`E/LeafShapes.java` 70: `isNeedlessHop` answers no for a leaf with water in it. The task says "no jump when the block that asked for it reads as air for this animal". No hop shows in play: in water deeper than 0.4 the jump only adds 0.04 of upward speed per tick, less than the fall takes away. But the move control stays in JUMPING, so an animal that wades through such leaves turns only in every second tick, which the report itself names as the reason for the line in `HerdMoveControl`. Drop the fluid test, or say in the comment why it stays.

### 5. NOTE for the hand-back
Vanilla mobs that attack a dinosaur (an iron golem, a tamed wolf) ask for its eyes too. They cannot hit one whose head is in a crown. Finding 2 does not change that, because those looks are vanilla's.

## The points of the dispatch

- **Who asks a leaf for its shape.** With a context: only `EntityCollisionContext` with a `Dinosaur` gets the empty shape. A cow, a player, an arrow and the empty context get null, so vanilla's shape. The state's cache is built with the empty context, so `isCollisionShapeFullBlock`, `hasLargeCollisionShape`, `isSolid` and the face tests are unchanged. A dinosaur's own movement, its supporting block, its room to grow (`BodyRoom`), the climb-out (`ClimbOut` 201, 211) and the hatching test ask with the animal and pass. Without a context: the jump test of the move control (held by `setJumping`), vanilla's `getFloorLevel` (overridden), `getGroundY` (harmless: a node over a leaf stands at the leaf's top anyway), the goal of a path (finding 3). `DoorAim` reads doors only.
- **Client.** The report's claim holds: `LivingEntity.aiStep` calls `travel` only with `canSimulateMovement()`, false on a client with no local rider.
- **Lithium.** It is not on this machine. The rule sits in the block and is asked with the animal's context, so a replaced `Entity.collide` still meets it. BH.2 has the test.
- **The canopy is no floor.** `typeOf` gives OPEN, so vanilla finds no ground on a leaf. The rim rules, `feetAt`, `layerTop`, `getFloorLevel`, `isStepBelow`, `fullSupport` and the landing of a jump (`isGround`, `isMiddleSturdy`, `isFenceTop`) all read with the filter. After a fall or a spawn: vanilla's start search in the air takes a canopy for ground, but no path is planned in the air (`canUpdatePath`). A spawn egg used on a leaf puts the animal on the leaf, and it falls through.
- **Path type.** A species that passes: OPEN, and WATER or OPEN with water in the leaf. One with the mode "solid": vanilla's LEAVES (price -1), and vanilla's floor on top.
- **Cost per search.** One block read per typed cell as before, then one type test; the types are kept per search. The room test makes one sweep where a hit made two. No new allocation per tick; `blockFilter()` reuses six shared objects.

## Lines of the task that I checked

- Filter: PASS, BREAK and SOLID, growth, run or charge, `mob_griefing`, the two tags, all other blocks: built, each with a unit test. `isRunning()` is false in the AI part of a tick and true after the move; Task 15 breaks leaves after the move, so that fits.
- Shape: the mixin on both loaders, null for vanilla's shape, the counter and the switch: built.
- Readers: `touchesHazard`, `touchesHazardInWater`, `hasGround`, `fullSupport`, `stopsStep`, `layerTop`, `isStepBelow`, `hasRoomToRise`, `isStepOntoFence`, `WaterNodes`, `ReverseMove`, `LedgeSearch`, `SwimEffort`, `WaterProbe` (floor and roof), `SwimTravel`, `FoodWay`: built. `JumpEdge`: all but the search's flight test (finding 1). The forms with no filter that others call are kept.
- One ground finder: `NodeSupport.grounded` and `hasGround` use `groundTop`: built.
- No hop: built (finding 4). Sight: built as written (finding 2). Client: reported.
- Food behind a leaf (D1115): built, with its GameTest.
- Tests: all names of the task are there, plus two. Each one fails when its feature is off. No removed test, no line in the ArchUnit store, no new package pair, no edit outside the list except the two `package-info.java` texts of the mixins, which list them.
- Ruled by the controller, no finding: `WaterProbe` with no context; "does not rise" as "not higher than the step".

# Re-review 1 (after fix round 1; changed lines only)

Verdict: findings 1 and 3 are closed, finding 2 is built as the lead answered. No MUST FIX. One NOTE.

What I ran (scratch folder, no Gradle): the whole common tree and all unit tests compile; 99 tests of `BlockFilterTest`, `WaterNodesTest`, `WaterProbeTest`, `StepRuleTest`, `JumpEdgeTest`, `ClimbOutTest`, `FenceAwareNavigationTest` pass. No GameTest was run.

**Finding 1, closed.** `FenceAwareNodeEvaluator.addJumpsTo` gives `this.filter`, the same object as the jumper's. My program of round 1 gave true for OVER and ONTO with that call.

**Finding 3, closed.** `FenceAwareNavigation.goalInLeaves` changes a goal only when it finds a leaf that the animal passes: at the goal, or as the first such block over a solid goal. In each other case it gives null, and vanilla's method runs with the unchanged goal.
- Not solid at once, so unchanged: a goal in air or water, beside a feeder, a jump goal in the air over a ledge, a goal beside a fence, food on the ground.
- Solid, so vanilla lifts it: a goal in a fence, a slab, a feeder or the ground. The loop stops at the same first place that is not solid, finds no leaf there and gives null.
- A species with the mode "solid": always vanilla. A chunk that is not loaded: vanilla's null, no load (`getChunkNow`).
- The search itself gets the same arguments as from vanilla (radius offset 8, not above). A normal goal costs one block read more.
- Read, not run: the goals of the F2.1 GameTests. A goal in the air over leaves stays on top of them, as the report says.

**Finding 2, the lead's answer.** `LeafShapes.Look` is vanilla's own `clip` with one method changed, so the walk, the fluids and the ends are vanilla's. `BlockGetter.clip` and `ClipContext` do the same on NeoForge. I compared it with vanilla in 400,000 random worlds (stone, slabs, stairs, fences, panes, carpets, water, leaves, leaves with water; the three block modes; three fluid modes; lines on block borders and lines of zero length):
- no leaf in the world: 0 differences, and no block read more than vanilla;
- 176,527 lines with leaves on them, against the rule counted in another way (the world with the leaves taken out, and distance + 3 x leaves at most the range): 0 differences. The blocks of the start and the end count.
- No limit but vanilla's 128 blocks when no leaf is on the line.

Readers in play: the bite (start and damage), the arrival at the prey, the hunter's memory of visible animals and the calf's look for a parent all end in `Dinosaur.hasLineOfSight`. No class of the mod has a look of its own. Other mobs keep vanilla's.

Count under the oak, range 35: 72 of 72 for the Velociraptor, the Gallimimus, the Dilophosaurus and the Tyrannosaurus, at 4, 5 and 6 logs.

In play: at a short distance nobody notices the leaves (a target 2 blocks away is hidden by 11 leaf blocks or more, one 20 blocks away by 6). The value 3 is a guess for the playtest, as the report says.

**NOTE.** `aTyrannosaurusUnderAnOakBitesAPlayerTwoBlocksAway` arms no `ChunkLoadWatch`. "Global constraints" asks for it in each GameTest of sight, and the test has an environment of its own. One line, or a comment that says why the mock player forbids it.

Finding 4 (waterlogged leaves, note) stays as it is; the report now names it.
