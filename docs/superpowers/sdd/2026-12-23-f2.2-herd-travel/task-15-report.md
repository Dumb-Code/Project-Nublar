# Task 15 report: the work queue per level, leaf breaking, logs, server stop

State: done, not committed. Review closed after fix round 1; the re-review has no finding.

**In game:** a grown Tyrannosaurus, Triceratops or Brachiosaurus that runs through leaves breaks each leaf that its movement box touches, with vanilla's drops. When it walks, the leaves stay. A charge (only a test starts one now) also breaks logs. A server stop loses no drop.

## What changed

- New `W/LevelWork.java`: one first-in-first-out queue per level, 8 units per tick, and the steps of `everyTick`. The loaders call `endLevelTick(level)` (first the steps, then the units) and `finishAll(server)` (the stop step). A unit gets a `LevelWork.Drops`, into which it puts its items; they appear in the world after the last unit of the tick, merged. Names that "Shared names" does not have: the class `Drops`, and `addOnce(BlockPos, Unit)`, which adds a unit only when no unit waits for that block ("one unit, once"), with the question `isWaitingFor(BlockPos)`. F3.2 can use them.
- New `E/BodyBreaks.java` (package-private, one per animal): `beforeMove` breaks the logs of a charge, `afterMove` puts the touched leaves into the queue.
- `E/Dinosaur.java`: the field `bodyBreaks`, two calls in `move`, and `isStandingOnPurpose()` for Task 16.
- `DinosaurFieldsTest`: one "not saved" row for the new field.
- `ProjectNublarFabric`: `END_LEVEL_TICK` and `SERVER_STOPPING`. `NeoForgeGameEvents`: `LevelTickEvent.Post` and `ServerStoppingEvent`.
- New tests: `LevelWorkTest` (8) and `LeafBreakGameTests` (13). No unit test was removed.

## How it works, where the task text leaves it open

