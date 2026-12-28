# Designs: animal behaviour from Re-Animal

Nine designs from `01_reanimal_ai_core.md` and `02_reanimal_ai_species.md`. The ledger is `21_ledger_reanimal_ai.md`.

**How to read this file**

- Each block that starts with `// file:` is a whole new file. The other code blocks show changes in files that exist.
- All blocks with a `// file:` line were compiled and their tests run in a scratch copy of the mod. The `diff` blocks of A1, A5 and A9 were compiled there too. They leave out the import lines. Nothing ran in the game, and no GameTest ran.
- The new classes close no new package cycle (`ArchitectureTest`). So the package `ai` holds only classes that know no dinosaur.
- Vanilla calls were read in the 26.2 sources, and SmartBrainLib 2.0.3 in the classes of its jar.
- "Model numbers" come from the clip and model files of the mod: the lowest front point of the head, with straight lines between keyframes, times the render scale of the species. The game curves some keyframes, so a tick can be off by one or two.
- Package names are those of the checked-in backlog.
- No design needs a new clip, a new library or new art.

| Design | What the player gets | Package |
| --- | --- | --- |
| A1 | A steak behind a fence starves nobody | A repair of its own, before F2.13 |
| A2 | The mouth meets the food | F2.13 |
| A3 | Animals stand in the shallows on calm days | Idea, none |
| A4 | Where each attack clip hits (measured table, no code) | F2.5, F2.7 |
| A5 | A meal lasts as long as its clip | F2.5 and F2.13 |
| A6 | Two animals meet, call and answer | F2.18, F2.22 |
| A7 | Young cross deep water on a parent's back | Idea, none |
| A8 | Parrots sit on a calm giant | Idea, none |
| A9 | Wet animals shake themselves | F2.3, F2.14 |

Build A1 and A5 first. They repair what a player sees today. A3, A7 and A8 are ideas and stand in no package.

---

## A1. Food out of reach starves nobody

**What the player sees.** A steak lies behind a fence. The hungry raptor walks to the fence, stands there for 5 seconds, and turns to its feeder or its hunt. It does not eat the steak through the fence. It tries the steak again after 30 seconds. When you fill the feeder during its hunt, it leaves the hunt and comes to the feeder.

**What it is, and what it is not.** F2.13 has the full rule: a ring of 64 failed goals, a delay that doubles, and a change map that wakes a waiting animal when a gate opens. That package is some way off, and the fault is in the game now. This is the small repair for today's code, for items and feeders only. It does not notice an opened gate: the animal comes back at the end of the 30 seconds. F2.13 replaces all of it.

- **Package:** a repair of its own, before F2.13. **Rows:** RA80, RB59, RA96, RB84, RA116 (their wait after a failed try). **Faults:** 1, 2 and 6 of the ledger.
- **State:** two rings and one watch for each kind of walk, per animal, on the server. Not saved: after a load the animal tries again, so `DinosaurFieldsTest` gets a `notSaved` row for each new field. Nothing is sent.
- **Steps**
  1. An item counts as in reach only when no fence, wall or full block lies between it and the body. `FoodWay` tests this for feeders and carcasses already; now `Eat` asks it too.
  2. While an animal wants to walk to food, `WalkTry` keeps the shortest distance so far.
  3. The walk has failed after 100 ticks without a gain of 1 block when there is no way or the walk has ended, and after 400 ticks while the animal still walks. Ticks in which its path search waits for a place in the budget, or in which it drinks, eats, rests or fights, do not count.
  4. The goal goes into `SkippedGoals` for 600 ticks. The sensors leave it out, so the next food takes its place. Only the walk to this goal ends, and not one to water or to another feeder.
  5. When the animal finds a feeder with its food and an open hatch, its search for prey and its chase end (D979). An animal with an aggression gene of +50 % or more hunts on. A fight that is no hunt goes on.
- **Start values:** skip 600 ticks (the failed-target ring of F2.13). 400 ticks (`EatCarcass.WALK_LIMIT_TICKS`). 100 ticks and 1 block are guesses. Ring of 16.
- **Config:** `needs.food_item.skip_ticks` 600, `needs.food_item.no_way_ticks` 100.
- **Cost (estimated):** for each food item and each feeder in range at most 16 number compares, once in 20 ticks; for an animal with an empty ring none. The item and feeder scans stay as they are. What it saves is path searches: today such an animal asks again without end; with this it asks for 100 ticks, and then not for 600.
- **Limit:** a feeder in a neighbour's pen within 20 blocks also ends a hunt. After 5 seconds at the fence it is on the skip list, and the animal hunts for 30 seconds. Today such an animal never starts a hunt at all. F2.13 answers this with "no way" and no walk (audit 876).
- **GameTests**
  - A steak lies behind a fence, 2 blocks away. The raptor takes it as its wanted item and walks to it. Only then a full feeder is placed. The raptor eats nothing through the fence, the steak gets on its skip list, and it eats at the feeder within 300 ticks. The test asserts the four steps in this order.
  - A raptor chases a cow. The feeder is filled 100 ticks after the chase began: the raptor drops the cow and eats at the feeder. One with an aggression gene of +50 % goes on.
  - Two feeders, the near one in a closed pen: the animal eats at the far one.
  - A raptor walks to water while a steak that it cannot reach fails: the walk to the water goes on.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/SkippedGoals.java
package net.dumbcode.projectnublar.entity.dinosaur.ai;

/**
 * The goals that one animal could not reach a short time ago. In game a hungry animal leaves a
 * steak behind a fence alone for a while, and goes to its feeder or hunts instead.
 *
 * <p>A goal is a number: an entity id, or a block position as {@code BlockPos.asLong} gives it. Use
 * one object for each kind, because the two number ranges overlap. When the ring is full the oldest
 * goal makes room. Not saved: after a load an animal tries again. One object per animal, server
 * thread only.
 *
 * <p>Cost: a look-up compares at most {@code capacity} numbers and allocates nothing.
 */
public final class SkippedGoals {
    /** How long an animal leaves a goal alone after a walk that failed (start value of F2.13). */
    public static final int SKIP_TICKS = 600;

    private final long[] goals;
    private final long[] endTimes;

    private int size;
    private int next;

    /**
     * Creates an empty ring.
     *
     * @param capacity how many goals it holds, 1 or more
     */
    public SkippedGoals(int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("capacity must be 1 or more, was " + capacity);
        }
        this.goals = new long[capacity];
        this.endTimes = new long[capacity];
    }

    /**
     * Leaves a goal out until a game time. A goal that is in the ring already gets the new time.
     *
     * @param goal the goal
     * @param endTime the game time at which the animal may try it again
     */
    public void skip(long goal, long endTime) {
        int slot = this.slotOf(goal);
        if (slot < 0) {
            slot = this.next;
            this.next = (this.next + 1) % this.goals.length;
            this.size = Math.min(this.size + 1, this.goals.length);
        }
        this.goals[slot] = goal;
        this.endTimes[slot] = endTime;
    }

    /** Returns whether the animal leaves this goal out at the game time {@code now}. */
    public boolean isSkipped(long goal, long now) {
        int slot = this.slotOf(goal);
        return slot >= 0 && now < this.endTimes[slot];
    }

    private int slotOf(long goal) {
        for (int slot = 0; slot < this.size; slot++) {
            if (this.goals[slot] == goal) {
                return slot;
            }
        }
        return -1;
    }
}
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/WalkTry.java
package net.dumbcode.projectnublar.entity.dinosaur.ai;

/**
 * Watches one walk of an animal to a goal and tells when it has failed: the animal came no nearer
 * for a time. That time is short when there is no way or the walk has ended, and long when the
 * animal still walks, because a herd mate may stand in the way for a moment.
 *
 * <p>A way round a wall can lead away from the goal first. So a walk that goes on has the long
 * time. One object per behaviour of one animal, server thread only. It allocates nothing.
 */
public final class WalkTry {
    /** A walk that got this much nearer goes on, in blocks (start value). */
    static final double GAIN_BLOCKS = 1.0;

    /** An animal with no way to its goal gives up after this time without a gain (start value). */
    static final int NO_WAY_TICKS = 100;

    /** The same for an animal that has a way; as long as the walk to a carcass may last. */
    static final int HELD_TICKS = 400;

    /** After a pause this long the walk counts as a new one. */
    static final int PAUSE_TICKS = 40;

    private boolean isStarted;
    private long goal;
    private double bestBlocks;
    private long bestTime;
    private long lastTime;

    /**
     * Notes where the animal is now and returns whether its walk to the goal has failed. Call it in
     * each tick in which the animal wants to walk to the goal, and not while it eats there.
     *
     * @param goal the goal, a number as in {@link SkippedGoals}
     * @param distanceBlocks how far the goal is from the animal, in blocks
     * @param hasNoWay whether the last path search found no way to the goal, or the walk has ended
     * @param now the game time
     */
    public boolean hasFailed(long goal, double distanceBlocks, boolean hasNoWay, long now) {
        boolean isNew =
                !this.isStarted || goal != this.goal || now - this.lastTime > PAUSE_TICKS;
        this.lastTime = now;
        if (isNew || distanceBlocks <= this.bestBlocks - GAIN_BLOCKS) {
            this.isStarted = true;
            this.goal = goal;
            this.bestBlocks = distanceBlocks;
            this.bestTime = now;
            return false;
        }
        return now - this.bestTime >= (hasNoWay ? NO_WAY_TICKS : HELD_TICKS);
    }
}
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/task/FoodWalk.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.WalkTry;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;

/**
 * The walk of one animal to its food, as {@link WalkTry} watches it. One object per behaviour of
 * one animal, server thread only. It allocates nothing.
 */
final class FoodWalk {
    private final WalkTry walk = new WalkTry();

    /**
     * Notes where the animal is now and returns whether its walk has failed. Call it in each tick
     * in which the animal wants to walk to the food and is not in reach of it. A tick in which it
     * waits for its turn to search, or in which it drinks, eats, rests or fights, does not count.
     *
     * @param animal the animal
     * @param food the food, a number as in {@code SkippedGoals}
     * @param place where the food is
     */
    boolean hasFailed(Dinosaur animal, long food, Vec3 place) {
        if (SearchControl.isRefused(animal) || !animal.isIdle()) {
            return false;
        }
        // The walk to a steak that lies close behind a fence ends beside it, with no failed search.
        boolean hasNoWay =
                animal.getNavigation().isDone()
                        || BrainUtil.hasMemory(
                                animal, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);
        return this.walk.hasFailed(
                food,
                Math.sqrt(animal.distanceToSqr(place)),
                hasNoWay,
                animal.level().getGameTime());
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/entity/dinosaur/ai/SkippedGoalsTest.java
package net.dumbcode.projectnublar.entity.dinosaur.ai;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The goals that an animal leaves out for a time. */
class SkippedGoalsTest {
    @Test
    void aGoalIsLeftOutUntilItsTime() {
        SkippedGoals goals = new SkippedGoals(4);
        goals.skip(7, 600);

        assertTrue(goals.isSkipped(7, 599));
        assertFalse(goals.isSkipped(7, 600));
        assertFalse(goals.isSkipped(8, 0), "a goal that never failed");
    }

    @Test
    void theOldestGoalMakesRoom() {
        SkippedGoals goals = new SkippedGoals(2);
        goals.skip(1, 600);
        goals.skip(2, 600);
        goals.skip(3, 600);

        assertFalse(goals.isSkipped(1, 0));
        assertTrue(goals.isSkipped(2, 0));
        assertTrue(goals.isSkipped(3, 0));
    }

    @Test
    void aSecondFailureOfOneGoalTakesNoSecondPlace() {
        SkippedGoals goals = new SkippedGoals(2);
        goals.skip(1, 600);
        goals.skip(1, 900);
        goals.skip(2, 600);

        assertTrue(goals.isSkipped(1, 899));
        assertTrue(goals.isSkipped(2, 599));
    }

    @Test
    void anEmptyRingSkipsNothing() {
        SkippedGoals goals = new SkippedGoals(2);
        assertFalse(goals.isSkipped(0, -1), "0 is a goal like any other");
    }

    @Test
    void aRingWithNoRoomIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> new SkippedGoals(0));
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/entity/dinosaur/ai/WalkTryTest.java
package net.dumbcode.projectnublar.entity.dinosaur.ai;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** When the walk of an animal to its food has failed. */
class WalkTryTest {
    private static final long STEAK = 12;

    /** The last tick before an animal with no way gives up. */
    private static final int LAST_TICK = WalkTry.NO_WAY_TICKS - 1;

    @Test
    void anAnimalAtAWallWithNoWayGivesUp() {
        WalkTry walk = new WalkTry();
        standStill(walk, STEAK, 0, true, WalkTry.NO_WAY_TICKS);
        assertTrue(walk.hasFailed(STEAK, 5, true, WalkTry.NO_WAY_TICKS));
    }

    @Test
    void anAnimalThatGetsNearerGoesOn() {
        WalkTry walk = new WalkTry();
        // A slow giant: 0.02 blocks per tick, 1 block in 50 ticks.
        for (int tick = 0; tick < 500; tick++) {
            assertFalse(walk.hasFailed(STEAK, 20 - 0.02 * tick, true, tick), "tick " + tick);
        }
    }

    @Test
    void anAnimalWithAWayWaitsLongerForAMateInFrontOfIt() {
        WalkTry walk = new WalkTry();
        standStill(walk, STEAK, 0, false, WalkTry.HELD_TICKS);
        assertTrue(walk.hasFailed(STEAK, 5, false, WalkTry.HELD_TICKS));
    }

    @Test
    void anotherSteakHasItsOwnTime() {
        WalkTry walk = new WalkTry();
        standStill(walk, STEAK, 0, true, WalkTry.NO_WAY_TICKS);

        long next = WalkTry.NO_WAY_TICKS;
        standStill(walk, STEAK + 1, next, true, WalkTry.NO_WAY_TICKS);
        assertTrue(walk.hasFailed(STEAK + 1, 5, true, next + WalkTry.NO_WAY_TICKS));
    }

    @Test
    void afterALongPauseTheTimeStartsAgain() {
        WalkTry walk = new WalkTry();
        standStill(walk, STEAK, 0, true, WalkTry.NO_WAY_TICKS);

        long later = LAST_TICK + WalkTry.PAUSE_TICKS + 1;
        standStill(walk, STEAK, later, true, WalkTry.NO_WAY_TICKS);
        assertTrue(walk.hasFailed(STEAK, 5, true, later + WalkTry.NO_WAY_TICKS));
    }

    @Test
    void aShortPauseDoesNotStartItAgain() {
        WalkTry walk = new WalkTry();
        standStill(walk, STEAK, 0, true, WalkTry.NO_WAY_TICKS);
        assertTrue(walk.hasFailed(STEAK, 5, true, LAST_TICK + WalkTry.PAUSE_TICKS));
    }

    /** The animal stands 5 blocks from its goal for some ticks, and its walk has not failed. */
    private static void standStill(
            WalkTry walk, long goal, long from, boolean hasNoWay, int ticks) {
        for (long now = from; now < from + ticks; now++) {
            assertFalse(walk.hasFailed(goal, 5, hasNoWay, now), "tick " + now);
        }
    }
}
```

**Where it is called.** `Eat.inReach`, `SetWalkTargetToFoodItem`, `WalkToNearestFeeder`, `NearestFeederSensor` and `Dinosaur`. `Dinosaur.canTargetFoodItem` is the one test that the sensor, the walk and the hunt all ask.

```diff
// Eat.java
 
-    /** Whether the animal's body is in eating reach of the item ({@link #REACH_SQR}). */
+    /**
+     * Whether the animal's body is in eating reach of the item ({@link #REACH_SQR}), with nothing
+     * between them that holds the food back ({@link FoodWay}).
+     */
     public static boolean inReach(Dinosaur dinosaur, ItemEntity item) {
-        return dinosaur.bodyBoxInWorld().distanceToSqr(item.position()) <= REACH_SQR;
+        return dinosaur.bodyBoxInWorld().distanceToSqr(item.position()) <= REACH_SQR
+                && FoodWay.isFreeToBody(dinosaur, item);
     }
```

```diff
// SetWalkTargetToFoodItem.java
     protected ItemEntity target = null;
+    /** The walk that this behaviour set last. */
+    private @Nullable WalkTarget walk;
+    private final FoodWalk foodWalk = new FoodWalk();
     @Override
...
         // An alone lab hatchling does not leave its home for food.
-        return this.target != null && LabHatchling.mayGoTo(entity, this.target.getX(), this.target.getZ());
+        if (this.target == null || !LabHatchling.mayGoTo(entity, this.target.getX(), this.target.getZ())) {
+            return false;
+        }
+        // The behaviour starts again in each tick, so this runs once per tick of the walk.
+        if (Eat.inReach(entity, this.target)
+                || !this.foodWalk.hasFailed(entity, this.target.getId(), this.target.position())) {
+            return true;
+        }
+        this.giveUp(level, entity);
+        return false;
+    }
+
+    /** Leaves the item alone for a while. Only the walk to this item ends. */
+    private void giveUp(ServerLevel level, E entity) {
+        entity.skippedItems().skip(this.target.getId(), level.getGameTime() + SkippedGoals.SKIP_TICKS);
+        BrainUtil.clearMemory(entity, MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM);
+        if (this.walk != null && BrainUtil.getMemory(entity, MemoryModuleType.WALK_TARGET) == this.walk) {
+            BrainUtil.clearMemory(entity, MemoryModuleType.WALK_TARGET);
+        }
     }
...
     protected void start(E entity) {
-        BrainUtil.setMemory(entity, MemoryModuleType.WALK_TARGET, new WalkTarget(this.target, this.speedMod.apply(entity, this.target.blockPosition()), this.closeEnoughDist.apply(entity, this.target.blockPosition())));
+        this.walk = new WalkTarget(this.target, this.speedMod.apply(entity, this.target.blockPosition()), this.closeEnoughDist.apply(entity, this.target.blockPosition()));
+        BrainUtil.setMemory(entity, MemoryModuleType.WALK_TARGET, this.walk);
         NeedWalkNavigation.name(entity, this.target.blockPosition());
```

```diff
// WalkToNearestFeeder.java
     private int stillTicks;
+    private final FoodWalk foodWalk = new FoodWalk();
 
...
         }
+        if (this.foodWalk.hasFailed(entity, this.target.asLong(), Vec3.atCenterOf(this.target))) {
+            entity.skippedFeeders().skip(
+                    this.target.asLong(), entity.level().getGameTime() + SkippedGoals.SKIP_TICKS);
+            // Its own walk, or shouldKeepRunning had ended this behaviour. Without it the behaviour ends.
+            BrainUtil.clearMemory(entity, MemoryModuleType.WALK_TARGET);
+        }
     }
