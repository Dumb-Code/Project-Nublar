# Review of Task 31: young up to half grown follow an adult and belong to its herd

Read: the tree `t31/tree` on a231f6c9 (the task's Java files are the same bytes in the worktree). Read only: no Gradle, no GameTest run by me. "Read" below means: found in the code; nothing here was proven by a mutation run.

## Findings

### 1. MUST FIX (needs a ruling, the fix lies in `Dinosaur.java`): a change of dimension does not end the bond

- Line of the task: the bond "stays until the adult or the young is dead or gone"; `forEachYoung` "leaves out and drops a young that is dead, gone or more than half grown".
- `HerdYoung.forget` runs only from `GroupManager.leave`. For a portal trip that call sits in `Dinosaur.remove` (`Dinosaur.java:3404-3409`, `reason == CHANGED_DIMENSION`). Vanilla never calls `remove` for that: `Entity.teleportCrossDimension` calls `removeAfterChangingDimensions`, which calls `setRemoved(CHANGED_DIMENSION)` directly (vanilla 26.2 `Entity.java:3088, 3175-3176`; the NeoForge-patched `Entity.java:3207-3208` is the same). The Javadoc of `Dinosaur.onRemoval` (3412-3416) already says so. So that branch is dead.
- How it fails: an adult goes through a portal. Its young stays bonded to it, and `herdOf(young)` still gives the old herd, because the adult also stays a member there. It ends only when the young takes another adult. A young that goes through a portal keeps its entry in the old level until its adult dies, and `meet` (`HerdYoung.java:143-146`) keeps it as "not loaded".
- The Javadoc of `HerdYoung` (23-25) and of `GroupManager.leave` promise an end here that does not come.
- The hole is older than this task: the herd membership has it too, and such a member keeps a place of the capacity.
- Proposal: one line in `Dinosaur.onRemoval`, server side: `if (reason == RemovalReason.CHANGED_DIMENSION) { GroupManager.leave(this); }`. `level()` is still the old level there. It heals both. `Dinosaur.java` is not in the task's list, so the controller rules.

### 2. MUST FIX: the first half of `theFirstPassOfALabHatchlingKeepsItsAdult` cannot fail

- `LabHatchlingGameTests.java:371-402`. The young is `awake` and stands 4 blocks from the adult. The growth pass (`LabHatchling.tick`) runs in `Dinosaur.tick` before `super.tick()` (2778-2787), and the brain runs inside `super.tick()`. `CalfFollow` then calls `HerdYoung.take` in each tick in which it does not walk.
- How it fails: if the first pass ended the bond (the fault that the test is named for), `CalfFollow` would make it again in the same tick, before the test looks. The check "it lost its adult" would still pass. In F2.1 the young was `still` (no AI), so the check could fail.
- Proposal: in the step that calls `LabHatchling.onHatch(young)`, also `young.setNoAi(true)`. The growth pass runs without AI, and nothing can make the bond again. The second half (the check that finds no adult ends the bond) is good and works without AI too.

### 3. NOTE: a grown animal keeps its bond until something visits it

- `HerdYoung.meet` (151) keeps the bond of an animal past half grown until it is in a herd or adult. The builder reports this, and `JoinGroup` needs it for "first the herd of its adult".
- But the drop happens only in `forEachYoung` and `forEachYoungOf`, and no production code calls these before Task 21. Until then each animal that once followed an adult keeps one entry until it or that adult dies.
- `JoinGroup.joinNearest` (92-98) does not ask the age, so a full adult that lost its herd first joins the herd of the adult it followed as a young, also when another herd is nearer. Small. A drop of its own bond after a successful join in `joinNearest` would end both.

### 4. NOTE: nothing tests the static `forEachYoung`, `forEachYoungOf`, `meet` and `isHerdOf`

- `HerdYoungTest` drives `visit` with its own loop over the members (`youngOf`) and its own predicate, so `theRosterForgetsAYoungThatIsGoneOrGrown` does not prove that a grown young is left out. A wrong `isYoung` test in `meet` or a wrong level in `isHerdOf` fails no test. The task names no such test and the methods are package-private. Task 21 is the first caller and must cover them.

### 5. NOTE (question for the controller): "a loaded parent first"

- The task ties sight to the other adult ("else the nearest adult of its species that it sees"), and says that the young changes back to its parent "when that is in reach". `CalfFollow` takes a parent only from the memory of visible animals. A parent 8 blocks away behind a wall is not taken, and the young bonds to another adult until it sees the parent.
- This is how F2.1 found a parent, so it can be the intent. The report states the sight rule, but not that the task text can be read in another way.

### 6. NOTE: the report has open marks

- `task-31-report.md` still has `STATUS: @@` and `Run 2: @@RUN2`.

## The points of the dispatch

- **Unloaded chunk: right.** Vanilla uses `setRemoved(UNLOADED_TO_CHUNK)`, which reaches neither `Dinosaur.remove` nor `leave`. `adultOf` then gives null, the walk ends (`isAlive` is false for a removed animal), and the id bond stays. `level.getEntity(UUID)` loads no chunk.
- **Callers of `GroupManager.leave`:** `Dinosaur.die`, `Dinosaur.remove`, `LabHatchling.lookForAdult`, `CalfFollow` (a member that fell to half). None ends the bond of a living pair by mistake. Death ends it at once, before the death clip.
- **Per-level map:** weak level keys, values hold ids only, no stored lambda; a stopped level can go. Entries that stay too long: findings 1 and 3.
- **Chain or circle:** a bond is made only to an adult. A tool that changes ages can leave a chain or a circle of ids, but no method follows more than one step, so there is no loop. `meet` leaves out the grown one.
- **Change of herd of the adult:** `herdOf` reads the herd of the adult at the call, so a join, a merge and a leave take the young along. `isHerdOf` compares the herd object, so an emptied herd gives none.
- **Group 2 in `CalfFollow` and `CalfDistance`:** `CalfDistance` is unchanged. `rollBlocks`, `isTooNear`, `bodyOf`, `bodyWidth` and the water price are unchanged.
- **The last fixes:** `followingEntity.isAlive()` stands after the null test of the library (`FollowEntity.shouldKeepRunning`, byte code of 2.0.3), so it is null-safe. The 0.4 in the fixture is right: 0.5 is above half after the next growth pass.

## Lines of the task checked and found built

- Joins a herd only above 0.5 (`JoinGroup.canBeGrouped`, for the animal itself and for each one it finds).
- Nearest adult of the species in sight, 16 blocks, 4 blocks of height; also for babies and lab hatchlings. Change back to the parent at the next start test.
- The walk ends above 16 blocks; the bond stays.
- `herdOf`, `forEachYoung`, `forEachYoungOf`: names and signatures as in "Shared names"; no entity list; ids only.
- No slot, capacity, rank or herd radius: a young is never in the roster.
- Past half: first the herd of its adult, if a member is in the join reach and it has room. 0.5 to 0.75 with no herd follows its parent as before.
- A member that falls to half leaves at the next start test. No migration, no save key.
- `LabHatchling`: the check that finds no adult ends the bond, through `GroupManager.leave`.
- All tests of Step 1 exist, plus four more GameTests and two more unit tests. The three F2.1 tests are changed as the text says; no check is removed. Finding 2 is the one weak check.
- `HerdRoster` has a comment only; the rule is held by `HerdYoung`, with no second list.
- No line in `archunit-store`, no new package pair. The one line in `GroupManager.leave` is allowed by ruling.

# Re-review (fix round 1, tree3)

Changed lines only, by reading. The runs of tree3 (`t31d`) and of the four faults (`t31m`) had not started when I wrote this, so the two new and the two repaired tests are unproven until then. The herd classes and the GameTests in the worktree are the same bytes as tree3.

**No MUST FIX.** Findings 1, 2, 3 and 5 are fixed. Finding 4 stays open for Task 21, as the report says. Finding 6: the report still waits for `@@STATUS`, `@@RUN3` and `@@RUN3M`.

## `leave` in `Dinosaur.onRemoval`

- **Client:** the client branch does not call `leave`, and `leave` tests for a `ServerLevel` too.
- **Unload:** `UNLOADED_TO_CHUNK` and `UNLOADED_WITH_PLAYER` do not destroy and are not `CHANGED_DIMENSION`, so herd and bond stay.
- **Nothing is lost by the move:** each `remove(reason)` ends in `setRemoved`, which calls `onRemoval` with the same reason.
- **Server stop:** `PersistentEntitySectionManager.close` calls `saveAll`, which only stores, or unloads hidden chunks with `UNLOADED_TO_CHUNK`. No `leave` runs.
- **Portal:** `setRemoved` runs on the old entity, whose `level()` is still the old one. The new entity has the same id but belongs to the map of the new level.
- **Passenger:** `teleportCrossDimension` sends each passenger through its own `teleport`, so a dinosaur that rides or is ridden goes the same way.
- **Leash:** `Entity.removeAfterChangingDimensions` drops it after `setRemoved`, and `Mob` calls super first. `leave` reads neither.
- **The entity is out of the level at the call now** (before, it was still in it). `GroupManager.remove`, `DinoGroup.remove`, `HerdRoster.dropLeader`, `DinoGroup.onLeaderChange` and `HerdYoung.forget` work on ids and stored values only. The next leader is chosen at the next `leader(roster)` call. The mod listens to no unload event in between.
- **Twice** (`die`, then the removal): the second call finds nothing.

## The rest

- **Bond past half grown:** `JoinGroup.start` reads and ends it, `CalfFollow` ends it for one that joins no herd. The parent rule of F2.1 (`lastParent`) is back for 0.5 to 0.75, and the field is cleared for an adult and a member.
- **Parent without sight:** from `NEAREST_LIVING_ENTITIES`, which the same sensor fills. Same limits (16 blocks, 4 of height, alive, adult); no new scan.
- **Tests:** each one can fail now. The young has no AI in the first-pass test. The trip test comes back into the old level, where a bond or a place that stayed would show.

## NOTE

- An animal that joins no herd (tame, or a species with no herds) and jumps from half or less straight to adult keeps its map entry: `CalfFollow` returns at `isAdult()` before it ends the bond. `herdOf` gives none for it, and `meet` drops it at the next visit. No effect in the game.
