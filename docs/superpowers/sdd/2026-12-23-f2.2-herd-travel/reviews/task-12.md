# Review of Task 12: speed step, brake before a bend, leg rate, gait limit (round 1)

Reviewed: the uncommitted change of the task (`SpeedStep`, `BendBrake`, `RunGait`, `MovementGait`, `RestartableAnimationController`, `SpeedGameTests`, their unit tests) and how Task 11 calls it, as the files were at about 02:15 UTC. Short names as in the brief (`S`, `P`, `E`, `G`).

Verdict: three MUST FIX. The classes follow the rule text. No way of moving was found on which an animal does not come to rest, and the rule of F2.1 at an edge or a hazard holds.

**What the numbers are.** I compiled the common tree in scratch with plain javac 25; the 96 unit tests of the seven classes that I ran pass. The numbers below come from a simulation of mine, not from the game. It uses the real `SpeedStep`, `BendBrake`, `TurnCircle`, `TurnGate`, `TurnEasing` and `MovementGait`. The path follower, vanilla's physics (friction, collisions, and the 0.003 below which vanilla clears a motion) and the order of the tick are my copy. "Before" is the same simulation with the old `TurnBrake`, no step and no circle. No GameTest was run.

## Findings

### 1. MUST FIX: two of the new GameTests fail for the slow species
`G/SpeedGameTests.java` 147 (`whenItsGoalIsReachedNoSpeciesStopsInOneTick`, 1.1 steps) and 168 (`noSpeciesStartsInOneTick`, 1.25 steps).

Cause: vanilla sets each part of a motion below 0.003 to 0 at the start of a tick (`LivingEntity.aiStep`, 3040 to 3047). So at the start and at the end of a slow walk the real step jumps by about 0.003 in one tick, whatever `SpeedStep` asks for. One step of the Brachiosaurus is only 0.0022 up and 0.0033 down.

| | Largest rise in a tick | Allowed | Largest fall in a tick | Allowed |
| --- | --- | --- | --- | --- |
| Brachiosaurus | 0.0040 | 0.0027 | 0.0042 | 0.0036 |
| Triceratops | 0.0048 | 0.0044 | 0.0054 | 0.0059 |

The other four species pass, and so do the other five tests in the simulation. One of them is at its limit: the Gallimimus needs 8 ticks to its walk, and 5 to 8 are allowed. The game is fine here; only the limits are wrong.

Smallest fix: add vanilla's 0.003 to both limits, as a named constant. The tests keep their teeth: a stop by friction alone loses 0.0127 at the slowest walk (Brachiosaurus limit then 0.0066), and a start in one tick gains 0.03 or more.

### 2. MUST FIX: a hunting Tyrannosaurus runs into the fence at a pen corner
Unmet line: "A running Tyrannosaurus slows before a corner and does not slide into the wall" (and audit 873). The formula of the rule text is built as written; it does not give this result with a wall on the outer side only.

How it fails: the prey runs along a fence round the corner of a pen, the inside of the pen is open. `PathFollow.runStraight` moves the next place past the corner (up to 4 blocks), so `BendBrake.speedLimit` never sees the bend. `tightGround` is false, because one side is open. The body swings wide and meets the fence at 0.30 blocks per tick, on 20 of 20 starts, and slides for 4 ticks. Before: 0 of 20. Velociraptor and Dilophosaurus: 0 of 20.

The GameTest cannot see it: its animal has no target, and its lane is tight ground (there 0 touches, with and without a target).

Smallest fix: in `PathFollow.rollsIntoDanger` (472 to 493, Task 11 owns the file) a place where the box does not fit counts as a danger too: one `BlockReads.isFreeFor` for each step that it reads already, with the box raised by the step height of the animal, so that a step up is no wall. `TurnGate` then turns the animal on the spot, as before an edge. In the simulation: 0 of 20. The block reads are not named by the task, so the controller must allow them. Add the pen corner with a target as a GameTest.

### 3. MUST FIX (a line narrowed without a word): the feet of the light species slide in a start to a run
Unmet line: "the distance that the body covers in one leg cycle stays within 15 % ... from the third moving tick on, in a start and in a stop". `MovementGaitTest` 454 to 465 judges walks only, and 473 skips the ticks on which the legs still stand. The report names neither.

