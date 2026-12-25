# Review of Task 12, fix round 6 part A: feet that stay on the ground (`feet.patch`)

Judged: tree `/tmp/claude-0/s/710832795560/scratchpad/g6feet` against `g6x`. GeckoLib 5.5.8 decompiled. Line numbers are those of `g6feet`, in `common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/animation/`.

**Verdict: not yet. Two MUST FIX, three SHOULD.** The idea holds for walk, stand, walk. The faults are where an action touches the stance.

How checked: the code paths are read, not run (no Gradle, no game, no tests run). The block numbers are forward kinematics on the real model and clip files, with the builder's own `t12feet/feet.py` and the table of `WalkLegs`, adult size, 12 stop phases. Molang terms count as 0. As a cross-check it gives the builder's own worst standing height (Gallimimus 0.18).

## MUST FIX

### 1. An action or a walk within 5 ticks of the start of a stance makes the legs jump in one frame
`DinoAnimator.stance` 367 to 370, through `RestartableAnimationController.blendToRest` (inherited by `StanceController`).

- `blendToRest` blends out from the clip's own point, not from the pose shown. Its Javadoc says so, and says that `DinoAnimator` never stops a walk in its ease-in. The gait hold of 8 ticks guarantees that for the walk. Nothing guarantees it for the stance.
- So a stance that is in by 1/5 goes to 5/5 in one frame and then fades. After a stop the walk pose is still fading out below it, so the legs get up to 1.8 times their angles.

Largest one-frame jump of one foot, in blocks:

| Adult | Action 1 / 2 / 3 ticks after a stop, mean of the stops | Worst, 1 tick | A walk 1 / 2 / 3 ticks after an action ended |
| --- | --- | --- | --- |
| Velociraptor | 0.31 / 0.24 / 0.16 | 0.40 | 0.43 / 0.32 / 0.21 |
| Gallimimus | 0.27 / 0.20 / 0.14 | 0.49 | 0.05 / 0.04 / 0.02 |
| Dilophosaurus | 0.55 / 0.43 / 0.30 | 0.68 | 0.41 / 0.31 / 0.21 |
| Tyrannosaurus | 0.60 / 0.47 / 0.32 | 0.89 | 0.20 / 0.15 / 0.10 |
| Triceratops | 0.41 / 0.31 / 0.21 | 0.53 | 0.38 / 0.28 / 0.18 |
| Brachiosaurus | 0.68 / 0.53 / 0.36 | 0.92 | 0.68 / 0.50 / 0.33 |

Play: a Velociraptor bites, the attack flag goes off, the stance starts, and 1 to 4 ticks later it runs after its prey again: both legs snap. Or a Tyrannosaurus stops at its food and the eat flag comes 2 ticks after the client's gait stopped, or a player hits it then.

The other way round (`hold` while the stance still fades) drops the rest of the pose to 0 in one frame. That needs an action shorter than 5 ticks, so it is rare.

Smallest cure, in `StanceController` only: the blend is linear, so start the fade at the mirrored time. When `blendToRest` starts in the ease-in at share `e`, set `timelineTime` to `(1 - e) * stages[0].endTime()` after GeckoLib made the timeline of the empty clip. For the rare way back, keep the old pose and mirror the time too. Test: stop, then an action after 1, 2, 3 and 4 ticks, and a walk 1 to 4 ticks after an action; no foot moves more in a frame than in a normal blend.

### 2. Actions that do not move the legs now slide all feet, twice; before the patch they slid none
`DinoAnimator.stance` 365 to 370.

Every action ends the stance, also one whose clip has no leg keys. The feet go from the stride to side by side in 5 ticks, and after the action to the default stance. Before the patch the legs were at rest before, during and after. So the report's "still as before: the slide when an action begins or ends" is wrong for these clips.

Clips with no leg motion (checked in the files): Brachiosaurus `eat1`, `call`; Tyrannosaurus `eat2`, `attack1`, `call`; Triceratops `call`, `attack1`, `attack2`; Dilophosaurus `attack1`, `call`; Gallimimus `attack1`, `startled`; Velociraptor `attack1`, `roar`, `startled` (of these, Dilophosaurus `call` and the three of the Velociraptor move the arms, which carry no foot).

