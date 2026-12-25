# Check of Tasks 13, 14, 15 and 16 against HEAD (57332ee5), letter D

Read against: the code at HEAD, the sources jar `common/build/moddev/artifacts/vanilla-26.2-1-sources.jar`, the bytecode of SmartBrainLib 2.0.3 and of `fabric-lifecycle-events-v1` 4.1.4, the patches of NeoForge 26.2.0.93. The graph was not used: `graphify-out/` does not exist in the worktree or in the main checkout, and git does not track it.

Corrections to the lines 79, 80, 84, 93 and 94 (the section "How vanilla and the mod do it today") are here because Tasks 13 to 15 rest on them. Another letter can give the same ones.

## 1. Corrections

@@ 79
OLD: (`P/FenceAwareNavigation.java:340` to 368)
NEW: (`P/FenceAwareNavigation.java:350` to 379)

@@ 79
OLD: `runStraight` (553)
NEW: `runStraight` (564)

@@ 79
OLD: `turnSpeed` (588)
NEW: `turnSpeed` (599)

@@ 80
OLD: `FenceAwareNavigation.java:174` to 177
NEW: `FenceAwareNavigation.java:181` to 186

@@ 80
OLD: `BodyFit.feetAt` and `boxCellsEmpty` are not cached.
NEW: `BodyFit.feetAt` and `boxCellsEmpty` are not cached, and so are the two newest tests of F2.1, `isStepOntoFence` and `hasRoomToRise` (`P/FenceAwareNodeEvaluator.java:636` to 667). The evaluator's own `feetAt` and `WaterNodes.swimFeet` are cached for one search.

@@ 84
OLD: (`Dinosaur.java:2310`)
NEW: (`Dinosaur.java:2405`)

@@ 84
OLD: for a hunter near the end of its path (62 to 70)
NEW: for a hunter near the end of its path (84 to 94). It also has its own `attemptNewPath` (60 to 71): it calls the library's and then puts the time of the first failed path in a row back into the cannot-reach memory, so a hunter gives up 10 seconds after its first failed path

@@ 84
OLD: (`Dinosaur.mayWalkForNeeds`, 2325)
NEW: (`Dinosaur.mayWalkForNeeds`, 2420)

@@ 93
OLD: `ServerTickEvents.END_LEVEL_TICK` (`FB/ProjectNublarFabric.java:182`)
NEW: `ServerTickEvents.END_LEVEL_TICK` (`FB/ProjectNublarFabric.java:193`)

@@ 94
OLD: (`LandPathGameTests.findPath`, 879 to 885, is the main helper)
NEW: (`LandPathGameTests.findPath`, 946 to 952, is the main helper)

@@ 94
OLD: (`JumpGameTests.java:794` to 824)
NEW: (`JumpGameTests.java:907` to 937)

@@ 833
OLD: 503 to 507: the feet of a swimmer are set on the ground in shallow water)
NEW: `swimFeet` and `readFeet`, 534 to 569: the feet of a swimmer stand at its line or on the highest ground under the whole footprint; kept for one search in `feetHeights`)

@@ 845
OLD: (`ChaseWalk.java:62` to 70)
NEW: (`ChaseWalk.planOn`, 84 to 94)

@@ 850
OLD: the 100 searches in one tick of `JumpGameTests` (794 to 824) too
NEW: the 100 searches in one tick of `JumpGameTests` (907 to 937) too

@@ 851
OLD: (446 to 486)
NEW: (452 to 493)

@@ 852
OLD: (229 to 256)
NEW: (229 to 255)

@@ 856
OLD: whose feet `WaterNodes` sets on the ground (503 to 507)
NEW: whose feet `WaterNodes.swimFeet` sets on the highest ground under the footprint (534 to 569)

@@ 859
OLD: (`FenceAwareNodeEvaluator.java:448`, 463)
NEW: (`FenceAwareNodeEvaluator.java:451`, 466)

@@ 861
OLD: `jumpRiseBlocks()` gives the animal's own limit (`JumpEdge.riseLimit`).
NEW: `jumpRiseBlocks()` gives the `riseLimit` of `JumpEdge.Jumper.of(animal)`, and 0 when that is null (a species that never jumps, a rider, a small one). `JumpEdge.riseLimit` alone gives a rise above 0 for each species.

