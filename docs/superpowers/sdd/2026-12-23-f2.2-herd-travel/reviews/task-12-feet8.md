# Second review: `feet9-delta.patch` (fix round 14, the old pose becomes numbers at a cut)

**Verdict: good to go in. No MUST FIX, one small SHOULD in a test.** The MUST FIX below is cured, and so are its two SHOULD.

Judged: `t12feet/feet9-delta.patch` on `g19` (a dry run applies clean); `g23` has the same `RestartableAnimationController`. How checked: read against GeckoLib 5.5.8, and the builder's compiled test animal (`t12feet/outf9`) run in `jshell`. No Gradle, no game, no test suite run by me.

## What was asked

**Does a chain remain? No.** My measure again, 14 short steps of 8 ticks in a row, milliseconds per frame, legs, arms and body base only:

| | While it steps, first to last | While it stands |
| --- | --- | --- |
| Tyrannosaurus, stands of 2 ticks | 0.07 to 0.55, no growth | 0.13 to 1.43, no growth |
| Brachiosaurus, stands of 4 ticks | 0.07 to 0.15 | 0.09 to 0.23 |
| Velociraptor, stands of 1 tick | 0.06 to 0.18 | 0.20 to 2.37, no growth |

Before, the Tyrannosaurus was at 942 and 1823 in step 9. The single high values are the machine: the next step is low again. By reading, each way that mixes a pose sets the flag (stop inside a blend, start inside a fade, hand-over to the main controller), and every other from-point is a clip of the file with its own keys.

**Is the frame of the cut right? Yes.** GeckoLib makes the state of the frame first, then the pose becomes numbers, and the state that is drawn gets the new pose. So it already counts on the frame of the cut. In a stop or a switch the leg clip has the place of the frame before, as in every stop since GeckoLib: the legs hold still for one frame and do not jump. In the 42 steps above no foot goes more than 0.20 blocks in a frame.

**Other users.** Idle, look and one-shots: nothing to see. They leave the new method at its first line, unless they take over from legs that still blend; then they start from the same pose, as numbers. The turn pose that starts again in its own fade gets numbers too, with the same look. `sharedBones` now names all variables of the old clip and not only those of the kept bones: a few more values are looked up, the picture is the same.

**The tests.**

| Test | Honest? |
| --- | --- |
| `manyShortStepsKeepTheOldPoseAsNumbers` | Yes. It asks for the cause and not for the time, and the report has it red without the cure |
| `noLiftPlaysUnderAnAction` | Yes, both ways round, and red without the rule |
| `theBodyGoesSoftlyOnFromTheHeldStance` | Yes. The limit of 1.3 is a little above the 1.25 of the Velociraptor |
| `noFootJumpsWhenTheRunBeginsInTheBlend` | Yes, as a guard; the report says that it was never red |
| `noFootJumpsWhenAnActionBeginsInTheBlend` | Only for the Brachiosaurus: see the SHOULD |

## SHOULD

**The action test uses a clip that does not move the legs.** `attack1` turns leg bones only in the Brachiosaurus. For the other five the legs stay with the walk, so the hand-over of the legs is not tested. Use `drink`: all six have it, and it bends the legs in each. I ran that case: cut at 1, 4, 8 and 12 ticks from the default pose and followed for 6 ticks, no foot goes more than 0.14 blocks in a frame. So the code is right; only the test is thin.

## NOTE

- `StandingFeetTest` 67 to 71: `CUTS` stands between `ADULTS` and its Javadoc, so the comment of `ADULTS` hangs over the wrong field.
- `extractControllerState` is marked internal in GeckoLib. It is the right place, but look at it again at each GeckoLib update.
- `required-tests.txt`: five new tests (your lists).

---

# Review of Task 12, fix round 13: the softer start (`feet8-delta.patch`)

**Verdict: not yet. One MUST FIX: an animal that starts and stops again and again makes each frame about four times as slow each time.** Two SHOULD. The motion itself is right: I found no jump in any cut inside the longer blend.

Judged: `t12feet/feet8-delta.patch` on `g18` (a dry run applies clean) and the result in `g19`.

How checked: read against GeckoLib 5.5.8. For the MUST FIX I ran the builder's compiled test animal (`t12feet/outf8`; its sources `RestartableAnimationController`, `StanceController` and `Stance` are the same as in `g19`) in `jshell`. No Gradle, no game, no test suite run by me.

## MUST

### 1. Each cut inside a blend wraps the last pose in a new one, and the cost grows by about 4 each time
`RestartableAnimationController.easingPose`, `asEaseInWith`, and the from-point for `blendsFromFadingPose` in `setAnimation`

