# Task 24 report: newcomer look

**In game:** when an animal joins a herd, each member within 16 blocks that is awake and sees it looks at it once, for 2 seconds, one member after another. A member that stands in open ground turns its body to it with stepping legs. A lying one keeps still. The head turn itself is not drawn before F2.11.

**State:** built and tested in my own tree, `scratchpad/t24/tree6`. It stands in the joint tree of group 5 (`scratchpad/g5`) with the hooks; there it needs one more patch, `scratchpad/t24/g5-newcomer.patch`. I put nothing into the worktree.

**Checked (the controller's runs on Fabric; NeoForge has not run):**

| Tree | Result |
| --- | --- |
| `tree4` (`tree5` is the same less one log line of a test) | all 9 GameTests pass |
| `treeM4`: no room test beside a mate, the body is freed with the look, the look target is cleared, a lying animal looks at its old target | the 4 tests for that fail |
| `treeM1`, `treeM2` (made from the first version): no radius, no sight test, sleepers look, bodies turn in lanes, only the 8 nearest mates are scanned; members walk to the newcomer, a lying body turns | each of the 6 first tests fails in one of them |

- `noMemberWalksForIt` got a new scene later, see "The red test in the joint tree of group 5".
- 42 unit tests pass, `ArchitectureTest` among them, and its store is unchanged. They ran on `tree5` before I took out that log line; after it I only compiled. The three new files are clean under the formatter.
- In the first version two GameTests failed. One was a fault: the body turned 1.33 degrees at the end of a look in a lane (fixed). The other was the crowded test scene, see "Changed test scene".

**`tree6` (final):** `tree5` with the two notes of the re-review (the margin of 0.15 blocks, the search radius from the reach of the bodies), on `t19/treeHd`, with the hooks and the lists of GameTests. It compiles; 70 unit tests pass, `ArchitectureTest` among them, with an unchanged store. **No GameTest has run on it yet.** `ModGameTestProvider` is not changed in it: its lines are below, the JSON is written.

## What the lead must know

1. **In normal play the look will be rare** (found by the reviewer, checked in the code). `JoinGroup` lets an animal join from about 25 blocks, and the match runs only at the join, with 16 blocks. So an animal that walks up to a herd joins while nobody is near enough. It works for an animal that is hatched, let go or grown up near the herd. Two ways out: `attention.newcomer_radius` about 28 (the key goes to 48), or the look waits until the newcomer comes near. The controller asks the lead.
2. **After a merge a member looks at one newcomer, not at each.** It is the nearest one that it sees. That is how BD-18 part D has it ("a merge costs one look per resident"); the task text can also be read as a look at each. In a new herd of two both look at each other.

## What changed

| File | Change |
| --- | --- |
| `S/NewcomerLook.java` (new) | The match at each join, merge or new herd; the queue of looks; who turns its body (`turnTo`) |
| `E/ai/behavior/action/DinosaurLookAtTarget.java` | A newcomer goes before the look target. It also starts with no look target. An animal that is down ignores its old look target |
| `E/DinoBodyRotationControl.java` | The turn to the newcomer; the body of an animal that sits, lies or gets up does not turn (both sides); a held body stays for one tick after the look, because vanilla's look control goes on for one tick |
| `T/.../NewcomerLookTest.java` (new) | 10 unit tests, the 4 named ones among them |
| `G/NewcomerLookGameTests.java` (new) | 9 GameTests: the 5 named ones and 4 more |

No unit test was removed. New class for `required-tests.txt`: `NewcomerLookTest`.

## Where I went beyond the words, or read them my way

- **No turn into a mate.** The turn stops before it brings the trunk under the least gap to another animal and 0.15 blocks more. Without this the member (or its mate) steps aside after 10 ticks, and the task says that no member walks.
- **At most 8 entrants per resident:** I count only those inside the radius, the nearest first. So eight far ones do not hide a near one, and the number limits the sight tests, which are the real cost.
- **An animal that eats, attacks, roars, walks or swims** looks with its head point only; its body stays with what it does. The task names only sleeping, drinking and dead as no look at all. BD-18 lets a fighting or hunting animal wait with its look; the task does not, so it looks. Before F2.11 nobody can see that. **For F2.11: decide it then.**
- **Sight only over loaded land** (`hasChunksAt` first). A member at the edge of the loaded land would else load a chunk.
- A newcomer that dies or is gone ends the look.

## Hooks for Task 25

`Dinosaur.java`, import:
```java
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.NewcomerLook;
```
The field (I put it after `youngGuard`) and its two methods:
```java
    /** Server: the newcomers of its herd at which this animal still has to look (D732). It is not saved. */
    private final NewcomerLook newcomerLook = new NewcomerLook();

    /** Returns the looks that this animal still has to give to the newcomers of its herd. The server's only. */
    public NewcomerLook newcomerLook() {
        return this.newcomerLook;
    }

    /** Returns the newcomer of its herd at which this animal looks in this tick, or null for none. The server's only. */
    public @Nullable Dinosaur newcomerToLookAt() {
        return this.newcomerLook.current(this, this.level().getGameTime());
    }
```
The stop rule, in `getAlwaysRunningBehaviours`, in place of the line `new DinosaurLookAtTarget<>().stopIf(...)`:
```java
                // Also while the animal lies awake: a newcomer of the herd gets a look (D732).
                new DinosaurLookAtTarget<>().stopIf(dinosaur -> !NewcomerLook.mayLook(dinosaur)),
```
The Javadoc of `turnFromBody` says "Only the turn gate of the move control calls it." Make it: "Only the turn gate of the move control and the look at a newcomer ({@link NewcomerLook#turnTo}) call it."

`DinosaurFieldsTest`, after the row `Dinosaur.youngGuard`:
```java
                    notSaved(
                            "Dinosaur.newcomerLook",
                            "looks at the newcomers of its herd that wait 10 seconds at most"),
```
`GroupManager.java` (Task 26): **no line needed.** `onJoin` and `animal(UUID)` are enough. If Task 26 puts an animal back into its saved herd by a path that calls `tellJoined`, each loaded member would look at it after a server start. It should not tell the listeners.

## GameTest lines for Task 27

`GameTestInit`:
```java
        TEST_FUNCTIONS.register("agrouplessgallimimusjoinsaherdofeightandeachawakememberwithinsixteenblocksthatseesitturnstoitonce",
                () -> NewcomerLookGameTests::aGrouplessGallimimusJoinsAHerdOfEightAndEachAwakeMemberWithinSixteenBlocksThatSeesItTurnsToItOnce);
        TEST_FUNCTIONS.register("amemberwitheightnearermatesbetweenstilllooksatthenewcomer",
                () -> NewcomerLookGameTests::aMemberWithEightNearerMatesBetweenStillLooksAtTheNewcomer);
        TEST_FUNCTIONS.register("amemberthatliesawakelooksandonethatsleepsdoesnot",
                () -> NewcomerLookGameTests::aMemberThatLiesAwakeLooksAndOneThatSleepsDoesNot);
        TEST_FUNCTIONS.register("alookatanewcomercomesbeforethelooktargetandleavesit",
                () -> NewcomerLookGameTests::aLookAtANewcomerComesBeforeTheLookTargetAndLeavesIt);
        TEST_FUNCTIONS.register("amemberthatlieslooksatanewcomerandnotatitsoldlooktarget",
                () -> NewcomerLookGameTests::aMemberThatLiesLooksAtANewcomerAndNotAtItsOldLookTarget);
        TEST_FUNCTIONS.register("amemberbehindawalldoesnot",
                () -> NewcomerLookGameTests::aMemberBehindAWallDoesNot);
        TEST_FUNCTIONS.register("amemberinalanelooksandkeepsitsbody",
                () -> NewcomerLookGameTests::aMemberInALaneLooksAndKeepsItsBody);
        TEST_FUNCTIONS.register("amemberwithamaterightbehinditturnsonlyasfarasthereisroom",
                () -> NewcomerLookGameTests::aMemberWithAMateRightBehindItTurnsOnlyAsFarAsThereIsRoom);
        TEST_FUNCTIONS.register("nomemberwalksforit",
                () -> NewcomerLookGameTests::noMemberWalksForIt);
```
`ModGameTestProvider`, the entries:
```java
            ownGrowthTest("agrouplessgallimimusjoinsaherdofeightandeachawakememberwithinsixteenblocksthatseesitturnstoitonce", 400),
            ownGrowthTest("amemberwitheightnearermatesbetweenstilllooksatthenewcomer", 400),
            ownGrowthTest("amemberthatliesawakelooksandonethatsleepsdoesnot", 700),
            ownGrowthTest("alookatanewcomercomesbeforethelooktargetandleavesit", 400),
            ownGrowthTest("amemberthatlieslooksatanewcomerandnotatitsoldlooktarget", 600),
            ownGrowthTest("amemberbehindawalldoesnot", 400),
            ownGrowthTest("amemberinalanelooksandkeepsitsbody", 400),
            ownGrowthTest("amemberwithamaterightbehinditturnsonlyasfarasthereisroom", 400),
            ownGrowthTest("nomemberwalksforit", 1000),
```
`ModGameTestProvider`, in `CLOCK_ENVIRONMENTS` (the tests set the day time, one of them the night):
```java
                    environment("agrouplessgallimimusjoinsaherdofeightandeachawakememberwithinsixteenblocksthatseesitturnstoitonce"),
                    environment("amemberwitheightnearermatesbetweenstilllooksatthenewcomer"),
                    environment("amemberthatliesawakelooksandonethatsleepsdoesnot"),
                    environment("alookatanewcomercomesbeforethelooktargetandleavesit"),
                    environment("amemberthatlieslooksatanewcomerandnotatitsoldlooktarget"),
                    environment("amemberbehindawalldoesnot"),
                    environment("amemberinalanelooksandkeepsitsbody"),
                    environment("amemberwithamaterightbehinditturnsonlyasfarasthereisroom"),
                    environment("nomemberwalksforit"),
```

## Costs

Nothing here grows with the herd in a normal tick.

| Cost | 12 | 20 | 50 | 100 | Grows |
| --- | --- | --- | --- | --- | --- |
| Each tick, no newcomer waits: tests of an empty queue | 24 | 40 | 100 | 200 | 2 per animal (3 while it has a look target) |
| One animal joins: sight lines in that tick, at worst (all members within 16 blocks and awake) | 12 | 20 | 50 | 100 | 1 per member; a herd of 100 does not fit into 16 blocks, so fewer |
| The same event: one more sight line per look, over 20 ticks, average per tick | 0.6 | 1 | 2.5 | 5 | linear |
| Two equal halves merge: distance tests in that tick | 36 | 100 | 625 | 2,500 | residents x entrants, once |
| The same: sight lines at worst (each resident sees none of its 8 nearest) | 36 | 80 | 200 | 400 | at most 8 per resident; average about 1 |
| While a member turns, 40 ticks at most: one question to the grid of bodies per tick | 12 | 20 | 50 | 100 | linear; each compares about 12 bodies |

The looks start by entity id, so they are spread only on average. Counted from the loops, not measured.

## Values

From the plan: 16 blocks, 8, 40, 20, 5 and 200 ticks. Mine: 0.15 blocks more than the least gap in a turn, because a mate can turn toward the animal in the same tick; 4 blocks as the longest trunk of another animal in the search for bodies beside a turn (an adult Brachiosaurus at 1.3 times its size; a larger animal that turns counts its own reach twice).

## Changed test scene

`aMemberWithEightNearerMates...`: the mates stood 2.5 blocks from the member in the first version. There the leader's trunk was under the hard minimum from the first tick, so the member stepped aside and did not end its turn. They stand 4 blocks away now, 8 of them still nearer than the newcomer (15 blocks). No check is weaker. `aMemberWithAMateRightBehindItTurnsOnlyAsFarAsThereIsRoom` holds the crowded case.

## The red test in the joint tree of group 5

`noMemberWalksForIt` was red in the joint tree ("went 0.1756 blocks in its look"). **The fault was in the start of the test. The look moves nobody, and no code of the task changed.** The patch is `scratchpad/t24/g5-newcomer.patch`, on top of `scratchpad/g5`.

- **Cause, from a trace of 12 copies.** Three copies had a member that stood only because a mate held it on the way to its graze spot. The test took 20 ticks with no move for "settled" and let the newcomer join. A held animal asks its mate to make way after the same 20 ticks. So the mate stepped aside 1 or 2 ticks after the join, and the held one walked on. In the nine other copies nobody moved in the 90 ticks.
- **Not traced:** the first red run itself. The animal was most likely the leader. In the traced copies a leader moved only by the push of a mate that passed it.
- "39 ticks in place of 40" in one copy came from my trace line, which began that look one tick early.
- **Neither ends the other.** A member that is on its way when a newcomer joins walks on and looks; it does not walk for the newcomer.
- **Why the herd did not settle in time.** Of 48 followers 7 found no graze spot at the first try, two of them only after 540 ticks. Two stood 160 ticks for a mate.
- **The area of the test against play.** `HerdGameTests.herdOf` sets the herd area to scale 1: 5 blocks round the leader for five animals, 12 in play. There was no room for all spots. So these refused spots say nothing about play.

**The new scene:** the leader and one follower, with the herd area of play. The follower gets its spot at the first try (a miss has a chance of 4 in a million, calculated), the test puts it there, and it keeps the spot for 600 ticks. The looks are over by tick 400. So only the newcomer can make one of the two walk.

**What the scene lost, and where it is now:** it had eight grazing animals and has two. `aGroupless...TurnsToItOnce` now also asks that its six members stay in their places; they have no herd area, so nothing else can move them. The bound stays 0.1 blocks. A grazing herd of more than two is not tested for this any more.

**Runs on Fabric** (12 copies each of `noMemberWalksForIt` and `aGroupless...`, on the joint tree): `g5pair12` 24 of 24 pass; `g5pairfault12`, in which the look also sends the animal to the newcomer, 24 of 24 fail with "went 2.3 to 4.4 blocks in its look". Its last test ended at tick 377, so the follower found its spot at the first try in each copy.


**For play:** the walk to a graze spot goes at 0.05 blocks per tick (measured: 10 blocks in 186 ticks), the old build's value. In the area of play a spot can be 20 blocks away, so a herd can need 20 seconds and more until all stand. That is calculated, not measured in an area of that size.

## To know, open

- Standing members now turn to each mate that joins, also when a herd forms in another GameTest. A herd test that counts on the first yaw can change. **The wide comparison of the herd tests is the controller's joint run of group 5.**
- An animal that sits down in the middle of a turn keeps its body 20 to 30 degrees beside its yaw until it is up. The task asks for a body that does not move. For the playtest.
- No client has run. The steps of the legs are read from the turn intent, as in Task 11.
- Plan and backlog: `docs/plan/engineering-backlog.md` 4488 and 4610 say "turns its head to it"; D1116 replaced that by the body turn, with the head in F2.11. Line for the controller.

## Follow-up of 2026-12-24: look from 28 blocks

**In the game:** when an animal joins a herd, each awake member within 28 blocks that sees it now looks at it (16 before). The lead decided it. Built on the joint tree `g7b`; not run in a game yet.

**What changed:** the default of `attention.newcomer_radius` is 28; the range stays 0 to 48.

**Does a look at 25 to 28 blocks happen?** Read in the code:

- Sight: yes. Over open ground the limit is 128 blocks. The sight range of 35 blocks counts only when leaves are on the line: 3 leaf blocks may be on it at 25 blocks, 2 at 28 blocks (6 at 16 blocks). A solid block on the line stops the look at any distance.
- Queue: no limit by distance. The radius and the sight are tested a second time when the look begins, up to 20 ticks later with an empty queue. An animal that has left the 28 blocks by then gets no look.
- **Join: this is the other limit.** The look is asked for once, at the join, and large animals can join from farther than 28 blocks. The farthest join between two adults, from middle to middle along one axis (24 + 2 x movement width + body width): Velociraptor 26.0, Gallimimus 26.8, Dilophosaurus 26.8, **Triceratops 28.4, Tyrannosaurus 28.7, Brachiosaurus 31.1**. The reach is a square, so on a slant it is up to 1.41 times as far. Then nobody looks, also not later when the animal comes nearer. An animal asks for a join every 40 ticks, so one that walks is mostly some blocks inside the reach. Not changed: the lead said 28.

**A config file that exists keeps 16.** Only a new file gets 28. The saved value is 16 in the worktree's `neoforge/runs/server`, `neoforge/runs/gameTestServer`, `fabric/runs/server` and `fabric/build/run/gameTest`, and in the base folder of the fast runs. With it the new scene fails and a playtest shows no change. Delete the line `newcomer_radius` in `config/projectnublar-server.toml` there; the game then writes the default.

**Tests:**

- New: `aMemberTwentyFiveBlocksAwayLooksAndOneBeyondTwentyEightDoesNot` (`HerdScenes.FIELD`, default value): the member at 25 blocks looks once, turns and stays in its place; the one at 29 blocks does not look.
- `aGrouplessGallimimus...WithinSixteenBlocks...`: scene and checks as before; its environment now sets the radius to 16 and the growth clock.
- `aMemberInALaneLooksAndKeepsItsBody`: `assertKeptItsBody` allows 0.01 degrees. Reason: vanilla works the yaw of a standing body out again from the yaw of its head (`Mth.rotateIfNecessary`: target - (target - body)), and that rounds the last digit. The fault that this check once found was 1.33 degrees.
- `SpeciesCoreConfigTest`: the two default values are 28.

**Checked:** both trees compile. Unit tests: 4342 pass, 238 fail (the known number that passes only in Gradle). With the default 16, three more fail, all in `SpeciesCoreConfigTest`. `ModGameTestProvider` compiles without its `getName()`, which needs the NeoForge patches.

**For the controller:**

- `docs/config-reference.md` 224: `16.0` becomes `28.0`. `docs/plan/engineering-backlog.md` 4488, 4561 and 4610, and the values in the plan, name the old radius.
- More standing members now turn when an animal joins, also in the scenes of other tasks that form a herd over 16 to 28 blocks.
- Not mine: `test_environment/arefusedbanksearchclosesnobank.json` holds only the path budget, but `ModGameTestProvider` (`OWN_BANK_ONLY`) gives it a bank radius of 18 too, in `g7b` and in the worktree. A data run changes that file.
