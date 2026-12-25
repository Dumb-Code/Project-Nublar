# Task 20 report: budgets and rosters

**In game:** a member far from its herd that asks for its way round only now and then still gets it. A herd of Brachiosaurus runs one path search in a tick, whatever the search is for. A `/reload` that changes `group_size_max` counts for the herds that exist, at their next newcomer or merge.

## What changed

- `S/FallbackBudget.java`, written again on `W/SearchAdmission` (Task 14): the fallback gate (2 paths per tick and herd, 60 ticks between two of one member) and the large gate (1 search of any kind per tick), and `public static SearchAdmission[] gatesOf(Dinosaur animal, BlockPos goal)`; its array belongs to the herd, so the caller copies it. No grant is spent at an ask. `tryAcquire` and `mostGrantedInOneTick` are gone. `holdEnded` and `forget` keep their names and callers.
  - Large species: `animal.getType().getWidth() >= 2.0`, the movement box of an adult. Only the Brachiosaurus (2.37); the next one is the Tyrannosaurus (1.56).
  - The goal is a fallback goal when it lies in the same block column as the goal that the follower named, because vanilla moves the goal of a search up or down to the ground.
  - A young up to half grown is no member of the herd, so its searches pass the gate of the level only.
- `S/HerdRoster.java`: an index per member (`indexOf`), `version()`, `noteLoaded(now, roster)`, and the capacity `capacity(asker, roster)`: the `group_size_max` of the asker's species record now, times the Social factor of the founder, which the roster keeps. A fixed number stays fixed.
- `S/GroupManager.java`: one live roster per level in place of a new one at each `leaderOf`; it holds its level weakly. New: `createLive`, `forEachLoaded`, `onJoin(JoinListener)`, `animal(UUID)`. `tryJoin` and `tryMerge` read the capacity of that moment. `bodiesOf` gives `LevelBodies.of(level).partOf(group)` (Task 18).
- `S/JoinGroup.java`: starts a herd with the founder's factor, not with a number.
- `S/ProgressMonitor.java`: a sentence in the Javadoc. No rule changed.
- Tests: `FallbackBudgetTest` (written again), `ProgressMonitorTest` (one new), `HerdRosterTest` (new file, not in the plan's list: indexes, version, live capacity, join events), `G/HerdBudgetGameTests.java` (nine GameTests; `aBrachiosaurusMemberInsideItsSixtyTicksHoldsNoMateBack` came from review 1).

## Decisions

- **One event for a new group.** The plan says one event per join, merge or new group; the older design text (BD-18 part D) has two events for a new group. Built: one event in which both animals are in both lists, because both are new to each other. The listener leaves an animal out against itself. Task 24 must know this.
- **The listener gets** `(GroupManager manager, List<UUID> entrants, List<UUID> residents)`. `manager.animal(id)` gives the loaded animal or null.
- **A herd with no loaded member does not merge**, because nobody of it can ask.
- **The order of the two gates (ruling of the controller after review 1):** the fallback gate first, then the large gate; the plan text has it the other way round. With the large gate first, a member inside its 60 ticks stood in the line of the large gate and held back each mate that asks before it, for up to 50 ticks.
- `GroupManager.create` with a number stays for the unit tests, as the plan says. Play uses `createLive`.
- `GroupManager.capacity` stays the one place of the formula.

## Names for group 4

FOR TASK 19 (DinoGroup.java, Band.java):
1. `DinoGroup.Roster` gets: `default int groupSizeMax(UUID animal) { throw new UnsupportedOperationException("this roster knows no species record"); }` (Javadoc: the `group_size_max` of the species record of a present animal, now; only a herd whose limit follows the record asks it).
2. Constructors: `DinoGroup(int capacity) { this(capacity, 1D); }`, `static DinoGroup ofFounder(double socialFactor) { return new DinoGroup(HerdRoster.LIMIT_OF_RECORD, socialFactor); }`, `private DinoGroup(int fixedCapacity, double socialFactor)` = today's body with `new HerdRoster(fixedCapacity, socialFactor, this::onLeaderChange)`.
3. `int capacity()` goes; in its place `int capacity(UUID asker, Roster roster) { return this.members.capacity(asker, roster); }`.
4. Three calls passed on: `int version()`, `int indexOf(UUID member)` (-1 = no member; 0 to size - 1, an index can change when `version()` does), `void noteLoaded(long now, Roster roster)`. GroupManager calls `noteLoaded` in `leaderOf` and `bodiesOf`, so after either of them `version()` holds the loads and unloads of this tick.
5. ONE `FallbackBudget` per HERD, not per band: `fallbacks()` moves from `Band` to `DinoGroup`. `DinoGroup.remove` still calls `fallbacks().forget(member)`. `FallbackBudget.tryAcquire` is gone: the follower asks through `PathAsk` and names its goal first.
6. Rank, target arc and lane in `Band`: one `Object2IntOpenHashMap<UUID>` of the travel order (default -1) in place of `travelOrder.indexOf` / `contains`.

FOR TASK 18 (HerdMoveControl.java, BodyGuard.java): `@Nullable BlockPos fallbackGoal()` on both (package-private), the goal of the last `fallbackRequested`; and `HerdMoveControl.fallbackRequested(BlockPos)` becomes `public` ("public for GameTests"). `group.fallbacks().holdEnded(id, gameTime)` in `BodyGuard.holdPath` stays. From me for `LevelBodies`: `GroupManager.forEachLoaded(ServerLevel level, BiConsumer<DinoGroup, Dinosaur> visitor)`. I need Task 18's body for `GroupManager.bodiesOf` (or "bodiesOf goes").

FOR TASK 17 (PathSearch.java): `gates(Goal goal)` = `FallbackBudget.gatesOf(dinosaur, place)` (public static, a new array; for a request with ONE place, else none) + the gate of the level at the end. Important: keep the gates of a REFUSED ask in a field and let `leaveLine` withdraw from those, not from the gates of that moment: the move control can have forgotten the fallback goal by then, and the asker would stay 20 ticks in the line of its herd and delay others.

FOR TASK 21 (HerdLeading.gather): `group.indexOf(id)` for the member's index. `GroupManager.leaderOf`, `resolve`, `roster` keep their names.

### Changes to the list above

- TASK 17: a request with SEVERAL places passes the gates of the herd too, else a large animal gets a search that its herd does not count. Give `gatesOf` any one of the places (`goal.places().iterator().next()`).
- TASK 17: `gatesOf` gives an array that belongs to the herd, not a new one. Copy it (`Arrays.copyOf(herd, herd.length + 1)`) and put the gate of the level at the end.
- TASK 17, from review 1: `leaveLine` must run when the walk target of a waiting request goes. Else a given up walk of a Brachiosaurus holds the one place of its herd for 20 ticks. And a replacement of a fallback path younger than 60 ticks is refused until the 60 ticks are over, because its goal is the named one: decide it in `ReplanGameTests`.
- TASK 18: `BodyGuard.onFallbackPath` compares the named goal with `path.getTarget()` exactly. Vanilla moves the goal of a search up or down in its column to the ground (`GroundPathNavigation.findSurfacePosition`), so a named goal one block above the ground is never recognised. Compare x and z only. `FallbackBudget.gatesOf` does the same.

## Unit tests that went

| Old test of `FallbackBudgetTest` | Successor |
| --- | --- |
| `memberThatStoppedAskingDoesNotBlockOthers` | `aMemberThatHasNotAskedForTwentyOneTicksDoesNotBlockOthers` (named in the plan) |

The other five keep their names. New besides the five of the plan: `aForgottenMemberHoldsNoPlaceInALine`, `aLargeMemberInsideItsSixtyTicksHoldsNoMateBack`.
`HerdRosterTest`: 7 new tests.

## Costs

| Cost | 12 | 20 | 50 | 100 | Grows |
| --- | --- | --- | --- | --- | --- |
| `noteLoaded`, look-ups per herd and tick | 12 | 20 | 50 | 100 | linear, one per member; average = worst case |
| `forEachLoaded`, look-ups per level and tick | 12 | 20 | 50 | 100 | linear in all members of the level |
| Rosters made per herd tick | 0 | 0 | 0 | 0 | before: one per `leaderOf` call, so one per follower |
| An ask at the gates of a herd | at most 2 waiting members looked at, and each silent one leaves once | same | same | same | constant |
| Arrays made per ask of a path by the herd's gates | 0 | 0 | 0 | 0 | the herd keeps its three arrays |
| Longest wait of n stuck members, fallback gate | 6 ticks | 10 | 25 | 50 | n / 2 ticks |

No value is a guess: 2 per tick, 60 ticks, 20 ticks and the width of 2 blocks are the plan's.

## GameTest lines (mine; they are in the two lists)

`GameTestInit`:
```java
        // F2.2: the path searches and the capacity of a herd.
        TEST_FUNCTIONS.register("afarmemberwithgapsofuptotwentyticksbetweenasksstillgetsitsfallbackpath",
                () -> HerdBudgetGameTests::aFarMemberWithGapsOfUpToTwentyTicksBetweenAsksStillGetsItsFallbackPath);
        TEST_FUNCTIONS.register("afterareloadthatraisesthemaximumanewcomerjoinsandafteronethatlowersitanewcomerisrefused",
                () -> HerdBudgetGameTests::afterAReloadThatRaisesTheMaximumANewcomerJoinsAndAfterOneThatLowersItANewcomerIsRefused);
        TEST_FUNCTIONS.register("aherdinaforestcountseverysearchandstaysinsideitsbudget",
                () -> HerdBudgetGameTests::aHerdInAForestCountsEverySearchAndStaysInsideItsBudget);
        TEST_FUNCTIONS.register("aleaderafallbackmemberandathirstymemberofagallimimusherdthataskinonetickareallservedandnonelosesitsgoal",
                () -> HerdBudgetGameTests::aLeaderAFallbackMemberAndAThirstyMemberOfAGallimimusHerdThatAskInOneTickAreAllServedAndNoneLosesItsGoal);
        TEST_FUNCTIONS.register("inaherdoffivebrachiosaurusaleaderlegafallbackpathaneedwalkareplacementpathandasecondtrythatareaskedinonetickrunonepertickandeachisserved",
                () -> HerdBudgetGameTests::inAHerdOfFiveBrachiosaurusALeaderLegAFallbackPathANeedWalkAReplacementPathAndASecondTryThatAreAskedInOneTickRunOnePerTickAndEachIsServed);
        TEST_FUNCTIONS.register("abrachiosaurusmemberinsideitssixtyticksholdsnomateback",
                () -> HerdBudgetGameTests::aBrachiosaurusMemberInsideItsSixtyTicksHoldsNoMateBack);
        TEST_FUNCTIONS.register("amemberthatitsherdholdsbacktakesnoplaceofthelevel",
                () -> HerdBudgetGameTests::aMemberThatItsHerdHoldsBackTakesNoPlaceOfTheLevel);
        TEST_FUNCTIONS.register("twoherdsofbrachiosaurusrunonesearcheachinonetick",
                () -> HerdBudgetGameTests::twoHerdsOfBrachiosaurusRunOneSearchEachInOneTick);
        TEST_FUNCTIONS.register("inaherdofbrachiosaurusapendingsecondtryrunsinthenexttickwithnonewfirstsearch",
                () -> HerdBudgetGameTests::inAHerdOfBrachiosaurusAPendingSecondTryRunsInTheNextTickWithNoNewFirstSearch);
```

`ModGameTestProvider`, `TESTS`:
```java
            // The path searches and the capacity of a herd (F2.2), registered by GameTestInit.
            trackTest("afarmemberwithgapsofuptotwentyticksbetweenasksstillgetsitsfallbackpath", 400),
            ownGrowthTest("afterareloadthatraisesthemaximumanewcomerjoinsandafteronethatlowersitanewcomerisrefused", 40),
            new TestEntry("aherdinaforestcountseverysearchandstaysinsideitsbudget", HerdGameTests.FOREST, 40,
                    environment("aherdinaforestcountseverysearchandstaysinsideitsbudget"), true, true),
            ownGrowthTest("aleaderafallbackmemberandathirstymemberofagallimimusherdthataskinonetickareallservedandnonelosesitsgoal", 40),
            trackTest("inaherdoffivebrachiosaurusaleaderlegafallbackpathaneedwalkareplacementpathandasecondtrythatareaskedinonetickrunonepertickandeachisserved", 80),
            ownGrowthTest("abrachiosaurusmemberinsideitssixtyticksholdsnomateback", 120),
            ownGrowthTest("amemberthatitsherdholdsbacktakesnoplaceofthelevel", 40),
            trackTest("twoherdsofbrachiosaurusrunonesearcheachinonetick", 40),
            trackTest("inaherdofbrachiosaurusapendingsecondtryrunsinthenexttickwithnonewfirstsearch", 40),
```

`SERVER_CONFIG_ENVIRONMENTS`:

```
                    Map.entry(environment("afarmemberwithgapsofuptotwentyticksbetweenasksstillgetsitsfallbackpath"),
                            new ServerConfigTestEnvironment(PATH_BUDGET_KEY, "4")),
                    Map.entry(environment("aherdinaforestcountseverysearchandstaysinsideitsbudget"),
                            new ServerConfigTestEnvironment(PATH_BUDGET_KEY, "4")),
                    Map.entry(environment("aleaderafallbackmemberandathirstymemberofagallimimusherdthataskinonetickareallservedandnonelosesitsgoal"),
                            new ServerConfigTestEnvironment(PATH_BUDGET_KEY, "4")),
                    Map.entry(environment("inaherdoffivebrachiosaurusaleaderlegafallbackpathaneedwalkareplacementpathandasecondtrythatareaskedinonetickrunonepertickandeachisserved"),
                            new ServerConfigTestEnvironment(PATH_BUDGET_KEY, "4")),
                    Map.entry(environment("abrachiosaurusmemberinsideitssixtyticksholdsnomateback"),
                            new ServerConfigTestEnvironment(PATH_BUDGET_KEY, "4")),
                    Map.entry(environment("amemberthatitsherdholdsbacktakesnoplaceofthelevel"),
                            new ServerConfigTestEnvironment(PATH_BUDGET_KEY, "4")),
                    Map.entry(environment("twoherdsofbrachiosaurusrunonesearcheachinonetick"),
                            new ServerConfigTestEnvironment(PATH_BUDGET_KEY, "4")),
                    Map.entry(environment("inaherdofbrachiosaurusapendingsecondtryrunsinthenexttickwithnonewfirstsearch"),
                            new ServerConfigTestEnvironment(PATH_BUDGET_KEY, "4")),
```

`SPECIES_RECORD_ENVIRONMENTS`:

```
                    environment("afterareloadthatraisesthemaximumanewcomerjoinsandafteronethatlowersitanewcomerisrefused"),
```

## Runs

- Unit tests (plain javac, private tree): `FallbackBudgetTest`, `ProgressMonitorTest`, `HerdRosterTest`, `GroupManagerTest`, `DinoGroupTest`, `GroupCapacityTest`: 88 of 88 pass.
- GameTests on Fabric (run t20a: the tree of group 3, my files and interim lines of Tasks 17, 18 and 19): 20 of 20 pass, my eight and twelve old herd tests, among them the three of Step 1 (`aslowwaitingleadermovesatitsfloor`, `aslowfolloweronafallbackpathmovesatitsfloor`, `aherdmemberbrachiosaurusgoesupatwoblockbank`).
- Broken tree 1 (no large gate, a place in the line lasts 1 tick, a fixed capacity): exactly the six named tests fail (`twoherds...`: 2 searches in one tick; `inaherdoffive...`: 4 and 2 in place of 1 per tick; `afarmember...`: another member takes its place; `afterareload...`: the raised maximum does not reach the herd; `amemberthatitsherd...`; `...pendingsecondtry...`).
- Broken tree 2 (the large gate for each species, 4 fallback paths per tick): exactly the three named tests fail (`afarmember...`, `aherdinaforest...`, `aleaderafallback...`).
- Wide run (t20b, 102 tests with herd, brachiosaurus, pack or follower in the name, on tree1): 2 required tests fail, and the controller found the cause of both outside this task: `abrachiosauruscalfstopsbesideitsparent` (the first version of Task 16 in the base tree, fixed since) and `thefirstpassofalabhatchlingkeepsitsherd` (old generated data of a test that Task 31 renamed). Two optional tests fail as before (`grazingherdholdshardminimum`, `herdtravelsalongtrail`). No old test asks two paths of one Brachiosaurus herd in one tick.
- Not run by me: NeoForge, and my files together with the real code of Tasks 17, 18, 19 and 21 (the group run does both).

## Review 1

- Finding 1 (order of the gates): fixed as ruled, with a unit test and a GameTest that fail with the old order.
- Finding 2 (package pair `gametest` -> `entity.dinosaur.ai.behavior.action`): `HerdBudgetGameTests` takes the walk behaviour out of the brain list of the animal by its name, as `PathSearchGameTests` does. `ArchitectureTest` passes on my tree, its store unchanged.
- Notes 6 and 7: comment corrected; the arrays are fields of the budget.
- Notes 3 (the line of the level, `SearchAdmission`, Task 14) and 4, 5 (Task 17): not mine; 4 and 5 stand in the names list.
- Round 2 (two failures of the first run of the fix): the new test did not reach the gates, because the library's walk starts only while the memory `PATH` is empty, so the second ask of an animal that still walks never searches. Now the first walk of the stuck member is ended as the brain ends it, each mate asks one walk, and the test counts that each ask of the stuck member came to the gates. The five Brachiosaurus test failed only because a dinosaur of the failed test before it joined its herd; each scene now clears leftovers first.
- Round 3: the rule held (each mate had its path in its own tick), but the test pinned the number of requests of the stuck member. The stuck ladder (Task 16) asks for the same animal from about tick 60 on, because it stands with a walk target; that made 13 refusals, not 5. The test now checks that each ask of its own is refused by a gate in that tick, that each mate is served at once, and that the two paths of the stuck member are exactly 60 ticks apart.
- Last run (t20f, tree4): 10 of 10 pass, my nine among them. The copy with the old gate order (t20m5) fails `aBrachiosaurusMemberInsideItsSixtyTicksHoldsNoMateBack` with "waits for the stuck one".

## The two lists of group 4

Base: the final lists of group 3 (`scratchpad/g3gate`). On top: the lines of Tasks 17 (23), 18 (7), 19 (13), 20 (9) and 21 (36, from its newest lines `scratchpad/t21/lines.md`, which match the data in its tree `t21/w6`; its report in this folder has an older list of 32). Both files lie in `/tmp/claude-0/s/710832795560/scratchpad/t20/lists4/` and in the worktree.

After a change of a report: `python3 /tmp/claude-0/s/710832795560/scratchpad/t20/merge4.py` writes both files in `lists4/` again, `t20/check4.py` checks them; then copy them into the worktree. The older `merge.py` has the old base: do not use it any more.

Checked: 1,680 functions (1,594 before); no name twice; each method that `() -> Class::method` names exists in the tree of its owner; each function has its entry; no key stands in two environments; no entry of group 3 changed; ticks, arena, padding and environment of the 89 new names agree with the data in the owners' trees. Two forms differ: Task 17 wraps its config environments in an `all_of` (same effect), and `agallimimusherdhasthedistancesofitsmovementbox` keeps the clock environment of its old name, where the tree of Task 18 has an empty one.

Names that group 4 takes out on purpose, and no other name of group 3 is lost:

| Gone | Reason |
| --- | --- |
| `stackedmembersseparate` (optional) | `threemembersononeblockseparatewithinonehundredticks` holds its rule and is required (Tasks 18, 19) |
| `herdpassescorridor` | `atwentyanimalherdpassesatwowidecorridorinsinglefileandregroups` holds its rule in a corridor 2 wide (Task 19) |
| `agallimimusherdkeepsitsdistancesofbeforethemovementbox` | new name `agallimimusherdhasthedistancesofitsmovementbox` with the new numbers (Task 18) |

The generated JSON is not made here (`:neoforge:runData`, the controller). The worktree compiles only when `HerdBodyGameTests.java` (Task 18) is in it.

## Changes for the plan (the controller)

- Task 20, "Checked together": the fallback gate comes first, then the large gate (ruled after review 1).
- Task 20, files: `T/.../HerdRosterTest.java` is new. GameTests: one more, `aBrachiosaurusMemberInsideItsSixtyTicksHoldsNoMateBack`.
- Task 24: a new group gives one event in which both animals are in both lists; the listener leaves an animal out against itself.