- A cut inside the blend makes a clip whose keys ask the old pose for their value when the animal is drawn. The old pose can be such a clip itself. Nothing ever turns it into numbers.
- GeckoLib reads the end value of the key before and of the key after. These clips have one key per axis, so each layer is asked twice. A stop inside the blend and a new start inside the fade add two layers: four times the work.
- Before this patch a leg clip played for 8 ticks and blended in 5, so its blend was always over before the next cut and the chain ended there. Now it blends for 10 or 13.

Time to draw one Tyrannosaurus, milliseconds per frame, in steps of 8 ticks with a short stand between them. Only the bones of the legs, arms and body base; a real animal has about seven times as many.

| Step number | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 | 9 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Stand of 2 ticks, while it steps | 0.06 | 0.59 | 0.57 | 1.75 | 5.9 | 24 | 39 | 281 | 942 |
| Stand of 2 ticks, while it stands | 0.12 | 0.22 | 0.50 | 4.1 | 15 | 28 | 99 | 492 | 1823 |
| Stand of 20 ticks, while it steps | 0.08 | 0.09 | 0.08 | 0.08 | 0.07 | 0.07 | | | |

Play: in a crowd at a gap an animal shuffles 8 ticks, stands 2, turns 8, stands 2, and shuffles again. The holds allow it, because the gait and the turn count each for itself. After five or six rounds, 2 to 3 seconds, that one animal takes more than a whole frame. A few more and the game stands still. A stand of 5 ticks or a walk of 10 to 13 ends the chain. How often a herd does it I did not measure, but 100 animals in a lane is a scene of this package.

Smallest cure: turn the pose into numbers at the cut. In `checkControllerState`, on the frame on which a clip starts with such a from-point, replace each key by a `Constant` of its value now (the render state is at hand there, and `StanceController.Pose` reads a pose in the same way). The pose does not move after the cut, so nothing changes on screen. Do it on both ways, the blend to rest and a new clip. Test: 12 steps of 8 ticks with 2 ticks between them; the from-point's keys are all `Constant`, or the time of the last step is near that of the first.

## SHOULD

### 2. The cuts that the longer blend brings have no test, but for the stop
`StandingFeetTest`

The author says so: a switch to the run and an action in the blend have none, nor has "no lift under an action". They were not possible before, or only for 5 ticks. The test animal cannot do them: its `main` stops while the legs move, and it has no run.

Smallest cure: let the test animal play an action while it walks and take the run clip, then ask `mostInOneFrame` for both at 1, 4, 8 and 12 ticks, and that `StanceController` plays nothing while an action does.

### 3. No test holds the soft start from the held stance
`theBodyGoesSoftlyIntoTheWalk` starts only from the default pose. The report has 1.25 of the steady walk for the Velociraptor from the held stance, over the 1.1 of this test. That is the start after most stops.

Smallest cure: the same test after `walkAndStop`, with its own limit.

## What was asked

| Case | Result, by reading |
| --- | --- |
| Switch to the run | The run blends in over 5 ticks from the pose that shows. What is left of a held stance fades on for up to 5 ticks more, small and soft |
| Attack, action, one-shot | The main clip blends in from the pose that shows, on the bones that it moves. The lift ends and fades. No jump |
| Swim | The swim clip counts as an action: no lift starts, and one that plays fades |
| Death, rest | The legs fade from the pose that shows; the death or rest clip takes the same pose over |
| No lift under an action | Right. The main controller runs first in each frame, so its clip is known. When the action ends, no late lift comes |
| Every other user of `RestartableAnimationController` | Nothing changes for idle, look, turn pose and one-shots. The new way needs a clip with a leg clock, and only the movement controller has one. What they get is a better pose to start from when the legs still blend |
| Length of the one-shots | Not touched. The herd's first walk still waits for the call |
| Hatchlings, scaled animals | A quick step makes blend and lift quicker, down to 5 ticks, with one speed for both. This cures my note on feet7. The poses scale with the model |
| Pause, low frame rate | A pause adds no time. A long frame passes the end of blend and lift at once |

The limits per species are honest, and both SHOULD of feet7 are done. The Dilophosaurus needs 0.97 over 14 ticks because it drags 1.65 blocks, where feet7 had 1.14 and the time before the work 1.78. The report says so.

## NOTE

- The Gallimimus and the Dilophosaurus drag more over 14 ticks than in feet7. That is the price of the softer start, and the lead should know it.
- The movement controller gets its 13 ticks on the frame of the start and 5 on the next. An animal that is drawn for only one frame of its walk and then stands fades over 13 ticks, while the stance counts on 5. Rare and small.
- `StanceController.hold` keeps the map of what showed until the next stop. Small, and it goes with the animal.
- `required-tests.txt`: two new tests (your lists).
