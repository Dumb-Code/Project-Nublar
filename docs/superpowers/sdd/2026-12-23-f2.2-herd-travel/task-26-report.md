# Task 26 report: the saved herd, and a part that stays apart becomes its own herd

STATUS: done, reviewed twice, waiting for the commit of group 4. It compiles on the worktree of 06:35 (`scratchpad/t26/run6`); unit tests green; game runs: see "Runs". `DinoGroup`, `HerdRoster`, `GroupManager`, `JoinGroup` go into the worktree after that commit, on the controller's word. `scratchpad/t26/port.sh <name>` makes the newest worktree with Task 26 in `scratchpad/t26/<name>`; `scratchpad/t26/into.sh <tree>` puts only the files of this task into a tree (all or nothing).

**In game:** a herd is the same herd after a restart: same members, same leader, same limit, and a full herd stays closed for newcomers while its members still load. A member that was in unloaded land is in its herd again when it loads, also when its herd merged meanwhile. A band that lost its herd for 3 Minecraft days is a herd of its own with its own leader, and joins again when the two meet.

## What changed

- New `S/ApartRule.java` (pure): the parts of the loaded members (a chain of gaps of at most 32 blocks, through `LevelBodies.forEachNear`), the main body, and a verdict of three lists: whose stamps go, who gets a stamp, which parts are herds of their own.
- New `S/HerdReserve.java` (pure, not in the plan; ruling of the controller after review 1): the places that wait for members which have not come back since a restart.
- `S/GroupManager.java`: the five saved keys; `saveHerdSize`, `returnToHerd`, `forgetSavedHerd`, `dropRecord` (public), `putBack`, `splitOff`; the map `groupById`; the look at each herd every 200 ticks, phased by its id, from `LevelWork.everyTick`. `put` is the one way into a herd and writes the keys. `leave` takes the five keys out. The class Javadoc is written again.
- `S/HerdRoster.java`: holds the id; `id()`, `fixedCapacity()`, `socialFactor()`, `noteNewLead()`.
- `S/DinoGroup.java`: the lines below.
- `S/JoinGroup.java`: the start of the behaviour puts a loaded animal with no herd in the record back into its saved herd first. Without it an animal with no herd that ticks first after a restart starts a NEW herd with a member that has not ticked, and overwrites its saved id. (`canBeGrouped` was package-private already.) A herd that was made again less than 20 ticks ago neither joins nor is joined. After the put-back the behaviour asks again whether its animal still leads.
- Tests: `ApartRuleTest` (new, the ten of the plan), `HerdReserveTest` (new, eleven), `HerdRosterTest` (seven new, one constructor call changed), `G/HerdSaveGameTests.java` (the twelve of the plan and three more: `twoFullHerdsBesideEachOtherStayTwoAfterARestart`, `aNewcomerThatAFullHerdRefusedIsRefusedAfterARestartToo`, `anAnimalWhoseSavedHerdCannotBeReadHasNoHerdAndJoinsOne`). No unit test went.

## Difference from the plan: the members that are not back yet count

The plan has two saved keys and D1118 a third one. There are two more: `herd_size` (the places that the herd had taken at the save) and `herd_reserved_since` (only while places wait).

- **Reason:** after a restart a herd knows only the members that have loaded. Two full herds beside each other merged at once, because 4 + 3 is not over 12, and the others came back over the limit: one herd of 24. A newcomer that the full herd had refused got in. So the limit was not the same after a restart (review 1, finding 1).
- **Rule (the controller):** a herd that is made again from a saved id reserves the highest number that a returning member brings; each one that comes back takes a place, and its number counts only above the highest one so far, so a member that died or split off since is not reserved again; a newcomer and a merge count the reserved places as taken. What is left after 72,000 ticks is free. An old save with no number reserves nothing.
- **`herd_reserved_since` is mine:** 72,000 ticks are one hour of play. With no saved time each shorter session would begin the 3 days again, and a place of a dead member would never be free. A number whose time is over reserves nothing. A time below 0 or after now (a damaged save) counts as now.
- **20 ticks:** a herd that is made again joins nobody and takes in nobody for its first 20 ticks, so two herds are compared by their real leaders.
- `herd_size` is written at the save, for an animal in the record whose saved id is the id of its herd; the other keys only when the herd changes, as the plan says.

