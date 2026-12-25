# Review of Task 15: the work queue per level, leaf breaking, logs, server stop (round 1)

Reviewed: `W/LevelWork`, `E/BodyBreaks`, the diffs of `E/Dinosaur`, `DinosaurFieldsTest`, `ProjectNublarFabric`, `NeoForgeGameEvents`, and `LevelWorkTest`, `LeafBreakGameTests`, with the GameTest lines in `snap2`. Short names as in the brief.

Verdict: one MUST FIX, small. No item is lost or doubled at a normal stop, at a chunk unload or by a second world.

What was run: `LevelWork` and `LevelWorkTest` compile with plain javac 25, and the 7 unit tests pass in a small runner of mine. In the controller's Fabric log of `snap2` (`t15-fabricgt.log`) the 12 new GameTests ran and all 1,808 required tests passed. The NeoForge run was not finished when this was written. The findings below come from reading the code; none was shown in a running game.

## Findings

### 1. MUST FIX: a leaf that breaks late at the edge of the loaded land loads a chunk
`E/BodyBreaks.java` 144 (`level.isLoaded(pos)`) and 249 (`setBlock(..., UPDATE_ALL)`).

Unmet: "No chunk load" (Global constraints), the contract of `LevelWork.Unit` ("loads no chunk") and the report's "No unit loads a chunk".

How it fails: the test asks only for the chunk of the leaf. `ServerChunkCache.hasChunk` is true for a chunk at ticket level 33, the outermost loaded ring, whose outer neighbour is at 34 and not loaded. `setBlock` with flag 1 then updates the six neighbours, and `CollectingNeighborUpdater` (140, 195) and `NeighborUpdater` (43) call `level.getBlockState` there. For a leaf on that chunk border this loads the neighbour chunk on the server thread, in the tick or in the stop step.

When: only with a backlog. A leaf that breaks in the tick of the touch is safe, because the animal's own chunk ticks entities. By the report's own numbers, three Tyrannosaurus in solid leaves already leave a tail (about 4 new leaves each per tick, 8 units), and the player only has to move on before the tail is done.

Fix: ask for the neighbours too, for example `level.shouldTickBlocksAt(pos)` (a block-ticking chunk has all its neighbours) or `level.hasChunksAt` for the block and one block round it. Logs are safe: they break in the animal's own move. `GridMemoryGameTests` 719 already finds a chunk that is loaded and does not tick, if a test is wanted.

### 2. NOTE: two lines are built narrower than the text (the report names both; the controller rules)
- "The drops of one tick are merged per item up to a full stack": only within 8 blocks (`LevelWork.java` 193, 211). Two breakers farther apart give two part stacks.
- "The movement box is swept along the motion of this tick": to the sides only (`BodyBreaks.java` 161 to 166). It keeps a log floor whole, as `aSlantedChargeTakesOnlyTheLogsInItsWay` shows. It also means that a charge that goes up or falls breaks no log above or below it.

Both reasons are sound. The plan text should then say so.

### 3. NOTE: the stop step can still keep Fabric from the last save
`LevelWork.java` 181. `finish()` catches a unit that fails, because an exception there would skip Fabric's save. `drops.appear(...)` stands outside that catch. It calls `addFreshEntity`, which runs the entity listeners of other mods. One that throws leaves `finishAll`, the rest of the drops and the other levels are skipped, and `stopServer` ends before its save (Fabric's event is at its head; `runServer` only logs). NeoForge posts its event before `stopServer`, so its save still runs. Fix: the same catch and log round each stack in the stop step.

### 4. NOTE: no NeoForge protection event is asked
Vanilla's Ravager, patched by NeoForge, asks `EventHooks.canEntityGrief` (`EntityMobGriefingEvent`) before it breaks leaves, and its drops go through `BlockDropsEvent`. Here the filter reads the game rule only (`ThinCover.mayBreakBlocks`, from before this task), so a claim mod that refuses griefing by that event does not stop a dinosaur. The report names `BlockDropsEvent`, not this one. The task text says "the filter gives BREAK", and the plan leaves other-mod compatibility out, so this is a line for the backlog. I know of no matching Fabric event, and did not search Fabric API for one.

### 5. NOTE: a level that goes away while the server runs
`LevelWork.java` 40. Vanilla never does this; a mod with its own dimensions can. The queue is then never run, so waiting log drops are lost, and the `HashMap` holds the `ServerLevel` until the server stops. `SearchAdmission`, `GroupManager` and `HerdYoung` use a `WeakHashMap`; that would not help here, because the value holds the level. Both loaders have an unload event for a level, in which its queue could finish and go.

### 6. NOTE: what the stop tests prove
- Nothing tests that a loader calls `finishAll`. With the hook line gone from either loader every test stays green. The report says so.
- The two tests use leaves. A leaf that waits still stands, so with no stop step the save would hold the leaf and nothing would be lost. The true loss is the drops of a log, which is gone at once (`BodyBreaks.java` 214, 215). No test runs the stop step with logs waiting. The task text asks for leaves only.

