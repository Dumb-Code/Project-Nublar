# Task 11 report: turning (circle, room, gate, step-turn)

State: built, not committed. **No GameTest has run, and nobody has seen the step-turn on a screen.** Checked with plain `javac` 25 and JUnit in the scratch folder only (see "Checked").

**In game (what it is built to do):** a running Tyrannosaurus swings wide. In a pen an animal stops, steps through its turn and walks on. In a lane too narrow to turn in, a Triceratops backs out, turns outside and goes on. No animal turns on the spot with still legs.

## What changed

| File | Change |
| --- | --- |
| `S/TurnCircle.java` (new) | The largest turn at a ground speed; the radius of a turn |
| `S/TurnRoom.java` (new) | Whether both trunk boxes are free through the turn, in steps of 15 degrees at most |
| `S/TurnGate.java` (new) | `WALK`, `WALK_SLOWER`, `STEP_TURN`, `REVERSE`; the reverse with no wait while the turn has no room |
| `E/TurnIntent.java` (new) | `NONE`, `LEFT`, `RIGHT` over the two synced flags that were there |
| `E/Dinosaur.java` | The circle in `setYRot`; `turnRadiusBlocks()`, `walkBlocksPerTick()`, `runBlocksPerTick()`, `getTurnIntent()`, `skipReverseWait()`, `blockFilter()`; the intent at the end of the server tick; the hooks of Task 9; the turn pose controller |
| `S/HerdMoveControl.java` | The tick order of the plan; `box()` is gone; `ownFit()`, `turnVerdict()`, `walkOnPath(...)`; the hooks of Tasks 9, 10 and 12 |
| `S/TightGround.java` | The animal's own movement box; measured for a lone animal too; a limit on the threshold (see "To know", 1) |
| `S/GroundSpeed.java` | The class and `groundSpeed` public, as planned. Also `MIN_WALK_BLOCKS_PER_TICK` public and a new `isWalk(dx, dz)`: `Dinosaur`, `PathFollow` read them |
| `P/PathFollow.java` | `BendBrake` in place of `TurnBrake`; `rollsIntoDanger` looks ahead by the real roll; the animal's block filter |
| `E/animation/DinoAnimator.java` | The walk clip in a step-turn; the turn pose over it (`TurnPoseController`); `runUnderBlend` and `isEasingIn` of Task 12 |
| `G/TurnGameTests.java` (new), `GameTestInit`, `ModGameTestProvider` | 8 tests of this task; the lines of Tasks 9 (14), 10 (12) and 12 (7) with their keys; `memberneverenterslowgap` is out |

`FenceAwareNavigation` needed no edit: it has no link to `TurnBrake` any more.

## Where I left the words of the task (please check)

1. **Danger ahead and no room.** The text says "with no room ... else it walks slower through the turn". Before an edge or a hazard I turn the animal where it stands instead. Walking on, it would go over the edge, and `aHunterStaysOnTheEdgeWhileItsPreyRunsAlongIt` must stay green.
2. **`PathFollow.turnSpeed` has a new name, `aimIntoBend`.** Its work stays in `PathFollow`, but it returns no speed any more: it hands the bend limit and the danger to the move control.
3. **The danger test starts at 15 degrees left, not at the animal's turn rate (10).** The gate does not act below 15.
4. **A turn that began in tight ground stays a turn on the spot to its end.** Without this an animal at the mouth of a lane walks back in while it turns.
5. The bend limit and the slow-down of the turn are not multiplied. The lower one counts.

## To know (a reviewer or the lead may ask)

1. **An adult Brachiosaurus always read "tight ground", also on an open field.** It asked for 5.87 blocks of side room, and side room is measured to 5.5 only. With the new gate it would stop at each bend. The threshold is now 5.0 at most. Players see this: in the open a Brachiosaurus herd now keeps its full distance.
2. The turning circle grows with the size of the animal: half the size, half the radius.
3. A swimmer has no circle. An animal that sits, lies, swims, rides or is dead gets no turn intent.
4. While the main controller plays an action (a bite, a roar), the turn pose is off and the action's own pose counts.
5. **The quarter-circle test holds its point 18 degrees beside the heading.** The easing of a turn slows its last degrees, so a point nearer to straight ahead gives a wider circle. Worked out by hand for the test: Tyrannosaurus about 4.6 blocks, Velociraptor about 2.5.

## Hooks of the other tasks, checked against the task text

- Task 9: `blockFilter()`, `forget()` on a growth step, `setJumping`, `hasLineOfSight`, the filter at the three places of `PathFollow`, `JUMPING` back to `WAIT` for a needless hop.
- Task 10: no `box()`, `ownFit()`, `TightGround` with `BodyFit.of`, `guardStep` for an animal with no herd.
- Task 12: steps 5 and 6 (`moveAtStepSpeed`), `afterGuard`, `followBody`, `BendBrake`, `runUnderBlend`, `isEasingIn`. Its least rate during a blend stays, by the controller's ruling.

## GameTests

All in `TurnGameTests`, each with an environment of its own because it watches chunk loads. The lines are in both lists.

| Test | Ticks |
| --- | --- |
| `anAdultTriceratopsTurnsRoundInADeadEndFiveWideAndBacksOutOfOneThreeWide` | 900 |
| `aHalfSizeOneTurnsInTheOneThreeWide` | 700 |
| `aSinglePostInsideTheTurnMakesTheAdultBackOut` | 700 |
| `aBrachiosaurusThatTurnsRoundInAPenStepsThroughTheTurn` | 400 |
| `noSpeciesTurnsWithStillLegs` | 2000 |
| `anAnimalHeldAtAWallStillTurnsToItsNextPoint` | 400 |
| `atFullRunOnAQuarterCircleATyrannosaurusHasARadiusOfFourToSixBlocksAndARaptorOfOneAndAHalfToThree` | 400 |
| `atWalkingPaceBothTurnAtTheirTopRates` | 400 |

A server test reads the turn intent, not the legs: that the clip moves them is for the client scenes of Task 30.

## Unit tests

New classes, for `common/src/test/required-tests.txt`: `TurnCircleTest`, `TurnRoomTest`, `TurnGateTest`, `TurnIntentTest`, `TurnPoseControllerTest`. `DinosaurFieldsTest` has rows for the two synced flags and for `turnStepTick` and `blockFilter`. I removed no unit test; `TurnBrakeTest` went with Task 12.

I broke the code in 14 ways to see whether the tests fail. 12 failed at once. One change was no fault (a radius of 0 gives the top rate also without its own test). One was a gap in `aHalfSizeAnimalTurnsInHalfTheWidth`, which I closed with a lane 2 wide; it fails now too. These runs cover the pure classes and the pose controller, not `Dinosaur`, `HerdMoveControl` or `PathFollow`: only GameTests reach those.

## How the cost grows

Counted from the loops, not measured. All of it is linear in the number of animals; nothing depends on the herd.