| Adult | Way of all feet at the start of the action, mean / worst | At its end | Before the patch |
| --- | --- | --- | --- |
| Brachiosaurus | 2.40 / 3.05 | 1.67 | 0 |
| Tyrannosaurus | 1.55 / 2.26 | 0.49 | 0 |
| Triceratops | 1.30 / 1.66 | 0.87 | 0 |
| Dilophosaurus | 1.24 / 1.62 | 0.93 | 0 |
| Velociraptor | 0.69 / 0.94 | 0.66 | 0 |
| Gallimimus | 0.67 / 1.12 | 0.11 | 0 |

Play: a Brachiosaurus walks to its food, stops in its stride, and begins to eat (`eat1`, its only eat clip): four feet slide 2.4 blocks together with the body still. When it is done they slide 1.7 more. The stop that the patch cured was 2.27. The fault moved from the stop to the meal, and grew.

Smallest cure: keep the stance while the main clip has no key on a bone for which `WalkLegs.standingPhase` gives a phase. Look it up once per started clip, not per frame. Actions that do move the legs (lie down, swim, death, `drink`, `flinch`) end it as now.

## SHOULD

### 3. A Brachiosaurus that sniffs the ground stands with a front foot up to 0.57 blocks in the ground
`DinoAnimator.stance` 366 (`playing == idlePick`), `StandingFeetTest.noFootStandsInTheAirOrInTheGround`.

The stance is added to every idle variant, but the test plays only `misc.idle`. `sniffground` of the Brachiosaurus bends the front legs up to 74 degrees, and the added stride pushes the feet down. In 5 of 12 stop phases (0.08 to 0.42) a foot is deeper than the test's own limit of 0.2 for 57 to 73 % of the 14.7 s clip. Alone the clip is at most 0.09 deep. It is 1 in 12 of its idle picks.

All other idle variants of all species stay near the limit (Gallimimus `sniffair` 0.22, Velociraptor `scratch` 0.21, Tyrannosaurus `sniffground` 0.14), so look left and right, shake and scratch are fine.

Smallest cure: play every idle variant in that test, and let the one that fails end the stance (the leg-key check of finding 2, with a limit for the bend). It then slides once at its start, which is the smaller fault.

### 4. The client scene reads the stance as a walk
`StanceController.hold` 60 to 68 keeps `move.walk` as the raw animation and plays on. Readers in the worktree: `LegFrames.walkSeconds`, `AnimalScene.clips`.

- `LegFrames.walkSeconds` returns the time of the first playing controller whose clip is `move.walk`. For a standing animal that is now the stance, whose time grows without end, not NaN. The new NaN guard in `TurnAndStartClientGameTest.cycles` therefore does not fire. The first frame of a walk or a turn after some seconds of standing counts a large negative way, and standing counts cycles.
- `lookAtLastTick` asks for `move.walk` to prove that the legs step in a turn. That is now true for an animal that stands still.

The report says that one line must change. That is not enough: the scene can fail for no reason, or pass a turn on still legs.

Smallest cure: both readers skip the controller named `stance` (or `walkSeconds` reads only `movement`).

### 5. No test fails when the wiring in the mod is taken out
`StandingFeetTest.Walk` 332 to 371 has its own copy of `keepStance`, `startPhase` and `stance`.

The test does compute its numbers from the model and clip files, and it does fail without the cure in the classes that it uses: `StanceController`, `WalkLegs` and the start phase of `followLegs` (by reading; I ran nothing). But delete the new line in `Dinosaur.registerControllers`, or `keepStance()` in `movement`, and every unit test stays green. The report says that these handlers never ran. Findings 1 and 2 sit there.

Smallest cure: move the phase memory (`playsWalk`, `stancePhase` and the three methods) into a small class without `Dinosaur`, used by `DinoAnimator` and the test. The client scene, once finding 4 is done, checks the registration.

## NOTES

