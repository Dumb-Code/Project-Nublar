# Review of Task 27 (debug lines and the route command)

Judged: the frozen tree `scratchpad/t27/run1` against `scratchpad/t19/treeHd` (the five Room files left out: Task 22). I read the code, the vanilla 26.2 sources and the report of 06:57 UTC ("built; the game runs are queued"). I ran no game and no Gradle; no game result was there. One small Java program (`scratchpad/r27/chk/C.java`) gave the numbers marked "calculated".

Result: the command is safe (operators only, one place of the budget, no chunk load, nothing left behind), and animals behave as before when nobody debugs. Three small things must be repaired.

Paths: `J` = `common/src/main/java/net/dumbcode/projectnublar`, `P` = `J/entity/dinosaur/ai/util`, `S` = `J/entity/dinosaur/ai/behavior/social`.

## Findings

1. **MUST FIX: the stick names a corner that the body has not passed, and sometimes never passes.** `P/PathFollow.java` 501 calls `CutCorner.noteLeftOut` in the tick in which the straight way is chosen, and the time of that tick is kept. The controller's rule is: it counts "only when the body passes it outside the arrival reach".
   - **Never passed, block case.** A block appears right before the body: `StraightWay.check` drops the way and calls `giveUpPath`, and `PathReplan.giveUp` puts the new path in place in the same tick. Then `followThePath` takes the branch `getPath() != path` (206 to 208), which does not forget the corner. Only the other branch does (209 to 210). So the line "A straight way that is given up takes its corner back" (report, difference 5) is true only when the path object stays.
   - **Never passed, other cases.** The walk ends, or another path starts, before the corner. Nothing forgets it there either.
   - **Wrong age.** The way can be 16 blocks long. Calculated: a walk to a goal 15 east and 2 south can have its corner 12.9 blocks ahead. A Brachiosaurus at its walk (0.065 blocks per tick) gets there after about 198 ticks, so the line is gone when the body cuts the corner. A Gallimimus (0.14) gets there after 92 ticks, so the line stays for 108 ticks and not 200.
   - **A real corner is lost.** `forget()` (210) also clears a corner that the body did pass earlier, when a later way with no corner of its own is given up.
   - Way out: keep the left-out corner as a candidate; note it with the time of the tick in which the body is level with it; drop only the candidate when the way, the path or the walk ends. `aCutCornerIsShownFor200Ticks` counts from the tick of the note, so it still fits. Add one step: a way that is given up before its corner reads "no cut corner".

2. **MUST FIX: a sneak-use on a dying animal throws, after the switch has already changed.** `J/item/DebugStick.java` 127 flips `fixedTravelSpacing`, then 128 asks `HerdDebugVisuals.spacingOf` (155) → `DinoGroup.sizeOf(animal, level)` → `LoadedMembers.animal` (711). `GroupManager.resolve` gives only a living animal, so for a dying one this is `IllegalStateException: the member ... is not loaded`.
   - Reached in play: a dying dinosaur stays until its death clip ends (`Dinosaur.tickDeath`), it can be clicked (`LivingEntity.isPickable` is `!isRemoved()`), `Mob.interact` gives PASS for it, and then `Player.interactOn` uses the item.
   - The server logs "Failed to handle packet ..., suppressing error" and does not stop. But all herds have the other spacing now, and the tester gets no message. Before this task the message came.
   - Way out: make the `TravelOrder.Size` from the `Dinosaur` that the caller has, not from its id.

3. **MUST FIX: `aCutCornerIsShownFor200Ticks` can stop the whole GameTest server.** `J/gametest/DebugToolGameTests.java` 396: `assertValueEqual(walk.lastCutCorner(), ...)` with a null value is a `NullPointerException` (`GameTestHelper` 1077: `value.equals`), and `GameTestSequence.tick` catches only `GameTestAssertException`. It is the same fault as finding 4 of the review of Task 26.
   - It happens exactly when the feature is broken: with no corner of the detour, the corner of the step before runs out after 200 ticks, and the value is null.
   - **`run1C` has that change (no `noteLeftOut`), so expect a server crash about 200 ticks after the first corner, and no results of the tests after it.** Do not read its missing results as red or green. Repair the line first (test for null, or put the expected value first), then run C again.

4. **NOTE: a wide animal that comes to its pin from the east or the south keeps the pin.** `RoutePins` 108 to 112 measures to the middle of the pinned block. The path node of a wide body lies up to 1 block beside the block's middle, and the search ends one block before the goal. Calculated end places: up to about 2.2 blocks away for a body 2 columns wide (Tyrannosaurus, Triceratops), 2.2 to 2.9 for the Brachiosaurus. The rule is built as written ("feet within 1.5 blocks"). The report names only the Brachiosaurus. Then `again` answers after an arrival, where the task wants "no pin".

5. **NOTE: most walks over open ground will read "Cut corner".** A path to a goal that is not straight or exactly diagonal has a bend, and the straight way leaves it out. Calculated: goal 16 east and 6 south, corner 3.3 blocks beside the way. That follows from the rule that the controller gave. The lead should know it before he reads the line as a fault.

6. **NOTE: what no test holds.**
   - "Never a jump" (`PathFollow` 237): no test and no broken copy.
   - The version in the room line (argument 4), and the line for changed ground (`room.stale`). The report names the second one only.
   - The text "first 24 nodes match, differs later" as an answer of the command; only `RouteReportTest` has the number behind it.

7. **NOTE: the class text of `S/HerdDebugVisuals.java` (line 50) says "Nothing here changes herd state: only read-only accessors".** `spacingOf` now lays the slots of a travelling herd again. Its own Javadoc says so; the class text needs the exception.

