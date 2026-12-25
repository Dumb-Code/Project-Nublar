# Review of Task 10: one box for paths, guard and probes (round 1)

Reviewed: the uncommitted change and the new files of the task. Short names as in the brief (`E`, `S`, `P`, `G`). Vanilla lines are from `vanilla-26.2-1-sources.jar`.

Verdict: two MUST FIX, both in `S/BodyGuard.java`. The probe, the stand cache, the key, the rounding, the filter, the door and the tests are built as written.

What I ran, in my scratch folder (no Gradle, no GameTest):
- The whole common tree compiles with plain `javac` 25: 0 errors. `ProbeGridTest`, `ClearanceBoxTest`, `CalfDistanceTest`: 26 of 26 pass.
- **A simulation, not the game**: `/tmp/claude-0/s/710832795560/scratchpad/r10/sim`. It calls the real `SpeedStep`, `BendBrake`, `TurnGate`, `TurnEasing`, `TurnCircle`, `ProbeGrid` and `HerdSpacing`. I wrote the path following, the guard (new and old), the room to turn and vanilla's step (`Entity.collide`, 1138) after the source. The paths come from a small A* of mine on random ground, 400 per row, at the walk. "Held" = the guard gives no input for 400 ticks in a row.

## Findings

### 1. MUST FIX: the fence test holds the animal, it does not stop the step
`S/BodyGuard.java` `guardStep` (226), `guard` (325 to 327), `stepsOntoFence` (446).

The task: a stopper "stops the step for that move", and "an animal that walks beside a fence ... goes on". The code takes all input from the animal while a place 0.6 ahead meets a stopper, also when its path only passes the block. A held animal has no speed, so vanilla's stuck test does not see it. It stands until the walk behaviour gives up (150 to 249 ticks by the comment of `holdPath`), and a new path to the same goal is held at the same place.

**a) It stands still beside a block with a gap.** By `BlockReads.hasGap` these are a hopper, composter, cauldron, bed, anvil, grindstone, bell and shelf. In F2.1 a lone animal walked past or over them.

| 400 paths among hoppers | F2.1, alone | Now, alone | Now, in a herd | Guard before this task, in a herd |
| --- | --- | --- | --- | --- |
| Brachiosaurus held | 0 | 84 | 84 | 0 |
| Dilophosaurus held | 0 | 4 | 4 | 0 |
| Gallimimus held | 0 | 3 | 3 | 0 |

- Brachiosaurus: a path with one right-angle bend and a hopper at its inner corner. It goes on to the next place 1.185 early, cuts the corner, and the box ahead meets the hopper for ever.
- Gallimimus: a hopper straight ahead where the path turns. It is held about 0.46 to 0.5 before the middle of the place, and needs to be within 0.4. Held in 25 of 40 starts; Dilophosaurus 31 of 40.
- A herd Brachiosaurus among cobblestone walls: held on 71 of 400 paths (4 with the guard before this task).

**b) It still steps onto a wall.** The rule "only a step that the body can make" takes the highest block in the whole box (`highestIn`). With a block 3 high in the same box, `top <= reach` is false and the test says "free".
- A lone Brachiosaurus that is sent at an oak fence which ends at a stone wall, with its way leaning a little to that wall: hold false, and it goes over the fence. Without the stone wall it is held.
- Round the end of a cobblestone wall the box 0.6 ahead is already past the corner that the body clips: 9 of 400 lone paths step onto the wall (10 of 400 with no guard at all).

Unmet: "A Brachiosaurus does not step onto a fence or a wall."

**Fix that I tried in the simulation:** keep the input and refuse only the step. When the way of this move (the box, stretched by the motion) meets a stopper, the step height of this move is 0. Vanilla then slides the body along the block as along a high wall. Result: 400 of 400 paths arrive and none steps on the block, for each species, alone and in a herd, among hoppers and among cobblestone walls. Your fence GameTests keep their meaning, but `assertIsAtTheFence` is then a touch.

Tests that must come with it: a Brachiosaurus walks a path round a hopper at an inner corner; a Gallimimus walks a path that turns before a hopper; a Brachiosaurus sent at a fence beside a stone wall stays before it.

