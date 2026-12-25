# Review of Task 20 (budgets and rosters)

Tree: `/tmp/claude-0/s/710832795560/scratchpad/t20/tree1` (frozen). Compiled with `jc.sh`; the six unit test classes pass (88 of 88). No GameTest run by the reviewer.

## Findings

### 1. MUST FIX: a stuck Brachiosaurus that waits for its next fallback path stops all searches of the mates that tick before it, for up to 50 ticks

`S/FallbackBudget.java`, `gates` (the array `{largeGate, fallbackGate}`), with `W/SearchAdmission.java`, `admitAll` (98 to 114) and `hasPlace` (209 to 224).

How it fails:
- The large gate is asked first. When another member has searched in this tick, the stuck member S is put into the line of the large gate, although its own 60 ticks between two fallback paths are not over.
- From the next tick on S is the first of that line. A mate M that ticks before S asks: the one place is kept for S, so M is refused. Then S asks: it passes the large gate, and the fallback gate refuses it because of its wait. No search of the herd runs in this tick. `heldBackAt` helps only the members that tick after S.
- This repeats in each tick until the wait of S is over. `FollowFormation.Headway` asks in every tick while its ask is pending, and it begins 10 ticks after a block (`BLOCKED_FALLBACK_TICKS`), so up to 50 of the 60 ticks are lost. The entity order is the same in every tick, so it is always the same mates: the leader's leg or a drink waits.

Measured on the compiled classes (S gets a path at tick 0 and asks again from 21, another member searches at 21, M asks from 22): M is served at 61, 39 ticks late. When M ticks after S, or in a small species: at 22.

Unmet lines: "each asker keeps its goal and has its path within 10 ticks"; "a refused ask stays in its line and is served later" (here a member that cannot be served holds the line). No test has it: `inAHerdOfALargeSpeciesOneSearchOfAnyKindRunsPerTick` asks at tick 14 only in the good order (B, then C).

Smallest fix: `gates` gives the fallback gate first, then the large gate. In a large herd the fallback gate then refuses only for the wait (it has 2 places, and at most 1 search runs in a tick), so S never comes into the line of the large gate during its wait. Checked: `FallbackBudgetTest` passes 12 of 12 with this order, and M is served at 22. The plan text names the order "the large gate, then the fallback gate", so this needs the controller's ruling. The other way is in `admitAll` (Task 14): an asker that waits for its next grant at any gate comes into no line.
Unit test to add: C asks before B in each tick while B waits for its 60 ticks and stands in the line of the large gate. A GameTest that shows it: a herd of three Brachiosaurus, the member that spawned last on its 60 ticks, the first one asks a walk one tick after the second one.

### 2. MUST FIX: `ArchitectureTest.packagesCloseNoNewDependencyCycle` fails

`G/HerdBudgetGameTests.java`, line 12 (import) and 493 (`new ChaseWalk()`). `gametest` -> `entity.dinosaur.ai.behavior.action` is a new pair. "Package pairs" names it as one that no task writes ("`G` -> `P`, a behaviour package"), and no other GameTest class names it.

Run on the classes of the frozen tree with a copy of the store: 1 of 3 tests fails, with this one violation:
`Package net.dumbcode.projectnublar.gametest -> net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action is on a cycle`.

The store may not grow. Ways: ask through `SearchControl` and the navigation (`createPath`, `moveTo`), or start the walk behaviour that the animal's own brain holds, without naming its class.

### 3. NOTE: held-back members in the line of the level still keep places from a lone animal that ticks before them

