# F2.2 review: the late patches

Tree read: `S/g6y`. By reading only: no Gradle, no game. Paths are under `common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/`; `social/` is `ai/behavior/social/`.

**Verdict: no MUST FIX. Three SHOULD: two in `pathend.patch`, one in `fix8.patch`.** `fix9.patch` is right as it is.

## MUST FIX

None.

## SHOULD

### S1. Swimmers of one herd lose the only thing that keeps them apart (`pathend.patch`)
- Where: `social/PassingMates.java:69` (`walkThroughEachOther`), with `social/BodyGuard.java:466` (a swimmer on a path has no guard) and `social/TravelFollow.java:280` (`leaveWater` asks for a herd path at once).
- Story: nine Gallimimus swim a river behind their leader. Near the bank each follower gets a herd path to the same arc of the trail, in its own lane. The first one slows down for its climb. The next one in that lane has no guard in water and, new, no push, so it swims into the first one, and a third one can follow. Where the bank is narrow all lanes are one. The doc of the guard (`BodyGuard.java:446`) relies on the push: "Bodies in water push each other apart, as on the fallback path".
- Not shown in the game. The measurements of the patch are all on land, and no scene of `JourneyWaterGameTests` measures a gap in water.
- Smallest cure: in `walkThroughEachOther` return false when one of the two swims (`waterMode() == Mode.SWIM`). That is the old state in water.

### S2. A walker can now go deeper into a mate than before (`pathend.patch`)
- Where: `social/PassingMates.java:42` (`wouldStopInMate`), `ai/behavior/action/ChaseWalk.java:70`.
- It looks only at the place where the animal is, never at the end of the path. "Go on" helps only when the end is free.
  - `social/TravelFollow.java:552` (`closeUp`) asks for a path to the slot with no test for mates, unlike the other asks.
  - The other asks test the goal once, when they ask. A mate can stop there while the walker is on its way.
- Story: a herd arrives and closes up. A mate stands in the slot of a late member; that is why the late one is stuck and gets a path. Before, its walk was over 2 blocks before the slot. Now it finds a mate too near there, walks on, and ends in the middle of the mate. The push comes back only when the path is over, and the unstack only 20 ticks plus 10 ticks later.
- Smallest cure: go on only when the end of the path has more room than this place, measured with the same trunks. Else stop as before.

### S3. The look for room beside a young can load land (`fix8.patch`)
- Where: `social/YoungGuard.java:315` (`currentBlockPosition`), `roomBeside`, `isUnderfoot(Dinosaur, BlockPos)`.
- For an adult 3 columns wide it reads blocks up to 2 columns from the young, also in open ground (east and south first). `Level.getBlockState` loads or generates a chunk that is missing, and waits for it. Before, the walk read the block of the young, and one beside it only at an obstacle.
- Story: a player walks on with a Brachiosaurus herd. The young that a step held back stands within 2 blocks of the edge of the loaded land. It is still found (`GroupManager.resolve` also gives animals in loaded land that does not tick). The adult that goes back asks for its goal several times per tick, and each tick can load the chunk behind the edge again. The package has `ChunkLoadWatch` against just this.
- Smallest cure: before `roomBeside`, test `level.hasChunksAt` for the square of `columns - 1` blocks round the block, and return the block itself when it says no.

## NOTE