### 7. NOTE: objects for leaves that already wait
`BodyBreaks.java` 109 to 112 makes a `BlockPos` and a lambda for each touched leaf before `addOnce` refuses it. While the queue is behind, that is up to 45 pairs per tick for a running Tyrannosaurus and 112 for a Brachiosaurus. The report's cost table says "one unit for each new leaf". A look at the waiting blocks first avoids it.

## Checked and right

- **Queue:** first in, first out, 8 units per tick and level; steps before units; a unit that is added at the stop runs too; `everyTick` steps stay for a second world. `LevelWork` names no class of the mod. The package pairs used are allowed or stored.
- **Stop:** Fabric's event is at the head of `stopServer`, also after a crash. NeoForge's comes right before `stopServer`, and not after a crash. `saveAllChunks` with the entity save comes after both. The item entities are saved, also in a chunk that is hidden.
- **Second world:** the client waits until the old server thread has ended (`Minecraft`, `isShutdown`), and `finishAll` clears the map, also of queues that a crash left.
- **Chunk unload:** a leaf stays and drops nothing. The drops of a log go into the entity storage of the hidden chunk and are saved later; `addFreshEntity` loads no chunk.
- **No double drop:** a leaf unit reads the block again; a log drops once. A leaf that is gone gives nothing.
- **Beside vanilla's `destroyBlock`:** same order, same loot call with the animal as breaker, `block_drops` through `popResource`, water stays for a waterlogged leaf, block entity given to the loot of a log, `spawnAfterBreak` called.
- **Leaves:** after the move, once each, only for the animal's own move; climb reach by the step height while the next place of the path is higher.
- **Logs:** before the move, at most 8 per animal and tick, 1 block farther, drops as units.
- **Sound and game event:** one sound per animal and tick, shared by leaves and logs; one event per move.
- **`isStandingOnPurpose()`:** eating, drinking, attacking, any `MoveOperation`, and `HerdNeeds.isDown` (sitting, resting, rising). `BreakFenceBehaviour` sets the attack pose at its start and clears it in `stop`, as the task says.
- **Tests:** all 3 unit tests and 11 GameTests of the task exist, plus the extra ones that the report names. The growth values are 0.70, 0.70 and 0.45. The species files let all three breakers break logs, so the `mob_griefing` test is not empty, and its environment has the rule off.
- **Files:** no edit outside the list, no test removed, no new line in the archunit store.

# Re-review (fix round 1)

Reviewed: the lines that changed since round 1, in the frozen tree `t15tree2`; the two classes and the GameTest file are the same in the worktree. Verdict: no MUST FIX. Finding 1 is closed in the code; its new GameTest had not run yet when this was written.

What was run: `LevelWork` of the tree and the worktree's `LevelWorkTest` compile, and its 8 tests pass in my runner. The full NeoForge run of `snap2` has ended since round 1: all 1,809 required tests passed. That is the code before this fix. The run of the changed tree (`t15b.sh`) still waited.

- **Finding 1, closed.** `isLandLoaded` asks `getChunkNow` for the chunk and the 8 round it. It loads nothing, and it answers null for a chunk that is still on its way, which `isLoaded` did not. My proposal `shouldTickBlocksAt` was wrong: `DistanceManager.inBlockTickingRange` reads the simulation tracker, not the loaded chunks, as the builder's comment says.
- **Cost.** At most 8 units x 9 = 72 looks per tick and level for leaves, for any number of animals. For logs, 9 per log that breaks, so 72 per charging animal, and 9 more for the first log over the limit. One look is at most 4 compares and one hash map read, with no allocation and no block read. Nine chunks do not fit into vanilla's cache of 4, so nearly each look reads the map; that stays small. Only at the edge is there no limit of 8: each log in the way costs up to 9 looks and stays. Counted from the code, not measured.
- **Finding 3, closed.** Each stack has its own catch in the stop step, with the stack and the place in the log. `aStackThatFailsAtTheStopDoesNotStopTheOthers` fails without it.
- **Finding 6, half closed.** `aSlantedChargeTakesOnlyTheLogsInItsWay` now runs the stop step with a log's drop waiting. That a loader calls `finishAll` is still not tested, as the report says.
- **Finding 7, closed.** `isWaitingFor` comes before the block read and before any object. The one game event per move is as before.
- **The edge test** fails when the check is taken out: the leaf and the log would be gone, and the next chunk loaded. It proves that the leaf was touched (`isWaitingFor`). That the log lies in the way follows from its geometry only (the way ends at x + 2.33, the log begins at x + 2).
- **Finding 2:** accepted by the lead, as the controller says. **Findings 4 and 5** stay open; the report lists them.
