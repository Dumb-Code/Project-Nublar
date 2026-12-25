# Task 12 report: speed (step, brake before a bend, leg rate, gait limit)

State: built, not committed. **No GameTest has run** (no Gradle for builders). See "Checked" for what did run.

**In game (what it is built to do):** a Brachiosaurus needs about 30 ticks to reach its walk and a Gallimimus about 6; each brakes in two thirds of that, also when its goal is gone. The legs keep pace with the ground from the tick on which the gait starts to walk (a heavy animal's legs begin 5 to 10 ticks later, see Fix round 1). A running animal slows before a corner and before its goal. A tired animal walks.

## For the owners of the shared files

`GameTestInit`:

```java
        // F2.2: how an animal gathers speed, brakes and slows down before a bend.
        TEST_FUNCTIONS.register("abrachiosaurusreachesitswalkspeedafteraboutthirtyticksandagallimimusafteraboutsix",
                () -> SpeedGameTests::aBrachiosaurusReachesItsWalkSpeedAfterAboutThirtyTicksAndAGallimimusAfterAboutSix);
        TEST_FUNCTIONS.register("eachspeciesbrakestorestintwothirdsofitsstarttime",
                () -> SpeedGameTests::eachSpeciesBrakesToRestInTwoThirdsOfItsStartTime);
        TEST_FUNCTIONS.register("whenitsgoalisreachednospeciesstopsinonetick",
                () -> SpeedGameTests::whenItsGoalIsReachedNoSpeciesStopsInOneTick);
        TEST_FUNCTIONS.register("nospeciesstartsinonetick",
                () -> SpeedGameTests::noSpeciesStartsInOneTick);
        TEST_FUNCTIONS.register("atyrannosaurusthatrunsalongawallwithacornerslowsbeforeitnevertouchesthewallspeedsupandarrives",
                () -> SpeedGameTests::aTyrannosaurusThatRunsAlongAWallWithACornerSlowsBeforeItNeverTouchesTheWallSpeedsUpAndArrives);
        TEST_FUNCTIONS.register("arunningtriceratopsreachesagoalinonecurveanddoesnotcircleit",
                () -> SpeedGameTests::aRunningTriceratopsReachesAGoalInOneCurveAndDoesNotCircleIt);
        TEST_FUNCTIONS.register("atiredgallimimusfallsbacktoawalk",
                () -> SpeedGameTests::aTiredGallimimusFallsBackToAWalk);
```

`ModGameTestProvider` (each watches chunk loads, so each has an environment of its own; no other list needs the names):

```java
            // How an animal gathers speed and brakes (F2.2), registered by GameTestInit.
            ownGrowthTest("abrachiosaurusreachesitswalkspeedafteraboutthirtyticksandagallimimusafteraboutsix", 150),
            ownGrowthTest("eachspeciesbrakestorestintwothirdsofitsstarttime", 200),
            ownGrowthTest("whenitsgoalisreachednospeciesstopsinonetick", 500),
            ownGrowthTest("nospeciesstartsinonetick", 500),
            ownGrowthTest("atyrannosaurusthatrunsalongawallwithacornerslowsbeforeitnevertouchesthewallspeedsupandarrives", 400),
            ownGrowthTest("arunningtriceratopsreachesagoalinonecurveanddoesnotcircleit", 300),
            trackTest("atiredgallimimusfallsbacktoawalk", 200),
```

The last one needs the 64-block track: the Gallimimus covers about 28 blocks.

`required-tests.txt`: the six `TurnBrakeTest#...` lines go; the same six names stand under `BendBrakeTest`. New are all of `SpeedStepTest` (8) and `BendBrakeTest` (13), three in `RunGaitTest`, one in `MovementGaitTest` and four in `RestartableAnimationControllerTest`.

`spotlessApply`: the five new files are already in the form of google-java-format 2.0.0 `--aosp`, the version that `nublar-format.gradle` names.

## Hooks for Task 11 (exact lines)

Task 11 has built all three in; the live tree compiles with them.

### 1. `S/HerdMoveControl.java`

Field, beside the other parts:

```java
    /** How the animal gathers speed and slows down. */
    private final SpeedStep speedStep = new SpeedStep();
```

In `tick()`, in place of `super.tick();` (steps 5 and 6; `TurnGate` has lowered `this.speedModifier` before this line):

```java
        moveAtStepSpeed(lying);
```

New method:

```java
    /**
     * Steps 5 and 6 of the tick: vanilla moves the body at the speed that the step gives for this
     * tick. A body with no wanted position rolls out: vanilla has cleared its forward input, so the
     * step gives it a new one. The wanted speed stays for its readers.
     */
    private void moveAtStepSpeed(boolean lying) {
        boolean rollsOut = this.operation == Operation.WAIT;
        double wanted = this.speedModifier;
        double now =
                lying
                        ? this.speedStep.stop()
                        : this.speedStep.nextModifier(this.dinosaur, rollsOut ? 0 : wanted);
        this.speedModifier = now;
        super.tick();
        this.speedModifier = wanted;
        if (rollsOut && now > 0) {
            double attribute = this.mob.getAttributeValue(Attributes.MOVEMENT_SPEED);
            this.mob.setSpeed((float) (now * attribute));
        }
    }
```

After step 7, so after the `if (self >= 0) { ... guard ... } else { ... }` block, for every animal:

```java
        this.speedStep.afterGuard(this.dinosaur);
```

In `holdInput()`, as its last line. All three ways that skip step 5 end there (the two of a running operation and `stopAtHomeEdge`), so this one line makes an operation exempt and starts the step again from the real speed after it:

```java
        this.speedStep.followBody(this.dinosaur);
```

- `RunGait.allowedPace` is inside `SpeedStep.nextModifier`: no line of its own.
- A swimmer gets its wanted modifier back unchanged and does not roll out: no test of `swims()` is needed in the hook.
- A `REVERSE` of `TurnGate` that starts in this tick must not reach `moveAtStepSpeed` with a wanted speed: end the tick with `holdInput()` as the other operations do.
- `SpeedStep.isMoving()` tells the stuck detector (Task 16) whether the last tick asked for a speed.

### 2. `P/PathFollow.java`

`BendBrake` in place of `TurnBrake` (import, class Javadoc). In `turnSpeed`, the last `return` becomes:

```java
        return BendBrake.modifier(
                dinosaur,
                this.navigation.getPath(),
                angle,
                Math.sqrt(dx * dx + dz * dz),
                this.navigation.speedModifier());
```

`rollsIntoDanger(dinosaur)` needs no speed any more; its look ahead becomes:

```java
        double roll = BendBrake.rollBlocks(dinosaur);
```

(the roll from the real speed of the body, with its braking ticks). The local `speed` of `turnSpeed` and the import of `Attributes` go.

`BendBrake.modifier` reads `Dinosaur.walkBlocksPerTick()`, `runBlocksPerTick()`, `turnRadiusBlocks()`, `maxTurnDegrees()` and `TurnCircle`; `SpeedStep` reads `Dinosaur.blockFilter()`.

### 3. `E/animation/DinoAnimator.java` (ruled by the controller: the blend keeps its 5 ticks, the clip runs on under it)

`RestartableAnimationController` (Task 12 changed it) has two new calls. What Task 11 calls:

- In `movement`, before `return playGait(...)`, on every frame on which the walk or run clip plays:

```java
        this.movementController.runUnderBlend(this.gait.animationSpeed());
```

  The same line with its own slow rate before the `playGait` of a step-turn, so the feet step from the first tick of the turn.
- In `playGait`, `controller.isTransitioning()` becomes `controller.isEasingIn()`. GeckoLib's own method is also true on the frame on which the clip starts its loop again, so a slow walk plays one frame per cycle at the speed 1 today (a small old fault: the legs skip forward once per cycle).

What stays, and what Task 11 must not touch:

- `playGait` keeps `Math.max(1D, gaitRate)` for the ease-in: that is the speed of the BLEND now, not of the clip. The plan's line ("the least rate of 1 x does not hold for a walk or run clip") is met by `runUnderBlend`, not by a change of this `max`.
- No call of `runUnderBlend` from `playMain`, `blendToRest` or `stopController`: the main clips and the stop stay as they are.
- No change in `RestartableAnimationController.java` and its test.
- The turn pose of the Tyrannosaurus and the Velociraptor goes over the walk clip in a controller or a layer of its own; the walk clip stays in the movement controller.

## What changed

| File | Change |
| --- | --- |
| `S/SpeedStep.java` (new) | The step up and down, the roll-out, the exemption, and the stop by the guard |
| `S/BendBrake.java` (new) | The limit along the path, at the next place and at the goal; `rollBlocks` |
| `S/TurnBrake.java`, `TurnBrakeTest.java` | Deleted |
| `S/RunGait.java` | `allowedPace`, `runsInChase` |
| `E/animation/MovementGait.java` | The leg rate has an average of its own (0.9); least rate 0.01; rate step 0.75, but 0.05 more per tick after a switch of walk and run; in a start and a stop the target at once (Fix round 1). The pick, its hysteresis and the hold stay |
| `E/animation/RestartableAnimationController.java` | `runUnderBlend`, `isEasingIn` (allowed by the controller during the task) |
| `G/SpeedGameTests.java` (new) | The seven tests |

Expected numbers that changed in `MovementGaitTest` (no name went or changed):

| Test | Now |
| --- | --- |
| `animationSpeedIsGroundSpeedOverTheAuthoredSpeed` | 0.143 at the walk floor; the low clamp 0.01, on a clip made for 3.2 (was 0.4) |
| `theLegRateMovesToItsTargetByAtMostTheStepPerTick` | from 0.3 toward 1.9: 1.05; the fall: 1.15 |
| `afterTheSwitchTheRateEasesToTheNewTarget` | 1.363, 1.413, 1.513, 1.663, 1.76 |
| `aWalkFromAStandTakesItsAnimationSpeedAtOnce` | 1.35 |
| `aRampThroughTheRunSwitch...` | its own average 0.9; steps 0.75, and 0.05 rising after the switch |

## Checked

- The whole live `common` main tree, with the files of the other tasks as they were at 02:05 UTC, compiles with plain `javac` 25. Not compiled: `fabric`, `neoforge`.
- 15 of the 16 unit test classes that name a class of this task or its neighbours passed when run from scratch. The 16th, `DinosaurFieldsTest`, looks for `settings.gradle` above its working directory; it passed when run from `common`. `ArchitectureTest` was not run: I only read the imports against the package pairs.
- Mutations: with the old smoothing (0.6), rate step (0.3) or least rate (0.2) the 15 % test fails.
- **GeckoLib 5.5.8**: I decompiled its jar and read `AnimationController`, `AnimationTimeline.createAnimationPoint`, `AnimationProcessor.findTransitionPointValue` and `findAnimationPointValue`, and `MathValue`. While a clip eases in, GeckoLib holds it at time 0, so the legs stood still for 5 ticks. The tests of `RestartableAnimationController` use the real GeckoLib classes. Nobody has looked at it on screen yet: that is scene 1 of Task 30.
- **A simulation in scratch, not the game**, with the real `SpeedStep`, `BendBrake`, `TurnCircle` and `TurnEasing`, a model of the path follower and no collisions. It gave the limits of the GameTests:

| Lane of the corner test, Tyrannosaurus | Gap to the inner wall | Gap to the outer wall | Speed before, at, after the corner |
| --- | --- | --- | --- |
| Tight ground, with the brake | 0.19 | 0.72 | 0.325, 0.001, 0.325 |
| Open ground, with the brake | 0.13 | 0.46 | 0.325, 0.090, 0.325 |
| Tight ground, no brake | -0.11 | -0.46 | 0.325, 0.162, 0.325 |
| Open ground, no brake | -1.12 | -0.55 | never arrives |

## Where I had to choose (for the reviewer)

1. **The brake asks where the body glides to**, not where it is: friction leaves it about 0.7 ticks behind its step. Without this the Tyrannosaurus came too fast to the bend.
2. **A bend is measured over two places to each side.** A path on the grid takes a corner in two halves of 45 degrees, and each half alone would allow too much.
3. **Tight ground**: the limit at a bend is the slowest walk, because `TurnGate` stops the animal there.
4. **A hunter does not brake at the end of its path** while its prey is farther on.
5. **"A chase that has started"** is one in which the hunter had a third of its stamina in at least one tick since it got its target.
6. **A swimmer** is exempt from the step and from the gait limit; `SwimEffort` has its own rule. `RunGait.TIRED_SHARE` repeats the third of `SwimEffort.LOW_SHARE`.
7. **`aRunningTriceratops...`** puts the goal at 45 degrees (4 ahead, 4 beside). In the simulation, a goal 3 or 4 blocks straight to the side of a run is reached too, but in a swing of about 290 degrees; without the brake the animal circles it for ever. So "one curve" is shown for the 45-degree goal only.
8. **`noSpeciesStartsInOneTick`** allows 1.25 times the step per tick, the stop test 1.1 times.

Start values that I chose: tired pace 0.9 (under the 0.95 at which the run clip ends), cut of a corner 0.5 blocks (the plan's), 2 places, leg average 0.9, rate step 0.75 and 0.05, least rate 0.01.

**Cost:** constant per walking animal and tick, so linear at 6 to 12, 20, 50 and 100. At most 3 places of the path are read. Blocks are read only during a roll-out, for the footprint. A few small objects per walking animal and tick.

## Known limits

- In open ground a 45-degree bend allows a circle of 6.07 blocks, so a running Tyrannosaurus (5) is not slowed. It can slide along a fence on the outside of such a bend.
- The follower takes the next place at half a body width before the old one. In a corridor exactly 1 wide the simulated Dilophosaurus went 0.08 over the line; in the game the wall stops it there.
- Scene 1 of Task 30 can read the leg phase from `getCurrentAnimationTime()`, also during the ease-in.

## Fix round 1

I checked each finding of the review in the code and in the reviewer's simulation first. No GameTest has run.

**1. Limits of two GameTests.** True: vanilla clears a motion below 0.003. Both limits get `SMALLEST_MOTION` = 0.003. In the simulation all six species pass both.

**2. The hunter at a pen corner.** True for a solid wall: 20 of 20 starts at 0.32 blocks per tick. For a fence the finding holds only in part: `touchesHazard` already counts a fence, a wall block and a gate, but not once the body touches the cell of the fence.
- `PathFollow.meetsWall` (new): in the look ahead of `rollsIntoDanger`, only above the walk of the animal. The box is raised at its bottom only, so a low roof is no wall. For an animal with a step over 1.5 (Brachiosaurus) the blocks under its step count when they stop a step.
- **Reads:** only in a tick in which the animal is above its walk and has more than 15 degrees to turn. At most: Velociraptor 112, Gallimimus and Dilophosaurus 144, Triceratops 234, Tyrannosaurus 426, Brachiosaurus 608. Counted from the box sizes, not measured. Linear in the herd.
- Result in the simulation: 0 of 20 for each species in a hunt, at 45, 90 and 135 degrees.
- **Left as it is:** an animal with no target that runs or catches up (pace 1.2) in the cells right beside a wall still slides along it after the corner, at about its walk speed. The look ahead stops at the walk, as you ruled. With no such limit it is less, but not gone.
- GameTests (both in the two lists): `aHunterTurnsAtAPenCornerAndDoesNotTouchTheFence` (oak fence) and `aHunterTurnsAtACornerOfStoneAndDoesNotTouchTheWall`. Only the stone one fails without the change (44 ticks of touch in the simulation); the fence one would pass before it too.

**3. The feet in a start to a run.** Solved with `HOLD_TICKS` 8 and the gait pick unchanged. In `MovementGait`:
- In a start (40 ticks after a stand) the legs take the target rate on every tick, also at the switch to the run.
- While the hold keeps the walk clip on a body that already runs, its clamp is 6.5 and not 2.
- In a stop the switch from run to walk takes the target at once. Else Task 52 (no jump of the step rate) stays; its tests pass, with only the least rate changed in the expected value of `aRampThroughTheRunSwitch...`.
- The least rate goes from 0.05 to 0.01, for the last ticks of a stop.

| Start to a run, third tick on | Ticks over 15 %, before | Now | Slide before, blocks | Now | Fastest steps, cycles per second (run clip) |
| --- | --- | --- | --- | --- | --- |
| Gallimimus | 8 | 0 | 2.03 | 0.63 | 3.1 (1.4) |
| Velociraptor | 9 | 0 | 1.27 | 0.03 | 3.8 (2.2) |
| Dilophosaurus | 2 | 0 | 0.24 | 0.03 | 1.8 |
| Tyrannosaurus | 2 | 0 | 0.22 | 0.03 | 0.8 |
| Triceratops | 2 | 0 | 0.06 | 0.02 | 1.1 |
| Brachiosaurus | 0 | 0 | 0.03 | 0.01 | 0.6 |

The 0.63 of the Gallimimus is 2 % per tick over 3 seconds of run: `MAX_GROUND_SPEED` (0.42) is under its run (0.43). Starts to a walk and to the pace 1.2, and stops from all three: 0 ticks over 15 %.

What else I tried: a hold of 6 leaves 1.47 and 0.81 blocks. The phase at which the run clip starts does not change the number, because the slide lies in the ticks before that clip.

**What the lead should see (scene 1 of Task 30):** a Gallimimus or a Velociraptor takes very quick small steps for about 5 ticks before its run clip. That is the price of feet that do not slide while the hold stays 8.

**Where the 15 % rule still does not hold:**
- The legs of the heavy species stand while the body is slower than 0.015 blocks per tick: 0.05 to 0.08 blocks of slide. This is the gait pick.
- The client sees the body in pieces of 3 ticks. Then up to 4 of the last ticks of a stop are over 15 %; the whole slide of such a stop is 0.07 blocks at most. Starts hold there too.
- Young animals: a hatchling walks faster than its clips can step at the clamp of 2, as before the task. I left the clamp for a steady walk and for them.

The ease-in: at a rate of 6 it would have lasted 1 tick, because GeckoLib plays it at the speed of the controller. `RestartableAnimationController` now plays it at 1 while a leg clip runs under it. So it lasts its 5 ticks at every rate, and the `max(1, rate)` of `DinoAnimator.playGait` has no effect any more for these clips. Task 11 need not change it.

**4. Wading.** `BendBrake.stopsToTurn`: a wading or swimming animal does not stop at a bend, as in `TurnGate`. Unit test `anAnimalThatWadesDoesNotStopAtABend`. The comment on the slant way (note of the review) is corrected.

**Tests.** New unit tests: `BendBrakeTest#anAnimalThatWadesDoesNotStopAtABend`, `RestartableAnimationControllerTest#aFastLegClipKeepsTheLengthOfItsEaseIn`, `MovementGaitTest#theLegsOfAHatchlingThatStartsToRunStayAtTheClamp`, `#aSteadyWalkNeverStepsFasterThanTheClamp`, `#anAnimalThatSlowsFromItsRunToASteadyWalkKeepsItsStepRateAtTheSwitch`. The 15 % test now judges a walk, the pace 1.2 and a run of each species. Seven mutations of `MovementGait` each make a test fail. My own test `aLegClipRunsOnUnderItsEaseInAtTheGaitRate` has a new number, because the first frame of the ease-in no longer plays at the gait rate; the tests that were there before the task are unchanged.
Checked: the live `common` tree compiles (javac 25); nine unit test classes pass (118 tests). Not compiled: `fabric`, `neoforge`.

## Fix round 2

The failures of group run g2, with R1 to R3 of the re-review. No test is changed.

**1. The walk floor (R1).** `PathFollow` gave the raw pace of the path (0.6) to `BendBrake.modifier`, which gave it back when nothing asked for a brake. The move control takes the lower of its lifted pace and this one, so the floor was lost. `BendBrake.modifier` now returns infinity ("no limit") in that case. Task 11 first had a floor of its own in `HerdMoveControl.walkOnPath` and took it out again.

**2. The time limit of a path (R2).** Vanilla counts the ticks of the whole path on one clock, but takes the limit from the way to the corner block of one place. For a body 3 blocks wide that can be a tenth of a block. The start of 30 ticks made this old fault strike. `PathFollow.easeStuckDetection`: the clock starts again at each place for every animal, and it stands still while the animal turns on the spot or backs out (`HerdMoveControl.turnsOnPurpose()`, Task 11). An animal that is stuck at a place still loses its path.
Simulation: 0 of 96,000 ways end by the limit (6 species, 4 paces, 5 shapes, open and tight); the worst uses 15 % of it.

**3. The two chases (R3). The cause is not the start, but my roll-out.** The log of the debug run (one line per tick) shows:

| | Dilophosaurus | Tyrannosaurus |
| --- | --- | --- |
| Speed from the end of the start to the bite | 0.315, its full run | 0.319 to 0.325 |
| Gap lost in the start | 0.86 blocks | 2.4 blocks |
| Prey in reach, tick after the hunt began | 67 | 103 |
| Slowest speed during the 20 ticks of the first bite | 0.057 | 0.149 |
| Gap at the end of the bite | 4.31 | 5.85 |
| A bite still lands up to (reach + 1) | 3.98 | 5.78 |

While the prey is in reach the library takes the walk target away, also when the prey runs. `SpeedStep` took that for "the goal is gone" and braked. The first bite missed, and the second one came after the limit. Before the task a hunter was back at its run within 3 ticks, so the bite landed.

It was worse than the two tests say: in the simulation the Tyrannosaurus also missed twice behind prey that walks away at 0.216, the speed of a walking player.

`SpeedStep.speedBesidePrey`: a hunter with no path, with its prey in front of it and at most 1 block beyond the reach of its bite, runs on along its heading as fast as the prey, at most at its own run. It ends at an edge or a hazard as the roll-out does, a tired hunter gets a walk, and with prey that stands it rolls out as before. The block is the same as `BiteAttack.FOLLOW_THROUGH_BLOCKS`; `S` may not name that class.

| First bite lands, ticks of flight (simulation) | Before the task | Round 1 | Now |
| --- | --- | --- | --- |
| Dilophosaurus, straight (limit 120) | 51 | too late | 82 |
| Tyrannosaurus, straight (limit 120) | 45 | too late | 114 |
| Tyrannosaurus, slant (limit 142) | 50 | too late | 128 (the log says 9 ticks sooner in reach) |
| Velociraptor, both | 32 | 42 | 42 |

**For the lead:** the start costs a Tyrannosaurus about 3.5 seconds against a player who sprints away from 1 block outside its bite: it comes into reach after 5 seconds (log: 99 ticks) and not after 1.5 (simulation: 25 to 30). That is the rule of the plan (20 ticks to its pace). And a hunter now keeps running during its bite; before the task it slowed down and sped up again.

**4.** The stream in `PathFollow.meetsWall` is a loop.

New unit tests: `SpeedStepTest#aHunterBesideItsPreyRunsOnAsFastAsThePrey`, `#aHunterRollsOutBeforePreyThatStandsOrComesNearerOrIsBehindIt`.

**State of the runs.** The two chases were red with R1 and R2 only (the log above). With the fix of point 3 **no GameTest has run yet**; its numbers come from the simulation, which repeats the missed bites of the log. Also not seen by me: a run of the four floor tests and of the wall end with R1 and R2. Checked: the live `common` tree compiles, and seven unit test classes pass. The debug line of the run is out of `SpeedStep`.

**Hint for `anadultbrachiosaurusreachesafeederinaonewidealcove`** (still red with R1 and R2; not my task, not proven): the library ends each walk after a random 150 to 249 ticks (`MoveToWalkTarget.runFor`), and `WalkToNearestFeeder.stop` then forgets the feeder, which is what the test reports. In my simulation the walk with a half turn on the spot takes 133 ticks to the feeder (122 before the task), so only 17 are left. If the animal has no room for the turn in the passage 3 wide and backs out first, it is over the limit. A log of `TurnGate.verdict` would show it.


## Fix round 3

**S1.** A hunter that keeps up with its prey now pays stamina for it, as on a path: 0.75 of the drain of its species at a walk, twice the drain at a run. An exhausted hunter gives up.

- `SpeedStep`: the new field `runsBesidePrey` is set in each tick of `nextModifier`, true only with no goal and a speed from `speedBesidePrey`. A goal, a plain roll-out, a swimmer, the guard, a stop and a lying animal make it false.
- `HerdMoveControl.isSelfPropelled`: one more clause, `|| this.speedStep.runsBesidePrey()`, and the same in its Javadoc. No other line of the file is mine in this round.

**New GameTest** `ahunterbesidepreythatitcannotbitedowntires` (`SpeedGameTests#aHunterBesidePreyThatItCannotBiteDownTires`, `trackTest`, 350 ticks), one entry in `GameTestInit` and one in `ModGameTestProvider`. The datagen must make its two JSON files.

- A cow walks away in front of a Tyrannosaurus at 0.14 blocks per tick for 240 ticks, always in reach. The hunter never has a path. It must lose at least 15 stamina (expected 16.5 to 18). Without the fix it loses 0, because nothing else makes `isSelfPropelled` true.
- Then the cow stands. In ticks 4 to 8 after that, the hunter still rolls and `isSelfPropelled` must be false.
- The test is at a walk. At a run the prey leaves the reach while the Tyrannosaurus starts, and the 64 blocks of the track are too short. The clause is the same for both paces; the factor for a run is in `RunGaitTest`.

**Checked:** the live `common` tree compiles with `javac` 25; `SpeedStepTest` 10, `BendBrakeTest` 14 and `RunGaitTest` 11 pass. In the simulation of the scene the hunter walks 32.0 blocks (the test asks for 28), the gap is at most 4.78 (limit 5.78), and the roll-out lasts 16 ticks. **Not run: the new GameTest itself, neither with nor without the fix.** `fabric` and `neoforge` were not compiled by me.

**Not changed, not my file:** the comment above `selfPropelled` in `Dinosaur.java` (about line 2619) lists what counts as own movement and does not name the run beside the prey.

## Fix round 4

Tree: `/tmp/claude-0/s/710832795560/scratchpad/t12r4/tree` = commit a231f6c9 plus six files, nothing in the worktree but this report. The three changed main files are the same in the worktree as in a231f6c9, so all six can be copied over group 3.

- Main, all in `E/animation`: `MovementGait`, `DinoAnimator`, `RestartableAnimationController`, new `LegClock`.
- Test, same package: `MovementGaitTest`, new `LegPaceTest`.

**Causes, from the code and the frames**

| What the scene saw | Cause | Fix |
| --- | --- | --- |
| Point 1: the clip at full pace after the turn | `followTurn` keeps the turn for at least 8 ticks, the server's intent lasts 5 ticks after the last step, and all that time the rate was at least the pace of the turn. In the frames it fell to the ground's pace only at tick 20 | The pace of the turn counts only in ticks in which the drawn body turns by 0.5 degrees or more. Then the rate is the ground's at once. The clip stays on, so no idle comes between |
| Point 2: still legs in the first moving ticks | The walk began when the slow average (weight 0.3) reached 0.015: 0.055 blocks for the Gallimimus, about 0.09 for the Brachiosaurus | A body that speeds up walks from 0.003 blocks per tick on |
| Points 2 and 3: the clip a tick late | GeckoLib moves a clip on by the speed that the handler gave on the frame before. The scene draws about one frame per tick, so that is a whole tick; at 60 frames per second it is a third | `LegClock`: on each frame the clip goes exactly as far as the drawn body went since the last frame, also over the start of a tick and under the ease-in |
| Point 3, a second part | The rate read an average (0.9) and fell by at most 0.75 per tick. The client gets the place in pieces of 3 ticks, so a Gallimimus needs up to 1.5 | No average for the leg rate; `MAX_RATE_STEP` 1.5. After a walk to run switch the small steps of Task 52 stay |

It was no floor of the clip speed.

**The recorded ticks of the scene, played again with the new classes** (real GeckoLib controller, own frame times, judged as the scene does; this is no run of the game):

| Blocks per cycle | Start | Steady | Stop |
| --- | --- | --- | --- |
| Gallimimus, recorded | 3.38 | 2.67 | 2.12 |
| Gallimimus, new | 2.70 | 2.70 | 2.70 |
| Brachiosaurus, recorded, with its turn | 2.69 | 3.70 | 3.67 |
| Brachiosaurus, new, if it starts straight | 3.70 | 3.70 | 3.79 |

With a turn in its first 10 to 16 ticks the Brachiosaurus gives 3.49 to 2.85, so the scene needs the straight start of group 3.

**Tests.** `LegPaceTest` (3): the clip goes as far as the body on each frame, within 0.001 blocks, at 60 frames per second and at one frame per 1.23 ticks, for the recorded steps of both species; the rule of the turn. It fails with the old call (`runUnderBlend`) and with the old start rule. `MovementGaitTest`: 31 of 31, no test gone or renamed, one new: `aBodyThatSpeedsUpWalksFromItsFirstTickAndASteadyCreepIsAStand`. Expected numbers that changed:

- `theLegRateMovesToItsTargetByAtMostTheStepPerTick`: 1.05 to 1.8, 1.15 to 0.4, limit 0.75 to 1.5.
- `aWalkFromAStandTakesItsAnimationSpeedAtOnce`: 1.35 to 1.5.
- `duringAStartAndAStopOfEachWeightClass...`: blocks on still legs 0.15 to 0.01.
- `aRampThroughTheRunSwitch...`: its own model has no average and the limit 1.5, and the small steps end when the rate is there.

The other test classes of the package that drive a controller or a choice pass unchanged: `RestartableAnimationControllerTest` 15, `ControllerHandOverTest` 12, `TurnPoseControllerTest` 4, `AnimationChoiceTest` 20, `IdleSwayTest` 4. **Not run: the client scene, a GameTest, `ArchitectureTest`, Checkstyle.** `fabric` and `neoforge` are not compiled.

**For the lead: what the blend still does.** The clip follows now, but for the 5 ticks after a start and after a stop GeckoLib shows a mix of two poses: the standing one and the one of the walk. The feet stand at other places in the two, and a mix moves them there over the ground, with no step. No clip speed changes that. Sizes, worked out from the model and clip files with a mix of the places of the feet (the game mixes the angles, so it is an estimate), for feet that are on the ground:

| Way of a foot on the ground in the 5 ticks | Start | Stop, at the worst moment of the stride |
| --- | --- | --- |
| Gallimimus | 0.5 to 0.7 blocks | up to 0.7 |
| Brachiosaurus | 0.4 to 1.1 blocks | up to 1.3 |

The scene does not see this: it reads the time of the clip, not the feet. The plan's rule counts blocks per cycle and does not name it. A possible step with no new clip, not built: start the walk clip at the moment of the stride at which the feet are nearest to the standing pose. For the Gallimimus that is about 0.38 of the cycle, with 0.1 to 0.2 blocks between the two poses.

**What a player can notice besides:** an animal that something pushes by 0.003 blocks per tick or more now takes a step, for at least 8 ticks, and its idle clip stops for that; before, only a push of about 0.05 did that. After a turn on the spot the legs stand as soon as the body does, and no longer step on for some ticks. "The gait pick stays" in the plan: the pick between walk and run is unchanged, the change from stand to walk is not.

## Fix round 5

Tree: `/tmp/claude-0/s/710832795560/scratchpad/t12r5/tree` = `g3gate` (group 3) plus the six files of `/tmp/claude-0/s/710832795560/scratchpad/t12r5/files.txt`, the same six as in round 4. Against round 4 only `MovementGait` and `LegPaceTest` changed.

**MUST FIX of `reviews/task-12-round4.md`.** One late position packet in the start of a heavy animal put its gait back to a stand for 8 ticks while the body went on. `MovementGait.tick`: the start rule now holds for one tick more after the last tick on which the body sped up (`spedUp`).

**New unit test** `LegPaceTest#aLatePacketInTheStartOfABrachiosaurusDoesNotStopItsLegs`: the recorded start, with one still tick put in at each of its 31 places (the review asks for place 14). Without the fix it fails, first at place 12.

**Checked:** the tree compiles (`common`); `LegPaceTest` 4, `MovementGaitTest` 31, `RestartableAnimationControllerTest` 15, `ControllerHandOverTest` 12, `TurnPoseControllerTest` 4, `AnimationChoiceTest` 20, `IdleSwayTest` 4. **Not run on this tree:** the client scene, a GameTest, `ArchitectureTest`, Checkstyle. The client scene ran on the tree of round 4 (coordinator): both turns pass, Gallimimus 2.70, 2.67 and 2.55 blocks per cycle in the start, the steady walk and the stop.

Left as they are, from the notes of the review: a small push some 8 ticks before a start, a lying animal that is pushed, and the three test gaps.

## Differences from the plan

- **The change from a stand to a walk.** The plan says for `MovementGait` that the gait pick and its hysteresis stay. The pick between walk and run and its hysteresis are unchanged. The change from a stand to a walk is not: a body that speeds up walks from 0.003 blocks per tick on, and no longer from a smoothed 0.015. The plan's own rule of 15 % from the third moving tick on needs it. Allowed by the coordinator in round 5.

## Fix round 6: feet that stay on the ground at a start and a stop

Folder: `/tmp/claude-0/s/710832795560/scratchpad/t12feet/`. `feet.patch` (Part A, 7 files) applies to `g6x` and to the worktree. `turn.patch` (Part B, 4 files) applies after it and is **not in**. Trees: `tree` (g6x with A), `tree2` (with A and B). `g6x` changed in other files while I worked (16:00), so use the patches and not the trees.

### Part A

**The two cures of the task do not do it.** Worked out first from the clip files (bone chain, 5 ticks of blend):

| Cure | Start: less slide | Stop: less slide |
| --- | --- | --- |
| Start the walk at the phase nearest to the standing pose | Tyrannosaurus 78 %, Velociraptor 53 %, Gallimimus 48 %, Brachiosaurus 37 %, Dilophosaurus 16 %, Triceratops 13 % | |
| Let the clip run on to the nearest such phase | | none: forward it is more, on or back about the same. The body stands, so the foot on the ground slides as the clip runs |

**What I built instead: the feet stay where the walk put them.** The slide comes from the change to a pose with all legs side by side. So a standing animal keeps the stance in which its walk ended, and the next walk goes on from that phase. A foot that is in the air is put down below its place.

- `WalkLegs` (new): one small table per species: when each foot is on the ground in the walk clip, the bones above the legs, and the phase in which an animal stands before its first walk.
- `StanceController` (new): a fourth, additive GeckoLib controller. It blends the stance in over the same 5 ticks in which the movement controller blends the legs out, so the sum does not move. At a start the same the other way round. It is built like the turn pose of Task 11.
- `DinoAnimator`: remembers the phase. The stance holds while the main controller plays an idle or nothing. Every other action (eat, drink, sit, rest, attack, call, death) ends it and blends as today.
- `RestartableAnimationController.followLegs` has a start phase; `Dinosaur.registerControllers` has one more line.
- No clip and no clip file is changed. The poses are those of the walk clip.

**Way of the feet over the ground, all feet of the animal together, in blocks** (`StandingFeetTest`: real model and clip files, real GeckoLib controllers, 12 stops spread over the walk cycle, 6 ticks from each start and stop):

| Adult | Stop before | Stop now | Worst stop before | Worst stop now | Start before | Start now |
| --- | --- | --- | --- | --- | --- | --- |
| Velociraptor | 0.71 | 0.06 | 0.94 | 0.16 | 0.88 | 0.06 to 0.14 |
| Gallimimus | 0.81 | 0.23 | 1.18 | 0.53 | 0.99 | 0.07 to 0.12 |
| Dilophosaurus | 1.18 | 0.19 | 1.71 | 0.35 | 0.36 | 0.06 to 0.08 |
| Tyrannosaurus | 1.78 | 0.32 | 2.32 | 0.98 | 2.29 | 0.05 |
| Tyrannosaurus, male files | 1.72 | 0.22 | 2.28 | 0.66 | 2.27 | 0.03 to 0.06 |
| Triceratops | 1.44 | 0.33 | 1.67 | 0.64 | 0.30 | 0.03 to 0.05 |
| Brachiosaurus | 2.27 | 0.41 | 2.95 | 0.55 | 1.16 | 0.16 to 0.21 |

What counts: a foot at most a sixteenth of a block (times the size) over the ground. In a walk, a foot that the clip swings to the front does not count, also when the clip lifts it less than that. The two start numbers are the first walk and the next one. What is left in a stop is mostly a foot that has just come down or is about to lift.

**What a player sees, and the lead should know:** animals no longer stand with their legs side by side. They stand as their last step left them, and before the first walk nearly side by side. Picture: `/tmp/claude-0/s/710832795560/scratchpad/t12feet/stances.png`, one row per species: today, before the first walk, and four stops (drawn from the model files, not by the game).

**Still as before:** the slide when an action begins or ends (eating, lying down, attack, call), at a change between walk and run, and at a stop straight from a run. The neck and head still go from the idle to the walk in 5 ticks (the head of the Brachiosaurus, 1.5 blocks, judge 1).

**Tests.** `StandingFeetTest` (5): the numbers above with the limit of a third of the old slide, the first start, the male files, no foot more than 0.2 blocks over or in the ground while standing (worst: Gallimimus 0.18, the others 0.09), each foot has a leg in the table. Unchanged and green on the tree: `LegPaceTest` 4 (one call has a new argument), `TurnPoseControllerTest` 4, `ControllerHandOverTest` 12, `RestartableAnimationControllerTest` 15, `MovementGaitTest` 31, `AnimationChoiceTest` 20, `IdleSwayTest` 4. The test puts the controllers together itself, because `DinoAnimator` needs a live animal: **the handlers in `DinoAnimator` have not run.** Not run either: the client scene, GameTests, `ArchitectureTest`, Checkstyle.

**What `TurnAndStartClientGameTest` should show**
- One line of the scene must change: `cycles()` counts from 0 when the walk clip was not there before ("A clip begins at its first frame"). It now begins in the phase of the stance, so that case must give 0 cycles.
- `start_0` to `start_1`: feet that are on the ground stay, one foot lifts. `stop_2` to `stop_3`: feet stay, a foot in the air goes straight down, and the animal stands in its stride, not with its legs side by side.
- Blocks per cycle as before.

### Part B: the step-turn (`turn.patch`, not in)

The walk clip gets the pace at which the feet cover their arc: turn of the drawn body in the tick × radius of the feet. At least the pace of today (0.75 of the walk), at most the steps per second of the animal's own run. The radius is measured from the models (`StepTurnTest`, 3 tests, green).

| Adult | Cycles per second today | The arc needs, at 5.8 / 10 degrees per tick | With the patch, at 5.8 / 10 | Its walk | Its run |
| --- | --- | --- | --- | --- | --- |
| Velociraptor | 0.86 | 0.25 / 0.43 | 0.86 / 0.86 | 1.15 | 2.16 |
| Gallimimus | 0.78 | 0.24 / 0.42 | 0.78 / 0.78 | 1.04 | 1.43 |
| Dilophosaurus | 0.53 | 0.20 / 0.34 | 0.53 / 0.53 | 0.70 | 1.25 |
| Tyrannosaurus | 0.35 | 0.26 / 0.45 | 0.35 / 0.45 | 0.47 | 0.78 |
| Triceratops | 0.42 | 0.82 / 1.41 | 0.82 / 1.12 | 0.56 | 1.12 |
| Brachiosaurus | 0.26 | 0.97 / 1.68 | 0.64 / 0.64 | 0.35 | 0.64 |

10 degrees per tick is the top turn of every adult; 5.8 is the mean of the scene. In the scene the Brachiosaurus would make about 0.96 cycles in its 30 ticks and not 0.39, two thirds of what its arc needs. The Tyrannosaurus stays near 0.53: its feet are only 0.6 blocks from its middle, so it already steps enough. **More steps do not stop the slide of a turn:** the walk clip steps forward and not sideways, and a foot on the ground still turns with the body. That needs a turn clip or feet that the code holds.

## Fix round 7: the five findings on the stance, and the walk that showed a run

Folder `/tmp/claude-0/s/710832795560/scratchpad/t12feet/`. `feet2.patch` is the whole of Part A new, 8 files, for the live `g6x` (16:49). `feet2-worktree.patch` is the same for the worktree: there the imports of `LegPaceTest` stand in another order. `late.patch` (2 files) is separate, on either. `turn2.patch` is Part B of round 6 on top of `feet2.patch`, still not in.

**The findings of `reviews/task-12-feet.md`**

1. **A blend that turns round.** `StanceController`: a blend out begins at the share that shows, and a blend in too. After a stop, an action within 1 to 3 ticks moves the feet at most 2.1 times as far per frame as in a whole blend, because the walk and the stance both go out then. A walk soon after an action: at most 0.06 blocks per frame more. The Brachiosaurus still jumps by up to 0.95 blocks when an action cuts the blend of its idle clip, and it does that with no stance too (0.98): its `misc.idle` has keys on the legs, and GeckoLib leaves a cut blend from the first frame of the clip. That is older than this package, and I did not touch it.
2. **Actions that leave the legs alone keep the stance.** `Stance.keepsLegs`, looked up once per started clip, asks `WalkLegs.canStandIn`: a clip keeps the stance when it turns no leg bone by more than 24 degrees and no bone above the legs by more than 12. All clips of the review's list keep it, and some with a small bend, such as `flinch` of four species. The two limits are measured from the clip files; they lie between the clips that go well with a stride and those that push a foot into the ground. The second one is for `attack2` of the Tyrannosaurus: with a stride a foot was 0.61 blocks off the ground.
3. **`sniffground` of the Brachiosaurus** now ends the stance, and its feet slide once at the start of that clip. So do `sniffground` of the Velociraptor and the Dilophosaurus. The test plays every clip that an animal plays while it stands, not only the idles, after 12 stops: no foot is more than 0.25 blocks over or in the ground, or it is as in the clip alone. The worst with a stance is 0.22 (`flinch` of the Gallimimus).
4. **The client scene.** The stance no longer plays `move.walk` for GeckoLib but an empty clip. That also ends a log warning about its sound keys. `LegFrames.walkSeconds` reads the controller `movement` only, and `AnimalScene.clips` skips `stance`. Both are changed in the worktree, and they compile together with `TurnAndStartClientGameTest`.
5. **The phase memory** is the new class `Stance`, used by `DinoAnimator` and `StandingFeetTest`. Without its parts the test fails: tried with no turned-round blend out, no turned-round blend in, no memory of the phase, every clip or no clip keeping the stance, and no stance at once for a new animal (before the last change of the limits). Two lines in `DinoAnimator` and the registration in `Dinosaur` still have no unit test; the client scene shows them.

Notes of the review: done are the Javadoc name, one point per phase, `blendSeconds`, one constant table, no blend for an animal that comes into view, and a walk after a run begins at 0 again. Not done: `required-tests.txt` (your lists).

**The numbers of round 6 hold** for the stops (within 0.02) and for the starts with the stance (at most 0.15). The old starts of the heavy species come out lower than in round 6 (Tyrannosaurus 2.04, Triceratops 0.27, Brachiosaurus 0.84), because the test now ends each stop by itself and starts from a full stand. A Brachiosaurus that eats (`eat1`) slides 0.47 blocks at the begin and end together, 0.23 with no stance: that is its idle clip, which has keys on the legs.

**Why the scene saw 0.343 cycles for the Brachiosaurus.** The legs moved, but in the run clip and not in the walk clip. In your frames one position packet came late: a still tick at tick 48, then 0.065, 0.065, and three ticks of 0.0867. The average went over the start of a run (0.0717). A walk of 0.065 is faster than the end of a run (0.0587), so the run clip stayed until the brake at tick 263. The 0.366 cycles of the stop came from the scene, which read the stance (finding 4). This is no fault of the stance: the pick between walk and run is as before the package. It can happen to every species, because each walks between those two limits.

**`late.patch`** cures it: in a walk, one still tick counts as one at the average, and the faster ticks after it count for less until its way is paid. The plan says that the gait pick and its hysteresis stay. The limits do, but the speed that they read changes, so it is your decision. New test `aLatePacketDoesNotMakeAWalkerRun` with the steps of your frames. Without the patch the scene can fail again when a packet is late.

**State, with each patch:** `common` compiles. `StandingFeetTest` 9, `LegPaceTest` 5 (new: 4 cycles from another phase), `MovementGaitTest` 31 (32 with `late.patch`). With `feet2.patch` also `TurnPoseControllerTest` 4, `ControllerHandOverTest` 12, `RestartableAnimationControllerTest` 15, `AnimationChoiceTest` 20, `IdleSwayTest` 4. **Not run: the client scene, a GameTest, `ArchitectureTest`, Checkstyle, the handlers in `DinoAnimator`.**

## Moving picture of the turn (job 1 after the lead's answer)

`/home/user/Project-Nublar/.claude/worktrees/f2.2/build/concept/f2.2/turn.gif`: 1268 x 506, 20 frames per second, a loop
of 7 s, 6.5 MB. Three panels with one camera: "Today", "Legs step more" (turn2.patch), "Turns slower". Each animal turns
half round, stands, and turns half round again, so that the heading fits at the loop; the last 4 frames dissolve into the
first. One square of the ground is one block. Red marks show where a foot went over the ground while it stood on it.

All three panels are computed. None is taken from the game. Model, texture and walk clip are the files of the mod
(`clip_draft.py`). The turn comes from the formulas of `TurnEasing`: top turn 10 for the first two panels (28 ticks), 3.33
for the third (60 ticks; this value was searched to get 3 s). The leg rates are those of `DinoAnimator`. The computed
"Today" makes 0.37 walk cycles in 28 ticks, the game scene measured 0.38 in 30. All three stop as in feet2. The tail and
the head do not move by themselves (Molang counts as time 0, no head look).

Script: `S/t12feet/turn_gif.py`, then `turn_save.py`.

## Fix round 8 (job 2): the stance, and the way back to the default pose

The lead chose: "B but let them return to the default pose when possible." Files in
`/tmp/claude-0/s/710832795560/scratchpad/t12feet/`: `feet3.patch` for `S/g7a`, `feet3-worktree.patch` for the worktree (only the
imports of `LegPaceTest` differ). Both hold the whole stance of `feet2.patch` and replace it. 8 files.

**What exists, checked first**

- An idle clip does nothing to the stance, except `sniffground` (Velociraptor, Dilophosaurus, Brachiosaurus) and `scratch`:
  they turn the legs far, so the stance ends and the feet slide once.
- The walk clip alone gives no way back. In its swing a foot passes the default place almost on the ground (bipeds at most
  0.02 blocks up). A step made from it slid as far as a plain blend, or farther.
- Other clips of the same species have a bent leg with the foot straight above the default place. Example: the Velociraptor in
  `pounce`, the Brachiosaurus in `rest` and `drink`. That is the way used.

**How it works.** An animal stands for 3 seconds as its walk left it (`StanceController.STANDS_SECONDS`, a guess). Then each leg
makes one step, one after the other in the order of the walk: blend to the bent leg, carry the foot to its default place, blend
the bend out. A step takes as long as the swing of that leg in the walk clip. All legs: Velociraptor 0.9 s, Dilophosaurus 1.3 s,
Tyrannosaurus 1.4 s, Gallimimus 1.7 s, Triceratops 5.0 s, Brachiosaurus 5.0 s. There is no new clip and no new motion key in a
file. The poses are points of existing clips, listed in `WalkLegs` (clip, point, share), and the code blends between them. The
choice of these points is mine, not the artist's.

**Slide of the feet on the way back,** blocks, adults, mean of 12 stops (`StandingFeetTest.wayBack`). A foot counts as on the
ground below one model pixel.

| Species | Plain blend, all feet | Now, all feet | Worst stop | Per foot |
| --- | --- | --- | --- | --- |
| Velociraptor | 0.71 | 0.11 | 0.16 | 0.07 / 0.04 |
| Gallimimus | 0.81 | 0.13 | 0.31 | 0.09 / 0.04 |
| Dilophosaurus | 1.17 | **0.74** | 0.97 | 0.40 / 0.34 |
| Tyrannosaurus | 1.78 | 0.15 | 0.37 | 0.12 / 0.03 |
| Triceratops | 1.43 | 0.47 | 0.61 | 0.04 / 0.15 / 0.13 / 0.16 |
| Brachiosaurus | 2.26 | 0.44 | 0.65 | 0.17 / 0.16 / 0.05 / 0.06 |

**Not solved: the Dilophosaurus.** I searched its clips; none bends a leg with the foot well above the default place. The nearest
is `swim`, and its feet still drag. The cure is a clip by the artist, or no way back for this species.

**The price: the first steps after a long stand.** From the default pose no phase of the walk fits all feet. Slide of all feet in
the first 6 ticks of a walk, from the stance / from the default pose / before this work: Velociraptor 0.14 / 0.16 / 0.88,
Gallimimus 0.12 / 0.04 / 0.99, Dilophosaurus 0.07 / 0.31 / 0.36, Tyrannosaurus 0.04 / 0.23 / 2.04, Triceratops 0.04 / 0.08 / 0.27,
Brachiosaurus 0.15 / 0.50 / 0.84. A walk that starts in the middle of the way back slides up to 0.82 (Brachiosaurus), 0.53
(Tyrannosaurus), 0.51 (Dilophosaurus), 0.41 (Triceratops), 0.25 or less for the others.

**Changed against feet2.** Before its first walk, and after an action that moved the legs, an animal now has the default pose and
not the phase of the table. `startPhase` is now the phase in which a walk from the default pose begins; new values for
Dilophosaurus 0.042, Triceratops 0.396, Brachiosaurus 0.188. An animal that walks on before the way back begins goes on from where
its legs are, as in feet2. In the way back it goes on from the old phase in the first half and from `startPhase` in the second.

**The two MUST FIX of `reviews/task-12-feet.md`** are in, and these tests hold them (`StandingFeetTest`):

1. Legs jump when a blend turns round: `noFootJumpsWhenABlendTurnsRound`.
2. Actions that leave the legs alone slid the feet: `anActionThatDoesNotMoveTheLegsKeepsTheStance`.

**Tests.** New: `theLegsGoBackToTheDefaultPoseAndTheFeetDoNotSlide`, `noFootJumpsWhenAWalkStartsWhileTheLegsGoBack`,
`everySpeciesHasTheClipsThatLiftItsLegs` (also the male Tyrannosaurus). Changed limits, please look at them:

- `theFeetStayWhereTheyAreInTheFirstStart` is now `theFeetSlideLessInAStartFromTheDefaultPose`: below 0.9 of the old slide, was a
  third (see "The price").
- `anActionThatDoesNotMoveTheLegsKeepsTheStance`: factor 3.3 on the slide of the idle clip alone, was 2.1. It matters only for the
  Brachiosaurus. The stops fall in other phases now; over all 12 stops the range is as before (0.43 to 0.73, feet2 0.43 to 0.76).
- `noFootStandsInTheAirOrInTheGroundInAnyClip` looks at 40 ticks, was 80, because a foot is lifted later on purpose.
- In the new test the Dilophosaurus may keep 0.7 of the slide of a plain blend, the others 0.34.

**State.** On `S/g7a` with `feet3.patch` (tree `t12feet/tree7`) `common` compiles. `StandingFeetTest` 12, `LegPaceTest` 5,
`TurnPoseControllerTest` 4, `ControllerHandOverTest` 12, `RestartableAnimationControllerTest` 15, `MovementGaitTest` 32,
`AnimationChoiceTest` 20, `IdleSwayTest` 4: all pass. Five trials with one part taken out (no way back, no lift, each MUST FIX,
no `startPhase`) each make `StandingFeetTest` fail. Not run: the client scene, GameTests, `ArchitectureTest`, Checkstyle, a build
of the worktree with the patch. `turn2.patch` was made on feet2 and does not count as checked on feet3.

A moving picture of the steps, computed and not from the game: `t12feet/return.gif` (Dilophosaurus, Tyrannosaurus,
Brachiosaurus; it waits 1 s and not 3 s). Checked by eye at four moments.

## Fix round 9: the quieter way back (`feet4.patch`)

The lead on `return.gif` of round 8: "make it more subtle". Files in `/tmp/claude-0/s/710832795560/scratchpad/t12feet/`:
`feet4.patch` for `S/g7e`, `feet4-worktree.patch` for the worktree (only the imports of `LegPaceTest` differ). Whole, 8 files, replaces
`feet3.patch`.

**What is quieter**

- A foot comes up only by some pixels and goes straight to its place. Each part of the step starts and ends softly.
- One leg at a time, with a rest of 0.5 s between. A step takes 1.5 times the swing of the walk. Both values are guesses.
- The first step comes after 3 to 5 seconds, by entity id. Any two of seven animals with ids in a row are at least 0.15 s apart.
- The body does not move for the steps. Its own small offset from the walk (at most 0.3 blocks) now goes in the blend of the stop, as
  before this work, and the uppermost bone of each leg keeps the distance, so the feet stay. The Velociraptor also turns its body
  by up to 3.5 degrees in the walk; that part is not made up for, and its stop slides 0.11 and not 0.06.
- Other poses are borrowed, with less strength. Some are the pose of the other leg, mirrored. The list is in `WalkLegs`.

**Height of the lifted foot over the ground,** blocks, mean of 12 stops (highest). Computed from model and clips; the height at which
the foot stands is in it.

| Species | Before | Now | In pixels of the model now |
| --- | --- | --- | --- |
| Velociraptor | 0.25 / 0.26 (0.34) | 0.10 / 0.09 (0.16) | 3 (4) |
| Gallimimus | 0.29 / 0.23 (0.38) | 0.12 / 0.12 (0.21) | 2 (3) |
| Dilophosaurus | 0.23 / 0.23 (0.48) | 0.10 / 0.10 (0.15) | 2 (3) |
| Tyrannosaurus | 0.32 / 0.26 (0.34) | 0.15 / 0.15 (0.15) | 2 (2) |
| Triceratops, front / hind | 0.33, 0.43 / 0.18, 0.20 (0.59) | 0.17, 0.17 / 0.16, 0.18 (0.24) | 2 (3) |
| Brachiosaurus, front / hind | 0.40, 0.51 / 0.48, 0.59 (0.67) | 0.19, 0.20 / 0.22, 0.16 (0.24) | 2 (2) |

**Slide on the way back,** all feet, mean of 12 stops (worst stop), and the time of all steps

| Species | Plain blend | feet3 | feet4 | Per foot | Time |
| --- | --- | --- | --- | --- | --- |
| Velociraptor | 0.71 | 0.11 | 0.08 (0.16) | 0.03 / 0.04 | 1.8 s |
| Gallimimus | 0.81 | 0.13 | 0.14 (0.41) | 0.03 / 0.10 | 3.1 s |
| Dilophosaurus | 1.17 | 0.74 | 0.35 (1.09) | 0.18 / 0.17 | 2.4 s |
| Tyrannosaurus | 1.78 | 0.15 | 0.10 (0.31) | 0.06 / 0.04 | 2.6 s |
| Triceratops | 1.43 | 0.47 | 0.38 (0.53) | 0.04 / 0.11 / 0.12 / 0.11 | 9.0 s |
| Brachiosaurus | 2.26 | 0.44 | 0.26 (0.72) | 0.03 / 0.05 / 0.14 / 0.04 | 9.1 s |

**The Dilophosaurus has a way back.** Its `eat1` lifts the right foot by some pixels; the left leg takes the same pose mirrored. In one
of the 12 stops both feet still drag (1.09).

**Not better than feet3:** the first steps of a walk after a long stand, and a walk that starts in the middle of the way back (at most
0.75 blocks for the Brachiosaurus, 0.64 Tyrannosaurus, 0.51 Dilophosaurus, 0.41 Triceratops). The way back takes longer now, so
the second case comes more often.

**The second review**

- MUST FIX, arms count as legs: cured in `canStandIn`. `theClipsOfAStandingAnimalKeepTheStance` uses the whole clips and requires
  `misc.idle` of every species, and the test animals now play their arms too.
- SHOULD, limit of the first start: 0.9 Dilophosaurus, 0.65 Brachiosaurus, 0.34 the rest.
- Notes: the foot of the Dilophosaurus no longer passes 180 degrees (widest angle of a leg bone now 72). New test
  `noFootJumpsWhenAnActionCutsTheWayBack`. A missing walk clip no longer breaks `stanceClip`. The table keeps the legs in the order of the walk.

**Which clips keep the stance.** Round 7 was wrong for four of them; this is the answer of the code for the whole clips.

| Species | Clips that end it; all others that an animal plays while it stands keep it |
| --- | --- |
| Velociraptor | attack2, dead, drink, eat1, rest, restidle, scratch, sniffground |
| Gallimimus | attack2, drink |
| Dilophosaurus | dead, drink, eat1, sniffground |
| Tyrannosaurus, both files | attack2, dead, drink, eat1, getup, rest, restidle, roar |
| Triceratops | dead, drink, rest, roar |
| Brachiosaurus | Drinking2, attack1, dead, drink, flinch, getup, rest, restidle, roar, sniffground |

**The four loosened limits.** Back to the old value: the foot height test (80 ticks), the slide in an action (2.1; it now takes the mean
of all stops, not one), and the way back of the Dilophosaurus (a third, as the others). Not back: the first start for the Dilophosaurus
and the Brachiosaurus.

**State.** `S/g7e` with `feet4.patch` (tree `t12feet/tree8`): `common` compiles. `StandingFeetTest` 16, `LegPaceTest` 5,
`TurnPoseControllerTest` 4, `ControllerHandOverTest` 12, `RestartableAnimationControllerTest` 15, `MovementGaitTest` 32,
`AnimationChoiceTest` 20, `IdleSwayTest` 4: all pass. After that run only two comments in `StanceController` changed. Trials with one
part taken out each make `StandingFeetTest` fail: no lift, no spread between the animals of a herd, the body not made up for in the
legs, each MUST FIX of the first review, the MUST FIX of the second. No new import between packages of the mod in the main code. Not
run: the client scene, GameTests, `ArchitectureTest`, Checkstyle, a build of the worktree with the patch.

**Picture.** `/home/user/Project-Nublar/.claude/worktrees/f2.2/build/concept/f2.2/return.gif`: 744 x 906, 20 frames per second, 7.6 MB,
before (feet3) and now (feet4), Dilophosaurus, Tyrannosaurus, Brachiosaurus. Computed from model, texture and clip files, not from
the game. The wait is cut to 1 s and the picture says so. Checked by eye at six moments.

## Fix round 10: smoother legs (`feet5-delta.patch`)

The lead on the picture of round 9: "the movement is a little robotic, needs to be smoother", then "focus on the legs please".
`/tmp/claude-0/s/710832795560/scratchpad/t12feet/feet5-delta.patch`, on `S/g9a`, 4 files: `StanceController`, `WalkLegs`,
`RestartableAnimationController`, `StandingFeetTest`.

**What made it robotic, measured in the frames**

- The stop was the worst place, not the way back: a foot in the air went down in 5 ticks at an even speed, from a stand to 2 blocks per
  second and back, in one frame each. The change was 2 to 12 times as large as in the way back, but for the Velociraptor.
- In the way back: a pause of 0.5 s between two legs, and each step in three parts, with a halt between them.

**What is new**

- **Stop:** a foot in the air is put down in 0.45 s (a guess, was 0.25) on one soft curve. The body settles into its default pose in the
  same time, and the legs make up for it, so the feet stay.
- **Way back:** lift, way and landing of a leg are one curve over the whole step, with no speed and no change of speed at both ends. All
  bones of a leg start and end with it; the foot bone follows by 3 % of the step, so it rolls a little. More delay between the joints,
  as in a walk, made the feet drag (tried with 4 % and 8 % per joint: up to 12 times the slide), because the lift is so low.
- **No pause:** the next leg starts before the last one is down. A biped after 82 % of a step, so one foot is always on the ground; a
  quadruped after 60 %, in the order of its walk. All values are guesses.
- **Start of a walk:** the blend into a walk or run is soft and not even. Only for the clips that follow the legs; other blends are as
  before.

**Largest change of the speed from one frame to the next,** at 60 frames per second, mean of 12 stops, before / now

| Species | Foot, stop (blocks/s) | Foot, way back | Leg bone, stop (degrees/s) | Leg bone, way back | In the walk clip itself: foot, bone |
| --- | --- | --- | --- | --- | --- |
| Velociraptor | 0.51 / 0.17 | 0.58 / 0.19 | 202 / 24 | 48 / 23 | 2.95, 536 |
| Gallimimus | 1.54 / 0.29 | 0.13 / 0.06 | 209 / 25 | 8 / 5 | 5.66, 1017 |
| Dilophosaurus | 1.10 / 0.18 | 0.47 / 0.24 | 234 / 28 | 27 / 18 | 2.91, 352 |
| Tyrannosaurus | 1.80 / 0.30 | 0.37 / 0.15 | 193 / 23 | 13 / 7 | 1.66, 257 |
| Triceratops | 1.55 / 0.34 | 0.21 / 0.30 | 149 / 18 | 7 / 10 | 3.48, 658 |
| Brachiosaurus | 1.81 / 0.29 | 0.18 / 0.17 | 73 / 9 | 4 / 7 | 4.90, 178 |

The way back of the two quadrupeds is as smooth as before but takes less than half the time.

**First 10 ticks of a walk,** foot, before / now. The corners of the walk clip are in it: from the stance Velociraptor 2.15 / 2.04,
Gallimimus 3.45 / 3.29, Dilophosaurus 2.00 / 1.63, Tyrannosaurus 2.10 / 0.88, Triceratops 1.61 / 0.86, Brachiosaurus 2.08 / 0.75; from
the default pose 2.82 / 2.16, 2.57 / 2.65, 2.24 / 1.64, 3.34 / 2.07, 2.77 / 0.90, 5.09 / 1.63.

**Slide, lift and time of the way back,** feet4 / now

| Species | Slide of all feet, mean (worst) | Highest lift | Time of all steps |
| --- | --- | --- | --- |
| Velociraptor | 0.08 (0.16) / 0.06 (0.12) | 0.17 / 0.16 | 1.8 / 1.5 s |
| Gallimimus | 0.14 (0.41) / 0.09 (0.30) | 0.23 / 0.22 | 3.1 / 2.7 s |
| Dilophosaurus | 0.35 (1.09) / 0.10 (0.13) | 0.15 / 0.18 | 2.4 / 2.0 s |
| Tyrannosaurus | 0.10 (0.31) / 0.06 (0.07) | 0.15 / 0.17 | 2.6 / 2.2 s |
| Triceratops | 0.38 (0.53) / 0.29 (0.37) | 0.22 / 0.22 | 9.0 / 4.1 s |
| Brachiosaurus | 0.26 (0.72) / 0.19 (0.47) | 0.22 / 0.21 | 9.1 / 4.0 s |

The lift takes 1.4 times the bend of `eat1` for the Dilophosaurus, more than the clip itself has, and that ends its drag.

**Costs.** The middle of a soft blend is quicker than an even one. The Brachiosaurus slides 0.57 in the start from the default pose (was
0.50), and up to 0.85 when a walk starts in the middle of the way back (was 0.75; looked at every 14 ticks). The others are at 0.38 or
less there.

**Tests.** New: `theSpeedOfALegHasNoCorner`. Changed: the stop is measured over 10 ticks (was 6), because it lasts longer, with the same
limits; the limit of a foot in one frame when a walk cuts the way back is 0.25 (was 0.2), for the reason under "Costs". Notes of the third
review: that test goes on until 200 ticks, the male Tyrannosaurus is in the test of the way back, and `WalkLegs` has the comment on the
thigh names of the Velociraptor.

**State.** `S/g9a` with `feet5-delta.patch` (tree `t12feet/tree9`): `common` compiles. `StandingFeetTest` 17, `LegPaceTest` 5,
`TurnPoseControllerTest` 4, `ControllerHandOverTest` 12, `RestartableAnimationControllerTest` 15 (its tests are not touched),
`MovementGaitTest` 32, `AnimationChoiceTest` 20, `IdleSwayTest` 4: all pass. The new test fails with the even blend of the stop and with
steps that have corners. No new import between packages of the mod. Not run: the client scene, GameTests, `ArchitectureTest`,
Checkstyle.

**Picture.** `/home/user/Project-Nublar/.claude/worktrees/f2.2/build/concept/f2.2/smooth.gif`: 772 x 780, 25 frames per second, slowed
down to 5/8, 17 MB. The same as a film: `t12feet/smooth.mp4`, 1.2 MB. Walk, stop, way back, feet4 left and new right. The legs are the
frames of the real controllers of both trees, with GeckoLib and without the game (`t12feet/dump`); the other bones play the walk and
`misc.idle`. The wait is cut to 1 s. The old Brachiosaurus is not done when the picture starts again: it took 9 s. Checked by eye at six
moments.

## Fix round 11: no leg jump when a walk clip starts in the blend of the last one (`feet6-delta.patch`)

The lead took the film of round 10. This cures the SHOULD of the fourth review. `/tmp/claude-0/s/710832795560/scratchpad/t12feet/feet6-delta.patch`
on `S/g10a`, 5 files: `RestartableAnimationController`, `StanceController`, `DinoAnimator` (a comment only), and the tests
`StandingFeetTest` and `RestartableAnimationControllerTest`.

**Cure.** When a clip starts while the blend to rest still runs, it blends in from the old pose times the share that shows, and not from
the empty clip. It holds for every controller of this class, so for the turn pose too. The stance controller says no: it already starts at
the share that shows.

**Farthest way of a foot in one frame** (40 frames per second), worst of 12 stops, blocks. A turn starts 1 / 2 / 3 / 4 ticks after a stop,
and so soon after another turn; before and now. The last column is the same start 20 ticks later, with no blend left.

| Species | After a stop, before | Now | After a turn, before | Now | 20 ticks later: stop, turn |
| --- | --- | --- | --- | --- | --- |
| Velociraptor | 0.38 / 0.26 / 0.14 / 0.20 | 0.17 / 0.15 / 0.15 / 0.20 | 0.50 / 0.38 / 0.26 / 0.15 | 0.17 / 0.16 / 0.15 / 0.15 | 0.19, 0.18 |
| Gallimimus | 0.46 / 0.32 / 0.18 / 0.18 | 0.19 / 0.17 / 0.16 / 0.18 | 0.60 / 0.44 / 0.31 / 0.17 | 0.21 / 0.19 / 0.18 / 0.16 | 0.16, 0.16 |
| Dilophosaurus | 0.62 / 0.41 / 0.20 / 0.11 | 0.14 / 0.14 / 0.12 / 0.11 | 0.84 / 0.62 / 0.40 / 0.20 | 0.11 / 0.14 / 0.14 / 0.13 | 0.10, 0.10 |
| Tyrannosaurus | 0.89 / 0.60 / 0.32 / 0.18 | 0.19 / 0.19 / 0.19 / 0.18 | 1.20 / 0.91 / 0.63 / 0.34 | 0.20 / 0.20 / 0.18 / 0.16 | 0.16, 0.16 |
| Triceratops | 0.47 / 0.32 / 0.17 / 0.11 | 0.10 / 0.10 / 0.10 / 0.11 | 0.58 / 0.44 / 0.29 / 0.14 | 0.10 / 0.10 / 0.10 / 0.10 | 0.13, 0.13 |
| Brachiosaurus | 0.78 / 0.51 / 0.26 / 0.19 | 0.18 / 0.18 / 0.16 / 0.19 | 1.01 / 0.74 / 0.47 / 0.23 | 0.12 / 0.16 / 0.17 / 0.15 | 0.22, 0.15 |

**Tests.** New: `noFootJumpsWhenTheLegsStepOnBeforeTheLastWalkIsGone`, red without the cure (Velociraptor 0.38). The test animal can turn
on the spot now, and a turn does not wait for the hold of the gait. The limit of a foot in one frame is per species, here and in
`noFootJumpsWhenAWalkStartsWhileTheLegsGoBack`: Velociraptor and Triceratops 0.21, Gallimimus 0.23, Dilophosaurus 0.19, Tyrannosaurus
0.25, Brachiosaurus 0.3 (it needs 0.28 when a walk cuts the way back; the old limit let it have 0.36).

**A changed expected number.** `RestartableAnimationControllerTest.aWalkThatStartsDuringTheBlendBlendsIn` asked for this very jump: "from
the empty clip's pose: rest", 0. It now asks for the next step of the blend to rest. Its name and the rest of it stay.

**State.** `S/g10a` with `feet6-delta.patch` (tree `t12feet/tree10`): `common` compiles. `StandingFeetTest` 18,
`RestartableAnimationControllerTest` 15, `LegPaceTest` 5, `TurnPoseControllerTest` 4, `ControllerHandOverTest` 12, `MovementGaitTest` 32,
`AnimationChoiceTest` 20, `IdleSwayTest` 4: all pass. Not run: the client scene, GameTests, `ArchitectureTest`, Checkstyle.

## Fix round 12: the start from the default pose (`feet7-delta.patch`), and a wrong number of mine

**Correction.** Earlier rounds say that the feet of a Brachiosaurus slide 0.50 to 0.57 blocks in a start from the default pose, against
0.84 before the work. **That was wrong.** The measure left out each foot that the walk clip has in its swing, however low it is, and the
clip swings some feet under one pixel. With every foot under one pixel, feet6 had 2.23 against 2.04 before the work, so it was worse;
Triceratops 1.57 against 1.25 and Dilophosaurus 1.02 against 0.88 too. All my numbers of a start in rounds 6 to 11, also from the held
stance, have the same gap. The slide of a stop is not affected: the test leaves out a foot only while the legs walk or turn.

`/tmp/claude-0/s/710832795560/scratchpad/t12feet/feet7-delta.patch` on `S/g13`, 4 files: `Stance`, `StanceController`, `WalkLegs`,
`StandingFeetTest`. Tree: `t12feet/feet7`.

**Cure.** When a walk starts from the default pose, the legs that the walk has in the air get the small bend of the way back, for 8 ticks
on one smooth curve, with a share per species (`WalkLegs.startLift`: Velociraptor 0.75, Triceratops and Brachiosaurus 0.6, others 1). The
walk now begins in another phase: Velociraptor 0.229, Gallimimus 0.292, Dilophosaurus 0.417, Tyrannosaurus 0.333, Triceratops 0.083,
Brachiosaurus 0.229. There is no lift while a stance still blends out, or when a walk starts in the way back.

**Way of all feet under one pixel in a start from the default pose,** blocks, from the real controllers without the game.

| Species | 6 ticks: before the work / feet6 / now | 14 ticks: before the work / feet6 / now | Highest foot in 8 ticks, now (way back) |
| --- | --- | --- | --- |
| Velociraptor | 0.91 / 0.39 / 0.24 | 1.67 / 1.22 / 1.06 | 0.17 (0.17) |
| Gallimimus | 1.17 / 0.79 / 0.34 | 2.95 / 1.64 / 1.27 | 0.12 (0.23) |
| Dilophosaurus | 0.88 / 1.02 / 0.70 | 1.78 / 2.23 / 1.14 | 0.15 (0.18) |
| Tyrannosaurus | 2.21 / 0.47 / 0.68 | 2.63 / 1.55 / 0.74 | 0.15 (0.17) |
| Triceratops | 1.25 / 1.57 / 0.59 | 1.91 / 1.98 / 0.86 | 0.20 (0.22) |
| Brachiosaurus | 2.04 / 2.23 / 1.03 | 2.75 / 3.43 / 1.66 | 0.23 (0.22) |

The Tyrannosaurus is worse than feet6 in the first 6 ticks and better over 14.

**From the held stance,** the same measure, mean of 12 stops. feet7 does not aim at this start; the small changes come with it.

| Species | 6 ticks: before the work / feet6 / now (worst stop now) | 14 ticks: before the work / feet6 / now |
| --- | --- | --- |
| Velociraptor | 0.91 / 0.40 / 0.34 (0.67) | 1.67 / 1.11 / 1.13 |
| Gallimimus | 1.17 / 0.49 / 0.51 (1.00) | 2.95 / 1.95 / 1.99 |
| Dilophosaurus | 0.88 / 0.29 / 0.27 (0.38) | 1.78 / 1.34 / 1.31 |
| Tyrannosaurus | 2.21 / 0.34 / 0.31 (0.80) | 2.63 / 0.81 / 0.76 |
| Triceratops | 1.25 / 0.37 / 0.37 (0.59) | 1.91 / 0.93 / 0.93 |
| Brachiosaurus | 2.04 / 0.38 / 0.37 (0.60) | 2.76 / 0.63 / 0.61 |

**Limits of this result.** The measure has a hard edge at one pixel. The near-ground hind foot of the Brachiosaurus passes just over it, so
a part of its gain is a foot that clears the ground by little (share 0.55 gives 1.46 and 2.09, share 0.6 gives 1.03 and 1.66). A share of
0.8 to 0.9 slides less (0.8 and 1.1 to 1.2), but lifts the foot to 0.31 to 0.40, above the way back.

**Tests.** `noFootDragsMoreThanBeforeInAStartFromTheDefaultPose` replaces `theFeetSlideLessInAStartFromTheDefaultPose`, which had the
wrong measure. Limits: below 0.8 of the start before the work, the Brachiosaurus below 0.65, in 6 and in 14 ticks; no foot above 0.25;
the limit for one frame as before. It is red on the code of feet6 (at the Dilophosaurus, the first species that fails). It was not run on
feet7 with only the lift taken out; the measuring tool gives 2.08 and 2.88 for the Brachiosaurus then, which is over the limit.
`noFootJumpsWhenAShortWalkFromTheDefaultPoseEnds` is new; it is green on feet6 too. The lift of the hind legs of the Triceratops on the way
back is 0.8 and not 0.85 of the pose: a foot was at the height limit of 0.25 in one clip (`sniffground`, stop 5).

`theFeetStayWhereTheyAreWhenAnAnimalStopsAndWalksOn` still has the old measure for the start after a stop. The numbers of that start above
come from the measuring tool; no test holds them.

## Fix round 13: a softer start (`feet8-delta.patch`)

The lead saw a jolt in `start.mp4`. It was the blend of 5 ticks from the default pose into the walk, not the walk clip.

`/tmp/claude-0/s/710832795560/scratchpad/t12feet/feet8-delta.patch` on `S/g18`, 7 files: `DinoAnimator`, `MovementGait` (comment only),
`RestartableAnimationController`, `Stance`, `StanceController`, `WalkLegs`, `StandingFeetTest`. Tree: `t12feet/feet8`.

**What changed**
- A walk from the default pose blends in over 13 ticks, and from the held stance over 10, soft at both ends, for all bones. 12 was not
  taken: GeckoLib counts 12 ticks as 13 and ends such a blend at 12/13 with a step.
- When the legs step faster than the clip was made for, the blend and the lift go faster too, down to 5 ticks.
- These blends can outlast the shortest walk (8 ticks). A stop, a switch to the run or an action inside one goes on from the pose that shows.
- The stance controller no longer uses GeckoLib's blend in. It begins with what it showed on the frame before, so a cut lift does not jump.
- New start phase and lift: Velociraptor 0.813 / 1, Gallimimus 0.938 / 1, Dilophosaurus 0.188 / 1, Tyrannosaurus 0.333 / 1 (as before),
  Triceratops 0.083 / 0.6 (as before), Brachiosaurus 0.083 / 0.75.
- From the review: no lift starts or goes on while an action plays, and `Stance.play` starts the lift in an `if`.

**Greatest pose change in one tick of a start, against that of the steady walk** (all bones together; largest single bone; largest foot way)

| Species | Before the work | feet7 | Now, from the default pose | Now, from the held stance (worst of 12 stops) |
| --- | --- | --- | --- | --- |
| Velociraptor | 0.98; 0.98; 0.96 | 0.98; 0.96; 0.94 | 1.00; 0.99; 0.90 | 1.25; 1.10; 0.98 |
| Gallimimus | 0.90; 0.75; 0.89 | 1.01; 1.00; 0.99 | 0.90; 0.74; 0.93 | 1.00; 1.00; 0.99 |
| Dilophosaurus | 1.22; 1.28; 1.00 | 1.22; 1.40; 1.00 | 0.90; 0.97; 0.99 | 1.00; 1.05; 1.03 |
| Tyrannosaurus | 1.74; 0.93; 0.87 | 1.96; 1.34; 0.74 | 0.67; 0.39; 0.35 | 1.14; 1.00; 0.92 |
| Triceratops | 0.71; 0.40; 1.00 | 1.06; 0.44; 0.85 | 0.49; 0.37; 0.78 | 0.90; 0.86; 0.85 |
| Brachiosaurus | 2.22; 0.84; 1.01 | 1.92; 1.37; 0.79 | 0.73; 0.55; 0.60 | 0.66; 0.61; 0.59 |

**Way of all feet under one pixel, blocks,** before the work / feet7 / now

| Species | Default pose, 6 ticks | Default pose, 14 ticks | Held stance, 6 ticks | Held stance, 14 ticks |
| --- | --- | --- | --- | --- |
| Velociraptor | 0.91 / 0.24 / 0.09 | 1.67 / 1.06 / 0.51 | 0.91 / 0.34 / 0.45 | 1.67 / 1.13 / 1.43 |
| Gallimimus | 1.17 / 0.34 / 0.18 | 2.95 / 1.27 / 1.77 | 1.17 / 0.51 / 0.44 | 2.95 / 1.99 / 1.97 |
| Dilophosaurus | 0.88 / 0.70 / 0.16 | 1.78 / 1.14 / 1.65 | 0.88 / 0.27 / 0.29 | 1.78 / 1.31 / 1.55 |
| Tyrannosaurus | 2.21 / 0.68 / 0.14 | 2.63 / 0.74 / 0.53 | 2.21 / 0.31 / 0.17 | 2.63 / 0.76 / 0.79 |
| Triceratops | 1.25 / 0.59 / 0.20 | 1.91 / 0.86 / 0.57 | 1.25 / 0.37 / 0.27 | 1.91 / 0.93 / 0.91 |
| Brachiosaurus | 2.04 / 1.03 / 0.29 | 2.75 / 1.66 / 1.25 | 2.04 / 0.37 / 0.19 | 2.76 / 0.61 / 0.60 |

**The price.** Over 14 ticks the Gallimimus and the Dilophosaurus drag more than in feet7 from the default pose (1.77 against 1.27, 1.65
against 1.14), and the Velociraptor and the Dilophosaurus from the held stance (1.43 against 1.13, 1.55 against 1.31). None is worse than
before the work. The Dilophosaurus is close to it (0.93 of it).

**Highest foot** in the first 8 ticks: 0.07, 0.11, 0.10, 0.12, 0.11, 0.19 in the order of the table; in the first 14 ticks at most 0.21
(Brachiosaurus), and that is with the walk's own swing. The way back lifts by 0.17 to 0.23.

**Kinks of the clips, for the artist.** The start of the Brachiosaurus has no kink of note (15 degrees/s from one hundredth of a second to the
next). The steady walks have these, at the times of linear keys, measured on the playing clip: Brachiosaurus `ankleRight` and `footLeftFront` at 3.21 s, `ankleLeft` at 0.38 s, `forearmLeft` at 3.88 s; Triceratops `footRightFront`
at 2.08 s, `footLeftFront` at 0.75 s, `ankleRight` at 1.46 s, `footRightRear` at 2.16 s; Tyrannosaurus `footLeft` at 1.29 s, `footRight` at
0.46 s, `forearmRight` and `forearmLeft` at 1.67 s; Dilophosaurus `footRight` and `calfRight` at 0.33 s, `footLeft` and `calfLeft` at 1.00 s;
Gallimimus `footLeft` and `legLowerLeft` at 1.65 s, `legMiddleLeft` at 1.44 s, `footRight` at 0.65 s; Velociraptor `footLeft` at 1.09 s,
`footRight` and `ankleRight` at 0.38 s, `ankleLeft` at 1.00 s.

**Tests.** New: `theBodyGoesSoftlyIntoTheWalk` (at most 1.1 of the steady walk) and `aQuickStartBlendsFaster`. Changed limits:
`noFootDragsMoreThanBeforeInAStartFromTheDefaultPose` has a limit per species and span; `theFeetStayWhereTheyAreWhenAnAnimalStopsAndWalksOn`
counts every foot in the start (below 0.6 for the Velociraptor and the Dilophosaurus, 0.4 for the others, was a third with the old measure);
`noFootJumpsWhenAShortWalkFromTheDefaultPoseEnds` goes to 15 ticks (was 10), so it cuts the blend and the lift. No test covers the rule that
no lift plays under an action.
Of the cuts inside a blend only the stop has a test; the switch to the run and an action there have none.

**Run on the final tree:** StandingFeetTest 21, RestartableAnimationControllerTest 15, ControllerHandOverTest 12, TurnPoseControllerTest 4,
MovementGaitTest 32, LegPaceTest 5, AnimationChoiceTest 20, IdleSwayTest 4, all green. With both blends set to 5 ticks three tests are red
(`theBodyGoesSoftlyIntoTheWalk`, `noFootDragsMoreThanBefore...`, `noFootJumpsWhenAWalkStartsWhileTheLegsGoBack`). Not run: client scene,
GameTests, ArchitectureTest, Checkstyle, Gradle.

**Clip:** `build/concept/f2.2/start2.mp4` and `.gif`, 176 frames of 40 ms each. Change of the picture per frame at 5/8 speed, greatest value in
the start: before the work 3.0, feet7 1.9, now 1.2; the steady walk reaches 1.5. "Before the work" is drawn with today's soft blend curve of
5 ticks; the real one then was even.

## Fix round 14: the old pose becomes numbers at a cut (`feet9-delta.patch`)

`/tmp/claude-0/s/710832795560/scratchpad/t12feet/feet9-delta.patch` on `S/g19`, 2 files: `RestartableAnimationController`,
`StandingFeetTest`. Tree: `t12feet/feet9`.

**MUST, cured.** A mixed pose to blend from (a stop, switch, new start or hand-over inside a blend) becomes one `Constant` per key on the frame
of the cut (`keepMixedPose`). It is done in `extractControllerState` and not in `checkControllerState`: only there are the values of the
clip's variables (`query.anim_time` and so on) known, and with 0 for them a pose of a breathing clip would jump.

Time to draw one frame, milliseconds, legs, arms and body base only, short steps of 8 ticks with stands of 2 (busy machine, so single
values jump):

| | Step 1 | 2 | 4 | 6 | 8 | 12 |
| --- | --- | --- | --- | --- | --- | --- |
| Tyrannosaurus, feet8, while it steps | 2.07 | 0.72 | 5.9 | 60 | 629 | not run |
| Tyrannosaurus, feet9, while it steps | 0.10 | 0.13 | 0.15 | 0.08 | 0.07 | 0.42 |
| Tyrannosaurus, feet9, while it stands | 0.10 | 0.22 | 0.12 | 0.22 | 0.16 | 0.12 |
| Brachiosaurus, feet8, while it steps | 0.47 | 0.11 | 1.5 | 31 | 863 | not run |
| Brachiosaurus, feet9, while it steps | 0.15 | 0.13 | 0.14 | 0.15 | 0.19 | 0.10 |
| Brachiosaurus, feet9, while it stands | 0.32 | 0.24 | 0.44 | 0.31 | 0.18 | 0.21 |

**The same chain elsewhere.** `StanceController.hold` takes what showed as numbers, and the keys of the stance, the way back and the lift hold
numbers: no chain. The turn pose uses the same code of the base class, so a turn that starts again inside its fade is cured with it (it was a
chain before feet8 too). A main clip that takes over inside a blend gets numbers too. `sharedBones` now keeps the variables of the old clip.

**Tests, new:** `manyShortStepsKeepTheOldPoseAsNumbers`, `noFootJumpsWhenTheRunBeginsInTheBlend` (Triceratops has no run clip),
`noFootJumpsWhenAnActionBeginsInTheBlend` (`attack1`), both at 1, 4, 8 and 12 ticks from the default pose and from the held stance;
`noLiftPlaysUnderAnAction`; `theBodyGoesSoftlyOnFromTheHeldStance` (limit 1.3 of the steady walk). With the numbers taken out and the lift allowed
under an action, `manyShortSteps...` (at step 1) and `noLiftPlaysUnderAnAction` are red. The two cut tests are guards: I have no version in
which they are red.

**A correction to round 13.** "All bones together" there is legs, arms and body base only: the test animal has no neck, head and tail. In
`start2.mp4` neck and tail do not move for the same reason. Measured now with them, greatest change in a tick against the steady walk, before the
work / now from the default pose / now from the held stance (worst stop). Left out: bones of `misc.idle` that ask for the time, in the
Gallimimus and the Brachiosaurus.

| Species | Whole animal | Body, neck, head and tail |
| --- | --- | --- |
| Velociraptor | 0.93 / 1.01 / 1.24 | 0.98 / 0.99 / 1.19 |
| Gallimimus | 0.96 / 0.95 / 1.24 | 1.00 / 0.98 / 0.99 |
| Dilophosaurus | 1.66 / 0.98 / 1.01 | 1.81 / 0.86 / 1.03 |
| Tyrannosaurus | 1.70 / 0.68 / 1.13 | 1.66 / 0.74 / 1.02 |
| Triceratops | 0.71 / 0.48 / 0.91 | 0.75 / 0.89 / 1.16 |
| Brachiosaurus | 2.37 / 0.68 / 0.77 | 2.48 / 0.74 / 1.18 |

The largest single bone is at 1.44 (Velociraptor from the held stance). So the limit of 1.5 holds with neck and tail too. No test holds that.

**Run on the final tree:** StandingFeetTest 26, RestartableAnimationControllerTest 15, ControllerHandOverTest 12, TurnPoseControllerTest 4,
MovementGaitTest 32, LegPaceTest 5, AnimationChoiceTest 20, IdleSwayTest 4, all green. Not run: client scene, GameTests, ArchitectureTest,
Checkstyle, Gradle.