- N1 `social/BodyGuard.java:482`, `social/HerdMoveControl.java:61`: the comments still say that vanilla's push keeps a passing animal and its mates apart. That is no longer so.
- N2 `social/StuckLadder.java:280`: a stuck animal that turns to and fro is found later, not never. A turn stops the count and does not reset it, so each look within 15 degrees of its way still counts. Only one that is never within 15 degrees is not found; a follower then still has `ProgressMonitor`, and a path has vanilla's own stuck test.
- N3 `social/StuckDetector.java:84`: `progressBlocks` still uses 60 ticks, and its doc says "in a window", which is 79 or 85 for the slow ones. It errs to the safe side.
- N4 `social/YoungGuard.java` `roomBeside`: it does not ask for ground under the columns. With a step in the east and a drop in the west the goal can hang over the drop, and vanilla moves it down to the bottom. The adult did not reach the young there before either.
- N5 `roomBeside` cost: up to 9 squares of 9 blocks for 3 columns, some calls per tick, only for an adult on its way back to a young.
- N6 `Dinosaur.java:2842` and `:2863`: the brain still builds its own prey walk, and `lookForPrey` is a copy for the GameTest. So the test does not test the walk of the game. `arch.py` meant one call in both places.
- N7 `arch.py` must not run on `g6y`: its changes are in there already in part. It would add the import and `ruleLoads` a second time, and then stop at `Dinosaur.java`.
- N8 `wouldStopInMate` does not look at the height, so a mate on a ledge above counts too. The walker only goes on to the end of its path.

## What holds

- **fix9.** A kept search ends when the walk target is gone or is another one (`isNeedGoal` compares it with the one that was named last), when the need names another goal (water to food), and 20 ticks after the last ask. It belongs to one animal and dies with it, so two animals cannot mix. On a lead nobody asks, and it runs out. A second search that fails still starts the 40 ticks and gives the first path back. Each second search passes `admit`, so the herd gate and the budget of the level hold.
- **pathend.** Other herds, players, other mobs and young with no herd are pushed as before. The class keeps no memory, so nothing leaks. A walk still ends: at the end of its path, at the hold of the guard, or at the time limit of the library. The look costs one grid search, only near the goal. Vanilla's team rule comes before the push and is not touched.
- **fix5.** `herdOf` uses the same 16 blocks as `CalfFollow`. The 8 ticks of `rulesChanged` cover one growth pass of each animal.
- **small2.** A new order waits until the old walk target is gone, so an order that is "too long" does not spoil the next one.

## Not checked

- S1 and S2 in the game. Neither `JourneyWaterGameTests` nor a pile of 100 animals was measured with `pathend.patch`, as far as the reports say.
- The full run `fast/g6Y` was still going when I looked. The logs of `pathA` (113), `hungry` (17) and `t19peF3` (25) are green; `t19peN` has 2 red of 25, the optional trail scene.
- Whether a steered Brachiosaurus in a real cage flips its heading often enough for N2 to matter.

---

# Second section: the three last patches and `late.patch`

Tree read: `S/g6q`. By reading only: no Gradle, no game. Paths as above.

**Verdict: no MUST FIX and no SHOULD.** S1, S2 and S3 of the first section are cured. One choice in `fix11.patch` is for the lead (N9).

## MUST FIX

None.

## SHOULD

None.

## NOTE

- N9 `social/JourneyState.java:281`, for the lead: the next journey ends the order. The herd leaves, the adult goes with it, and the young stays alone behind the bank: the new trail begins at the leader, so nothing marks the young as held any more. The next urgent trip can come soon after the last one. The report names this as open.
- N10 The order lives only in memory, with the trail. A save and load, a change of the leader, and a merge for the herd that is taken in all end it. Then the adult goes back to the herd and leaves the young.
- N11 `social/HerdLeading.java` `lateMembers`: an adult that is with its young already still counts as late, because it is not at its slot. So the close-up then lasts 400 ticks and not 100. That was so before. Cure if wanted: leave guards out of the list.
- N12 For up to 600 ticks (before: 400) the followers stay under the rules of the journey: no sleep, and food or water only at a critical bar.
- N13 `social/JourneyPolicy.java:36`: the class doc still gives `CLOSE_UP_TICKS` as the most.
- N14 The trail does not change while the herd grazes. If the leader goes back over the bank by itself, the adult still stays with the young until the next journey. Nothing is wrong to see but one that does not graze with the others.
- N15 `social/PassingMates.java`: the end of the path is judged with the mates as they stand now. One that stops there in the last moment is still met. The push and the unstack part the two then.
- N16 `animation/MovementGait.java` `evened`: it covers one still tick. After two or more in a row the faster ticks can still show the run.

