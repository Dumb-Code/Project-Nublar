# Review of Task 13 of F2.2: walking a path

Read: `PathFollow`, `DoorAim` (the newer file of the worktree; the tree under test lacks the last change of `placesAhead`), `TagInit`, `ModTagProvider`, `PathWalkGameTests`, `DoorAimTest`. The line numbers are those of the worktree. Evidence: the full Fabric run of the tree (`/tmp/claude-0/s/710832795560/scratchpad/t13/run1.log`, 1,804 tests): 8 required tests fail. Four of them are old tests that passed in the last run of group 2 (`g2c-fabricgt.log`) and in the run of Task 15.

"Read" = seen in the code. "Run" = seen in the run. "Likely" = my explanation; I ran no single test.

## MUST FIX

**1. The chosen straight way has no spare room, and the check of it later allows an overlap: the body clips trunks and wall corners.** `PathFollow` 93, 515, 574, 521 to 523.
- Read: a place is taken when the box fits with 0.0001 blocks to spare. Every 5 ticks the farthest place that just fits is taken again. The later check uses a box 15 % narrower on each side (Triceratops 0.22 blocks), so a lane that runs into a trunk stays in use.
- Run: `theshortcutdoesnotcutacornerintoatrunk`: the Triceratops stands against the trunk and overlaps it by 0.018 blocks at its side. From its start the lanes to the places at x 16, 17 and 18 leave 0.05, 0.026 and 0.006 blocks there.
- Run: `adinosaurofwholenumberwidthadvancesthrougheverynode`: the Dilophosaurus hangs at the wall by 0.006 blocks for more than 40 ticks. Likely the same cause: the farther its aim, the slower it slides free.
- Rule not met: "A node is taken when the movement box ... fits at each step".
- Proposal: turn the tolerance round. Choose with a box that is wider by a margin (blocks, ground and hazards), keep with the exact box.

**2. A straight way over a hazard is walked on after the check refused it.** `PathFollow` 484, 521 to 526; `FenceAwareNavigation.recomputePathLater`; vanilla `PathNavigation.recomputePath`.
- Read: before, a hunter tested its way in each tick, over at most 4 blocks. Now the test runs every 5 ticks, over up to 16 blocks. When it fails, the next place stays the refused one until vanilla plans again: at the next tick at best, up to 20 ticks later after a recent plan, and never in the air. Nothing else stops the body: `rollsIntoDanger` is asked only with more than 15 degrees left to turn. A Velociraptor runs about 2 blocks between two tests.
- Run: `ahunterthrownoffitswayrunsroundthecornerofafire` (Velociraptor) and `ahunterturnsawayfromflowinglava` (Dilophosaurus): "touched the hazard". Both are old, required tests. How much comes from this and how much from the missing room of finding 1 (the hazard and ground tests have none either), I did not separate.
- Proposal: test the kept way in each tick, or at least its next braking distance; on a refusal plan at once (`recomputePathNow` exists) or stop.

**3. On the way to a take-off place nothing checks the straight way at all.** `PathFollow` 203 to 206, 534 to 551.
- Read: `lastLevelPlace` may give the take-off place, up to 16 blocks ahead. From then on `followThePath` returns through `walkToTakeOff` in each tick, before `lookAhead`. So there is no later check, and only vanilla's own notice of a near block change plans again: an animal that is pushed aside, or in whose way a block is set, walks up to 16 blocks straight at it. No test covers this.
- Proposal: run the check of the kept way there too, or end a straight way one place before the take-off place.

**4. Two more old required tests are red, and their file is not in the task's list.** `SpeedGameTests.huntRoundTheCorner` (346 to 385).
- Run: `ahunterturnsatapencorneranddoesnottouchthefence`: "it did not run the way". `ahunterturnsatacornerofstoneanddoesnottouchthewall`: its box touches the wall at x 20.
- Read: the test gives a path along the fence, with the open pen inside. The straight way of 16 blocks now cuts that corner through the pen (before: 4 blocks). So the scene no longer tests a turn at a corner.
- The wall is a second matter. Likely: the hunter comes to the last place at a slant and rolls into the wall. `BendBrake.speedLimit` takes the angle of a bend from the 2 places before it on the path, also when the body skipped them, so it does not brake for the real angle.
- The controller must decide: a scene with the inside of the pen filled (an edit outside the file list), and whether the brake must know the real way in. Do not weaken the assertions.