| From rest, third tick on | Over 15 % | Slide | Before the task |
| --- | --- | --- | --- |
| Walk, all six species | 0 ticks | 0.01 blocks | 0.35 to 1.8 |
| Run, Gallimimus | 8 ticks, worst 193 % | 2.0 blocks | 4.2 |
| Run, Velociraptor | 9 ticks, worst 155 % | 1.3 blocks | 4.3 |
| Run, the other four | 0 to 2 ticks | 0.03 to 0.24 blocks | 2.0 to 2.8 |

Cause: the walk clip is held for `HOLD_TICKS` = 8 (`MovementGait` 66) with its rate capped at 2.0 (75), and the animal runs at up to three times that speed by then. In play the Velociraptor does this at the start of each hunt. A Gallimimus runs only to catch up (pace 1.2): 7 ticks over, 0.5 blocks. In a stop a few of the last ticks are over 15 % too, but the slide there is below 0.1 blocks at the pace 1.2.

Smallest fix: `HOLD_TICKS` 8 to 6. The task allows a change of the hold as long as it stays above the 5 blend ticks. That gives 1.5 and 0.8 blocks. The rest cannot be met while the gait pick stays, so it goes to the controller as a named limit and into scene 1 of Task 30. State the walks-only scope in the test and the report.

## The two points that the builder names

**(1) A Triceratops that swings about 290 degrees to a goal 3 or 4 blocks to its side: not an unmet line, and no circle.** The 290 degrees leave out `TurnGate` and add up turns to both sides. With the gate, at its full run, it turns at most 183 degrees to one side: it overshoots by 1.6 blocks, comes back and straightens, a hook of about 3 seconds. In play it does not even do that: only a hunt uses the run pace on a path (`Dinosaur.runModifier` has one caller for walks, the attack target). At the catch-up pace of a herd (1.2) it turns 114 to 157 degrees in all, as before. "Does not circle it" holds; "one curve" holds for the goal at 45 degrees (127 to 140 degrees, 1.08 times the straight line).
Smallest fix, if the lead wants one: let `runStraight` serve every animal and not only a hunter (one condition in `PathFollow.followThePath`). Then each goal beside the body takes one curve (at most 181 degrees). It costs up to 4 lane tests per walking animal and tick, so not without a ruling.

**(2) A running Tyrannosaurus that slides along a fence at a bend of 45 degrees in open ground: true for the class, not seen in play.** Without a target it touches on 20 of 20 starts, for 6 ticks (before: 1 tick), when the path runs in the cells right beside the fence. With one free cell between, no species touches. But a Tyrannosaurus runs only in a hunt, and there `runStraight` takes the 45 degrees with no touch (0 of 20). The report misses the case that does count: 90 degrees, finding 2.

## Notes

- **Slant way (old).** A path that goes one step straight and one step slant slows small runners a lot in open ground: Gallimimus 0.14 of 0.20 at the pace 1.2, before 0.13. The straight run for all would end this too. In tight ground the 15 degrees of `TurnGate` make species up to 1 block wide stand at each such place, so the comment at `BendBrake` 216 to 218 ("walks straight on there") is not true for them. For Task 11.
- **Still legs in a slow start.** The legs of a Tyrannosaurus, Triceratops and Brachiosaurus begin after 5, 7 and 10 ticks; the body moves 0.05 to 0.08 blocks before that. This comes from the gait pick, which stays. The report says "from the first tick of a walk".
- **After a jump** the step keeps the speed of the flight: `followBody` runs in the last flight tick, before the landing clears the motion. With no path left the animal walks on for about 0.5 blocks. `mayRollOn` guards edges. Fix: call `followBody` once more when an operation ends (`HerdMoveControl.afterOperationMove`).
- **Drinking and eating** do not end the roll-out; the task names only sitting and lying. An animal that starts to drink while it still rolls can slide by up to 0.8 blocks (Tyrannosaurus) under the drink clip. For scene 1 of Task 30.
- `RestartableAnimationController` 449: while a leg clip eases in, `AnimationPoint.createFor` makes new index arrays for each bone in each frame. Only for the 5 ticks of a start. `createNext` would reuse them, but its search backward at the loop is not reliable.
- No test covers `SpeedStep.mayRollOn` (edge, hazard, home of a hatchling). The task asks for none; the edge tests of `PathTurnGameTests` go through it.