- `WalkLegs.java` 11 to 12: the Javadoc names `WalkLegsTest`, which does not exist. It is `StandingFeetTest`.
- `StandingFeetTest.swings` uses the table under test to choose which feet count at a start. A table with a too short `onGround` would hide a slide there; the stop numbers do not have this gap.
- `StanceController.poseOf` 104 to 139 makes a point of the whole walk clip for each leg bone: about 9,000 small arrays (a quarter MB) per stop of a Velociraptor (20 of 112 bones). Once per stance, not per frame, but a herd stops together. One `ControllerState` per distinct phase (at most 5) is enough.
- `StanceController` 87: `ticks` holds seconds. Name it so.
- `WalkLegs.of` 85 builds a new table for each animal. Constants per species do.
- An animal that comes into view for the first time while it stands slides from side by side into the default stance in its first 5 ticks (Brachiosaurus 1.67 blocks, all feet). Once per load. Starting the first stance with no blend cures it.
- A walk after a run now starts in the default phase and not at 0 (`startPhase` 349). The report calls that change unchanged. No harm seen.
- `required-tests.txt` does not list the five new tests. Add them with the group's test lists.

## Looked at, no fault found

- **Idle to idle, turn on the spot, death, swimming, lying down, sleep:** the condition covers them, apart from finding 1. The turn pose and the stance do not share a bone: the two species with a turn pose have only the root and the legs in the stance table.
- **Cost per frame:** one more playing controller for each standing animal, 9 to 20 bones, no lookup beyond a map read. About what the turn pose costs. Not measured.
- **Dedicated server:** `StanceController` uses the same GeckoLib types as `RestartableAnimationController`; `WalkLegs` is plain Java. No new client class in common code. `ArchitectureTest` was not run.
- **Previews, carcasses, cards:** their animals are not ticked, so `walkLegs` stays null and there is no stance. They look as before.
- **Resource reload:** a running stance keeps its old pose, which is constants; the next one reads the new clip. A file without `move.walk` ends it.
- **Two animals of one species:** pose and phase live in each animal's own controller; nothing is written to the shared model or clip.
- **Growth and size:** the stance is angles and model units, scaled with the model. The male Tyrannosaurus has its own test, for the stop.
- **Hit box parts:** nothing on the server reads bones. The leader crown reads the model's head pivot, not the pose.
- **Stop phase:** `keepStance` reads the same point from which the movement controller blends out, so both agree. The hold of 8 ticks keeps a walk from ending in its ease-in.

# Second review: `feet3.patch` (fix round 8, the stance and the way back)

Judged: `t12feet/feet3.patch`; its main classes are the same as in `t12feet/tree7`. A dry run applies clean to `g7a`, and to `g7e` with one hunk 1 line off.

**Verdict: not yet. One MUST FIX, a one-line cure. One SHOULD.** The way back itself is sound.

How checked: read against GeckoLib 5.5.8. One call of the builder's compiled `WalkLegs.canStandIn` on the real clip files of `g7e`. Feet heights by forward kinematics, as in the first review. No Gradle, no game, none of the tests run by me.

## MUST FIX

### 1. The arms of a biped count as legs, so the Velociraptor has no stance in its main idle
`WalkLegs.canStandIn`: `Leg.ofBone(bone) != null ? MOST_LEG_TURN : 360`.

- `Leg.ofBone` calls `bicep`, `forearm` and `delt` a front leg, also for the four bipeds, whose table has no front leg. An arm that turns more than 24 degrees therefore ends the stance.
- `misc.idle` of the Velociraptor turns `bicepRight` by 31.7 and `forearmLeft` by 27.8 degrees. The stance ends on the frame in which it should start.
- The tests cannot see it: `StandingFeetTest.Rig` drops every bone that is not in the table, the arms too, before `canStandIn` gets the clip.

Answer of the real method, with the whole clip and with the clip as the test cuts it. Only where the two differ (whole: stance ends; cut: stance stays):

| Species | Clips |
| --- | --- |
| Velociraptor | `misc.idle`, `sniffair`, `shakehead`, `attack1`, `flinch`, `roar`, `startled` |
| Dilophosaurus | `sniffair`, `scratch`, `flinch`, `call` |
| Tyrannosaurus | `sniffair`, `scratch`, `scratch_2`, `sneeze`, `flinch` |
| Tyrannosaurus, male files | `scratch`, `scratch_2`, `sneeze`, `flinch` |