- **Circle and intent:** a few numbers per animal and tick, no block, no new object.
- **`TurnRoom`:** only in tight ground or before a danger, with more than 15 degrees left. About 1,000 block reads for the half turn of a Triceratops, 2,000 for a Brachiosaurus. The answer holds for 20 ticks, 0.25 blocks or 15 degrees. For 12, 20, 50 and 100 Triceratops that all turn round in tight ground: about 600, 1,000, 2,500 and 5,000 reads per tick on average. At worst all ask in the same tick: 12,000, 20,000, 50,000 and 100,000. The task sets no cap per tick; if the profiler shows it, a cap is the next step.
- **Tight ground:** new for a lone animal: at most two side measures (7 to 8 stand probes each in the open) per 2 blocks walked, so about every 18 ticks at 2.2 blocks per second.
- **Look ahead in a turn on a path:** 1 to 4 places in place of one, for an animal with more than 15 degrees left.
- **Client:** one more controller per dinosaur; one clip copy at each start of a turn pose, none per frame.

## Guesses (start values for the playtest)

15 degrees (turn first), 120 degrees (back out) and 0.1 are from the plan. Mine: the turn intent from 0.5 degrees per tick; 0.05 blocks of tolerance in `TurnRoom`; the legs at 0.75 of the walk in a step-turn; "stands" below 0.002 blocks per tick; the hold of the room answer; the look ahead in steps of 1 block; the time limits of the GameTests.

## Checked

- The whole common tree and all its unit tests compile with `javac` 25; `ModGameTestProvider` compiles against the NeoForge-patched jar.
- All 4,158 unit tests of `common` pass, `ArchitectureTest` with an unchanged copy of the store (02:08 UTC, on the live tree). After that I added only the 7 lines of Task 12 to the two lists, and compiled again.
- A script compared the lists: each of the 41 new GameTests of this group has one function and one entry.
- My new files are clean under google-java-format 2.0.0 (AOSP), called as the committed files pass it.
- Scratch scripts for this lie in my scratch folder only. Nothing was written into the worktree but the files above.
- Not run: every GameTest, Checkstyle, the Fabric build, any client.

## Open

- The GameTest lines of the fix round of Task 9: not in its report yet at 02:10 UTC. A change of its sight rule may also touch the `hasLineOfSight` hook in `Dinosaur`.
- `ModGameTestProvider` and `GameTestInit` are ready for `:neoforge:runData`. It must also remove the two generated files of `memberneverenterslowgap`.

# Fix round 1

I checked each finding in the code first. Both MUST FIX were right. **Still no GameTest and no client has run**, so nobody has seen the body turn on a screen.

1. **The drawn body turns now.** `E/DinoBodyRotationControl.java`: from the first tick in which the yaw turns by 0.5 degrees or more, a standing body follows the yaw until it has caught up, on the server and on the client. It goes on after the last yaw change on purpose: the body is 20 to 30 degrees behind in a turn at the top rate, and would stop there else.
   - A look still turns the body alone. The rounded yaw that a client gets (0.47 degrees per tick) starts nothing.
   - A turn on the spot begins from the body yaw (`Dinosaur.turnFromBody()`), as the review asked. A client sees the yaw come back over some ticks; the body waits for it and does not swing.
   - For Task 24: the one place to keep a lying body still is `clientTick()`, where `followsYaw` is set.
2. **No shuffle.** `TurnGate`: when a reverse was refused, or ended before three quarters of both its limits, the gate gives `withNoReverse` until the turn ends or the animal is 0.25 blocks away. `ReverseMove` does not say why it ended, so the gate judges by time and way. A block that stops a reverse in its last quarter costs one more try. I did not repeat the simulation of the review; the new GameTest holds the limit of two reverses.
3. **Notes.** The Brachiosaurus limit has a GameTest. `DinoAnimator` reads `walkBlocksPerTick()`; that is the value with effects, before it was the base value. `isBackingOut` ends with its turn, also when the animal has no point any more. The `BendBrake` line about a wading animal lies in `S/BendBrake.java`, a file of Task 12, which does it. `ReverseMove` 103 still computes the walk itself (since F2.1, not my file).

**New GameTests**, in both lists: `aTriceratopsWithAWallRightBehindItTurnsWithNoShuffle` (200 ticks), `aTurnOnTheSpotBeginsFromTheWayThatTheBodyFaces` (200), `anAdultBrachiosaurusReadsTightGroundInAPenAndNotInTheOpen` (100). The other tests of `TurnGameTests` read the body yaw now: how far the legs stepped counts the body only, and at the end of a turn the body may be 45 degrees behind the yaw at most.

**Unit tests:** new class `DinoBodyRotationControlTest` (4), for `required-tests.txt`; one more in `TurnGateTest`. All 4,167 tests of `common` pass (02:29 UTC, live tree), the ArchUnit store is unchanged, `ModGameTestProvider` compiles. Five faults that I put into the new code were each caught. No unit test reaches the wiring in `clientTick()`, `turnFromBody()` or `TurnGate.pass`: only the GameTests do.

**To watch:** the Fabric client scene `theYoungTurnsFasterThanTheAdult` times a half turn by the body yaw, so its numbers can change.

**Guesses:** three quarters of the limits; 10 ticks until the body has caught up.

**Files of this round:** `DinoBodyRotationControl`, `Dinosaur`, `TurnGate`, `HerdMoveControl` (one call), `DinoAnimator`, `TurnGameTests`, `DinoBodyRotationControlTest`, `TurnGateTest`, and my lines in the two GameTest lists. Not touched: `PathFollow`, `BendBrake`, `FenceAwareNavigation`.

# Fix round 2

The GameTests of run g2 that pointed to turning. **No GameTest has run after these changes.** The turning circle, the gate, the room test and the reverse are not changed: I found no fault in them behind these failures.

## 1. A walk below its floor: my fault, fixed

`HerdMoveControl.walkOnPath` took the limit of `BendBrake` as it came. With nothing to brake for, that is the raw pace of the path (0.6 or 0.45), and it undercut the pace that `setWantedPosition` had lifted to the floor (0.8455). The limit gets the same floor now (`GroundSpeed.pathModifier`).

- It explains `aPathWalkOfASlowAnimalGetsItsFloor` (exactly 0.6 in the log) and `aBrachiosaurusOnALongWalkIsNeverCalledStuck` (0.45 blocks in 40 ticks in the log; 0.45 raw gives about 0.5).
- I expect it to explain `aSlowFollowerOnAFallbackPathMovesAtItsFloor` and `aSlowWaitingLeaderMovesAtItsFloor` too, but have not worked these two out.

## 2. The Brachiosaurus that stands at a bend: vanilla's time limit, not the turning

Vanilla counts the ticks of a whole path on one clock and measures the limit of each place to the middle of the node's own block. A wide body walks to a place 1 block beside that, so the limit can be very short.

- My simulation of the hopper scene: at tick 138, x 14.3666, the clock stands at 128 and the limit is 46.6. The path ends, the animal rolls out and rests at x 15.0576, the same as in the log of both loaders. The review of Task 12 (R2) found the same on its own.
- With no slow start the same scene ends the path too, at tick 123. So the fault is older; the slow start makes it strike more often.
- The alcove and the wall end fit. I worked out only the size of it: after 124 and 57 ticks of walk a path ends at each node nearer than 0.36 and 0.24 blocks. I did not simulate these two scenes themselves.
- Task 12 owns the fix (`PathFollow.easeStuckDetection`: the clock starts again at each place).