## The ruling on `RestartableAnimationController`, against GeckoLib 5.5.8 (jar decompiled)

- `AnimationTimeline.createAnimationPoint` gives the time 0 in a transition stage, so GeckoLib does hold the first frame. The ruling's reason is right.
- `findTransitionPointValue` blends into `getCurrentKeyframe(...).startValue()`. The one-key clip of `RunningClip` hands it the value of the running clip at each frame. An axis with no keys gives 0 or 1, as the rest keys did. `query.anim_time` reads the time of the point that is asked, so it follows the running clip.
- At the end of the ease-in the timeline is set to the time of the clip: no jump, no second start.
- `playGait` keeps its least rate of 1 for the ease-in, so the blend still lasts 5 ticks. `isEasingIn` also removes an old fault (one frame at the speed 1 at each loop).
- Attack, eat, drink, the idles and the blend to rest: unchanged. Only the movement controller calls `runUnderBlend`; without the call no new branch runs. The hand-over is the same, with one difference: a main clip that starts inside the ease-in of a walk takes the leg pose where the clip is, not its first frame. That is nearer to the pose on screen.

## The step on each way of moving

| Way | Result |
| --- | --- |
| Chase | Reaches bite distance behind prey at 0.14 to 0.30 blocks per tick; the brake at the end of the path counts the distance to the prey |
| Flight | No code for it yet |
| Herd, no path | Same step; the guard still cuts the speed at once |
| Swim | Exempt; the step follows the body and goes on from its speed on land |
| Wade | As land, with the wading speed |
| Reverse, jump, climb-out | Exempt through `holdInput`; see the note on the landing |
| Lead | Vanilla's pull adds to the motion; the walk after the holder ends in a roll-out |
| Knockback | Adds to the motion as before; the step does not smooth it |
| Boat | The step runs on while the animal rides; no roll-out over water; only light species fit |
| Sitting, lying | At rest at once |

**Edge and hazard.** A run into a bend of 45, 90 and 135 degrees beside a rim, 40 starts for each species: the box hangs over by 0.16 blocks at most (Gallimimus), before 0.44. The heavy species never hang over. `rollsIntoDanger` looks ahead by the real speed, and `mayRollOn` ends the roll with the glide counted in.

## Lines of the task that I checked

- `SpeedStep`: up, down, kept speed, roll-out and its ends, size, guard, swimmer, operation, exempt flag: built. The names and signatures of "Shared names": as given.
- `BendBrake`: bend radius, goal, limit before the place, never stops, never speeds up, `rollBlocks`: built.
- Gait limit: built; it holds for every wanted speed, because it sits inside `nextModifier`.
- Unit tests: all names of the task are there, the six of `TurnBrakeTest` too. `MovementGaitTest` lost no test and no name; the changed numbers are listed.
- With the brake switched off, the corner test and the one-curve test fail in the simulation (14 ticks of touch; 1.04 blocks past the goal).
- Edits outside the list: only the two files of the ruling. No line in `archunit-store`. The imports use allowed package pairs. `required-tests.txt` still names `TurnBrakeTest`: the controller's update.

# Re-review 1 (after fix round 1)

Read: the changed lines of the task as they were at 02:43 UTC (the state of run g2). Compiled in scratch with javac 25: nine unit test classes, 113 tests, all pass. The simulation ran again with the new classes; it now has the fence cell as a hazard, the wall test of `rollsIntoDanger` and vanilla's time limit of a path. I also read the two GameTest logs of run g2 (Fabric 14, NeoForge 13 required failures); I started no run myself.

**Verdict: the three MUST FIX of round 1 are closed. Three new MUST FIX, all from the failures of run g2.**

## The three of round 1

1. **Test limits: closed.** All nine tests of `SpeedGameTests` pass on both loaders.
2. **Hunter at a pen corner: closed.** 0 of 20 touches for all six species, at 45, 90 and 135 degrees, at a fence and at stone, also with one free cell between. Both new GameTests pass on both loaders. *My finding was worded wrongly:* it said "the fence". My simulation then took each wall as plain stone. `touchesHazard` already counted a fence, so the finding was true for stone, and for a fence only once the body touches its cell. The builder's correction is right.
3. **Feet in a start to a run: closed.** Starts and stops at the walk, at 1.2 and at the run: 0 ticks above 15 % for all six species. Slide in a start to a run: Gallimimus 0.7 blocks (the cap 0.42 under its run 0.43), the others 0.03 or less.