**5. Two new tests fail on their own scene, not on the feature.** `PathWalkGameTests`.
- `aclosedgatechangesnothingandstaysclosed` (519, 577 to 589): "there is a way through a closed gate" at tick 5. A closed gate is 1.5 blocks high with air above it, and the Gallimimus has the two-block jump: likely the search jumps the gate. Close the space above the gate, or use a species with no jump.
- `theaimendsoneblockpastthegate` (493 to 507): 0.588 blocks, the test wants more than 0.7. Likely: within 0.35 blocks of its aim `HerdMoveControl.takeTurn` moves the wanted position onto the heading, so its z is no longer exactly the middle of the gate, and the test does not count those ticks. `DoorAim` itself ends at 1 block (read, and `DoorAimTest`).

**6. The report is not finished.** It says "in work". Missing: the answer on the nudge (the task asks for the case, or that there was none; finding 1 shows a stall of more than 40 ticks), the result at whole-number widths, how the cost grows at 12, 20, 50 and 100 animals, and the values that are guesses (16 blocks, 5 ticks, 0.15). `T13DEBUG` in `PathWalkGameTests` 705 must go.

## NOTE

- **Cost (counted by a script, not timed).** One whole straight way of 16 blocks reads about 1,500 to 2,400 blocks (Velociraptor), 2,000 to 3,400 (Gallimimus), 2,900 to 3,700 (Triceratops), 5,000 to 6,100 (Brachiosaurus). At one way in 5 ticks, 20 animals that all walk on paths read 8,000 to 13,500 blocks per tick (Gallimimus), 11,600 to 14,900 (Triceratops), 20,000 to 24,300 (Brachiosaurus). It grows in line with the animals on a path; followers that steer pay nothing. Between trees up to 16 ways are tried per look, most of them end at their first step. Animals that set off in one tick also look in the same tick: nothing spreads them.
- **Dirt paths, farmland, soul sand.** The box is tested at the height of the feet. A body that stands wholly on a block 1/16 or 1/8 lower meets the next full block, so the way is refused, although the animal steps up there. Each such crossing asks for one new search, and from there it walks place by place to the grass, with the step back of audit 47 possible. Read, not run.
- **A changed block, until Task 17.** Vanilla notices a change within "places left" blocks of the middle of the rest of the path. A straight way skips places, so that number falls: with 20 blocks left it was 20 and is now 4. A wall set behind the next place is then not noticed until the animal stands at it. For Task 17: the rest of the route begins at the body, not at the place before the next one.
- The straight way refuses each fence cell and also an open gate, through `touchesHazard`. So it never leads through a gate, and an animal that already stands partly in a fence cell gets none until it is out.
- Whole numbers: the walk goes through a gap one block wider than the number. The gap of exactly that number is tested by the search only. At exactly 2.0 the footprint has 3 cells; the plan accepts that.

## Checked, in order

- Every dinosaur, every 5 ticks, on a new next place and in the first tick: built. Farthest first, same height, no way past a jump, a door or a gate, none in water: built. So no jump, door or climb out of water is skipped (but see 3).
- Fence, rim and lava: `theshortcutisrefusedacrossafencearimandlava` passes. The ground may lie up to 1 block lower under the way, as in the old test for hunters.
- First tick: passes for all three cases. Straight line and slab path: pass.
- Gates: tag, predicate, keys, four facings, double gate, narrow gap, closed gate, scan only on a new path or next place: built. An empty shape counts as free; `bounds()` is not called on it. The Gallimimus test passes. The three `DoorAimTest` cases of the task are there. I did not run the unit tests.
- `easeStuckDetection`: a new next place restarts the clock, and the limit is taken from the new distance. No finding. `TurnGate`: the sweep goes on during a turn on the spot and does no harm.
- Loaded land is tested before the block reads of the sweep and of the gate scan.
- Package pairs: only `P` to `E`, `S` and `registry`. No line in `archunit-store`. No edit outside the file list. No test removed.
- The optional tests that fail (`smallleadermoveskeepgraze`, `grazingherdholdshardminimum`, `herdtravelsalongtrail`) also fail without this task.

# Re-review (tree5, after the fix rounds)

Read only: I compiled nothing and ran nothing myself. The line numbers are those of `tree5` with its debug lines. The runs 2 to 4 are of older trees.

## The six findings