## Decisions to know

- **The id of a herd that merged leads to the herd that took it, while the server runs.** The plan's record knows only members that were loaded once since the start. A member that was never loaded since then would else make its old herd again, alone. One map entry per merge, gone with the herd.
- **A put-back into a herd that has no member yet makes the herd again** with the saved id and factor; so for some ticks after a restart a herd can have one member.
- **The new leader of a part that split off drops its walk** (`DinoGroup.leaderChanged`): it was a follower, and its old fallback walk would start an urgent trip back.
- **A stamp stays through a merge**: the tail of a herd that merged is still apart. The next look takes it off when the tail stands with the main body.
- **Known limit (note 7 of the review):** a member that is in unloaded land when its herd merges, and does not load again before the server stops, saves the old id. After the restart it is a herd of one with the old id and joins the others when it meets them and there is room.
- A member that joins between the snapshot and the look of the same tick is not counted in that look; the next one, 200 ticks later, sees it.

## For DinoGroup (go in with HerdRoster after the commit of group 4)

The first block is approved; the second one came with the reserve.

```java
    DinoGroup(int capacity) { this(UUID.randomUUID(), capacity, 1D); }
    private DinoGroup(UUID id, int fixedCapacity, double socialFactor) {
        this.members = new HerdRoster(id, fixedCapacity, socialFactor, this::onLeaderChange);
        this.order = new TravelOrder(this.members, this.trail);
    }
    static DinoGroup ofFounder(double socialFactor) { return ofSaved(UUID.randomUUID(), socialFactor); }
    /** Makes the herd of a saved id again, with no member and with the founder's factor that was saved with it. */
    static DinoGroup ofSaved(UUID id, double socialFactor) { return new DinoGroup(id, HerdRoster.LIMIT_OF_RECORD, socialFactor); }
    /** Makes an empty herd for a part that leaves this one: a new id, the limit of this herd, and a leader that drops the walk of its time as a follower ({@link #leaderChanged}). */
    DinoGroup emptyPart() {
        DinoGroup part = new DinoGroup(UUID.randomUUID(), this.members.fixedCapacity(), this.members.socialFactor());
        part.members.noteNewLead();
        return part;
    }
    /** Returns the one id of this herd, which each member saves. Code at run time passes the herd itself. */
    public UUID id() { return this.members.id(); }
    /** Returns the factor of the Social gene of the animal that started the herd. */
    double socialFactor() { return this.members.socialFactor(); }
```
```java
    private final HerdReserve reserve = new HerdReserve();   // after the field members
    /** Returns the places that are taken: the members, and those that have not come back since a restart. */
    int places() { return this.members.size() + this.reserve.places(); }
    /** The places that wait for members which have not come back since a restart. */
    HerdReserve reserve() { return this.reserve; }
```

## For Task 25: `Dinosaur.java`

1. `onFirstServerTick()`, last line, after `this.restoreTiredFlag();`:
```java
        // After the growth pass, because a young is no member of a herd.
        GroupManager.returnToHerd(this);
```
   and at the end of its Javadoc: `An animal that was in a herd is back in it ({@link GroupManager#returnToHerd}).`
2. A new override before `onRemoval`:
```java
    /** Vanilla makes the copy that arrives in another dimension with this. The herd stays behind. */
    @Override
    public void restoreFrom(Entity oldEntity) {
        super.restoreFrom(oldEntity);
        GroupManager.forgetSavedHerd(this);
    }
```
3. `onRemoval`: no change. The line of Task 31 calls `GroupManager.leave`, which takes the keys out now.
4. `saveOwnData`, right before `this.saveContainer.write(output);`: `GroupManager.saveHerdSize(this);`
5. No field: the keys lie in the `NublarSaveContainer`.

`RoundTripCases.bodyAndGrowth()`, after `raisedBy()`:
```java
                note("herd", UUIDUtil.CODEC, List.of(SOME_ID)),
                note("herd_social_factor", Codec.DOUBLE, List.of(1.25)),
                note("herd_apart_since", Codec.LONG, List.of(5000L)),
                note("herd_size", Codec.INT, List.of(12)),
                note("herd_reserved_since", Codec.LONG, List.of(5000L)));
```
`DinosaurFieldsTest`, the row `NublarSaveContainer.data` (its comment says "three keys", now eight): add `"projectnublar.herd"`, `"projectnublar.herd_apart_since"`, `"projectnublar.herd_reserved_since"`, `"projectnublar.herd_size"`, `"projectnublar.herd_social_factor"`.