```

```diff
// NearestFeederSensor.java
                 pos -> LabHatchling.mayGoTo(entity, pos.getX() + 0.5D, pos.getZ() + 0.5D)
-                        && level.getBlockEntity(pos) instanceof DinosaurFeederBlockEntity feeder && !feeder.isEmpty());
+                        && level.getBlockEntity(pos) instanceof DinosaurFeederBlockEntity feeder && feeder.holdsFoodFor(entity)
+                        && !entity.skippedFeeders().isSkipped(pos.asLong(), level.getGameTime()));
         BrainUtil.setOrClearMemory(entity, MemoryModuleTypeInit.HAS_FOUND_FEEDER.get(), nearestFeeder);
+        // An open hatch: food that shows. A feeder with a shut one ends no hunt.
+        if (nearestFeeder != null
+                && level.getBlockEntity(nearestFeeder) instanceof DinosaurFeederBlockEntity feeder
+                && feeder.shouldDisplayFood) {
+            entity.leaveHuntForFeeder();
+        }
     }
```

```diff
// Dinosaur.java
     /**
+     * Server: the animal found an open feeder with its food, so it ends its search for prey and its
+     * chase (D979). One with an aggression gene of +50 % or more hunts on. A fight that is no hunt
+     * goes on too.
+     */
+    public void leaveHuntForFeeder() {
+        if (this.geneFactors().factor(GeneInit.AGGRESSION.get()) >= BOLD_HUNTER_FACTOR) {
+            return;
+        }
+        BrainUtil.clearMemory(this, MemoryModuleTypeInit.HUNTING.get());
+        if (this.huntTarget != null && this.getTarget() == this.huntTarget) {
+            BrainUtil.setTargetOfEntity(this, null);
+        }
+    }
+
+    /**
      * Server: the hunt is over when its prey is no longer the attack target. The walk to that prey ends with it: the
...
 
+    /** Returns the food on the ground that this animal could not reach a short time ago, by entity id. */
+    public SkippedGoals skippedItems() {
+        return this.skippedItems;
+    }
+
+    /** Returns the feeders that this animal could not reach a short time ago, by block position. */
+    public SkippedGoals skippedFeeders() {
+        return this.skippedFeeders;
+    }
+
     public boolean canTargetFoodItem(ItemEntity target) {
...
         }
+        if (this.skippedItems.isSkipped(target.getId(), this.level().getGameTime())) {
+            return false;
+        }
         return this.isInDiet(target.getItem());
...
     }
+    /** An aggression gene of +50 %: from here an animal hunts also beside a full feeder. */
+    private static final double BOLD_HUNTER_FACTOR = 1.5;
+
+    /** The most goals of one kind that an animal leaves out at a time (start value). */
+    private static final int SKIPPED_GOALS = 16;
+
+    private final SkippedGoals skippedItems = new SkippedGoals(SKIPPED_GOALS);
+    private final SkippedGoals skippedFeeders = new SkippedGoals(SKIPPED_GOALS);
     private int flinchAnimTicks;
```

---

## A2. The mouth meets the food

**What the player sees.** A Brachiosaurus stops a neck length from the pond, and its mouth goes into the water. A Tyrannosaurus does not stand on its steak. Around one feeder the animals stand on all sides that have room.

**Why it beats the plan.** F2.13 says "a stand point from which its mouth reaches" and "up to 6 goals in one path search" (audit 377). It has no numbers and no way to make the 6 goals. Here are both. The Re-Animal giraffe looks only at one layer of leaves and asks for one path per leaf; this asks for one path in all.

- **Package:** F2.13, with the neck layer of F2.11 for the last gap. **Rows:** RB35, RB36, RA116. **Fault:** 5 of the ledger.
- **What F2.13 owns already:** the 6 goals in one search (audit 377), the spots and claims at a feeder (`FeedingSpots`), the shore, the clear way of head and neck (audit 470), the turn to the water and the last slide. This gives them the numbers and the places. It is no second search.
- **State:** none. The numbers are species data.
- **Steps**
  1. Find the food (as today).
  2. Ask `standCells` for up to 6 places. For each candidate its `StandTest` asks what F2.13 asks of a feeding spot: ground and room (`BodyFit.canStand`), no claim, and food at a height that `meets` takes. When the nearest place of a side is blocked, the next one on that side takes its turn.
  3. Give the places to one `createPath(Set, 0)`.
  4. At the end of the path test the real place: a wide body can stop up to half its columns before the goal, and a path can end short of it. The animal turns to the food and slides the last bit. When `meets` still fails, the walk has failed and the food goes on the skip list.
  5. The bite asks the same test again.
- **One rule for all three:** the choice of the place, the arrival and the bite all ask `meets`. So the fixed distances of today go: `EatFromMeatFeeder.inReach` and `isBeside`, `Eat.REACH_SQR` and `Drink.REACH_SQR`. An animal that wades or swims still drinks where it is (`Drink.waterAround`).
- **Formula:** a place counts when |distance − ahead| ≤ slack. From each sixth of the circle the place nearest to the animal is taken. For the path goals the slack is at least half a block, because a goal is a whole block column. Without that a hatchling Velociraptor, whose mouth is 0.13 blocks ahead, found no place at all. The last slide of F2.13 (0.35 blocks) must then reach up to 0.45 blocks for such a small animal.

| Species (adult) | Eat, blocks ahead | Drink, blocks ahead | Where the drink starts today |
| --- | --- | --- | --- |
| Brachiosaurus | 6.1 at 10 blocks up (`eatingtall2`, ticks 70 to 80) | 8.2 (both models) | 2.2 |
| Tyrannosaurus | 3.9 | 3.5 | 2.2 |
| Dilophosaurus | 3.1 | 2.8 | 2.2 |
| Triceratops | 2.7 | 2.9 | 2.2 |
| Gallimimus | no eat clip; 2.3 | 2.3 | 2.2 |
| Velociraptor | 1.3 | 1.6 | 2.2 |

These are model numbers for an adult; `scaled` gives those of a growing animal. Slack 0.75 is a guess, about half a block of path error and a little neck.

`eatingtall2` is an action of its own, "browse high", with its own times: the clip has 130 ticks, and the mouth is at the leaves from 70 to 80. The meal of A5 plays `eat1`.

- **Species data:** `body.meal_reach`: `{"eat_ahead", "drink_ahead", "slack", "low", "high"}`, for an adult, times the size ratio.
- **Cost (estimated):** one pass over the square round the food, about 80 (Tyrannosaurus) to 320 (Brachiosaurus) distance compares. The `StandTest`, which reads blocks, runs only for places at the right distance: at most about 35 and 80. A search runs once per meal.
- **GameTests:** a Brachiosaurus at a pond 3 blocks wide: at the touch tick of its drink the lowest point of its head is over water. The same with a hatchling. A pond with a wall on the near side: the animal goes to the nearest free place on that side or another one, and drinks.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/HeadReach.java
package net.dumbcode.projectnublar.entity.dinosaur.ai;

import java.util.Arrays;

/**
 * Where the mouth of an animal lands when it eats or drinks, and the places where it can stand so
 * that the mouth meets the food. In game a Brachiosaurus stops a neck length from the pond, and its
 * mouth goes into the water and not into the far bank.
 *
 * <p>The clip of a meal puts the mouth at one place in front of the feet. The neck code layer
 * closes a small gap, so the food may be a little nearer or farther. All lengths are in blocks.
 * Immutable and free of the game, so a test needs no world.
 *
 * @param aheadBlocks how far in front of the feet the mouth lands
 * @param slackBlocks how far off the food may be, nearer or farther
 * @param lowBlocks the lowest place of the food, up from the feet; it may be negative
 * @param highBlocks the highest place of the food, up from the feet
 */
public record HeadReach(
        double aheadBlocks, double slackBlocks, double lowBlocks, double highBlocks) {
    /** The most places that {@link #standCells} gives: one for each sixth of the circle. */
    public static final int MAX_CELLS = 6;

    /** The numbers of one place in the result of {@link #standCells}: its x and its z. */
    public static final int NUMBERS_PER_CELL = 2;

    /** Vanilla puts the middle of a body half a block in for each block column of its width. */
    private static final double HALF_CELL = 0.5;

    private static final double FULL_CIRCLE = 2 * Math.PI;

    /** Tells whether an animal can stand at a place. */
    @FunctionalInterface
    public interface StandTest {
        /**
         * Returns whether the animal can stand there: ground, room for the body, no claim of
         * another animal, and food at a height that {@link HeadReach#meets} takes.
         *
         * @param x the corner cell of the body, as {@code z}
         * @param z the corner cell of the body
         */
        boolean canStand(int x, int z);
    }

    /** Checks the ranges. */
    public HeadReach {
        if (!(aheadBlocks > 0) || !(slackBlocks > 0) || !(lowBlocks <= highBlocks)) {
            throw new IllegalArgumentException(
                    "bad reach: ahead " + aheadBlocks + ", slack " + slackBlocks + ", height "
                            + lowBlocks + " to " + highBlocks);
        }
    }

    /**
     * Returns the reach of a smaller or larger animal of the species.
     *
     * @param sizeRatio its size against the adult of the file, above 0
     */
    public HeadReach scaled(double sizeRatio) {
        return new HeadReach(
                this.aheadBlocks * sizeRatio,
                this.slackBlocks * sizeRatio,
                this.lowBlocks * sizeRatio,
                this.highBlocks * sizeRatio);
    }

    /**
     * Returns whether the mouth meets food when the animal faces it.
     *
     * @param distanceBlocks how far the food is from the feet, on the level
     * @param heightBlocks how far the food is above the feet; negative below them
     */
    public boolean meets(double distanceBlocks, double heightBlocks) {
        return Math.abs(distanceBlocks - this.aheadBlocks) <= this.slackBlocks
                && heightBlocks >= this.lowBlocks
                && heightBlocks <= this.highBlocks;
    }

    /**
     * Finds the path goals from which the mouth meets the food: in each sixth of the circle round
     * it the nearest one to the animal on which it can stand. One path search takes them all.
     *
     * <p>A path goal is a whole block column, so for a small animal it can be up to half a block
     * off. The last slide of the walk closes that gap, and {@link #meets} tells whether it did.
     *
     * <p>A path goal of a wide body is its corner cell, not its middle, as in vanilla's {@code
     * Path.getEntityPosAtNode}.
     *
     * @param foodX the middle of the food, as {@code foodZ}
     * @param foodZ the middle of the food
     * @param fromX where the animal is, as {@code fromZ}
     * @param fromZ where the animal is
     * @param bodyCells the block columns that the body covers on one side, 1 or more
     * @param standTest asked only for places at the right distance
     * @param cells takes the x and the z of each place; {@value #MAX_CELLS} times
     *     {@value #NUMBERS_PER_CELL} numbers long, or longer
     * @return the number of places
     */
    public int standCells(
            double foodX,
            double foodZ,
            double fromX,
            double fromZ,
            int bodyCells,
            StandTest standTest,
            int[] cells) {
        double slack = Math.max(this.slackBlocks, HALF_CELL);
        double near = Math.max(0, this.aheadBlocks - slack);
        double far = this.aheadBlocks + slack;
        double middle = bodyCells * HALF_CELL;
        int maxX = (int) Math.floor(foodX + far - middle);
        int maxZ = (int) Math.floor(foodZ + far - middle);
        double[] bestWay = new double[MAX_CELLS];
        Arrays.fill(bestWay, Double.POSITIVE_INFINITY);

        for (int x = (int) Math.ceil(foodX - far - middle); x <= maxX; x++) {
            for (int z = (int) Math.ceil(foodZ - far - middle); z <= maxZ; z++) {
                double bodyX = x + middle;
                double bodyZ = z + middle;
                double gapSqr = lengthSqr(bodyX - foodX, bodyZ - foodZ);
                if (gapSqr < near * near || gapSqr > far * far) {
                    continue;
                }
                int sector = sectorOf(bodyX - foodX, bodyZ - foodZ);
                double way = lengthSqr(bodyX - fromX, bodyZ - fromZ);
                if (way < bestWay[sector] && standTest.canStand(x, z)) {
                    bestWay[sector] = way;
                    cells[sector * NUMBERS_PER_CELL] = x;
                    cells[sector * NUMBERS_PER_CELL + 1] = z;
                }
            }
        }
        return closeGaps(bestWay, cells);
    }

    /** Moves the places that were found to the front. */
    private static int closeGaps(double[] bestWay, int[] cells) {
        int count = 0;
        for (int sector = 0; sector < MAX_CELLS; sector++) {
            if (bestWay[sector] < Double.POSITIVE_INFINITY) {
                cells[count * NUMBERS_PER_CELL] = cells[sector * NUMBERS_PER_CELL];
                cells[count * NUMBERS_PER_CELL + 1] = cells[sector * NUMBERS_PER_CELL + 1];
                count++;
            }
        }
        return count;
    }

    private static double lengthSqr(double x, double z) {
        return x * x + z * z;
    }

    private static int sectorOf(double x, double z) {
        double turn = Math.atan2(z, x) / FULL_CIRCLE;
        return Math.floorMod((int) Math.floor(turn * MAX_CELLS), MAX_CELLS);
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/entity/dinosaur/ai/HeadReachTest.java
package net.dumbcode.projectnublar.entity.dinosaur.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import net.dumbcode.projectnublar.entity.dinosaur.ai.HeadReach.StandTest;
import org.junit.jupiter.api.Test;

/** Where an animal stands so that its mouth meets its food. */
class HeadReachTest {
    private static final HeadReach TYRANNOSAURUS = new HeadReach(3.5, 0.75, -1, 1);
    private static final HeadReach BRACHIOSAURUS = new HeadReach(8.2, 0.75, -1, 1);
    private static final HeadReach VELOCIRAPTOR = new HeadReach(1.6, 0.75, -1, 1);

    private static final StandTest FLAT_LAND = (x, z) -> true;

    @Test
    void theMouthMeetsFoodAtOneDistanceAndNotAtTheFeet() {
        assertTrue(BRACHIOSAURUS.meets(8, 0));
        assertFalse(BRACHIOSAURUS.meets(2.24, 0), "where a drink starts today");
        assertFalse(BRACHIOSAURUS.meets(8, 3), "too high");
    }

    @Test
    void aYoungAnimalStandsNearer() {
        HeadReach young = BRACHIOSAURUS.scaled(0.25);
        assertTrue(young.meets(2.0, 0));
        assertFalse(young.meets(8, 0));
    }

    @Test
    void eachPlaceLetsTheMouthReachAndTheyStandAllRound() {
        int[] cells = newCells();
        int bodyCells = 2;
        int count =
                TYRANNOSAURUS.standCells(0.5, 0.5, 20.5, 0.5, bodyCells, FLAT_LAND, cells);

        assertEquals(HeadReach.MAX_CELLS, count);
        Set<Integer> sixths = new HashSet<>();
        for (int place = 0; place < count; place++) {
            double x = cells[2 * place] + 0.5 * bodyCells - 0.5;
            double z = cells[2 * place + 1] + 0.5 * bodyCells - 0.5;
            assertTrue(TYRANNOSAURUS.meets(Math.hypot(x, z), 0), "place " + place);
            sixths.add((int) Math.floor((Math.toDegrees(Math.atan2(z, x)) + 360) % 360 / 60));
        }
        assertEquals(HeadReach.MAX_CELLS, sixths.size(), "one place in each sixth of the circle");
    }

    @Test
    void onePlaceIsOnTheSideOfTheAnimal() {
        assertEquals(4, farthestEast(FLAT_LAND), "the farthest cell that still reaches");
    }

    /** A rock lies on the nearest place, so the next one on the same side takes its turn. */
    @Test
    void aBlockedPlaceGivesWayToTheNextOneOnItsSide() {
        assertEquals(3, farthestEast((x, z) -> x < 4));
    }

    @Test
    void withNoRoomAtAllThereIsNoPlace() {
        int[] cells = newCells();
        assertEquals(
                0, TYRANNOSAURUS.standCells(0.5, 0.5, 9.5, 0.5, 2, (x, z) -> false, cells));
    }

    /** At its hatch a Velociraptor has 8 % of its adult size: its mouth is 0.13 blocks ahead. */
    @Test
    void anAnimalOfEachSizeFindsAPlace() {
        for (double size = 0.08; size <= 1; size += 0.01) {
            int count =
                    VELOCIRAPTOR
                            .scaled(size)
                            .standCells(0.5, 0.5, 9.5, 3.5, 1, FLAT_LAND, newCells());
            assertTrue(count > 0, "no place at size " + size);
        }
    }

    @Test
    void placesWorkOnBothSidesOfTheWorldCentre() {
        int[] here = newCells();
        int[] there = newCells();
        int count = TYRANNOSAURUS.standCells(0.5, 0.5, 9.5, 3.5, 2, FLAT_LAND, here);
        int shifted =
                TYRANNOSAURUS.standCells(-99.5, -99.5, -90.5, -96.5, 2, FLAT_LAND, there);

        assertEquals(HeadReach.MAX_CELLS, count);
        assertEquals(count, shifted);
        for (int number = 0; number < 2 * count; number++) {
            assertEquals(here[number] - 100, there[number], "number " + number);
        }
    }

    @Test
    void aReachWithNoSlackIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> new HeadReach(3, 0, 0, 1));
    }

    /** The largest x of the places for an animal that comes from the east. */
    private static int farthestEast(StandTest standTest) {
        int[] cells = newCells();
        int count = TYRANNOSAURUS.standCells(0.5, 0.5, 20.5, 0.5, 1, standTest, cells);
        int farthest = Integer.MIN_VALUE;
        for (int place = 0; place < count; place++) {
            farthest = Math.max(farthest, cells[2 * place]);
        }
        return farthest;
    }

    private static int[] newCells() {
        return new int[HeadReach.MAX_CELLS * HeadReach.NUMBERS_PER_CELL];
    }
}
```

**Where it is called.** `SetWalkTargetToWaterSource.start`, `WalkToNearestFeeder.start` (in place of `standingSpot`) and the diet-block search of F2.13. `SeekBank.findWayToFarBank` shows how the mod gives a set of goals to `createPath`. `Drink.inReach`, `Eat.inReach` and `EatFromMeatFeeder.inReach` become `reach.meets(distance, foodY - feetY)` and keep the `FoodWay` test.

---

## A3. Animals stand in the shallows on calm days

An idea, in no package.

**Open faults (Codex, confirmed):**

