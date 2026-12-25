# Review of Task 22 (the measured pen)

Judged: the frozen tree `scratchpad/t22/run1` against `scratchpad/t19/treeB`. Logs read: `fast/t22a/log1` (run1: 21 of 24), `fast/t22b/log1` (copy A), `fast/t22c/log1` (copy B). I started no game. One small Java program on the compiled classes (`scratchpad/r22/src/.../R22.java`) gave the numbers marked "measured"; "read" means from the code only. Where the builder's newer tree `t22/work` already repairs a point, it says so. The report is not finished (it holds only the GameTest lines), so nothing here is "named in the report" yet.

Paths: `S` = `common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/social`, `G` = `.../gametest`.

Result: the fill, the mixins, the watch of the blocks, the owners and the budget per tick are right. Six faults in the code, three of them one line; and three points on the tests.

## Findings

1. **MUST FIX: a herd in a closed pen above the cap can still leave it by a jump, where the fence stands just past the measured cells.** `S/LeaderJourney.java` 311 to 319 and `S/RoomRules.java` 105.
   - The jump limit asks only "is the leader in the record, open, with no fence met". It does not ask where the leg ends. The fill of open ground ends 90 blocks from its start, so a fence at 92 blocks or more is not met. Measured with a closed ring of fence: at 91 blocks `metFence` is true and the limit 0; at 92, 95, 100 and 110 blocks the result is OPEN, `metFence` false, limit 2.
   - The leader near the edge of the record (it counts as inside up to one cell past it) asks a leg of 24 blocks, which ends beyond the fence, and gets a path with a jump. The limit falls to 0 only at the next look (20 ticks, about 1.8 blocks) after it has left the record. So a fence about 92 to 94 blocks from the place of the last measure is jumped (read).
   - Seldom per journey, but each journey is a new chance, and the task says: "So a herd in a closed pen above the cap of 16,384 cells stays in it, and a wild herd near a fence walks round it (D1119)."
   - Way out: no jump for a leg (or a fallback goal) whose goal is no cell of the record.
   - `anOpenResultThatMetAFenceGivesNoJump` has its fence 60 blocks away, so it does not see this. Add a fence at 95.

2. **MUST FIX (one word): a herd that does not jump loses the open-ground rule after about 90 blocks of each journey.** `S/LeaderJourney.java` 473 (`peek`) with 313 to 316.
   - `roamJumpLimit` returns 0 before it asks for a record when the herd has no jump: each Triceratops and Brachiosaurus herd, and each Gallimimus herd with a young below half size. `LegSearch.choose` only peeks. So when the leader has walked out of the first record, nobody asks for a new one until the journey is over.
   - From there `reach` is NEAR and line 490 sets "must reach" also for the ask with swimming. In open ground "a part of the way is enough" (the class text of `LegSearch`, A10). At a river where the first heading has no whole way, such a herd now ends its journey on the bank; before this task it swam. A herd that jumps is measured again and swims.
   - Way out: `recordFor` in line 473. Correct the comment at 314.

3. **MUST FIX, or a ruling: a refill runs up to four times in a row, not once per `room.refill_gap_ticks`.** `S/RoomFills.java` 38 and 195 to 197.
   - A block that changes while a measure runs starts it again at once, up to 3 times, with no wait. The task: "queues one refill, at most one per `room.refill_gap_ticks`"; the config text: "The least ticks between two checks of a pen after a block in it changed".
   - In open ground (16 ticks per measure) with a piston, a door or flowing water that changes each 10 ticks: 4 measures in 64 ticks, then the next one 200 ticks after the start of the fourth. About four times the cost that the key promises. The 1,024 cells per tick hold.
   - The test for 200 ticks cannot see it: its pen of 169 cells is measured inside one tick.
   - A restart is sensible for the first measure of a record. For a refill: finish, mark stale, wait the gap.

