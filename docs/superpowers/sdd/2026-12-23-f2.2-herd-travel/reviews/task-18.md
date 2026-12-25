# Review of Task 18: herd bodies and spacing (round 1)

Reviewed: the frozen tree `t18/run1` against a231f6c9: `LevelBodies`, `HerdBodies`, `HerdSpacing`, `HerdSteering`, `BodyGuard`, `HerdMoveControl`, `CrowdRelief`, `TightGround`, `ContextSteering`, `BodyFit`, `HerdBodyGameTests`, the changed GameTests and the unit tests. At 05:37 UTC the first four, `BodyGuard` and `BodyFit` were the same in the worktree and in `run2`.

Verdict: three MUST FIX, all small. The snapshot, the grid, the capsules and the water rule are built as the task says.

What I ran: javac 25 (`jc.sh` on run1) and three small programs with the real classes (`/tmp/claude-0/s/710832795560/scratchpad/r18/sim`). No game. GameTest results are from the controller's logs `fast/t18a`, `t18m`, `t18b`.

## Findings

### 1. MUST FIX: the guard stops an animal for a body that comes up behind it
`S/LevelBodies.java` 422 to 428 (`blockerAt`), used by `S/BodyGuard.java` 422. This is the builder's own rule 1 ("the guard counts how the mate ahead moves on"). Unmet line: "A walker slows for and waits behind only a body inside its view"; herd model, point 7: "the body behind does the waiting for the body in front".

The look ahead subtracts the other body's move, on every side. A body behind that walks faster and goes first makes the look come out nearer than now, so the animal in front gets speed 0 and its velocity is cut to a fifth. The one behind counts it as standing, stops too, and both start again. At a231f6c9 the guard counted every body as standing, so walking away from a body was never stopped.

Probe, `blockerAt` with the real classes, adult Gallimimus at the journey pace (0.088), a mate of lower rank number right behind it, not in view:

| Pace behind | Held when the gap between the trunks is |
| --- | --- |
| 0.12, 0.15 | 1.05 (free at 1.5) |
| 0.198 (catch-up) | 1.05 and 1.5 (free at 2.0) |
| 0.25 | 1.05, 1.5 and 2.0 (free at 2.5) |