The five keys: `herd` (UUID as an int array), `herd_social_factor` (double), `herd_apart_since` (long, game time; no key while the animal is with the main body; F4.5 reads it), `herd_size` (int), `herd_reserved_since` (long, game time; no key while no place waits).

## For Task 24 and the last run

`afterAReloadNoMemberLooksAtAMemberThatCameBack` reads the look control of living animals. Until `NewcomerLook` and its hooks are in, nothing makes a member look at a newcomer, so the GameTest PROVES NOTHING yet; the unit test `aMemberThatComesBackAndAPartThatSplitsOffAreNoNewcomers` holds the rule until then. When Tasks 24 and 25 are in, run it once with a broken tree in which `GroupManager.putBack` ends with `tellJoined(List.of(member), List.copyOf(groupOf(member).memberIds()))`: it must fail.

## GameTest lines for Task 27

`GameTestInit`:
```java
        // F2.2: the saved herd, and a part that stays apart.
        TEST_FUNCTIONS.register("aherdisthesameherdaftersaveandloadwithmembersfortyblocksapart",
                () -> HerdSaveGameTests::aHerdIsTheSameHerdAfterSaveAndLoadWithMembersFortyBlocksApart);
        TEST_FUNCTIONS.register("afterthemaximumwasloweredeveryoldmemberisstillinitsherdafterarestart",
                () -> HerdSaveGameTests::afterTheMaximumWasLoweredEveryOldMemberIsStillInItsHerdAfterARestart);
        TEST_FUNCTIONS.register("aherdhasthesamelimitafterarestart",
                () -> HerdSaveGameTests::aHerdHasTheSameLimitAfterARestart);
        TEST_FUNCTIONS.register("twofullherdsbesideeachotherstaytwoafterarestart",
                () -> HerdSaveGameTests::twoFullHerdsBesideEachOtherStayTwoAfterARestart);
        TEST_FUNCTIONS.register("anewcomerthatafullherdrefusedisrefusedafterarestarttoo",
                () -> HerdSaveGameTests::aNewcomerThatAFullHerdRefusedIsRefusedAfterARestartToo);
        TEST_FUNCTIONS.register("ananimalsavedagainbeforeitsfirsttickkeepsitsherd",
                () -> HerdSaveGameTests::anAnimalSavedAgainBeforeItsFirstTickKeepsItsHerd);
        TEST_FUNCTIONS.register("ananimalwhosesavedherdcannotbereadhasnoherdandjoinsone",
                () -> HerdSaveGameTests::anAnimalWhoseSavedHerdCannotBeReadHasNoHerdAndJoinsOne);
        TEST_FUNCTIONS.register("afterareloadnomemberlooksatamemberthatcameback",
                () -> HerdSaveGameTests::afterAReloadNoMemberLooksAtAMemberThatCameBack);
        TEST_FUNCTIONS.register("amemberthatwasnotloadedwhenitsherdmergedisinthemergedherdwhenitloads",
                () -> HerdSaveGameTests::aMemberThatWasNotLoadedWhenItsHerdMergedIsInTheMergedHerdWhenItLoads);
        TEST_FUNCTIONS.register("ananimalthatchangesdimensionhasleftitsherdanditsplaceisfree",
                () -> HerdSaveGameTests::anAnimalThatChangesDimensionHasLeftItsHerdAndItsPlaceIsFree);
        TEST_FUNCTIONS.register("whenonlythetailofaherdisloadeditsstampsstayanditsplitsafterthreedays",
                () -> HerdSaveGameTests::whenOnlyTheTailOfAHerdIsLoadedItsStampsStayAndItSplitsAfterThreeDays);
        TEST_FUNCTIONS.register("whentheheadloadsagainbesidethetailbeforethatthestampsgo",
                () -> HerdSaveGameTests::whenTheHeadLoadsAgainBesideTheTailBeforeThatTheStampsGo);
        TEST_FUNCTIONS.register("whenthetailhaselectedaleaderandtwootherpartsloadineitherorderthesamepartisthemainbodyandthetailkeepsitsstamps",
                () -> HerdSaveGameTests::whenTheTailHasElectedALeaderAndTwoOtherPartsLoadInEitherOrderTheSamePartIsTheMainBodyAndTheTailKeepsItsStamps);
        TEST_FUNCTIONS.register("abandheldfortyblocksawayisinitsherdafter71999ticksanditsownherdafter72000withasaveandloadbetween",
                () -> HerdSaveGameTests::aBandHeldFortyBlocksAwayIsInItsHerdAfter71999TicksAndItsOwnHerdAfter72000WithASaveAndLoadBetween);
        TEST_FUNCTIONS.register("thetwoherdsareoneagainwhentheymeet",
                () -> HerdSaveGameTests::theTwoHerdsAreOneAgainWhenTheyMeet);
```
`ModGameTestProvider`, `TESTS`:
```java
            // The saved herd, and a part that stays apart (F2.2), registered by GameTestInit.
            trackTest("aherdisthesameherdaftersaveandloadwithmembersfortyblocksapart", 40),
            ownGrowthTest("afterthemaximumwasloweredeveryoldmemberisstillinitsherdafterarestart", 80),
            ownGrowthTest("aherdhasthesamelimitafterarestart", 80),
            trackTest("twofullherdsbesideeachotherstaytwoafterarestart", 100),
            ownGrowthTest("anewcomerthatafullherdrefusedisrefusedafterarestarttoo", 80),
            ownGrowthTest("ananimalsavedagainbeforeitsfirsttickkeepsitsherd", 80),
            ownGrowthTest("ananimalwhosesavedherdcannotbereadhasnoherdandjoinsone", 260),
            ownGrowthTest("afterareloadnomemberlooksatamemberthatcameback", 400),
            trackTest("amemberthatwasnotloadedwhenitsherdmergedisinthemergedherdwhenitloads", 120),
            ownGrowthTest("ananimalthatchangesdimensionhasleftitsherdanditsplaceisfree", 40),
            trackTest("whenonlythetailofaherdisloadeditsstampsstayanditsplitsafterthreedays", 800),
            trackTest("whentheheadloadsagainbesidethetailbeforethatthestampsgo", 1000),
            new TestEntry("whenthetailhaselectedaleaderandtwootherpartsloadineitherorderthesamepartisthemainbodyandthetailkeepsitsstamps", HerdScenes.FIELD, 1400,
                    environment("whenthetailhaselectedaleaderandtwootherpartsloadineitherorderthesamepartisthemainbodyandthetailkeepsitsstamps"), true, true),
            trackTest("abandheldfortyblocksawayisinitsherdafter71999ticksanditsownherdafter72000withasaveandloadbetween", 800),
            trackTest("thetwoherdsareoneagainwhentheymeet", 600),
```
`SPECIES_RECORD_ENVIRONMENTS`:
```java
                    environment("afterthemaximumwasloweredeveryoldmemberisstillinitsherdafterarestart"),
                    environment("aherdhasthesamelimitafterarestart"),
                    environment("twofullherdsbesideeachotherstaytwoafterarestart"),
                    environment("anewcomerthatafullherdrefusedisrefusedafterarestarttoo"),
                    environment("ananimalthatchangesdimensionhasleftitsherdanditsplaceisfree"),
```