1. **Trunk: fixed. Stall: open.** The choice needs 0.15 blocks to spare, the check takes the exact box, and `theshortcutdoesnotcutacornerintoatrunk` passed in run 4. But the stall of the Dilophosaurus at whole-number width was not fixed: its scene was replaced (see "Tests that became easier").
2. **Not closed.** The check runs in each tick and a refused way is dropped, but see MUST FIX A. And `ahunterthrownoffitswayrunsroundthecornerofafire` was red in the runs 2, 3 and 4 (Dilophosaurus). The look one move farther is right (an animal brakes in the next tick at best). With it the test passes on `tree5` twice: alone (`fast/t13f/log1`) and in the set of 93 tests, which is all green (`fast/t13e/log1`, `log2`). So this finding is open only because of A.
3. **Fixed (read).** The check comes before the test for a take-off place. New test with a pillar.
4. **Fixed (read).** `SpeedGameTests`: only the scene changed. All checks are the same, and the new stone is judged too. `BendBrake` measures the bend from the real way in. But see MUST FIX B and "Tests that became easier".
5. **Fixed (read).** The beam over the gate stops the jump, and the aim test allows for the kept heading.
6. **Open.** The report still has the empty marks STATE_LINE, WIDTHS, NUDGE and COST.

## MUST FIX

**A. A dropped way is taken again in the same tick, from old columns.** `StraightWay` 166, 173 to 186, 336 to 337; `PathFollow.lookAhead`.
- The near check reads the blocks anew, but it does not write them into `columns`, and `drop` does not clear `columns`. `drop` then sets the next place back, so in the same tick `look` runs as for a new place. It reads the known columns, up to 20 ticks old, in which the new block does not exist, and takes the same way again. This repeats in each tick until the column is 20 ticks old. A new path does not help: `forget` keeps the columns too, and its first straight way leads through the same block.
- In game: lava that flows, a fire or a hole that comes to be right before a running animal does not stop it.
- The pillar test does not see this: the pillar comes some 4 blocks ahead of a walking Gallimimus, so the columns are old enough before it is there. `aColumnFarAheadIsReadOnceInTwentyTicks` holds the 20 ticks only.
- Proposal: clear `columns` in `drop`, or write each fresh reading into them. Test: set the block about 1 block before the animal, and lava beside the pillar.

**B. A running animal brakes to its walk before each rise of one block.** `StraightWay.blocksBeyond` 263 to 280, `readColumn` 441 to 443; `BendBrake.speedLimit`, `atPlace`.
- A straight way ends at the last place on the same height. Behind it stands the block that the path steps up. `readColumn` calls it closed, so the room beyond is 0 and the speed at that place is the walk (`aWallBehindTheNextPlaceSlowsARunToTheRoomBeforeIt` shows that value for 0). A Velociraptor goes from 7.5 to 2.2 blocks per second before each step, on any hilly ground, although its path goes straight on. Slabs, and the fence before a jump, do the same.
- Before this change a straight path had no such limit, and `PathFollow.meetsWall` says it the other way: "What the body can step onto is no wall".
- No test runs up a step at a run with a check of the speed.
- Proposal: use the limit only when the path turns at that place, or leave out what the body can step onto. Test: a hunter runs up a stair of single blocks and keeps its run.

## NOTE

- `rollsIntoDanger` now also counts between 3 and 15 degrees, and a fence cell is a hazard there. An animal in a row beside a fence, a rail or an edge slows to its slowest walk while it corrects its heading. It ends by itself.
- `T13COLUMNS` and `T13TRACE` are already out of the worktree's `StraightWay` and `PathFollow`; the rest of the two files is the same as in `tree5`.
- Columns: about 20 per tick for a Tyrannosaurus and 5 for a Velociraptor in run 4, far less than before.

## Tests that became easier between `tree` and `tree5`

I compared each scene, limit and time limit with the task text. No time limit changed.