**For Task 12, a small rest of the same cause:** with the clock restarted at each place, a turn on the spot at a node 0.13 blocks away still has only 46 ticks, and a reverse takes 60. `HerdMoveControl.turnsOnPurpose()` (new, public) says when the animal turns on the spot or backs out; the clock should start again in those ticks too. I have not seen this fail in a test. If Task 12 does not use the method, it can go.

**Files:** `HerdMoveControl` only.

**Later in this round (Task 12 was ready):** `BendBrake.modifier` returns "no limit" (infinite) now when nothing asks for a brake, and never less than the slowest walk. So the floor in `walkOnPath` had no more work, and I took it out again: point 1 is fixed in `BendBrake`. `PathFollow.easeStuckDetection` starts the clock again at each place and in the ticks of `turnsOnPurpose()`, so that method stays, public and with this name.

**First sign from the game:** the builder of Task 10 ran the hopper scene on a snapshot of 03:02 UTC with the new time limit, with debug prints (`/tmp/claude-0/s/710832795560/scratchpad/t10-hoppers.txt`, read by me). The path is not dropped at the corner any more; at tick 270 the Brachiosaurus is at (15.47, 19.09), 1.4 blocks before its goal. The log ends there, so it does not show the end of the test. The cobblestone walls, the wall end and the alcove are still open.

## 3. The Brachiosaurus at the feeder in the alcove

The coordinator's reading is right. I checked it in the code and in the trace (`/tmp/claude-0/s/710832795560/scratchpad/t11-alcove.txt`).

- The animal starts with its back to the feeder in a passage 3 wide. It has no room to turn, so it backs toward the feeder: 2.6 blocks in 180 ticks, in three reverses.
- `ChaseWalk` is the library's `MoveToWalkTarget`: a walk runs 150 to 249 ticks. At its end the walk target goes, and `WalkToNearestFeeder.stop` forgets the feeder when it is out of reach. That is the failure of the test.
- **Changed, the fixture only:** `Meal` can start an animal with its face to a side, and this test starts it facing the feeder. Every check stays, and the Javadoc says why. All other tests of `Meal` start as before. The changed test has not run yet.

**In play: an animal that faces out of a dead end and wants food at its closed end.**
- It backs in tail first, 2 to 3.5 blocks per walk. If it comes into reach that way, it does stand with its back to the food. Eating asks for the distance and a free way, not for the direction, so it eats. Its look at the feeder turns its head and body toward it.
- If the walk ends too early, it forgets the feeder until the next scan and walks again. In the trace it turned in the passage then, walked in head first, ate and backed away. The walk backward at t330 comes only after a meal.
- I found no way in which it stays there and does not eat. No fix is needed for the meal.

**Found on the way, not changed (needs a ruling): a long lane.** The same trace shows a Brachiosaurus turning round inside the passage 3 wide (t200 to t230). The end of a walk ends the turn (`TurnGate.endTurn`, since fix round 1), so the next walk has the wait of 100 ticks between two reverses again, and in that wait the animal turns through the walls. An animal that backs OUT of a lane longer than about 2 to 3.5 blocks does the same after its first walk. That is what D1115 wants to avoid. `anAdultTriceratopsTurnsRound...` does not show it, because the test asks for a new path at once. Smallest fix, in `TurnGate`: with no point to walk to, the turn ends only after 100 ticks (guess: the wait itself), not at once; a turn that is finished still ends at once. A pause between two walks is up to 40 ticks plus the scan.

## 4. The way out of a long lane (ruled by the coordinator: build it)

The end of a walk no longer ends the way out of a lane (`TurnGate.lookBack`). An animal that backed and found no room starts its next reverse with no wait, until one of these: the turn has room, 100 ticks have passed since its last reverse ended (`BACKING_OUT_TICKS`, a guess), or it is 2 blocks away from there (the distance after which tight ground is measured anew).

- **One step more than asked:** a short stroll ahead does not end it either. In the trace of the alcove the animal got a point ahead of it between its two walks, and that ended the turn too. With the pause alone it would still have turned between the walls.
- **Shuffle:** a blocked or refused reverse still gives `withNoReverse`. That now also holds through a pause, for 100 ticks or 0.25 blocks at most; a finished turn ends it at once, as before.
- **An animal that rests, sleeps, eats or is led:** a reverse starts only for an animal with a point behind it. With no point the gate only keeps the memory, and `ReverseMove.mayStep` refuses one that sits, rests, eats or drinks. A led animal gets its point from the lead, so it can back toward its holder in a lane; that is a walk like each other.
- **Limit:** a server owner who sets `movement.reverse.cooldown_ticks` above 100 gets the old turn in the lane again when an animal pauses for more than 100 ticks.
- **Effect in play:** an animal that wants food behind it in a dead end now backs all the way to it.

New GameTest `aTriceratopsThatPausesInALaneThreeWideBacksOutBeforeItTurns` (1500 ticks): walks of 200 ticks with pauses of 40, and in each pause a point ahead for 10 ticks. In every tick both trunk boxes, turned with the drawn body, must be out of the walls (0.15 blocks of touch at the corner of the lane), and no reverse may begin in a pause. New unit test `TurnGateTest#theWayOutOfALaneGoesOnAfterThePauseBetweenTwoWalks`. **The GameTest has not run.**

**Files:** `TurnGate`, `HerdMoveControl` (one call), `TurnGameTests`, `TurnGateTest`, one line in each GameTest list.

# Fix round 3

**Open:** no GameTest of this round has run. The new one and the two that changed or lean on the change are named at the end.

## 1. The test of the pause (finding 8)

`walkWithPausesTo` walks 170 ticks now, not 200. The pause stays 40. A reverse has 60 ticks and its end one more:

| | Walk of 200 | Walk of 170 |
| --- | --- | --- |
| Starts of the reverses in the first walk | 1, 62, 123, 184 | 1, 62, 123 |
| The last one ends at | 244, after the pause (240) | 183 |
| Ticks of the pause in which the animal stands | 0 | 27 (183 to 210) |
| The point ahead (15 to 25 ticks into the pause) | inside the reverse | 185 to 195, while it stands |
| The next walk begins | | 210; the wait would end at 283 |

By the simulation of the reviewer the code of round 1 then turns at 3.2 blocks, between the walls, and this code at 8.4 blocks, outside. I did not simulate it again.

## 2. The turn after a meal (finding 9)

- `HerdMoveControl.request` tells the gate of each reverse that starts (`TurnGate.noteReverse`). `TurnGate.startReverse` marks its own. Only an own reverse holds the next one of the gate back; after the step back from food or water the gate skips the wait.
- The wait itself stays: a second departure in the 100 ticks is refused, as before. `ReverseMove` and `Dinosaur` did not change.
- The rule is "not started by the gate". Today only departures are that. `Trigger.BLOCKED_FLIGHT` has no caller yet; when it gets one, it falls under the same rule.
- My first version read the game time in `request` and broke 6 tests of `MoveOperationTest` for some minutes (Task 10 saw it). It is gone; that test is unchanged and green.