### 2. MUST FIX: a herd Gallimimus stands still where its path turns at a wall
`S/BodyGuard.java` `isWayFree` (403) with `HerdMoveControl.GUARD_AHEAD` 0.6.

In game: a herd Gallimimus on a path (the leader's journey, a walk to water or food) walks straight at a wall of 2 blocks or more where its path turns. It stops before the turn and does not go on. A lone one goes round. The task's line is that a herd member passes what a lone one passes, and the report says so for each gap.

How it fails: the body is 0.80 wide now and its path places lie right beside walls. The box 0.6 ahead stops being free at 0.475 before the middle of the place. `PathFollow.followThePath` goes on at 0.40. Only `isInDoorway` has an exemption, for the same reason.
- Lane 1 wide with a bend, at the walk: held 0.421 before the place. Alone: arrives.
- Open ground, the path turns at a wall straight ahead: held in 16 of 40 starts.
- 400 random paths among stone walls: 19 held. The Gallimimus of F2.1 (1.2 wide, box 1.25): 0.

`holdPath` ends only a fallback path. Leader walks and need walks have no exit.

**Fix that I tried:** on a path, look no farther than the wanted point (`min(0.6, distance)`), because the search tested the body there. The lane passes, and 19 of 400 falls to 8. The rest are cut corners. If a member that faces its next node got the exemption of the doorway everywhere, those should go too (a lone animal, which has no fit test, arrives on all 400).

Test: a herd Gallimimus walks through a lane 1 wide with a right-angle bend.

### 3. NOTE: not new, and the same cause
A herd Brachiosaurus is held on 112 of 400 paths among stone walls 3 high, with the guard before this task as well. A lone one arrives on all 400. A herd Velociraptor and Dilophosaurus stand at the bend of a lane 1 wide, and the old guard held them there too. The second form of the fix of finding 2 would take it.

### 4. NOTE: smaller points
- `isInDoorway` reads the row `floor(feet)`. From a dirt path or farmland (feet at 0.9375) that is the row under the door, so the exemption does not hold there. Only a herd Gallimimus needs it (0.006 to spare on each side), and only at a door with a higher opening.
- The stand test accepts a rise of up to 0.25 above the step while the feet lie between two quarters. The report names it. It follows from the rule "rounded up".
- The report's cost of the probe is a little low; see "Cost".

## The points of the dispatch

| Point | Result |
| --- | --- |
| Adult Velociraptor through an open door | Holds. In the middle its side is 0.02 inside the panel; `fitsBesidePanel` puts its middle at 0.5226, so it takes 0.188 to 0.858 of the opening and is free. `DoorAim` leads it at 0.594. No fence test fires: a door is no stopper |
| Jump onto and off a fence or wall | Holds. In the flight the guard does not run. On top the feet are at 1.5 and the wall ends there, so the zone does not meet it. A landing place reads the feet at the node floor, and `steppedUp` finds the top. At a take-off place a Velociraptor is held 0.06 before the middle at most, inside `TAKE_OFF_BLOCKS` 0.6 |
| Climb-out, shelf kick | Hold. An operation has the tick for itself, and `guardStep` returns for a swimmer |
| Ledges | Hold. `guardStep` tests no ground. The probe reads an air cell as free, as before for a herd |
| Lily pads | Hold. On water air, on land ground, in the probe, the stand test and the ground scan |
| Magma | Not touched: the probe tests no hazard |
| An animal partly in a block | Paths: holds, the start place is used whatever its type. Guard: a Brachiosaurus that is partly in a low fence is held for each way that does not lead out of it; finding 1's fix ends that |
| Wall corner | Alone: 400 of 400 arrive among stone walls, for each species that I ran. In a herd: findings 2 and 3 |
| Exact height beside the quarter grid | Right. A Triceratops on a carpet under a roof 3 high is refused at 0.25 and at 1.25 and fits at 0.0625. With feet at 0.9375 the ground is found from 1.0 |
| Guard at an open doorway | Right for a member that faces its next node. The fence test still runs there |

## Cost, in block reads (counted from the loops)

- **Path probe, for each new place of a search with free ground**, new for a lone animal: Velociraptor 8, Gallimimus and Dilophosaurus 9, Triceratops 36, Tyrannosaurus 40, Brachiosaurus 108 (a solid cell is read twice in `shapeTop` and three times in `topUnder`). A place that is not free costs two to four block sweeps more. A search that types 150 places costs a lone Brachiosaurus about 16,000 reads more. Task 14 owns the cache.
- **Fence test, for each moving animal and tick**: Gallimimus 2 to 8, Triceratops 8 to 18, Brachiosaurus 36 to 64. Linear: 100 Brachiosaurus at most 6,400. It makes one box and no other object while nothing is ahead.
- **Tight-ground measure of a lone animal** (Task 11's hook, named by the task): once per 2 blocks of way, at most 20 stand tests. A Brachiosaurus in the open: about 2,200 reads per 2 blocks, some 70 per tick at its walk.

## The removed test

The task text names it ("The optional GameTest `memberneverenterslowgap` goes"). `aHerdMemberNeverEntersAGapLowerThanItsBox` holds the rule for a path, with the gap 2.25 high, and fails without the probe. The old test also sent the graze reach and the steering at a low gap. No test asks for that now. The text accepts it.

The eight unit tests moved with their names. No other test is gone or weaker. No line in `archunit-store`. `S` names no new package.

## Checked lines of the task

- Probe for every dinosaur, real size, own `BodyFit` of a lone animal, exact sizes in the key, feet rounded up: built.
- No `noCollision` in `S` or `P`; shapes and ground through `BlockReads` with the filter; the cover rule for water only; boats and the border kept: built.
- The fence test for every animal: built, with findings 1a and 1b. Slabs, carpets and full blocks keep the step: built.
- `spacingWidth()` untouched; `ClearanceBox` has one reader, `HerdSpacing.spacingBoxWidth`: right.
- The seven GameTests exist, and five more. Each can fail for its feature. None has run yet.
- The two hooks are in `HerdMoveControl` and `TightGround`.
- Files outside the list: none changed by this task.

# Re-review 1 (after fix round 1; changed lines only)

Verdict: both MUST FIX are closed. No new MUST FIX. Three notes.

What I ran (scratch only, no Gradle, no GameTest): the whole common tree compiles, 0 errors. `BodyGuardTest`, `ProbeGridTest`, `ClearanceBoxTest`: 25 of 25 pass. My simulation again, against the classes of now, with the new rule written after the code (`/tmp/claude-0/s/710832795560/scratchpad/r10/sim2`); `isOwnWalk`, `facesDirection`, the brake, the turn and the speed step are the real methods. It now keeps the height of the feet too.

## The two findings

| Case | Before | Now, alone | Now, in a herd |
| --- | --- | --- | --- |
| 14 rows of 400 random paths (fences, cobblestone walls, hoppers, stone 3 high; five species) | up to 112 held, up to 55 on the block | all arrive, none on the block | all arrive, none on the block |
| Lane 1 wide with a bend, wall ahead, hopper ahead, hopper at the inner corner; 40 starts each, five species | held in up to 40 | all arrive | all arrive |
| Brachiosaurus sent at an oak fence that ends at a stone wall | goes over it | stays before it | stays before it |

Note 3 of round 1 (herd Brachiosaurus at stone walls, 112 of 400) and the `isInDoorway` point of note 4 are gone as well.

## The refused step touches only the animal's own walk

| Point | Result, read in the code |
| --- | --- |
| Piston | Keeps the step: another `MoverType` |
| Jump, climb-out, kick, reverse | Keep it: `Dinosaur.travel` moves the body while the operation still runs, and `moveOperation()` is not `NONE` until `afterOperationMove` |
| Vanilla's jump, swim step, client | Keep it: `JUMPING`, `swims()`, `isClientSide`. Wading counts as a walk, which is right |
| Boat, mate, lead, knockback on an animal with no input | Keep it: the move gets faster, so `isOwnWalk` is false, and the glide after it starts from 0 |
| The same on an animal that walks in that tick | Refused. The report names it. For a lead it fits the rest: vanilla lets a led animal walk by its own path, and the search plans no step onto a fence |
| A move in a move | The inner one gets its own answer, the outer one comes back |
| A move that throws | `finally` gives the old answer back. If `beginMove` itself throws, the answer is already false |
| Who else reads `maxUpStep()` | During the move only `Entity.collide`. The path search, the ledge search and the swim code run outside a move and see the real step |
| Standing animal | No scan and no object: no input and no motion ends the test before the box is made |
| Walking animal | One scan per move, the same cells as before (2 to 64 reads), plus one look at the loaded chunk per column. The scan in the guard is gone, but for a herd Brachiosaurus at a bank |

## The stand test on hoppers and fences

No F2.1 rule and no test rests on it.
- A fence, a wall, a gate and an electric post were never ground for `standY`: `BlockReads.isHazard` holds them, so `groundBelow` said NaN before too. Only blocks with a gap changed (hopper, composter, cauldron, bed, anvil and the like).
- Only the way **up** onto such a block is refused. An animal that is on it already (a spawn, a reload, a push) has a free box at its own height and takes the first branch, which did not change. It also walks off it.
- A jumper that lands on a fence or a wall: the search uses `PathProbe.fitsAt` and `BodyFit.fits`, not the stand test, and both are unchanged. On a wall top the box does not meet the wall (feet at 1.5), and the next wall is level with it.
- A graze spot and a leader's short move over such a block are not taken now. The path search never planned that step (D387, `aStepOntoABlockWithAGapIsNotTaken`), so the two agree now.
- Hoppers and beds count for tight ground now, as fences do.

## Notes, no fix asked

1. The refusal is for every step of that move, also onto a carpet or thin snow. A body that touches a hopper with one side and a carpet edge with its front moves on neither axis. In the simulation with 25 carpet patches per field: 1 of 5,600 herd paths and 0 of 5,600 lone ones. The speed is not 0 there, so vanilla's stuck test ends that path. Cheap cure, if it shows in play: limit the step to just below the lowest surface of the stopper, not to 0.
2. The comment of `lastWalkMove` says "0 after a move that something else gave it". After a piston push, a jump, an operation or a swim step it keeps its old value, because `mayBeWalk` is false first. It lasts for one move, so nobody sees it.
3. The ten new GameTests are in both lists, one line each. I read them: each fails for its feature. None has run.

# Re-review 2 (after fix round 2; changed lines only)

Verdict: no finding. One note.

What I ran (scratch only, no Gradle, no GameTest): the whole common tree compiles, 0 errors. `CalfDistanceTest`, `GroupManagerTest`, `DinoGroupTest`: 65 of 65 pass. With the two fixes taken out of a copy, exactly the two new tests fail (`theWayToRestIsAPartOfTheRoom`, `aNewGroupDropsNoWalkAlsoWhenThePartnerLeads`), so each holds its fix.

## The calf

SmartBrainLib 2.0.3 (`FollowEntity`, byte code): the calf starts at `stop + 1` blocks and ends below `stop`, both as straight distances. "Beside its parent" is no state of its own: nobody but `CalfFollow` reads `CalfDistance`. So the questions are whether the calf still starts, and where it ends.

I put the real methods (`GrowthCurve`, `ClearanceBox`, `CalfDistance`, `MassRules`, `BendBrake.rollBlocks`) through all six species, growth 0 to 0.98, size 0.8 to 1.25 of parent and calf, and each direction to the parent, with the walk speed of an adult:

| Species | Way to rest, at most | Parent level: the old stop distance comes first by at least | Room to spare at the start distance |
| --- | --- | --- | --- |
| Tyrannosaurus | 0.99 | -0.11 (nearly grown, exactly at 45°) | 0.60 |
| Velociraptor | 0.39 | 0.24 | 0.94 |
| Dilophosaurus | 0.46 | 0.22 | 0.93 |
| Gallimimus | 0.49 | 0.27 | 0.98 |
| Triceratops | 0.63 | 0.55 | 1.25 |
| Brachiosaurus | 0.81 | 0.42 | 1.13 |

- **Parent level with it:** a calf at the start distance always starts, also a hatchling, and ends its walk where it did before. Only a nearly grown Tyrannosaurus that comes exactly at 45° stops 0.1 blocks earlier.
- **Parent higher or lower:** the calf stops earlier by its way to rest, at most 1 block, and rolls to about half a block from the side. That is the fix.
- **A calf that waits below a parent on a ledge** does not start while the room is smaller than half a block and the way to rest. It is then within 1.5 blocks of the parent's side, so it is near.
- **In water:** the land walk counts there, and a swimmer is slower and stops sooner. So it stops at most a block earlier, and only beside a parent at another height.
- **A calf that runs** (after a flight) counts its speed of now. For the few ticks until it slows down it may wait with the start. Nothing keeps that state.

## The founder of a herd

- `GroupManager.create` clears only the two marks `leaderChanged` and `deposed`. All other effects of `DinoGroup.onLeaderChange` run at once inside `put`: the trail, the layout of the band, the last leader tick, the end of a journey.
- **Merge:** `tryMerge` uses `put` and `takeDeposed`, not `create`, so the old leader of the other herd still drops its walk.
- **Join, lost leader, won challenge:** not touched. A herd that loses its leader marks the change in `dropLeader`, and the next look elects.
- Only `JoinGroup.joinNearest` calls `create`, with two animals that have no herd. So neither has a journey walk or a fallback walk to drop. A leader that keeps its own walk to water was the case before in each herd whose founder outranks its partner.

## Note, no fix asked

With a speed effect (Speed II, about twice the ground speed) a nearly grown Tyrannosaurus at 45° starts to follow at about 5.5 blocks instead of 5. It still comes.

Still to run, as the report says: the other calf tests of `BabyGameTests`, every herd test, and both tests on NeoForge.

# Re-review 3 (after fix round 3; changed lines only)

Read: the round-3 lines of `HerdSteering`, `BodyFit.canStandExactly`, the comment lines of `BodyGuard`, and both steering tests. Compiled into a scratch folder: common tree 0 errors, 443 of 443 unit tests of the social package. No Gradle and no GameTest by me. The simulation uses the real `ContextSteering`, `ProbeGrid`, `SpeedStep`, `TurnEasing` and `TurnGate`; blocks, water, fences and the guard are written after the code. It has one animal and no stuck rule (`/tmp/claude-0/s/710832795560/scratchpad/r10/sim4`).

## MUST FIX

**On a strip of land as wide as its body, between water or fences, a herd member now stops where it walked on before.** `S/HerdSteering.java:659` (`isOpenAtGuard`) with `S/BodyFit.java:174` (`canStandExactly`).

- **How it fails:** the exact look asks `standUncached`, and that also asks for water and fences. Those count for their whole block (`feetHazard`, `groundBelow`), although the body only hangs over the edge and touches nothing. The near probe and the guard round to 0.25, so they let the body hang over by up to 0.125. The exact look does not. The heading along the strip is then closed, the headings beside it are closed by the probes, and `pickPastCorners` returns STOP at each look.
- **Example:** a Dilophosaurus (0.94 wide) on a dam or bridge 1 block wide over water, 0.05 blocks beside the middle. The near probe is open (rounded to the middle), the guard is open, the exact look is closed.

Starts at each place of the strip that the old steering accepted, yaw within 10° of the strip, 2,000 runs each:

| Strip | Old steering stands | Now | Exact look for solid blocks only |
| --- | --- | --- | --- |
| 1 wide, Dilophosaurus, water / fences | 0 % | 75 / 78 % | 0 % |
| The same, start about 0.05 from the middle | 0 % | 55 / 51 % | 0 % |
| 1 wide, Gallimimus | 0 % | 19 / 21 % | 0 % |
| 2 wide, Triceratops | 0 % | 28 / 26 % | 0 % |
| 3 wide, Brachiosaurus | 0 % | 15 / 14 % | 0 % |
| Velociraptor 1 wide, Tyrannosaurus 2 wide | 0 % | 0 % | 0 % |

- **In play:** after 10 blocked ticks the follower asks for a fallback path, at most one in 60 ticks. So it goes on in short walks with pauses. In graze, within 4 blocks of its spot, it takes the place on the strip as its spot. How often a member stands that far from the middle in play I did not measure.
- **Fix that I tried in the simulation:** keep `canStand` on the grid (it is the guard's own test), and let the exact look ask only for solid blocks: the box is free, or it steps up and nothing there stops the step. No water and no ground. Then no start on a strip stands, and the corners of blocks stay fixed (the same numbers as now in the trunk fields that ran, second table).
- **Test that is missing:** a steered Dilophosaurus on a strip 1 wide between water, 0.05 to 0.1 beside the middle, comes to the end.

## The other places of the order

| Place | Result |
| --- | --- |
| Corridor between walls, 1 to 4 wide | No start stands, before or now. |
| Openings 1 to 3 wide in walls and fences, ways 2 and 3 wide | Now better: 0 % for 2 and 3 wide (before up to 22 %). An opening as wide as the body is hardly ever entered by steering, before or now; the path does that. |
| Slab, step, carpet, low roof | By reading: the exact look steps up as the grid look does, from the exact feet height. No new closure. |
| Door | By reading: the near probe closes an open door for a Velociraptor and a Gallimimus already. No change. |
| Edge of water | A wader at a bank of one block now stands in the water. Before, it stepped onto the rim and the guard held it there. Neither gets out by steering; the fallback path does it. No loss. |
| Crowd | The look reads blocks, boats and the border. No herd mate is solid for it. `crowded` and the choice of the member to which it yields are unchanged. |

Random trunks, 1,000 fields each (five of six species ran; the Tyrannosaurus only at 2 %, the Brachiosaurus not):

| Species, trunks | Stands before | Now | Solid blocks only | Stands now, not before |
| --- | --- | --- | --- | --- |
| Velociraptor 2 / 5 % | 58 / 181 | 11 / 88 | 11 / 88 | 0 / 12 |
| Gallimimus 2 / 5 % | 78 / 234 | 11 / 127 | 11 / 127 | 1 / 14 |
| Dilophosaurus 2 / 5 % | 138 / 357 | 19 / 147 | 19 / 147 | 2 / 30 |
| Triceratops 2 / 5 % | 168 / 464 | 32 / 255 | 32 / 255 | 0 / 8 |
| Tyrannosaurus 2 % | 166 | 91 | 91 | 8 |

## NOTE: headings that nobody asks

Only the old heading and the 4 best get the deep look. If all of them are closed at 0.6, the member stops, although another heading can be open. It happens only among close trunks, for a few animals in 1,000, and the stuck rule helps there. No fix needed.

## Cost, counted from the code

One exact look on flat ground reads about 51 blocks (Velociraptor), 71 (Gallimimus), 77 (Dilophosaurus), 103 (Triceratops), 130 (Tyrannosaurus) or 246 (Brachiosaurus). With 10 looks per herd and tick: about 510 to 2,460 reads. One look at the steering asks 14 to 22 places on the grid already, so this is one place more. A heading was refused in fewer than 3 of 100 looks in the trunk fields. No objection.

# Re-review 4 (after fix round 4; changed lines only)

**No finding. The MUST FIX of "Re-review 3" is closed.**

- **The stand test gives the same answer as before** (read line by line). `standUncached` was: free at its own height, then the ground there; else step up, NaN for no room or a step stopper, then the ground at the height of the step. `feetWithRoom` holds the same questions in the same order and returns that height, and `standUncached` asks `groundAt` at it. The feet height that comes in is a number, so NaN still means only "no room". Same block reads.
- **`hasRoomExactly`** asks `feetWithRoom` alone: solid blocks and the step stopper, no water, no fence beside the body, no ground. `isOpenAtGuard` asks `canStand` on the grid first, so water, fences and missing ground close a heading as before round 3. It is the version that I tried in "Re-review 3".
- **The exact look costs less now:** no reads for hazards and ground.
- **The dam test** starts where the exact look of round 3 fails: my simulation with its six starts, both ticks of the look, stands in 12 of 12 with round 3 and in 0 of 12 now. It is in `GameTestInit` and `ModGameTestProvider`. The runs in the game are those of the coordinator; I ran none.
- **Checked by me:** `BodyFit` and `HerdSteering` compile against the classes of a231f6c9. 443 of 443 unit tests of the social package pass with them. The whole tree does not compile at this moment, because files of other tasks are half built (`SearchControl`, `LabHatchlingGameTests`); that is not from these lines.

Not new, no fix asked: a body that touches a cactus of one block by less than 0.0625 counts as having room (it steps up). So it was before round 3.