## New findings

### R1. MUST FIX: a slow walk on a path loses its floor
Unmet line: "The walk floor holds for the wanted speed, as today."

`BendBrake.modifier` 74 to 76 and 97 give back the wanted modifier when nothing asks for a brake. `PathFollow.aimIntoBend` 457 hands in the raw one of the navigation. `HerdMoveControl.setWantedPosition` lifts the wanted speed to the floor, and then `takeTurn` 620 takes the lower of the two: the raw one. So the floor is gone.

| Pace 0.45 | Now, blocks per tick | Floor |
| --- | --- | --- |
| Brachiosaurus | 0.0132 | 0.0279 |
| Triceratops | 0.0142 | 0.0279 |
| Tyrannosaurus, Velociraptor, Dilophosaurus | 0.022 to 0.023 | 0.0279 |

In play a leader that waits, a slow follower and a young Brachiosaurus creep at down to half their least speed, and the stuck test can end their walk. Four GameTests fail by it: `apathwalkofaslowanimalgetsitsfloor` (0.6 for 0.8455), `abrachiosaurusonalongwalkisnevercalledstuck` (0.4507 blocks in 40 ticks; my simulation gives 0.451), `aslowwaitingleadermovesatitsfloor`, `aslowfolloweronafallbackpathmovesatitsfloor` (the last two by the same reading, not simulated).

Smallest fix: `BendBrake.modifier` returns "no limit" (`Double.POSITIVE_INFINITY`) in both places. `takeTurn` then keeps the lifted speed.

*The fault was there in round 1 and I missed it:* I simulated no pace below 1.

### R2. MUST FIX: the path of a Brachiosaurus ends on its way (vanilla's time limit)
`PathNavigation.doStuckDetection` 307 to 323 counts the ticks of the whole path on one clock, and sets the limit at each place anew: the way to the corner block of the place, by the speed, times 60. For a body 3 blocks wide that way is about 0.15 blocks, so the limit is 20 to 60 ticks, and after some 100 ticks of walk the path ends. The animal rolls out and stands.

With this rule the simulation gives the place of both row tests to the last digit: x 15.0576, z 12.5 (`abrachiosauruswalksalongarowofhoppersandrounditsend`, `aherdbrachiosauruswalksalongcobblestonewallsandroundtheirend`). `nospeciescirclesaplaceofitspathroundtheendofawall` (F2.1, passed in run g1c; Brachiosaurus, place 4) and `anadultbrachiosaurusreachesafeederinaonewidealcove` fit the same cause; I did not simulate their exact paths.

The rule is older than this task: with the old speed code the simulated row walk ends too. But a start of 30 ticks puts more ticks on that clock, so it now strikes a test that passed.

Smallest fix, in `PathFollow.easeStuckDetection` 324 to 340 (this task owns the file): start the clock again at each new place for an animal on land too. The code for it is there, for swimmers only. In the simulation: 0 of 1,440 ways end by the limit (as it is: up to 47 of 120 for a species), and the row walk arrives.

### R3. MUST FIX, needs a ruling: two chase tests of F2.1 fail on both loaders
- `ahuntercatchespreythatfleesataslant`: no bite of the Tyrannosaurus in 142 ticks.
- `abitelandsonatargetthatmovesawayatsprintspeed`: no bite of the Dilophosaurus in 120 ticks.

Both passed in run g1c. The part that I can show: the prey starts 1 block beyond the bite and flees at 0.28; the hunters gain only 0.045 and 0.035 per tick, so each block lost in the start costs 22 to 29 ticks.

| In reach after (ticks of flight) | Before | Now |
| --- | --- | --- |
| Tyrannosaurus | 0 to 10 | 65 to 113 |
| Dilophosaurus | 0 to 15 | 26 to 81 |