Play: a Velociraptor walks and stops. Its feet slide 0.71 blocks together, as before the whole work, and it never shows the pose that the lead chose, nor the way back. A Tyrannosaurus that stands in its stride and sniffs the air slides both feet (1.55 in the mean).

So the second MUST FIX of the first review is not cured for Velociraptor `attack1`, `roar`, `startled` and Dilophosaurus `call`, though `anActionThatDoesNotMoveTheLegsKeepsTheStance` passes for them.

Smallest cure: in `canStandIn` skip each bone for which `standingPhase(name, 0)` is NaN. The code then does what the tests measured. Test: give `canStandIn` the uncut clips, and require that `misc.idle` of every species keeps the stance.

## SHOULD

### 2. The limit of the first start is loosened for all species, but only one needs it
`theFeetSlideLessInAStartFromTheDefaultPose`: below 0.9 of the old slide, was a third.

By the report's numbers the share is 0.86 for the Dilophosaurus, 0.60 for the Brachiosaurus, 0.30 for the Triceratops, 0.18, 0.11 and 0.04 for the others. With 0.9 the Tyrannosaurus could go from 0.23 back to 1.8 blocks and the test stays green.

Smallest cure: a limit per species, such as 0.9, 0.65 and 0.34 for the rest.

## The four loosened limits

| Limit | Honest? | Worse than the code before feet2? |
| --- | --- | --- |
| Start from the default pose, 0.9 | The reason is right and told, the number is too wide (finding 2) | No: every species slides less than before. Against feet2 it is more, as the report says |
| Factor 3.3 in an action | Yes. It works on the Brachiosaurus only; the others have about 0.1 blocks | Yes, a little, and told: `eat1` 0.47 blocks against 0.23 with no stance. It looks at one stop of 12. For clips with arms it hides finding 1 |
| 40 ticks, was 80 | Yes: a foot is lifted on purpose later. 60 would fit too, the animal stands for 65 | No. I computed the way back in every clip that `canStandIn` lets through, 6 stops, 3 places in the clip: a planted foot is at most 0.10 above the ground, and none is deeper than while standing, but for the stepping foot of the Dilophosaurus (0.21 deep) |
| Dilophosaurus 0.7 | Yes, named as not solved | No: stop 0.19 and way back 0.74 make 0.93, before 1.17. But the drag is plain to see, 3 s after each stop. The lead should know it |

## The two MUST FIX of the first review

1. **Jump when a blend turns round: cured.** Both ways start at the share that shows, and the fade begins at the pose of that moment, also in the middle of a step. `noFootJumpsWhenABlendTurnsRound` holds it.
2. **Actions that leave the legs alone: cured, but for the clips with arms** (finding 1).

## NOTES

- Dilophosaurus: in the step the foot bone reaches up to 202 degrees (walk pose plus `swim`). GeckoLib wraps the start of a fade to 180, so a way back that is cut there turns the foot the wrong way round for 5 ticks. At most 0.12 s of a step, in about 1 of 5 stops.
- No test cuts the way back with an action (a hit, lying down); only a walk does. By reading it is the same fade, with no jump.
- `StanceController.stanceClip` reads `walkClip.length()` with no null check. It needs a resource reload that takes `move.walk` away from the male file in mid-walk.
- `WalkLegs.order` sorts with a stream at each stop. Keep the order in the table.
- `Stance.keepsLegs` compares the shared `RawAnimation`, so a clip that a resource reload changed is judged again only after the next clip.
- `canStandIn` also evaluates bones with no limit (360). The cure of finding 1 skips them.
- Report: "all clips of the review's list keep it" (round 7) is wrong for the four clips named above.
- `required-tests.txt` is still open (your lists).

## Looked at, no fault found

- **Broken off by a turn, a hit, an attack, sleep, swimming, death:** each ends the stance through the same fade. A turn and a walk start in the old phase in the first half and in `startPhase` after it.
- **Unloaded chunk, out of view:** a new entity starts in the default pose, with no slide on load. One out of view catches up by its age when it is drawn again.
- **Male Tyrannosaurus:** poses come from the animal's own file. A bone that the model lacks is skipped.
- **Missing lift clip in a pack:** one log line, no lift, the foot slides. No crash.
- **Growth, sizes, both loaders:** angles and model units, common code only.
- **100 that stand:** once the legs are back the controller stops, so a herd that stands costs nothing more than before. Until then one more controller per animal. Not measured.
- **State:** a few fields in the animal's own animator. The stance clip holds constants, no render state. Nothing static grows.