A simple straight-line simulation of 400 ticks (my own speed model, not the game's): 13 held ticks in 12 separate stops. A Triceratops of another herd that comes from behind, 1.5 or 2 blocks to the side, does the same to a Gallimimus (11 and 14 stops).

Steered animals also have the masks. An animal on a path has only the guard: a leader on its journey, a walk to water or food.

Smallest fix: hold only when the walker's own step alone also crowds the body where it stands now, and the look with the move crowds too. The follower in a tight slot stays free (the second test frees it), and a body behind never holds (the first test frees it). Test: the pair above, `blockerAt` of the front one is null.

### 2. MUST FIX: after a journey the herd grazes with the row step of that journey
`S/LevelBodies.java` 571 to 575 (`freeTo` reads `DinoGroup.pitchOf` in every state). Unmet line: the tight measure is for "gap, corridor, forest, urgent trip"; in open ground the chest stays behind the tail tip.

`endJourney` does not drop the layout (`DinoGroup` 376; only a new order, a member that leaves or a new leader does), so `pitchOf` keeps its last value while the herd grazes. The branch for "a walker with no slot" is reached only before the herd's first journey.

Probe with the real `DinoGroup`, two Gallimimus in line, state GRAZE:

| Last journey | Ground now | `pitchOf` | Closes up to |
| --- | --- | --- | --- |
| none | open | NaN | 4.18 (right) |
| ended in a narrow place | open | 2.80 | 2.80: the chest 1.38 blocks into the tail |
| in open ground | corridor | 4.18 | 4.18: held at the tail tip, not at the trunk |

For two Brachiosaurus the step is 6.65 in place of 10.59. It lasts until the next journey.

Smallest fix: use the laid pitch only while the herd travels, else NaN, as `memberDanger` in `HerdSteering` asks the state. Test: the second row of the table.

### 3. MUST FIX: the wading GameTest cannot fail for a follower that takes a path, and never looks at the slot
`G/HerdBodyGameTests.java` 218 to 225. The Javadoc says "it takes no path of its own". That `helper.fail` stands inside `thenWaitUntil`, and vanilla's `GameTestSequence.tickAndContinue` swallows it and asks again in the next tick. A follower that wades for 21 ticks, sticks at the far bank and is led out by a fallback path passes, as soon as the path is over and x is above 30. The name says "to its slot"; the test ends at x 30, with the leader on its way to 48.

The broken copy (`Footing.DRY`) is caught, so the masks are covered; the way out of the water is not.

Smallest fix: the path check in `helper.onEachTick`, and at the end the distance to the slot (`DinoGroup.blocksFromSlot`).

### Notes

- NOTE, `S/LevelBodies.java` 193, 210, 361, 450, 568, `S/HerdSpacing.java` 326: more objects per tick than the report says. Each walking member makes two `Body` records per tick (`bodyOf`, then `moving`), and each question makes one or more `Trunk` records, the guard one per body in reach. The old loops made none ("no allocation per tick that the task does not name"). The compiler may remove some; nobody measured it. Name it in the report, or let `bodyOf` take the speed.
- NOTE, `S/CrowdRelief.java` 507 to 570: the leader of any herd now gets a resting animal of another herd up, also a heavier one (`answersMakeWay` asks only "by a leader"). The task does not say it, and the report does not list it among its rules. For the controller to rule.
- NOTE, `S/LevelBodies.java` 410, 506, 533: the guard and the unstack search a smaller radius than "the reaches plus 10 ticks of travel". The report says so. No body that matters is missed.
- NOTE, `G/HerdBodyGameTests.java` `PairWatch.check`: an overlap is `spare < -leastGap` with a fixed 1.0, but `spareGapOf` takes off only 0.5 when one of the two rests or stands in tight ground. Then trunks may overlap by up to 0.5 unseen. In the open track that needs a resting or tight animal.
- NOTE, the report: it has no lines of `HerdGameTests` and `DinoGroupTest` for Task 19, no word on the 3 runs alone of `threeMembers...`, and does not name that the last look before a step (`HerdSteering.isOpenAtGuard`) no longer asks for ground and hazards at the exact place (`hasRoomExactly` in place of `canStandExactly`). The GameTest of its rule 7 (`aHerdPathToAGoalAboveTheGround...`) is not in run1; it is in run2.

## The three known points: my view of the cause

- `aHerdOfThreeTriceratops...` at tick 22: the start of the scene. The two followers stand 4 blocks apart along z and spawn with yaw 0, so they face along z: 4 - 2.00 - 1.35 = 0.65 blocks between the trunks, under the 1.0 from the first tick (the old circle needed 2.45). The unstack starts at tick 10 and must turn first. Moving the start places is right here and does not weaken the test; run2's (6, 3) is near the slots (5.88 and 2.2).
- `theLeaderOfEachOfTwoMixedHerds...`: probably the scene too, read and not measured. The follower at (8, 6) starts 8 blocks beside the way of its leader (z 14), with the held Gallimimus between. With two followers both must be close (75 %), so the leader slows for its own late member, which is right. The test's text "its own herd behind it" was not true. It passes in run2 with other places. Finding 1 can add to the delay.
- `threeMembersOnOneBlock...` passes with one parting direction for all: the second animal stops when it is clear of the first, and the third goes on until it is clear of the second, so they part in one line within the time. The test asks only for room. The angle check of run2 closes that. Still open: nobody ran it with the unstack switched off. The followers also walk to graze spots of their own, which may part them without it.

## Checked and in order

- Snapshot: once per tick, 8-block cells, kept arrays, speed from the snapshot before, weak level keys, no level and no entity in a value. 15,000 random searches against a plain loop: no body missed, none twice.
- Capsules: 60,000 random pairs against sampled moves: `closestGapTo` agrees, and so does `freeAhead` in the 7,053 cases with a body on the way. Side by side 1.8 and 1.3, in line 2.63, Brachiosaurus 6.55.
- `trunkGap`, `spareGapOf`, `hardMinimum` for the three readers beside a line, `yields` (rank; between herds the lighter, then the higher entity id), the masks all round, the view for the slow-down.
- A fallback path passes only mates of the own herd. The chest rule in travel, for both pitches.
- Spine danger: 5 headings, 2 cells each, through the filter. Water: WADE for masks, guard and side room; DRY for graze spots, rest spots and graze moves; SWIM only when told. One stand cache per answer.
- `HerdBodies` as one herd's part, the three static members kept, the caller map, the counters (all bodies compared, once per question).
- Spacing width: `ClearanceBox`, `spacingBoxWidth`, `hardMinimumOf`, `yielding`, `nearestHeading` and `yawOf` have no reader left. `relativePos` is gone from both places in `SpeciesSpeedGameTests`.
- Every test that Step 1 names exists. Removed unit tests are the ones that the task names. No line in `archunit-store`, no new package pair.
- Broken copy (t18m): the two-herd tests, the Brachiosaurus file and the water test go red.

# Re-review (run4 against run1, changed lines only, 2026-12-24)

Verdict: the three old MUST FIX are closed. Three new MUST FIX, all small. No game; javac and small programs with the classes of run4 (`r18/sim`). When I ended, t18f (47 of 47 required) and t18g1 (7 of 7) were green, with 3 and 2 optional herd tests red; t18g2 and t18h were not out. The required tests do not show finding 1.

## The old points

| Point | State |
| --- | --- |
| 1, the body behind | Closed. The same simulation: 0 held ticks in all five cases (12 to 15 before in three of them). The test has the three speeds |
| 2, the row step after a journey | Closed. `freeTo` asks for TRAVEL; the test fails without that |
| 3, the wading test | Closed. The path check is in `onEachTick`, the slot is measured, NaN does not pass |
| Ruling: own leader only | Built (`CrowdRelief` 342). No test asks a resting animal of another herd |
| Ruling: overlap from the trunk gap | Built (`trunkGapOf`) |
| Ruling: hazards at the exact place | Open, finding 3 |
| Start places | Right. The two that face each other were chest to chest, now 2.0 apart |
| Mixed herds, only the 0.6 of the wait | Right: 0.6 is `WAIT_SLOW_SPEED`, and a leader that counts both herds still shows it |
| `threeMembers...` | Better: no graze spot, and the log t18d shows it red with the unstack off |

## Findings

### 1. MUST FIX: an unstack can now go on without end
`S/CrowdRelief.java` 439 to 441. Ticks with `WALK_SLOWER` do not count, and nothing limits them. The direction "straight away" depends on the way that the body faces, because another mate comes into reach as the trunk swings. So the pick can flip between two headings: the body turns to one, then to the other, the guard holds it, and each tick is a turning tick. The heading is never "stop", so the next way out is not tried either. While it lasts, the walk to the graze spot or slot has no turn.

Simulation: one animal too near to standing mates at random places, 1,600 ticks, the real `away`, `inside`, `crowderOn`, `pick` and `blockerAt`; my own copy of the tick order and of the speed. Unstacks that ran over 400 ticks without a break:

| | 2 mates | 4 mates | with the rules of run1 |
| --- | --- | --- | --- |
| Gallimimus | 15 of 1,245 | 33 of 1,816 | 0 |
| Triceratops | 35 of 1,565 | 113 of 2,085 | 0 |
| Brachiosaurus | 65 of 1,693 | 186 of 2,204 | 0 |

Smallest fix: leave out at most 22 turning ticks per unstack (a half turn). In the same simulation: 0 without end, and as many animals get out as before.

### 2. MUST FIX: the new seventh question counts as body tests
`S/LevelBodies.java` 485 (`turnBlocker` ends with `endQuestion`). Unmet lines: "every other query counts nothing there" and "A body test has one meaning before and after this task" (the six questions). The numbers of Tasks 28 and 29 would not compare with the baseline. Fix: take the bodies off the stack there without the count.

### 3. MUST FIX (your ruling): the proof beside lava does not hold
`S/HerdSteering.java` 732, report "Points of the review". The report says that `canStand` asks "at the same place". It asks at the place rounded to a quarter block, so the body can stand up to 1/8 block nearer.

Simulation of a steered body beside lava or fire at the height of its feet: the box gets 0.117 blocks into it for a Triceratops, 0.110 Dilophosaurus, 0.071 Brachiosaurus, 0.041 Gallimimus; the Velociraptor and the Tyrannosaurus stay out. Touching is enough to burn. A pool level with the ground does no harm: its surface is under the feet.

With the exact look back, the Triceratops was in it for 3,034 ticks in place of 26,587 (of 1.2 million), so the guard's rounding has a part too. Fix: ask for lava and fire only at the exact place, in the last look and in the guard. Not for water and fences: that would bring back the stop on a strip as wide as the body (Task 10, re-review 3).

Correction of my first review: this change is Task 10's (fix round 4), not Task 18's. Its owner may be the one to fix it.

### Notes

- NOTE, `S/BodyGuard.java` 457 to 461: the turn is not held for an animal that turns on the spot (`STEP_TURN`: tight ground, or before an edge). Its speed is 0, so `guard` returns before `holdTurn`. By the reaches, a Triceratops 0.5 beside a mate that turns by 90 degrees then has its chest 0.78 inside the mate's trunk. It was so before. For the controller to rule.
- NOTE, `turnBlocker` counts a mate that walks on ahead as standing, unlike `blockerAt`. In my simulated files of 4 to 8 animals round bends of 45, 90 and 135 degrees it never held a turn, so I see no harm for steered animals.
- NOTE, the report is older than run4. It does not name the held turn, the seventh question, the new places and the new check of the mixed-herd test, or the small herd area of `threeMembers...`.

# Re-review (run8 against run4, changed lines only, 2026-12-24)

Verdict: the three MUST FIX of run4 are closed. Two new MUST FIX, both from the turn rule between two herds, both small. No game; javac and small programs with the classes of run8 (`r18/sim`: `Closed`, `Tie`, `Cost`, `SimOut`). The tick order and the speed in them are my own copy. No result of t18r8, t18broken8a or 8b was out.

## The points of run4

| Point | State |
| --- | --- |
| 1, the unstack without end | Closed (`isUnstackOver`, at most 22 turning ticks). Simulation: none over 400 ticks |
| 2, the counter | Closed. The look at the turn on a path counts nothing |
| 3, fire and lava at the exact place | Closed, in the last look and in the guard. The GameTest goes red with the rule off (07:02 run) |

## Findings

### 1. MUST FIX: an animal that is asked to step aside for another herd often cannot, and it never tries the other side
`S/LevelBodies.java` 381, `S/CrowdRelief.java` 290 (`requestSideStepOutOf`) and 536. Unmet line: "Two herds that meet step aside for each other".

A long trunk that stands across or beside the walker has room to go one way only: the other way starts with a turn through the walker, and that is closed now. The side step always aims at the side on which the animal's middle lies. If that is the closed side, it stops after 10 ticks with no heading, is asked again after 10 more, and aims at the same side again.

Simulation: a walker stands held, the animal in its way starts at a random place and one of the 12 headings, 1,200 starts each. Share that is still in the way after 400 ticks:

| Walker, asked animal | Without the turn rule | run8 | run8, other side after "no heading" |
| --- | --- | --- | --- |
| Gallimimus, Gallimimus | 0.8 % | 2.6 % | 2.6 % |
| Gallimimus, Triceratops | 0 % | 17.6 % | 1.8 % |
| Gallimimus, Brachiosaurus | 6.8 % | 33.1 % | 6.6 % |
| Triceratops, Triceratops | 0 % | 20.1 % | 2.5 % |
| Brachiosaurus, Brachiosaurus | 0 % | 29.7 % | 4.0 % |

In game: the leader stands before a grazing Triceratops of another herd until that one walks off by itself, or until the 600 ticks of a held leader are over and the journey ends.

The rule itself is right: without it the trunks went 0.2 to 0.9 into each other in the same starts. Smallest fix: when a side step ends with no heading, the next one goes to the other side, as `wayOut` does for the unstack. The column on the right is that fix.

### 2. MUST FIX: for a half turn the rule can look at the wrong side
`S/HerdSpacing.java` 480 (`closestGapOnTurn`). A turn of exactly 180 degrees has no short side; rounding decides it. The rule works it out from sine and cosine in double, the game from `Mth.atan2` in float.

`Tie` compares the two for a body that has landed on one of the 12 headings and turns to the opposite one: they differ in 31 % of the cases. From yaw 90 to yaw -90 it is every time, and that is the turn of the head-on scene. The way through the other animal then counts as free, and the free way as closed. The next look, 2 ticks later, sees the true side, so it never goes deep: the least gap in the simulation is 0.94 in place of 1.00, and about 2 in 100 more animals stay stuck. With both on the same side it is 1.00 in all rows, and with finding 1 fixed too, 0.3 to 5 % stay in the way.

This can turn the required head-on test red now and then. Smallest fix: from about 179 degrees on, test both sides and close the heading when one of them is under.

## Your three questions

- **Every heading closed.** Beside one standing animal of another herd: practically never (0.1 %), but no heading that is good enough to walk in 12 % (Triceratops) and 16 to 18 % (Brachiosaurus) of random poses, 2 % for a Gallimimus. Between two or three: all 12 closed in 7 to 40 % (one herd: 0 to 1.2 %). It then yields and asks after 10 ticks; a follower gets a path after 160 ticks, and on a path only the guard holds. So nobody stays for ever, except by finding 1.
- **Cost.** In one herd: nothing, `turnCrowds` is not called. Two mixed herds of 50, all evaluations of a tick (50), on this loaded machine (load 31): +1.0 ms with Gallimimus 1.8 to 2.8 apart, +2.2 ms with Triceratops 3 apart, +0.1 ms at the open pitch. No block read and no body test comes from the turn. The fire look reads the cells under the box, uncached, once per tick in the guard and once per evaluation: 1 to 4 for a Gallimimus, up to 16 for a Brachiosaurus.
- **Within one herd.** The turn rule, the 0.05 and the 10 ticks hold only between two herds. What does change there is that the steering looks at least 0.6 ahead. That is good: in my unstack simulation the animals that never get out fall from 14 to 4 of 376 (Gallimimus, 2 mates) and from 171 to 63 of 670 (Triceratops, 4 mates).

### Notes

- NOTE, clean-up before the commit: a search for "DIAG" misses helpers. `HerdMoveControl.diag` (public), `CrowdRelief.diag`, `BodyGuard.diagHold` with its block, and `diagOf` in `HerdGameTests`. The first two stand between a Javadoc and its method.
- NOTE, the report: "How the costs grow" says nothing of the turn poses and of the fire reads.
- `setInFile` is set back at the end of following and at each change of the way; only the gaps read it. In order.

# Re-review (run9p against run8, last, 2026-12-24)

**Verdict: 1 MUST FIX, 4 NOTEs.** My two must-fix of run8 are closed. The new rule can make two leaders of long species wait for each other until the 600 ticks end the journey.

I read the code and ran small programs with the run9p classes. I ran no game. `S` is `.../ai/behavior/social`.

## Finding

### 1. MUST FIX: two long animals of two herds that both walk a path can hold each other
`S/LevelBodies.java` 491 (`endsTooNear`) together with `S/CrowdRelief.java` 652 (`clear`) and 339 (`lateral >= clear`). Unmet line: "Two herds that meet step aside for each other".

How it fails:
1. Two leaders meet. The one that yields is asked and steps aside. Its step ends when its **middle** is `clear` of the line (2.6 blocks for two Triceratops).
2. It wants to turn back to its own path. The end of that turn is too near to the other animal, so the new rule holds it. It stands there askew.
3. The other leader is held by its **trunk**, which still reaches into the way. It asks again, but the asked one counts as clear by its middle, so `requestSideStepOutOf` returns false. Nothing changes any more.

With the rule of run8 the yielder turned and walked on, so step 2 did not last.

Simulation of two leaders on crossing or opposite paths, 400 starts per cell. It gives the share that is not past each other after 600 ticks. The range is over how far ahead on its path the animal aims (1.5 to 12 blocks), because the result depends on it:

| Pair | Paths | run8 rule | run9p | run9p, `clear` measured by the trunk |
| --- | --- | --- | --- | --- |
| Triceratops, Triceratops | opposite, up to 20 degrees off | 0 to 0.3 % | 11 to 100 % | 0 % |
| Triceratops, Brachiosaurus | same | 0 to 0.3 % | 15 to 100 % | 0 % |
| Brachiosaurus, Brachiosaurus | same | 0.5 to 1.3 % | 47 to 100 % | 0 % |
| Gallimimus, Triceratops | same | 0 % | 0 % | 0 % |
| Triceratops, Triceratops | opposite, up to 90 degrees off | 17 to 20 % | 61 to 82 % | 0 % |
| Brachiosaurus, Brachiosaurus | same | 25 to 27 % | 75 to 89 % | 0.8 to 1 % |
| Gallimimus, Triceratops | same | 8 % | 8 % | 0 % |

In a second set (800 starts per pair, aim 1.5) I looked at the pairs that were still stuck at tick 1,200: in 4,598 of 4,599 run9p cases the first animal was held while the other counted as clear by its middle.

Limits of the simulation: open ground, two animals, no members, and no new path when a walk ends after 150 to 249 ticks. Take the direction from it, not the exact share. No game run shows this case or rules it out: the scenes with two herds use Gallimimus and Triceratops only, the pair that the rule does not hurt.

Smallest fix: for a walker of another herd, measure `clear` by the asked animal's trunk, not by its half width. I used half the walker's width + the longer of the asked one's chest and hip reach + 1.55 (the gap of 1.05 and the margin of 0.5). The new rule can then stay as it is. This also removes the 8 to 27 % that run8 already had. Hold it with a unit test: a Triceratops whose middle is 2.7 beside the line and whose chest points at it must still be asked aside. One head-on run with two herds of Triceratops would show it in the game.

## Your four points

1. **Both must-fix are closed.** `CrowdRelief` 295 and 582: after "no heading" the closed side counts as no room for 60 ticks, and the sides take turns. In my program the asked animals still in the way after 400 ticks fall from 15.8 to 0.5 % (Triceratops for a Gallimimus), from 31.1 to 5.0 % (Brachiosaurus for a Gallimimus), from 17.4 to 0.3 % (two Triceratops) and from 27.6 to 2.3 % (two Brachiosaurus). `HerdSpacing` 488: from 179 degrees on both ways are tested.
2. **The new rule.** One leader before a sleeper: yes, it can be held until the 600 ticks, as the report says; the share rises little (Triceratops 20.1 to 21.4 %, Brachiosaurus 27.0 to 33.3 %). Two that wait for each other: yes, finding 1. Within one herd it does not act: line 492 asks for another herd, and a unit test goes red when I take that condition out.
3. **The 0.05 and the look-ahead** are right, and both are held: without the margin one unit test goes red, without the look of 0.6 ahead another one.
4. **No trace is left** in run9p or in the worktree. The new code follows `docs/java-best-practices.md`. No test became easier: the four unit test classes lost no line, and in the herd GameTests only trace code went. `HerdTravelGameTests` 466 runs the same asserts in the same tick, now inside `assertInFormation`.

**Broken copy 8a:** the unit tests do hold that rule. I broke ten things one at a time and ran the seven test classes. With only the end of a turn tested, two tests go red (`aTurnThatSweepsTheTrunkPastAnotherHerdIsMaskedAlsoWhenItsEndIsClear`, `aHalfTurnIsMaskedForABodyOnEitherSide`). Eight of the other nine also turn at least one test red; the ninth is in the notes (the 10 degrees).

## Notes

- NOTE, `G/HerdBodyGameTests.java` 515: the required one-spot scene can go red by chance. It was red in 1 of 9 copies of run9p (t18r9, t18p1, t18p2); head-on 0 of 18. It is no overlap: at the red place the trunks are 0.945 apart, and the test asks for 1.0. Nine copies are too few for a rate. The scene is a gate for every later task, so decide before the commit whether that is acceptable, and run more copies after finding 1.
- NOTE, `S/HerdSpacing.java` 57: no unit test holds the 10 degrees between the poses. With 90 degrees all 116 tests stay green.
- NOTE, the mixed-herd GameTest does not go red with its own fault (a herd's part that holds all herds). The report says so; `BandTest` of Task 19 holds it.
- NOTE, the report's "Limits between two herds" names only the animal that never leaves. Add the two leaders if finding 1 is not fixed.

# Re-review (run10.patch, the fix of `clear`, 2026-12-24)

**Verdict: 3 MUST FIX, 4 NOTEs. Do not commit run10.** The fix does what I asked for, and my must-fix of run9p is closed. The new scenes show a second way in which two leaders are held for good, and neither scene holds the fix.

I judged run10 only. run11 and run12 appeared while I worked; I say below what I saw of them, but I did not judge them. I ran small programs with the run10 classes, and no game. `S` and `G` as before.

## Findings

### 1. MUST FIX: two herds of Triceratops still end their journey in the middle
`S/LevelBodies.java` 436 (`blockerAt`), 488 and 491 (`turnBlocker`). Unmet line: "Two herds that meet step aside for each other".

In game, 3 of 6 copies of the new Triceratops scene are red: t18slog copy 2 ("the journey ended 20.4 blocks from its goal"), t18slog copy 3 (16.9 blocks), t18s1 copy 2 (0.22 under the minimum at tick 2,109, both herds still in the middle). The two of t18slog have one cause; t18s1 has no trace, so I do not know its cause.

What the log of t18slog shows, rebuilt with the real classes:
- A follower of the other herd stands antiparallel beside the leader, its middle 2.50 beside the line. The gap between the trunks is 1.050 and 1.054, so exactly what two herds keep.
- The leader is held over hundredths of a block. #149: its step would bring the gap from 1.050 to between 1.03 and 1.04. #65 is held at the start of a turn ("turn held true") by the rule of run9p. Both would stay over the minimum of 1.0.
- The follower cannot help. The turn rule closes 11 of its 12 headings beside #149 and 11 beside #65. #154 was asked 52 times, 51 of them ended with "no heading", and the sides took turns as they should.

So the longer step does not reach this case. My program shows the same: with three followers, 8 of 120 head-on starts of two Triceratops herds are stuck, 9 of 120 of two Brachiosaurus herds.

A small fix that I measured on a copy: the 0.05 is for choosing a heading, not for stopping. The masks keep 1.05, and `blockerAt` and `turnBlocker` hold only under 1.0 (`leastGap`). Both logged cases are then free, and the stuck starts fall from 8 to 2 and from 9 to 2 of 120. The price: more runs dip under 1.0 (Triceratops 23 of 120 in place of 7, the least gap 0.70 in place of 0.74). run12 takes another way, straight on along its own heading; by my rebuild that step is free in both logged cases.

### 2. MUST FIX: the Brachiosaurus scene never starts
`G/HerdBodyGameTests.java` 105 to 109. All six copies fail at tick 0: "the animals are not one herd". The leaders stand 28 blocks apart, inside the join reach (`S/JoinGroup.java` 76: 24 + 2 widths, from box to box), so the animals of the second herd join the first one. Two and two also fit the cap of five, so the herds could become one when they meet. It needs a longer distance and three animals each. run12 has both.

### 3. MUST FIX: neither scene would be red with run9p for the reason that it was written for
This is partly my mistake: I asked for a head-on scene. My program of last time gave a leader no new path when a walk ends. With a new path each 200 ticks, the head-on case ends by itself:

| Scene, 120 starts | run9p rule | run10 |
| --- | --- | --- |
| Two Triceratops herds with 3 followers, head-on | 6 stuck | 8 stuck |
| Two Brachiosaurus herds with 1 follower, head-on | 0 stuck | 0 stuck |

The old fault shows when the paths cross. From 20 degrees on (20, 30, 45, 60 and 90 tried, 8 starts each):

| Pair | run9p rule | run10 |
| --- | --- | --- |
| Triceratops, 3 followers each | 100 % stuck | 0 to 13 % |
| Brachiosaurus, 1 follower each | 100 % stuck | 0 % |

So let one of the two scenes cross at 45 degrees or more, and run it once with the old `clear` to see it red. The unit test `ofTwoLeadersThatMeetTheOneThatStandsAskewIsStillAskedAside` does hold the measure itself.

## Your four points

1. **The fix.** `clearOfOtherHerd` is right for every pair of the six species: at every yaw the trunks are at least 1.05 apart. In my own program, leaders alone, 100 starts per pair and any angle: all seven pairs 0 % stuck. With the rule of run9p it was 4 % (Gallimimus and Triceratops), 6 % (Gallimimus and Brachiosaurus), 13 % (Triceratops and T. rex), 12 % (two T. rex), 82 % (two Triceratops), 90 % (two Brachiosaurus), 96 % (Triceratops and Brachiosaurus). With one follower close behind each leader, 25 starts per pair: 0 % too. With three followers finding 1 appears.
2. **Wall, water, mates.** The longer step does not go into them. `sideRoom` ends at a wall and before water that is too deep to wade, the step goes no farther than that room, and the masks and the guard hold on the way for blocks and for all bodies, its own mates too. In my program the gaps between mates and the shares in a passage 8 and 12 blocks wide are about the same with both rules (its walls have no collision, so it says nothing about the last half block). Two Brachiosaurus do not pass each other in 8 blocks with either rule.
3. **The scenes:** findings 2 and 3. What they ask is right: both leaders at their goals, no pair under the minimum for more than 20 ticks, no overlap.
4. **The rest of the patch** is in order: `theLookAtATurnMissesNothingBetweenItsPoses` holds the 10 degrees, and the Javadoc names the reason.

## Notes

- NOTE, `S/HerdSpacing.java` 136: a species with no `spine` in its file has reach 0, so its own half width is left out. For a box 2.4 wide, `clear` is 1.2 less than before and the trunks can overlap by 0.15 there. All six species have a spine, so only a data pack meets this. `Math.max` with the half width closes it.
- NOTE, `S/CrowdRelief.java` 295: "the other side next" cannot work farther than 2.75 beside the line, because the room of the other side is measured up to 5.5 only (`BodyFit.MAX_SIDE_ROOM`). The new measure asks animals up to 5.8 beside it. My program has this limit in it and still gets 0 % for leaders alone.
- NOTE, `TrunkGapTest`: the name `theLookAtATurnMissesNothingBetweenItsPoses` says more than the test does. The near place lies exactly on a pose (130 degrees).
- NOTE: the worktree has the patch except the two registrations (`GameTestInit`, `ModGameTestProvider`), so there the new scenes do not run.

# Re-review (run12c against run10, 2026-12-24)

**Verdict: no MUST FIX in the code. 5 NOTEs, the first one needs a decision.** My three must-fix of run10 are closed. Before the commit, `GameTestInit` and `ModGameTestProvider` must register the two new scenes: the worktree has the code of run12c, but neither registration.

I read the patch and ran small programs with the classes of `clean12c`. I ran no game; the game results are those of t18w1, t18w2 and t18wold.

## Can rule 3 hold a leader for good where run10 let it go?

Yes, but rarely. I let a leader start a journey beside one standing animal of another herd, 1,500 starts per pair, 600 ticks:

| Leader beside | Never away: run10 | run12c without rule 3 | run12c | Overlaps: run10 | run12c |
| --- | --- | --- | --- | --- | --- |
| Brachiosaurus, sleeping Brachiosaurus | 26.3 % | 25.7 % | 26.5 % | 0.5 % | 0 |
| Brachiosaurus, sleeping Gallimimus | 20.5 % | 19.3 % | 19.8 % | 0.5 % | 0 |
| Triceratops, sleeping Triceratops | 21.1 % | 20.7 % | 20.7 % | 0 | 0 |
| Brachiosaurus, awake Gallimimus | 0 | 0 | 0.1 % (2 starts) | 0.5 % | 0 |

- **Beside a sleeper** rule 3 costs 0.5 to 0.8 points for a Brachiosaurus and nothing for the others. The straight-on rule gives about as much back. The rule does its work: no overlap is left.
- **Beside an awake animal** there is one small hole, NOTE 2.
- **In the meeting of two herds** rule 3 changes no result.
- **In game** one leader was held for more than 300 ticks at the start of a turn (t18w1, Brachiosaurus head-on, #36). I rebuilt the place: for the ways round the one to its goal the rule of run9p ("ends too near") holds that turn too. So rule 3 is not the cause.

## The rest

1. **Straight on (`S/BodyGuard.java` 479, `S/LevelBodies.java` 465).** Right. Both logged cases are free, the step is tested against all bodies, its own mates too, and the look at the blocks goes along the same heading. In game two herds of Triceratops are green in 9 of 9 copies (run12b and run12c); run10 had 3 of 6 red. My program shows little of it: 8 to 5, 17 to 16, 7 to 8 and 6 to 6 stuck of 120, in four sets of starts. What is left there are rings of followers that hold each other. The game gives such a follower a fallback path after 160 ticks, and my program does not, so those shares are too high.
2. **The turn that leaves (`S/LevelBodies.java` 513, 538).** Right, and the order after rule 3 too. NOTE 3.
3. **The crossing scene.** It asks what the plan wants, and it holds the fix: green in 6 of 6 copies with run12c, red in 3 of 3 with the old measure (t18wold).
4. **The other required scenes with run12c:** Gallimimus and Triceratops head-on 12 of 12, one spot 6 of 6, two Triceratops herds 6 of 6.
5. **Half width and test name:** done. No trace is left in `clean12c`.

## Notes

- **NOTE 1, for a decision:** two Brachiosaurus herds, 3 and 3, head-on on the track of 24 blocks are red in 4 of 6 copies with run12c, and that scene is out of the lists. Three copies are 0.05 to 0.06 under the minimum for more than 20 ticks. In the fourth a journey ended 18 blocks short: #36 was asked aside 95 times, and only its headings straight ahead were open. No trunks overlapped. The report names the scene as a limit, but says 1 of 3 and does not say that a journey ended. Task 21 ends such a hold after 600 ticks. I see it as a limit that can stay for a narrow place, but the scene was taken out and not fixed, so the choice should be made knowingly. A step straight ahead after both sides failed is no cure: in my program it made two Brachiosaurus herds worse (0 to 4 of 120).
- NOTE 2, `S/HerdSpacing.java` 137: rule 3 can hold a leader at an animal that already counts as clear. The chest of a walker that turns reaches farther than its half width: for a Brachiosaurus and a Gallimimus 3.08 + 1.23 = 4.31, and `clear` is 3.97. The same holds for a Brachiosaurus beside a Triceratops (5.08 and 4.74). In both stuck starts every ask was refused. Fix: `clear` is at least the longest reach of the walker plus that of the asked one.
- NOTE 3, `S/LevelBodies.java` 513: rule 2 acts within one herd too, and it lifts every hold, not only the one of a mate. The effect is small: with three Brachiosaurus of one herd the third one comes under 0.95 in 20.2 % in place of 16.6 % of such turns, and overlaps in 1.95 % in place of 1.73 %. The logged case needs it only when the animal that is left is of another herd.
- NOTE 4, unit tests: three things can break with all 123 tests green. The call in `BodyGuard` (only the scenes hold it), the order of rule 2 and rule 3, and that rule 3 does not act within one herd.
- NOTE 5, the report: "5 of 120 head-on" depends on the set of starts. With starts that are almost exactly head-on it is 16 of 120 (run10: 17).

# Review of the group 5 part (g5n.patch and g5c.patch, 2026-12-24)

**Verdict: 2 MUST FIX, 4 NOTEs.** The six changes are right as designed, and together they help a lot in a grazing herd. One of them can send the whole herd on a trip, and a required scene is red in one copy for a cause that nobody knows yet.

I read the code and ran my own programs with the classes of `g5c_run`. I ran no game. Lines are those of `t18/g5c_run`.

## Findings

### 1. MUST FIX: a grazing leader that steps aside near the edge of its area starts a drag journey
`S/HerdLeading.java` 1108, triggered by rule 2 (`S/CrowdRelief.java` 709) and made more likely by rule 3 (`S/HerdSpacing.java` 137).

A grazing leader counts as dragged when it is more than 2 blocks outside the area, has no walk target, and moves at least 0.03 blocks in a tick (`JourneyPolicy.dragStarts`). A side step is such a move: it has no walk target, and it goes 0.05 blocks a tick. `free` leaves out a passenger, but not a leader that steps aside. So the herd leaves its spots and follows an urgent journey, because one member went to drink.

Computed for a leader at a random place in its area, share of the honoured asks that end as a drag:

| Herd | With the trunk measure | With the half widths |
| --- | --- | --- |
| Gallimimus, 5 or 12 | 0.6 to 0.9 % | 0 |
| Triceratops, 5 | 2.7 % | 0.4 % |
| Brachiosaurus, 4 | 5.6 % | 1.2 % |

It follows from the code; no log shows it yet. A leader that steps aside for another herd has had the same fault since group 4. Smallest fix: `free` is false while the leader steps aside (`HerdMoveControl.sideStepping()`), with a unit test or one line in a scene. The file belongs to Task 21.

### 2. MUST FIX: the required crossing scene is red in 1 of 3 copies, cause unknown
`G/HerdBodyGameTests.java`, `twoBrachiosaurusHerdsWhoseWaysCrossBothGetToTheirGoals`, t18g5c copy 3: two trunks 0.51 under the minimum for more than 20 ticks, tick 1,302. With run12c it was 6 of 6 green, with g5n 1 of 1.

I cannot say that g5c does it: the tree also holds the rest of group 5, and 1 of 3 against 0 of 7 can be chance. Rule 4 is not the cause: no animal stood aside between the start of that copy and its failure. In my program the scene stays clean (0 of 120 under the minimum). It needs a run with a line per tick, and copies of the joint tree without g5c beside copies with it.

## Your questions

All numbers are from a new program: one grazing herd (12 Gallimimus, 6 Triceratops or 5 Brachiosaurus), 1, 3 or 4 members on paths through it, 30 starts per row, 1,500 ticks. It has the asks, the steps and a fallback path after 160 ticks. It has no pushing by vanilla and no unstack, so read the direction, not the exact share.

| Herd, walkers | Held 600 ticks or more: before | with g5c | Ticks with a pair under 0.95: before | with g5c |
| --- | --- | --- | --- | --- |
| Gallimimus, 1 | 50 % | 0 | 142 | 25 |
| Gallimimus, 3 | 34 % | 1.1 % | 159 | 68 |
| Triceratops, 1 | 77 % | 0 | 323 | 44 |
| Triceratops, 3 | 36 % | 2.2 % | 105 | 85 |
| Brachiosaurus, 1 | 80 % | 0 | 300 | 125 |
| Brachiosaurus, 3 | 54 % | 5.6 % | 254 | 169 |

- **Can a mate that waits aside block a third one?** Hardly: 0 to 3 ticks per run in these rows, at most 7 in all my rows. It wants to go nowhere while it stands, so anybody may ask it, and it answers 60 ticks after the last ask.
- **Can two wait for each other?** No. An animal that stands aside does not want to move, so the other one's wait ends in the next tick (`hasPassed`). The log shows such pairs ending after 1 tick (#200 and #191).
- **The wider step (3).** Not into walls or deep water: the step ends where `sideRoom` ends, and the masks hold all bodies. It can end in water that the animal wades, as before, but up to 1.9 blocks farther out. Alone it does not always help: with three Triceratops walkers the ticks under 0.95 go from 105 to 131. With rule 4 on top they fall in every open-ground row but two (four Triceratops through the leader: 283 to 292; four Brachiosaurus: 105 to 441, where 75 % never left before).
- **Rule 1, does an animal end inside a mate more often?** Not that I can see. The ladder starts a path only for an animal that blocks hold, not for one behind a mate, and the path has the exits of every fallback path. One difference: its goal can be a moving slot in travel, where the follower's own ask takes a fixed trail point. The four-journeys scene speaks for the rule, but 2 of 36 against 0 of 48 can be chance.
- **A leader that several members ask in turn.** With four members through it, it steps aside 2 to 3 times and is off its place 19 to 25 % of that time. It answers at most once in 60 ticks, sooner only after a step that found no way. It still grazes.
- **Rule 5** closes the hole: 2 of 1,500 starts fall to 0, and the other pairs do not change. **Rule 6** is right.
- **Meetings of two herds** do not change with rules 3, 4 and 5 (four set-ups of 120 starts, the same results).

## Notes

- NOTE, unit tests: I broke 14 things one at a time, and 8 stay green. Two tests are not red for the reason in their name:
  - `aMemberOnItsOwnPathIsHeldByItsLeaderBesideIt` (`LevelBodiesTest` 411) asks for 1.6 under the new measure, but the old one is 1.8, so it passes with both. A place 2.2 beside the line would tell them apart (1.8 and 2.63).
  - `aMemberOnAHerdPathIsNotHeldByTheLeaderThatItHolds` (399) tests `blockerAt`, which did not change. It stays green without the change in `StuckLadder`.
  - Also held by no unit test: that anybody stands aside at all, its 60 ticks, its end by an urgent journey, that it is for mates only, and the two calls in `makeWay`.
- NOTE, `G/HerdBodyGameTests.java` 338: the water scene has a new form (past the leader by tick 200, the walk target set again). It is green in 6 of 6 copies, but only the old form was shown red. Run it once with the leader never asked. No scene shows rule 4 either.
- NOTE, `S/CrowdRelief.java` 595: a leader that is asked while it eats or drinks waits until it is done and then steps aside for a member that is long gone. Mates did that before. Harmless.
- NOTE, optional scenes in t18g5c: `smallLeaderMovesKeepGraze` 6 of 6 and `grazingHerdHoldsHardMinimum` 2 of 2 are red by the time limit. That tree has an older form of `HerdGameTests` than Task 19's trees, so they say nothing about this patch.

# Review of g5d.patch, heading.patch and glide3.patch (2026-12-24)

**Verdict: no MUST FIX, 4 NOTEs.** By code and small programs. The game runs of g5d and heading (t18h, t18hb, t18cw, t18co, t29H) were not done when I wrote this. The red crossing scene of my last review is not answered by these patches; t18cw and t18co have to say it.

## g5d.patch

**It closes my must-fix.** A grazing leader that steps aside, unstacks or rolls out starts no drag any more. The wider form is right: after its goal is gone an animal rolls on for 5 ticks (8 to speed up), 9 (14) or 20 (30), and the narrow form would have started the drag there.

**Can a real drag be missed?** `movesItself` reads the speed that the animal asks of itself, not its real motion.

| What moves the leader | Found? |
| --- | --- |
| A push by a player or a mob, a piston, a boat that shoves it | Yes: it stands, so its own speed is 0 |
| A ride in a boat | Left out before too (`isPassenger`) |
| A lead | Yes, in each tick: a leashed leader never counts as moving itself |
| A lead taken off while it still moves | At most 20 ticks later, when its own roll-out is over |
| A push during its own side step | Later: after at most 40 ticks of the step and the roll-out |
| A current, while it swims | **No**, as long as it drifts the way it faces: NOTE 1 |

**Are the tests red for their own reason?**
- `LevelBodiesTest` 411 (`aMateThatStandsAskewIsAskedAsideAlsoWhereItsMiddleIsClear`): yes. With the half width for mates it is the one test of 94 that goes red.
- The three new scenes, by reading: yes. `g5d_broken` has four faults at once, and each scene can meet only its own: no wait aside (60 ticks set to 0), the drag, the ladder path without an owner, and for the water scene a leader that is never asked. The run has to confirm it.

## heading.patch

**Does a member stand for long?** No, in no shipped herd. A refused member asks again in each tick, each of the others takes one evaluation per cadence, and there is a place for all. In my own program with the game's order of asking a stand lasts at most 1 tick (12 to 20, 50 and 100 animals) or 2 ticks (22 and 24). The stand depends on the budget only and on no other animal, so no two can hold each other by it.

**How often?** With single waits at most 0.2 % of the ticks of the worst member. When the whole herd stops every 50 ticks: 2 to 5.5 % for a band of 12 to 24.

**Speed step of Task 12:** not broken. One tick of standing is one braking step: a Gallimimus goes on at 80 % of its walk, a Triceratops at 89 %, a Brachiosaurus at 95 %, and each is back at its walk 2 ticks later. The most common case is a start from rest, where nothing brakes.

**Does it count toward "stuck"?** The other way round: NOTE 2.

## glide3.patch

The measure still finds the old fault. With the floor gone from the move control (redA) the slow leader and the slow follower are red, and the grazing scene is red in 2 of 6 copies by the new check of the wanted speed. With both floors gone and the new check left out (redB) the span measure alone finds it in 2 copies: "a member glides at 0.018". Leaving out the ticks of starting and stopping is right, because Task 12 makes them slower than the floor on purpose. The grazing scene alone finds redA by chance only; the two other scenes hold it.

## Notes

- NOTE 1, `S/HerdLeading.java` (`movesItself`): a swimmer's own speed is its real motion along its heading (`SpeedStep.followBody`). So a current that carries a grazing leader out of its area starts no journey. After 100 ticks outside, the area moves to the leader, and the herd comes after it. No fix needed; a line in the report.
- NOTE 2, `S/HerdSteering.java`, the new branch: `this.waiting = true` does more than stand. One such tick starts the follower's stuck window afresh (`ProgressMonitor.update`, 40 to 120 ticks), and it makes `wantsToMove` false, so a mate that stands aside for this member stops waiting at once (`HerdSpacing.hasPassed`, new in g5c). Both are rare. Leave the line out: a member that waited keeps `waiting` from before, and one that walked goes on as a walker.
- NOTE 3, `S/HerdSteering.java`, `isTooOld`: 3 ticks is fixed, but the cadence grows with the band. A band of more than 40 animals would stand in 18 % of its ticks (45 animals) or 31 % (60) for ever. No shipped species has one (Gallimimus: 24 in a band at most), a data pack can. Compare with the larger of 3 and the cadence.
- NOTE 4, `HeadingAgeTest` runs its own loop, so it does not hold the new branch in `moveToward`. The strip scene of Task 29 does: it was red with headings of 5 to 19 ticks (t29d).

# Review of g5g.patch and the ring rule (t18/g5f_final against t18/base_final, 2026-12-24)

**Verdict: 2 MUST FIX, both in `S/HoldRing.java` and small. g5g is right.** 5 NOTEs.

Reviewed: `g5f_final`. Its main classes differ from `ring3_run` only in log lines, so t18V counts for it. The GameTest class also differs in the scene of the grazing leader; that form comes from g5g and is in the base too. `base_final` and `g5b` are the same. No DIAG line is left. I ran small programs and the unit tests (93 of 93), no game.

## Findings

### 1. MUST FIX: not one animal goes back, but several at once
`S/HoldRing.java` 101 to 106. The class Javadoc and the plan say that one animal of the ring goes back.

While an animal walks backward, `HerdMoveControl.tick` returns early and does not tick its `HoldRing`. So it still counts as held and still, and the ring looks closed to the next one. That one now has the fewest tries, so it goes too.

- **Scenario, from the log of t18V:** `g118 #2 of [#2x0, #3x0]`, and 19 ticks later, while #2 still walks back, `g137 #3 of [#3x0, #2x1]`. It is so in all 6 copies: #2 and #3 both go back, 0.9 to 1.1 blocks each. In copies 5 and 6 a second ring forms after that, and two go back again.
- **Same tick:** with entity ids 20 apart, all animals of a ring start in one tick (my program: ids 1, 21, 41, 61, all at tick 19).

Nothing breaks by it: each step tests the gap behind, so two that go back do not walk into each other. But two that stand nose to nose both leave, both come back, and can meet again.

Fix: in `next`, an animal with a running move operation (`control.moveOperation() != NONE`) ends the question. In my program of two Triceratops herds head-on (60 starts) that halves the walks back from 62 to 30, and the stuck starts do not rise (5 to 4; without the rule 8). In three other set-ups the stuck starts are the same.

### 2. MUST FIX: an animal on a lead keeps its ring closed for good
`S/HoldRing.java` 102. `whoGoesBack` can choose an animal on a lead. It then returns before `tries++`, so it stays the one with the fewest tries, and no other animal is ever chosen.

**Scenario:** a player ties a follower to a fence post inside the pen. The herd still steers it (`FollowFormation.canFollow` does not ask for a lead), so mates hold it and it holds them. If it has the lowest id of the ring, nobody goes back for as long as the ring stands (my program: no start in 400 ticks). Fix: leave animals on a lead out of the choice.

## g5g: does a mate now stand too long?

There is one caller, `CrowdRelief.standsAside`, and each wait ends after 60 ticks at the latest.

- **Walker gone or in no herd:** `bodyOf` is null, the wait ends at once. **Dead:** at the latest when its body is gone, or after 60 ticks.
- **Asleep, or arrived before the mate:** the mate stands the full 60 ticks, once. A sleeper asks nobody again.
- **Two that stand aside for each other:** before, that ended in the next tick; now it takes up to 60 ticks. It cannot last longer.
- In my program of a grazing herd the mates stand 7 to 10 % longer with three walkers, and no other number changes.

## The ring rule, your list

| Case | Result |
| --- | --- |
| Two herds | Works, that is the logged ring. The gap behind counts for both herds |
| A leader in the ring | Can be chosen. Its path stays, and it walks on after the step |
| A sleeper | Nobody holds it, so the question ends there after 40 ticks at most. No ring, as before |
| A young with no herd | Is in no snapshot, so it holds nobody. Behind the animal, `entersAnimal` stops the step |
| Ledge, deep water, fence, lava | Stopped by the tests of Task 11 in each step: support under the whole box, danger and deep water in each column, free blocks |
| Another animal | Stopped by `entersAnimal`, and by the least gap to every herd animal |
| Holder gone or dead | `resolve` gives null, no ring |
| `max_blocks` = 0 | Nobody goes back, nothing else changes |
| Cost for 100 animals | One distance each per tick; about 5 looks per tick when all are held, 9 lookups by id each. No block read |

The game proof holds: 6 of 6 green, and 4 of 4 red when nobody goes back.

## Notes

- NOTE, `S/HoldRing.java` 96: an animal whose ring is not ticked (it fights, so spacing is off) keeps its last holder for ever. It can be chosen and never looks, so its ring stays closed until it leaves. Ask in `isHeldStill` also for `now - heldTick <= PAUSE_TICKS`.
- NOTE, `S/HerdMoveControl.java`, `holder()`: it reads `yieldBlocker` without `herdSteering.isActive()`, which `makeWay` asks for. On a path of the stuck ladder that value can be old.
- NOTE, `HoldRingTest` holds who is in a ring and the way back. It does not hold the choice: fewest tries, one at a time, the lead. Both findings pass all its tests.
- NOTE, `S/HoldRing.java` 127: a stream in the tick path. It runs only when a ring is found; a loop would follow the rule in `docs/java-best-practices.md`.
- NOTE, with `max_blocks` = 0 the debug line says "has no room behind it" every 20 ticks. That is not the reason.

# Re-review of the ring rule (new t18/g5f.patch against g5b, 2026-12-24)

**MUST FIX: none.** Both findings on `HoldRing.java` are closed. Line numbers are those of the patched files; `S/` is the social package.

Run by me on a copy of the classes of `t18/ring4_run` (it differs from the patch in log lines only): `HoldRingTest` 10 of 10, `LevelBodiesTest` 45, `HerdSpacingTest` 21, `TrunkGapTest` 21, and a small program that ticks rings of four with the real `Held`, `ringFrom` and `whoGoesBack` (the walk back and the world are mine). The rest is read, not run.

| Question | Answer |
| --- | --- |
| One goes at a time | Yes. `request` sets the move operation in the same call, so an animal that looks later in the same tick sees it and its question ends. My program: at most 1 at once, also when all four look in the same tick, in both orders. |
| Nobody on a lead is chosen | Yes. `whoGoesBack` skips it and the next one goes; with all on a lead nobody goes. |
| Vanilla's `JUMPING` or `MOVE_TO` | Plays no part. The question reads `moveOperation()` (climb out, jump, reverse), not vanilla's `operation`. A held animal with a plain `MOVE_TO` counts as held and still, so its ring is found. |
| A ring closed for ever by an operation that makes no way | No, for the two reasons below. |

1. The guard cannot hold an operation: `HerdMoveControl.tick` returns before `walk` while one runs. Each one ends by a count that goes on without any way made: jump, the places of its plan (`JumpFlight.nextStep`); climb out, 10 ticks (`ClimbOut.MAX_TICKS`); reverse, `max_ticks` (60, at most 200), or sooner when a step or the gap behind is not free.
2. An animal whose control does not tick, so that its operation would stay, is not held either: its holder counts for 40 ticks only.

A walk back that ends after less than half a block leaves the animal still, with one try more, so the next one goes. With an operation that never ends my program does stay closed; that is why the counts matter, and a new `MoveOperation` needs one too.

Game proof when I wrote this: only copy 1 of `fast/t18W` had a log. It is green (7 of 7), with 12 starts and none while another of the same ring walked back. No animal on a lead is in that scene.

## Notes

- NOTE, `S/HoldRing.java` 110: the way counts height too. A held animal that hops on the spot (vanilla jumps when the next place is higher than its step) moves more than half a block with each hop, so it never counts as still and its ring stays closed. I found no path that brings this about: the path places I know of are within the step, and two-block jumps are a `MoveOperation`. The level distance alone would rule it out.
- NOTE: in a ring of two with one on a lead and no room behind the other, nobody can go. The ring rule does not open that one.
- Closed from the last review: the old holder of an animal that fights, `isActive()` in `holder()`, the stream in the tick path, the missing tests of the choice.

# Review of the turn rule (t18/turn.patch, turn_final against base_g6, 2026-12-24)

Line numbers are those of `t18/turn_final`; `S/` is the social package. **MUST FIX: 1.**

## MUST FIX

**The rule also holds for the step back in single file, which has to make room.** `S/HerdSteering.java` 612 exempts only `overriding()`, so an unstack or a side step. The step back (`S/TravelFollow.java` 309 to 320) goes through `steerTo`, so its turn away from the mate is closed too.

How it fails: the mate in the opening has no way because of this animal, and this animal has no way back because of the mates beside and behind it. `headway.rest` keeps it from asking for a path, so the two stand until `Turn.waits` gives the mate up or the mate's own yield times out, after 160 ticks each. The mate then takes a fallback path through the file. That is the deadlock for which the step back was made.

In my program (tight ground, ten animals, 300 mates per species that the turn rule leaves with no way because of one behind them), the mate still has no way after 160 ticks:

| Species | No turn rule | Turn rule | Turn rule, but not for the step back |
| --- | --- | --- | --- |
| Gallimimus | 36 % | 50 % | 40 % |
| Triceratops | 5 % | 69 % | 20 % |
| Brachiosaurus | 1 % | 68 % | 13 % |

Fix: let the step back say that it makes room, so that `looksAtTurns` is false for it as well. This is a model, not the game: real spacing classes, my own steering loop, and cases picked because the rule closes them. No game scene has a file of a long species.

## The five questions

1. **Can it close every way for good?** Every way yes, for good no. With 1.05 blocks to each mate all 12 headings are closed for 20 % of Gallimimus, 61 % of Triceratops and 69 % of Brachiosaurus (0 % before). At the travel slots in open ground and in one lane nothing changes.
   - Who opens it: the make-way ask after 20 ticks, the ring rule after 100, the fallback path after about 170 (160 of waiting, then 10 blocked).
   - The wait counts as held for the ring rule and the ask, because `yieldBlocker` names the mate. `StuckLadder` stays off (`waitsBehindMate`), as for each yield.
   - A leader is never asked: `FollowFormation` 137 leaves it out of the steering, and its side step is exempt. So `HELD_LEADER_TICKS` is touched only through mates in its way, and those step aside without the rule.
   - In my program of a herd that sets off out of such a stand every animal got away. The mean time went from 161 to 163 ticks for Gallimimus, 189 to 316 for Triceratops, 213 to 356 for Brachiosaurus.
2. **Whom does it reach?** Only an animal that the follower steers. Not a path walker, not one that fights (`HerdSpacing.applies`), not a young or its companion (they walk by `WALK_TARGET` and are no members). A member that swims while it is steered: yes, and rightly, its trunk turns the same way. A path walker still swings into mates, so the rule does not end all such pairs.
3. **Bends.** `TurnGate` and `BendBrake` look at blocks only, and nothing contradicts them. A mate right behind never closed a bend of 90 degrees in 18 poses for Gallimimus and Triceratops. The one ahead, already round the corner, closed the last 30 degrees for a Gallimimus at a gap of exactly 0.5; at 0.6 all is open.
4. **Cost.** 12 headings for one of 100 animals at open slots: Gallimimus 21 us before and 2 us more, Triceratops 20 and 30 more, Brachiosaurus 22 and 33 more. With about 31 evaluations per tick (the strip of 100) that is under 0.1 ms per tick for Gallimimus and about 1 ms for the long ones. These body tests are not in the counter, so the budget scene does not show them.
5. **Tests.** With `mateInTurn` answering null, two of the three tests in `LevelBodiesTest` are red. The third (the turn away) stays green then, and is red when the "nearer than now" part goes: it holds the other side. The new test in `SteeringShiftTest` is red without the rule and red without the exception. No unit test holds `HerdSteering` 612: with `looksAtTurns` always true or always false both classes stay green.

## The jam in the corridor 2 wide (`fast/t29Con/log1`)

- That tree has no turn rule, so the turn rule did not start it.
- The ring rule hardly can. It needs a circle of holders, and a file is a chain. An animal on a fallback path is held by no mate of its herd, so 70 of the 77 were in no ring. A step back needs a free place behind, so in a closed file nobody goes. I cannot show it from the log: that line is written only with the debug visuals on.
- What differs in the log: in the jammed run nobody steered before the corridor (0.01 evaluations per tick for 105 ticks; 33.8 for 434 ticks in the run that went through). Then came 251 partial and 1243 refused searches (45 and 1 in the other). It looks like a late start in which many asked for a path at once. That is a lead, not a proof.
- The turn rule can feed such a jam at the mouth, by the finding above: a stand of 160 ticks there ends in a fallback path into the file. My rough model of a mouth with a bend gave 9.6 and 11.8 herd paths a run for 24 Gallimimus, 14.8 and 14.8 for 10 Triceratops; in both variants some animals never got through, so it proves little.

The strip of 100 with the turn rule had not ended in `fast/g6T` when I wrote this. Compare it, at least three runs, before the commit.

## Notes

- NOTE, `S/CrowdRelief.java` 731: a mate that closes only the turn is asked to clear the line of the heading, and `clearOfTurn` counts for another herd only. One that is clear of the line already refuses, and the walker stands until its fallback path.
- NOTE, your numbers hold: 12 of 12 against 6 of 12, median 647 (12 journeys) against 595 (only the 10 that arrived, so the price is a little smaller than it looks). Pairs too near for over 20 ticks also fell in the small pen, 9 to 2.
- NOTE, `fast/g6T/log1`: `smallleadermoveskeepgraze` is red with the rule in the tree. It was red in many runs without it, and the animal stood 0.1 blocks from its spot, so I do not lay it to this patch.

# Review of onspot.patch and the new turn.patch (2026-12-24, trees t18/onspot and g6v)

**MUST FIX: none.** Line numbers are those of `t18/onspot`; `S/` is the social package.

## turn.patch: the finding is closed

`S/TravelFollow.java` 315 now calls `stepBackTo`, and `crowderOn` leaves out the look at the turn while `makesRoom()` holds: step back, side step or unstack. Each `steerTo` ends the step back, and the follower steers anew in each tick, so the flag does not stay on. `SteeringShiftTest` holds all three states (walk, step back, side step). I ran `LevelBodiesTest` (48), `SteeringShiftTest` (3), `HerdSpacingTest` (21), `TrunkGapTest` (21) and `HoldRingTest` (11) on the `out_onspot` classes: all green.

## onspot.patch: the cause is right

`fast/t18spotc/log1`: animal 357 stands at 35.48, 14.04 and turns from yaw 333 to 441 with no guard. The spare room goes from 0.26 at t746 to -0.33 at t762. Then the guard holds it there.

## Can an animal stand for good at its old heading?

Not for good. The hold sets `guardBlocker`, so each exit of a normal hold between two herds counts for it too:

| Case | What happens |
| --- | --- |
| Two herds, each holds the other's turn | The one that goes first asks after 10 ticks (`askAfterTicks`), also one on a path. Then the ring rule after 100 ticks |
| At rest, looks at a newcomer | Not reached: `holdTurn` needs a wanted place, and `NewcomerLook.turnTo` has its own look at the room |
| Before a jump | On a path, so it can be held. `PathFollow` gives the jump up after 20 ticks and plans anew |
| Jump, step back, climb out | Not reached: a move operation returns before the guard |
| Hunt | Not reached while it has an attack target (`HerdSpacing.applies`) |
| Leader at the start of a journey | Reached. It counts as held, so the journey ends after 1200 ticks at most (`HELD_LEADER_TICKS`) |
| Way out of the stuck ladder (turns on the spot) | Reached. The run ends after 120 ticks |
| A steered animal | Hardly: its steering closes such a heading for another herd already |

In my program two leaders of two herds stand 1.05 to 2 blocks apart, turn on the spot and walk off (600 pairs per row, real spacing classes, my own loop):

| Pair | Not away in 1200 ticks, before and now | Runs under a gap of 0.9, before and now |
| --- | --- | --- |
| Gallimimus, Gallimimus | 0 %, 0 % | 22 %, 5 % |
| Triceratops, Triceratops | 1.8 %, 0.5 % | 29 %, 11 % |
| Brachiosaurus, Triceratops | 3.0 %, 1.5 % | 43 %, 15 % |
| Brachiosaurus, Brachiosaurus | 8.5 %, 3.8 % | 65 %, 21 % |

## Notes

- NOTE: beside an animal of another herd that lies, nobody can be asked, and there is no ring. Without a new path my walker then stood for 1200 ticks more often than before: Gallimimus 21.9 to 22.1 %, Triceratops 25.1 to 26.8 %, Brachiosaurus 35.2 to 45.1 %. In the game the walk or the journey ends and begins anew, so it is a wait of up to a minute. It is the price of not turning through a sleeper.
- NOTE: the new scene is red without the look, 4 of 4 (`fast/t18onspot_broken`, 0.32 too near at tick 18). The run with it (`fast/t18onspot_run`) had no result when I wrote this. Wait for it.
- NOTE: mates of the own herd still count for no turn on the spot, as the patch says. A path walker can go on swinging into them.

# Review of crowd.patch and fix4.patch (candidate g6x, 2026-12-24)

Line numbers are those of `g6x`; `S/` is the social package. The code of both patches is right. **MUST FIX: 1, and it is the patch file, not the code. SHOULD: 2.**

## MUST FIX

**`t18/fix4.patch` (15:15) holds no change.** It adds 11 files that end in `.rej` and touches no source file: it was made from a tree in which the patch did not apply. Applied to the worktree, A1 to A5 are missing and the reject files get committed. `g6x` itself has the changes (I checked `StuckLadder`, `StuckDetector`, `HerdMoveControl` and the test list). Make the patch again from `g6w` or `base_g6x` against `g6x`; `t18/fix4_on_crowd3.patch` has the real content.

## SHOULD

**1. The first rung now begins for a Brachiosaurus that nothing holds.** `S/StuckLadder.java` 260 to 268 and `S/StuckDetector.java` 22: an animal that tries and makes less than 2 blocks in 60 ticks is stuck. A turn in open ground (`WALK_SLOWER`) counts as trying. A Brachiosaurus takes 30 ticks to its full pace and walks about 0.09 blocks per tick, so a turn and a start use up the window. Before A1 its steering point never counted, so nobody saw this.

*From play:* a herd of five grazes in the open and its leader sets off to the side. One follower turns, picks up speed, and after 60 ticks is taken for stuck. It gets a herd fallback path, and on such a path it walks through the bodies of its herd.

My program feeds the real `StuckDetector` with steered followers in open ground, 40 herds per row. No block is near, so each hit is a false one:

| Members taken for stuck | As in g6x | A turn counts as a wait | Longer window | Both |
| --- | --- | --- | --- | --- |
| Brachiosaurus, sets off from open slots | 9 % | 1 % | 3 % | 1 % |
| Brachiosaurus, file behind a leader that stops and goes | 33 % | 7 % | 5 % | 0 % |
| Brachiosaurus, dense stand sets off | 3 % | 0 % | 1 % | 0 % |
| Triceratops, dense stand sets off | 2 % | 0 % | not run | not run |
| Triceratops, the other two | 0 % | 0 % | not run | not run |

Never a second rung in this table, so nobody is set to another place. *Fix:* let `doing()` say WAITS while the gate's verdict is `WALK_SLOWER`, and give the detector the window of `ProgressMonitor.windowTicks`, which already grows for slow species. It is a model with my own steering loop. In the game run `fast/g6X`, not ended at 15:30, one steered Triceratops at a point 3.12 blocks away started the ladder (`log3`, #283), which only A1 makes possible; I do not know whether a block held it. Read the `[rung]` lines with "leader false, steered true" of the wide species before the merge.

**2. Nothing in the game proves crowd.patch in its present form.** The 16 of 16 (`t18jamroom`), the poke and the 40 scenes ran with a `CrowdRelief` that had two more changes, since taken out, and another form of the room test. In a corridor 2 wide both forms give the same answer for a Gallimimus (0.8 wide: at most 1.0 to 1.2 of room, 1.3 needed), so I expect the cure to hold. The new scene does not help yet: with the old code it was green in `t18crowd_old`, and again in `t18corr2_old` (the same scene with log lines). *From play:* if one of the changes that were taken out did the work, the file of twenty stands still in the corridor again, and no test says so. *Fix:* run the 16 copies of the strip of 20 and the trail scene (2 of 8 red in `t18crowd_run`) on `g6x`, and make the scene red with the old code.

## Can the ladder of a wide animal start while it waits rightly?

| Wait | Answer |
| --- | --- |
| Turn gate: turn on the spot, backing out | No. `turnsOnPurpose`; and while it waits for a mate the tick ends before the ladder |
| Turn in open ground | **Yes**, SHOULD 1 |
| Slot comes up, easing in, single file, gap turn | No. Speed 0 is `isWaiting`; `waitsAtGap` is `isBusy` |
| Yield, also after 160 ticks | No. `isWaiting`, then `yieldTimedOut` |
| Held by an animal, make-way, standing aside | No. `guard.blocker()`; standing aside is speed 0 |
| Side step, unstack | No. `overriding` |
| Step back of the ring rule | No. A move operation has the tick |

## The rest of fix4

- A2 and A3 are right. After `dropAsk` the next look reports progress and leaves the ladder.
- A4: the reason is good. An animal that waits with its reverse does stand because of a mate, the wait ends after 200 ticks, and the one reader only gives the next leg another heading. The comment says a little too much: it counts as held only if the guard's last answer was an animal.
- A5: gone, no caller left.
- `StuckLadderTest` (9), `StuckDetectorTest` (10) and `PathAskTest` (5) are green on the classes of `t18/out_fix4d`, whose four changed classes are those of `g6x`.

## Notes

- NOTE, `S/CrowdRelief.java` 473: the room is measured with the width of the asked animal for both. A Brachiosaurus grown to 0.63 (1.5 wide) in a corridor 4 wide says that an adult (2.37) can pass; it cannot (2.4 blocks between the middles needed, 2.1 there), so the old stand of 60 ticks comes back there. I found no such case for a Gallimimus or a Triceratops.
- NOTE, correction to my last two reviews: my programs let Triceratops and Brachiosaurus turn at 6 and 4 degrees per tick; the species files give 10. I ran the main ones again and no verdict changes. Step back with the turn rule: 65 % and 68 % (without the rule 2 %, exempt 15 %). Two Brachiosaurus leaders that turn on the spot: 8.3 to 6.3 % not away, not 3.8 %. Setting off from a dense stand: still about 1.8 times as long.