- `behaviour.wade_weight` is not read, so a Velociraptor bathes too.
- The start test leaves out two rules of the stroll beside it: `BRAIN_OVERRIDE` and `YoungGuard.mayStrollTo` for the goal. Take the gates of `SetRandomWalkTarget` and keep only the choice of the place here.
- An animal that loses its walk while it wades counts as arrived, wherever it is.
- An animal that is pushed out of the water keeps "bathing" on dry ground until its time is over. Test the water and the needs again in each tick.
- The first GameTest can fail by chance (24 random columns, one look in 400 to 800 ticks), and the second one passes when no look finds anything. Give the behaviour fixed columns in the test.

**What the player sees.** On a calm day a Triceratops leaves its grazing place, wades knee-deep into the pond, stands there for 10 to 30 seconds, looks round and comes out. A park pond is a place to watch animals and not only a drink.

**What it is not.** No splashing, no swimming, no lying in the water: no clip shows that.

**Why it beats the plan.** The plan uses water for a drink and as something to cross. The spec says that a Dilophosaurus "still waits by water", and no package builds it. The Re-Animal animals look for water up to the height of their own body; here the limit is the share of the body in which our animal wades (`wade_share`), so it never starts to swim.

- **Package:** none yet; it would fit the idle pool of F2.3. Drips and rings come with F2.14. **Rows:** RA32 to RA35, RB107.
- **State:** the time of the next look and the goal, on the server, not saved, not sent.
- **Steps:** every 400 to 800 ticks a calm animal on land looks at 24 random columns within 12 blocks. It takes the best water by `dislike`. It walks there with deep water closed (`SearchControl.setJourneyLimits`). It stays 200 to 600 ticks. A need, a threat, a fight or another walk ends the bath.
- **Formula:** share = depth ÷ swim depth. Allowed 0.2 to 0.7. dislike = distance + 12 × |share − 0.45|.
- **Start values:** wait 400 to 800 ticks from Re-Animal. The rest are guesses.
- **Species data:** `behaviour.wade_weight` (0 = never): Triceratops 1, Brachiosaurus 1, Dilophosaurus 2, Tyrannosaurus 0.5, Gallimimus 0.5, Velociraptor 0. A one-block pond is too deep for a Velociraptor.
- **Cost at 100 animals:** one look of 24 columns in 6 ticks on average, about 100 block reads each. At most one path for each look.
- **GameTests:** a Triceratops beside a pond 1 block deep stands in it within 1,000 ticks and does not swim. With a channel 3 blocks deep before the shallows it does not go.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/ShallowsRule.java
package net.dumbcode.projectnublar.entity.dinosaur.ai;

/**
 * Which water an animal likes to stand in, and when it goes there. In game a Triceratops wades
 * knee-deep into a pond on a calm day, stands there for a while and comes out again.
 *
 * <p>The depth is a share of the depth at which the animal begins to swim, so a hatchling takes a
 * puddle and a Brachiosaurus the edge of a lake. Pure functions that allocate nothing.
 */
public final class ShallowsRule {
    /** Less water than this is a wet floor and no bath; a share of the swim depth. */
    static final double LEAST_SHARE = 0.2;

    /** Deeper than this the next wave or step makes it swim; a share of the swim depth. */
    static final double MOST_SHARE = 0.7;

    /** The depth that it likes best; a share of the swim depth. */
    static final double BEST_SHARE = 0.45;

    /** How many blocks farther an animal walks for the depth that it likes best. */
    private static final double DEPTH_WORTH_BLOCKS = 12;

    /** The answer for water in which the animal does not stand. */
    public static final double REFUSED = Double.POSITIVE_INFINITY;

    private ShallowsRule() {
        throw new AssertionError("No ShallowsRule instances");
    }

    /**
     * Returns how much an animal dislikes a place in the water. It takes the place with the lowest
     * number.
     *
     * @param depthBlocks the depth of the water there
     * @param swimDepthBlocks the depth above which the animal swims, above 0
     * @param distanceBlocks how far the place is
     * @return the number, 0 or more, or {@link #REFUSED}
     */
    public static double dislike(
            double depthBlocks, double swimDepthBlocks, double distanceBlocks) {
        double share = depthBlocks / swimDepthBlocks;
        if (!(share >= LEAST_SHARE) || share > MOST_SHARE) {
            return REFUSED;
        }
        return distanceBlocks + DEPTH_WORTH_BLOCKS * Math.abs(share - BEST_SHARE);
    }