# Third review: `feet4.patch` (fix round 9, the quieter way back)

Judged: `t12feet/feet4.patch`. A dry run applies clean to `g7e`. `Stance`, `StanceController` and `WalkLegs` in `g9a` are the same files, and `DinoAnimator` there differs from round 8 only in the start time by id.

**Verdict: good to go in. No MUST FIX, no SHOULD.** The lead still has to see the picture.

How checked: read against GeckoLib 5.5.8. The compiled `canStandIn` called on every whole clip of `g9a`. Feet heights by forward kinematics with the new table, 6 stops, two places in each of 36 clips that keep the stance, over the whole way back. No Gradle, no game, none of the tests run by me.

## The findings of the second review

- **MUST FIX, arms count as legs: cured.** `canStandIn` skips each bone that carries no foot. The real method now keeps the stance in `misc.idle` of all seven files, and in every clip that I named. Its answer agrees with the table in the report. `theClipsOfAStandingAnimalKeepTheStance` holds it with the uncut clips, and the test animals now play their arms.
- **SHOULD, limits per species: cured.** 0.9 Dilophosaurus, 0.65 Brachiosaurus, 0.34 the rest. The other three loosened limits are back at their old values.

## The new parts

- **Mirrored poses (Dilophosaurus `eat1` and others):** the signs are right: a turn keeps x and changes y and z, a shift changes x only. The lifted foot of the Dilophosaurus goes at most 0.16 up and 0.05 down.
- **Body offset made up for in the legs:** the body goes out in the blend of the stop, and the top bone of each leg takes its shift in the same 5 ticks, so the two cancel. The parents in the table are tested against the models.
- **Start by entity id:** the id is set before the first drawing makes the controllers. Body slices take ids too, so animals of one herd are 2, 3 (Tyrannosaurus) or 5 (Brachiosaurus) ids apart and not 1. The spread still works: six of them start over 1.5 to 1.9 s.
- **0.5 s rests, 9 s for a quadruped:** all legs are back 12 to 14 s after a stop, for a biped after 5 to 8 s.

| In the middle of the way back | What happens |
| --- | --- |
| A walk and a second stop | The walk lasts at least 8 ticks, the blend out 5. So the second stop starts a new stance with a new wait. Nothing is left of the old one |
| A turn | It is a walk for the stance: the same |
| An idle clip that keeps the stance | It plays on top. Planted feet stay within -0.22 to 0.14 blocks of the ground, a stepping foot goes at most 0.27 up |
| An idle clip or action that ends it | All legs blend to the default pose in 5 ticks from where they are. No jump, but the legs that were not back yet slide, as with any such clip |

**Jumps when it is cut:** none found. The fade starts from the pose of that moment, and no leg bone passes 180 degrees any more. `noFootJumpsWhenAnActionCutsTheWayBack` covers the whole way back.

## NOTES

- `noFootJumpsWhenAWalkStartsWhileTheLegsGoBack` still ends at 170 ticks, but the way back of a quadruped now ends at about 245. Take 250, as in the test for actions. By reading, the later legs do the same.
- Velociraptor: its thighs are `thighLeft` and `legUpperRight`, so `otherSide` finds no twin for them and the mirrored bend leaves the thigh out. The measured lift and slide are fine with that. A comment would save the next reader the search.
- Dilophosaurus: in 1 of 12 stops both feet still drag (1.09 blocks, a plain blend 1.17 in the mean). Named in the report.
- A walk that starts in the middle slides up to 0.75 blocks (Brachiosaurus), and the middle is longer now. Still not more than before the whole work (0.84).
- The way back of the male Tyrannosaurus has no test of its own, only its stop and the names of its clips.
- `required-tests.txt` is still open (your lists).

# Fourth review: `feet5-delta.patch` (fix round 10, smoother legs)

Judged: `t12feet/feet5-delta.patch` on `g9a`. A dry run applies clean, 4 files.