## The questions

- **A herd that never grazes again:** no. The wait ends at 600 ticks, also for a drag, and an adult or a young that is not loaded does not count.
- **An adult that starves or never sleeps:** no. The herd is in GRAZE, so it may go to food and water at any bar, and `sendTo` leaves such a walk alone. `Rest` does not ask for a free walk target, and an animal that is down gets no order. While it is far away at the water, another adult can get the order.
- **The leader as the only adult:** it is never named as a guard, so nothing waits. It goes back by itself after the journey, as before.
- **Apart:** `APART_TICKS` is 72,000, not 6,000, and the range is 32 blocks from member to member. The next journey ends the order long before that. If it does come to it, the adult gets a herd of its own and its order goes; the bond of the young is to the animal and stays.
- **The 100-tick close-up:** still 100 with nobody late and no adult on its way.
- **Packs:** the same code. A pack only travels when it lacks something, so an adult can stay with its young for days. It lives by its own needs then.
- **`pathend2`:** a swimmer keeps its push and stops as in the library. The walk goes on only when both the last place and the place 1 block before it have more room than here, so it still ends.
- **`fix10`:** both looks go through the test. A chunk that is still loading can count as loaded, as elsewhere in the package.
- **`late.patch`:** a real stop is seen one tick later. A real start of a run loses at most the way of one tick. The brake and the leg rate read the raw speed as before.

## Not checked

- Anything in the game. I read the logs: `eleven_good` 26 of 26, `eleven_bad` 14 red, `t19peF4_b` 25 of 25, `t19peF4red_b` 4 red. The full run `g6Q` had no end yet when I looked.
- An adult that stays with a young through a night, a drink and a meal: no scene runs that long (the new one runs 300 ticks after the trip).

---

# Third section: `gap2.patch`, `look28.patch` and the two limits

Tree read: `S/g7c`. By reading, and by reading the logs of the runs: no Gradle, no game. Paths as above.

**Verdict: no MUST FIX. Both patches are right. Two SHOULD, both behind the limits (S4, S5); neither comes from the patches.**

## MUST FIX

None.

## SHOULD

### S4. Behind the 3,600 ticks: a follower paces before its own free gap for half a minute
- Seen in the log `fast/gap2_1/log1`, copy x3, animal E2 (a Triceratops). Its herd has the turn, and the whole other herd is far away. From tick 1,940 to 2,640 it is at x 58, right at the mouth, and walks along the wall from z 55 to 58.6 and back, five times past the opening at z 57. Between these ways it stands and turns. In 880 ticks before the gap it turned by 1,479 degrees. Its mate E1 behind it: 1,060 ticks and 1,607 degrees.
- It is not that copy alone. In the 32 copies of gap2_1 and gap2_2 six followers of five copies spent 800 ticks or more within 4 blocks of the opening in their own turn, not held by the test. Some of that is a fair wait for a mate; I did not split it. (Script: `S/r12feet/pace_review.py`.)
- Likely cause, from the code and the log, not proven: the leader waited there, stepped aside and came back, so its trail has a hairpin before the opening. The place of E2 on the trail goes to and fro between arc 19 and 21, so its steering point lies now on one side of the opening and now on the other. The stuck window never ends, because each tick in which it yields to its mate starts it again (`social/ProgressMonitor.java:52`, `TravelOrder.waitsOnPurpose`). So it asks for no path. When E3 got a path at 2,240, it was through 100 ticks later.
- In play: two herds meet at a gate, one waits, and then its animals walk up and down before the open gate and turn on the spot. The lead has just said what he thinks of turning on the spot.
- Cure: none for tonight. `gap.patch` cured a part of it (the point that counts as reached) and is out for a good reason. Keep the 3,600, but write the real reason beside it, and put this in the backlog and in the hand-back. A start for later: with the turn, the gap ahead and no way made for one window, ask for a path also when it yielded in between.

