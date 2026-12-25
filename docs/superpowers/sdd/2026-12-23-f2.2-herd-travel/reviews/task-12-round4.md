# Review of Task 12, fix round 4: the legs follow the drawn body

Judged: the frozen tree `t12r4/tree` against commit a231f6c9 (`MovementGait`, `DinoAnimator`, `RestartableAnimationController`, `LegClock`, `MovementGaitTest`, `LegPaceTest`). GeckoLib 5.5.8 decompiled from its jar; vanilla from the 26.2 sources.

**Verdict: one MUST FIX, with a small fix that I tried.** The clock itself is right: in my simulation the legs go as far as the drawn body on every frame.

What the numbers are: small Java programs with the real gait, clock and controller. The speed ramps, the packets and the client's 3-tick lerp are my copy. No game was run.

## Findings

### 1. MUST FIX: one late packet in the start of a heavy animal stops its legs for 8 ticks
`MovementGait.java` 222 to 223 (with 234 and 243).

Unmet: "the distance that the body covers in one leg cycle stays within 15 % ... in a start", and the class's own promise that one still tick does not change the gait (lines 9 to 11).

How it fails:
- A walk now begins at 0.003 blocks per tick, long before the average reaches `MOVING_SPEED` (0.015). Until it does, the walk lives only from ticks on which the body speeds up.
- A late position packet gives one still tick. On it `speedsUp` is false and the average is under 0.015, so once the hold of 8 is over the gait goes to IDLE, and the hold then keeps it there for 8 ticks.
- The legs blend to rest and the idle clip can come back while the body goes on.

The recorded Brachiosaurus start of `LegPaceTest`, with one still tick put in:

| Still tick put in at index | Legs stand | Blocks on still legs, of 0.826 | Blocks per cycle (steady 3.70) |
| --- | --- | --- | --- |
| 0 to 11 | never | 0.00 | 3.70 |
| 12 | 8 ticks | 0.18 | 4.76 |
| 14 | 8 ticks | 0.22 | 5.04 |
| 16 | 8 ticks | 0.25 | 5.35 |
| 17 to 19 | never | 0.00 | 3.70 |

Share of 2,000 simulated starts in which the legs stop again:

| | 5 % of packets late | 20 % late |
| --- | --- | --- |
| Brachiosaurus, walk | 6 % | 21 % |
| Brachiosaurus, 0.7 of its walk | 14 % | 41 % |
| Triceratops, walk | 1.5 % | 6 % |
| Tyrannosaurus, 0.7 of its walk | 1.4 % | 5 % |
| Velociraptor, Gallimimus, Dilophosaurus | 0 | 0 |

With a231f6c9 this never happens (0 of 2,000 in each row), because there the walk began only when the average was high enough. Over all, the new code still has fewer starts above 15 % than the old one. How often a packet is late in real play I did not measure. Scene 1 cannot show the fault: the client test API runs the server and the client in step.

Smallest fix, tried in scratch: let the start rule hold for one more tick after the last tick on which the body sped up (one counter beside `speedsUp`). Then 0 of 2,000 starts stop, at 5 and 20 % late packets, and `LegPaceTest` (3) and `MovementGaitTest` (31) still pass. Add a unit test: the recorded Brachiosaurus start with a still tick at index 14 keeps its walk.

### Notes

