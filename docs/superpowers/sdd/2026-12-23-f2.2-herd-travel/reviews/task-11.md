# Review of Task 11: turning (circle, room, gate, step-turn) (round 1)

Reviewed: the uncommitted diff of the task's files and its new files, with the hooks of Tasks 9, 10 and 12. Short names as in the brief (`E`, `S`, `P`, `G`). Not judged, as told: the sight rule and `FenceAwareNavigation` (Task 9), and the lines that Task 10 adds now (`move(MoverType, Vec3)`, a term in `maxUpStep()`, short methods in `HerdMoveControl`).

Verdict: **two MUST FIX.** The circle, the gate, the room test, the tick order, the turn pose and the hooks are built as written.

What I ran (scratch folder, plain javac 25, no Gradle): the whole common tree and all unit tests compile (in my copy I replaced one method name in `GameTestInit` that Task 9 is renaming now). 84 tests pass: the five new classes of this task, `DinosaurFieldsTest`, `HerdSpacingTest`, `HerdBodiesTest`, `ArchitectureTest` with the store unchanged. No GameTest was run and no client: what I say about play comes from the code, from two small programs and from one simulation, named below.

## Findings

### 1. MUST FIX: in a step-turn the animal that a player sees does not turn
`E/Dinosaur.java` `setYRot` and `updateTurnIntent`; `E/DinoBodyRotationControl.java` 26 to 34 (not in the task's file list).

Unmet lines: "an animal stops, steps through its turn and walks on"; acceptance "A Brachiosaurus that turns round in a pen steps through the turn".

How it fails: the gate stops the animal, and vanilla's move control turns only the yaw. The model is drawn by the body yaw (`yBodyRot`). Vanilla's `BodyRotationControl.clientTick` takes the yaw into the body only while the body moves more than 0.0005 blocks in the tick. A body that stands follows its head, and with no look target `LookControl` turns the head to the body. So both keep the old direction. Server and clients run the same code.

I ran vanilla's control with the mod's `TurnEasing` for a turn of 179 degrees at 10 degrees per tick:

| Tick | Yaw | Drawn body |
| --- | --- | --- |
| 10 | 80 | 0 |
| 20 | 175 | 0 |
| 40 | 179 | 0 |
| walks off, tick 5 (0.05 blocks) | 179 | 75 |
| walks off, tick 10 (0.19 blocks) | 179 | 150 |

A player sees an animal that marks time in the old direction, with the turn pose, and then swings round by 15 degrees per tick while it already walks backward or sideways. This is the full effect from a stand. After a walk the body follows while the animal still rolls out, and stops with it. With a look target the body follows the head, by 2 degrees per tick at most.

Why no test sees it: `TurnGameTests` 633 to 641 takes the larger of the two turns, so `steppedDegrees` counts the yaw alone; `followTurn` (664) and `assertFaces` read only the yaw.

Fix: in a tick in which the yaw of a standing animal changed, the body control takes the yaw as its wanted body yaw, as it does while the animal moves. "The yaw changed" keeps the look apart, which turns the body with no change of the yaw. After such a look the yaw is still the old one, so a step-turn should begin from the body yaw, as `Dinosaur.startReverse` does. `DinoBodyRotationControl.java` needs the controller's word, because the task does not list it. Test: when `turnedAt` is set, the body yaw lies near the yaw; and `steppedDegrees` counts the body.

### 2. MUST FIX: with something right behind it, a backing animal shuffles for 4 to 8 seconds
`S/TurnGate.java` 136, 202 to 209.

The reverse with no wait does end, but late. When the way back is blocked (a herd mate, a step up, a wall), `tryStart` is refused and the animal walks one or two ticks forward through the turn. That opens a gap of about 0.002 blocks. `isBackingOut` is still set, so the next tick skips the wait, and the reverse starts again for one or two ticks. `Dinosaur.startReverse` then sets the yaw back to the body yaw, so most of the turn of those ticks is lost. This repeats until 120 degrees are left.

My simulation, with the formulas of `ReverseMove`, `SpeedStep`, `TurnEasing` and the body control, for a goal straight behind:

| Species | Ticks to the end of the turn | Changes between back and forward | Ticks with no reverse at all |
| --- | --- | --- | --- |
| Velociraptor | 78 | 32 | 19 |
| Triceratops | 129 | 62 | 19 |
| Tyrannosaurus | 90 | 38 | 19 |
| Brachiosaurus | 167 | 84 | 19 |

The plan wants no wait because one reverse is too short for a lane. Here backing cannot give room. It is not rare: a herd that turns back in a narrow lane has a mate behind nearly each member. Each change also switches the synced flag `REVERSING`, on which effects will hang.

Fix: when a reverse of this turn was refused, or ended because the next step back was not free, the gate gives `withNoReverse` until the turn ends or the animal has moved away (for example the 0.25 blocks of the room answer). Test: a Triceratops in a lane 3 wide with a block right behind it turns within a time limit and starts at most two reverses.

### 3. NOTE: the bend brake reads tight ground also for an animal that wades
`S/BendBrake.java` 90 to 93 (Task 12). It leaves out only a swimmer, while `TurnGate` leaves out a wader too ("The same for an animal that wades, until Task 18"). The stand test finds no ground in water, so a wader comes to each bend at the slowest walk, 0.028 blocks per tick. For Task 12, or one shared question for both.

### 4. NOTE: no test holds the new limit for the Brachiosaurus
Nothing fails when `TightGround.WIDEST_THRESHOLD` goes away. One GameTest line is enough: an adult Brachiosaurus on an open field does not read tight ground.

### 5. NOTE: a second reader of the walk speed
`E/animation/DinoAnimator.java` 242 computes the walk by `GroundSpeed.groundSpeed(1, attribute)`. The task says that `Dinosaur.walkBlocksPerTick()` is the only reader, so that F2.4 can put a skin set in with one line. `ReverseMove` 103 does the same since F2.1.

### 6. NOTE: `isBackingOut` outlives its turn
`TurnGate.rest()` does not clear it (97 to 101). When the walk is cancelled in a lane, the next turn with no room skips the wait too, although it is another turn. Clear it when the animal has no point to walk to.

## The points of the dispatch

- **Order of the tick.** Operation; home edge, `climbOnPath` and its kick; path, relief, steering; gate; bend limit, `allowedPace`, `SpeedStep`; `super.tick()`; guard; `afterGuard`. As written. Tight ground is measured before the herd snapshot is made, not after: no effect.
- **Orbit, freeze, goal never reached.** I found none.
  - Path and chase: the bend limit makes the circle reach the place, and each place counts as reached at 0.40 blocks or more, above the 0.35 of the anti-orbit rule.
  - Steering: its point is always 2 blocks ahead. Two headings that alternate lie 30 degrees apart, and half way both are within 15, so the animal walks.
  - Chase in tight ground: a turn on the spot ends when the prey goes round slower than the top rate. A reverse never leads toward prey (`hasThreatBehind`).
  - Attack aim: nothing of the mod sets the yaw for a bite. Jump: `JumpFlight` sets it, and the circle takes nothing at the speeds of the two jumpers.
  - Look: it turns the body only, and it gets the intent. Climb-out: sets no yaw. Swimmer: soft rule, top rate, no danger test.
  - Lab hatchling: its reverse stops at the home edge (`mayStep`), and a point inside its home is never refused, so it comes back.
- **D1115.** The walk clip comes from the synced intent for every species, at least at the pace of the turn. The pose is added on `hips`, `shoulders`, `belly1`, `neck1`, `head`, `tail...`. I read the three clip files: no thigh, calf, foot or arm is kept. In all three models the legs hang on the root and not on the hips, so the pose does not tilt them. GeckoLib 5.5.8 adds rotation and place and multiplies scale, so a bone with no scale key keeps its size. The pose controller works only on the client's frames; the server builds it with classes that `RestartableAnimationController` named before.
- **Cost of the room test.** Measured: 668 reads for the half turn of a Triceratops, 364 for a quarter, 156 for 30 degrees; 2,010 for a half turn of a Brachiosaurus. An animal asks 1 to 3 times in one turn on the spot, and about every 9 ticks while it creeps through a turn. 100 half turns in one tick took 0.7 ms in my program, with no chunk access in it. In play that case is hard to reach: a herd gives out at most 10 new headings per tick. The kept answer is enough; no cap is needed.
- **Brachiosaurus and tight ground.** Right. It asked for 5.87 blocks, and side room is measured to 5.5, so it could never read open. With 5.0 (5.5 to leave tight ground) it reads open on a field, and the herd keeps 1.0 block of gap, as "The herd model", point 6, says. No F2.1 test rests on the old answer: the only Brachiosaurus herds of the tests (`SpeciesSpeedGameTests.herdOfThree`) stand 6 blocks apart, and no test asks its tight ground.
- **Hooks.** Task 9: `blockFilter()` with `forget()` on a growth step, `setJumping`, the filter in `isStraightWayFree` and `rollsIntoDanger`, the launch. Task 10: no `box()`, the own box in `TightGround`, the second argument of the threshold unchanged, guard and measure for a lone animal. Task 12: step 5, the roll-out while vanilla waits, `afterGuard`, `BendBrake`, `runUnderBlend`. All there.

## Lines of the task that I checked

- `TurnCircle`, the three numbers at the run, no cancelled turn in `setYRot`, one reader each (but finding 5): built.
- `TurnRoom`: both trunk boxes, 15 degrees, a box in a block now does not count, half size: built. The 0.05 blocks of tolerance are a named guess.
- `TurnGate`: 0.12, 15, 120, 0.1, the soft rule for swimmers and waders, before an edge as ruled: built.
- Edge ahead: given with the wanted position, looked ahead by the roll at the real speed: built.
- Step-turn: the intent under the walk floor, cleared after 5 ticks, a held animal still turns: built, but see finding 1.
- Tests: all named unit tests and GameTests are there, each GameTest has its function and its entry with an environment of its own. The narrow lane fails without the reverse with no wait: in the pause the animal would turn before x 10. The quarter circle fails for the Tyrannosaurus without the circle (radius 1.9). For the Velociraptor it passes either way, because its circle lies at its top rate.
- No edit outside the list, no removed test beside those of Tasks 10 and 12, no line in the ArchUnit store, no new package pair.

---

# Re-review 1 (after fix round 1; changed lines only)

Verdict: **findings 1 and 2 are closed. One new MUST FIX: a new required GameTest cannot pass.** Notes 4, 5 and 6 are done; note 3 lies with Task 12.

What I ran (scratch folder, plain javac 25): the common tree and all unit tests of the worktree compile unpatched. 43 tests pass: the changed and new classes of the task, `DinosaurFieldsTest`, and `ArchitectureTest` with the store unchanged. The real `DinoBodyRotationControl` on a Triceratops object in a server and client pair (yaw rounded and sent every 3 ticks, taken over in 3 steps, as in vanilla's sources). The shuffle simulation with the new rules of `TurnGate`. No GameTest, no client.

## New finding

### 7. MUST FIX: `aTurnOnTheSpotBeginsFromTheWayThatTheBodyFaces` fails at its first check
`G/TurnGameTests.java`: the animal looks 90 degrees to the side for 60 ticks, and then the body must be less than 130 degrees from the east. A look turns the body in short spells with 10 ticks between them. With vanilla's own `LookControl` and the mod's body control:

| Ticks of the look | Degrees left to the east (must be below 130) |
| --- | --- |
| 60 | 150 |
| 90 | 129 |
| 100 | 120 |
| 120 | 106 |

It does not depend on the genes: the head turns 2 degrees per tick for each animal. Fix: look for 120 ticks. The test then needs 165 ticks, and its limit is 200. The look part of `noSpeciesTurnsWithStillLegs` (at least 20 degrees in 60 ticks) passes with about 30.

## Finding 1: closed

| Case | Server | Client |
| --- | --- | --- |
| Turn of 179 from a stand | the body is at most 25 degrees behind the yaw, there at tick 31 | the same, about 3 ticks later |
| Turn after a look of 90 | goes on from 90, never back | never back |
| Walks off when 15 are left, or is sent away at yaw 80 | no jump | no jump |
| Sits down in the middle of a turn | the body goes on by 20 degrees in 10 ticks, then it is still | by 40 in 12 ticks |
| Lies or sleeps with its yaw 90 beside its body | still | still |
| Dies in the middle of a turn | as sitting; then its body goes to its head by 2 degrees, as before | the same |
| Swims, floating or moving | follows the yaw | follows the yaw |

One small rest: an animal that looked 90 degrees aside and then walks off at once along its body, with no turn. The client's yaw needs 3 ticks to come round, and a light animal moves meanwhile, so its drawn body goes back by up to 28 degrees and comes round again in about 10 ticks. Before this task it swung back all the way. No finding.

`turnFromBody()` acts only after 10 ticks with no call of `setYRot`. A walking animal gets one in each tick, so it is never touched; 10 ticks are enough for the body to catch up.

## Finding 2: closed

| Case | Starts of a reverse | Ticks to the end of the turn (before) |
| --- | --- | --- |
| Something solid at its back, each species | 0 | 19 (78 to 167) |
| The GameTest, 0.115 blocks behind a Triceratops | 1 | 30 |
| Free lane, 400 ticks | one after the other, each 60 ticks long, 0.9 to 2.1 blocks | backs on, as D1115 wants |

**Can "under 75 % of both limits" be wrong? Yes, in both directions, and both are cheap.**
- Blocked and not noticed: the way ends in the last quarter (45 ticks, for a Triceratops from about 0.9 blocks on). It costs one more start of 1 to 3 ticks. That one is short, so it is noticed.
- Not blocked for long, but judged so: a mate behind backs out too, and the animal touches it for one tick. It then turns where it is, in about 25 ticks and 0.15 blocks. The mark ends only at 0.25 blocks, so it does not back again, and its trunk goes through the wall of the lane. The body does not get stuck, because the box never turns. In a herd that backs out of a dead end this will be seen. NOTE, for Task 23 (one body at a time in a gap): the plan's rule for "no reverse possible" is the same turn.
- The limits of the config do no harm: with a short `max_ticks` or `max_blocks` a full reverse still reaches three quarters of one of the two.

## Other changed lines

- `endTurn()` for an animal with no point: right. One tick with no point between two reverses now brings the wait back. A path sets its point in each tick, so this meets only a walk that was given up.
- `DinoAnimator` reads `walkBlocksPerTick()`: the attribute is synced, so it holds on a client.
- The Brachiosaurus test fails without the limit in its open part, and without tight ground in its pen part.
- `TurnGameTests` counts the body now. The Fabric client scene `MotionClientGameTest` (281, 305, 416) times the body yaw: its numbers can change, as the report says (Task 30).
- The comment "Its box is 1.67 blocks wide" in the wall test is the trunk; the movement box is 1.45. The test still works: 0.115 blocks are free behind it.

---

# Re-review 2 (after fix round 2; changed lines only)

Verdict: **the kept turn is right and does what the ruling says. Two MUST FIX: its GameTest passes without it, and one way through the walls of a lane is still open (after a meal).** Finding 7 is closed (the look takes 120 ticks).

What I ran (scratch folder): the worktree compiles; 40 tests pass (`TurnGateTest`, `DinoBodyRotationControlTest`, the other pure classes, `DinosaurFieldsTest`, `ArchitectureTest` with the store unchanged). My simulation of the gate, the reverse, the step and the body, with walks and pauses, for the code of fix round 1 and of round 2. The builder's trace of the alcove (`t11-alcove.txt`). No GameTest, no client.

## New findings

### 8. MUST FIX (test only): `aTriceratopsThatPausesInALaneThreeWideBacksOutBeforeItTurns` never reaches the kept turn
`G/TurnGameTests.java`, `walkWithPausesTo` (walk of 200 ticks, pause of 40).

A reverse takes 60 ticks and its end one more, so the reverses start at the ticks 1, 62, 123, 184, 245 ... The fourth runs from 184 to 244 and covers the whole pause from 200 to 240. A running reverse has the tick for itself, so the gate never sees the pause, nor the point ahead at 215 to 225. By the second pause the animal is out of the lane. The code of round 1 gives the same run, start for start:

| Walk, pause | Round 1 turns at | Round 2 turns at | Ticks of a pause in which the kept turn counts |
| --- | --- | --- | --- |
| 200, 40 (the test) | 7.9 blocks, outside | 7.9 blocks, outside | 0 |
| 170, 40 | 3.2 blocks, between the walls | 8.4 blocks, outside | 34 |

(The lane ends 5.8 blocks behind the start.) Fix: a walk of 170 ticks. Then the test fails on the code of round 1 and passes on this one. The time of a reverse is `max_ticks`, so this does not depend on the genes.

### 9. MUST FIX, or a ruling: after a meal at the end of a lane the animal still turns through the walls
`S/TurnGate.java` `startReverse`; `E/Dinosaur.java` `endReverse`.

The walk away from food (`DEPARTURE`) starts the wait of 100 ticks. The next turn asks for a reverse of its own, and `isBackingOut` is not set, because that reverse was not the gate's. So it is refused, and the animal walks slowly through the turn between the walls. The builder's trace shows it, in the passage 3 wide with the adult Brachiosaurus: it backs away from the feeder from tick 320 to 375, and from 380 to 400 it turns by 160 degrees on the spot. At tick 390 its two trunk boxes lie 1.35 and 1.07 blocks deep in the walls.

The plan can be read both ways: the wait holds "for the departure from food". But D1115 and the "In game" line say that an animal backs out of a lane that is too narrow, and each meal or drink at the end of such a lane meets this. Smallest fix: the end of a `DEPARTURE` reverse counts as the end of a reverse of the gate, so a turn with no room goes on with no wait; the next departure from food keeps its wait.

A part of the same picture, a gap of the plan's rule for the room: a trunk box that is in a wall now does not count. A Brachiosaurus in a passage 3 wide has 0.17 blocks beside its trunk. Turned by 9 degrees, both boxes touch a wall, so nothing counts, and the gate reads "room" and turns it on the spot. No other species gets there in the middle of its narrowest lane. If both boxes are blocked now, the answer should be "no room".

## What the dispatch asked

- **No animal backs without a point.** A reverse starts only in `pass`, and only while the move control has a wanted position. `pause` starts nothing. One that runs goes on to its end after the walk ended, 60 ticks at most; it stops at once when the animal eats, drinks, sits or rests.
- **The kept turn ends in every case.** `lookBack` runs in each tick in which no operation has the body, with a point and without: after 100 ticks, 2 blocks away, or with room. It is not saved. The jump and the climb-out only delay the look.
- **It holds nothing back.** It only takes the wait away, and only when the gate wants a reverse anyway (no room, more than 120 degrees). A hunter with prey behind it, and an animal that was hurt from behind, get no reverse (`hasThreatBehind`), so they turn at once. No behaviour of flight exists yet. A journey that starts in this time takes the lane like each other walk.
- **The mark "something is behind me"** now outlives a pause, for 100 ticks or 0.25 blocks at most. If the mate behind has left meanwhile, the animal turns between the walls in place of backing. The same cost as in re-review 1.
- **A led animal** backs toward its holder and never into him (`entersAnimal`). When the holder walks on, the lead goes tight at about 6 blocks: vanilla then gives no new path, so no new reverse starts, and the lead pulls. During a running reverse the pull does nothing, for 60 ticks at most. It does not lock.
- **Shuffle through a pause, simulated again** (walks of 30, pauses of 20): 0.1 blocks behind it 1 start for each species I ran; 1.0 block behind a Triceratops 2 starts.
- **Lanes, simulated:** walks of 150 to 249 ticks, pauses of 1 to 90, a lane 12 long, Triceratops, Tyrannosaurus and Brachiosaurus: 473 of 714 runs turned between the walls with round 1, 0 of 714 now.
- **`turnsOnPurpose()`:** right. The verdict stays "reverse" while the reverse runs, and a pause sets it back. An animal that turns without end before an edge keeps its path, but the walk behaviour ends it after 150 to 249 ticks.
- **The alcove.** The fixture changes only the first direction, and all checks stay. Eating asks for the distance of the body and a free way, not for the direction (`EatFromMeatFeeder.reaches`), so an animal that came tail first eats. It then walks out head first, because no departure starts from food behind it.

---

# Re-review 3 (after fix round 3; changed lines only)

Verdict: **no MUST FIX. Findings 8 and 9 are closed.** Two notes; one names a GameTest to look at first in the next run.

What I ran (scratch folder): the worktree compiles; 39 tests pass (`TurnGateTest`, `TurnRoomTest`, `MoveOperationTest`, `DinosaurFieldsTest`, `ArchitectureTest` with the store unchanged). My simulation again, also with a step back from food before the walk. The real `TurnRoom` of rounds 2 and 3 beside one wall. No GameTest, no client. The game run g2b (03:23 to 03:30) had the code of round 2: all required turn tests passed there on both loaders.

## Closed

- **The pause test (8).** With walks of 170 ticks the code of round 1 turns at 3.2 blocks, between the walls, with the body 150 degrees round. So the test fails there, by its trunk check and by the place of the turn. The code of now turns at 8.4 blocks, outside, and the kept turn counts in 34 ticks of the pauses.
- **After a meal (9).**

  | Goal behind, 100 ticks of wait from the departure | Starts of a reverse | Turns |
  | --- | --- | --- |
  | Rule of round 2 | 0 | at once, between the walls |
  | Rule of now | 7 or 8 | outside the lane |
  | Now, something solid 0, 0.1 or 1.0 block behind | 0, 1, 2 | where it stands, no shuffle |

  A second departure still waits: `endReverse` starts the wait as before, and only the gate takes it away, and only when it wants a reverse. One rare way past it: the gate has taken the wait away and its reverse was refused; then a new meal within 100 ticks may end with a step back. No harm.
- **`HerdMoveControl.request`.** It tells the gate of each reverse that runs, and `startReverse` marks its own after `tryStart`, so the order is right. Nothing else asks for a reverse while one runs: `tryStart` refuses that before. An animal that never backed has the mark "not own", which only takes away a wait that it does not have.
- **`TurnRoom`: both boxes in a wall is "no room".** It fits the answers round it: beside one wall an adult Triceratops 0.07 to 0.5 blocks away already got "no room", and only the one that touched the wall got "room". An animal partly in a wall gets free. With 120 degrees or less it walks through the turn. With more it backs, tested by its movement box and not by its trunk. When that is not free, it turns where it is. It cannot back for ever: a reverse needs a goal behind, and each step brings it nearer.

## Notes

### 10. NOTE: look first at `aTriceratopsLeavingAFeederInAFourWidePenBacksUntilItIsClearThenWalksOff`
`G/ReverseGameTests.java` 88 (F2.1). A path takes the animal along the row 1 block from the side wall of this pen, not along the middle, and there it has no room to turn. Until now it turned in the wait after the departure. Now it backs on, up to about 12 blocks to the open end, 1.1 blocks in 61 ticks. The test ends when the animal is 2 blocks from the end of its last reverse, and each new reverse starts that way again. Its limit is 1,200 ticks. I have not simulated its strolls, so this is a warning and not a finding. If it runs out of time, the behaviour is what D1115 asks for, and the last check of the test must change: "it comes 2 blocks away from its food".

### 11. NOTE for Task 24
A reverse goes straight back along the body. A look turns the body of a standing animal, so one that looked aside in a lane backs on a slant until its box touches the side wall. Then it counts as blocked and turns there. A Triceratops on its path row has 0.28 blocks beside it: 15 degrees aside is 1 block of way. Meals do not do this: the meal at a feeder is too short, and a drinking animal does not look. The newcomer look of Task 24 will.

### The line in the report
"An animal along one wall turns as before" is not right for a Triceratops or a Brachiosaurus that touches the wall: both boxes lie in it then. It backs now. The code needs no change.