### S5. The 2,400 ticks for two herds of six: the comment leaves out a red run
- `gametest/GapGameTests.java:97` says "both herds took 1,772 to 2,139 ticks". In `fast/sixT` (17:28, without gap2) copy x8 was not through after 2,400: W4 had just come out and W5 stood before the gap. With gap2: 10 of 10 in mix7b and 1 of 1 in g7B. At 1 in 8, eleven greens come by chance about one time in four, so this does not show that gap2 cured it.
- Likely cause, read from the code: `Visit.hasExit` (`social/GapTurns.java`) asks for an active journey. The leader of W arrived, and its journey ended after 1,484 ticks with "2 of 5 members are not at their slots" in the log. From then on W4 and W5 do not count as coming, their herd loses the turn, and all of the other herd goes before them. So this is no jam but a third turn, and gap2 does not touch it.
- In play: the last two of a herd stand before the gap for another half a minute, while their herd grazes on the other side.
- Smallest cure for now: say in the comment what was seen, and give the scene room for the third turn (about 3,000 ticks), or it will be red now and then as a required test. For later: count late members as coming also after the journey, until they are through.

## NOTE

- N17 `social/GapTurns.java:903` `forgetIdle`: `lanes` and `heldTicks` are cleaned only when a gap is removed. While one gap stays for long, they keep an entry for each herd and animal that ever waited. Small. Cure: clean them in each pass.
- N18 A gap whose walls are gone stays as long as somebody of a grazing herd stands in its cells at the moment of each look. Another herd can then wait up to 200 ticks before open ground. Before, each member that walked through did the same, so it is only longer now.
- N19 For the lead: with 28 blocks more members turn on the spot when one joins (`NewcomerLook.turnTo`). He said that a Brachiosaurus should never turn like that. Tell him of both together.
- N20 `amembertwentyfiveblocksaway...` reads the config file of the server, so it is red on each server with an old file. The unit test holds the default already; the environment of the scene can set 28.
- N21 Large animals can join from up to 31 blocks, and then nobody looks. The report says so.

## The questions

- **A gap that is never forgotten:** a dead, removed or unloaded animal is in no snapshot of the bodies, so it holds no gap. A herd with no loaded leader is dropped. One that rests in the gap keeps the gap, and that is right: it does stand there. It holds nobody for more than 200 ticks of patience, and it counts as on its way out for 100 ticks after its last step. A member that comes behind its leader counts only during the journey.
- **Memory:** one gap for each place, and no entity in it. See N17.
- **Cost:** an idle gap is settled at most once per 200 ticks when it stays, and once before it goes. That is one search of the grid and one of the young.
- **Chunk borders:** the settle reads bodies and entities, never a block, so it loads no land. A part of the herd in land that is not loaded does not count, as before.
- **The loop over the gaps:** the settle changes no list of gaps, so the loop is safe.
- **look28:** the sight test still asks for loaded land first, at most 8 newcomers for each member. The 0.01 degrees are right: the fault that the check once found was 1.33.

## Not checked

- The cause of S4 and S5 by a run. For S5 the log has no line per tick.
- `gap2` with more than two herds at one gap.

---

# Fourth section: `gap3.patch` and `scenepin.patch`

Tree read: `S/g8a`, and the logs `fast/gap3`. No Gradle, no game. Paths as above.

**Verdict: no MUST FIX. `gap3.patch` is right and it helps. One SHOULD on what `scenepin.patch` takes out of sight (S6), one on the runs (S7).**

What gap3 does, from the logs (450-tick scene, the three followers of the second herd, time within 4 blocks of the opening in their own turn; `S/r12feet/pace2_review.py`):

| | gap2 (32 copies) | gap3 (16 copies) |
| --- | --- | --- |
| 600 ticks or more | 7 of 96 followers | 0 of 48 |
| the most | 1,060 ticks, 1,607 degrees turned | 580 ticks, 899 degrees |

The median is as before (290 and 270). E3 of x7 is not in it after its gap was forgotten.