The bite takes 20 ticks more. That uses up most of the time, but does not prove the rest; R2 can end a path in a chase too. So: fix R1 and R2, run both tests again. If they still fail, the start time that the plan asks for and the time that F2.1 gives do not fit together, and the controller must choose: a longer limit in the tests, or a hunt that starts faster (`SpeedStep.setExempt` is there). In play it means that a sprinting player with a small lead gets away from a Tyrannosaurus for 3 to 5 seconds longer.

### Failures of g2 for which I found no cause in this task
`acalfdoesnotwalkintoaparentthatwentupsixblocks`, `withtheruleonandoffacowandazombiegetthesamepathnodesandbotharrive`, `aloneanimalandaherdmembergetthesamepaththroughagaptwowide` (Fabric only), `avelociraptorreachesacowinlowleaves` (the goal has the wrong sign: the mirrored `relativePos`, so the test).

## `PathFollow.meetsWall`

- **How often.** Only above the walk and with more than 15 degrees to turn. A hunter is above its walk in 98 % of the ticks of a chase, but asks in only 4 to 6 ticks per second (prey that swerves, open field and pen), 0.5 to 5 in a wood. At the pace 1.2 up to 8 ticks per second (Velociraptor).
- **Reads.** The builder's numbers are right as upper limits. A chasing Tyrannosaurus: about 1,900 to 2,500 blocks per second. 20 of them: about 1,900 to 2,500 per tick on average, 8,520 if all ask in the same tick. Linear. The 608 of a Brachiosaurus count only at a pace above 1; it does not hunt. Not named in the report: `isFreeFor` also asks for entities once per place. Only what is solid counts there (a boat), not prey or herd mates.
- **Does it stop an animal that could pass?** No. 432 cases (gap, slant gap, thick wall, lane with an S, zigzag lane; each exactly as wide as the footprint; fence and stone; hunter, run and 1.2; tight and open): none blocked, largest delay 9 ticks. Woods of 1, 3 and 6 % trunks, 5,374 ways: all arrive, mean delay 0 to 6 ticks, worst 33, and fewer ticks against a trunk. A slope of one block up per block: the Tyrannosaurus loses 3 % of its speed, the others nothing. It cannot hold an animal: once it stands, the test is off. An open gate has no collision, so it is no wall. Doors I did not simulate.
- **NOTE.** `BlockPos.betweenClosedStream(...).anyMatch` (530) is a stream in a tick path; `docs/java-best-practices.md` forbids that without a measurement. Only for a Brachiosaurus. A plain loop does it.

## The differences that the builder names: does a player see them?

| Difference | My numbers | Seen? |
| --- | --- | --- |
| Still legs at the start of a heavy species | 5 to 10 ticks, 0.05 to 0.08 blocks; on a client up to 12 ticks, 0.10 blocks | No; at most on a Brachiosaurus from close by. That is about one pixel of a block |
| Last ticks of a stop on a client | up to 5 ticks above 15 % (the builder: 4), the whole slide at most 0.08 blocks | No |
| Hatchlings | their legs cover at most 24 % (Triceratops) to 79 % (Tyrannosaurus) of the slowest walk | Yes: a small animal that glides. As before the task, so no finding; for scene 1 of Task 30 and the hand-back |
| Quick small steps before the run clip | 3.1 (Gallimimus) and 3.8 (Velociraptor) cycles per second for about 5 ticks | Yes, for a quarter of a second. The ruled price of the hold of 8 |
| No target, right beside a stone wall at a corner | touches in up to 20 of 20 starts, for 4 to 11 ticks | Yes, as a short slide along the wall. Ruled |

# Re-review 2 (after fix round 2)

Read: the changed lines since my snapshot of 02:43 UTC, state of 03:16 UTC (`BendBrake`, `SpeedStep`, `PathFollow`, `HerdMoveControl.turnsOnPurpose`, `CalfDistance`, `CalfFollow`). Compiled in scratch; 110 tests of eight unit test classes pass. The simulation runs the new classes. I read no log of the chase, floor or wall-end runs on Fabric; that they pass is the coordinator's word. Of the runs I saw only the alcove (green).

**Verdict: R1, R2 and R3 are closed. One new MUST FIX, small.**

