# Review of Task 26 (the saved herd, and a part that stays apart)

Judged: the frozen tree `scratchpad/t26/run1` against `scratchpad/t19/treeB`. Logs read: `fast/t26a/log1` (run1, 18 of 19), `fast/t26run1A/log1`, `fast/t26run1B/log1`. I ran no game. Two small Java programs in `scratchpad/r26/probe` gave the numbers marked "measured". The builder has a newer tree (`t26/run2`, seen during this review, no run of it seen). Where it already repairs a finding, the finding says so; the code of `GroupManager` and `JoinGroup` is the same in both.

Result: the saved keys, the way back, the alias of a merged herd, the apart rule and the split are right. One fault in play (1), and the tests are not yet proof (2 to 5).

## Findings

1. **MUST FIX (or the lead's word that it may stay): after a restart two full herds that stand near each other become one herd, over the limit, for ever.** `GroupManager.tryMerge` (line 346) and `tryJoin` (329) count `size()`, and after a restart that is only the members that were put back so far. `JoinGroup` has no start wait: it runs in the first brain tick of the first animal that loads, so at the moment when the count is lowest.
   - Failure: herds X and Y, 12 and 12 Gallimimus (limit 12), with members within about 26 blocks of each other. The server restarts and their chunks load over some ticks. The first leader of X finds a member of Y, 4 + 3 is not over 12, the herds merge, the other 17 come back through the alias and `putBack`, which ask no limit. One herd of 24, and X is lost from the save. Each restart can add a further herd. Measured with a limit of 3: before the restart the merge is refused, after it with one animal of each loaded it is done, then 6 members.
   - The same for a newcomer: an animal that the full herd refused gets in after a restart.
   - The task says that the capacity is asked for a newcomer and for a merge, and D1118 says that the limit is the same before and after a restart. The report names this as a "known limit" that the plan allows. The plan allows it for members that come back, not for a merge or a newcomer.
   - `afterTheMaximumWasLowered...` does not see it: there the newcomer looks only after all members are back.
   - Ways out: save the size of the herd as a fourth key and count the larger of the two numbers (a plan change). A wait after the load alone is not enough: the rest of a herd can load minutes later.

2. **MUST FIX: `aHerdHasTheSameLimitAfterARestart` fails in about half of its runs, with right code.** `HerdSaveGameTests` 154 to 157: the partner stands at (4, 8) and the first newcomer at (8, 4), both exactly 4 blocks from the founder at (4, 4). `JoinGroup` sorts by distance only, and SmartBrainLib 2.0.3 collects the animals in a `ReferenceOpenHashSet`, so the order of a tie is chance. When the founder takes the newcomer, the partner joins as the third one and `formHerd` fails with "the 2 animals are not one herd; the herd of the first has 3 members". Measured with the same set and sort: 52 %. The green result in run1 was luck. Still in `run2` (line 160). Fix: put the newcomers farther away, for example at (12, 4) and (12, 8).

3. **MUST FIX: `aMemberThatWasNotLoadedWhenItsHerdMerged...` fails in one of three runs (the known failure). The cause is the test, not the code.** The three weak animals have the same dominance, so the lowest UUID leads, and UUIDs are random. In one of three runs the leader is `weak.getLast()`, the one that the test unloads (line 280). The herd keeps its stored leader until somebody asks `leader()`. In play a follower asks in each tick (`FollowFormation`, `leaderOf`). These animals have no AI, so nobody asks, `JoinGroup` (line 72) sees no leader in either of the other two, and nothing merges: "is in another herd on tick 5", for the first of them at (44, 4). In the run of copy A the same step passed, which fits chance. `run2` asks `leaderOf` in `mergeInto` first: that is the right repair, and it weakens nothing.

4. **MUST FIX: a missing key or stamp stops the whole GameTest server instead of one test.** `helper.assertValueEqual(value, expected, ...)` calls `value.equals`, so a null value is a `NullPointerException`, which the game does not catch. Lines 698 (`assertTailSince`), 786 (`assertIsAndSaves`) and 476. Copy B shows it: the server crashed at line 698 and 7 of the 12 tests gave no result. In the full run one such regression hides the results of all other tests. Repaired in `run2`.

5. **MUST FIX: most tests have not yet shown that they catch their fault.**
   - The tests do not start with `HerdGameTests.removeLeftoverDinosaurs`, as other herd tests do. In copy A a failed test left its animals, and later tests failed at tick 5 in `formHerd` ("the 5 animals are not one herd; the herd of the first has 7", "6", "8 members"), before they reached their subject. `run2` has the call.
   - So copy A proves four tests only: `aMember...` (alias), `afterTheMaximum...`, `anAnimalThatChangesDimension...`, `anAnimalSavedAgain...`. Not shown: 71,999 against 72,000 (`aBandHeld...`), stamps that go (`whenTheHeadLoadsAgain...`), the lost factor (`aHerdHasTheSameLimit...`; its message "nothing to load on tick 6" only follows from a failure in tick 5, finding 2 or a leftover animal).
   - Copy B proves nothing after its crash: `whenOnlyTheTail...`, `whenTheTailHasElected...`, `aMember...` (key not written again) and `theTwoHerds...` did not run. `aBandHeld...` ran there and passed.
   - No copy takes out the hook itself. Add one without `GroupManager.returnToHerd(this)` in `onFirstServerTick`: `aHerdIsTheSameHerd...` must fail.
   - Needed: the good tree and the three copies again, after findings 2 to 4 are repaired.

6. **NOTE: `JoinGroup.start` can merge the stronger herd into the weaker one in the first tick after a restart.** Lines 71 and 72 test "am I the leader" before the loop at 83 to 88 puts the mates back. A mate that comes back there can take the lead, and line 95 still merges with the dominance of the old leader. The herd then keeps the id and the factor of the weaker side. Ask `own.isLeader` again after the loop.

7. **NOTE: a member that is in unloaded land when its herd merges, and does not load again before the server stops, comes back alone.** Its save has the old id, and the alias (`groupById`) ends with the server. It makes a herd of one with the old id and joins again only when it meets the others and there is room. The rule of the plan speaks of "the record of the running server", so this is as written; the first line "a member that was in unloaded land is in its herd again" does not hold for it. For the backlog, beside finding 1.

8. **NOTE: `afterAReloadNoMemberLooksAtAMemberThatCameBack` passes on nothing until Tasks 24 and 25 are in.** The report says so and names the broken copy that must fail. It must be run in the last run. `aMemberThatComesBackAndAPartThatSplitsOffAreNoNewcomers` holds the rule until then.

9. **NOTE: the report has no result of the unit tests** ("Unit tests (plain javac 25): UNIT").

## Saved data: what I checked

- **Old save with none of the keys:** `get` gives empty, `returnToHerd` does nothing, the animal looks for a herd as before. Right.
- **Broken id, factor or stamp:** `NublarSaveContainer.get` gives empty for a value that the codec cannot read. No herd, factor 1, no stamp; no crash. A factor of NaN, below 0 or 0 gives a limit of 1; a huge one gives no limit (measured), and only a save changed by hand has one.
- **Two herds with one id:** not possible in one level: `groupById` is the only way to a herd by its id, a merged id leads to the herd that took it, also over more than one merge. A copied animal with the key joins that herd and splits off after 3 days. In two levels each level has its own record.
- **Member that loads after its herd merged or ended:** in the record: merged herd, key written again. Never loaded since the start: the alias. Herd ended: `dropIds` takes the id and all aliases, and the animal makes its old herd again. Right.
- **Founder's factor:** written beside the id in the one place `put`; first member back gives it; merge keeps that of the taking herd; split takes that of the old herd. Right.
- **Another dimension:** vanilla calls `restoreFrom` (which copies the save) before `removeAfterChangingDimensions`, so the copy has the keys and the override takes them out; the old animal leaves through `onRemoval`. The same for passengers. Death and discard also take the keys out; an unload keeps them.
- **Memory after a level closes:** `BY_LEVEL` is weak, the new map holds herds only, and no herd reaches its level. The step in `LevelWork` is one static method. Nothing stays.
- **A save before the first tick:** no look-up at the save; the key stays. Right.

## Lines of the task that I checked

- One id, `DinoGroup.id()`; code passes the herd. Yes.
- Way back at any distance and over the capacity; only with `canBeGrouped`; after the growth pass. Yes. Capacity for a merge and a newcomer: finding 1.
- Keys change only with the herd; `leave` takes them out. Yes.
- No `onJoin` for a put-back or a split. Yes.
- Apart rule: static initialiser with `LevelWork.everyTick`; every 200 ticks, phased by the id; chain of 32 blocks from middle to middle through `forEachNear`; a part with all stamps stays apart; main body by one part, leader, size, lowest id; stamps; 72,000; new id and the strongest as leader. Each as written. The answer does not depend on the load order.
- `ApartRuleTest`: the ten named tests are there, and by reading each fails with its rule broken. `HerdSaveGameTests`: the twelve are there. No unit test went.
- Cost: one grid search per loaded member per 200 ticks, and one small test per herd and tick. In the report.
- Class Javadoc of `GroupManager` is written again. Lines for Tasks 25 and 27 are in the report.
- Files: `Dinosaur`, `RoundTripCases`, `DinosaurFieldsTest`, `GameTestInit` and `ModGameTestProvider` differ in the frozen tree only as the report gives them to Tasks 25 and 27. `common/src/test/archunit-store/` is unchanged. The new pair is a class of `S` that names `W` (a leaf package): allowed.

# Re-review (frozen tree `t26/run3` against `run1`, changed lines only)

By reading, and with one small Java program against the classes of `t26/outrun3` (`scratchpad/r26/probe3`). The good tree ran meanwhile: `fast/t26c/log1`, all 21 required tests passed. The broken copies `t26run3A` to `C` have no result in here.

**The five MUST FIX:** 2, 3 and 4 are repaired. 1 is repaired for the case that I gave (two full herds, and a refused newcomer), with the fault R1 below. 5 is repaired in the code: each test clears leftovers, and copy C takes out `returnToHerd` in the first tick; the proof is open until the runs of the three copies are read. NOTE 6 (the lead asked again) is repaired too.

## Findings

R1. **MUST FIX: a member that comes back reserves the places of dead members and of a split-off part again.** `HerdReserve.memberIsBack` compares the saved number with the size of now (`missing = savedPlaces - size`), so everybody who left since the restart counts as missing at the next return, and `since` starts again at that time. Measured:
   - 12 saved, 4 back, 2 of them die (size 2, places 10: right). The other 8 come back: size 10, places 12, since = the last return. A newcomer is refused, although two places are free.
   - Herd of 5, the tail of 2 is back alone and splits off, then the head of 3 comes back: head with places 5, tail 2. For a limit of 5 or 6 (Brachiosaurus, Triceratops) the two cannot join again when they meet. The same with one of the head there at the split.
   - It ends 72,000 ticks after the last such return, so it does not last for ever.
   - Repair: keep the highest number that counted so far, and raise the places only by what a member brings above it: `raise = saved - max(highest, size)`. Tried in a scratch copy (`probe3/fixsrc`) together with R2: `HerdReserveTest` and `HerdRosterTest` 21 of 21, and the first case gives places 10 and lets the newcomer in, the third one places 3. The second case with nobody of the head there stays, because the old herd is gone from the record then; it ends after 3 days.
   - Tests that are missing: a member dies, or a part splits off, before the rest is back. `aNewcomerThatAFullHerdRefused...` and `theMembersThatAreNotBackYet...` let the member die only after all are back.

R2. **MUST FIX (one line): a saved time that lies ahead blocks the herd for ever.** `herd_reserved_since` is not checked. With a time after now (a damaged save, or land copied into a world with a lower game time) `now - since` stays below 72,000, and the herd saves the same time again. Measured with the highest long, with 50,000,000 and with the lowest long + 1 (overflow): 11 places still wait after 10,000,000 ticks. Repair: a time below 0 or after now counts as now.

R3. Taken back: the report was older than the tree when I began. The version of 06:17 has the reserve, the five keys, the line `GroupManager.saveHerdSize(this)` for Task 25 and the lines for Task 27.

R4. **NOTE: `saveHerdSize` can write the number of one herd beside the id of another.** An animal whose herd merged while it was unloaded, and that is loaded and saved again before its first tick, has the merged herd in the record and the old id in its save. After a restart it is a herd of one that waits for the merged herd's places, for at most 3 days. Write the number only when the saved id is the id of the herd.

## The four questions

- **A reserve that blocks for ever:** only R2. In all other cases it ends: `since` is saved and goes on over restarts, `endWhenOver` runs at each look, also when no member is loaded, and a number whose time is over counts no more. A member with an old number and no time can start the 3 days again once, at its first return.
- **A wrong number after deaths or leaves:** R1. A member that is in the record and dies or leaves is counted right as long as nobody comes back after it.
- **Two parts with a reserve each:** no. A part that splits off starts with none, and the old herd keeps its own. The old herd counts the part again at the next return: R1.
- **An old save without the keys:** right. No herd key: nothing happens. A herd key with no number: no place waits, as in run1, and the next save writes the number.

Also checked: a merge adds both reserves and the later time counts; `leave` and the copy in another dimension take out all five keys; a client saves nothing; the 20 ticks hold for a join, for both sides of a merge and for the herd of the adult that raised the animal, and `anAnimalSavedAgain...` fails without them; the new tests stand on no equal distance; no test became easier (the longer waits follow from the 20 ticks).