## MUST FIX

None.

## SHOULD

### S6. The scene is pinned against something that is common in play, not a chance
- Where: the comment in `gametest/GapGameTests.java:795` ("By chance a herd can begin its next one after 2,400 ticks"), and "2 of 112 copies" in the report.
- The next roaming journey is set when a journey **starts**: 2,400 to 6,000 ticks later (`social/LeaderJourney.java:131`, `social/JourneyPolicy.java:295`). In this scene the way is about 56 blocks. In play it is 156 to 314 blocks (`JourneyPolicy.java:17`). At the 0.045 blocks per tick that the report gives for a Triceratops that is about 3,500 to 7,000 ticks. So at the end of a real journey of slow animals the next one is mostly due already. It then begins as soon as the leader has 75 % of its stamina and it is no rest hour.
- What it does: `JourneyState.begin` clears the late members (`:280`). The one before the gap gets a slot on a new trail that begins at the leader. It stands with speed 0, as E3 did for 1,240 ticks, or longer when the herd goes the other way. It also takes back the cure of S5 in just these cases.
- In play: a long journey ends behind a gate, two animals are still before it, and the herd sets off again without them.
- To pin the scene is right: it tests the turns at a gap. But say what it leaves out. Smallest cure now: correct the comment, and write the backlog line and the hand-back with the real numbers.
- For later, the small cure with a limit: no new roaming journey while the herd has late members, for at most `GUARD_WAY_TICKS` (600) after the end of the last one. The limit answers the worry of the report about a late member that sleeps or is not loaded.

### S7. No scene with another narrow place has run with `FileWait`
- `fast/gap3` holds two scenes, both with the one gap. `FileWait` acts wherever a trail has room for one only: a corridor, a forest, a lane. There a file that stops and goes can now ask for herd paths, and on such a path an animal walks through its mates.
- By reading it is safe: the goal lies outside the narrow part or there is none (`TravelOrder.fallbackArc`), the wait for a turn in the file does not count, and each member asks at most once per 160 ticks, inside the budget of the herd.
- So: before it goes in, run the corridor, the gap of 36, the forest, the bands and the long lane of 100 with it, and compare the overlaps with those before.

## NOTE

- N22 `social/GapTurns.java` `isExpected`: a late member that sleeps within 16 blocks before the gap keeps the claim of its herd until it is through or the next journey begins. Another herd then waits its 200 ticks before an empty gap, each time it comes. Before gap3 it did not. Cure if wanted: after the journey count only a late member that is not `resting`.
- N23 `social/TravelFollow.java:348`: `isTooLong` starts its time again also when `mayAsk` says no, so that answer is lost for another 160 ticks. Ask `mayAsk` first and the time runs on. It costs up to 8 seconds, seldom.
- N24 No test holds the two calls (`TravelFollow`, `countComing`), as the report says. The games hold them only by their time.
- N25 The comment of the scene of six is right now. The limit stays at 2,400; the most with gap3 is 2,016 in 10 copies.

## The questions

- **Late members:** a dead or unloaded one is in no snapshot of the bodies, so it does not count. A cut off one leaves the list within 5 ticks (`followLate`). One with no way leaves it with the last rung of the stuck ladder. One that sleeps: N22. None can hold another herd for more than the 200 ticks of patience.
- **A change of the leader while the herd grazes:** the trail and the slots go, so each late member counts as arrived within 5 ticks and leaves the list.
- **Young:** they count only during a journey, as before.
- **Another herd's turn:** a follower that the gap rule holds stands with no mate that closes its way, so its time starts again. One that gets a path all the same is held before the gap by `holdsWalk`.
- **N17:** cured.
- **Does the pin stop a scene?** No. It comes after the first journey began, and no scene starts a second one for the same herd. The leader that walks to a need in one scene is of the herd that is not pinned.

## Not checked

- How often a real journey ends with late members. S6 says only that the next one is mostly due then.
- The run `fast/gap8` had just begun.