`W/SearchAdmission.java`, `hasPlace` (Task 14's class), seen through the two gates of this task. When the level is full, each member of a Brachiosaurus herd passes the large gate (nothing is spent) and comes into the line of the level. In the next ticks a lone animal that ticks before them is refused, because four members stand before it, although only one of them can run. Measured with the budget 4: it waits 2 ticks behind a herd of 5, 5 ticks behind 8, 17 ticks behind 20, with 3 places free in each tick. The task says "a member that its herd holds back takes no place of the level"; `aMemberThatItsHerdHoldsBackTakesNoPlaceOfTheLevel` asks the members first, so it does not see this. Bounded, and small at today's maximum of 5.

### 4. NOTE: a silent member at the head of the large line stops its herd for 20 ticks

A member that unloads while it waits says nothing more, and its mates get no search until its place ends (measured: a mate that asks from tick 11 is served at 31). This is the plan's rule of 20 ticks, but this gate has one place, so the whole herd waits, not one of two or four. A dead or removed member goes at once (`GroupManager.leave` -> `DinoGroup.remove` -> `FallbackBudget.forget`, both gates). The same 20 ticks come from a walk to food or water that is given up while its search waits, when nobody calls `withdrawRequest`: in the frozen tree only `StuckLadder` (318) does. For Task 17: `leaveLine` must run when the walk target of a waiting request goes.

### 5. NOTE: a new plan of a fallback path waits up to 60 ticks

`gatesOf` cannot tell a replacement from a new ask: the goal is the named one, so the member's own 60 ticks count. A block change on a fallback route younger than 60 ticks gives REFUSED until then, and the member stays on the old path. The text of the task leads to this. For Task 17 (`requestReplacement`, `ReplanGameTests`): decide it, and test it with a member on a fallback path.

### 6. NOTE: a merge marks unloaded members as loaded

`S/HerdRoster.java`, `add` (166, 167): "An animal that joins is loaded" is not true for `tryMerge`, which moves unloaded members too. The next `noteLoaded` corrects it, so the only effect is one more rise of `version()`, one tick later.

### 7. NOTE: one array per ask

`gates` makes a new array at each ask, and a waiting member asks in every tick. The three arrays are the same for the life of the herd; three final fields do it (`docs/java-best-practices.md`, Performance: no per-call allocation that can be hoisted).

## Checked, no finding

- Live capacity: `tryJoin` and `tryMerge` read the record of that moment times the kept factor. A herd over a lowered maximum keeps its members, takes no newcomer and does not merge. An asker that is not loaded gets 0, so capacity 1, so no place. A herd with a fixed number keeps it.
- Dead or removed: out of both gates, the index map and the leader field at once. A stored leader that is not loaded is replaced at the next `leader` call.
- Index: a leave moves the last member to the free index, its loaded bit goes with it, and the version rises. `noteLoaded` looks once per tick; a load or unload after that look shows in the next tick.
- Order of `noteLoaded`, `leaderOf`, `forEachLoaded`: `leaderOf` looks first, then elects. `forEachLoaded` changes nothing and looks up each member itself.
- Two levels and the server stop: one manager and one roster per level; the roster holds its level weakly; the gates hold ids only. The static listener list holds parts of the mod only.
- Garbage per herd tick: no roster per call, `noteLoaded` makes nothing. One more look-up per member and tick, as the report says.
- `JoinGroup`: the founder's factor goes into the herd; a capacity of 1 starts no herd. `onJoin`: one event each; none for a refused join.
- Large species: `EntityType` width 2.37 for the Brachiosaurus, 1.56 for the next one.
- Names for group 4: they fit `tree1` and what Tasks 18 and 19 have in the worktree now (`DinoGroup`, `BodyGuard`, `HerdMoveControl`). Task 17's part is not in the worktree yet.
- Unit tests: the five kept names, the renamed one and the five new ones exist. All eight GameTests of the task text exist, with the value 4 where a search is refused. `tryAcquire` and `mostGrantedInOneTick` have no reader left.

## Re-review (fix round 1)

Tree: `/tmp/claude-0/s/710832795560/scratchpad/t20/tree2` (frozen), changed lines only. Compiled with `jc.sh`. No GameTest run by the reviewer: the game run and the broken copy are queued at the controller.

- Finding 1: fixed. `FallbackBudget` gives the fallback gate first. In the measured scene the mate that ticks before the stuck member is served at 22 (0 ticks late, was 39), and the stuck member still at 60.
  - Unit test `aLargeMemberInsideItsSixtyTicksHoldsNoMateBack`: passes, and fails with the old order (run: 12 pass, this one fails).
  - GameTest `aBrachiosaurusMemberInsideItsSixtyTicksHoldsNoMateBack`: by reading, the old order fails it at its third ask ("a mate waits for the stuck one in tick 2"). The times fit: refused at 59, served at 60. It has the value 4, a key of its own, and lines in both lists of the worktree.
- Finding 2: fixed. `ArchitectureTest` passes 3 of 3 on the classes of this tree, and its store is unchanged. The walk behaviour comes from the brain list of the animal by its name.
- Finding 6: the comment is right now. Finding 7: done; the three arrays belong to the herd, and the Javadoc tells the caller to copy them. Task 17 must keep the copy.
- Unit tests of the task: 89 of 89 pass.
- Findings 3, 4 and 5 stay as notes for Tasks 14 and 17.

No new finding.