@@ 873
OLD: the level tick hooks (`FB/ProjectNublarFabric.java:182`,
NEW: the level tick hooks (`FB/ProjectNublarFabric.java:193`,

@@ 883
OLD: or has arrived for a fence break (only if that behaviour exists; else leave it out and report).
NEW: or breaks a fence. The behaviour exists (`E/ai/behavior/action/BreakFenceBehaviour.java`, in the fight list, `Dinosaur.java:2484`): it sets the attack pose from its start to each of its ends, so `isAttacking()` covers it and it needs no test of its own. Getting up from a rest (69 ticks, longer than the 60 of the detector) counts too: `HerdNeeds.isDown(dinosaur)` gives sitting, resting and rising in one call.

## 2. Text the task needs

Task 13. The tag constant has its place in `TagInit`, which no task lists. In a unit test tags are not bound and `state.is(tag)` throws ("Tags not bound", `Holder.Reference.boundTags`). An open gate has an empty collision shape, on which `DoorAim.freeMiddle` (209) would throw. Gates are not known to `holdsOpenDoor`, and the evaluator and `PathSearch` belong to Task 14.

@@ 814
OLD: the block tag provider in `NF/datagen` (tag `projectnublar:aligned_passages` = `#minecraft:fence_gates`).
NEW: `J/registry/TagInit.java` (the tag key, beside `THIN_WATER_COVER`), the block tag provider in `NF/datagen` (`ModTagProvider.BlockTag`; tag `projectnublar:aligned_passages` = `#minecraft:fence_gates`).

@@ 821
OLD: A closed gate or a narrower gap changes nothing.
NEW: A gate is found by a scan of the next nodes in `PathFollow`, on a new path and when the next node changes, never in each tick (block G172b); the marks of the search (`DoorNode`, `holdsOpenDoor`) know doors only, and their files belong to Task 14. An open gate has an empty collision shape, and `bounds()` of an empty shape throws: `freeMiddle` counts such a cell as free over its whole width, and a cell of the row that is no passage and has a shape narrows the gap. `PathFollow` hands `DoorAim` the tag test as a predicate, as `WaterNodes` gets `isFence`, because a tag read throws in a unit test. The tests of the door line-up stay green (`DoorAimTest`, the door tests of `LandPathGameTests`). A closed gate or a narrower gap changes nothing.

Task 14. What "failed", "another goal" and "no search" mean, the one caller that the text leaves out (vanilla's `recomputePath` takes the old path away first, `PathNavigation.java:101` to 110, and the library then clears the walk target in `stop`), and the rules of F2.1 that a kept second try must keep.

@@ 842
OLD: `SearchControl.lastResult()` reads PATH, REFUSED or FAILED for the newest request of the animal.
NEW: `SearchControl.lastResult()` reads PATH, REFUSED or FAILED for the newest request of the animal. A request for which vanilla runs no search because the animal cannot plan now (in the air, below the world, `PathNavigation.java:141` to 151, or in a jump or a climb-out, `isInAir`) passes no gate, counts as no failed search and reads as in Task 6: PATH when it gave a path, else FAILED. The place for the gates is so the call of the path finder itself: each search, the second try too, goes through `TollPathFinder.findPath`.

@@ 843
OLD: A request for another goal drops the pending try.
NEW: A request for another goal drops the pending try. The try also belongs to its walk, as every second search of F2.1 does: for food and water to the `WalkTarget` object that `needWalkGoal` noted, for a hunt to its prey. When the animal has another walk target or none, the try is dropped, also when the next request has the same goal block (`WaterPathGameTests.aHerdWalkToTheGoalOfANeedWalkThatEndedDoesNotRetry` stays green). The wait of 40 ticks begins when the second try has run and failed, not when it was refused.

@@ 844
OLD: Each caller reads `SearchControl.of(animal).lastResult()` right after its request.
NEW: Each caller reads `SearchControl.of(animal).lastResult()` right after its request. The navigation is a caller too: `recomputePath` (a changed block near the path, a straight run that got blocked, a jump that was given up). Vanilla's takes the path in use away, then searches, then forgets that it owed a plan; with no path the walk behaviour ends and clears the walk target. So on REFUSED the navigation puts the path that it had back and keeps the plan as owed (`hasDelayedRecomputation`), and asks again in the next tick, with no wait of 20 ticks.

@@ 845
OLD: On PATH and FAILED the library's steps follow as today (283 to 298).
NEW: On PATH and FAILED the library's steps follow as today (283 to 298), and the rule of the present override stays: when the memory held a time before the request and holds one after it, the earlier time goes back in (`ChaseWalk.java:60` to 71). A REFUSED touches neither. `PreyGameTests.aHunterWithNoWayToItsPreyGivesUpTenSecondsAfterItsFirstPath` and `aHunterThatGetsAWayToItsPreyInTimeHuntsOn` hold it and stay green.

@@ 846
OLD: does not `forget`, and keeps its ledges and its count.
NEW: does not `forget`, and keeps its ledges, its count and a busy way that it already found.

@@ 847
OLD: until the result is another one.
NEW: until the result is another one; only the first ask waits for its search tick (79).

@@ 848
OLD: the far-bank search does not run in place of a refused ledge search, and the next tick asks again.
NEW: the far-bank search does not run in place of a refused ledge search, and the next tick asks again. That needs a state "the search goes on" in `SeekBank`: today `start` (112 to 126) searches once, a null way ends the behaviour at its next check (`shouldKeepRunning`, 129) with its cooldown, and `tick` puts the next ask 20 ticks away (146). While the search goes on the behaviour runs, keeps the walk target that the animal has, sets no `nextWalkTime` and counts no new search in `countSearch`. The tests of `SwimEffortGameTests` keep their counts (they count starts).

@@ 849
OLD: After a search of an animal has failed in a tick, a search of that animal for another goal in the same tick reads REFUSED. A second try for the same goal stays allowed.
NEW: After a search of an animal has failed in a tick, a search of that animal for another goal in the same tick reads REFUSED. A search has failed here when it gives no path or a path that does not reach (`Path.canReach()`), though `lastResult()` reads PATH for the second: vanilla nearly always gives a partial path, also to a boxed-in animal. "Another goal", here, for the place in the line and for the kept second try, is F2.1's rule (`FailedRetry.isFor`, `FenceAwareNavigation.java:136`): a place at most 1 block away on each axis is the same goal, and so is the same prey wherever it goes; a request with several goals is the same when its set is the same. A second try for the same goal stays allowed.

@@ 849
OLD: The ledge search and the bank search test their next candidate in the next tick after a failed one, so
NEW: The bank search tests its next candidate in the next tick after a failed one, and the far-bank search that follows a failed ledge search begins in the next tick too. The ledge search ends at a failed search, as today (`LedgeSearch.java:101` to 103); it goes on in the same tick only after a path that reaches a ledge with a bad exit. So

@@ 856
OLD: `feetAt` and `boxCellsEmpty`.
NEW: `feetAt` and `boxCellsEmpty`, and the two tests that F2.1's last fixes added, `isStepOntoFence` and `hasRoomToRise`. `isStepFree`, `isStepOntoFence` and `hasRoomToRise` depend on the height of the feet at the node before (`fromFeet`), and the last one on that node too: their key holds it, or the cache holds what they read of each block.

Task 16. A path wins over everything today, `isFenceLike` counts an open gate, and the stand cache is up to 20 ticks old.

@@ 895
OLD: a class of `S` may not name a class of `P`), `BodyFit.canStand`,
NEW: a class of `S` may not name a class of `P`), `BodyFit.canStand` (for rung 2 only: its answers are up to 20 ticks old and it takes a drop of 3; for an animal with no herd the fit test that Task 10 gives it, because `DinoGroup.fit()` is one per herd),

@@ 906
OLD: The animal walks there for 60 ticks if the run is longer than 1.
NEW: The animal walks there for 60 ticks if the run is longer than 1. In these ticks the rung wins over a path in use: today a path wins over all steering (`HerdMoveControl.tick`, 857 to 862), and the walk behaviour asks a new path as soon as the old one is gone. So the rung sets the wanted position after the navigation did (step 3 of the tick order) and takes neither the path nor the walk target away.

@@ 907
OLD: when a fence, a wall or a closed gate lies on the line between the animal and the spot (audit 344).
NEW: when a fence, a wall or a closed gate lies on the line between the animal and the spot (audit 344). `BlockReads.isFenceLike` counts an open gate too: the snap lets an open gate pass. The snap reads each block itself in that tick, never through the stand cache of `BodyFit`.

## 3. Rule differences

1. **A stuck swimmer (Task 16, line 902 against line 197).** The plan: the detector and the ladder are "for every dinosaur", and "Swimming stays as F2.1 has it". Both cannot hold: a swimmer that stays at a wall or a bank for 3 s gets the ladder, rung 2 finds no ground, and rung 3 sets it on a block top up to 1.5 blocks higher, so out of the water, past the rules of the climb-out (`S/ClimbOut.java`, `S/LedgeSearch.java`); F2.1 has its own ways for a stuck swimmer (`FenceAwareNavigation.doStuckDetection`, 477 to 492; `SeekBank.isStuck`, 276; `ClimbOutOfWater`). Proposal: both counts stand still while the animal swims (`waterMode()` is SWIM), and a unit test `aSwimmerIsNeverStuck` in `StuckDetectorTest`. **A player would notice it** (an animal that jumps out of the water by itself). The proposal keeps the older line of the plan, so it needs no new decision, only a word to the lead.
2. **A hunter that has no way to its prey (Task 16).** No fault of the text, but new since the plan was written: F2.1's last fixes let a hunter below prey on a pillar give up 10 s after its first failed path (`PreyGameTests`, 456 to 477). The ladder starts after 3 s and its three rungs take 3 s each, so in these 10 s the hunter now steps aside and is set on a spot beside it at about second 9. Proposal: build as written; the two `PreyGameTests` named in part 2 are tests that Task 16 must keep. **A player would notice it a little.** It follows from the decided rule "target farther than width + 2".

No other rule of Tasks 13 to 16 changes. Notes for other letters:
- Task 17: `WaterPathGameTests.aHerdWalkToTheGoalOfANeedWalkThatEndedDoesNotRetry` (573) calls `recomputePath()` and counts the second search in the same tick. With "`recomputePath` only marks" that search comes in the next tick: the count of its second step must move one tick. `giveUpJump` (459) also asks its new plan in the same tick through `recomputePath`.
- Task 9: its two block tags need `J/registry/TagInit.java` in its file list too.

## 4. Checked and right

- Task 13: about 30 references. Right: `runStraight`, `isStraightWayFree`, `fullSupport`, `DoorAim` and its test, the three config keys, the package pair `P` to `registry`; all new test and class names are free; the block tag provider is `ModTagProvider.BlockTag`, and only this task edits it in group 3.
- Task 14: about 75 references. Right in vanilla: `PathNavigation` 87, 140, 145, 153, 165 to 167, 292, 403; `PathFinder` 104 to 107 (one `distance` call per step, before `costMalus` is read); `WalkNodeEvaluator` 53, 110, 173; `ServerLevel` 1119. Right in the library: `MoveToWalkTarget` 170 to 180, 223 to 243, 272 to 275, 283 to 298. Right in the mod: `TollPathFinder` 46 to 51 and 60, `JumpEdge.riseLimit` 151, `LedgeSearch` 99 to 121, `ClimbOutOfWater` 77 to 89, `SeekBank` 206 to 211 and 225 to 235. The two F2.1 tests exist under their names. With exact goals a third one could contradict the throttle, `JumpGameTests.aHunterMakesNoJumpDownFourBlocks` (579: a goal and the block above it in one tick); with the "same goal" of part 2 it does not.
- Task 15: about 25 references. Right: `NeoForgeGameEvents.java:249`; `SERVER_STOPPING` fires at the head of `stopServer`, before `saveAllChunks` (`MinecraftServer.java:638`, 672); `Block.getDrops`, `GameEvent.BLOCK_DESTROY`, level event 2001; no leaf or log is broken in `E/` today (only the thin cover, `SwimTravel.java:313`); all new names are free. NeoForge 26.2.0.93 posts `ServerStoppingEvent` in `runServer` after the last tick, so before `stopServer` and its save (patch of `MinecraftServer`). One difference between the loaders: after a crash in a tick NeoForge skips that event and still saves, Fabric fires its own. A leaf stays in the world until its unit runs, so nothing is lost; the drops of a log that a charge just removed would be, on NeoForge after a crash only (no charge exists before F2.21).
- Task 16: about 25 references. Right: `ProgressMonitor`, `blockedTicks`, `isWaiting`, `moveOperation()`, step 8 of Task 11's order, block B81b; all new names are free; only this task edits `HerdMoveControl` in group 3.
- Group 3 as a whole: no two tasks edit one file outside the owner table. New fields of the navigation and the move control need no row in `DinosaurFieldsTest` (its table `HELD_BY_VANILLA` covers both).