- **NOTE, needs a ruling: the plan says "The gait pick and its hysteresis stay."** The pick between walk and run is unchanged; the change from stand to walk is not. The report says so openly. The 15 % rule from the third moving tick cannot be met for the heavy species without it.
- **NOTE: a start with a turn in it is still outside 15 %.** The builder's replay gives 3.49, 3.11 and 2.85 blocks per cycle for a turn in the first 10, 13 and 16 ticks (steady 3.70; the limit is 3.15). The legs then step for the turn, which is the other rule. Scene 1 passes only if the animal starts straight.
- **NOTE: a small push just before a start.** A push of 0.004 for 3 ticks starts a walk of 8 ticks, then the stand is held for 8. A real start 8 ticks after the push slides 0.24 blocks on still legs for a Gallimimus (before: 0.04), 0.19 for a Velociraptor (before: 0.03). At 12 ticks or more it is 0.01 or less. Rare.
- **NOTE: a lying animal that is pushed by 0.003 or more** now plays the walk clip under its rest clip for 8 ticks. The rest clip of the Gallimimus moves no leg bone and that of the Dilophosaurus has no bones, so their legs step. Before, it took a push of about 0.05.
- **NOTE: test gaps.** No unit test fails when (a) the guard for a second pass of one frame is taken out (`RestartableAnimationController` 309), (b) the small steps after a switch never end (`MovementGait` 291 to 294), (c) `DinoAnimator.clientTick` never ticks the clock (196). The code is right in all three. For (c) scene 1 would fail; for (a) a second `extractControllerState` at the same time in `LegPaceTest` is enough.

## The points of the dispatch

| Point | Result |
| --- | --- |
| Several animals of one species in a frame | No shared state. One `DinoAnimator`, clock and controller per animal. Five animals drawn in turn give the same numbers as one |
| Leaves the view, comes back | The clock runs on in the client tick, as the age does. Hidden for 30 ticks: legs and body agree again from the second tick on |
| Teleport | Counts as one fast step (0.42), as before; the legs play for the hold |
| Second pass of the same frame | Age is the same, so nothing moves. Three passes give the same as one, also in the ease-in. By the code, not run with Iris |
| Paused game | The part of the tick and the age stand still; nothing moves, and nothing is made up for afterwards |
| `/tick freeze` | The part of the tick is 1: nothing moves, and the next frame after it makes up for it. Read in the code, not run |
| Frame rates | 0.01 to 4 ticks per frame: no slide in a steady walk; start and stop at most 0.02 blocks. After 1,000,000 ticks of age: 0.002 blocks in all |
| Client state on the server | None new. `clientTick` runs on the client only, the handlers in the renderer only. `LegClock` names no client class |
| Swimming, jumping | `swimTick` keeps its own limit and does not use the start rule. A jump has no path of its own here |
| Babies | The clamps are unchanged; a hatchling still walks faster than its clip can step, as before the round |

**GeckoLib 5.5.8.** `checkControllerState` takes the speed before it calls the handler, so setting it just before `super` moves the clip by exactly the way of the clock. The loop keeps what is over its end. The clip that runs under the ease-in gets the same way.

**The changed numbers of `MovementGaitTest`: right by the rule, none bent.**
- 1.05 to 1.8 and 1.15 to 0.4: 0.3 + 1.5 and 1.9 - 1.5, with targets of 1.9 and 0.3.
- 1.35 to 1.5: a start takes the pace of its first tick, as the test's name says. Stricter than before.
- 0.15 to 0.01 blocks on still legs: stricter.
- The ramp test: its model now ends the small steps when the rate is there. That is a new rule, named in the report; the carry at the switch is still tested.

## What I checked besides

- Compiled with javac 25; all pass: `LegPaceTest` 3, `MovementGaitTest` 31, `RestartableAnimationControllerTest` 15, `ControllerHandOverTest` 12, `TurnPoseControllerTest` 4. Not run: `ArchitectureTest`, Checkstyle, a GameTest, the client scene.
- Of 11 mutations 8 make a test fail; the other three are the gaps above.
- The two new files are as google-java-format 2.0.0 (AOSP) writes them.
- No test is gone or renamed. The worktree's three main files are the same as in a231f6c9, so the copy is safe.
- The builder's replay of the scene gives the numbers of the report. In my own ramps, with packets on time, all six species keep starts and stops at the walk within 15 %.
- The turn: the legs step while the drawn body turns by 0.5 degrees or more per tick, the walk clip stays on while the intent lasts, so no idle comes between.