8. **NOTE, older than this task: the sneak-use has no test of who the player is.** `mayRead` guards only the info dump. A survival player who holds a Debug Stick can switch the spacing of every herd on the server and gets the new line. The task does not ask for a change; for the backlog.

## For the merge

- `S/TravelOrder.java` in the worktree is newer than the base of this tree (`CHANGE_GAIN`, `addMissing`, `shouldChangeSlots`): take over the lines, not the file.
- `S/RoomRecords.java` in `run1` is an older copy than `t22/work` (without `HerdYoung.forEachYoung`): do not take it from here.
- `run1` has no change in `ModGameTestProvider`, and its `en_us.json` has none of the 28 new keys. The first comes with `t27/lists5`, the second with `runData`. Without `runData` a player reads raw keys.

## "Differences from the plan" that the report must name

It names 1 to 8, and they agree with the code but for difference 5 (finding 1). Missing: the corner is counted when the way is chosen (or its repair), and the pin of the two-column species (finding 4). It says under "To know" that an ask to the goal of a journey keeps the limits of that journey; that is right.

## What I checked and found right

- **Who may run it.** `route` hangs under `debug`, which asks `LEVEL_GAMEMASTERS`; a player must run it (`getPlayerOrException`). The test runs it at level 0. The info dump of the stick stays behind `mayRead`.
- **Which animal.** The watched one, else the one in sight, 32 blocks, a block hides it. `debug preset` keeps its old reach. A watch ends in another dimension, so animal and place are in one level.
- **Cost and budget.** One search per ask, with the species' node cap. `admitNoQueue` with the gate of the level: refused when others wait, no place in a line, and the animal's own place stays. `getLoadedBlockPos` refuses a place that is not loaded; `goalInLeaves`, vanilla's `createPath` and `PathNavigationRegion` use `getChunkNow`. No chunk load found.
- **Read-only.** `inspect` comes back before vanilla's method, so path, target, stuck clocks, open request, `failedSearch` and `SearchCount` do not change; `lastResult` is put back in `finally`. Each later search sets toll, limits and node count itself.
- **How the search ended.** The evaluator stops at `landNodes - 1`, and `exit()` tests the same number.
- **Pins.** 16 per level, a new pin of the same animal is the newest, the oldest goes. Dropped in the next tick when the animal is gone, unloaded or in another level. The map holds levels weakly and no entity. The step is registered once; `everyTick` may run on any thread. With no pin: one look-up per level and tick.
- **Animals when nobody debugs.** `run`/`find`, `rangeOf` and `swimShare` are the old lines, only moved. `PathFollow` only notes; the loop runs only when a straight way gets longer. `TravelOrder` writes one more number per row place.
- **Spacing.** Open 4.18 and 3.80, tight 2.80 and 2.80 for an adult Gallimimus fit the table. The row decides on a journey, the ground elsewhere.
- **Texts.** 28 keys, all in `ModLangProvider`, each with the right number of arguments. The old literal lines stay; the path line and the spacing message changed and are keys.
- **Sides and packets.** No client class. Answers go to the one who asks (`sendSuccess(..., false)`, `sendFailure`), stick lines to the holder only.
- **Packages.** `L` names vanilla only, `item` names `S` and `L`, the command names `E`, `L`, `W`, `G` names no command class. No line in the ArchUnit store, no test removed or weakened. Edits outside the list are the ones that the controller allowed.
- **Tests.** All 8 names of Step 1 exist and ask for what they say; apart from findings 3 and 6 each has a broken copy or a check that must fail.

# Re-review

Judged: `scratchpad/t27/run2` against `run1` (own lines only; base `t19/treeK`, Room files of `t22/run2`), and the new report. No game run seen: `t27b` and `run2B` to `run2E` are queued. I ran the compiled `CutCorner` in a small Java program (`scratchpad/r27/re`).

Result: all three MUST FIX and all notes are repaired. No new MUST FIX.

1. **Cut corner: right now.** It is noted when the body is level with it, not when the way is chosen. Measured on an open-ground path (6 slant steps, then 10 straight; Gallimimus walk): one note only, in tick 56, 7.84 blocks along the way; the corner lies 7.7 along. The old `forget()` is gone, so a real corner stays when a later way is given up. A walk that ends, a new path or a way that is given up before the corner notes nothing: `wayFrom` is null in the next call and `first` starts again at the next place. Landings, take-off places and door line-ups are not noted. The GameTest and `CutCornerTest` hold these cases, and copies C and D break them.
2. **Dying animal: right.** `sizeOf` takes the animal and not its id. The layout code is the same, only moved. The test clicks an animal with health 0.
3. **Null in the test: right.** Both places compare from the side that is never null.
4. **Pin of a wide animal: right.** It measures to the flat box at the feet. This is wider than the plan's "feet within 1.5 blocks"; the report says so (difference 8). New GameTest with a Triceratops and a Brachiosaurus.
5. **Tests of note 6:** the landing, the version, the changed ground and "differs later" each have one now.

**NOTE: the cost per tick is small, but it is not "one comparison".** `CutCorner.walkOn` makes up to 5 `Vec3` per tick for each animal on a straight way, also when nobody debugs, and 3 when all its corners are passed. Off a straight way it makes none. Measured: about 0.1 microseconds and 80 bytes a call when compiled, 200 bytes before that. For 100 animals that is about 0.01 ms per tick, so nobody will see it. It is still against "no allocation per tick that the task does not name", and the class text and the cost table of the report say less than that. Way out: return before any vector when `first >= next`, and take the dot product from plain doubles.

Still open: the results of `t27b` and `run2B` to `run2E`.