## 3. Both trunk boxes in a wall mean "no room"

`TurnRoom.hasRoom` returns false then. One blocked box still does not count, so an animal along one wall turns as before. New unit test `TurnRoomTest#withBothBoxesInAWallThereIsNoRoom` (Brachiosaurus, lane 3 wide, yaw 0, 9 and -9); it fails with the old rule at yaw 9.

**An animal that stands partly in a wall after growth or a push** (read in the code, no test and no run of it):

- 120 degrees or less to turn: it never backs. It walks slowly through the turn; before an edge it turns where it stands.
- More than 120 degrees, the way back free: it backs. The step is tested with the movement box, not with the trunk, so a trunk in a wall does not hold it. It backs until the turn has room, or to the end of the lane.
- More than 120 degrees, the way back not free, also with the movement box itself in a wall: the reverse is refused or cut short. Then none starts for 100 ticks or 0.25 blocks, and it turns slowly where it is. After 60 degrees of that turn it is under the limit of 120 and cannot back again.
- So it backs for long only in a long lane, which is what D1115 asks for.

## 4. New GameTest

`aTriceratopsThatAteAtTheEndOfALaneThreeWideBacksOutBeforeItTurns` (1800 ticks, own environment, morning). A Triceratops with its own brain walks 4 blocks to a feeder at the closed end of a lane 3 wide, eats, and gets a place outside to go to. It checks: the step back from the food runs when the meal ends (else the test would show nothing), its trunk is in no wall in any tick in which its body is more than 20 degrees off the lane, it backs at least twice, and it comes out. By reading, the code of round 2 fails it: the tight-turn reverse is refused and the body turns between the walls.

## Checked

- `common` main and tests compile, `ModGameTestProvider` compiles against NeoForge, google-java-format changes nothing in the `Turn*` files (the other three files have an older style; I kept it).
- All unit tests: 4,183 of 4,183 pass, the archunit store is unchanged.
- Not run: any GameTest, Checkstyle, the Fabric build, a client.

**To run:** the new test, `aTriceratopsThatPausesInALaneThreeWideBacksOutBeforeItTurns`, and because of point 2 and 3 `anAdultBrachiosaurusReachesAFeederInAOneWideAlcove`, all of `ReverseGameTests` and all of `TurnGameTests`.

**Files:** `TurnGate`, `TurnRoom`, `HerdMoveControl` (`request` only), `TurnGameTests`, `TurnRoomTest`, one line in `GameTestInit`, two in `ModGameTestProvider` (the test and its clock key).

# Turning 3 (ruling of the lead, 2026-12-24): no pivot. The design

**Open:** nothing is built yet. This is the design, for `S/t11turn/turn3.patch` on `S/g7a`.

**One rule.** At its walk and slower an animal turns at most `maxTurnDegrees × min(1, 2.6 / body length)` per tick, where the body length is nose reach + tail reach of the species file at the size of the animal. So the tip of each tail moves equally fast. From the walk to the run the rate goes in a straight line to that of the run circle, which stays. The 2.6 blocks are a start value: they give the Brachiosaurus the 4 seconds of the lead.

| Adult, average genes | Degrees per tick (today 10) | Half turn | Radius at the walk | Half circle walked | Width of it |
| --- | --- | --- | --- | --- | --- |
| Brachiosaurus | 2.4 | 4.0 s | 1.6 | 5.1 blocks | 3.1 |
| Tyrannosaurus | 2.4 | 3.9 s | 2.6 | 8.6 | 5.2 |
| Triceratops | 3.5 | 2.7 s | 1.1 | 3.8 | 2.3 |
| Dilophosaurus | 3.5 | 2.8 s | 1.9 | 6.3 | 3.7 |
| Gallimimus | 5.1 | 1.9 s | 1.6 | 5.5 | 3.2 |
| Velociraptor | 5.6 | 1.8 s | 1.1 | 3.9 | 2.3 |

By arithmetic with the ramps of `TurnEasing`, not by a run. A hatchling is shorter than 2.6 blocks and keeps its top rate.

## Built: the first tree (17:58 UTC)

**Open:** no GameTest has run on it. `S/t11turn/tree` is `S/g7b` plus `turn3.patch`; `S/t11turn/red` is `S/g7b` with the new scenes only. `S/t11turn/names.txt` has the names in groups, `S/t11turn/hunts.txt` the hunts for both sides.

- **`TurnCircle`** is a record of one animal now: the rate on the spot, at the walk and at the run, with straight lines between. Two start values for the playtest, each with one reader: `TOP_RATE_BODY_BLOCKS` 2.6 (all slow turns) and `CURVE_SHARE` 1 (the curve at the walk alone; 0.5 makes it twice as wide and changes nothing on the spot).
- **`TurnGate`**: in open ground the animal keeps its walk through the curve. A runner comes down to its walk with 90 degrees or more left. A hunter does not (new against the design): its circle at the run turns it no slower than its walk. The brake to a tenth stays for a swimmer and for an animal with no room that does not back.
- **No circling** (`BendBrake.speedForTurn`): the speed at which the curve still leads to the place; under the slowest walk the animal turns on the spot. New against the design: a place of a path and a place in the herd count from some way off, and half of that is allowed for the curve. With 0.9 of it a running Tyrannosaurus and a Gallimimus circled in the simulation.
- **From the look:** each walk on land begins from the way the body faces (`turnFromBody`). Before, the body swung back to the old yaw at up to 15 degrees per tick when an animal walked off after a look.
- **Edges:** with more than 90 degrees left a wall ahead stops the curve, also at the walk (`PathFollow.rollsIntoDanger`).
- **Clocks that a slow turn would run out:** vanilla's two for a path (`easeStuckDetection`), the progress window of a follower (`ProgressMonitor.holdForTurn`), the unstack and the side step (`CrowdRelief`). Each waits 85 ticks for a turn at most, so an animal that turned for ever would still be found.
- **`TurnWalkTest`** walks six species tick by tick to places from 0.5 to 12 blocks away, at each 10 degrees, from a stand, a walk and a run, with the ramps, the braking and the friction. Without the limit all six circle.

**A curve twice as wide** (`CURVE_SHARE` 0.5), for a half turn in open ground at the walk, by arithmetic:

| Adult | Now | Twice as wide |
| --- | --- | --- |
| Brachiosaurus | 4.0 s, 5.1 blocks, 3.1 wide | 7.8 s, 10.1 blocks, 6.3 wide |
| Tyrannosaurus | 3.9 s, 8.6, 5.2 | 7.7 s, 16.8, 10.5 |
| Triceratops | 2.7 s, 3.8, 2.3 | 5.2 s, 7.3, 4.5 |
| Dilophosaurus | 2.8 s, 6.3, 3.7 | 5.3 s, 12.2, 7.5 |
| Gallimimus | 1.9 s, 5.5, 3.2 | 3.8 s, 10.5, 6.4 |
| Velociraptor | 1.8 s, 3.9, 2.3 | 3.4 s, 7.4, 4.5 |