    /**
     * Returns a time between two limits.
     *
     * @param leastTicks the shortest time
     * @param mostTicks the longest time, not below {@code leastTicks}
     * @param roll a random number, 0 or more and less than 1
     */
    public static int ticksBetween(int leastTicks, int mostTicks, double roll) {
        return leastTicks + (int) (roll * (mostTicks - leastTicks + 1));
    }
}
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/task/WadeInShallows.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import java.util.Set;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion;
import net.dumbcode.projectnublar.entity.dinosaur.BodyMass;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ThinCover;
import net.dumbcode.projectnublar.entity.dinosaur.WaterProbe;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.ShallowsRule;
import net.dumbcode.projectnublar.entity.dinosaur.ai.WaterSpots;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.level.levelgen.Heightmap;
import net.tslat.smartbrainlib.api.core.behaviour.base.ExtendedBehaviour;
import net.tslat.smartbrainlib.library.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * A calm animal walks into shallow water near it, stands there for a while and goes on with its day
 * ({@link ShallowsRule}). It stands with its own idle clips, and it never swims for this: the way
 * is closed for deep water.
 *
 * <p>Cost: an animal looks once in 400 to 800 ticks at {@value #SAMPLES} block columns under the
 * open sky, in loaded land only. A look asks at most one path.
 *
 * @param <E> the animal
 */
public final class WadeInShallows<E extends Dinosaur> extends ExtendedBehaviour<E> {
    private static final MemoryTest MEMORY_REQUIREMENTS =
            MemoryTest.builder(2)
                    .noMemory(MemoryModuleType.WALK_TARGET)
                    .noMemory(MemoryModuleType.ATTACK_TARGET);

    /** The columns of one look. */
    private static final int SAMPLES = 24;

    /** How far an adult looks, in blocks (start value). */
    private static final int RADIUS_BLOCKS = 12;

    private static final int LEAST_WAIT_TICKS = 400;
    private static final int MOST_WAIT_TICKS = 800;

    private static final int LEAST_STAY_TICKS = 200;
    private static final int MOST_STAY_TICKS = 600;

    /** A walk that takes longer has failed. */
    private static final int WALK_TICKS = 400;

    private static final float SPEED = 1;

    private long nextLookTime;
    private @Nullable BlockPos goal;
    private @Nullable WalkTarget walk;
    private boolean isThere;
    private long endTime;

    /** Creates the behaviour of one animal. */
    public WadeInShallows() {
        this.noTimeout();
    }

    @Override
    public Set<MemoryCondition<?, ?>> getMemoryRequirements() {
        return MEMORY_REQUIREMENTS;
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, E animal) {
        long now = level.getGameTime();
        if (now < this.nextLookTime) {
            return false;
        }
        boolean isFirst = this.nextLookTime == 0;
        this.nextLookTime =
                now
                        + ShallowsRule.ticksBetween(
                                LEAST_WAIT_TICKS, MOST_WAIT_TICKS, animal.getRandom().nextDouble());
        // The first look waits, so that a herd that loads together does not look together.
        if (isFirst || animal.waterMode() != WaterMotion.Mode.LAND || animal.isWaterTired()) {
            return false;
        }
        this.goal = findPlace(level, animal);
        return this.goal != null;
    }

    private static @Nullable BlockPos findPlace(ServerLevel level, Dinosaur animal) {
        RandomSource random = animal.getRandom();
        double height = BodyMass.heightBlocks(animal);
        double swimDepth =
                WaterMotion.swimEntryDepth(BodyMass.profile(animal).wadeShare(), height);
        BlockPos.MutableBlockPos cell = new BlockPos.MutableBlockPos();
        BlockPos best = null;
        double least = ShallowsRule.REFUSED;

        for (int sample = 0; sample < SAMPLES; sample++) {
            int x = animal.getBlockX() + random.nextInt(2 * RADIUS_BLOCKS + 1) - RADIUS_BLOCKS;
            int z = animal.getBlockZ() + random.nextInt(2 * RADIUS_BLOCKS + 1) - RADIUS_BLOCKS;
            // An unloaded column has no water and no height.
            if (!level.isLoaded(cell.set(x, animal.getBlockY(), z))) {
                continue;
            }
            cell.setY(level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1);
            if (!WaterSpots.isWater(level.getBlockState(cell))) {
                continue;
            }
            WaterMotion.Column water =
                    WaterProbe.probe(
                            level, cell, swimDepth, height, ThinCover.readAsAir(animal));
            if (water.surface() != WaterMotion.Surface.OPEN || water.deep()) {
                continue;
            }
            double distance = Math.sqrt(cell.distSqr(animal.blockPosition()));
            double dislike = ShallowsRule.dislike(water.depth(), swimDepth, distance);
            if (dislike < least) {
                least = dislike;
                best = new BlockPos(x, Mth.floor(water.surfaceY() - water.depth()), z);
            }
        }
        return best;
    }

    @Override
    protected void start(E animal) {
        this.isThere = false;
        this.endTime = animal.level().getGameTime() + WALK_TICKS;
        SearchControl search = SearchControl.of(animal);
        if (search != null) {
            search.setJourneyLimits(this.goal, search.jumpRiseBlocks(), false);
        }
        this.walk = new WalkTarget(this.goal, SPEED, 0);
        BrainUtil.setMemory(animal, MemoryModuleType.WALK_TARGET, this.walk);
    }

    /** A need, a fight or another walk ends the bath. */
    @Override
    protected boolean shouldKeepRunning(E animal) {
        WalkTarget now = BrainUtil.getMemory(animal, MemoryModuleType.WALK_TARGET);
        boolean isUndisturbed =
                now == null ? this.isThere || isInWater(animal) : !this.isThere && now == this.walk;
        return isUndisturbed
                && animal.isIdle()
                && animal.waterMode() != WaterMotion.Mode.SWIM
                && !BrainUtil.hasMemory(animal, MemoryModuleType.ATTACK_TARGET)
                && animal.level().getGameTime() < this.endTime;
    }

    @Override
    protected void tick(E animal) {
        if (this.isThere
                || BrainUtil.hasMemory(animal, MemoryModuleType.WALK_TARGET)
                || !isInWater(animal)) {
            return;
        }
        this.isThere = true;
        this.endTime =
                animal.level().getGameTime()
                        + ShallowsRule.ticksBetween(
                                LEAST_STAY_TICKS, MOST_STAY_TICKS, animal.getRandom().nextDouble());
    }

    private static boolean isInWater(Dinosaur animal) {
        return animal.waterMode() == WaterMotion.Mode.WADE;
    }

    @Override
    protected void stop(E animal) {
        SearchControl search = SearchControl.of(animal);
        if (search != null) {
            search.clearJourneyLimits();
        }
        if (this.walk != null
                && BrainUtil.getMemory(animal, MemoryModuleType.WALK_TARGET) == this.walk) {
            BrainUtil.clearMemory(animal, MemoryModuleType.WALK_TARGET);
        }
        this.walk = null;
        this.goal = null;
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/entity/dinosaur/ai/ShallowsRuleTest.java
package net.dumbcode.projectnublar.entity.dinosaur.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The water that an animal likes to stand in. */
class ShallowsRuleTest {
    /** An adult Triceratops swims in water deeper than about 1.65 blocks. */
    private static final double SWIM_DEPTH = 1.65;

    @Test
    void aPondOfOneBlockIsGoodAndALakeOfTwoIsNot() {
        assertTrue(ShallowsRule.dislike(0.89, SWIM_DEPTH, 5) < ShallowsRule.REFUSED);
        assertEquals(ShallowsRule.REFUSED, ShallowsRule.dislike(1.89, SWIM_DEPTH, 5));
        assertEquals(ShallowsRule.REFUSED, ShallowsRule.dislike(0.1, SWIM_DEPTH, 5));
    }

    @Test
    void ofTwoPlacesItTakesTheNearOne() {
        assertTrue(
                ShallowsRule.dislike(0.8, SWIM_DEPTH, 4)
                        < ShallowsRule.dislike(0.8, SWIM_DEPTH, 9));
    }

    @Test
    void forABetterDepthItWalksSomeBlocksMore() {
        double best = ShallowsRule.BEST_SHARE * SWIM_DEPTH;
        double edge = ShallowsRule.LEAST_SHARE * SWIM_DEPTH + 0.01;
        assertTrue(
                ShallowsRule.dislike(best, SWIM_DEPTH, 6)
                        < ShallowsRule.dislike(edge, SWIM_DEPTH, 4));
        assertTrue(
                ShallowsRule.dislike(best, SWIM_DEPTH, 9)
                        > ShallowsRule.dislike(edge, SWIM_DEPTH, 4));
    }

    @Test
    void anAnimalWithNoSizeYetTakesNoWater() {
        assertEquals(ShallowsRule.REFUSED, ShallowsRule.dislike(0.5, Double.NaN, 1));
    }

    @Test
    void theRollCoversBothLimits() {
        assertEquals(400, ShallowsRule.ticksBetween(400, 800, 0));
        assertEquals(800, ShallowsRule.ticksBetween(400, 800, 0.999_999));
    }
}
```

**Where it is called.** `Dinosaur.getIdleBehaviours`, before `new SetRandomWalkTarget` (line 3033), for an animal with no herd. In F2.3 it becomes one act of the idle pool, and the leader of a herd may take a pond as its grazing place.

```java
new WadeInShallows<Dinosaur>()
        .startCondition(dinosaur -> dinosaur.isIdle() && !dinosaur.hasGroup()
                && dinosaur.youngGuard().mayStroll() && !dinosaur.companion.walksToRest()),
```

---

## A4. Where each attack clip hits: measured numbers for F2.5 and F2.7

**What the player sees.** Stand behind a Brachiosaurus or at its right flank, and the tail comes. Stand at its front feet, and it stamps. In front its neck swings. A keeper can learn where it is safe.

**What the plan has.** The choice of an attack that fits (audit 53), a hit area for each attack from the path of the striking bone (D991) and the test of that area at the hit tick (F2.7). So this needs no code of its own. What is new is the measured table: it says what the bake should find.

- **Package:** F2.5 and F2.7, as a check of the baked markers and areas. **Rows:** RB46, RB18, RA54.
- Bearings are from the heading of the body: 90 is to the right, 180 behind. Gaps are the free space between the two bodies.
- **The plan's tick is the marker** (audit 201: where a bite or a stomp ends its fast move, and where a sweep crosses the middle of its path). The last column says what the clip shows round that tick, measured with straight lines between the keyframes. The recovery is that of audit 360: 6 ticks after the hit of a bite, 16 after a tail whip or a stomp. It does not follow from the length of the clip.

| Species and clip | Where it hits | Marker of the plan | Gap, blocks | Clip ticks | Measured |
| --- | --- | --- | --- | --- | --- |
| Brachiosaurus `tailwhip` | 80 to 200 degrees: right flank and behind. The tail goes to the right side only | 27 | 0 to 4.5 | 50 | The tip is fast from 24 to 30, fastest at 28, and farthest to the right at 29 |
| Brachiosaurus `Stomp` | −60 to 60, round each front foot | 40 | 0 to 1 | 60 | Both front feet go up. The right one lands at 40, the left one at 42 |
| Brachiosaurus `Neck Attack2` | −20 to 20, head low | by eye; proposal 21 | 2 to 6 | 46 | The head slides along the ground from 13 and thrusts forward and up from 20 to 25 |
| Brachiosaurus `attack1` | −30 to 45, a sweep from right to left | 40 | 1 to 5 | 75; 54 on the Sorna model | The sweep runs from 37 to 44 and crosses the middle at 40, on both models |
| Tyrannosaurus `attack2` | −45 to 45, bites down to 0.5 blocks: for small targets | 25 | 0 to 2 | 58 | The head goes down from 20 to 26 and is lowest at 28 |
| Velociraptor `attack1` | −45 to 45, head low | 14 | 0 to 1 | 30 | The head is fast from 12 to 14 |
| Gallimimus `attack1`, a peck | −30 to 30 | 7 | 0 to 1 | 21 | Fast at 6 and 7 |
| Gallimimus `attack2`, a kick to the front | −30 to 30 | 12 | 0 to 1.5 | 17 | The foot is farthest ahead at 10, 1.8 blocks up, and strikes down at 11 and 12 |
| Dilophosaurus `attack1` | −45 to 45 | 7 | 0 to 1 | 19 | Fast at 6 and 7 |

The ticks of Tyrannosaurus `attack1` and Triceratops `attack1` and `attack2` are not measured: those clips use formulas. The bake takes the clip length from the model that the animal draws, as `attack1` of the Brachiosaurus shows.

**Three things for the bake**

- **The shortest warning.** From the start of an attack to its hit there are at least 10 ticks, blend included (audit 869). The peck of the Gallimimus and the bite of the Dilophosaurus hit at tick 7. The blend is 2 ticks long, and GeckoLib counts it as 3 (`DinoAnimator.REACTION_TRANSITION_TICKS`), so these two come to 9 or 10. Give their blend 3 ticks or more.
- **The stomp.** Each front foot has its own landing tick and its own area. The test of F2.7 "misses beside the other foot" fits a clip that lands one foot; here the other foot lands 2 ticks later and hits too.
- **The kick.** Look at tick 10 against 12 in the bake: at 12 the foot is down to 0.4 blocks.

**A conflict in the plan.** The clip `tailwhip` goes to the right side only. F2.7 has the test "a tail whip hits a target behind and one at each side". With this clip the left side cannot be hit. The lead's answer (2026-12-28): the test names the right side and behind, and the artist is asked for a swing to the left. With that clip both sides are dangerous.

---

## A5. A meal lasts as long as its clip

**What the player sees.** The Brachiosaurus lowers its neck, drinks while its mouth is at the water and lifts its neck again. The food goes when the mouth touches it, one piece for each bite, so two animals at a feeder both get their share. A hit before the bite saves the steak.

**What the plan has.** F2.5 bakes clip lengths and markers, F2.3 puts each delayed act on the first tick at or after its time (audit 246), and F2.13 has "one serving for each bite" and a drink that refills bit by bit (audit 855). This is one small base class for all three meals that does so, and the table of touch ticks. It works before F2.5 is built. Then the markers replace the table.

- **Package:** F2.5 (markers, pose) and F2.13 (servings). **Rows:** RB181, RB182, RB40, RB41, RB84, RB85, RB177, RA69. **Faults:** 3 and 4.
- **State:** the start time of the meal, on the server, not saved. The clip flag is sent as today.
- **Steps**
  1. The start of the meal starts the clip. The time is that of the level, so an animal whose brain runs less often does not chew longer.
  2. At the touch tick the animal tests again: is the food still there, in its diet and in reach, and is it hungry? Then it takes one piece from the world and gets the hunger. Else it gets nothing.
  3. At the end of the clip it goes on when it wants more and food is left, else the meal ends with the head up.
- **A drink** gives water in each tick with the mouth at the water, and never while the head goes down. A drink that is cut short keeps what it gave. Start value: one round fills an empty bar (258 ticks at the water for a Brachiosaurus, 78 for a Tyrannosaurus). The old full refill at the end of the 100 ticks goes.
- **What ends it at once:** a hit of 5 % of the full health or more (audit 100), an attack target, a charge or a leap (G1 and G2), and for a drink water that is gone. The sleep of a dart (C2) stops each running behaviour by its own stop, the meal too. F2.18 adds its flight.
- **The head after a broken meal.** Today the clip blends out in 5 ticks, which is a jump for a neck of 11 blocks. So here a full animal plays its clip to the end. F2.5 holds the length of a blend in the pose state. With it, a full or frightened animal lifts its head early, as audit 855 wants. Start values for that blend, both guesses: 0.6 blocks per tick, at most 20 ticks. That is 19 ticks for a Brachiosaurus and 6 for a Tyrannosaurus.
- **A player who comes in the middle of a meal** sees the clip from its first frame, because the flag holds no start time. The food still goes at the right tick. The pose state of F2.5 repairs that too (audit 12).
- **Meals take longer at a feeder.** Raw beef is worth 5 points. A Tyrannosaurus that eats from 75 % to above 90 % needs 4 pieces, so 4 rounds or 30 seconds; from 20 % it needs 15 pieces and 112 seconds. Today it empties the slot in one second. The food values are those of F2.13.

| Drink clip | Length, ticks | Mouth at the water, ticks | Today it is cut at |
| --- | --- | --- | --- |
| Brachiosaurus | 415 | 81 to 338 | 100, mouth in the water |
| Tyrannosaurus | 200 | 38 to 115 | 100, mouth in the water |
| Triceratops | 142 | 14 to 82 | 100, head up |
| Velociraptor | 132 | 28 to 104 | 100, mouth in the water |
| Gallimimus | 100 | 21 to 74 | 100, right |
| Dilophosaurus | 80 | 14 to 49 | 100, in the second round, mouth just down again |

"At the water" means that the lowest point of the head is at most 6 model pixels above the ground. Between the first and the last of these ticks an animal can lift its head for a moment to swallow; the Tyrannosaurus does.

- **One clip for each meal:** the client picks `drink` or `Drinking2`, `eat1` or `eat2` by chance today (`DinoAnimator.pickAction`). Until F2.5 it plays the first name only, because the server knows only that one.
- **Cost (estimated):** a few compares and one memory look-up per tick of a meal. The tests of the food run only when a serving is due.
- **A longer drink in a herd:** a Brachiosaurus holds its place at the water for 21 seconds. `HerdNeeds` waits for the drinkers already.
- **GameTests:** two raptors and one steak: one bites, the other gets no hunger. A steak behind a gate that shuts after the start: no bite. A raptor hit for 5 % of its health before tick 8: the steak lies there whole. A Tyrannosaurus at a feeder with 3 steaks: one goes at each touch tick. A Brachiosaurus that is hit in the middle of its drink keeps about half of the refill. When the water is taken away, the refill stops.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/MealClock.java
package net.dumbcode.projectnublar.entity.dinosaur.ai;

/**
 * The course of a meal or a drink along its clip. In game the food goes when the mouth touches it,
 * and the animal lifts its head before it turns or walks away.
 *
 * <p>A clip lowers the head, keeps the mouth at the food for a time and lifts the head again. An
 * animal that wants more plays the clip again. The numbers of a clip come from its file. Immutable
 * and free of the game.
 *
 * @param clipTicks the length of the clip, in ticks
 * @param touchTick the first tick at which the animal gets a serving, 1 or more
 * @param liftTick the first tick after it at which the animal gets none
 */
public record MealClock(int clipTicks, int touchTick, int liftTick) {
    /** Checks the order of the ticks. */
    public MealClock {
        if (touchTick < 1 || liftTick <= touchTick || clipTicks <= liftTick) {
            throw new IllegalArgumentException(
                    "bad meal clip: touch " + touchTick + ", lift " + liftTick + ", length "
                            + clipTicks);
        }
    }

    /**
     * Returns the clock of a clip with one bite: one serving in the tick in which the mouth touches
     * the food. A drink has one in each tick with the mouth at the water.
     *
     * @param clipTicks the length of the clip
     * @param touchTick the tick of the bite, 1 or more
     */
    public static MealClock ofBite(int clipTicks, int touchTick) {
        return new MealClock(clipTicks, touchTick, touchTick + 1);
    }

    /** Returns the servings of one round of the clip. */
    public int servingsPerRound() {
        return this.liftTick - this.touchTick;
    }

    /**
     * Returns the servings that came due since the start. The caller compares it with the servings
     * that it has seen, so an animal whose brain skips ticks still gets each one, and none twice.
     *
     * @param ticks the ticks since the start of the meal, 0 or more
     */
    public int servingsUntil(int ticks) {
        int ofThisRound = ticks % this.clipTicks - this.touchTick + 1;
        return this.roundsUntil(ticks) * this.servingsPerRound()
                + Math.clamp(ofThisRound, 0, this.servingsPerRound());
    }

    /**
     * Returns how often the clip has played to its end, with the head up again.
     *
     * @param ticks the ticks since the start of the meal, 0 or more
     */
    public int roundsUntil(int ticks) {
        return ticks / this.clipTicks;
    }
}
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/task/MealClips.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import java.util.Map;
import net.dumbcode.projectnublar.entity.dinosaur.ai.MealClock;

/**
 * When the mouth of each model is at its food or its water, measured on the clips {@code eat1} and
 * {@code drink} of the mod. The mouth is there while the lowest point of the head is at most 6
 * model pixels above the ground. A head that never comes so low counts from its own lowest place.
 * The {@code eat1} of the Brachiosaurus browses, so its bite is where the snout is farthest ahead.
 *
 * <p>These numbers go when the clips carry markers of their own (F2.5). A clip that changes fails
 * {@code MealClipsTest}, so it is measured again.
 */
public final class MealClips {
    /** The meal of a model with no eat clip, such as the Gallimimus: one bite in three seconds. */
    private static final MealClock NO_EAT_CLIP = MealClock.ofBite(60, 15);

    /** The drink of a model that is not in the table, which are all models of the mod today. */
    private static final MealClock UNMEASURED_DRINK = new MealClock(100, 20, 75);

    private static final Map<String, MealClock> DRINK =
            Map.of(
                    "brachiosaurus", new MealClock(415, 81, 339),
                    "brachiosaurus_sorna", new MealClock(415, 77, 344),
                    "dilophosaurus", new MealClock(80, 14, 50),
                    "gallimimus", new MealClock(100, 21, 75),
                    "triceratops", new MealClock(142, 14, 83),
                    "tyrannosaurus_rex", new MealClock(200, 38, 116),
                    "tyrannosaurus_rex_male", new MealClock(200, 37, 118),
                    "velociraptor", new MealClock(132, 28, 105),
                    "velociraptor_sorna", new MealClock(134, 28, 105));

    private static final Map<String, MealClock> EAT =
            Map.of(
                    "brachiosaurus", MealClock.ofBite(137, 46),
                    "brachiosaurus_sorna", MealClock.ofBite(137, 46),
                    "dilophosaurus", MealClock.ofBite(72, 22),
                    "triceratops", MealClock.ofBite(134, 15),
                    "tyrannosaurus_rex", MealClock.ofBite(150, 24),
                    "tyrannosaurus_rex_male", MealClock.ofBite(150, 22),
                    "velociraptor", MealClock.ofBite(80, 8),
                    "velociraptor_sorna", MealClock.ofBite(80, 8));

    private MealClips() {
        throw new AssertionError("No MealClips instances");
    }

    /**
     * Returns the times of a drink.
     *
     * @param model the path of the model that the animal draws, such as {@code triceratops}
     */
    public static MealClock drink(String model) {
        return DRINK.getOrDefault(model, UNMEASURED_DRINK);
    }

    /**
     * Returns the times of a meal.
     *
     * @param model the path of the model that the animal draws
     */
    public static MealClock eat(String model) {
        return EAT.getOrDefault(model, NO_EAT_CLIP);
    }
}
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/task/ClipTimedMeal.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.MealClock;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdMoveControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.MoveOperation;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.tslat.smartbrainlib.api.core.behaviour.base.ExtendedBehaviour;
import net.tslat.smartbrainlib.util.BrainUtil;

/**
 * A meal that lasts as long as its clip ({@link MealClock}). The animal gets its servings while its
 * mouth is at the food, and it ends the meal with its head up. A fight, a charge and a heavy hit end
 * it at once: a hit before the bite saves the steak.
 *
 * <p>The time is that of the level and not a count of the brain's ticks, so a meal of an animal
 * whose brain runs less often is not longer.
 *
 * <p>Cost: a few compares and one memory look-up per tick of a meal.
 *
 * @implSpec {@link #start} calls {@link #clockOf} and then {@link #begin}. {@link #tick} calls
 *     {@link #canServe} and {@link #serve} when servings are due, and {@link #wantsNextRound} at
 *     the end of each round.
 * @param <E> the animal
 */
public abstract class ClipTimedMeal<E extends Dinosaur> extends ExtendedBehaviour<E> {
    /** A hit of this share of the full health ends the meal, as it ends an attack (audit 100). */
    private static final float BREAK_SHARE = 0.05F;

    /** Set by {@link #start}, before any use. */
    private MealClock clock;

    private long startTime;
    private int servings;
    private int rounds;
    private float health;
    private boolean isOver;

    /** Creates the behaviour of one animal. It ends by its clip and has no time limit. */
    protected ClipTimedMeal() {
        this.noTimeout();
    }

    /** Returns the clip times of the model that the animal draws, asked once at each start. */
    protected abstract MealClock clockOf(E animal);

    /** Does what a subclass does at the start of a meal. */
    protected abstract void begin(E animal);

    /**
     * Returns whether the animal still wants a serving, and there is one in its reach. It is asked
     * right before each serving, so two animals never eat the same steak.
     */
    protected abstract boolean canServe(E animal);

    /**
     * Takes a serving from the world and gives it to the animal.
     *
     * @param animal the animal
     * @param servings the servings that came due since the last call: 1, or more for a drink of an
     *     animal whose brain skipped ticks
     */
    protected abstract void serve(E animal, int servings);

    /** Returns whether the clip plays once more. By default: when there is one more serving. */
    protected boolean wantsNextRound(E animal) {
        return this.canServe(animal);
    }

    /** Returns the clip times of the meal that runs. */
    protected final MealClock clock() {
        return this.clock;
    }

    @Override
    protected final void start(E animal) {
        this.clock = this.clockOf(animal);
        this.startTime = animal.level().getGameTime();
        this.servings = 0;
        this.rounds = 0;
        this.health = animal.getHealth();
        this.isOver = false;
        this.begin(animal);
    }

    @Override
    protected final void tick(E animal) {
        if (this.isDisturbed(animal)) {
            this.isOver = true;
            return;
        }
        int ticks = (int) (animal.level().getGameTime() - this.startTime);
        int due = this.clock.servingsUntil(ticks) - this.servings;
        if (due > 0) {
            this.servings += due;
            if (this.canServe(animal)) {
                this.serve(animal, due);
            }
        }
        int roundsNow = this.clock.roundsUntil(ticks);
        if (roundsNow > this.rounds) {
            this.rounds = roundsNow;
            this.isOver = !this.wantsNextRound(animal);
        }
    }

    /** Whether the animal fights or charges now, or was hit hard since the last tick. */
    private boolean isDisturbed(E animal) {
        float lost = this.health - animal.getHealth();
        this.health = animal.getHealth();
        return lost >= animal.getMaxHealth() * BREAK_SHARE
                || BrainUtil.hasMemory(animal, MemoryModuleType.ATTACK_TARGET)
                || animal.getMoveControl() instanceof HerdMoveControl control
                        && control.moveOperation() != MoveOperation.NONE;
    }

    @Override
    protected boolean shouldKeepRunning(E animal) {
        return !this.isOver;
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/entity/dinosaur/ai/MealClockTest.java
package net.dumbcode.projectnublar.entity.dinosaur.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** The course of a meal along its clip. */
class MealClockTest {
    /** The drink of the Brachiosaurus: 20.72 seconds. */
    private static final MealClock DRINK = new MealClock(415, 81, 339);

    /** The meal of the Tyrannosaurus: 7.5 seconds. */
    private static final MealClock MEAL = MealClock.ofBite(150, 24);

    @Test
    void aBiteIsDueInTheTickInWhichTheMouthTouches() {
        assertEquals(0, MEAL.servingsUntil(23));
        assertEquals(1, MEAL.servingsUntil(24));
        assertEquals(1, MEAL.servingsUntil(173), "no second bite before the second touch");
        assertEquals(2, MEAL.servingsUntil(174));
    }

    @Test
    void aDrinkIsDueInEachTickWithTheMouthAtTheWater() {
        assertEquals(0, DRINK.servingsUntil(80), "the neck still comes down");
        assertEquals(1, DRINK.servingsUntil(81));
        assertEquals(258, DRINK.servingsUntil(338), "the last tick at the water");
        assertEquals(258, DRINK.servingsUntil(339), "the neck goes up");
        assertEquals(258, DRINK.servingsUntil(414));
        assertEquals(258, DRINK.servingsPerRound());
        assertEquals(259, DRINK.servingsUntil(415 + 81));
    }

    /** A far animal thinks on every 2nd, 3rd, 7th or 20th tick (audit 246). */
    @Test
    void anAnimalThatThinksLessOftenGetsTheSameServings() {
        for (int step : new int[] {1, 2, 3, 7, 20}) {
            assertEquals(3, servingsInSteps(MEAL, 3 * 150, step), "bites with step " + step);
            assertEquals(258, servingsInSteps(DRINK, 415, step), "drink with step " + step);
        }
    }

    @Test
    void aRoundEndsWithTheClip() {
        assertEquals(0, MEAL.roundsUntil(149));
        assertEquals(1, MEAL.roundsUntil(150));
        assertEquals(3, MEAL.roundsUntil(450));
    }

    @Test
    void ticksOutOfOrderAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> new MealClock(100, 0, 50));
        assertThrows(IllegalArgumentException.class, () -> new MealClock(100, 50, 50));
        assertThrows(IllegalArgumentException.class, () -> new MealClock(100, 60, 100));
    }

    /** The servings that a caller counts as {@code ClipTimedMeal} does, when it asks now and then. */
    private static int servingsInSteps(MealClock clock, int ticks, int step) {
        int seen = 0;
        for (int tick = step; tick < ticks + step; tick += step) {
            int due = clock.servingsUntil(Math.min(tick, ticks)) - seen;
            seen += Math.max(due, 0);
        }
        return seen;
    }
}
```

`ClipHead` reads a clip file and tells where the head is, so that a changed clip fails the test below and is measured again.

```java
// file: common/src/test/java/net/dumbcode/projectnublar/entity/dinosaur/ai/task/ClipHead.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Objects;
import java.util.TreeMap;
import net.minecraft.util.GsonHelper;
import org.joml.Matrix4d;
import org.joml.Vector3d;

/**
 * The head of a shipped model in one of its clips, for a test: where the corners of its cubes are
 * in each tick, in model pixels. It takes straight lines between the keyframes. The game curves
 * some of them, so a tick can be off by one or two.
 */
final class ClipHead {
    private static final String FOLDER = "/assets/projectnublar/geckolib/";
    private static final List<String> HEAD_BONES = List.of("head", "head1");
    private static final int CORNERS = 8;
    private static final double TICKS_PER_SECOND = 20;

    private final Map<String, JsonObject> bones = new HashMap<>();
    private final JsonObject clipBones;

    /** The keyframes of each channel that was read, by {@code bone/channel}: a file is big. */
    private final Map<String, NavigableMap<Double, Vector3d>> channels = new HashMap<>();

    /**
     * Reads a clip.
     *
     * @param model the path of the model, such as {@code triceratops}
     * @param clip the name of the clip
     */
    ClipHead(String model, String clip) throws IOException {
        JsonObject geometry =
                read("models/entity/" + model + ".geo.json")
                        .getAsJsonArray("minecraft:geometry")
                        .get(0)
                        .getAsJsonObject();
        for (JsonElement element : geometry.getAsJsonArray("bones")) {
            JsonObject bone = element.getAsJsonObject();
            this.bones.put(bone.get("name").getAsString(), bone);
        }
        this.clipBones =
                read("animations/entity/" + model + ".animation.json")
                        .getAsJsonObject("animations")
                        .getAsJsonObject(clip)
                        .getAsJsonObject("bones");
    }

    /** Returns how high the lowest point of the head is above the ground in a tick of the clip. */
    double lowest(int tick) {
        return this.corners(tick, Double.POSITIVE_INFINITY, (least, at) -> Math.min(least, at.y));
    }

    /** Returns how far ahead of the feet the foremost point of the head is in a tick. */
    double foremost(int tick) {
        return this.corners(tick, Double.NEGATIVE_INFINITY, (most, at) -> Math.max(most, -at.z));
    }

    /** Folds a corner of a cube into a number. */
    private interface Fold {
        double apply(double soFar, Vector3d corner);
    }

    private double corners(int tick, double start, Fold fold) {
        double result = start;
        for (JsonObject bone : this.bones.values()) {
            if (!bone.has("cubes") || !this.isOfHead(bone)) {
                continue;
            }
            Matrix4d pose = this.poseOf(bone, tick / TICKS_PER_SECOND);
            for (JsonElement element : bone.getAsJsonArray("cubes")) {
                JsonObject cube = element.getAsJsonObject();
                Matrix4d place = new Matrix4d(pose).mul(turnOf(cube, vector(bone, "pivot")));
                Vector3d origin = vector(cube, "origin");
                Vector3d size = vector(cube, "size");
                for (int corner = 0; corner < CORNERS; corner++) {
                    Vector3d at =
                            new Vector3d(corner & 1, corner >> 1 & 1, corner >> 2)
                                    .mul(size)
                                    .add(origin);
                    result = fold.apply(result, place.transformPosition(at));
                }
            }
        }
        return result;
    }

    private boolean isOfHead(JsonObject bone) {
        return HEAD_BONES.contains(bone.get("name").getAsString())
                || this.parentOf(bone) != null && this.isOfHead(this.parentOf(bone));
    }

    private JsonObject parentOf(JsonObject bone) {
        return bone.has("parent") ? this.bones.get(bone.get("parent").getAsString()) : null;
    }

    private Matrix4d poseOf(JsonObject bone, double seconds) {
        JsonObject parent = this.parentOf(bone);
        Matrix4d pose = parent == null ? new Matrix4d() : this.poseOf(parent, seconds);
        String name = bone.get("name").getAsString();
        Vector3d turn = vector(bone, "rotation").add(this.channel(name, "rotation", seconds));
        return pose.translate(this.channel(name, "position", seconds))
                .mul(turned(turn, vector(bone, "pivot")));
    }

    private static Matrix4d turnOf(JsonObject cube, Vector3d bonePivot) {
        Vector3d pivot = cube.has("pivot") ? vector(cube, "pivot") : bonePivot;
        return turned(vector(cube, "rotation"), pivot);
    }

    /** A turn about a pivot, in degrees. Bedrock turns the other way about x and y. */
    private static Matrix4d turned(Vector3d degrees, Vector3d pivot) {
        return new Matrix4d()
                .translate(pivot)
                .rotateZ(Math.toRadians(degrees.z))
                .rotateY(Math.toRadians(-degrees.y))
                .rotateX(Math.toRadians(-degrees.x))
                .translate(-pivot.x, -pivot.y, -pivot.z);
    }

    private Vector3d channel(String bone, String name, double seconds) {
        NavigableMap<Double, Vector3d> keys =
                this.channels.computeIfAbsent(
                        bone + "/" + name, _ -> keysOf(this.clipBones.getAsJsonObject(bone), name));
        Map.Entry<Double, Vector3d> before = keys.floorEntry(seconds);
        Map.Entry<Double, Vector3d> after = keys.ceilingEntry(seconds);
        if (before == null || after == null) {
            return new Vector3d((before == null ? after : before).getValue());
        }
        double span = after.getKey() - before.getKey();
        double share = span == 0 ? 0 : (seconds - before.getKey()) / span;
        return new Vector3d(before.getValue()).lerp(after.getValue(), share);
    }

    /** The keyframes of a channel by their time; one of 0 for a channel that the clip leaves out. */
    private static NavigableMap<Double, Vector3d> keysOf(JsonObject clip, String name) {
        NavigableMap<Double, Vector3d> keys = new TreeMap<>();
        if (clip == null || !clip.has(name)) {
            keys.put(0D, new Vector3d());
            return keys;
        }
        JsonElement channel = clip.get(name);
        if (!channel.isJsonObject() || channel.getAsJsonObject().has("vector")) {
            keys.put(0D, keyOf(channel));
            return keys;
        }
        for (Map.Entry<String, JsonElement> key : channel.getAsJsonObject().entrySet()) {
            keys.put(Double.valueOf(key.getKey()), keyOf(key.getValue()));
        }
        return keys;
    }

    /** A keyframe: a number, three numbers, or an object that holds them. */
    private static Vector3d keyOf(JsonElement key) {
        if (key.isJsonObject()) {
            JsonObject object = key.getAsJsonObject();
            return keyOf(object.has("post") ? object.get("post") : object.get("vector"));
        }
        if (key.isJsonPrimitive()) {
            return new Vector3d(key.getAsDouble());
        }
        return new Vector3d(
                key.getAsJsonArray().get(0).getAsDouble(),
                key.getAsJsonArray().get(1).getAsDouble(),
                key.getAsJsonArray().get(2).getAsDouble());
    }

    private static Vector3d vector(JsonObject object, String name) {
        return object.has(name) ? keyOf(object.get(name)) : new Vector3d();
    }

    private static JsonObject read(String path) throws IOException {
        try (Reader reader =
                new InputStreamReader(
                        Objects.requireNonNull(
                                ClipHead.class.getResourceAsStream(FOLDER + path), path),
                        StandardCharsets.UTF_8)) {
            return GsonHelper.parse(reader);
        }
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/entity/dinosaur/ai/task/MealClipsTest.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.entity.dinosaur.ai.MealClock;
import net.dumbcode.projectnublar.entity.dinosaur.animation.AnimationChoice;
import net.dumbcode.projectnublar.util.DinoAnimationLengths;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** The meal times against the clips in the files of the mod. */
class MealClipsTest {
    /** The mouth is at the food up to this height above its lowest place, in model pixels. */
    private static final double AT_FOOD_PIXELS = 6;

    /** A bite of the high browser is this near to its farthest reach, in model pixels. */
    private static final double AT_LEAVES_PIXELS = 1;

    @BeforeAll
    static void startTheRegistries() {
        TestBootstrap.ensure();
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "brachiosaurus",
                "brachiosaurus_sorna",
                "dilophosaurus",
                "gallimimus",
                "triceratops",
                "tyrannosaurus_rex",
                "tyrannosaurus_rex_male",
                "velociraptor",
                "velociraptor_sorna"
            })
    void aDrinkFillsTheTimeWithTheMouthAtTheWater(String model) throws IOException {
        MealClock clock = MealClips.drink(model);
        assertEquals(lengthOf(model, AnimationChoice.DRINK), clock.clipTicks(), "length");

        ClipHead head = new ClipHead(model, "drink");
        double limit = limitOf(head, clock);
        assertEquals(firstDown(head, clock, limit), clock.touchTick(), "touch");
        assertEquals(lastDown(head, clock, limit) + 1, clock.liftTick(), "lift");
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "dilophosaurus",
                "triceratops",
                "tyrannosaurus_rex",
                "tyrannosaurus_rex_male",
                "velociraptor",
                "velociraptor_sorna"
            })
    void aBiteFallsWhenTheMouthIsDown(String model) throws IOException {
        MealClock clock = MealClips.eat(model);
        assertEquals(lengthOf(model, AnimationChoice.EAT), clock.clipTicks(), "length");

        ClipHead head = new ClipHead(model, "eat1");
        assertEquals(firstDown(head, clock, limitOf(head, clock)), clock.touchTick(), "touch");
    }

    @ParameterizedTest
    @ValueSource(strings = {"brachiosaurus", "brachiosaurus_sorna"})
    void theHighBrowserBitesWhereItReachesFarthest(String model) throws IOException {
        MealClock clock = MealClips.eat(model);
        assertEquals(lengthOf(model, AnimationChoice.EAT), clock.clipTicks(), "length");

        ClipHead head = new ClipHead(model, "eat1");
        double farthest = 0;
        for (int tick = 0; tick < clock.clipTicks(); tick++) {
            farthest = Math.max(farthest, head.foremost(tick));
        }
        assertTrue(
                head.foremost(clock.touchTick()) > farthest - AT_LEAVES_PIXELS,
                "it bites " + head.foremost(clock.touchTick()) + " ahead, not " + farthest);
    }

    private static double limitOf(ClipHead head, MealClock clock) {
        double lowest = Double.POSITIVE_INFINITY;
        for (int tick = 0; tick < clock.clipTicks(); tick++) {
            lowest = Math.min(lowest, head.lowest(tick));
        }
        return Math.max(lowest, 0) + AT_FOOD_PIXELS;
    }

    private static int firstDown(ClipHead head, MealClock clock, double limit) {
        int tick = 0;
        while (tick < clock.clipTicks() && head.lowest(tick) > limit) {
            tick++;
        }
        return tick;
    }

    private static int lastDown(ClipHead head, MealClock clock, double limit) {
        int tick = clock.clipTicks() - 1;
        while (tick > 0 && head.lowest(tick) > limit) {
            tick--;
        }
        return tick;
    }

    /** The first name of each state: {@code eat1} and {@code drink}. */
    private static int lengthOf(String model, AnimationChoice choice) {
        return DinoAnimationLengths.lengthTicks(Constants.modLoc(model), choice, 0);
    }
}
```

**Where it is called.** `Eat`, `EatFromMeatFeeder` and `Drink` extend `ClipTimedMeal` in place of `DelayedBehaviour`. They lose the constructor with the delay, their `start` becomes `begin`, and their `doDelayedAction` becomes `canServe` and `serve`. Their `checkExtraStartConditions` and `stop` stay as they are. The callers are `Dinosaur.getIdleBehaviours` and one GameTest class.

```diff
// Eat.java
 
-public class Eat<E extends Dinosaur> extends DelayedBehaviour<E> {
+public class Eat<E extends Dinosaur> extends ClipTimedMeal<E> {
     private static final MemoryTest MEMORY_REQUIREMENTS =
...
 
-    public Eat(int delayTicks) {
-        super(delayTicks);
-    }
-
     @Override
...
+    @Override
+    protected MealClock clockOf(E dinosaur) {
+        return MealClips.eat(dinosaur.drawnModel().getPath());
+    }
...
     /**
-     * Eats the item: feeds the animal and uses one item up. Nothing happens when a reload took
-     * the diet, or this food out of it, away during the delay.
+     * Whether the item is still there, in the diet and in reach, and the animal is hungry. Another
+     * animal can eat it first, fire can burn it, and a reload can take this food out of the diet.
      */
     @Override
-    protected void doDelayedAction(E dinosaur) {
-        DinoDietData diet = dinosaur.getDinoDiet();
-        if (foodItem == null || diet == null) {
-            return;
-        }
-        ItemStack foodItemstack = foodItem.getItem();
-        //Check to prevent bug where air sometimes ends up in the feed method.
-        if (DinoNeedsUtils.inDiet(diet, foodItemstack.getItem().getDescriptionId())) {
-            DinoNeedsUtils.feed(dinosaur, foodItemstack.getItem().getDescriptionId());
-            foodItemstack.shrink(1);
+    protected boolean canServe(E dinosaur) {
+        return this.foodItem.isAlive()
+                && DinoNeedsUtils.isHungry(dinosaur)
+                && DinoNeedsUtils.inDiet(
+                        dinosaur.getDinoDiet(),
+                        this.foodItem.getItem().getItem().getDescriptionId())
+                && inReach(dinosaur, this.foodItem);
+    }
+
+    /** Eats one item of the stack. The new stack goes to the clients, so the pile gets smaller. */
+    @Override
+    protected void serve(E dinosaur, int servings) {
+        ItemStack left = this.foodItem.getItem().copy();
+        DinoNeedsUtils.feed(dinosaur, left.getItem().getDescriptionId());
+        left.shrink(1);
+        if (left.isEmpty()) {
+            this.foodItem.discard();
+        } else {
+            this.foodItem.setItem(left);
         }
...
     @Override
-    protected void start(E dinosaur) {
+    protected void begin(E dinosaur) {
       BrainUtil.setMemory(dinosaur, MemoryModuleTypeInit.IS_EATING.get(), true);
...
         BrainUtil.clearMemory(dinosaur, MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM);
-        // One run eats one item. A hungry animal goes on with the next one, or looks for more.
+        // One run eats from one stack. A hungry animal goes on with the next one, or looks for more.
         if (DinoNeedsUtils.isHungry(dinosaur)) {
```

```diff
// EatFromMeatFeeder.java
  */
-public class EatFromMeatFeeder<E extends Dinosaur> extends DelayedBehaviour<E> {
+public class EatFromMeatFeeder<E extends Dinosaur> extends ClipTimedMeal<E> {
     private static final MemoryTest MEMORY_REQUIREMENTS =
...
 
-    public EatFromMeatFeeder(int delayTicks) {
-        super(delayTicks);
-    }
-
     @Override
...
 
+    @Override
+    protected MealClock clockOf(E dinosaur) {
+        return MealClips.eat(dinosaur.drawnModel().getPath());
+    }
+
+    /** Whether the feeder is still there with food of the animal, in reach, and the animal is hungry. */
+    @Override
+    protected boolean canServe(E dinosaur) {
+        return !this.feeder.isRemoved()
+                && DinoNeedsUtils.isHungry(dinosaur)
+                && this.feeder.holdsFoodFor(dinosaur)
+                && inReach(dinosaur, this.feeder.getBlockPos());
+    }
+
     /**
-     * Eats from the first feeder slot that holds food in the animal's diet, one item at a time through
-     * {@link DinoNeedsUtils#feed} (as {@code Eat} does with food on the ground), until the animal no longer wants food
-     * (above 90 % hunger, lead 2026-10-27; {@link DinoNeedsUtils#FULL_ABOVE}) or the slot is empty. The diet is keyed by
-     * item description id; the old check looked items up by stack, which never matched, so a feeder visit fed nothing
-     * (the same on 1.20.1).
+     * Eats one item from the first feeder slot that holds food in the animal's diet, so each bite that a player sees
+     * takes one item, and the others at the feeder get their share. The diet is keyed by item description id.
      */
     @Override
-    protected void doDelayedAction(E dinosaur) {
-        DinoDietData dinoDiet = dinosaur.getDinoDiet();
-        if (this.feeder == null || dinoDiet == null) {
-            return;
-        }
-        Map<String, Double> diet = dinoDiet.foodMap();
+    protected void serve(E dinosaur, int servings) {
+        DinoDietData diet = dinosaur.getDinoDiet();
         for (int slot = 0; slot < this.feeder.getContainerSize(); slot++) {
             ItemStack stack = this.feeder.getItem(slot);
-            if (stack.isEmpty() || !diet.containsKey(stack.getItem().getDescriptionId())) {
-                continue;
-            }
             String food = stack.getItem().getDescriptionId();
-            while (!this.feeder.getItem(slot).isEmpty() && DinoNeedsUtils.isHungry(dinosaur)) {
-                float before = DinoNeedsUtils.getCurrentHunger(dinosaur);
-                DinoNeedsUtils.feed(dinosaur, food);
-                this.feeder.removeItem(slot, 1);
-                // feed fills the hunger bar to the animal's own maximum at most. Food that adds nothing ends the meal
-                // here, so the slot is not emptied for nothing.
-                if (DinoNeedsUtils.getCurrentHunger(dinosaur) <= before) {
-                    break;
-                }
+            if (stack.isEmpty() || !DinoNeedsUtils.inDiet(diet, food)) {
+                continue;
             }
+            DinoNeedsUtils.feed(dinosaur, food);
+            this.feeder.removeItem(slot, 1);
             // An emptied feeder stops showing food; otherwise SetHunting keeps waiting for it and the carnivore
...
     @Override
-    protected void start(E dinosaur) {
+    protected void begin(E dinosaur) {
         BrainUtil.clearMemory(dinosaur,MemoryModuleTypeInit.HAS_FOUND_FEEDER.get());
```

```diff
// Drink.java
 
-public class Drink<E extends Dinosaur> extends DelayedBehaviour<E> {
+public class Drink<E extends Dinosaur> extends ClipTimedMeal<E> {
     // The found water is not required: an animal that stands in water needs no search.
...
 
-    public Drink(int delayTicks) {
-        super(delayTicks);
-    }
-
 
...
     /**
-     * Ends the drink at once when its spot is no longer water. This runs before each tick, the one
-     * that fills the thirst bar included, so only water fills it.
+     * Ends the drink at once when its spot is no longer water. This runs before each tick, so only
+     * water fills the thirst bar.
      */
...
     @Override
-    protected void start(E dinosaur) {
+    protected void begin(E dinosaur) {
         BrainUtil.setMemory(dinosaur, MemoryModuleTypeInit.IS_DRINKING.get(), true);
...
     @Override
-    protected void doDelayedAction(E dinosaur) {
-        BrainUtil.clearMemory(dinosaur, MemoryModuleTypeInit.IS_DRINKING.get());
-        DinoNeedsUtils.drink(dinosaur);
-        // Only here: an animal whose drink stops before the bar is full is still thirsty.
-        BrainUtil.clearMemory(dinosaur, MemoryModuleTypeInit.IS_THIRSTY.get());
+    protected MealClock clockOf(E dinosaur) {
+        return MealClips.drink(dinosaur.drawnModel().getPath());
+    }
+
+    @Override
+    protected boolean canServe(E dinosaur) {
+        return !DinoNeedsUtils.isThirstFull(dinosaur);
+    }
+
+    /** One round of the clip fills an empty bar, so a drink that is cut short keeps its share. */
+    @Override
+    protected void serve(E dinosaur, int servings) {
+        float share = (float) servings / this.clock().servingsPerRound();
+        DinoNeedsUtils.drinkAmount(dinosaur, DinoNeedsUtils.getMaxThirst(dinosaur) * share);
+        if (DinoNeedsUtils.isThirstFull(dinosaur)) {
+            // Only here: an animal whose drink stops before the bar is full is still thirsty.
+            BrainUtil.clearMemory(dinosaur, MemoryModuleTypeInit.IS_THIRSTY.get());
+        }
+    }
+
+    /** Not for the few points that the thirst took while the head came up. */
+    @Override
+    protected boolean wantsNextRound(E dinosaur) {
+        return DinoNeedsUtils.isThirsty(dinosaur);
     }
```

```diff
// DinoNeedsUtils.java
     public static void drink(Dinosaur dinosaur){
-        DinoNeedsUtils.setCurrentThirst(dinosaur, getMaxThirst(dinosaur));
-        Integer stored = BrainUtil.getMemory(dinosaur, MemoryModuleTypeInit.DAYS_SINCE_LAST_DRANK.get());
-        BrainUtil.setMemory(dinosaur, MemoryModuleTypeInit.DAYS_SINCE_LAST_DRANK.get(), daysWithoutWater(stored, true));
+        drinkAmount(dinosaur, getMaxThirst(dinosaur));
+    }
+
+    /**
+     * Gives the animal an amount of water: the thirst bar rises to its maximum at most, and the
+     * days without water start again at 0.
+     *
+     * @param animal the animal
+     * @param thirst the thirst points to add, 0 or more
+     */
+    public static void drinkAmount(Dinosaur animal, float thirst) {
+        setCurrentThirst(animal, Math.min(getCurrentThirst(animal) + thirst, getMaxThirst(animal)));
+        Integer stored = BrainUtil.getMemory(animal, MemoryModuleTypeInit.DAYS_SINCE_LAST_DRANK.get());
+        BrainUtil.setMemory(animal, MemoryModuleTypeInit.DAYS_SINCE_LAST_DRANK.get(), daysWithoutWater(stored, true));
     }
```

```diff
// Dinosaur.java
                         // D36: on a journey an animal stops to drink or eat only for that need, when it is critical (HerdNeeds.mayLeaveFor).
-                        new Drink<>(100).startCondition(Dinosaur::mayDrink)
+                        new Drink<>().startCondition(Dinosaur::mayDrink)
                                 .whenStarting(dinosaur -> DinoAnimationUtils.setAnimationState(dinosaur,"drink",true))
                                 .whenStopping(dinosaur ->  DinoAnimationUtils.setAnimationState(dinosaur,"drink",false)),
-                        new EatFromMeatFeeder<>(20).startCondition(Dinosaur::mayEat)
+                        new EatFromMeatFeeder<>().startCondition(Dinosaur::mayEat)
                                 .whenStarting(dinosaur -> DinoAnimationUtils.setAnimationState(dinosaur,"eat",true))
                                 .whenStopping(dinosaur ->  DinoAnimationUtils.setAnimationState(dinosaur,"eat",false)),
-                        new Eat<>(69).startCondition(Dinosaur::mayEat)
+                        new Eat<>().startCondition(Dinosaur::mayEat)
                                 .whenStarting(dinosaur -> DinoAnimationUtils.setAnimationState(dinosaur,"eat",true))
```

```diff
// DinoAnimator.java
 
-    /** A one-shot uses the first available clip. Attack, eat and drink use a random variant. */
+    /** A one-shot, a meal and a drink use the first available clip. An attack uses a random variant. */
     private @Nullable RawAnimation pickAction(AnimationChoice choice) {
...
             }
-            case EAT -> {
-                picks.startEating(random);
-                yield picks.eat();
-            }
-            case DRINK -> {
-                picks.startDrinking(random);
-                yield picks.drink();
-            }
             default -> picks.first(choice);
```

`ModelClips.startEating`, `eat`, `startDrinking` and `drink` then have no caller but `ModelClipsTest`, and go. `HerdGameTests` makes its own `Eat`, and its constant `EAT_DELAY_TICKS` goes with its comment:

```diff
// HerdGameTests.java
         try {
-            started = new Eat<Dinosaur>(EAT_DELAY_TICKS).tryStart(level, animal,
+            started = new Eat<Dinosaur>().tryStart(level, animal,
                     level.getGameTime());
...
         ItemEntity food = helper.spawnItem(Items.WHEAT, SPECIES_POS);
-        Eat<Dinosaur> eat = new Eat<>(EAT_DELAY_TICKS);
-        boolean[] delayEnded = {false};
-        eat.whenActivating(_ -> {
-            delayEnded[0] = true;
-        });
+        Eat<Dinosaur> eat = new Eat<>();
         ServerLevel level = helper.getLevel();
...
                 .thenExecuteAfter(EAT_WATCH_TICKS, () -> {
-                    helper.assertTrue(delayEnded[0], "Eat's delayed action did not run");
+                    helper.assertTrue(eat.getStatus() == Behavior.Status.STOPPED,
+                            "Eat goes on with food that the animal does not eat");
                     helper.assertTrue(food.isAlive() && food.getItem().is(Items.BEEF)
```

Other GameTests that wait for an animal to be full at a feeder may need a longer limit. None of them ran.

---

## A6. Two animals meet, call and answer

**What the player sees.** Two Tyrannosaurus of one pair meet after a day apart. They walk up, stand nose to nose, one gives a low call, the other answers, and both go on. A pair before mating stops on its walk, faces each other and calls. When you hit one, both turn away from the scene in the same moment.

**What it adds.** The plan has several such scenes, each with its own rules: the courtship walk (D861), the greeting with an answer (D1019), the leader contest (D524) and play (D107). Two more come from the lead's answers on herds of 2026-12-27 (`research_notes/Herd and pack behaviour/lead-answers.md`, not in this checkout; read in the notes of the project): the Tyrannosaurus pair that meets again and the two Brachiosaurus herds. One small part runs them all. No animal stands and waits for a partner that has left.

**What it does not decide.** Whether a scene happens is the business of its package. By the lead's answers a Tyrannosaurus pair does not greet at all when it was apart for less than 10 minutes, and else it depends on the time apart, on how well they know each other, on food or mood and on some chance. Two Brachiosaurus herds greet, pass quietly, or the stronger one takes the tree. This part runs only the greeting itself.

- **Package:** F2.18; used again in F2.22. **Rows:** RB24, RB25, RA58.
- **State:** one `PairAct` in the behaviour of the first animal. The second one holds a memory with the id of the first, with an end time, so it is free also when the first one is unloaded. Not saved: a load ends the act.
- **One owner for all scenes.** The leader contest (H6, `38_designs_herbivores.md`) uses the same approach, gap test and cancel, and starts its shove where the others start a clip.
- **Steps:** walk up → turn → first clip → answer → done. Each tick the first animal gives the gap, the worst face angle and "may go on" (both alive, loaded, not hurt since the start, no AVOID, FIGHT or urgent need).
- **Start values**

| Scene | Gap | First clip | Answer | Rounds | Pause |
| --- | --- | --- | --- | --- | --- |
| Tyrannosaurus pair | 1.5 | `call`, 55 ticks | after 30, `speak`, 60 | 1 | 12,000 ticks (10 minutes, lead) |
| Greeting | 3 | the call of the species | after 20 to 40 (D1019) | 1 | 1,200 (plan) |
| Greeting of the Gallimimus | 3 | none, a look of 60 | none | 0 | 1,200 (plan) |
| Courtship stop | 2 | the mating call | after 30 | 2 | in the walk of 1,200 |
| Brachiosaurus herds, the two leaders | 4 | `call`, 81 ticks | after 40, `call`, 81 | 1 | 1,200 |

- The lengths come from `DinoAnimationLengths` for the model that each animal draws, not from this table.
- A Gallimimus only looks (D1019). It has a clip `calling` for the call of its leader, so the scene says that it is silent (`Script.ofLook`), and not the lack of a clip. A silent act gives no cue for a clip or a sound.
- The gaps and the look of 60 ticks are guesses.

- **Cost:** one compare chain per tick for each pair in an act. At 100 animals a handful of acts run at once.
- **GameTests:** two Tyrannosaurus in the act, three times: hit the first, hit the second, take the first out of the world. Each time both have no act memory in the next tick, no clip of the act plays on, and both can walk. Two Gallimimus greet: no call sound and no one-shot.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/social/PairAct.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

/**
 * An act of two animals, run by one of them: they walk up to each other, stand face to face, the
 * first one calls or moves, and the other one answers. In game two Tyrannosaurus that meet again
 * sniff at each other, and a pair calls to and fro before it mates. Two Gallimimus only look at
 * each other.
 *
 * <p>One object runs both animals. So they can never be in different parts of the act, and when one
 * is hurt, scared or gone, both are free in the same tick. The class knows only distances, angles
 * and times: the behaviour that owns it moves the animals and plays the clips. It allocates
 * nothing.
 */
public final class PairAct {
    /** What the two animals do in this tick. */
    public enum Cue {
        /** Each walks to its place in front of the other. */
        WALK,
        /** Both stand and turn to face each other. */
        TURN,
        /** The first animal starts its clip in this tick. The other one watches. */
        FIRST_CLIP,
        /** The other animal starts its answer in this tick. */
        ANSWER_CLIP,
        /** Both stand and look at each other. */
        HOLD,
        /** The act is over, and it went to its end. Free both. */
        DONE,
        /** The act broke off. Free both. */
        BROKEN
    }

    /**
     * The numbers of one kind of act. The scene decides whether the two have a voice in it, and not
     * the clips of their model: a Gallimimus has a call clip and still greets without one (D1019).
     *
     * @param gapBlocks the free space between the two bodies while they face each other
     * @param faceDegrees how exactly each must look at the other
     * @param approachTicks the longest walk to each other
     * @param turnTicks the longest turn; after it they act as they stand
     * @param firstTicks the length of the first clip, or of the look of two that only look
     * @param answerDelayTicks from the start of the first clip to the answer
     * @param answerTicks the length of the answer
     * @param rounds how many times they call and answer; 0 for two that only look at each other
     */
    public record Script(
            double gapBlocks,
            double faceDegrees,
            int approachTicks,
            int turnTicks,
            int firstTicks,
            int answerDelayTicks,
            int answerTicks,
            int rounds) {
        /** Checks the ranges. */
        public Script {
            if (gapBlocks < 0 || firstTicks < 1 || rounds < 0) {
                throw new IllegalArgumentException("bad script of a pair act");
            }
        }

        /**
         * Returns the numbers of an act in which the two only look at each other.
         *
         * @param gapBlocks as in the script
         * @param faceDegrees as in the script
         * @param approachTicks as in the script
         * @param turnTicks as in the script
         * @param lookTicks how long they look, 1 or more
         */
        public static Script ofLook(
                double gapBlocks,
                double faceDegrees,
                int approachTicks,
                int turnTicks,
                int lookTicks) {
            return new Script(
                    gapBlocks, faceDegrees, approachTicks, turnTicks, lookTicks, 0, 0, 0);
        }

        boolean isSilent() {
            return this.rounds == 0;
        }

        int roundTicks() {
            return Math.max(this.firstTicks, this.answerDelayTicks + this.answerTicks);
        }
    }

    /** A pair that stands farther apart than this beyond its place breaks off, in blocks. */
    static final double DRIFT_BLOCKS = 4;

    private enum Phase {
        APPROACH,
        TURN,
        ACT,
        OVER
    }

    private final Script script;
    private Phase phase = Phase.APPROACH;
    private int ticks;
    private int round;

    /** Creates an act that begins with the walk to each other. */
    public PairAct(Script script) {
        this.script = script;
    }

    /**
     * Moves the act on by one tick.
     *
     * @param gapBlocks the free space between the two bodies now
     * @param worstFaceDegrees the larger of the two angles by which they miss each other's look
     * @param mayGoOn whether both live, are loaded, calm and not hurt, and see each other
     * @return what both do in this tick; after {@code DONE} or {@code BROKEN} always {@code BROKEN}
     */
    public Cue tick(double gapBlocks, double worstFaceDegrees, boolean mayGoOn) {
        boolean isTooFar =
                this.phase != Phase.APPROACH
                        && gapBlocks > this.script.gapBlocks() + DRIFT_BLOCKS;
        if (!mayGoOn || isTooFar || this.phase == Phase.OVER) {
            this.phase = Phase.OVER;
            return Cue.BROKEN;
        }

        this.ticks++;
        return switch (this.phase) {
            case APPROACH -> this.approach(gapBlocks);
            case TURN -> this.turn(worstFaceDegrees);
            case ACT, OVER -> this.act();
        };
    }

    /** Returns whether the act has ended, so that both animals are free. */
    public boolean isOver() {
        return this.phase == Phase.OVER;
    }

    private Cue approach(double gapBlocks) {
        if (gapBlocks <= this.script.gapBlocks()) {
            this.enter(Phase.TURN);
            return Cue.TURN;
        }
        if (this.ticks > this.script.approachTicks()) {
            this.phase = Phase.OVER;
            return Cue.BROKEN;
        }
        return Cue.WALK;
    }

    private Cue turn(double worstFaceDegrees) {
        if (worstFaceDegrees > this.script.faceDegrees()
                && this.ticks <= this.script.turnTicks()) {
            return Cue.TURN;
        }
        this.enter(Phase.ACT);
        return this.script.isSilent() ? Cue.HOLD : Cue.FIRST_CLIP;
    }

    /** The first clip starts at tick 0 of a round, which the turn or the round before returned. */
    private Cue act() {
        if (!this.script.isSilent() && this.ticks == this.script.answerDelayTicks()) {
            return Cue.ANSWER_CLIP;
        }
        if (this.ticks < this.script.roundTicks()) {
            return Cue.HOLD;
        }
        this.round++;
        if (this.round < this.script.rounds()) {
            this.ticks = 0;
            return Cue.FIRST_CLIP;
        }
        this.phase = Phase.OVER;
        return Cue.DONE;
    }

    private void enter(Phase next) {
        this.phase = next;
        this.ticks = 0;
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/social/PairActTest.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.PairAct.Cue;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.PairAct.Script;
import org.junit.jupiter.api.Test;

/** The act of two animals that one of them runs. */
class PairActTest {
    /** Two Tyrannosaurus: a {@code call} of 55 ticks, answered after 30 by a {@code speak} of 60. */
    private static final Script MEETING = new Script(1.5, 20, 200, 60, 55, 30, 60, 1);

    @Test
    void theyWalkUpTurnCallAndAnswer() {
        PairAct act = new PairAct(MEETING);
        assertEquals(Cue.WALK, act.tick(6, 90, true));
        assertEquals(Cue.TURN, act.tick(1.4, 90, true));
        assertEquals(Cue.TURN, act.tick(1.4, 50, true));
        assertEquals(Cue.FIRST_CLIP, act.tick(1.4, 15, true));

        for (int tick = 1; tick < 30; tick++) {
            assertEquals(Cue.HOLD, act.tick(1.4, 0, true), "tick " + tick);
        }
        assertEquals(Cue.ANSWER_CLIP, act.tick(1.4, 0, true));
        for (int tick = 31; tick < 90; tick++) {
            assertEquals(Cue.HOLD, act.tick(1.4, 0, true), "tick " + tick);
        }
        assertEquals(Cue.DONE, act.tick(1.4, 0, true));
        assertTrue(act.isOver());
    }

    @Test
    void aHitOnOneFreesBothInTheSameTick() {
        PairAct act = inTheAct();
        assertEquals(Cue.BROKEN, act.tick(1.4, 0, false));
        assertTrue(act.isOver());
        assertEquals(Cue.BROKEN, act.tick(1.4, 0, true), "it does not start again");
    }

    @Test
    void aPartnerThatIsPushedAwayEndsTheAct() {
        PairAct act = inTheAct();
        assertEquals(Cue.HOLD, act.tick(5, 0, true), "a small push");
        assertEquals(Cue.BROKEN, act.tick(5.6, 0, true));
    }

    @Test
    void aWalkThatDoesNotArriveEnds() {
        PairAct act = new PairAct(MEETING);
        for (int tick = 0; tick < 200; tick++) {
            assertEquals(Cue.WALK, act.tick(10, 0, true), "tick " + tick);
        }
        assertEquals(Cue.BROKEN, act.tick(10, 0, true));
    }

    @Test
    void inTightGroundTheyActAsTheyStand() {
        PairAct act = new PairAct(MEETING);
        assertEquals(Cue.TURN, act.tick(1, 170, true));
        for (int tick = 1; tick <= 60; tick++) {
            assertEquals(Cue.TURN, act.tick(1, 170, true), "tick " + tick);
        }
        assertEquals(Cue.FIRST_CLIP, act.tick(1, 170, true));
    }

    @Test
    void twoGallimimusLookAtEachOtherAndNeitherCalls() {
        PairAct act = new PairAct(Script.ofLook(3, 20, 200, 60, 40));
        assertEquals(Cue.TURN, act.tick(3, 90, true));
        for (int tick = 0; tick < 40; tick++) {
            assertEquals(Cue.HOLD, act.tick(3, 0, true), "tick " + tick);
        }
        assertEquals(Cue.DONE, act.tick(3, 0, true));
    }

    @Test
    void aPairInCourtshipCallsAndAnswersTwice() {
        PairAct act = new PairAct(new Script(1, 20, 200, 60, 10, 5, 10, 2));
        act.tick(1, 0, true);
        int calls = 0;
        int answers = 0;
        Cue cue = Cue.HOLD;
        for (int tick = 0; tick < 100 && cue != Cue.DONE; tick++) {
            cue = act.tick(1, 0, true);
            calls += cue == Cue.FIRST_CLIP ? 1 : 0;
            answers += cue == Cue.ANSWER_CLIP ? 1 : 0;
        }
        assertEquals(Cue.DONE, cue);
        assertEquals(2, calls);
        assertEquals(2, answers);
    }

    private static PairAct inTheAct() {
        PairAct act = new PairAct(MEETING);
        act.tick(1.4, 0, true);
        assertEquals(Cue.FIRST_CLIP, act.tick(1.4, 0, true));
        return act;
    }
}
```

**Where it is called.** A new behaviour in the SOCIAL rung of F2.18 and in the D861 walk of F2.22. `WALK` sets a walk target for each of the two, `TURN` and `HOLD` set the look target, `FIRST_CLIP` and `ANSWER_CLIP` start the clip and the sound. `DONE` and `BROKEN` clear the memory of both, and the walk targets that the act set.

---

## A7. Young cross deep water on a parent's back

An idea, in no package.

**Open faults (Codex, confirmed):**

- Each dinosaur under a young counts as its carrier (`adultUnder`). Another way to ride, or a load, can put it on the wrong animal and this behaviour then throws it off. Keep the id of the adult and that this behaviour started the ride.
- The place for getting off tests only for free space, not for ground, lava or a drop, and its last answer is the middle of the adult. Use vanilla's `DismountHelper`.
- `SeekBank` owns the way of a tired swimmer to a bank. The ride must be an optional step of that rescue and must not set a walk of its own against it.
- `wantsBack` stays true in the 100 ticks after a failed climb, so in that time the young neither climbs nor follows. Stop the follow rule only while a climb runs.
- A climb that fails does not clear its own walk target.

**What the player sees.** A Triceratops wades into a deep river. Its calf swims to its side, hops up and lies on its back. The two cross, and 1 to 5 seconds after the parent is on land the calf stands beside it.

**What the player does not see.** The calf does not climb: it hops up in one step, as a mob does into a boat. It stands or idles on the back.

**Why it beats the plan.** Today a young that tires or cannot get up a bank is left behind, and "what the herd does then is not built" (backlog, limits of F2.2; D1199). For water this is an answer that looks good.

- **Package:** none yet; it would fit F2.22 or F2.18. **Rows:** RA76, RA77, RB104 to RB106.
- **State:** vanilla's own rider link. The game saves the two together. After a load the behaviour finds the link and goes on.
- **Steps:** a young that swims looks once in 20 ticks. Its adult is in the water, at most 8 blocks away, with a free back. It swims there. At a gap of 0.5 blocks, with the back at most 2 blocks above its feet, it gets on. On land the time runs, 20 to 100 ticks. A hit on either, a target of the adult or a block in the way ends the ride at once.
- **Which young.** The back must be at most 2 blocks above the feet of the young while the adult floats. That allows a young of up to 40 % of the adult's size for the Triceratops and 28 % for the Brachiosaurus. A Brachiosaurus wades up to 6.8 blocks deep; as long as it wades, its back is too high, and the young swims beside it.
- **The seat is right already:** vanilla puts a rider on the top of the vehicle's box, and Nublar's movement box ends at the top of the torso (`BrachiosaurusEntity.MOVEMENT_BOX_HEIGHT`, 5.74 blocks).
- **Start values:** check 20 ticks, off after 20 to 100 ticks from Re-Animal. 8, 0.5 and 2 blocks are guesses.
- **Config:** `herd.young_ride_in_water` (true).
- **One rider for each adult.** Other young swim as today.
- **Cost:** only young that swim. A rider saves its own path searches.
- **GameTests:** a Triceratops calf and its adult cross water 4 blocks deep: the calf rides within 200 ticks and stands on land beside the adult. A hit in the middle: both swim apart. Save and load in the middle: the ride goes on and ends on land.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/social/BackRide.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

/**
 * When a young animal climbs on the back of its adult in the water, and when it gets off. In
 * game a calf that swims beside its mother lies on her back for the way across, and it stands
 * beside her a few seconds after she is on land.
 *
 * <p>One object per young. Free of the game, and it allocates nothing.
 */
public final class BackRide {
    /** The young climbs when its body is this near to that of the adult, in blocks. */
    static final double CLIMB_GAP_BLOCKS = 0.5;

    /** The back is at most this much higher than the feet of the young, in blocks. */
    static final double MOST_RISE_BLOCKS = 2;

    /** The part of the back that the body of a young may cover from side to side. */
    static final double BACK_SHARE = 0.9;

    /** The shortest stay on the back after the adult left the water. */
    static final int LEAST_LAND_TICKS = 20;

    /** The longest stay is this many ticks more. */
    static final int MORE_LAND_TICKS = 80;

    private static final int ON_WATER = -1;

    private int landTicksLeft = ON_WATER;

    /**
     * Returns whether a young may climb now.
     *
     * @param isYoungSwimming whether the young swims, and does not wade
     * @param isAdultInWater whether the adult swims or wades
     * @param gapBlocks the free space between the two bodies, 0 when they touch
     * @param riseBlocks how much higher the back is than the feet of the young
     * @param youngWidth the width of the young, in blocks
     * @param backWidth the width of the back, in blocks
     */
    public static boolean mayClimb(
            boolean isYoungSwimming,
            boolean isAdultInWater,
            double gapBlocks,
            double riseBlocks,
            double youngWidth,
            double backWidth) {
        return isYoungSwimming
                && isAdultInWater
                && gapBlocks <= CLIMB_GAP_BLOCKS
                && riseBlocks <= MOST_RISE_BLOCKS
                && youngWidth <= backWidth * BACK_SHARE;
    }

    /** Starts a ride. */
    public void start() {
        this.landTicksLeft = ON_WATER;
    }

    /**
     * Moves the ride on by one tick.
     *
     * @param isAdultInWater whether the adult swims or wades
     * @param isDisturbed whether one of the two was hurt, fights or flees, or the young is in a
     *     block
     * @param roll a random number, 0 or more and less than 1, read on the first tick on land
     * @return whether the young stays on the back
     */
    public boolean stays(boolean isAdultInWater, boolean isDisturbed, double roll) {
        if (isDisturbed) {
            return false;
        }
        if (isAdultInWater) {
            this.landTicksLeft = ON_WATER;
            return true;
        }
        if (this.landTicksLeft == ON_WATER) {
            this.landTicksLeft = LEAST_LAND_TICKS + (int) (roll * (MORE_LAND_TICKS + 1));
        }
        this.landTicksLeft--;
        return this.landTicksLeft > 0;
    }
}
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/social/RideAdultBack.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import java.util.Set;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Mode;
import net.dumbcode.projectnublar.entity.dinosaur.BodyMass;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.SwimEffort;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.tslat.smartbrainlib.api.core.behaviour.base.ExtendedBehaviour;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * A young that swims goes to the side of its adult in the water, climbs on its back and rides
 * across ({@link BackRide}). It is a vanilla passenger, so the game saves the two together and
 * moves them as one. Its seat is the top of the movement box of the adult, which is the top of its
 * trunk.
 *
 * <p>Cost: a young that swims looks for its adult once in {@value #CHECK_TICKS} ticks, one map
 * look-up and one distance. A rider has a few compares per tick and searches no path.
 */
public final class RideAdultBack extends ExtendedBehaviour<Dinosaur> {
    private static final int CHECK_TICKS = 20;

    /** The young swims to an adult that is this near, in blocks. */
    private static final double SWIM_TO_BLOCKS = 8;

    /** The young that does not get to the back in this time tries again later. */
    private static final int SWIM_TO_TICKS = 200;

    /** The wait after a try that failed. */
    private static final int RETRY_TICKS = 100;

    private static final float SPEED = 1.25F;

    private final BackRide ride = new BackRide();

    private long climbEndTime;
    private boolean isOver;

    /** Creates the behaviour of one animal. */
    public RideAdultBack() {
        // It ends by shouldKeepRunning, however wide the lake is.
        this.noTimeout();
        this.cooldownFor(young -> RETRY_TICKS);
    }

    /**
     * Returns whether a young wants to go on the back of its adult now, so that the follow rule
     * does not hold it at its distance.
     */
    public static boolean wantsBack(Dinosaur young) {
        return adultForClimb(young) != null;
    }

    private static @Nullable Dinosaur adultForClimb(Dinosaur young) {
        if (!young.isYoung() || !SwimEffort.swims(young)) {
            return null;
        }
        Dinosaur adult = HerdYoung.adultOf(young);
        boolean isBackFree =
                adult != null
                        && adult.isAlive()
                        && isInWater(adult)
                        && !adult.isPassenger()
                        && adult.getPassengers().isEmpty()
                        && gapBlocks(young, adult) <= SWIM_TO_BLOCKS;
        return isBackFree ? adult : null;
    }

    private static boolean isInWater(Dinosaur adult) {
        Mode mode = adult.waterMode();
        return mode == Mode.WADE || mode == Mode.SWIM;
    }

    private static double gapBlocks(Dinosaur young, Dinosaur adult) {
        return Math.sqrt(young.getBoundingBox().distanceToSqr(adult.getBoundingBox()));
    }

    @Override
    public Set<MemoryCondition<?, ?>> getMemoryRequirements() {
        return Set.of();
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, Dinosaur young) {
        if (adultUnder(young) != null) {
            // It was saved on the back, and the world is loaded again.
            return true;
        }
        boolean isCheckTick = (level.getGameTime() + young.getId()) % CHECK_TICKS == 0;
        return isCheckTick && wantsBack(young);
    }

    @Override
    protected void start(Dinosaur young) {
        this.ride.start();
        this.isOver = false;
        this.climbEndTime = young.level().getGameTime() + SWIM_TO_TICKS;
        Dinosaur adult = adultForClimb(young);
        if (adult != null) {
            BrainUtil.setMemory(
                    young, MemoryModuleType.WALK_TARGET, new WalkTarget(adult, SPEED, 0));
        }
    }

    @Override
    protected boolean shouldKeepRunning(Dinosaur young) {
        return !this.isOver;
    }

    @Override
    protected void tick(Dinosaur young) {
        Dinosaur carrier = adultUnder(young);
        if (carrier == null) {
            this.climb(young);
        } else {
            this.lie(young, carrier);
        }
    }

    private void climb(Dinosaur young) {
        Dinosaur adult = adultForClimb(young);
        if (adult == null || young.level().getGameTime() >= this.climbEndTime) {
            this.isOver = true;
            return;
        }
        boolean mayClimb =
                BackRide.mayClimb(
                        true,
                        true,
                        gapBlocks(young, adult),
                        adult.getBoundingBox().maxY - young.getY(),
                        young.getBbWidth(),
                        adult.bodySpine().front().side() * BodyMass.sizeRatio(adult));
        if (mayClimb && young.startRiding(adult, true, false)) {
            young.getNavigation().stop();
            BrainUtil.clearMemory(young, MemoryModuleType.WALK_TARGET);
        }
    }

    /** The young looks the same way as the adult. The game sets its place. */
    private void lie(Dinosaur young, Dinosaur adult) {
        young.setYRot(adult.getYRot());
        young.setYBodyRot(adult.yBodyRot);
        young.setYHeadRot(adult.yBodyRot);
        this.isOver =
                !this.ride.stays(
                        isInWater(adult),
                        isDisturbed(young, adult),
                        young.getRandom().nextDouble());
    }

    private static boolean isDisturbed(Dinosaur young, Dinosaur adult) {
        return young.hurtTime > 0
                || adult.hurtTime > 0
                || BrainUtil.hasMemory(adult, MemoryModuleType.ATTACK_TARGET)
                || young.isInWall();
    }

    @Override
    protected void stop(Dinosaur young) {
        if (adultUnder(young) != null) {
            young.stopRiding();
        }
    }

    private static @Nullable Dinosaur adultUnder(Dinosaur young) {
        return young.getVehicle() instanceof Dinosaur adult ? adult : null;
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/social/BackRideTest.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The ride of a young on the back of its adult. */
class BackRideTest {
    @Test
    void aYoungClimbsOnlyFromTheWaterAndOnlyOnABackThatHoldsIt() {
        assertTrue(BackRide.mayClimb(true, true, 0.2, 1, 1.0, 2.77));
        assertFalse(BackRide.mayClimb(false, true, 0, 1, 1.0, 2.77), "it wades");
        assertFalse(BackRide.mayClimb(true, false, 0, 1, 1.0, 2.77), "the adult is on land");
        assertFalse(BackRide.mayClimb(true, true, 0.6, 1, 1.0, 2.77), "too far");
        assertFalse(BackRide.mayClimb(true, true, 0, 4, 1.0, 2.77), "the back is too high");
        assertFalse(BackRide.mayClimb(true, true, 0, 1, 2.6, 2.77), "too large");
    }

    @Test
    void itGetsOffOneToFiveSecondsAfterTheWater() {
        assertEquals(20, ticksOnLand(0));
        assertEquals(100, ticksOnLand(0.999));
    }

    @Test
    void aShortSandbankDoesNotEndTheRide() {
        BackRide ride = new BackRide();
        ride.start();
        for (int tick = 0; tick < 15; tick++) {
            assertTrue(ride.stays(false, false, 0));
        }
        assertTrue(ride.stays(true, false, 0));
        for (int tick = 0; tick < 19; tick++) {
            assertTrue(ride.stays(false, false, 0), "the time starts again, tick " + tick);
        }
        assertFalse(ride.stays(false, false, 0));
    }

    @Test
    void aHitEndsItAtOnce() {
        BackRide ride = new BackRide();
        ride.start();
        assertTrue(ride.stays(true, false, 0));
        assertFalse(ride.stays(true, true, 0));
    }

    /** The tick on land in which the young gets off. */
    private static int ticksOnLand(double roll) {
        BackRide ride = new BackRide();
        ride.start();
        int ticks = 1;
        while (ride.stays(false, false, roll)) {
            ticks++;
        }
        return ticks;
    }
}
```

**Where it is called.** `Dinosaur.getAlwaysRunningBehaviours`, before `new CalfFollow()` (line 2960), and three changes in `Dinosaur.java`. The first one is a must: in vanilla a mob on the back of a mob counts as its driver (`Mob.getControllingPassenger`).

```java
new RideAdultBack(),
new CalfFollow().startCondition(calf -> !calf.seeksBank() && !calf.isPassenger()
        && !RideAdultBack.wantsBack(calf)),

/** A young on the back of an adult does not steer it. */
@Override
public boolean canControlVehicle() {
    return !(this.getVehicle() instanceof Dinosaur) && super.canControlVehicle();
}

/** A young that gets off stands beside the adult, and does not fall from its back. */
@Override
public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
    if (!(passenger instanceof Dinosaur)) {
        return super.getDismountLocationForPassenger(passenger);
    }
    for (int side = -90; side <= 90; side += 180) {
        Vec3 place = this.position().add(getCollisionHorizontalEscapeVector(
                this.getBbWidth(), passenger.getBbWidth(), this.getYRot() + side));
        AABB body = passenger.getDimensions(passenger.getPose()).makeBoundingBox(place);
        if (this.level().noCollision(passenger, body)) {
            return place;
        }
    }
    return this.position();
}
```

`SeekBank` gets the start test `!animal.isPassenger()`. The two bodies do not push each other: `BodyPush.java:35` asks `isPassengerOfSameVehicle`, which is true for a rider and its carrier too.

---

## A8. Parrots sit on a calm giant

An idea, in no package.

**Open faults (Codex, confirmed):**

- The room on a back is counted before the flight. Several parrots can fly to the same back and all land. Count again at the landing.
- The goal goes on when the bird gets tamed or becomes a passenger on the way or on its seat. Test both again in `canContinueToUse`.
- All parrots that load together make their first search in the same tick. Draw the first wait too.

**What the player sees.** In a jungle park a wild parrot flies down, lands on the back of a grazing Brachiosaurus or Triceratops, sits there for 20 to 40 seconds and flies off to the side. When the giant walks off, lies down or is hit, the bird goes up at once.

**Why it beats the plan.** The plan has nothing that lives with the dinosaurs. The parrots are in the game already, so this needs no art. Re-Animal asks a player's client to measure the back; Nublar has the trunk of each species as data on the server, so no message is needed.

- **Package:** none yet; it would fit F2.8 (backs). **Rows:** RA109 to RA111, RA114, RB73 to RB75, RC59 to RC62, RC69.
- **State:** in the goal of the parrot, on the server, not saved. The bird is no rider. A rider would make the giant a vehicle: it could not walk backward out of a lane (`ReverseMove.java:267`), its help when stuck would be off (`StuckLadder.java:292`), and no player could stand on its back (D762).
- **Steps:** a wild parrot looks once in 200 to 400 ticks for a plant eater within 8 blocks to the side and 12 up or down. It picks a seat on one of the two trunk boxes, flies there, and is set on the seat in each tick. It ends after 400 to 800 ticks or when `isSeat` fails.
- **Formula:** seat at rest when back ≥ 1.2 blocks, speed ≤ 0.03 blocks per tick, turn ≤ 5 degrees per tick. Re-Animal has 0.3 and 35; our walk is only 0.065 to 0.07 blocks per tick.
- **At most 3 birds** on one giant.
- **The bird folds its wings** by vanilla's sitting pose. `Entity.move` sets `onGround` to false in the same tick, so without the pose `ParrotModel` would draw it in flight.
- **Limits:** the seat does not breathe with the clip, so the feet can sink in or float by a few hundredths of a block. A young Brachiosaurus gets a bird when its back is wide enough.
- **Config:** `vanilla.parrots_perch` (true).
- **Cost:** parrots pay, dinosaurs do not. 20 parrots: about one search in 15 ticks.
- **GameTest:** a parrot put on the seat of a still Triceratops stays 100 ticks; the giant walks, and the bird is off within 5 ticks.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/PerchRule.java
package net.dumbcode.projectnublar.entity.dinosaur.ai;

/**
 * When the back of a giant is a good seat for a bird, and where on it the bird sits. In game a
 * parrot lands on a Brachiosaurus that stands still, rides out its slow turns, and flies up as soon
 * as the giant walks off, is hit or lies down.
 *
 * <p>Pure functions that allocate only a {@link Seat}.
 */
public final class PerchRule {
    /** A back narrower than this is no seat, in blocks. */
    static final double LEAST_BACK_BLOCKS = 1.2;

    /** A giant that moves faster than this shakes the bird off, in blocks per tick. */
    static final double MOST_SPEED = 0.03;

    /** The same for a turn, in degrees per tick. */
    static final double MOST_TURN = 5;

    /** The part of the back that the bird uses, so that it does not sit on the edge. */
    private static final double USED_SHARE = 0.6;

    private PerchRule() {
        throw new AssertionError("No PerchRule instances");
    }

    /**
     * A seat, measured from the feet of the giant along its heading, in blocks.
     *
     * @param ahead how far in front of the feet; negative behind them
     * @param right how far to the right
     * @param up how far up
     */
    public record Seat(double ahead, double right, double up) {
        /** Returns the place of the seat on the x axis, for a giant at {@code x}. */
        public double worldX(double x, double bodyYaw) {
            double yaw = Math.toRadians(bodyYaw);
            return x - this.ahead * Math.sin(yaw) - this.right * Math.cos(yaw);
        }

        /** Returns the place of the seat on the z axis, for a giant at {@code z}. */
        public double worldZ(double z, double bodyYaw) {
            double yaw = Math.toRadians(bodyYaw);
            return z + this.ahead * Math.cos(yaw) - this.right * Math.sin(yaw);
        }
    }

    /**
     * Returns whether a bird may land or stay on a giant.
     *
     * @param backBlocks the width of the back
     * @param speed how fast the giant moves on the level, in blocks per tick
     * @param turnDegrees how far its body turned since the last tick
     * @param isCalm whether it stands on land, awake, not hurt, and neither fights nor flees
     */
    public static boolean isSeat(
            double backBlocks, double speed, double turnDegrees, boolean isCalm) {
        return isCalm
                && backBlocks >= LEAST_BACK_BLOCKS
                && speed <= MOST_SPEED
                && Math.abs(turnDegrees) <= MOST_TURN;
    }

    /**
     * Picks a seat on the back.
     *
     * @param backAhead the middle of the back, ahead of the feet
     * @param backBlocks the width of the back, a square
     * @param backTop the top of the back, up from the feet
     * @param lengthRoll a random number, 0 or more and less than 1
     * @param sideRoll another one
     */
    public static Seat pick(
            double backAhead,
            double backBlocks,
            double backTop,
            double lengthRoll,
            double sideRoll) {
        double room = backBlocks * USED_SHARE;
        return new Seat(
                backAhead + (lengthRoll - 0.5) * room, (sideRoll - 0.5) * room, backTop);
    }
}
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/social/PerchOnGiantGoal.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import java.util.EnumSet;
import java.util.List;
import net.dumbcode.projectnublar.api.dinosaur.BodySpine;
import net.dumbcode.projectnublar.entity.dinosaur.BodyMass;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.HerbivoreDinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.PerchRule;
import net.dumbcode.projectnublar.entity.dinosaur.ai.PerchRule.Seat;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.parrot.Parrot;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * A wild parrot lands on the back of a big plant eater that stands still, sits there for a while
 * and flies off to the side ({@link PerchRule}). The bird is no passenger of the giant: it keeps
 * its own place, so a player or a young can still use the back.
 *
 * <p>Cost: a parrot with no seat looks for a giant once in 200 to 400 ticks, in a box of 16 x 24 x
 * 16 blocks. One on a seat has a few compares per tick. Dinosaurs pay nothing.
 */
public final class PerchOnGiantGoal extends Goal {
    /** How far a parrot looks for a back: to the side, and up and down. In blocks. */
    private static final double SIDE_BLOCKS = 8;

    private static final double HEIGHT_BLOCKS = 12;

    private static final int LEAST_WAIT_TICKS = 200;
    private static final int MOST_WAIT_TICKS = 400;
    private static final int LEAST_STAY_TICKS = 400;
    private static final int MOST_STAY_TICKS = 800;

    /** A flight to the back that takes longer has failed. */
    private static final int FLIGHT_TICKS = 200;

    /** The bird lands from this near, in blocks. */
    private static final double LAND_BLOCKS = 0.75;

    /** The bird flies this far to the side when it leaves, in blocks. */
    private static final double LEAVE_BLOCKS = 6;

    private static final double FLY_SPEED = 1;
    private static final int MOST_BIRDS = 3;

    private final Parrot parrot;

    private int nextLookTick;
    private @Nullable Dinosaur giant;
    private @Nullable Seat seat;
    private boolean isSeated;
    private int endTick;
    private float lastYaw;

    /** Creates the goal of one parrot. */
    public PerchOnGiantGoal(Parrot parrot) {
        this.parrot = parrot;
        this.nextLookTick = LEAST_WAIT_TICKS;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        if (this.parrot.tickCount < this.nextLookTick
                || this.parrot.isTame()
                || this.parrot.isPassenger()
                || this.parrot.isLeashed()
                || this.parrot.isInWater()) {
            return false;
        }
        this.waitForNextLook();
        this.giant = this.findGiant();
        return this.giant != null && this.hasRoom(this.giant);
    }

    private void waitForNextLook() {
        this.nextLookTick =
                this.parrot.tickCount
                        + Mth.nextInt(this.parrot.getRandom(), LEAST_WAIT_TICKS, MOST_WAIT_TICKS);
    }

    private @Nullable Dinosaur findGiant() {
        List<HerbivoreDinosaur> near =
                this.parrot
                        .level()
                        .getEntitiesOfClass(
                                HerbivoreDinosaur.class,
                                this.parrot
                                        .getBoundingBox()
                                        .inflate(SIDE_BLOCKS, HEIGHT_BLOCKS, SIDE_BLOCKS),
                                animal -> isSeat(animal, animal.yBodyRot));
        return near.isEmpty() ? null : near.get(this.parrot.getRandom().nextInt(near.size()));
    }

    /** Whether fewer than {@value #MOST_BIRDS} birds sit on the giant. */
    private boolean hasRoom(Dinosaur animal) {
        return this.parrot
                        .level()
                        .getEntitiesOfClass(
                                Parrot.class,
                                animal.getBoundingBox().inflate(1),
                                bird -> bird != this.parrot && bird.isInSittingPose())
                        .size()
                < MOST_BIRDS;
    }

    private static boolean isSeat(Dinosaur animal, float lastYaw) {
        double back = animal.bodySpine().front().side() * BodyMass.sizeRatio(animal);
        boolean isCalm =
                animal.isAlive()
                        && animal.isIdle()
                        && !animal.isSitting()
                        && !animal.isRising()
                        && animal.hurtTime == 0
                        && animal.onGround()
                        && !animal.isInWater()
                        && !BrainUtil.hasMemory(animal, MemoryModuleType.ATTACK_TARGET);
        return PerchRule.isSeat(
                back,
                animal.getDeltaMovement().horizontalDistance(),
                Mth.wrapDegrees(animal.yBodyRot - lastYaw),
                isCalm);
    }

    @Override
    public void start() {
        RandomSource random = this.parrot.getRandom();
        double ratio = BodyMass.sizeRatio(this.giant);
        BodySpine spine = this.giant.bodySpine();
        BodySpine.TrunkBox back = random.nextBoolean() ? spine.front() : spine.rear();
        this.seat =
                PerchRule.pick(
                        back.ahead() * ratio,
                        back.side() * ratio,
                        back.top() * ratio,
                        random.nextDouble(),
                        random.nextDouble());
        this.isSeated = false;
        this.lastYaw = this.giant.yBodyRot;
        this.endTick = this.parrot.tickCount + FLIGHT_TICKS;
        Vec3 place = this.seatPlace();
        this.parrot.getNavigation().moveTo(place.x, place.y + 1, place.z, FLY_SPEED);
    }

    @Override
    public boolean canContinueToUse() {
        return this.giant != null
                && this.parrot.tickCount < this.endTick
                && this.parrot.hurtTime == 0
                && !this.parrot.isLeashed()
                && isSeat(this.giant, this.lastYaw);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        this.lastYaw = this.giant.yBodyRot;
        Vec3 place = this.seatPlace();
        if (!this.isSeated) {
            if (this.parrot.position().distanceToSqr(place) > LAND_BLOCKS * LAND_BLOCKS) {
                if (this.parrot.getNavigation().isDone()) {
                    this.parrot
                            .getMoveControl()
                            .setWantedPosition(place.x, place.y, place.z, FLY_SPEED);
                }
                return;
            }
            this.isSeated = true;
            this.parrot.setInSittingPose(true);
            this.endTick =
                    this.parrot.tickCount
                            + Mth.nextInt(
                                    this.parrot.getRandom(), LEAST_STAY_TICKS, MOST_STAY_TICKS);
            this.parrot.getNavigation().stop();
        }
        // Before the parrot's own step of this tick, which then has no way to go.
        this.parrot.setPos(place.x, place.y, place.z);
        this.parrot.setDeltaMovement(Vec3.ZERO);
        this.parrot.resetFallDistance();
    }

    private Vec3 seatPlace() {
        float yaw = this.giant.yBodyRot;
        return new Vec3(
                this.seat.worldX(this.giant.getX(), yaw),
                this.giant.getY() + this.seat.up(),
                this.seat.worldZ(this.giant.getZ(), yaw));
    }

    /** The bird leaves to the side on which it sat, and up, so that it does not cross the body. */
    @Override
    public void stop() {
        this.parrot.setInSittingPose(false);
        if (this.isSeated && this.giant != null && this.seat != null) {
            double side = this.seat.right() < 0 ? -LEAVE_BLOCKS : LEAVE_BLOCKS;
            Seat way = new Seat(this.seat.ahead(), side, this.seat.up() + 1);
            float yaw = this.giant.yBodyRot;
            this.parrot
                    .getNavigation()
                    .moveTo(
                            way.worldX(this.giant.getX(), yaw),
                            this.giant.getY() + way.up(),
                            way.worldZ(this.giant.getZ(), yaw),
                            FLY_SPEED);
        } else {
            this.parrot.getNavigation().stop();
        }
        this.isSeated = false;
        this.giant = null;
        this.seat = null;
        this.waitForNextLook();
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/entity/dinosaur/ai/PerchRuleTest.java
package net.dumbcode.projectnublar.entity.dinosaur.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.entity.dinosaur.ai.PerchRule.Seat;
import org.junit.jupiter.api.Test;

/** The seat of a bird on a giant. */
class PerchRuleTest {
    @Test
    void onlyAStillAndCalmGiantIsASeat() {
        assertTrue(PerchRule.isSeat(2.77, 0, 0, true));
        assertTrue(PerchRule.isSeat(2.77, 0.02, -4, true), "a small step and a slow turn");
        assertFalse(PerchRule.isSeat(2.77, 0.065, 0, true), "the walk of a Brachiosaurus");
        assertFalse(PerchRule.isSeat(2.77, 0, -9, true));
        assertFalse(PerchRule.isSeat(2.77, 0, 0, false));
        assertFalse(PerchRule.isSeat(0.81, 0, 0, true), "the back of a Gallimimus");
    }

    @Test
    void theSeatIsOnTheMiddlePartOfTheBack() {
        Seat front = PerchRule.pick(1.69, 2.77, 5.74, 0.999_999, 0);
        assertEquals(1.69 + 0.831, front.ahead(), 0.001);
        assertEquals(-0.831, front.right(), 0.001);
        assertEquals(5.74, front.up());
    }

    @Test
    void theSeatTurnsWithTheBody() {
        Seat seat = new Seat(2, 1, 5);
        // Yaw 0 looks along +z, and its right hand is at -x.
        assertEquals(9, seat.worldX(10, 0), 1.0E-9);
        assertEquals(12, seat.worldZ(10, 0), 1.0E-9);
        // Yaw 90 looks along -x, and its right hand is at -z.
        assertEquals(8, seat.worldX(10, 90), 1.0E-9);
        assertEquals(9, seat.worldZ(10, 90), 1.0E-9);
    }
}
```

**Where it is called.** One small mixin in each loader module, as with `LeavesBlockMixin`, because `Parrot.registerGoals` is vanilla's. Priority 1, before vanilla's wander goal (2), so the bird does not wander off its seat.

```java
@Mixin(Parrot.class)
abstract class ParrotMixin extends ShoulderRidingEntity {
    private ParrotMixin(EntityType<? extends ShoulderRidingEntity> type, Level level) {
        super(type, level);
    }

    @Inject(method = "registerGoals", at = @At("TAIL"))
    private void projectnublar$perchOnGiants(CallbackInfo info) {
        this.goalSelector.addGoal(1, new PerchOnGiantGoal((Parrot) (Object) this));
    }
}
```

---

## A9. Wet animals shake themselves

**What the player sees.** A raptor climbs out of the river, takes a few steps, stops, and shakes its whole body. With F2.14 drops fly off.

**Why it beats the plan.** The shake clips are in the mod and play by chance today, at any time. Tied to water, they mean something. The idle pool keeps them as rare variants, as the plan has it. The shake does not dry the animal: the wet skin dries by its own clock, 20 to 60 seconds for each body part (D368, F2.16).

- **Package:** F2.3; the drops in F2.14. **Rows:** RA121 (effects from the clip).
- **Clips:** `shakebody` for Tyrannosaurus (50 ticks), Velociraptor (39) and Dilophosaurus (39). `headshake` for Triceratops (60), `shakehead` for Brachiosaurus (81, and 80 on the Sorna model). The one-shot takes the length of the model that the animal draws. The Gallimimus has no shake clip and does nothing.
- **State:** `WetShake` for each animal, on the server, not saved. The clip goes out as a one-shot, like the watch of the sentry (`Dinosaur.ONE_SHOT`).
- **Steps:** 40 ticks in water make the animal wet. 20 to 60 ticks after it is on land it shakes at its first calm stop. After 300 ticks on land it does not shake any more. A shake waits while another one-shot plays, so it is not lost; a startle can cut it short.
- **Start values:** all guesses.
- **Config:** `behaviour.idle.shake_after_water` (true).
- **Cost:** a few compares per tick for each animal, no search, and one random number each time it leaves the water.
- **GameTests:** a raptor that swam 60 ticks plays the shake once within 100 ticks on land, and a Gallimimus plays nothing. A herd leader whose sentry clip plays when it is due shakes after that clip.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/animation/WetShake.java
package net.dumbcode.projectnublar.entity.dinosaur.animation;

import java.util.function.DoubleSupplier;

/**
 * When an animal that comes out of the water shakes itself. In game a Velociraptor that climbs out
 * of a river walks a few steps, stops, and shakes its whole body once.
 *
 * <p>The animal must have been in water for a while, so a puddle on its way starts nothing. It
 * shakes only when it stands and is calm. A chase or a long walk makes it forget the shake. This
 * is not the wet skin, which dries by its own clock (D368). One object per animal, server thread
 * only. Free of the game, and it allocates nothing.
 */
public final class WetShake {
    /** An animal that was in water this long gets wet. */
    static final int WET_TICKS = 40;

    /** The shortest time on land before the shake. */
    static final int LEAST_DRIP_TICKS = 20;

    /** The longest time before it is this many ticks more, so a herd does not shake as one. */
    static final int MORE_DRIP_TICKS = 40;

    /** After this time on land the animal does not shake any more. */
    static final int FORGET_TICKS = 300;

    private final DoubleSupplier random;

    private int waterTicks;
    private boolean isWet;
    private long shakeTime;
    private long forgetTime;

    /**
     * Creates the watch of one animal.
     *
     * @param random gives numbers of 0 or more and less than 1. It is asked once for each time in
     *     the water, when the animal leaves it
     */
    public WetShake(DoubleSupplier random) {
        this.random = random;
    }

    /**
     * Notes where the animal is and returns whether it shakes now. Call it once per server tick.
     *
     * @param isInWater whether the animal wades or swims
     * @param isFree whether it stands, is calm and plays no other clip
     * @param now the game time
     * @return true in one tick for each time in the water at most
     */
    public boolean tick(boolean isInWater, boolean isFree, long now) {
        if (isInWater) {
            this.waterTicks++;
            this.isWet |= this.waterTicks >= WET_TICKS;
            return false;
        }
        if (!this.isWet) {
            this.waterTicks = 0;
            return false;
        }
        if (this.waterTicks > 0) {
            this.waterTicks = 0;
            double roll = this.random.getAsDouble();
            this.shakeTime = now + LEAST_DRIP_TICKS + (long) (roll * (MORE_DRIP_TICKS + 1));
            this.forgetTime = now + FORGET_TICKS;
        }
        if (now >= this.forgetTime) {
            this.isWet = false;
            return false;
        }
        if (now < this.shakeTime || !isFree) {
            return false;
        }
        this.isWet = false;
        return true;
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/entity/dinosaur/animation/WetShakeTest.java
package net.dumbcode.projectnublar.entity.dinosaur.animation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

/** When an animal that comes out of the water shakes itself. */
class WetShakeTest {
    private static final long NEVER = -1;

    @Test
    void anAnimalFromTheRiverShakesOnceWhenItStands() {
        WetShake shake = new WetShake(() -> 0);
        swim(shake, 100);

        assertEquals(120, firstShake(shake, 100, 400, 100));
        assertEquals(NEVER, firstShake(shake, 401, 900, 401), "once only");
    }

    /** Twenty animals leave the river in one tick. Each one stands, and each one shakes. */
    @Test
    void aHerdThatLeavesTheRiverTogetherDoesNotShakeAsOne() {
        Random random = new Random(7);
        int[] startsAt = new int[WetShake.LEAST_DRIP_TICKS + WetShake.MORE_DRIP_TICKS + 1];
        for (int animal = 0; animal < 20; animal++) {
            WetShake shake = new WetShake(random::nextDouble);
            swim(shake, 100);
            startsAt[(int) firstShake(shake, 100, 400, 100) - 100]++;
        }

        int differentTicks = 0;
        for (int starts : startsAt) {
            assertTrue(starts <= 4, "so many in one tick: " + starts);
            differentTicks += starts > 0 ? 1 : 0;
        }
        assertTrue(differentTicks >= 10, "only in " + differentTicks + " ticks");
    }

    @Test
    void theLongestWaitIsThreeSeconds() {
        WetShake shake = new WetShake(() -> 0.999);
        swim(shake, 100);

        assertEquals(160, firstShake(shake, 100, 400, 100));
    }

    @Test
    void aPuddleStartsNothingAndDrawsNoNumber() {
        WetShake shake =
                new WetShake(
                        () -> {
                            throw new AssertionError("a dry animal drew a number");
                        });
        swim(shake, WetShake.WET_TICKS - 1);

        assertEquals(NEVER, firstShake(shake, 39, 400, 39));
    }

    @Test
    void anAnimalThatWalksOnShakesAtItsFirstStop() {
        WetShake shake = new WetShake(() -> 0);
        swim(shake, 100);

        assertEquals(250, firstShake(shake, 100, 600, 250));
    }

    @Test
    void afterALongWalkItForgetsTheShake() {
        WetShake shake = new WetShake(() -> 0);
        swim(shake, 100);

        assertEquals(NEVER, firstShake(shake, 100, 900, 100 + WetShake.FORGET_TICKS));
    }

    private static void swim(WetShake shake, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            shake.tick(true, true, tick);
        }
    }

    /** The first shake on land, for an animal that stands from {@code standsAt} on. */
    private static long firstShake(WetShake shake, long from, long until, long standsAt) {
        for (long now = from; now <= until; now++) {
            if (shake.tick(false, now >= standsAt, now)) {
                return now;
            }
        }
        return NEVER;
    }
}
```

**Where it is called.** `DinoOneShots.serverTick`, after the sentry check.

```diff
// DinoOneShots.java
     private final StartleWatch startle = new StartleWatch();
+    private final WetShake wetShake;
     private long nextSentryCheck = UNSET;
...
         this.dinosaur = dinosaur;
+        this.wetShake = new WetShake(() -> dinosaur.getRandom().nextDouble());
     }
...
         }
+        if (this.wetShake.tick(this.dinosaur.isInWater(), this.mayShake(), now)) {
+            start(OneShotAction.SHAKE);
+        }
         if (this.dinosaur.tickCount % StartleWatch.CHECK_TICKS == 0) {
...
     }
+
+    /** The animal stands, is calm and plays no other one-shot, so a shake that starts now shows. */
+    private boolean mayShake() {
+        return this.state.current() == OneShotAction.NONE
+                && this.dinosaur.isIdle()
+                && !resting(this.dinosaur)
+                && !this.dinosaur.shouldTickStamina();
+    }
 
```

```diff
// OneShotAction.java
     NONE(null),
+    SHAKE(AnimationChoice.SHAKE),
     SENTRY(AnimationChoice.SENTRY),
...
                 // Unknown file: the leader sets off at once, as before the call existed.
-                case CALLING, NONE -> 0;
+                case SHAKE, CALLING, NONE -> 0;
             };
```

```diff
// AnimationChoice.java
     SENTRY(Loop.HOLD, "sentry"),
+    /** One-shot: the animal came out of the water. */
+    SHAKE(Loop.HOLD, "shakebody", "headshake", "head_shake", "shakehead"),
     /** One-shot: a threat came close. */
```

`SHAKE` comes before `SENTRY`, because the order is the priority. That moves the synced ids of the others by one. They are never saved, and both sides run the same version. F2.5 gives each action an explicit id.

---

## Decisions for the lead

Only what a player notices. Each has a recommended answer.

| # | Question | Recommended |
| --- | --- | --- |
| 1 | A3: which species stand in shallow water for pleasure? | All but the Velociraptor. The Dilophosaurus most often |
| 2 | A4: the tail of the Brachiosaurus swings to its right side only, because the clip does. Is the left flank a safe side until it turns? | Answered 2026-12-28: safe until the artist has made a swing to the left; then both sides are dangerous |
| 3 | A7: do young ride on a parent's back in deep water, and in which species? | Yes, Brachiosaurus and Triceratops. The hunters' young swim |
| 4 | A8: do wild parrots land on calm plant eaters, at most 3 on one? | Yes, on by default, with a switch |