## Costs

| Cost | 12 | 20 | 50 | 100 | Grows |
| --- | --- | --- | --- | --- | --- |
| Look of the apart rule, grid searches per herd in 200 ticks | 12 | 20 | 50 | 100 | linear, one per loaded member; all in one tick, the herds spread by their ids (average n / 200 per tick, worst case n in one tick) |
| Bodies that these searches give when the whole herd stands within 32 blocks | 144 | 400 | 2,500 | 10,000 | n x n, once in 200 ticks: a cheap set look-up each (not measured) |
| Test whose turn it is, per level tick | one per herd | | | | linear in herds |
| Writing the keys | id and factor: 2 per member at a join, merge, split or load; size: 1 per member at each save | | | | none per tick |
| Reserve | one compare per herd in 200 ticks | | | | linear in herds |

Start values of the plan: 32 blocks, 72,000 ticks, 200 ticks. From the controller: 20 ticks to gather, the reserve ends after the same 72,000 ticks. Mine: a saved size above 10,000 counts as 10,000 (a damaged save).

## Plan and backlog changes

- The texts that name two saved keys of the herd (point 1 of the herd model, "Saved keys", Tasks 25 and 26) name five: `herd`, `herd_social_factor`, `herd_apart_since`, `herd_size`, `herd_reserved_since`. The rule of the reserved places joins point 1.
- Backlog, small: a `herd_apart_since` after now (a damaged save) keeps a part from its own herd until the game time gets there; it goes when the part meets its herd.
- Backlog, if the lead wants it: the known limit above (a member that sleeps through a merge and a restart).