**Verdict: good to go in. No MUST FIX. One SHOULD, a leg jump that is older than this patch, and that I missed in the third review.** It is what the lead complains about, so cure it now if there is time.

How checked: read against GeckoLib 5.5.8, and the arithmetic of the blends worked out. Feet and joints by forward kinematics with the new curves and table, 6 to 12 stops. Eight moments of `smooth.gif` looked at for the Dilophosaurus. No Gradle, no game, none of the tests run by me.

## SHOULD

### 1. A turn within 4 ticks after a stop, or a walk within 4 ticks after a turn, still makes the legs jump
`DinoAnimator.followTurn` (233 to 249) and `RestartableAnimationController.setAnimation`. Neither is changed by this patch.

- A gait lasts at least 8 ticks, a turn too, but each counts for itself. A turn can start 1 to 4 ticks after the gait stopped. And when a turn ends at no speed, `stepping` goes off at once, and the gait can start 1 to 4 ticks later.
- The movement controller then still blends the old walk out. The new walk clip starts from the empty clip of that blend, so what was left of the old pose is gone in one frame. The Javadoc of `blendToRest` says so. The stance holds only its own share.

One-frame jump of a foot, in blocks, mean of 12 stops (worst):

| Adult | 1 tick | 2 ticks | 3 ticks |
| --- | --- | --- | --- |
| Velociraptor | 0.39 (0.49) | 0.30 (0.37) | 0.20 (0.24) |
| Gallimimus | 0.44 (0.61) | 0.33 (0.46) | 0.22 (0.31) |
| Dilophosaurus | 0.60 (0.83) | 0.45 (0.62) | 0.30 (0.41) |
| Tyrannosaurus | 0.87 (1.12) | 0.66 (0.84) | 0.44 (0.56) |
| Triceratops | 0.50 (0.65) | 0.37 (0.49) | 0.25 (0.32) |
| Brachiosaurus | 0.83 (1.04) | 0.62 (0.77) | 0.40 (0.51) |

Play: a Tyrannosaurus stops, its body turns after its head 2 ticks later, and both legs snap toward the default pose and step from there. How often that happens I did not measure. No test has a turn.

My third review said that a turn is safe because a walk lasts 8 ticks and the fade 5. That holds for a turn that is followed by a stop, not for these two cases.

Smallest cure: in `RestartableAnimationController`, when a clip starts while `REST_BLEND` still blends, take as from-point the old pose times the share that shows, as a clip with one key per axis (`RunningClip.asEaseIn` makes such a clip already). That cures both cases. Test: a walk that starts 1 to 4 ticks after a stop without the hold of the gait; no foot moves more in a frame than in a whole blend.

## What was asked

**The stop on one curve in 0.45 s.** The sum is right: the walk that goes out and the stance that comes in give exactly the way from the walk pose to the standing pose, with no step where the 5-tick blend ends.

| Within the 0.45 s | What happens |
| --- | --- |
| A walk again | Not before 8 ticks, when the old blend is over. It fades from where the leg is, and the two eased blends add up to one |
| A turn | From tick 5 on as a walk. Before that: finding 1 |
| A hit | Where `flinch` keeps the stance (all but the Brachiosaurus) the foot settles on under it. Else it fades from where it is |
| An attack, sleep, death, deep water | The settling stops and the pose fades from there in 5 ticks. No jump |
| A run to a stop | The smoothed speed cannot fall past the walk in one tick, so the walk clip plays for 8 ticks first and then ends in the stance. Only a run shorter than 8 ticks could end without one |

**Overlapping steps.**
- Two-legged: in the overlap both feet are up by about 13 % of the lift, less than half a pixel. To the eye one foot is always down. No test says so.
- Four-legged: at most two feet are over a pixel at once, in the order of the walk.
- In the clips that I tried, feet stay between -0.22 and 0.27 blocks, as in feet4.

**1.4 times the bend of `eat1`, Dilophosaurus: looks right.** In the step the knee opens to at most 122 degrees (walk clip 111, `eat1` 109, straight is 180), and the ankle stays within 63 to 117 (walk clip 58 to 118). The foot is never deeper than 0.05 and at most 0.18 up. In the picture the leg looks normal. The drawn size is one scale for the whole model, so it is the same at every growth stage.