- **`adinosaurofwholenumberwidthadvancesthrougheverynode`: easier, MUST FIX.** The walk through the gap beside a wall, which failed, is gone. The new walk over slabs has no wall beside a place. The task asks for a change when a node does not advance, and D388 names this case. The old walk must come back.
- **The stall limit is 40 ticks in every walk of `PathWalkGameTests` (`STALL_TICKS`, 712), D388 says 20.** It was 40 in `tree` too. I saw the number in the first review and did not report it: my miss. The longest stalls of the other walks in run 4 are 16 ticks (Brachiosaurus), 13 (Triceratops) and 6, so 20 fits all of them. Set it for all.
- **`aclosedgatechangesnothingandstaysclosed`: a little easier, allowed.** One tick after the gate closes the test now sends the block update. Without it the Gallimimus ran against the gate (run 2). In play the update always comes, and the first tick still proves that the aim ends by itself. The report must name it. The beam only takes the jump away.
- **`theaimendsoneblockpastthegate` and the double gate: the aim may be 0.1 beside the middle, before 0.001. No loss:** the row of the path lies 0.5 beside it, and the distances (2.7 to 3 blocks before, 0.7 to 1 past) are the same.
- **The two hunter corners in `SpeedGameTests`: same checks, but perhaps an easier way in. NOTE.** The lane before the corner is now 3 blocks wide up to x 14. By `HerdSpacing.tightThreshold` that is tight ground for a Tyrannosaurus, where it brakes for a turn on the spot; the pen was open before. The last blocks before the corner are open. Not proven. The two broken copies do not run these tests, so a copy without `meetsWall` should show that both still fail.
- **Not changed:** the straight line, the trunk, the fence, rim and lava, the first ten ticks, the slab path (only moved into a method), the single gate, `DoorAimTest`. `BendBrakeTest` passes one more argument, its old numbers are the same.

# Re-review 2 (tree10, changed lines only)

Read, plus one small script on the step boxes. I ran no game test. `run9`, `run10`, `mutE` and `mutF` were not there yet, so nothing below says that `tree10` is green.

## The 4 MUST FIX

- **A, old columns: fixed (read).** `drop` clears the columns. A block right before the body also gives a new path in the same tick, at most every 5 ticks. A search that the admission of Task 14 refuses keeps the old path and asks again (`FenceAwareNavigation.recomputePath` of the worktree), so the two fit together. The lava test was red in the runs 7 and 8, on older trees: its green run and a red `mutF` are still needed.
- **B, braking before a rise: fixed (read).** `blocksBeyond` is gone. The new stair test asks for 85 % of the run on each rise and was red in `mutC`.
- **Whole-number test: fixed (read).** The old walk at the side of the arena is back, the limit is 20 ticks for all walks, and the body now also walks through the gap of exactly its number. The narrower slab scene follows the ruling; its walls are judged.
- **Report: open, MUST FIX.** STATE_LINE, WIDTHS, NUDGE and COST are still empty. The text is also out of date: it describes the record `WayIn` and the brake for a wall behind a place (both gone), counts ten GameTests, and does not name the slide, the changed line in `LandPathGameTests`, the new path in the same tick or the update in the closed-gate test.

## The questions of the coordinator

- **Look behind the end of a way.** No line of the plan asks for it. Task 12 gives `BendBrake` the bend and the goal only. "Slows before a corner and does not slide into the wall" is held by the bend and by `meetsWall`. Taking it out is right.
- **`meetsWall`.** The new test `arunnerthatmustturnrightbeforeawalldoesnottouchit` was red without it (`mutD`). `mutC` confirms my note: the two old corner tests pass without it, so the new test is the only one that holds it. Keep it.
- **Slide back to the lane.** The code is sound: only after a real collision, only toward the line through two places of the path, only into a free box, never on a straight way or at a door. The stall is real: without it the Dilophosaurus stood there for 6,000 ticks (run 6). But it is not what D388 and the task say ("move the path on", after 20 ticks): it moves the body, and at once. Moving the path on would not free a body that hangs on the end of a wall. The lead kept the nudge as he worded it, so the report must name the change, and the lead must be told.
- **Lava scene.** The lava now comes with block updates, as in play. Vanilla looks only 1 block round the middle of the way there, so it does not help the animal. The test ends before the lava flows. Fine.
- **Old door test.** Only the late phase has 0.01; the first tick after the door closes keeps the old tolerance. The aim at the door lies 0.09 beside, so the test still tells the two apart. As ruled.

## NOTE

- **The near check cuts the way into other steps than the choice** (`StraightWay.isNearFree`: `way.scale(share)` gets its own steps in `isFree`). On a slant way its box can cover a corner that the choice never tested (script: for all four widths that I tried). Then a way that was just chosen is refused in the next tick, and now each refusal costs a path search, up to one in 5 ticks, while an animal turns on the spot beside a post. It ends when the body moves on. Fix: use the step length of the whole way for the near part.
- `T13DEBUG` and `T13COLUMNS` are out of the worktree. Else its four classes and the test class are the same as in `tree10`.