- **Logs:** the box is swept to the sides only. With the fall of a standing body it would also reach a log floor under the feet. On a slanted way a log beside the way stays. Test: `aSlantedChargeTakesOnlyTheLogsInItsWay` (not in the plan).
- **"The path climbs":** the next place of the path lies half a block or more above the feet, and the animal does not swim.
- **Merging:** equal items become one stack only when their blocks are at most 8 blocks apart. Without this, an apple could appear beside another animal far away.
- **At the edge of the loaded land a block stays.** A leaf or a log breaks only while its own chunk and the eight round it are loaded (`getChunkNow`), because the block updates also read the neighbours. The review found this for leaves that wait; the same test now holds for logs, which had no such gap in practice (the animal's own chunk ticks, so the land within 2 chunks is loaded). I did not use `shouldTickBlocksAt`, which the controller named: in 26.2 it counts the simulation tickets (`DistanceManager.simulationChunkTracker`), and the ticket `PLAYER_SIMULATION` loads nothing. With a simulation distance above the view distance it is true for a chunk whose neighbours are not loaded. Test: `atTheEdgeOfTheLoadedLandALeafAndALogStayAndNoChunkLoads`.
- **A unit that fails** crashes the tick as other code does. At the stop a unit or a stack that fails goes to the log, because on Fabric an exception there would keep the server from its last save.
- **The seed can be fixed:** the drops of leaves roll from the random sequence of their loot table, and the test starts it again (`RandomSequences.reset`).

## GameTest lines for Task 14

`GameTestInit` (class `LeafBreakGameTests`, the same package):

```java
        // The leaves and logs that a body breaks (F2.2).
        TEST_FUNCTIONS.register(
                "arunningtyrannosaurusbreakstheleavesitsbodytouchesontwentyblocksofwoodwiththedropsofvanilla",
                () -> LeafBreakGameTests::aRunningTyrannosaurusBreaksTheLeavesItsBodyTouchesOnTwentyBlocksOfWoodWithTheDropsOfVanilla);
        TEST_FUNCTIONS.register("nostackisoveritslimit",
                () -> LeafBreakGameTests::noStackIsOverItsLimit);
        TEST_FUNCTIONS.register("notickbreaksmorethaneightleavesinthelevel",
                () -> LeafBreakGameTests::noTickBreaksMoreThanEightLeavesInTheLevel);
        TEST_FUNCTIONS.register("notickhasmorethanonebreaksoundforoneanimal",
                () -> LeafBreakGameTests::noTickHasMoreThanOneBreakSoundForOneAnimal);
        TEST_FUNCTIONS.register("awalkingtyrannosaurusbreaksnone",
                () -> LeafBreakGameTests::aWalkingTyrannosaurusBreaksNone);
        TEST_FUNCTIONS.register("ayoungonebelowitsgrowthvaluepassesandbreaksnone",
                () -> LeafBreakGameTests::aYoungOneBelowItsGrowthValuePassesAndBreaksNone);
        TEST_FUNCTIONS.register("onaclimbtheleavesastephigherbreaktoo",
                () -> LeafBreakGameTests::onAClimbTheLeavesAStepHigherBreakToo);
        TEST_FUNCTIONS.register("withmobgriefingoffnothingbreaksandalogstayssolid",
                () -> LeafBreakGameTests::withMobGriefingOffNothingBreaksAndALogStaysSolid);
        TEST_FUNCTIONS.register(
                "achargingtriceratopsthatcomesatawholelogfromthreeblocksawaybreaksitandpassesandacalmoneisstopped",
                () -> LeafBreakGameTests::aChargingTriceratopsThatComesAtAWholeLogFromThreeBlocksAwayBreaksItAndPassesAndACalmOneIsStopped);
        TEST_FUNCTIONS.register("aslantedchargetakesonlythelogsinitsway",
                () -> LeafBreakGameTests::aSlantedChargeTakesOnlyTheLogsInItsWay);
        TEST_FUNCTIONS.register("onehundredleafdropswaitthestopsteprunsandtheworldholdsthesameitems",
                () -> LeafBreakGameTests::oneHundredLeafDropsWaitTheStopStepRunsAndTheWorldHoldsTheSameItems);
        TEST_FUNCTIONS.register("withnostopstepthesamedropsaremissing",
                () -> LeafBreakGameTests::withNoStopStepTheSameDropsAreMissing);
        // New in fix round 1.
        TEST_FUNCTIONS.register("attheedgeoftheloadedlandaleafandalogstayandnochunkloads",
                () -> LeafBreakGameTests::atTheEdgeOfTheLoadedLandALeafAndALogStayAndNoChunkLoads);
```

`ModGameTestProvider` (each has an environment of its own; the track, open sky):

```java
            // The leaves and logs that a body breaks (F2.2), registered by GameTestInit. Each reads the one work
            // queue of the level, so each has an environment of its own.
            trackTest("arunningtyrannosaurusbreakstheleavesitsbodytouchesontwentyblocksofwoodwiththedropsofvanilla", 400),
            trackTest("nostackisoveritslimit", 40),
            trackTest("notickbreaksmorethaneightleavesinthelevel", 400),
            trackTest("notickhasmorethanonebreaksoundforoneanimal", 400),
            trackTest("awalkingtyrannosaurusbreaksnone", 500),
            trackTest("ayoungonebelowitsgrowthvaluepassesandbreaksnone", 1200),
            trackTest("onaclimbtheleavesastephigherbreaktoo", 400),
            trackTest("withmobgriefingoffnothingbreaksandalogstayssolid", 400),
            trackTest("achargingtriceratopsthatcomesatawholelogfromthreeblocksawaybreaksitandpassesandacalmoneisstopped", 400),
            trackTest("aslantedchargetakesonlythelogsinitsway", 40),
            trackTest("onehundredleafdropswaitthestopsteprunsandtheworldholdsthesameitems", 40),
            trackTest("withnostopstepthesamedropsaremissing", 40),
            // New in fix round 1.
            trackTest("attheedgeoftheloadedlandaleafandalogstayandnochunkloads", 400),
```

Also in `ModGameTestProvider`: add `environment("withmobgriefingoffnothingbreaksandalogstayssolid")` to the set of the environments with the game rule `mob_griefing` off.

## Checked

- **GameTests on Fabric (controller):** the first version passed with all 1,808 required tests; after fix round 1 the 14 tests of the five filters passed, the edge test too.
- **GameTests on NeoForge (controller):** the first version passed with all 1,809 required tests. The edge test and the changed `aSlantedCharge...` have not run there yet; they come with the run of the group.
- **Broken versions on Fabric (controller):** 11 of my tests fail when their feature is broken. `noStackIsOverItsLimit` needed two new broken versions, because my first patch still merged drops of the same block. No broken version ran for the edge test and for `withNoStopStepTheSameDropsAreMissing`.
- **Unit tests, by me with plain javac:** `LevelWorkTest`, `DinosaurFieldsTest` and `ArchitectureTest`, 18 of 18.
- **Not seen or heard by anybody:** the breaking leaves in a running game, on a screen.

## Costs

| Cost per tick | 1 | 12 | 20 | 50 | 100 |
| --- | --- | --- | --- | --- | --- |
| Animals that walk, or break nothing: one look at the cached filter each | 1 | 12 | 20 | 50 | 100 |
| Block reads, all adult Triceratops run at once (worst case, 45 each) | 45 | 540 | 900 | 2,250 | 4,500 |
| The same for adult Brachiosaurus (112 each; 160 on a climb) | 112 | 1,344 | 2,240 | 5,600 | 11,200 |
| Units of the queue | at most 8 per level, for any number of animals | | | | |

The average is far below the worst case: a herd walks nearly always, and then it reads no block here. A running breaker also makes a few short-lived objects per tick (two boxes, one iterator), and one unit for each new leaf. These numbers are counted from the box sizes, not measured.

**The queue can fall behind.** One Tyrannosaurus in solid leaves touches about 4 new leaves per tick, so two of them are already at the limit of 8. The members of a herd that run behind each other touch leaves that are already gone. Many heavy animals side by side in solid leaves leave a tail of leaves that break after they have passed. The value 8 is the plan's.

## Values that are guesses

Half a block for "the path climbs". From the plan: 8 units, 8 logs, 1 block ahead.

## For the plan and the backlog

- The rules of Task 15, as the controller passed on the lead's decision: drops merge only within 8 blocks of each other, and a charge breaks the logs in front of it and beside it, not those above or below.
- The file list and the test list of Task 15: the test `aSlantedChargeTakesOnlyTheLogsInItsWay`, the name `withNoStopStepTheSameDropsAreMissing` for the twin, the test `atTheEdgeOfTheLoadedLandALeafAndALogStayAndNoChunkLoads`, and five more tests in `LevelWorkTest`.
- "Shared names": `LevelWork.Unit.run(Drops)`, `LevelWork.Drops.add(BlockPos, ItemStack)`, `LevelWork.addOnce`, `LevelWork.isWaitingFor`, `LevelWork.endLevelTick`, `LevelWork.finishAll`.

## For the hand-back

- **NeoForge's `EntityMobGriefingEvent` is not asked, by nothing in the mod.** Vanilla's Ravager asks it (through `EventHooks.canEntityGrief`) before it breaks leaves. Our filter reads only the game rule `mob_griefing`, so a claim mod that refuses griefing by this event does not stop a dinosaur.
- **NeoForge's `BlockDropsEvent` is not posted** for these drops, because they are merged before they appear. Loot modifiers do work: they are part of the loot table.

## Open

- NeoForge posts no stopping event when the server crashes (Fabric's comes also then). After such a crash the drops of logs that still waited are lost; a leaf that waited is still in the world.
- A level that a mod takes away while the server runs keeps its queue until the stop, and that queue does not run. Vanilla never does this. Both loaders have an unload event for it; the plan does not ask for it.
- No GameTest proves that the loaders call the stop step: a GameTest cannot stop its server. I read both places in the code of the loaders: Fabric's event runs at the start of vanilla's `stopServer`, which holds the last save (also after a crash), and NeoForge's right before `stopServer`.