**Waits that are too short by arithmetic, not changed:** `noSpeciesTurnsWithStillLegs` waits 60 ticks for a half turn, and the Brachiosaurus and the Tyrannosaurus need about 80 and the lag of the body. `aTriceratopsWithAWallRightBehindItTurnsWithNoShuffle` waits 60 ticks for up to two tries to back and a half turn of 54.

**A question:** a look at a newcomer lasts 40 ticks (`NewcomerLook.LOOK_TICKS`). A Brachiosaurus or a Tyrannosaurus now turns only about 85 degrees in it, so it does not come round to a newcomer behind it. 80 ticks would do; I did not change it.

**Checked:** `common` main and tests compile. All unit tests: 4,352 pass and 238 fail, the same 238 as on `S/g7b`. The patch applies to `S/g7b`. Not run: any GameTest, the NeoForge and Fabric build, Checkstyle, a client, and the patch beside `feet3.patch`, which does not exist yet.

**Ruling:** `LOOK_TICKS` stays 40 (a rule of the plan), so a long animal turns about 85 degrees to a newcomer.

## Moving picture of the curve

`/home/user/Project-Nublar/.claude/worktrees/f2.2/build/concept/f2.2/curve.gif`: 1052 x 802, 10 frames per second, a loop of 10.4 s, 6.6 MB. Top a Brachiosaurus, below a Tyrannosaurus; left `CURVE_SHARE` 1 (as built), right 0.5. Each stands, gets a point far behind it, walks its half turn and stops. White is the way of the middle of the body. Red is where a foot that stands slides because the body turns (over 0.01 blocks per tick).

Computed, not taken from the game: model, texture and walk clip of the mod, and the formulas of `TurnCircle`, `TurnEasing`, `SpeedStep` and the ground friction. Script: `S/t11turn/gif/curve_gif.py`, then `save.py`.

| From a stand | Slide of a foot, most in a tick | On average in a tick | Each time it stands | In the whole half turn, per foot |
| --- | --- | --- | --- | --- |
| Brachiosaurus, old rule (1.5 s) | 0.46 | 0.19 | 4.1 | 1.3 to 7.6 |
| as built (4.2 s, 2.8 wide) | 0.12 | 0.07 | 1.9 | 2.7 to 5.0 |
| twice as wide (7.2 s, 5.7 wide) | 0.08 | 0.04 | 1.3 | 2.6 to 5.0 |
| Tyrannosaurus, old rule (1.5 s) | 0.27 | 0.10 | 1.7 | 1.1 to 2.3 |
| as built (4.1 s, 5.0 wide) | 0.06 | 0.03 | 0.6 | 1.4 |
| twice as wide (7.3 s, 10.0 wide) | 0.04 | 0.02 | 0.4 | 1.3 to 1.6 |

In blocks. The old rule is reckoned in the same way; 0.46 fits the 0.45 of Task 12. The whole slide of a half turn hardly changes: the walk clip has no steps for a turn, so a foot on the ground always turns with the body. The curve makes the slide slower and spreads it over more steps.

## Turning 3, second round: hunts, a curve per species (18:32 UTC)

**Open:**
- No GameTest has run on `S/t11turn/tree5` yet; its unit tests pass but for the 238 that need Gradle (`S/g8b` plus `turn3e.patch`; it replaces `turn3.patch` and `turn3b.patch`).
- `noSpeciesCirclesAPlaceOfItsPathRoundTheEndOfAWall`: a Triceratops stays at place 8. Cause not found. `tree5dbg` has the trace.
- `docs3.patch` (the reference row and the sample file) must go in with the code, else `SpeciesKeyTableTest` and `SpeciesSampleTest` fail in Gradle. I did not run these two.

**Hunts.** A hunter lost about half of its turn between walk and run, and at its start its yaw was set back to its body. Now an animal that wants to run has the old line from its walk on (`TurnCircle.effort`), also for 20 ticks while it brakes, and it starts from its yaw. On the spot it starts at its slow rate, so prey right behind a standing Tyrannosaurus costs it up to 8 ticks more (simulation).

**A curve per species:** `movement.walk_turn_radius_blocks`, 0 to 32, default 0 (the curve of the slow turn). One reader, `Dinosaur.turnCircle()`, at the size of the animal. It replaces the constant `CURVE_SHARE`. The curve is never wider than the circle at the run: else an animal would walk wider than it runs, and the brake before a bend could not find its speed. A curve tighter than the slow turn also makes the species as quick on the spot.

| Species | Value | Turn at the walk | Reason |
| --- | --- | --- | --- |
| Brachiosaurus | 3.1 | 1.2 degrees per tick, half turn about 7 s from a stand | the lead: "wide for brach"; on the spot it keeps 4 s |
| Velociraptor | 0.63 | 10, as before F2.2 | the fence scenes need 40 ticks (48 and 45 with the slow turn) |
| Gallimimus | 1.1 | 7.3 (a guess) | small and nimble |
| the other three | none | as built | |

With 0.63 the Velociraptor turns exactly as before F2.2, also on the spot: 0.9 s for a half turn. So `aHalfTurnTakesAHatchling13TicksAndAnAdult22`, `aWalkingAnimalNeverTurnsFasterThanItsTopTurn` and the fence scenes keep their old numbers.

**The wide curve in a herd of Brachiosaurus** (simulation of one follower, no run): to a place ahead or up to 45 degrees aside no change. To a place 4 blocks right behind it: 204 ticks at the journey pace (112 with the old rule, 167 with the tight curve), 287 at the catch-up pace (71, 140). It goes at most 3.6 blocks farther away before it comes round. In tight ground it turns on the spot at the slow rate, so corridors and pens do not change against the tight curve. At the journey pace its curve is about 1.5 blocks in radius, not 3.1: the rate rises when it walks slower. Young ones of a third and a tenth of the size come to every place in `TurnWalkTest`.

**Test numbers changed:**

| Test | Old | New | Reason |
| --- | --- | --- | --- |
| `noSpeciesTurnsWithStillLegs`, wait for a turn | 60 | 90 | the longest animal needs 79 ticks for a half turn, and its body lags; at 60 the Tyrannosaurus had 43 degrees left |
| `aTriceratopsWithAWallRightBehindItTurnsWithNoShuffle` | 60 | 70 | up to two tries to back, then 54 ticks; at 65 the body had 24 degrees left |
| `HerdBodiesTest`, the most ticks of an unstack with its turn | 62 | 125 | a half turn takes up to 85 ticks and not 22 |

## Turning 3, third round: the nine reds of tree5 (19:08 UTC)

`S/t11turn/turn3f-delta.patch` on `S/g9a` (tree `S/t11turn/tree6`).