**The soft blend at the start of a walk or run: no other clip changes.** Only a clip whose handler calls `followLegs` gets it, and only the movement controller does. It covers all bones of the walk and run clips, so neck and tail start softly too, and a change between walk and run is soft as well. Every other blend stays even.

**The two changed measures are honest.**
- Slide over 10 ticks: the stop now lasts 9. The limit is the same, and the longer window can only count more.
- 0.25 blocks in one frame: a soft blend is 1.57 times as quick in its middle, so 0.2 had to grow. But it grew for every species, and the report gives only the Brachiosaurus as the reason.

## NOTES

- The limit of 0.25 per species, or as a share of the size, would keep the small ones tight.
- A Brachiosaurus whose walk starts in the middle of the way back slides up to 0.85, now as much as a plain start before the whole work (0.84). Told in the report.
- `theSpeedOfALegHasNoCorner` covers the stop and the way back, not a start and not a cut. A cut in mid-step still has a corner in the speed, but no jump.
- The keys of the stance read the controller's time when the animal is drawn, not when its state is taken. An animal that is taken twice in one frame shows the later one. `RunningClip` works the same way.
- `valueNow` runs for each axis on each frame while the animal stands and steps. It allocates nothing, less than the eased keys of feet4.
- `required-tests.txt` is still open (your lists).

# Fifth review: `feet6-delta.patch` (fix round 11, no jump when a clip starts in the last blend)

Judged: `t12feet/feet6-delta.patch` on `g10a`. A dry run applies clean. In `g10a` the four animation classes that it builds on are those of round 10.

**Verdict: good to go in. No MUST FIX, no SHOULD.** The SHOULD of the fourth review is cured.

How checked: by reading only, against GeckoLib 5.5.8. The numbers of the feet are the builder's; I did not measure them again. No Gradle, no game, no tests run by me.

## What was asked

- **A turn after a stop, a walk after a turn: the jump is gone.** The share is taken after GeckoLib moved the time on for this frame, and before the new clip takes over. So the new clip starts at exactly the pose that the blend to rest would have shown on this frame. The stance starts to fade at its own share on the same frame, so the sum has no step.
- **Walk, stop, turn, walk within 10 ticks:** safe. The gait and the turn both ask for the walk clip, so from the turn to the walk the clip simply plays on, or there is a short stand and the same cure works again. Each leg clip that stops has played for 8 ticks, so its own blend of 5 is over and the pose that fades is a whole one. Nothing is left over from the clip before. The test has a turn after a stop and a turn after a turn, not all three in one run.
- **The turn pose:** right. The old pose there is already cut to the bones of the body, and the share counts from 0 for turns and shifts and from 1 for sizes, which an added pose needs. A turn to the other side soon after the first now goes on from what shows, where it jumped before.
- **The stance:** right. It says no to the new way, because it starts inside its own blend. With both it would count the share twice.
- **The changed expected number: honest.** The old one, 0, was the jump itself, written down as a known limit. The new one asks for the next step of the even blend, to 0.00001, and first makes sure that the old pose still shows. That is stricter than before.
- **The limits per species: honest.** Each is a little above the report's numbers; the Velociraptor is the tightest (0.20, limit 0.21). The Brachiosaurus needs 0.28 and gets 0.3, where the old limit let it have 0.36. Without the cure the test is red for every species at 1 tick (0.38 to 0.89).

## NOTES

- In the 5 ticks of such a start the legs dip a little toward the default pose, because the stance fades out sooner than the walk comes in. In the report's table no foot moves more in a frame for it than in a whole blend.
- The main controller still stops at once. A turn 1 to 4 ticks after a stop drops what its idle clip had blended in by then, on neck, arms and tail. That is old, and small, because an idle clip starts near rest.
- Still open and old: a clip that is cut in its own blend in goes on from its first frame and not from what shows. It needs a run that starts within 5 ticks of a turn, or deep water or death in the first 5 ticks of a walk. Rare.
- The test limit of the Brachiosaurus would not see the old jump at 3 and 4 ticks (0.26, 0.19). At 1 and 2 ticks it does.
- `required-tests.txt` is still open (your lists).