- **R1: closed.** "No limit" in both places; the lower of the lifted pace and infinity is the lifted pace. The two readers of the limit take it.
- **R2: closed.** Clock per place, for every animal.
- **R3: closed.** The builder's cause is right and mine was only a part of it. I had left out that the library waits 0 to 39 random ticks between two walks (`MoveToWalkTarget`, `nextInt(40)`), and that a bite needs the prey in reach plus 1 after 20 ticks. With both in the simulation, the old roll-out misses every bite behind prey at 0.28 from a pause of 10 ticks on, and from 20 ticks on also behind a walking player (0.216). Now 0 to 1 bite misses in 30 seconds, for each hunter, at 0.14, 0.216 and 0.28.

## S1. MUST FIX: a hunter that runs on beside its prey uses no stamina
Rule: a started chase "ends with the stamina" (`RunGait.allowedPace`; the task: "at zero stamina it walks").

`HerdMoveControl.isSelfPropelled` 292 to 297 counts a path, a wanted position or steering as the animal's own move. The new run has none of the three, so `SHOULD_TICK_STAMINA` is false and nothing drains. In the simulation a hunter that has caught up spends 99 to 100 % of its moving ticks in this run. So behind prey that lives long and walks or runs away (a large dinosaur, a player in good armour) the hunter runs for ever: it gets neither tired nor exhausted, and `mayHuntOn` never ends the hunt.

Smallest fix: `SpeedStep` remembers that this tick runs beside the prey, and `isSelfPropelled` counts that as intent. A plain roll-out stays free.

## Can an animal now stand on a path for ever? No
- **The library ends each walk** after 150 to 249 ticks, whatever the clock says (`runFor`, read in the byte code of 2.0.3; its `stop` always stops the navigation). All paths on land come from it. The only two direct calls of `moveTo` are the two water walks (`SeekBank`, `ClimbOutOfWater`), and those had the clock per place before.
- **Goal behind a new wall:** the body pushes with its walk speed and makes no way, so vanilla's check each 100 ticks ends the path; so does the clock of the place.
- **Blocked turn:** a turn on the spot has nothing that blocks it; it takes 20 to 30 ticks. A reverse that is refused becomes a slow walk, and there the clock runs. Reverse and slow walk in turns can start the clock again and again; then only the 249 ticks end it.
- **A mate in the way:** the clock runs. New is only that the ticks before this place do not count, so a held animal can wait longer than before, up to the 249 ticks.
- After that the brain can choose the same goal again, as before the task. That is for the ladder of Task 16.

## The hunter that runs on
- **Edge:** no. `mayRollOn` now also tests this run in each tick, with the glide. 540 hunts per species with prey that goes on over an edge: the box never passes it.
- **Hazard, fence:** no. 0 of 540 touch a fence. If the body already touches the cell of the fence, it can push along it, as in a roll-out.
- **Stone wall (NOTE):** no hazard, so a lone hunter pushes against it for up to 37 ticks when its prey goes on behind it. No harm, and it ends when the prey is out of reach. A herd member is stopped by the guard.
- **Own herd:** the guard stops it: the run gives forward input, so `BodyGuard.guard` tests blocks and mates along the heading.
- **Pushes the prey with no bite:** no. It is never faster than the prey along its heading, so the gap does not shrink. Straight behind the prey the bodies never touch (nearest: Tyrannosaurus 3.4, Velociraptor 0.85, Dilophosaurus 1.8 blocks between the middles). They meet only when the prey turns round into the hunter.
- **Prey stands:** rolls out, same place as before. **Dies, leaves the world or changes mode:** `isValidTarget` takes the target away in the next brain tick; rest after 1.55 (Tyrannosaurus), 0.58 (Velociraptor) and 0.69 blocks (Dilophosaurus). A player who stops sends no movement, and vanilla then sets the known speed to 0.
- After a bite the knock-back counts as speed of the prey: the hunter follows it for a few ticks. Harmless.

## Other users of the roll-out
- **Feeder, water, stroll, herd:** no change. With no attack target the new speed is 0, and the rest of `nextModifier` gives the same result as before. A strong slowness (attribute 0) gives 0, not NaN.
- **Calf:** changes on purpose (Task 10): it stops earlier by its way to rest. No deadlock: the largest calves need 3.5 (Brachiosaurus) and 3.2 blocks (Tyrannosaurus, at its catch-up pace) and stop at 6 and 4, so they still start.