**Open:**
- The gate, the take-off, the rim and the fence at the stone wall have not run in a game with their cures. The other five were green in `S/fast/tr6b` (once each, the herd path end 6 of 6), on `tree6dbg`, before the cures of the gate and the take-off went in.
- The new scene `aFollowerThatTurnsAtAShoreGoesNoStepNearerToTheWater` has not run, neither on `tree6` nor on the red tree `S/t11turn/red6shore`.
- The rim: I had no trace. By the geometry the Triceratops takes its quarter turn on the spot on the bank, about 21 ticks and the brake.
- The herd path end: no trace of a red run. The cause is inferred from the code and the place where it stopped; the cure ran 6 of 6 green.
- Not run: NeoForge compile of the provider, `ArchitectureTest`, Checkstyle.
- `required-tests.txt` needs the new name.

| Red | Cause | Cure |
| --- | --- | --- |
| wall end | The check of a straight way moves the box in steps of half a body. On a slant way a corner of such a step met the wall, the body had 0.25 blocks to spare. The way was dropped and a new path planned, and the scene watched the old one | `StraightWay.isFreeInUse`: a way in use that fails is tested again in steps of a quarter |
| feeder | The library ends each walk after 150 to 249 ticks. The adult Brachiosaurus needs 242 to a place 8 blocks behind it, 165 of them in its turn (simulation) | `ChaseWalk`: up to 200 ticks of turning do not count to the time of a walk |
| lily pad at the shore | A follower with no path had no look at the edge or the water in its turn; only a path has it | `HerdMoveControl.leavesLandInTurn`: it turns where it stands |
| herd path end | The mate starts out of the way on a curve, so it walked at once. A mate that walks did not count | `PassingMates`: it counts where the walker is now |
| gate | The aim was the next place on the line, down to a fraction of a block ahead. The body came to it at a slant of 19 degrees, and swung 0.17 past the line in its turn there | `DoorAim`: the aim is always 1 block ahead on the line |
| jump | The raptor stood 0.35 beside its take-off place and had to turn 155 degrees to it. The 20 ticks for a take-off ended before | `PathFollow`: the time of its turn does not count |
| rim | see above: a slow turn on the spot takes more than the 20 ticks of the stall check | scene |
| still legs, fence at the stone wall | see the table below | scenes |

**A walk keeps its goal in a turn.** The walk target stays, so no new choice is made. When the library still ends a walk later, all is as before this package: `WalkToNearestFeeder` forgets the feeder, and the next scan of the sensor takes the nearest one again. The young's walk to its rest place (`Companion`, 200 ticks, three tries) has a time of its own that still counts its turns.

**Tests changed:**

| Test | Old | New | Reason |
| --- | --- | --- | --- |
| `noSpeciesTurnsWithStillLegs`, wait for a turn | 90 for all | 60 Velociraptor and Gallimimus, 75 Dilophosaurus, 90 the others | after 90 ticks a small one is past its point and turns back to it |
| `aBrachiosaurusDoesNotStepOntoAFenceThatEndsAtAStoneWall`, heading at the start | south | east, its way | it has no path here, and its curve led it round the end of the wall. The proof stays: its front comes to the fence and not onto it |
| stall check of `PathWalkGameTests`, 20 ticks | counts always | does not count in a turn, for at most 85 ticks | a slow turn on the spot is the lead's rule |
| `PassingMatesTest`, a mate that walks 1.8 blocks away | does not count | counts | the cure above |
| `DoorAimTest.theBodyComesToTheLineBeforeItsNextPlace` | 1.3 ahead | 1.0 ahead | the cure above |

## Turning 3, fourth round: the gate and the fence at the stone wall (19:28 UTC)

`S/t11turn/turn3g-delta.patch` on `S/g10a` (tree `S/t11turn/tree7`, with trace lines `tree7dbg`). **Open:** neither of the two scenes has run in a game with it.

- **Gate.** With the aim 1 block ahead, a Gallimimus that comes from a block beside the line was still 0.12 beside it at the gate, and touched the arm of the fence (0.1 free). Now the aim lies as far ahead as the body goes in 5 ticks, from 0.7 to 1.0 blocks (`DoorAim.LEAD_TICKS` and its two limits, start values). `DoorAim.steer` gets the speed. Simulation of all six species: a walking body is within 0.1 of the line at the gate from both starts of the scene; a runner keeps the 1.0 of `turn3f`.
- **Fence at the stone wall.** The scene set the yaw to the east, but the body still faced south, and a walker begins its turn from its body. So it still walked the curve round the end of the wall. The scene now turns the body too.
- `DoorAimTest`: the aim is 0.7 ahead for a walking body (was 1.0 in `turn3f`, 1.3 before) and 1.0 for a runner.

## Turning 3, fifth round: the review (19:40 UTC)

`S/t11turn/turn3h-delta.patch` on `S/t11turn/tree7` (tree `S/t11turn/tree8`; `S/t11turn/red8` is tree8 without the cures of M1, S3 and S4). The gate and the fence scene of the round before are green (`S/fast/x7`, 36 of 36).

**Open:** nothing of this round has run in a game: not the hunts, not the two new scenes, not the catch-up case. No Checkstyle, `ArchitectureTest` or NeoForge compile. `required-tests.txt` needs two names more.

- **M1.** `Dinosaur.turnCircle` gives effort only to an animal with an attack target. No animal of the mod flees yet: `LargeCarnivoreFight` sets the memory of a panic, and nothing reads it. So each other runner (an urgent trip, a stroll at a run) turns on its calm curve too.
- **S1.** The 20 ticks after a run are gone (`RUN_TURN_TICKS`). The rate of a hunter falls with its real speed in a straight line, from the quick rate at its walk to the slow rate on the spot. It is not the slow rate at once below the walk: a jump there would give a faster animal a tighter circle, and the brake before a bend could then find no speed. A Tyrannosaurus turns 2.4 degrees per tick on the spot, 4.3 at the slowest walk and 10 at its walk. A turn on the spot of 170 degrees out of its run (simulation, with the brake):

| Hunter | Before | Now | Slow small steps in a pen from a stand |
| --- | --- | --- | --- |
| Tyrannosaurus | 21 ticks | 44 | 73 (review) |
| Dilophosaurus | 19 | 40 | |
| Triceratops | 21 | 36 | |
| Brachiosaurus | 23 | 39 | |

- **S2.** No change (ruling of the controller, for the lead): in tight ground a standing hunter turns slowly too.
- **S3.** A wall ahead counts from 15 degrees left on when the radius at the walk is over 1 block (`PathFollow.WIDE_CURVE_BLOCKS`, start value). By the species files that is all but the Velociraptor; a hunter at a run already had the rule. **A follower with no path** needs no look of its own: the guard of its herd (`BodyGuard.guard`) tests the box 0.6 blocks ahead along its yaw in each tick, also in a turn, takes its speed there and lets it turn on (`anAnimalHeldAtAWallStillTurnsToItsNextPoint`). By reading. An animal with no herd walks with no path only when the stuck ladder leads it out of a place; that walk has no wall test.
- **S4.** `BendBrake.speedOnCircle` checks the radius at the walk too. `TurnWalkTest` has two pack species with no run radius; both circle without the cure.
- **Notes.** No walk radius while it swims. The stall check of `PathWalkGameTests` forgives at most 200 ticks of turning in one walk.

