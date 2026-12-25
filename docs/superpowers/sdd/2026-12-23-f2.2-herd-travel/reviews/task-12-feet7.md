# Review of Task 12, fix round 12: the start from the default pose (`feet7-delta.patch`)

**Verdict: good to go in. No MUST FIX. Two SHOULD, both in the tests.** No foot jumps in one frame in any case that I went through.

Judged: `t12feet/feet7-delta.patch` on `g17` (a dry run applies clean) and the result in `g18`. Only `Stance`, `StanceController` and `WalkLegs` differ there from `g17` in the animation package.

How checked: read against GeckoLib 5.5.8. For fast and slow starts I worked out the feet from the model and clip files with the new table, legs only. The numbers of the drag are the builder's. No Gradle, no game, no tests run by me.

**A correction of my own.** The builder found that the old measure of a start left out feet that the clip swings under one pixel. I noted that gap in the first review only as a risk, and then used the numbers. So `task-12-feet.md` is wrong where it says that every species slides less in a start from the default pose than before the work (second review, table of limits) and that the Brachiosaurus does not go above it (third and fourth, 0.84). By the new measure feet6 was worse than before the work for the Brachiosaurus, the Triceratops and the Dilophosaurus.

## MUST

None.

## SHOULD

### 1. The new limits of a start are wide for five of six species
`StandingFeetTest.noFootDragsMoreThanBeforeInAStartFromTheDefaultPose`

The new measure is the right one, so a new limit is needed. But 0.8 for all is there for the Dilophosaurus alone:

| Species | Share of the start before the work, 6 ticks / 14 ticks | Limit |
| --- | --- | --- |
| Velociraptor | 0.26 / 0.63 | 0.8 |
| Gallimimus | 0.29 / 0.43 | 0.8 |
| Dilophosaurus | 0.80 / 0.64 | 0.8 |
| Tyrannosaurus | 0.31 / 0.28 | 0.8 |
| Triceratops | 0.47 / 0.45 | 0.8 |
| Brachiosaurus | 0.50 / 0.60 | 0.65 |

The Tyrannosaurus could go from 0.68 to 1.7 blocks and stay green. The Dilophosaurus sits on its limit (0.70 of 0.88 is 0.795), so a small change of the walk turns the test red.

Smallest cure: a limit per species and span, a little above these shares, in the same `switch` form as `mostInOneFrame`.

### 2. The start after a stop is still held by the measure that is known to be wrong
`StandingFeetTest.theFeetStayWhereTheyAreWhenAnAnimalStopsAndWalksOn`

It asks for a third of the old slide in the next start and leaves out the low swinging feet. By the right measure the Gallimimus is at 0.44 and the Velociraptor at 0.37 of the start before the work, so the claim of the test is not true for them. No test holds the right numbers, as the report says.

Smallest cure: use `footDrags` for the start in `slides`, with limits from the report's second table.

## What was asked

| Case | Result |
| --- | --- |
| A start that ends at once | A walk or a turn lasts 8 ticks, as long as the lift, and the lift is 0 at its end. At a low frame rate the last 7 to 8 % of the bend can go in one frame, about 0.02 blocks |
| Cut earlier (death, deep water, a run in the first 8 ticks) | It fades from the share that shows, by the same sum as the stance. No jump. No test does it |
| A start in the way back, or while a stance blends out | No lift, as the report says: the controller is not free, or the phase is still known |
| A start into a turn, and from the turn into a walk | The same walk clip plays on, so one lift and no second one |
| A run as the first move | The gait can hold the walk clip first: then see the first note. When the run clip starts at once there is no lift, as before |
| Young and size-scaled animals | The bend is angles and model units, so it scales with the model. For their quicker legs see the first note |
| Comes into view while it walks | The walk starts then for the client, with one lift from the default pose. A walk that began out of view gets its lift once, or none when more than 0.4 s passed |
| State | One flag and one clip in the animal's own objects. The flag goes off with the walk, a run, a stop or the end of the lift. Unloading takes all with the animal; sleep ends it |
| Threads | Only the handlers of the controllers touch it, on the render thread, like the stance |
| Species without entries, a missing clip | No table: no lift, the walk starts at its first frame. No lift clip: no bones, nothing shows, no crash |
| Cost | One more playing controller for 8 ticks per start, one or two legs. The clip is built once per start |

`noFootJumpsWhenAShortWalkFromTheDefaultPoseEnds` is green on feet6 too, as the report says. It guards the hand-over from the lift to the stance and does not prove the lift. The drag test does: by the builder's tool it is over its limit with the lift taken out.

## NOTE

- The lift runs by time and not by the leg. In a quick start (a hatchling, a chase) the walk puts the foot down while the lift still shows. At twice the pace of the clip a foot that should stand hangs up to 0.16 blocks (Tyrannosaurus), 0.07 to 0.11 for the others. It is smooth and short. The tests have one pace per species.
- An animal that starts to swim, or walks off while an action still plays, gets the lift on top of that clip, because the walk clip plays under it. Small and smooth. `Stance.play` could ask that the main controller plays nothing.
- The Tyrannosaurus drags more in its first 6 ticks than in feet6 (0.68 against 0.47) and less over 14. Told in the report.
- `Stance.play` starts the lift inside a chain of `&&`. An `if` would show that the last part does something.
- The hind lift of the Triceratops at 0.8 is a fair cure: the limit of 0.25 blocks stayed.
- `required-tests.txt`: one test is renamed and one is new (your lists).