## Runs

- Unit tests (plain javac 25): `ApartRuleTest`, `HerdReserveTest`, `HerdRosterTest`, `GroupManagerTest`, `DinoGroupTest`, `LevelBodiesTest`, `HerdYoungTest`, `FallbackBudgetTest`, `GroupCapacityTest`: 136 of 136. `RoundTripCasesTest` and `DinosaurFieldsTest` with the rows above: 10 of 10. `ArchitectureTest`: 3 of 3 on a copy of the store, which did not change.
- GameTests on Fabric, first run (run1): 19 of 20. The red one was a fault of the test: the leader of the herd was the animal that had unloaded, and animals with no AI elect no new one.
- First broken trees (run1A, run1B): no use as proof. Scenes met the animals of failed scenes, and a null in a check of the test ended the test server. The tests now clear leftovers first and check for null. `aHerdHasTheSameLimitAfterARestart` was a matter of chance in half of its runs (two animals at the same distance from the founder); the newcomers stand farther away now.
- Good trees on Fabric: run3 21 of 21, run4 (with the repairs R1, R2, R4 of the re-review) 21 of 21, run6 (the worktree of 06:35 with group 4, and one test made stronger) 21 of 21.
- Broken copies. A: 71,999 for 72,000; stamps of the main body stay; no way from the id of a merged herd; the saved factor is not read; the capacity is asked at a put-back; `JoinGroup` puts nobody back; the copy in another dimension keeps the keys. B: a part with stamps can be the main body; a merge does not write the new id; the places that wait do not count. C: no `returnToHerd` in the first tick. X: a part that splits off keeps the old id; the number of the merged herd is saved beside the old id; a herd id that cannot be read makes a herd.

| GameTest | Red in | By the fault |
| --- | --- | --- |
| `aHerdIsTheSameHerdAfterSaveAndLoad...` | C | no way back in the first tick |
| `afterTheMaximumWasLowered...` | A | the capacity at a put-back. Green in C: the look of the newcomer brought the members back. The test now checks the herd before anybody looks |
| `aHerdHasTheSameLimitAfterARestart` | A, C | the lost factor |
| `anAnimalSavedAgainBeforeItsFirstTick...` | A | an animal with no herd starts a new one with it |
| `anAnimalWhoseSavedHerdCannotBeRead...` | X | a herd made from a value that is no id |
| `twoFullHerdsBesideEachOther...` | B, C | the places that wait |
| `aNewcomerThatAFullHerdRefused...` | B, C | the places that wait |
| `aMemberThatWasNotLoadedWhenItsHerdMerged...` | A, B, C, X | the id of the merged herd; the key not written |
| `anAnimalThatChangesDimension...` | A | the copy keeps the keys |
| `whenOnlyTheTailOfAHerdIsLoaded...` | B, X | a part with stamps as the main body; the part keeps the old id |
| `whenTheHeadLoadsAgainBesideTheTail...` | A, B | stamps that stay |
| `whenTheTailHasElectedALeader...` | B | the part with the leader as the main body |
| `aBandHeldFortyBlocksAway...` | A, C | 71,999 for 72,000 |
| `theTwoHerdsAreOneAgain...` | C | no way back. Green in B: there the split part had kept the old id too |
| `afterAReloadNoMemberLooks...` | C, only its check of the herd | the look itself: nothing until Tasks 24 and 25 are in |

Copy X ran with four of the tests: the three of the table red, `theTwoHerds...` green. NeoForge has not run: that comes with the group.