**New scenes:** `anAnimalWithAWideCurveTurnsOffBeforeAFenceAndDoesNotTouchIt` (Tyrannosaurus and Brachiosaurus, 1 block before a fence, the way a quarter turn aside) and `aBrachiosaurusThatTurnsAtTheEndOfAWallComesToItsGoalBesideIt` (the old start heading of the fence scene, now with a path). `atWalkingPaceNoSpeciesSpinsOnTheSpot` walks the Brachiosaurus at modifier 1.2 too, with the same limits.

## Turning 3, sixth round: the end of a wall (19:55 UTC)

`S/t11turn/turn3i-delta.patch` on `S/t11turn/tree8` (tree `S/t11turn/tree9`; `S/t11turn/red9` is tree9 without the two wall rules). All 23 hunts were green in 4 of 4 on tree8, before this round.

**Open:** nothing of this round has run in a game. `twoHerdsOfSixTriceratops...` was red once in one run on tree8 ("not all are through after 2400 ticks"); its Javadoc knows such a run in 1 of 19. I did not find out whether tree8 makes it more frequent.

- **A curve that would meet a wall becomes a turn on the spot** (`PathFollow.hasNoCurve`, the lead's "no room to walk a curve"). Every 5 ticks of a turn the walk looks at the area round the curve, and only with a wall in it along the curve itself. Before, the curve of the Brachiosaurus led it to the end of a wall: it stood 45 ticks against it, and then came round it (trace `S/fast/wall8`). Not for a runner over 1.5 times its walk, not while it lines up with a door, and not for a swimmer.
- **`WIDE_CURVE_BLOCKS` is 1.5 now** (1.0 in `turn3h`), for this rule and for S3: the Dilophosaurus, the Tyrannosaurus and the Brachiosaurus. The Triceratops (1.13) and the Gallimimus (1.1) go on at most about one block, and would stop in each narrow gap.
- **The Dilophosaurus did not circle.** A runner with no prey turns on its calm curve since M1, and a half turn takes it 57 ticks; the scene allows 60 for a place. It is a scene of a chase.

| Test | Old | New | Reason |
| --- | --- | --- | --- |
| `noSpeciesCirclesAPlaceOfItsPathRoundTheEndOfAWall` | no prey | each animal has prey beyond its goal | only a hunter turns quickly at its run (M1). The limit of 60 ticks stays |
| `anAnimalWithAWideCurveTurnsOffBeforeAFence...` | an oak fence | a stone wall, new name `...BeforeAWall...` | a fence counts as a hazard with no wall rule, so the scene was green without the cure |

## Turning 3, seventh round: the pace of a herd (20:00 UTC)

`S/t11turn/turn3j-delta.patch` on `S/t11turn/tree9` (tree `S/t11turn/tree10`). **Open:** it has run in no game.

- **Two herds of six Triceratops at the gap:** over 2,400 ticks in 7 of 8 on tree8 (`S/fast/six8b`), 6 of 6 under it on tree5. The log has only the places at the end, so it does not show the cause. Two changes of `turn3h` can cost it time. M1: at its walk a follower at modifier 1.2 turned 5.1 degrees per tick before and 3.5 after. S3: a wall ahead counted from 15 degrees on for the Triceratops too, so it stopped for its turns at the gap; `turn3i` took that back (`WIDE_CURVE_BLOCKS` 1.5).
- **M1 is limited:** `TurnCircle.withEffort`. Each animal that wants to go faster than its walk turns quicker, as in tree7. Only a species whose file asks for a wider curve than its length gives keeps that curve when it does not hunt: of the six, the Brachiosaurus. S1 stays.
- `TurnWalkTest` has both cases at 1.2: the Brachiosaurus wide, the Triceratops quick at its walk and slow on the spot. The speed of a follower there is now 1.44 times its walk, as in the game (the speed rises with the square of the modifier); it was 1.2 times.

**The second review (M2), same patch and tree (20:06 UTC).** `S/t11turn/red10` is tree10 without the cure of M2.
- **M2:** a closed curve is no danger any more. `HerdMoveControl.closeCurve` tells the gate, and `TurnGate.onClosedCurve` makes a turn on the spot of the curve. A walk backward stays for tight ground and for a real danger. A wall right ahead (S3) still is one: an animal that turns less than about 0.3 blocks beside a wall can back once, at a slant and away from it.
- **Small ones:** the looks of a herd spread by the entity id after the first one of a turn. No look reads land that is not loaded. The Javadoc names the whole cost.
- **New scenes:** `aBrachiosaurusBesideALongWallDoesNotWalkBackwardToAGoalBehindIt` (half a block beside the wall, goal 10 blocks behind, at most one reverse) and `aBrachiosaurusWithNoPreyCirclesNoPlaceRoundTheEndOfAWall`. The second has the Brachiosaurus only: since the limit of M1 the other five turn without prey as with it. It allows 100 ticks for a place and not 90, because the simulation gives 87.

## Turning 3, eighth round: a scene with a wrong measure (20:15 UTC)

`S/t11turn/turn3k-delta.patch` on `S/g12` (tree `S/t11turn/tree11k`). Tests only, no game code. Both scenes are green in 4 of 4 (`S/fast/k11/log1`).

- **`aBrachiosaurusWithNoPreyCirclesNoPlaceRoundTheEndOfAWall` was red with no fault in the rule.** Trace of the first side (`S/fast/dbg10/log1`): it turns 151 degrees on the way to its first place, 6 blocks behind it, is almost still for about 20 ticks, and arrives on tick 229. That first place takes 113 ticks and the scene allowed 100. Its message then named a later place.
- **Open:** I did not see the new measure red. In the simulation the Brachiosaurus with no prey does not circle with the old speed rule either, so the scene is a guard and proves no cure. It does not limit how long the animal may stand; one that never arrives is red at the time limit.

| Test | Old | New | Reason |
| --- | --- | --- | --- |
| `aBrachiosaurusWithNoPreyCirclesNoPlaceRoundTheEndOfAWall` | 100 ticks for a place | 540 turned degrees for a place | the wide curve takes 113 ticks with no circle; 540 as in `TurnGameTests` |
| `aBrachiosaurusBesideALongWallDoesNotWalkBackwardToAGoalBehindIt` | at most 1 reverse | 0 | green in 4 of 4 with 0 |
| `noSpeciesCirclesAPlaceOfItsPathRoundTheEndOfAWall` | "circles place N" | "takes too long to place N" | only the message: it counts ticks and now names the first late place. The limit of 60 stays |

## Turning 3, final state (20:16 UTC)

Final is `S/g13` (g12 with the two test files of `tree11k`). It replaces the interim states above. The full gate on it is the coordinator's; I have no result of it.

- **The rule:** in open ground an animal walks its turn on a curve. With no room for the curve it turns on the spot in slow steps. It walks backward only out of tight ground or away from a real danger.
- **Who turns wide:** of the six species only the Brachiosaurus keeps its wide curve when it wants to go faster than its walk, unless it hunts.

**Open points**
- **Contact with a wall (S6 of `reviews/turn3.md`).** An animal pressed to a wall can still walk backward more than once: in the reviewer's simulation at 0.01 blocks of room, a Brachiosaurus 2 to 11 times. The scene with 0 reverses starts half a block off the wall, so it does not cover this. Proposed cure: a wall alone, in ground that is not tight, gives a turn on the spot.
- **Two guesses for the playtest.** 2.6 blocks (`TurnCircle.TOP_RATE_BODY_BLOCKS`): the body length up to which an animal turns at its top rate; a higher number makes all large species turn faster on the spot. 1.1 blocks (`walk_turn_radius_blocks` of the Gallimimus): its curve at the walk.
- **Two herds of six Triceratops at the gap (S7)** need 1,956 to 2,631 ticks, up to 2 minutes 12 seconds. The lead agreed to about a minute and a half.
- **The no-prey scene of the Brachiosaurus** proves no cure (eighth round).

## Turning 4: a path that ends on a stair (20:47 UTC)

`S/t11turn/turn4-delta.patch` on `S/g13` (tree `S/t11turn/tree14`, now in `S/g15`). `S/t11turn/red14` is tree14 without the cure.

- **Fault:** `aHunterThatGetsAWayToItsPreyInTimeHuntsOn` was red in 6 of 6 on g13. The Velociraptor found the new stairs at once, but its path ended on a stair, and its body stood on the next one, a block higher. The navigation did not count that as reached, so the animal went round once more (about 25 ticks) and the 200 ticks of its patience ended first. The new curve goes about 0.1 blocks farther to the side than the old one, which is enough to touch the next stair.
- **Cure:** the last place of a path also counts when the body stands on the ground at most one step above it (`PathFollow.isOnStairAbove`).
- **Proof:** the hunt is green in 12 of 12 (`S/fast/k14/log1`). The new scene `aPathThatEndsAtTheFootOfAStepEndsForAnAnimalThatStandsOnTheStep` is green in 4 of 4, and red in 4 of 4 without the cure (`S/fast/r14/log1`).
- **Other rules that wait for the end of a walk,** by reading, not by a run: water, carcass, feeder, a young that follows, the walk to a rest place, a band behind its lead animal, a swimmer that seeks a bank. None needs a change. No behaviour walks to eggs or a nest.
- **Open:** a place in the middle of a path on stairs, with a bend there, can also cost one more round. No run showed it.
- **Open:** `fourTiredSwimmersGetOutAtTheSameExit` was red once in the gate, cause not known.

## Turning 5: only on the way up (21:10 UTC)

Final is `S/t11turn/tree16k` (`S/g16` and the scene below). It replaces the cure of turning 4.

- **Fault in my cure of turning 4** (found by the review, `reviews/turn4.md`): the last place counted from a block above it, whatever way the animal came. So a path whose last step leads down ended on the ledge.
- **The numbers:** with that rule 64 of 180 walks down a ledge were still on it at the end of the probe (`S/fast/probe16/log1`): 50 with an ended path, 14 out of time. All species but the Brachiosaurus had such an ended path. At half their pace all five do so on a straight way; at a full walk most of them roll down.
- **The rule now** (`PathFollow.isOnStairAbove`): the last place counts from the next stair only when the place before it is lower or level, and at most 1 block above. With no place before the last one the rule is off, so a new path from the ledge is not done in its first tick.
- **Probe with the rule now:** 180 walks, 0 of them with the path ended on the ledge, 18 out of time there (`S/fast/probe16n/log1`).
- **Proof:** `aPathThatEndsAtTheFootOfALedgeEndsOnTheGroundThere` walks all six species down at half their pace. Green in 4 of 4 (`S/fast/l16/log1`), red in 4 of 4 with the broad rule (`S/fast/l16r/log1`). My first form of it, at a full walk, was green with the broad rule too and proved nothing.
- **Unit tests** of tree15, which has the same game code of mine: 4,399 ok, 238 failed, the same names as for tree14. I have not compared them with a run before turning 4. No Gradle, Checkstyle or client run by me.
- **Open:** on slabs the next stair can be up to 1.5 blocks above the row of the last place. The rule does not cover that.

## Slots: a hole in a walking herd (22:40 UTC)

`S/t11turn/slots-delta.patch` on `S/g18` (tree `S/t11turn/slots18`). Its own commit after the push of F2.2. **Not run:** the other herd scenes (`S/t11turn/names_slots.txt`), Gradle, Checkstyle, a client. Not reviewed yet.

**What was wrong**
- **On the way (old, not the turning):** 25 of 50 herds of 12 had no wedge before the leader had walked 76 blocks on g16, and 19 of 50 on g8b. A follower walks in the lane of a mate, or a row late behind one, at the pace of the herd. On the way nobody changed slots.
- **In the close-up:** 5 of 65 herds of 20 needed more than 400 ticks on g16, 0 of 60 on g8b. So the turning probably adds to it: the turn in a side step does not count to its time, so it takes up to 74 ticks (41 on g8b). And a late change gave a member at its slot one 11.8 blocks away.

**What changed**
- `HoleWatch`, `TravelFollow.closeHole`, `TravelOrder.closesHole`: on the way, a follower more than 2 blocks from its slot that comes no nearer for 100 ticks changes slots with a mate of its band, if the sum of the squares of both ways gets less by 4. Not in single file or before it, not while the herd takes its turn at a gap or the leader stands, not with the lead animal of a band. Young animals have no slot. A new slot starts the 100 ticks again.
- `TravelOrder.mayChangeSlots`: from 200 ticks of the close-up on, a member within 1.5 of its slot gets no farther one.
- `CrowdRelief.endMakingWay`: after a change the mate no longer stands aside.

**Runs with the cure**

| Scene | Before (g16) | With the cure |
| --- | --- | --- |
| herds of 12 whose followers were never all within 3 blocks of their slots before 76 blocks | 23 of 50 | 0 of 20 |
| the same by the 2.0 blocks of the client scene | 25 of 50 | 5 of 20 |
| herds of 20, close-up over 400 ticks | 5 of 65 | 0 of 30 |
| herds of 20, median close-up | 138 and 218 ticks in two runs | 138 ticks |

The new scene `aHerdWithAHoleClosesItOnTheWay` is green in 8 of 8 (`S/fast/hole24/log1`). It is only a guard: in an earlier form of it a herd without the cure closed the hole by itself in 2 of 4. `TravelOrderTest` and `HoleWatchTest` hold the rule. Unit tests: 4,407 ok, 238 failed, the same names as before.

**Start values, all guesses:** 2 blocks, 100 ticks, a gain of 4 square blocks, 200 ticks, 1.5 blocks.

**Open**
- An outer animal can still walk 2 blocks too far out in its own row (2.3 blocks from its slot).
- **The last hair:** the herd's own limit is 1.0 (`JourneyPolicy.ARRIVED_BLOCKS`), as in the scene. But the scene measures after one more step. Seen: 1.005 and 1.003, in herds that had ended their close-up by themselves (178 and 135 ticks). Proposal: 1.1 in `HerdScaleGameTests.SLOT_REACHED_BLOCKS`. The 1.22, 1.52, 2.02 and 10.30 were really late.
