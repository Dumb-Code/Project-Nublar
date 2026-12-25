# F2.2 final review C: everything round the herd

Read: the code in `/tmp/claude-0/s/710832795560/scratchpad/g6v` against `ca77991`. Paths below start at `common/src/main/java/net/dumbcode/projectnublar/` unless they are written in full. No game, Gradle or GameTest was run. Two small programs ran (in `/tmp/claude-0/s/710832795560/scratchpad/final_C/`).

## MUST FIX

None found.

## SHOULD

### S1. An adult Brachiosaurus leads its herd up a 2-block bank that its young cannot climb

Fault between Tasks 1/8 (step of 2.5) and Tasks 21/31 (rule A9: no young is left behind at a fence, wall or ledge).

- The step of 2.5 is `adult_step_height_blocks` in `common/src/main/resources/data/projectnublar/species/brachiosaurus.json:86`. A rise of 2 blocks is a normal step for the adult, not a jump.
- The journey limit holds for jumps only. `entity/dinosaur/ai/util/FenceAwareNodeEvaluator.java:236` takes the leader's own step, and line 935 allows each rise up to it. `jumpLimit` (256-264) only changes the jumper.
- The guard reads jumps only. `HerdLeading.recordTrail` (about 501-505) marks a jump, not a high step. `YoungGuard.look` (107-114) returns at once when the trail has no jump.
- `HerdLeading.refreshJumpLimit` (625-635) reads the jump rise of the young and never their step.

Highest rise by growth, calculated with the real `GrowthCurve` and `MassRules` and the default infant point of 0.25:

| Growth | Highest rise (blocks) |
|---|---|
| 0 to 0.45 | 1.0 |
| 0.50 | 1.09 |
| 0.60 to 0.70 | 1.5 |
| 0.75 | 1.55 |
| 0.80 | 2.0 |
| 1.00 | 2.5 |

Scenario: a herd with an adult leader and a young of growth 0.3 makes a roaming journey, and the leader's path goes up a 2-block bank with no ramp near it. The young stays below. Its walk to the adult ends at more than 16 blocks (`CalfFollow.java:61`). No adult is sent back. The same holds for a herd member of growth 0.5 to about 0.79. It also holds on an urgent trip.

How sure: the missing rule is read and the heights are calculated. The scene was not run, and I did not measure how often a leader picks such a way. I found no mention of it in the task reports, reviews, ledger or hand-back.

Smallest fix: give the journey limits a step limit too (the lowest value of "step or jump, the higher one" over the loaded members and the young), and use `min(maxUpStep, limit)` at line 236 on a roaming journey. It must be a value of its own, because the jump limit is 0 in a pen. For urgent trips the trail also has to mark a high step for `YoungGuard`. This is more than a one-line change. If it does not go into the fix pass, name it in the hand-back under "Limits that a player can notice".

### S2. `/projectnublar debug watch` with Tab on a dinosaur can answer "not a dinosaur"

Fault between Task 8 (body parts) and the older watch command.

- `machine/command/DebugWatchCommand.java`, method `watch`, tests only `entity instanceof Dinosaur`.
- Vanilla suggests the UUID of the entity under the crosshair. Since Task 8 that can be the invisible `DinosaurPart`: at the side of a Gallimimus (part 1.2 wide, movement box 0.80), and on each species above its movement box (Brachiosaurus: box 5.74, body 12.43).
- `@e[sort=nearest,limit=1]` can pick a part too.

How sure: read, in the mod and in vanilla. Not run in a client.

Smallest fix: make `PresetCommand.dinosaurOf` (line 173, private) package-private and use it in `watch`. It already turns a part into its animal.

### S3. A second GameTest is optional, and the hand-back does not name it

- `neoforge/src/main/java/net/dumbcode/projectnublar/datagen/ModGameTestProvider.java:715` makes `herdtravelsalongtrail` optional. The generated file has `"required": false`.
- Hand-back item 1 names only the Triceratops test. The plan says that no test is left failing or optional.
- The Javadoc (line 78) says "One herd test is optional". There are two.

How sure: certain; a search of all generated test files gives exactly these two.

Smallest fix: make the test green and required, or name it in the hand-back under "Not finished". Correct the Javadoc in both cases.

## LATER

### L1. `debug route` stops working while the game is frozen

`PathSearch.searchAside` (835-839) asks `SearchAdmission.admitNoQueue`. Its places come back only when the game time changes (`SearchAdmission.java:226`), and `/tick freeze` stops the game time. A program with the real `SearchAdmission` and one fixed time: 4 asks pass and the next 6 are refused. With 12 asks before the freeze (8 of them waiting), none pass. The message says "Run the command again", which does not help until the unfreeze.

Smallest fix: skip the gate when `!server.tickRateManager().runsNormally()`.

### L2. A pen keeps its old measure after `/reload` with another step height or leaf rule

Animals take the new step at once. `RoomRecords` has no link to `RuleReloads`, and its key is only width and height (`RoomRules.java:167`). The old "closed" or "open" stays until a block of the pen changes or the server restarts. Read, not run. Smallest fix: mark the records stale on a rules reload.

## Checked, no fault found (by reading)

- **World from `ca77991`:** size, box and step are worked out again at load. All new saved keys are optional, and unknown keys stay. The fence save format is unchanged.
- **World saved now:** herd and companion keys are written and cleared together, and damaged times and sizes are guarded.
- **Old config file and old data pack:** keys were only added. Each new species key is optional with a default.
- **Level unload, server stop, second world:** the per-level maps have weak keys, and I found no value that holds its level. `LevelWork` is cleared at stop on both loaders.
- **Chunk loads:** each block read that I found is guarded or within 32 blocks.
- **Commands:** `debug route` needs the game master level.
- **Loaders:** the two block-change and leaf mixins are the same on both, stand in both mixin files, and the same events are hooked.
- **Generated GameTest files:** no missing environment or structure.
- **Search budget:** 4 path searches per tick for a level at the default, first in first out. I read this and did not measure the time per tick with many animals.

## Plan changes (for the session that runs the work)

- Hand-back "Not finished": add `herdtravelsalongtrail` (S3), unless it becomes required.
- Hand-back "Limits that a player can notice": add S1, unless it is fixed.
- Backlog: L1 and L2.

## Not read, not done

- Not read or only skimmed: the animation classes, `GapTurns`, `TravelOrder`, most of `TravelFollow`, `HerdSpacing`, `HerdSteering`, `BodyGuard`, `CrowdRelief`, `LevelBodies`, the second half of `Companion`, `NewcomerLook`, `SnapRung`, the turn classes (`TurnGate`, `TurnRoom`, `BendBrake`, `SpeedStep`), `WaterNodes` except `view`, the GameTest bodies, the client scenes, `DebugSpawnCommand`, and the config and species pages.
- I ran `graphify query` only once, late, and not before my first searches as the project rule asks.