4. **MUST FIX (small): a follower that waits for its fallback path keeps the old jump limit when the record changes.** `S/LeaderJourney.java` 335 to 342.
   - `endJumps` takes the goal from `control.fallbackGoal()`. For a follower whose ask was refused that is null: the brain asks, and then the move control of the same tick forgets the goal, because there is no path and no walk target (`BodyGuard.onFallbackPath`, 553 to 565; the order is read in SmartBrainLib 2.0.3 and `Mob.serverAiStep`). `TravelFollow.askPathOnTrail` (431 to 434) sets the limits only for a new goal, not for the pending one.
   - So the path that it gets some ticks later can have a jump, until the refill ends. With the gates of the herd (in the worktree since Task 20) an ask can wait up to 60 ticks. The task: "in that tick it sets the journey limits again for ... the fallback goal of each follower. So ... the followers' fallback paths have no jump from then on."
   - `whenTheLastGap...` does not see it: `walkHerdPath` writes a walk target itself.
   - Way out: also use the pending goal of the follower, or set the limits before each ask of a pending goal (that line lies in Task 19's file).

5. **MUST FIX (one line): a pen or a valley that ends at the world border never reads closed, and is measured again every 200 ticks for ever.** `S/RoomFills.java` 309, with `S/RoomRecords.java` 374 to 382.
   - `ticks` says no for a column outside the border. The fill then notes the chunk as land that does not tick, and the result is UNKNOWN. But that chunk does tick, so the look each 20 ticks queues a new measure each time.
   - The border is an edge, not unknown land: `standAt` must say NaN there (`BodyFit` does already; only the short cut `isPlain` needs the test).
   - Only on servers with a small world border.

6. **MUST FIX: three tests of this task are red in run1, and two more fail by chance.**
   - `aBlockSetInThePenWall...`: the wall of stone is one block high, so the animal steps over it ("was 484"). Repaired in `t22/work` (oak fence).
   - `whenTheLastGap...` (line 248) and `rightAfterAGap...` (411) wait until the whole field reads COMPLETE. The field is 112 wide, 7 chunks. When its corner lies on a chunk border (1 in 16 on each axis, about 1 run in 8), the barrier stands in a chunk that does not tick, and the ground reads UNKNOWN for ever. That happened in copy A: test place x = -1648672, a multiple of 16, "was UNKNOWN on tick 1402". So copy A has not shown that `whenTheLastGap...` catches its fault. Repaired in `t22/work` (`assertKnows`); run copy A again for it.
   - `grazingHerdHoldsHardMinimum` ("closer than the hard minimum", tick 322) and `smallLeaderMovesKeepGraze` ("changed its graze spot", tick 456) fail in the field. The task wants them required and green in 3 runs, or the cause in the report. No cause is written yet.

7. **MUST FIX: `everyMemberOfAFencedHerdFindsAGrazeSpotInThePen` passes without the graze change.** `G/RoomGameTests.java` 656 to 679.
   - A spot needs a straight way on foot (`BodyFit.reachY`), and a fence stops that way. So no spot lies outside a fence also in the base tree, and `pen.holds(spot)` can never fail.
   - The pen covers about 61 % of the herd area, so 8 random points nearly always hold one inside; `orInside` is not needed (read, computed).
   - Take a pen much smaller than the herd area, and show with a copy without lines 389 to 391 and 418 of `GrazeFollow` that the test fails.

8. **NOTE: a dropped record can come back.** `RoomRecords.put` drops the record of a part that has joined another, but its refill stays in the queue (`isQueued`). `readerIn` finds an animal in the old cells, the measure runs, and `put` then drops the good record. When a wall between two parts of one herd falls, that is one whole measure too many and one more "stale" call. It ends there. The text of `onChange` says that a dropped record "never gets a new result"; F2.17 will rest on that. Skip a job with no asker whose record is not in `byOwner`.

9. **NOTE: the edge test does not prove "no chunk loads".** The other half of `EdgePen` lies in a chunk that is loaded and does not tick (its own check at 956 to 958), and the pen ends in that chunk. A fill that read there would load nothing. The result UNKNOWN is proved. The code itself is right: `isPositionEntityTicking` comes before each read, and such a chunk has its neighbours loaded.

10. **NOTE: small points on tests.** `whenTheLastGap...`: `hasJump(again)` is false also when `again` is null; assert that there is a path. `onAnUrgentTrip...` looks only at the leader, and the name says the herd. No copy has shown yet that these catch their fault: `aNewHerd...`, `onAnUrgentTrip...`, `whenTheRestLoads...`, `aPenHalfOutside...`, `withThePowerOff...`, `noTickFills...`, `aBlockSet...`.

11. **NOTE: herds of the other tasks now read a record in each arena.** All journeys in an arena are now "in a pen" or "unknown", with "must reach" also for swimming, and no jump. Run the journey, water and jump tests of Tasks 19, 20, 21 and 31 on the merged tree; run1 had only 24 tests.

12. **NOTE: `MOST_OF_A_HERD` = 4 is a guess and counts body sizes too.** Members from half grown to full of a Brachiosaurus herd have up to 6 size keys (measured by the rule of `bodyKey`), the other species 3. Five Brachiosaurus of five sizes push each other's record out, also that of the leader, and each pick of a spot then measures again. Write it into the report with `MOST_RESTARTS` and `NEAR_PARTS`.

13. **NOTE: the record of a young animal had no reader for its refill** (`loadedOf` gave members only), so it was dropped after each change. Repaired in `t22/work`. Nothing in this task reads such a record.

## What the runs show

- run1 (good tree): 21 of 24; the three red ones are in finding 6.
- Copy A (nobody hears of a change): `aPowerChange...`, `aWireStrung...` and `rightAfterAGap...` fail for the right reason. `aBlockSet...` and `whenTheLastGap...` failed before they reached their subject.
- Copy B (each ground open): `aHerdOfAdult...`, `aFenced...`, `aRaptorPack...`, `whileAPenReadsUnknown...`, `aNearTarget...` fail for the right reason.
- NeoForge has not run. Its mixin is the same text, and the patched `Level.markAndNotifyBlock` (290) calls the same method.

## Checked and right

- **Mixins.** `Level.setBlock` 264 calls `updatePOIOnBlockStateChange` after the change; HEAD is needed (early return). Both JSON files have `defaultRequire` 1. World generation calls it from `WorldGenRegion.setBlock` on worker threads: `isSameThread` comes first, before any map. On a server with no pen a change costs that test and one look-up of the level; with pens elsewhere one more by chunk.
- **Wires.** The shape of a wire that was removed is gone when the mixin asks, but each cut, removal, explosion and power change is a fence report (`Connection.reportRun`, `preRemoveSideEffects`). A wire block whose wires are all cut goes away, so a broken fence opens the pen.
- **Cells per tick.** `advance` adds and looks at no more than the budget, for 16 to 16,384; several measures share one tick. Both keys come through `TravelKeys`.
- **The watch sees each change that matters.** 60,000 random blocks of land, bodies of 1 to 3 columns: 12,446 changes altered the cells, and `isTouchedBy` missed none (measured; steps of 1, no water).
- **No chunk load** by the fill, the look or the targets.
- **Lifetime.** Records hold herds, ids and shared filters, no entity and no level; the map has weak keys; owners that are gone, merged or unloaded are dropped within 20 ticks. The loops over records change no list that they read.
- **Many herds in one pen:** one record and one refill each, first in, first out, inside the one budget of the level.
- **A pen that is too small:** no journey, a new try after 200 ticks (a pack: after its interval), and the graze moves go on. While it is not measured, the leader asks at most 32 paths, one per tick, and gives up.
- **Rules built as written:** closed, open and unknown; swim but no floor; fences as edges with power or without; 8 cells, the farthest at 12 blocks or more; near targets of at most 24 blocks with "must reach"; limits lowered in the tick of the change for the leader and for followers on a path; `setForTest` in the two jump tests, the last-gap test and the A9 test; graze moves of the leader; all 8 named unit tests and the one of "Jumps".
- **Files.** `HerdArea` and `GrazeSpots` did not need a change; the test lies in `GrazeFollow` and `LeaderJourney`. No other file is touched, no test removed, no new package pair, no line in the archunit store.

# Re-review (run2)

Judged: `t22/run2` against `run1` (the new classes) and against `t19/treeKp` (the changed ones), and the copies A, B, C, E. By reading; one small calculation. No run of run2 was there yet. `task-22-report.md` is still the version of 06:26 with test lines only; I read the draft `t22/report_body.md`.

## Closed

- **1** (jump past the last cell): `jumpLimit` needs a goal in the measured ground, one cell beside it included. A fence that was not met is never so near. Unit test and GameTest catch it.
- **2** (herds with no jump): `choose` and `roamJumpLimit` ask for a measure in every herd.
- **3** (one measure per gap): the restarts are gone. A change during a measure ends in "stale" with one refill at start + gap. A stale record always has a waiting or running measure, or it is dropped: I found no way to a record that stays stale with nobody to measure it.
- **4** (waiting follower): `TravelFollow` sets the limits before each ask. The code is right; its test is not, see R3.
- **5** (world border): an edge for walking and for swimming. Nothing reads UNKNOWN for it any more.
- **6** (two tests that failed by chance): the reason is right. The barrier stands one block outside the field; with the corner of the field on a chunk border it lies in a chunk that does not tick. The numbers fit: the failed run had x = -1648672 (a multiple of 16); in the green run the two fields had x mod 16 = 12 and 14 (worked out from two logged places and the order of the tests; no log line gives them). `assertKnows` holds in both cases.
- **8** (a dropped record that came back): `withdraw`. **13** (young): repaired. Of **10**, the null path is repaired.

## Open

### R1. MUST FIX (one line): the waiting refill of one part of the ground stops the first measure of another part

`S/RoomFills.java` 84 and 108 to 112. `askFirst` does nothing while any job of the same herd and body size is in the queue, also a refill of another part that is not due for 200 ticks. So when the leader has walked out of a stale record, or a wall has cut the herd in two, the ground where it stands now is not measured until that refill has run.

- Usual case: up to 200 ticks with no result.
- Worst case, and new in run2: the old part is so large that its measure takes more than one tick, something in it changes in each measure (piston, door, flowing water), and a member of the same size still stands there. `finish` now queues the next refill in the same call, so there is never a tick with no job, and the new ground is never measured. In run1 a clean measure left a gap. I missed the block itself in the first review.
- In game nobody stands idle: the herd makes only trips of at most 24 blocks and jumps nothing, for as long as this lasts.
- Way out: only a first measure (a job with an asker) may stop another first measure. `beginNext` already drops one whose ground is known by then.

### R2. MUST FIX (one word): the new look at the graze spots can keep the runner busy for ever

`S/GrazeFollow.java` 204 to 207 (`isInPen`) calls `penOf`, which asks for a measure, for each member with a spot, once per second. A herd keeps at most 4 records. When it needs more (three body sizes in a pen that a gate cuts in two, or five Brachiosaurus of five sizes), each new record pushes one out, and its member asks again in the next second. In run1 that happened only at a pick, each 30 to 90 s. A first measure has no gap of 200 ticks, so the ruling "one measure per gap" does not hold it either. Use a look that starts no measure (`peek`) here.

### R3. MUST FIX: `aFollowerThatWaitsForItsPathGetsNoJump...` cannot see a refusal

Its environment is empty (`t22/lines.py` line 13, and the JSON in run2), so the path budget is the 1,000 of the GameTest server. The crowd of 44 takes no turn away then, the follower gets its path at once, and `refusalsOf(far) >= 3` is not reached. It needs `ai.path_budget_per_tick` = 4, as the refusal tests of Task 21 have. Until then it should be red in the good tree, and its red in the copies A and C proves nothing.

### R4. MUST FIX: `everyMemberOfAFencedHerd...` still has no check that its fault can break

The comment says that a body of half a block steps over a fence on the straight way. It does not: a fence counts with its whole block (`BodyFit.feetHazard`), so a way over it needs a step of 1.5 blocks, and the steps are at most 1, rounded to 0.25. Calculated for bodies of 0.45, 0.51 and 0.58 blocks: 0 of 1,200,000 random ways cross the fence. So "a spot at ..." can never fail, and copy C can only turn red by chance with "a member has no spot". Read the message of copy C. A pen that is a small part of the herd area (below about 10 %) makes the need for `orInside` visible.

### Notes

- Finding 6: the two graze tests (`grazingHerdHoldsHardMinimum`, `smallLeaderMovesKeepGraze`) still have no cause in the draft report.
- The draft report, "Differences" point 1, still describes the three restarts.
- Findings 9 (the edge pen lies in loaded land), 11 (run the tests of the other tasks) and the leader-only check of `onAnUrgentTrip...` stay as notes.

## Stale or unknown for longer than before?

- A first measure that meets a change now reads stale for up to 200 ticks; in run1 it was measured again at once. A pen that something changes all the time reads stale nearly always, as in run1.
- Stale means near trips, free graze spots and no jump. I found no state in which an animal waits for a record: the near search ends after at most 32 asks, a herd tries again after 200 ticks, a pack after its interval.
- The one real lengthening is R1.

# Re-review 2 (run5)

Judged: `t22/run5` against `run2` and against the worktree of 08:06, the copies run5E and run5d, and the logs of run2A to run4t. Of `fast/t22g5d` only the first two minutes were there. By reading; one small calculation. `S/`, `G/` as in the task.

## Closed

- **R1**: only a first measure stops another first measure (`RoomFills.askFirst`). `aSecondPartOfAPen...` is red in run3C for the right reason.
- **R2**: `GrazeFollow.isInPen` uses `peek`.
- **R3**: the environment has `ai.path_budget_per_tick` = 4 in the JSON. Copy C is red with "it plans a jump".
- **R4**: a pen of glass panes. Copy C is red with "a spot at (73.4, ...)", outside the pen.
- **The three faults of run2**: legs to a far target of known height (`mayGoStraight`), the border goes back on success too, the edge pen has its own floor over the land. All three are right in code.

## Open

### R5. MUST FIX (one method): `openGround` does not hold when a first measure runs already

`S/RoomRecords.java` 146 to 161 with `S/RoomFills.java` 214 to 218 and `RoomRecords.put`. A member asks for a measure at its first pick of a graze spot, 0 to 59 ticks after it begins to graze. When that measure is running while a test calls `setForTest`, `find` gives null, `measureNow` puts a second record with the forced result, and a few ticks later the running measure ends. Its area holds the first cell of the forced record, so `put` drops the forced one. The herd then goes on in a ground that reads closed or unknown, in the middle of its journey, and no test says so. (`beginNext` drops a measure that still waits; only the running one gets through.)

It needs a measure of more than one tick, so an arena of more than 1,024 cells: `herd_track` 1,536 blocks (2 ticks), `herd_strip` (7), `herd_field` (13).

- `JourneyScenes.join`: the herd forms in one tick and the ground is opened in the next one. Each follower asks in between with a chance of 1 in 60. Calculated for the 36 scenes: 1.6 scenes per full run lose their ground.
- `HerdTravelGameTests`: `startAfterStanding` waits 5 ticks, and `JoinGroup` is a core behaviour, so the herd can form by itself in the first of them. Then about half of the starts with 12 animals and nine of ten with 36 lose it (calculated, not run).
- What it does: jumps end, and in an arena on a chunk border the leader walks in legs of 24 blocks. A test that wants a jump turns red by chance. A test that wants no jump (the A9 fence) stays green for the wrong reason.
- Way out: `setForTest` takes the waiting and the running measure of that owner and body size away first.

### R6. MUST FIX (open until the runs say it): the journey that ended NO_PROGRESS

`aFencedGallimimusHerdMakesFourJourneys...` is a named line of the task and was red in run4 (`fast/t22f`, 425 ticks, 2.1 blocks walked). The report has no cause. What I can add: in run4 `JourneyState.pathEnded` ended a journey at the second walk end in one place; the rule for a leader that another animal holds (Task 21, 600 ticks) came into the base only with run5. In t22g5d the leader stood 40 ticks on a path that reaches its goal, and all six journeys so far arrived. That fits a leader held by its mates, but it proves nothing. The test needs several green runs, or a log of a hold.

## The four questions

**(a) Do the test classes ask less?** No check, bound or wait is weaker, in the seven classes and in `HerdGameTests`: each got the one line, before the journey and, in the strips, before the counters. The line gives back the rules from before this task. The exception is R5: there the line does not do what it says.
NOTE: a forced ground holds the leader everywhere, so no measure runs on the strips of Tasks 28 and 29. Their numbers leave out the cost of this task. Say so beside them.

**(b) Is the column read right for a body 3 columns wide?** Yes. The key holds the row; the value is the same question as before, asked per column; the body stands free only when all 9 columns say yes.
- Wall: a column in it says no, then the full stand test decides, as before.
- Step: another row is another key.
- Slab: it is no full block and has a shape, so it always goes to the full test; feet at half a block never use the memory.
- The memory lives for one measure. A block that changes in it marks the measure as stale.

**(c) Can a measure still take a long tick?** On flat ground no: warm, 1,521 cells of a Gallimimus take 1.5 to 2.2 ms of CPU, the worst tick 0.9 to 1.4 ms (t22g5d). In rough land it is not known. The budget counts cells, and each cell that is not plain (slope, slab, tree, wall) costs the full stand test with the whole box, up to three times for a Brachiosaurus. The memory of columns does not help there. All measurements are on flat floors.
NOTE: measure one Brachiosaurus in rough land, warm, with the code of run5d. The plan limits cells only, so this is no unmet line.

**(d) A pen beside a chunk that does not tick.** Yes, that is the plan's wish: "No cell left and such a column noted = unknown", and it is looked at again every 20 ticks. It stays so only while no player is near enough to make the chunk tick. The herd makes short trips and jumps nothing, nobody stands idle, no measure repeats, and a pen that read closed before keeps its result. No change needed.

## Note for the merge

The worktree has moved since 07:58: `DinoGroup`, `JourneyState`, `JourneyPolicy`, `StraightWay`, `HerdGameTests`, `HerdTravelGameTests` and `ReplanGameTests` are newer there than in run5. Whole files copied from run5 would undo that work, for example the two ditch tests in `ReplanGameTests`. Take over only the lines of this task.

# Re-review 3 (budget, message and own-path patches)

Judged: `t22/budget.patch`, `t22/edgemsg.patch`, `t22/penpath.patch`, read in `t22/runJ` (the joint tree with all of them), and the logs t22hF, t22hd, t22k, t22kX, t22kr, t22kt, t22l9, t22l9Y. Of the own-path patch only t22runJ had ended: its tests are green. The copies J1 and J2, which show whether the two new tests can fail, had not. By reading, and one small calculation with the compiled fill rules of t22l9. `S/`, `G/` as in the task.

## Closed

- **R5**: `setForTest` stops the measures of that owner and size first. Without it the new test is red (t22hF, "was COMPLETE").
- **R6** is with Task 18 and not judged here.
- **edgemsg.patch**: only the message changes. Without the rule for land that does not tick both tests are red with "Expected the pen to be UNKNOWN: was COMPLETE" (t22l9Y); with it they are green (t22l9).

## Open

### R7. MUST FIX: a member that went out for food or water does not come home once it has lost its graze spot

`S/GrazeFollow.java`, `pickSpot` and `standWithoutSpot`, with `S/RoomRecords.memberJumpLimit`. The code of the spots is older than the patch, and I missed this in the earlier rounds. But the patch says that such a member "gets home".

With its old spot in the pen it does: the spot is kept while it drinks, the goal lies outside its own ground, and it may jump. It loses that spot in three ways:

- The herd begins a journey: that clears all spots. So also each member that leaves a roaming journey for a critical need.
- Two asks for a path fail while its ground outside is not measured (limit 0, `FAILED_FALLBACKS_BEFORE_REPICK` = 2). In rough land, or behind other herds in the line, the measure takes longer than that.
- It is more than 24 blocks from the spot when it follows again.

Then `pickSpot` asks the ground of the member. Outside the fence that is open or not known, so each random point of the herd area counts that it reaches in a straight line from where it stands: only places outside. The herd area has a radius of 14.4 blocks for 5 Gallimimus and 27.4 for 20 (`HerdArea`), so in many paddocks it reaches over the fence. The new goal lies in its own ground, and it needs no jump. With no spot but inside the area it just stands.

- In game: the animal grazes along the outside of its fence for as long as the herd area reaches over it. The task says that a fenced herd finds its graze spots inside its paddock.
- Way out: a member that is in other ground than its leader, when the ground of the leader is closed, takes no spot in its own ground and asks its way to the middle of the herd area, also from inside the area. And an ask with the limit 0 only because nothing is measured yet should not count as a failed one.
- No GameTest shows a member that comes home; the two unit tests of `memberJumpLimit` only repeat the rule. Add one with the area scale of the game: the member stands outside with no spot, and must be in the pen again.

### R8. MUST FIX (one number): the bound 1,946 lets three measures pass

`G/RoomGameTests.java`, `aBlockThatMovesAllTheTime...`. The comment says "Two measures fit, and three do not". Calculated with the new fill: one measure counts 584 with the block away, 646 with it there, and 584 to 646 while it moves. Two count 1,168 to 1,292, three 1,752 to 1,938, and that is under 1,946. The fault of run8X (2,522) is caught, a third measure in 400 ticks is not. The bound is three of the smallest less one: `3 * (SMALL_PEN - 1 + 8 * 52) - 1` = 1,751.

## The questions

**(4) Shut out of food or water? No.** A walk to food, water, a carcass or prey has a walk target of its own. The ladder sets a limit only with no walk target and while the herd steers the animal, and the three asks are herd walks. A limit holds only for a goal at most one block from its own goal.

**Out of its own pen? Yes, when it has lost its spot: see R7.** With its old spot it gets home.

**In a burning or flooded pen? The patch takes nothing away.** There is no flight from fire in the code (`Panic` is commented out in `Dinosaur`), and the way of a tired swimmer to a bank has its own goal with no limit.

**Does an old limit stay on?** Until the member follows its herd again (`FollowFormation.start`). Until then it can only touch a walk to the same place, one block round it. An animal that stops being a follower keeps it, with the same small effect. No finding.

**Are urgent trips, needs, fights and flights free? Yes.** On an urgent trip, also for a late member after it, the limit is infinite. In a hunt or a fight the follower behaviour is stopped, so nobody sets one.

NOTE, a hollow in a pen: the fill goes down up to 3 blocks but not up again, so the pen's ground holds a hollow 2 or 3 blocks deep with no ramp, and the limit there is 0 (calculated: the pen reads closed, holds the hollow, and from the hollow 9 cells are reached). A grazing Gallimimus or Velociraptor walks in, and its own path does not lead out any more; before the patch it jumped out. Its next walk to food or water frees it. The same holds in open land with a fence somewhere in the measured ground. For the lead, or a jump to a cell of the same ground stays free.

NOTE, a late member: `TravelFollow.setLimits` still takes the limit of the leader's ground, 0 in a pen. A member outside waits at the fence until the ladder has tried its last rung for 60 ticks; then it grazes, and R7 applies. The same rule as in `limitOwnPath` belongs there.

**(2) Is a measure starved? No.** The line is first in, first out; a refill that is due goes to its end; each tick a measure gets on, also at the least budget of 16. But the wait is longer: up to about 220 ticks for one large measure in rough land, for each herd and body size before it. That is more than the gap of 200 ticks, so ten herds in rough land wait about 2,200 ticks for a new ground, with short trips and no jumps meanwhile, and one changed block in those 220 ticks makes the result stale at once.
NOTE: with 4 in place of 8 it is half of that. By the builder's own numbers a Brachiosaurus then takes about 3 ms per tick, within the controller's goal of 4. I would take 4.

# Re-review 4 (pen.patch: the way home)

Judged: `t22/pen.patch` as it stands in `g5` and `t22/runK` (same files), against the patch before it. Runs: t22runJ, runK and runKb green; J1, J2 and K1 red, each by its own test. By reading; the case of R9 has no run.

## Closed

- **R8**: the bound is 1,751.
- **R7**, for each of the three ways to lose the spot (a journey of the herd, two failed asks, more than 24 blocks away): the member picks no spot out there, gives up one that it took before its ground was measured within 20 ticks, and asks its way to the middle of the herd area, also from inside the area. A late member may jump in. The new test covers the way "more than 24 blocks"; the other two end in the same code.
  - NOTE: it holds only while the ground of the leader reads closed and not stale. Beside a pen above the cap, one that reads unknown, or one with a block that moves all the time, a member still grazes outside.

## Open

### R9. MUST FIX: a herd jumps OUT of its closed pen when its leader is outside

`S/TravelFollow.setLimits` and `S/RoomRecords.memberJumpLimit`. The comment says "may jump back in", but the code asks only `isApart`, and that is also true for the members in the pen when the leader is the one outside. Then their goal (the trail, or the middle of the herd area) lies outside their ground, and the limit is infinite.

- How it happens in play: water or a feeder outside the fence, but inside the herd area (radius 14.4 blocks for 5 Gallimimus, 27.4 for 20; the search for water reaches 20). `JourneyPolicy.leadsOutOfArea` is false, so the leader jumps out alone and no urgent trip begins. Nothing brings a leader home. Its next roaming journey starts outside, in open ground, 156 to 314 blocks long, and each member in the closed pen gets a path over the fence.
- The plan: "A roaming journey never leaves a pen by a jump." Before this patch `TravelFollow` gave 0 here. The own paths of a grazing member (`limitOwnPath`) have had it since the patch before; I passed that then, and it was wrong.

### R10. MUST FIX: "home" is the ground where the leader stands now, not the pen of the herd

`S/RoomRecords.homeOf`. It asks only whether the ground of the leader is closed.

- Two paddocks side by side: the leader of A jumps into B to drink, inside the herd area. As soon as B is measured, each member in A counts as outside: it gives up its spot within a second, takes no new one, and all of them press to the middle of the herd area in A, for as long as the leader is in B. When the leader roams in B, they jump into B. The same with A inside a larger closed ground.
- A wild herd whose leader jumps into a paddock for a feeder: the members outside lose their spots in the same way, and with the next roaming journey in there they jump in.
- A fence that a player builds through a pen, to keep one animal apart: that animal, in its own closed part, counts as outside and jumps over the new fence.

**One way out for R9 and R10:** let `homeOf` alone open the jump, in `memberJumpLimit` too, and let it give a home only when (1) the ground of the leader is closed, as now, (2) it holds the middle of the herd area, and (3) the ground of the member is not itself closed. The price: a member that stands outside in a larger closed ground stays there; for the lead. Tests: the leader is set outside the pen and begins a roaming journey, and no member leaves the pen; the leader is set into a second pen beside it, and the members keep their spots.

## The questions

- **Into a pen that is not its own?** Yes: R10.
- **An animal that was let out on purpose?** With an open gate both sides are one ground, and nothing happens. With the leader outside, the herd jumps out (R9). Nobody runs back and forth: a member jumps toward its leader and stays there.
- **Can two states flip and make it jump in and out?** No. While its own ground is not measured the member does not count as outside and gets no jump beyond that of its ground. While the ground of the leader is stale it keeps or picks a spot where it is, and goes on home after the next measure. Each free jump leads toward the leader, so a flip changes only when it jumps, not the direction.

# Re-review 5 (pen2.patch and pen3.patch)

Judged: both patches in `t22/runQ`, against `t22/runK`. By reading. Runs t22Q to t22Q3 had no result yet. `fast/g5bn`: half 2 is green, half 1 is not: two required gap tests are red (`whenTheFirstHerdIsHeldInTheGapFor200Ticks...` and `twoHerdsOfSixTriceratops...`). They are not of this task.

## Closed

- **R9**: from closed ground the limit is 0 for a trail or a middle outside (`RoomRules.memberJumpLimit`), for the ladder, the graze paths and `TravelFollow`.
- **R10**: a leader in the next paddock or in a pen that does not hold the middle of the herd area changes nothing for the members. An animal that a new fence cuts off stays where it is.

## Open

### R11. MUST FIX: a member in closed ground that does not hold the middle of the herd area presses against its fence, in the worst case for good

`S/GrazeFollow.java`, `pickSpot`, `settleSpot` and `standWithoutSpot`. This follows from the rule that I proposed in re-review 4; I did not name this price there.

Once the middle lies outside the pen, a member in it finds spots only where the herd area still reaches into the pen. With none, `standWithoutSpot` steers it to the middle at the catch-up speed, and its path has no jump. So it stands at the fence and pushes. The plan: "never a herd that presses against its fence toward a far place".

How the middle gets out:

- The leader is in a neighbour paddock (`goesHome` leaves it there) and makes its next roaming journey, after 2,400 to 6,000 ticks. The end of the journey moves the area to it.
- The leader finds no whole way home, so pen3 moves the area to it at once. `theHerdAreaMovesToALeaderThatHasNoWayHome` looks only at the area, not at the four that stay.
- A player leads the leader away, or the herd is on a far urgent trip and one member slept.
- A fence is mended or moved so that the middle lies on the other side.

What ends it: an urgent trip of the leader, or a need of the member that leads it out of the pen. In a pen with food and water neither has to come. `ApartRule` makes the rest a herd of its own only after 72,000 ticks, and only when it is more than 32 blocks from the others; the next paddock is nearer, so there it never does.

Way out: a member whose own ground is closed and does not hold the middle takes its pen for its area: spots anywhere in that pen, and with none it stands. No steering to the middle. Tests: in the two tests above, go on until the area has moved, and ask that each member has a spot in its pen and none stands at the fence.

## The questions

**Can the leader's rules lock a herd for good?** The members yes, see R11. The leader itself no, with one open end:
- NOTE: `goesHome` waits with no limit while its ground is not measured, and tries again with no limit when it has a path but does not get home. The area does not move meanwhile, and the leader neither grazes nor roams. Its herd grazes on. Give it an end, for example 1,200 ticks, then move the area.
- Behind a wall, in open ground: no whole way, the area moves (R11 for the others). In closed ground: it stays and roams there.
- Two pens in one area: only the one that holds the middle counts.
- A fence that is opened: the pen counts until the next measure, at most about 200 ticks and the time of the measure. When no animal of that size is left in it, the record is dropped, so nothing stays. Mended or moved: the new measure decides; a middle on the other side is R11.

**Does a whole herd jump out except on an urgent trip?** No. But a drag is an urgent trip too: when a player leads the leader out over or through a low fence, all adults that can jump go after it, as before this task.
- NOTE: a member whose own ground is not measured gets the limit of its leader's ground in `TravelFollow`. That can be above 0 when the leader is more than about 90 blocks from any fence. `memberJumpLimit` should give 0 while `own` is null, as `limitOwnPath` does.

**Does an urgent trip still move the area on arrival?** Yes: both ends of a journey call `endJourney`, which moves it always; the new condition is only in the graze look.
- NOTE for the lead: so water inside the herd area (14.4 blocks for 5 Gallimimus, 27.4 for 20) brings the herd home, and water farther away moves the whole herd out of its pen for good.

**Any flip in and out?** None found. A jump leads only from open ground into the pen that holds the middle. The way out is a need, and `LeaderJourney` starts only with no walk target, after the walks to water and food. A door that moves all the time makes the pen count or not count from measure to measure; that changes when an animal goes home, not the direction. If the measure falls on the open door while the leader is out of the area, the area moves to it.

# Re-review 6 (the new pen3.patch)

Judged: `t22/runR` against `t22/runQ`, by code only. t22Q is green; Q1 and Q2 are red, each by the tests of its fault. runR, R1 and R2 had not run.

## Closed

- **R11, while the herd grazes**: `areaOf` gives a member in closed ground without the middle its own surroundings of 24 blocks, and `pickSpot` keeps to its pen. With no spot it is inside its own area, so it stands. It is not steered to the middle.
- `memberJumpLimit` is 0 while the ground of the member is not measured.
- `goesHome` ends after 1,200 ticks.

## Open

### R12. MUST FIX: a member that is cut off still presses against its fence on each roaming journey of its leader

`S/FollowFormation.wayOf`. It asks only for the state of the herd: in TRAVEL each follower gets `TravelFollow`, and a late one after the journey too. `isCutOff` is asked only in `GrazeFollow`. So as soon as the leader sets off outside, the members in the pen steer to the trail or to its tail, ask paths with the limit 0, and push at the fence. After the journey they count as late and go on until the stuck ladder has been on its last rung for 60 ticks.

- It is no small part of the time: a journey outside is 156 to 314 blocks, about 1,800 to 3,600 ticks at 0.088 blocks per tick, and the next one is due 2,400 to 6,000 ticks after the start of the last.
- On these journeys the member may eat and drink only when it is critical, and rest only with critical stamina (`HerdNeeds.mayLeaveFor`, `needsAllowRest`), because it counts as a travelling follower.
- The test of the next paddock waits until the journey is over and looks at the spots only then.
- Way out: `wayOf` gives a cut-off member `GrazeFollow` on a roaming journey, also when it is late, and `HerdNeeds` does not count it as travelling. An urgent trip stays as it is. A journey that begins in the pen does not touch this, because the middle stays in the pen until its end. Test: in the next-paddock test, look at the members also during the journey.

## The questions

**The 1,200 ticks: is the leftover count harmful?** Yes, but rarely. The leader gives up without one try, the area moves out, and the herd has lost its pen: nothing brings the area back. Losing the lead is the rare way to it. The more likely way is the night: the leader makes its first try outside, lies down there when its sleep window begins, and in the morning the 1,200 ticks are over. A fight does the same. One line cures all of them: note the tick of the last try too, and begin to count anew when it is more than about 400 ticks ago (a walk home lasts up to 249 ticks, and no try falls into it).
NOTE: the count also runs while the ground is not measured. With many herds in rough land the line can be longer than 1,200 ticks; then the leader gives up before it was measured.

**Does a cut-off member eat, drink and sleep?** While the leader grazes, yes, all three as any grazing follower: `mayLeaveFor` and `mayRest` have no condition of place, and `sleepsNow` asks only for the state of the herd. For water outside it jumps out; after that it is in open ground and goes to its herd, or stays outside when its herd is behind another fence that it may not jump. During a journey of the leader only when critical, see R12. When the leader is not loaded, a loaded member leads, the area forms on it, and life in the pen is normal.

**Does it come back when a gate opens?** Yes, when its path search finds the gate. The open gate makes the ground stale, the next measure (at most about 200 ticks and the time of the measure) no longer reads the old closed ground, and the member goes to the middle of the herd area as any straggler.
NOTE: a search looks at 200 places (`path_node_cap`), and a part of a way is enough. With the gate on the far side of a pen of 19 by 19 cells it can end at the fence nearest to the herd, and there the member stands and pushes. This limit is older than the task.

NOTE for the lead: closed ground needs no fence. A hollow or a small plateau in the wild with no way out on foot counts as well, so a raptor or a Gallimimus that is measured in there stays until it is thirsty or hungry, or for 72,000 ticks. `metFence` could tell a pen from such ground.

NOTE, cost: `isCutOff` asks for the record of each grazing follower in every tick. The report's table says once per 20 ticks.

# Re-review 7 (R12 and the last try)

Judged: `t22/runS` against `t22/runR`, by code; one small timing of the look-ups. t22S to S3 had not run. t22R has: 21 of 23 green, two red (R15).

## Closed

- **R12**: a cut-off member grazes, eats, drinks and rests also during a roaming journey, nobody waits for it at the end, and it is late no more.
- **The last try**: after a pause of more than 400 ticks the 1,200 ticks count anew.

## Open

### R13. MUST FIX: a member that is no longer cut off gets no slot before the next journey, and it stands until this one is over

`S/TravelOrder.takeInMembers`, 297 to 306. The order asks `isPresent` only when `isBehindRoster()`: at the start of a journey and when a member joins, leaves, loads or unloads. A gate that opens changes none of that. From the next measure on `isCutOff` is false, `wayOf` gives `TravelFollow`, and there a member with no slot only stops (`Double.isNaN(slot)`). So it stands, with the needs of a traveller (critical only), for up to the 3,600 ticks of the journey. After the end it has nowhere to go (`hasArrived` with NaN), grazes, and comes as a straggler.
- The other way round, a member whose ground is measured only after the start keeps its slot and its place in a band until the end.
- Way out: compare the order also when the answer for a member has changed.

### R14. MUST FIX: a leader that drinks outside during a roaming journey still loses its pen

`S/HerdLeading.beginGrazing` and `DinoGroup.endJourney`. `goesHome` works only while the herd grazes. A leader with critical thirst or hunger leaves its leg (`isBusyWithNeed`) and jumps out. Then it asks its next leg from outside, with the limit 0 (open ground that met the fence), so no leg leads back into the pen. The journey ends out there, and its end always moves the area to the leader. From then on the pen is not the pen of the herd, and its members live on in it with no leader. A large pen with its water outside is the usual place for this: the leader sees water only from 20 blocks.
- Way out: at the end of a roaming journey the area stays when `homeOf(leader)` is not null. Then `goesHome` brings it back, or gives up as it does now. A leader in a neighbour paddock is not touched, because its ground is closed.

### R15. MUST FIX (test): `setAreaScale(0.2)` makes the herd jump out, not the code

t22R: `theHerdKeepsItsSpots...` "an animal is at (67.0, 2.7, 87.6)" and `theHerdAreaMovesToALeaderThatDoesNotGetHome` "(67.5, 2.5, 84.5)": a member is over the fence. My reading, not proven by a log line: when the area moves, the leader has a graze move of 3 to 8 blocks under way. Then the test makes the area smaller than 2 blocks. The leader ends its walk more than 2 blocks outside it and coasts, `JourneyPolicy.dragStarts` is true, and a drag is an urgent trip, so all jump after it. It fits that the other two tests with the same helper are green: there the fence is 3 blocks high, or the leader is on a lead. `awaitLifeInThePen` is the same in runS, so t22S can turn red in the same way. Hold the leader in place before the area is made small, and look for a drag in the log.

## The questions

**Cut off by mistake?**
- The area just moved, or the journey begins in the pen: no. The middle or the leader is in the ground.
- An old measure: when a gate opens, up to about 200 ticks and the time of the measure; then R13. When the leader walks out through an open gate, the ground is stale and the members follow, as they should.
- NOTE, body sizes: the middle is a place where the leader stood. When it lies in a corner or a narrow part where a larger member has no cell (more than one cell away, or diagonal), that member counts as cut off in its own pen and does not come on the next journeys, until one ends elsewhere. Ask also whether the ground of the leader holds the member; then it is not cut off.

**Flips within seconds?** No jitter for the herd: the order is not compared, so no band is laid again. One case flips: the leader roams outside while the middle is in the pen, and a block at the pen changes. Then the member stands as in R13 until the next measure. When R13 is repaired, the answer needs a hold of about 20 ticks, or each change lays the bands again.

**Leader and capacity.** `HerdRoster` asks who is loaded, not who is cut off. So a cut-off member counts for the capacity and can become leader; then the area forms on it. That is right.

**All cut off but the leader.** Nothing waits and nothing divides by the number of followers. The leader roams alone. The members become a herd of their own after 72,000 ticks, but only when they are more than 32 blocks away.

**Cost for 100 animals.** About 5 to 6 asks per animal and tick on a journey. Timed for the look-ups alone, in a warm loop: 0.04 ms per tick when the ground is the first record, 0.3 ms when it is the fourth or in none. In game more, because the tables are cold. NOTE: keep the answer per animal for 20 ticks; that also gives the hold above.

## What else I would want now

- NOTE: the path search has one place for limits, and two askers write to it (`TravelFollow` or `GrazeFollow`, and the stuck ladder). A new plan of a path whose limit was overwritten by the other runs with no limit, because the limit counts only for a goal one block round its own. By reading; I found no run that shows it. Keep the limit with the path that it was made for.
- NOTE: a leader in a neighbour paddock outside the area begins an urgent trip with each walk to food or water in there, because the area no longer follows it. So the whole herd jumps over to it. That is an urgent trip by the plan; the lead should know.
- One full run of the tests of this task and of `HerdTravelGameTests` on the last tree.

# Re-review 8 (pen3.patch, final; tree t22/runT)

Judged: only the new points, by code. t22T to T5 had not run. pen4 was not there; what I say about it follows from its description.

## Closed

- **R13**: a new answer of `isCutOff` makes the order compare its members at the next layout, and the hold of 20 ticks keeps a short change from laying the bands again. With an open gate the member gets the last slot. On an urgent trip the answer is no at once, without the hold.
- **R15**: proven by t22D: both reds say "journey URGENT ... (dragged)".
- **Body sizes**: a member that the ground of the leader holds is not cut off.
- **The path limit**: the limits of the path in use stay when another goal gets the place, and a limit counts only for its own goal. `clearJourneyLimits` drops both. I found no walk that gets a wrong limit.

## Open

### R16. MUST FIX: R14 holds only for a middle that is near

`S/LeaderJourney.goesHome`. The area stays in the pen now, but the leader asks a whole way to its middle, and with none the area moves to it at the first try. One search reaches at most 35 blocks (`FOLLOW_RANGE`) and looks at 200 places. The middle is the place where the journey began. In a pen more than about 40 blocks wide the leader has often walked farther than 35 blocks when it jumps out, and that is the case R14 is for: a large pen with its water outside. Then the pen is lost as before. All tests have the leader 13 blocks from the middle.
- Way out: a way that ends in the pen is enough (`pen.holds` for its last place), or ask for the nearest cell of the pen. Once it is inside, the usual rules move the area to it in there.
- Test: a pen 60 wide, the leader outside at the far side from the middle.

### R17. MUST FIX, with pen4: a leader outside on its own can still start a drag

`S/HerdLeading.graze`: `dragStarts` comes first and does not ask whether the leader is on a lead or out of its pen. It is true for a leader more than 2 blocks outside the herd area that moves 0.03 blocks in a tick with no walk target. That is each end of a walk out there, because the body coasts (the comment at `DRAG_EDGE_MARGIN` says so, and t22D has shown it). A drag is an urgent trip, so the whole herd jumps out. Now it can happen when the walk home ends on the way: it lasts at most 249 ticks, about 22 blocks. With pen4 it happens after each drink outside the area, so pen4 alone does not reach its goal.
- Way out: no drag starts when `isOutOfPen(leader)`. That is false on a lead, so a real drag stays.

**pen4:** right in its aim. Take `isOutOfPen` and not `isAwayFromHome` for the condition: only the first one is true for a leader in a neighbour paddock, and that leader has the same problem.

# Last look (pen4.patch, tree t22/runU)

By code. t22T: the first 20 tests are green. t22U had not run.

**No MUST FIX. R16 and R17 are closed**, and pen4 does what it says: a leader out of its pen on its own starts no drag and no urgent trip; on a lead a drag stays; a need that takes the leader out of the area while it is still in the pen is an urgent trip as before.

**Can "8 blocks nearer" make the leader walk to and fro?** No.
- Each way that counts ends at least 8 blocks nearer to the middle than the place where the leader stands, or in the pen. So the finished walks only come nearer, and there are few of them.
- In a dead end, or at a fence that it cannot jump, the next search ends where the leader stands. That is not 8 blocks nearer, so it gives up at that try and does not wait for the 1,200 ticks.
- A walk that times out on a detour can stop farther from the middle. The end of its way is still in reach from there, so the next search finds this end or a nearer one, not the way back.
- Worse than before? No. Before, the area moved at the first try to where the leader stood. Now it moves up to 1,200 ticks later, to a place nearer to the pen. The leader neither grazes nor roams in that time; the herd in the pen lives on as before.

NOTE: a part of a way can end in another paddock that lies between. Once that ground is measured, the leader counts as one in a neighbour paddock and stays there. Before R16 the pen was lost in this case too, so it is no step back. For the lead, if paddocks in a row matter.

NOTE: a pack leader that jumped out after prey near the pen no longer takes the pack along when the prey runs out of the area. That follows from "whatever it walks to".
