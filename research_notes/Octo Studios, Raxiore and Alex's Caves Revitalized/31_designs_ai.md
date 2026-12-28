# Designs: animal behaviour from Re-Animal

Nine designs from `01_reanimal_ai_core.md` and `02_reanimal_ai_species.md`. The ledger is `21_ledger_reanimal_ai.md`.

**How to read this file**

- Each block that starts with `// file:` is a whole new file. The other code blocks show changes in files that exist.
- All blocks with a `// file:` line were compiled and their tests run in a scratch copy of the mod. Nothing ran in the game.
- Vanilla calls were read in the 26.2 sources. SmartBrainLib calls are the ones that Nublar uses already; its own source was not on this machine.
- "Model numbers" come from the clip and model files of the mod: the lowest front point of the head, with straight lines between keyframes, times the render scale of the species. The game curves some keyframes, so a tick can be off by one or two.
- Package names are those of the checked-in backlog.
- No design needs a new clip, a new library or new art.

| Design | What the player gets | Package |
| --- | --- | --- |
| A1 | A steak behind a fence starves nobody | F1.15 |
| A2 | The mouth meets the food | F2.13 |
| A3 | Animals stand in the shallows on calm days | F2.3 |
| A4 | Where each attack clip hits (measured table, no code) | F2.5, F2.7 |
| A5 | A meal lasts as long as its clip | F1.15 or F2.13 |
| A6 | Two animals meet, call and answer | F2.18, F2.22 |
| A7 | Young cross deep water on a parent's back | F2.22 |
| A8 | Parrots sit on a calm giant | F2.8 |
| A9 | Wet animals shake dry | F2.3, F2.14 |

Build A1 and A5 first. They repair what a player sees today.

---

## A1. Food out of reach starves nobody

**What the player sees.** A steak lies behind a fence. The hungry raptor walks to the fence, tries for 5 seconds, and turns to its feeder or its hunt. It tries the steak again after 30 seconds. When you fill the feeder during its hunt, it comes to the feeder.

**Why it beats the plan.** F2.13 has the full rule: a failed path, a walk over 600 ticks or more than 2 new paths puts the target on a skip list, and a change of the ground clears it. That package is some way off, and the fault is in the game now. This is the small repair for today's code, for items and feeders. F2.13 replaces it.

- **Package:** F1.15 as a repair. **Rows:** RA80, RB59, RA96, RB84, RA116 (their wait after a failed try). **Faults:** 1, 2 and 6 of the ledger.
- **State:** two rings and one watch for each animal, on the server. Not saved: after a load the animal tries again. Nothing is sent.
- **Steps**
  1. While an animal wants to walk to food, `WalkTry` keeps the shortest distance so far.
  2. No gain of 1 block in 100 ticks with no way, or in 400 ticks with a way: the walk has failed.
  3. The goal goes into `SkippedGoals` for 600 ticks. The sensors leave it out, so the next food takes its place.
  4. When the animal knows a feeder with its food and has no target, its hunt ends.
- **Start values:** skip 600 ticks (the failed-target ring of F2.13). Watch 400 ticks (`EatCarcass.WALK_LIMIT_TICKS`). 100 ticks and 1 block are guesses. Ring of 16; F2.13 names 64.
- **Config:** `needs.food_item.skip_ticks` 600, `needs.food_item.no_way_ticks` 100.
- **Cost at 100 animals:** at most 32 number compares in a scan, once in 20 ticks. It saves path searches, because today such an animal asks again all the time.
- **GameTests:** a steak behind a fence beside a full feeder: the raptor eats at the feeder within 300 ticks. A feeder that is filled 100 ticks after the hunt began: the raptor eats there. Two feeders, the near one in a closed pen: it eats at the far one.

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

    /** Lets the animal try all goals again, for example after a gate opened or a block changed. */
    public void clear() {
        this.size = 0;
        this.next = 0;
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
 * for a time. That time is short when the path search found no way, and long when it found one,
 * because a herd mate may stand in the way for a moment.
 *
 * <p>A way round a wall can lead away from the goal first. So a walk with a known way has the long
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
     * @param hasNoWay whether the last path search found no way to the goal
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
    void anEmptyRingAndAClearedOneSkipNothing() {
        SkippedGoals goals = new SkippedGoals(2);
        assertFalse(goals.isSkipped(0, -1), "0 is a goal like any other");

        goals.skip(0, 600);
        goals.clear();
        assertFalse(goals.isSkipped(0, 0));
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

    @Test
    void anAnimalAtAWallWithNoWayGivesUp() {
        WalkTry walk = new WalkTry();
        for (int tick = 0; tick < WalkTry.NO_WAY_TICKS; tick++) {
            assertFalse(walk.hasFailed(STEAK, 5, true, tick), "tick " + tick);
        }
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
        for (int tick = 0; tick < WalkTry.HELD_TICKS; tick++) {
            assertFalse(walk.hasFailed(STEAK, 5, false, tick), "tick " + tick);
        }
        assertTrue(walk.hasFailed(STEAK, 5, false, WalkTry.HELD_TICKS));
    }

    @Test
    void anotherGoalAndALongPauseStartAgain() {
        WalkTry walk = new WalkTry();
        for (int tick = 0; tick < 90; tick++) {
            walk.hasFailed(STEAK, 5, true, tick);
        }
        assertFalse(walk.hasFailed(STEAK + 1, 5, true, 100), "another steak");

        long later = 100 + WalkTry.PAUSE_TICKS + 1;
        assertFalse(walk.hasFailed(STEAK + 1, 5, true, later), "it slept in between");
        assertFalse(walk.hasFailed(STEAK + 1, 5, true, later + 30));
    }
}
```


**Where it is called.** `Dinosaur.java`: two fields with accessors, and the item sensor (line 2929).

```java
private static final int SKIPPED_GOALS = 16;
private final SkippedGoals skippedItems = new SkippedGoals(SKIPPED_GOALS);
private final SkippedGoals skippedFeeders = new SkippedGoals(SKIPPED_GOALS);

// In canTargetFoodItem, before the diet test. The sensor, the walk and the hunt all ask it.
if (this.skippedItems.isSkipped(target.getId(), this.level().getGameTime())) {
    return false;
}
```

`SetWalkTargetToFoodItem.checkExtraStartConditions`, after the home test. The behaviour starts again in each tick, so this runs once per tick of the walk.

```java
if (!Eat.inReach(entity, this.target)
        && this.walkTry.hasFailed(
                this.target.getId(),
                Math.sqrt(entity.distanceToSqr(this.target)),
                BrainUtil.hasMemory(entity, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE),
                level.getGameTime())) {
    entity.skippedItems().skip(this.target.getId(), level.getGameTime() + SKIP_TICKS);
    BrainUtil.clearMemory(entity, MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM);
    BrainUtil.clearMemory(entity, MemoryModuleType.WALK_TARGET);
    return false;
}
```

`WalkToNearestFeeder.tick` asks its own `WalkTry` in the same way, with `this.target.asLong()` and `skippedFeeders()`, and then ends. `NearestFeederSensor.doTick` takes the right feeder and ends the hunt:

```java
// The last test of the search, in place of !feeder.isEmpty():
&& feeder.holdsFoodFor(entity)
&& !entity.skippedFeeders().isSkipped(pos.asLong(), level.getGameTime())

// After the memory is set:
if (!BrainUtil.hasMemory(entity, MemoryModuleType.ATTACK_TARGET)
        && SetHunting.knowsFeederWithFood(level, entity)) {
    BrainUtil.clearMemory(entity, MemoryModuleTypeInit.HUNTING.get());
}
```

A block change near a skipped goal (a gate opens) may call `clear()`; F2.2 has the hook for changed blocks.

---

## A2. The mouth meets the food

**What the player sees.** A Brachiosaurus stops a neck length from the pond, and its mouth goes into the water. A Tyrannosaurus does not stand on its steak. Around one feeder the animals stand on all sides that have room.

**Why it beats the plan.** F2.13 says "a stand point from which its mouth reaches" and "up to 6 goals in one path search" (audit 377). It has no numbers and no way to make the 6 goals. Here are both. The Re-Animal giraffe looks only at one layer of leaves and asks for one path per leaf; this asks for one path in all.

- **Package:** F2.13, with the neck layer of F2.11 for the last gap. **Rows:** RB35, RB36, RA116. **Fault:** 5 of the ledger.
- **State:** none. The numbers are species data.
- **Steps:** find the food (as today). Ask `standCells` for up to 6 places. Drop the ones with no ground, in a wall, in a claimed spot, or from which `meets` fails for the real height of the ground. Give the rest to one `createPath(Set, 0)`. At the end turn to the food, then eat.
- **Formula:** a place counts when |distance − ahead| ≤ slack. From each sixth of the circle the place nearest to the animal is taken.

| Species (adult) | Eat, blocks ahead | Drink, blocks ahead | Where the drink starts today |
| --- | --- | --- | --- |
| Brachiosaurus | 6.1 at 10 blocks up (`eatingtall2`, ticks 70 to 80) | 8.2 (both models) | 2.2 |
| Tyrannosaurus | 3.9 | 3.5 | 2.2 |
| Dilophosaurus | 3.1 | 2.8 | 2.2 |
| Triceratops | 2.7 | 2.9 | 2.2 |
| Gallimimus | no eat clip; 2.3 | 2.3 | 2.2 |
| Velociraptor | 1.3 | 1.6 | 2.2 |

These are model numbers. Slack 0.75 is a guess, about half a block of path error and a little neck.

- **Species data:** `body.meal_reach`: `{"eat_ahead", "drink_ahead", "slack", "low", "high"}`, for an adult, times the size ratio.
- **Cost:** about 500 (Tyrannosaurus) to 2,000 (Brachiosaurus) short steps per search, and no block read. A search runs once per meal.
- **GameTest:** a Brachiosaurus at a pond 3 blocks wide: at the touch tick of its drink the lowest point of its head is over water.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/HeadReach.java
package net.dumbcode.projectnublar.entity.dinosaur.ai;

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
     * it the one that is nearest to the animal. The caller drops the ones with no ground and gives
     * the rest to one path search, which then picks the best.
     *
     * <p>A path goal of a wide body is its corner cell, not its middle, as in vanilla's {@code
     * Path.getEntityPosAtNode}.
     *
     * @param foodX the middle of the food, as {@code foodZ}
     * @param foodZ the middle of the food
     * @param fromX where the animal is, as {@code fromZ}
     * @param fromZ where the animal is
     * @param bodyCells the block columns that the body covers on one side, 1 or more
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
            int[] cells) {
        double far = this.aheadBlocks + this.slackBlocks;
        double middle = bodyCells * HALF_CELL;
        int minX = (int) Math.ceil(foodX - far - middle);
        int maxX = (int) Math.floor(foodX + far - middle);
        int minZ = (int) Math.ceil(foodZ - far - middle);
        int maxZ = (int) Math.floor(foodZ + far - middle);
        int count = 0;

        for (int sector = 0; sector < MAX_CELLS; sector++) {
            double best = Double.POSITIVE_INFINITY;
            for (int x = minX; x <= maxX; x++) {
                for (int z = minZ; z <= maxZ; z++) {
                    double bodyX = x + middle;
                    double bodyZ = z + middle;
                    double gap = Math.hypot(bodyX - foodX, bodyZ - foodZ);
                    if (Math.abs(gap - this.aheadBlocks) > this.slackBlocks
                            || sectorOf(bodyX - foodX, bodyZ - foodZ) != sector) {
                        continue;
                    }
                    double way = Math.hypot(bodyX - fromX, bodyZ - fromZ);
                    if (way < best) {
                        best = way;
                        cells[count * NUMBERS_PER_CELL] = x;
                        cells[count * NUMBERS_PER_CELL + 1] = z;
                    }
                }
            }
            if (best < Double.POSITIVE_INFINITY) {
                count++;
            }
        }
        return count;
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

import org.junit.jupiter.api.Test;

/** Where an animal stands so that its mouth meets its food. */
class HeadReachTest {
    private static final HeadReach TYRANNOSAURUS = new HeadReach(3.5, 0.75, -1, 1);
    private static final HeadReach BRACHIOSAURUS = new HeadReach(8.2, 0.75, -1, 1);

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
        int count = TYRANNOSAURUS.standCells(0.5, 0.5, 20.5, 0.5, bodyCells, cells);

        assertEquals(HeadReach.MAX_CELLS, count);
        for (int place = 0; place < count; place++) {
            double x = cells[2 * place] + 0.5 * bodyCells;
            double z = cells[2 * place + 1] + 0.5 * bodyCells;
            double gap = Math.hypot(x - 0.5, z - 0.5);
            assertTrue(TYRANNOSAURUS.meets(gap, 0), "place " + place + " at " + gap);
        }
    }

    @Test
    void onePlaceIsOnTheSideOfTheAnimal() {
        int[] cells = newCells();
        int count = TYRANNOSAURUS.standCells(0.5, 0.5, 20.5, 0.5, 1, cells);

        int nearest = Integer.MIN_VALUE;
        for (int place = 0; place < count; place++) {
            nearest = Math.max(nearest, cells[2 * place]);
        }
        assertEquals(4, nearest, "the farthest cell to the east that still reaches");
    }

    @Test
    void placesWorkOnBothSidesOfTheWorldCentre() {
        int[] here = newCells();
        int[] there = newCells();
        int count = TYRANNOSAURUS.standCells(0.5, 0.5, 9.5, 3.5, 2, here);
        int shifted = TYRANNOSAURUS.standCells(-99.5, -99.5, -90.5, -96.5, 2, there);

        assertEquals(count, shifted);
        for (int number = 0; number < 2 * count; number++) {
            assertEquals(here[number] - 100, there[number], "number " + number);
        }
    }

    @Test
    void aReachWithNoSlackIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> new HeadReach(3, 0, 0, 1));
    }

    private static int[] newCells() {
        return new int[HeadReach.MAX_CELLS * HeadReach.NUMBERS_PER_CELL];
    }
}
```


**Where it is called.** `SetWalkTargetToWaterSource.start`, `WalkToNearestFeeder.start` (in place of `standingSpot`) and the diet-block search of F2.13. `SeekBank.findWayToFarBank` shows how the mod gives a set of goals to `createPath`. `Drink.inReach` becomes `reach.meets(distance, waterY - feetY)`.

---

## A3. Animals stand in the shallows on calm days

**What the player sees.** On a calm day a Triceratops leaves its grazing place, wades knee-deep into the pond, stands there for 10 to 30 seconds, looks round and comes out. A park pond is a place to watch animals and not only a drink.

**What it is not.** No splashing, no swimming, no lying in the water: no clip shows that.

**Why it beats the plan.** The plan uses water for a drink and as something to cross. The spec says that a Dilophosaurus "still waits by water", and no package builds it. The Re-Animal animals look for water up to the height of their own body; here the limit is the share of the body in which our animal wades (`wade_share`), so it never starts to swim.

- **Package:** F2.3 (idle pool). Drips and rings come with F2.14. **Rows:** RA32 to RA35, RB107.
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
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/need/WadeInShallows.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.need;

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
- Bearings are from the heading of the body: 90 is to the right, 180 behind. Gaps are the free space between the two bodies. End tick = clip + 20.

| Species and clip | Where it hits | Hit tick | Gap, blocks | Clip ticks |
| --- | --- | --- | --- | --- |
| Brachiosaurus `tailwhip` | 80 to 200 degrees: right flank and behind. The tail goes to the right side only | 29 | 0 to 4.5 | 50 |
| Brachiosaurus `Stomp` | −60 to 60, both front feet land | 41 | 0 to 1 | 61 |
| Brachiosaurus `Neck Attack2` | −20 to 20, head low | 21 | 2 to 6 | 46 |
| Brachiosaurus `attack1` | −30 to 45, a sweep from right to left | 34 | 1 to 5 | 75 |
| Tyrannosaurus `attack2` | −45 to 45, bites down to 0.7 blocks: for small targets | 28 | 0 to 2 | 58 |
| Velociraptor `attack1` | −45 to 45, head low | 14 | 0 to 1 | 30 |
| Gallimimus `attack1`, a peck | −30 to 30 | 7 | 0 to 1 | 21 |
| Gallimimus `attack2`, a kick to the front | −30 to 30, foot 1.7 blocks up | 10 | 0 to 1.5 | 17 |
| Dilophosaurus `attack1` | −45 to 45 | 6 | 0 to 1 | 19 |

The hit ticks of Tyrannosaurus `attack1` and Triceratops `attack1` and `attack2` are not measured: those clips use formulas. F2.5 markers give them.

**A conflict in the plan.** The clip `tailwhip` goes to the right side only. F2.7 has the test "a tail whip hits a target behind and one at each side". With this clip the left side cannot be hit. The lead's answer (2026-12-28): the test names the right side and behind, and the artist is asked for a swing to the left. With that clip both sides are dangerous.

---

## A5. A meal lasts as long as its clip

**What the player sees.** The Brachiosaurus lowers its neck, drinks while its mouth is at the water and lifts its neck again. The food goes when the mouth touches it. A frightened animal lifts its head first and then runs. A hit before the bite saves the steak.

**Why it beats the plan.** F2.5 bakes clip lengths, and F2.13 has "one serving for each bite" and a drink that refills bit by bit (audit 855). Neither says how a scared grazer gets out of an eat clip. This repair also works before F2.5 is built, and the table gives F2.5 its markers.

- **Package:** F1.15 as a repair; F2.5 later replaces the table with markers. **Rows:** RB181, RB182, RB40, RB41, RB84, RB85, RB177, RA69. **Faults:** 3 and 4.
- **State:** the tick of the meal, on the server, not saved. The clip flag is sent as today.
- **Steps:** tick 1 starts the clip. At the touch tick the animal gets one serving. At the end of the clip it goes on when it wants more and food is left, else it ends.
- **A drink follows audit 855.** Thirst falls in each tick in which `isHeadDown` is true, and never while the head goes down. When the animal is full, the clip blends out, so a small drink is short. A very thirsty animal goes on through a second round. A break keeps what it drank. Start value: a whole bar in the time that the mouth is down in one round (254 ticks for a Brachiosaurus, 72 for a Tyrannosaurus).
- **Fright, a hit of 5 % or more (audit 100):** the meal ends, and the animal walks after `fleeLiftTicks`. The blend out of the clip gets the same length. Start values: 0.6 blocks per tick, at most 20 ticks, both guesses. That is 19 ticks for a Brachiosaurus and 6 for a Tyrannosaurus.

| Drink clip | Length, ticks | Mouth touches | Mouth lifts | Today it is cut at |
| --- | --- | --- | --- | --- |
| Brachiosaurus | 415 | 83 | 337 | 100, mouth in the water |
| Tyrannosaurus | 200 | 40 | 112 | 100, mouth in the water |
| Triceratops | 142 | 11 | 78 | 100, head up |
| Velociraptor | 132 | 29 | 104 | 100, mouth in the water |
| Gallimimus | 100 | 20 | 80 | 100, right |
| Dilophosaurus | 80 | 13 | 48 | 100, in the second round, mouth just down again |

- **One clip for each meal:** the client picks `drink` or `Drinking2`, `eat1` or `eat2` by chance today (`DinoAnimator.java:786-800`). Until F2.5 the client plays the first name only for these two states.
- **Cost:** two compares per tick of a meal.
- **A longer drink in a herd:** a very thirsty Brachiosaurus holds its place at the water for up to 21 seconds. `HerdNeeds` waits for the drinkers already.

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
 * @param touchTick the first tick at which the mouth is at the food
 * @param liftTick the last tick at which the mouth is at the food
 */
public record MealClock(int clipTicks, int touchTick, int liftTick) {
    /** What happens in one tick of a meal. */
    public enum Step {
        /** Nothing: the clip goes on. */
        GO_ON,
        /** The mouth touches the food: the animal gets one serving. */
        SERVE,
        /** The head is up again, and the animal is done. */
        END
    }

    /** Checks the order of the ticks. */
    public MealClock {
        if (touchTick < 1 || liftTick < touchTick || clipTicks <= liftTick) {
            throw new IllegalArgumentException(
                    "bad meal clip: touch " + touchTick + ", lift " + liftTick + ", length "
                            + clipTicks);
        }
    }

    /**
     * Returns the clock of a clip whose touch is not measured: the mouth touches at a quarter of
     * the clip and lifts at three quarters.
     *
     * @param clipTicks the length of the clip, 4 or more
     */
    public static MealClock ofUnmeasured(int clipTicks) {
        return new MealClock(clipTicks, clipTicks / 4, clipTicks * 3 / 4);
    }

    /**
     * Returns what happens in a tick of the meal.
     *
     * @param ticks the ticks since the start, 1 in the first tick
     * @param wantsMore whether the animal would eat another serving, and there is one
     */
    public Step stepAt(int ticks, boolean wantsMore) {
        int inClip = Math.floorMod(ticks, this.clipTicks);
        if (inClip == 0) {
            return wantsMore ? Step.GO_ON : Step.END;
        }
        return inClip == this.touchTick && (wantsMore || ticks < this.clipTicks)
                ? Step.SERVE
                : Step.GO_ON;
    }

    /** Returns whether the head is down at the food in this tick of the meal. */
    public boolean isHeadDown(int ticks) {
        int inClip = Math.floorMod(ticks, this.clipTicks);
        return inClip >= this.touchTick && inClip <= this.liftTick;
    }

    /**
     * Returns how long a frightened animal takes to lift its head before it runs. The head comes up
     * at one speed for all species, so a Brachiosaurus takes longer than a Velociraptor.
     *
     * @param ticks the ticks since the start of the meal
     * @param dropBlocks how far the clip lowers the mouth, in blocks
     * @param blocksPerTick how fast the mouth comes up, above 0
     * @param mostTicks the longest time
     * @return the ticks, 0 when the head is up already
     */
    public int fleeLiftTicks(int ticks, double dropBlocks, double blocksPerTick, int mostTicks) {
        if (!this.isHeadDown(ticks)) {
            return 0;
        }
        return Math.min(mostTicks, (int) Math.ceil(dropBlocks / blocksPerTick));
    }
}
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/animation/MealClips.java
package net.dumbcode.projectnublar.entity.dinosaur.animation;

import java.util.Map;
import net.dumbcode.projectnublar.entity.dinosaur.ai.MealClock;

/**
 * When the mouth of each model touches its food or its water, measured on the clips {@code eat1}
 * and {@code drink} of the mod. The touch is the first tick with the lowest front point of the head
 * near the ground, and the lift is the last one. The eat clip of the Brachiosaurus browses, so
 * there it is the reach into the leaves.
 *
 * <p>These numbers go when the clips carry markers of their own (F2.5). A changed clip fails {@code
 * MealClipsTest}, so it is measured again.
 */
public final class MealClips {
    /** The meal of a model with no eat clip, such as the Gallimimus: one bite in three seconds. */
    private static final MealClock NO_CLIP = MealClock.ofUnmeasured(60);

    private static final Map<String, MealClock> DRINK =
            Map.of(
                    "brachiosaurus", new MealClock(415, 83, 337),
                    "brachiosaurus_sorna", new MealClock(415, 78, 343),
                    "dilophosaurus", new MealClock(80, 13, 48),
                    "gallimimus", new MealClock(100, 20, 80),
                    "triceratops", new MealClock(142, 11, 78),
                    "tyrannosaurus_rex", new MealClock(200, 40, 112),
                    "tyrannosaurus_rex_male", new MealClock(200, 39, 113),
                    "velociraptor", new MealClock(132, 29, 104),
                    "velociraptor_sorna", new MealClock(134, 26, 106));

    private static final Map<String, MealClock> EAT =
            Map.of(
                    "brachiosaurus", new MealClock(137, 46, 106),
                    "brachiosaurus_sorna", new MealClock(137, 46, 106),
                    "dilophosaurus", new MealClock(72, 22, 29),
                    "triceratops", new MealClock(134, 15, 49),
                    "tyrannosaurus_rex", new MealClock(150, 28, 106),
                    "tyrannosaurus_rex_male", new MealClock(150, 25, 107),
                    "velociraptor", new MealClock(80, 7, 62),
                    "velociraptor_sorna", new MealClock(80, 7, 62));

    private MealClips() {
        throw new AssertionError("No MealClips instances");
    }

    /**
     * Returns the times of a drink.
     *
     * @param model the path of the model that the animal draws, such as {@code triceratops}
     */
    public static MealClock drink(String model) {
        return DRINK.getOrDefault(model, NO_CLIP);
    }

    /**
     * Returns the times of a meal.
     *
     * @param model the path of the model that the animal draws
     */
    public static MealClock eat(String model) {
        return EAT.getOrDefault(model, NO_CLIP);
    }
}
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/need/ClipTimedMeal.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.need;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.MealClock;
import net.tslat.smartbrainlib.api.core.behaviour.base.ExtendedBehaviour;

/**
 * A meal that lasts as long as its clip ({@link MealClock}). The animal gets its serving
 * when its mouth touches the food, and it ends the meal with its head up. A subclass says what a
 * serving is.
 *
 * <p>Cost: two compares per tick of a meal.
 *
 * @param <E> the animal
 */
public abstract class ClipTimedMeal<E extends Dinosaur> extends ExtendedBehaviour<E> {
    private MealClock clock = MealClock.ofUnmeasured(4);
    private int ticks;
    private boolean isOver;

    /** Creates the behaviour of one animal. It ends by its clip and has no time limit. */
    protected ClipTimedMeal() {
        this.noTimeout();
    }

    /** Returns the clip times of the model that the animal draws, asked once at each start. */
    protected abstract MealClock clockOf(E animal);

    /** Gives the animal one serving and takes it from the world. Tests that it is still there. */
    protected abstract void serve(E animal);

    /** Returns whether the animal would eat one more serving, and there is one in its reach. */
    protected abstract boolean wantsMore(E animal);

    @Override
    protected void start(E animal) {
        this.clock = this.clockOf(animal);
        this.ticks = 0;
        this.isOver = false;
    }

    @Override
    protected void tick(E animal) {
        this.ticks++;
        switch (this.clock.stepAt(this.ticks, this.wantsMore(animal))) {
            case SERVE -> this.serve(animal);
            case END -> this.isOver = true;
            case GO_ON -> {}
        }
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.entity.dinosaur.ai.MealClock.Step;
import org.junit.jupiter.api.Test;

/** The course of a meal along its clip. */
class MealClockTest {
    /** The drink of the Brachiosaurus: 20.72 seconds. */
    private static final MealClock BRACHIOSAURUS_DRINK = new MealClock(415, 83, 337);

    /** The meal of the Tyrannosaurus: 7.5 seconds. */
    private static final MealClock TYRANNOSAURUS_MEAL = new MealClock(150, 28, 106);

    @Test
    void aDrinkGivesWaterAtTheTouchAndEndsWithTheHeadUp() {
        assertEquals(83, ticksOf(BRACHIOSAURUS_DRINK, Step.SERVE, 1));
        assertEquals(415, ticksOf(BRACHIOSAURUS_DRINK, Step.END, 1));
        assertTrue(BRACHIOSAURUS_DRINK.isHeadDown(100), "where today's drink is cut");
    }

    @Test
    void aHungryAnimalGetsOneServingInEachRoundOfTheClip() {
        assertEquals(28, ticksOf(TYRANNOSAURUS_MEAL, Step.SERVE, 3));
        assertEquals(450, ticksOf(TYRANNOSAURUS_MEAL, Step.END, 3));

        int servings = 0;
        for (int tick = 1; tick <= 450; tick++) {
            if (TYRANNOSAURUS_MEAL.stepAt(tick, tick < 400) == Step.SERVE) {
                servings++;
            }
        }
        assertEquals(3, servings);
    }

    @Test
    void anAnimalThatIsFullTakesNoSecondServing() {
        assertEquals(Step.GO_ON, TYRANNOSAURUS_MEAL.stepAt(150 + 28, false));
    }

    @Test
    void aFrightenedAnimalLiftsItsHeadFirst() {
        assertEquals(0, BRACHIOSAURUS_DRINK.fleeLiftTicks(20, 11, 0.6, 20), "still up");
        assertEquals(19, BRACHIOSAURUS_DRINK.fleeLiftTicks(200, 11, 0.6, 20));
        assertEquals(6, TYRANNOSAURUS_MEAL.fleeLiftTicks(40, 3.2, 0.6, 20));
        assertEquals(20, BRACHIOSAURUS_DRINK.fleeLiftTicks(200, 30, 0.6, 20), "the longest");
    }

    @Test
    void aClipWithNoMeasuredTouchTakesItsMiddleHalf() {
        MealClock clock = MealClock.ofUnmeasured(100);
        assertFalse(clock.isHeadDown(24));
        assertTrue(clock.isHeadDown(25));
        assertTrue(clock.isHeadDown(75));
        assertFalse(clock.isHeadDown(76));
    }

    @Test
    void ticksOutOfOrderAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> new MealClock(100, 0, 50));
        assertThrows(IllegalArgumentException.class, () -> new MealClock(100, 60, 50));
        assertThrows(IllegalArgumentException.class, () -> new MealClock(100, 60, 100));
    }

    /** The first tick with this step, for an animal that wants the given number of servings. */
    private static int ticksOf(MealClock clock, Step wanted, int servings) {
        int eaten = 0;
        for (int tick = 1; tick <= clock.clipTicks() * (servings + 1); tick++) {
            Step step = clock.stepAt(tick, eaten < servings);
            if (step == wanted) {
                return tick;
            }
            if (step == Step.SERVE) {
                eaten++;
            }
        }
        return -1;
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/entity/dinosaur/animation/MealClipsTest.java
package net.dumbcode.projectnublar.entity.dinosaur.animation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.util.DinoAnimationLengths;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** The meal times against the clips in the files of the mod. */
class MealClipsTest {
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
    void aDrinkLastsAsLongAsItsClip(String model) {
        assertEquals(
                lengthOf(model, AnimationChoice.DRINK), MealClips.drink(model).clipTicks(), model);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "brachiosaurus",
                "brachiosaurus_sorna",
                "dilophosaurus",
                "triceratops",
                "tyrannosaurus_rex",
                "tyrannosaurus_rex_male",
                "velociraptor",
                "velociraptor_sorna"
            })
    void aMealLastsAsLongAsItsClip(String model) {
        assertEquals(
                lengthOf(model, AnimationChoice.EAT), MealClips.eat(model).clipTicks(), model);
    }

    /** The first name of each state: {@code eat1} and {@code drink}. */
    private static int lengthOf(String model, AnimationChoice choice) {
        return DinoAnimationLengths.lengthTicks(Constants.modLoc(model), choice, 0);
    }
}
```


**Where it is called.** `Eat` and `EatFromMeatFeeder` extend `ClipTimedMeal` in place of `DelayedBehaviour`. Their `doDelayedAction` becomes `serve`, with one item at a time and `foodItem.isAlive()` first (audit 468). `clockOf` is `MealClips.eat(animal.drawnModel().getPath())`. `Drink` keeps its class: in each tick with `MealClips.drink(...).isHeadDown(ticks)` it adds a step of water, and it ends when the animal is full or the water is gone. In `Dinosaur.java:2994-3000` the numbers 100, 20 and 69 go.

---

## A6. Two animals meet, call and answer

**What the player sees.** Two Tyrannosaurus of one pair meet after a day apart. They walk up, stand nose to nose, one gives a low call, the other answers, and both go on. A pair before mating stops on its walk, faces each other and calls. When you hit one, both turn away from the scene in the same moment.

**Why it beats the plan.** The plan has five such scenes, each with its own rules: the courtship walk (D861), the greeting with an answer (D1019), the leader contest (D524), play (D107), and the lead's newest answers on Tyrannosaurus pairs and Brachiosaurus herds that meet (2026-12-27, from memory, because `research_notes/Herd and pack behaviour` is not in this checkout). One small part runs them all. No animal stands and waits for a partner that has left.

- **Package:** F2.18; used again in F2.22. **Rows:** RB24, RB25, RA58.
- **State:** one `PairAct` in the behaviour of the first animal. The second one holds a memory with the id of the first, with an end time, so it is free also when the first one is unloaded. Not saved: a load ends the act.
- **Steps:** walk up → turn → first clip → answer → done. Each tick the first animal gives the gap, the worst face angle and "may go on" (both alive, loaded, not hurt since the start, no AVOID, FIGHT or urgent need).
- **Start values**

| Scene | Gap | First clip | Answer | Rounds | Pause |
| --- | --- | --- | --- | --- | --- |
| Tyrannosaurus pair | 1.5 | `call`, 55 ticks | after 30, `speak`, 60 | 1 | 12,000 ticks (10 minutes, lead) |
| Greeting | 3 | the call of the species | after 20 to 40 (D1019) | 1 | 1,200 (plan) |
| Courtship stop | 2 | the mating call | after 30 | 2 | in the walk of 1,200 |
| Brachiosaurus herds, the two leaders | 4 | `call` | after 40 | 1 | 1,200 |

A Gallimimus only looks: answer length 0 (D1019). The gaps are guesses.

- **Cost:** one compare chain per tick for each pair in an act. At 100 animals a handful of acts run at once.
- **GameTest:** hit the second of two Tyrannosaurus in the act: both have no act memory in the next tick.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/social/PairAct.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

/**
 * An act of two animals, run by one of them: they walk up to each other, stand face to face, the
 * first one calls or moves, and the other one answers. In game two Tyrannosaurus that meet again
 * sniff at each other, and a pair calls to and fro before it mates.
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
     * The numbers of one kind of act.
     *
     * @param gapBlocks the free space between the two bodies while they face each other
     * @param faceDegrees how exactly each must look at the other
     * @param approachTicks the longest walk to each other
     * @param turnTicks the longest turn; after it they act as they stand
     * @param firstTicks the length of the first clip
     * @param answerDelayTicks from the start of the first clip to the answer
     * @param answerTicks the length of the answer; 0 for a species that only looks
     * @param rounds how many times they call and answer, 1 or more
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
            if (gapBlocks < 0 || firstTicks < 1 || answerDelayTicks < 1 || rounds < 1) {
                throw new IllegalArgumentException("bad script of a pair act");
            }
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
        return Cue.FIRST_CLIP;
    }

    /** The first clip starts at tick 0 of a round, which the turn or the round before returned. */
    private Cue act() {
        if (this.ticks == this.script.answerDelayTicks() && this.script.answerTicks() > 0) {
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
    /** Two Tyrannosaurus: a low call of 54 ticks, answered after 30. */
    private static final Script MEETING = new Script(1.5, 20, 200, 60, 54, 30, 54, 1);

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
        for (int tick = 31; tick < 84; tick++) {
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
    void aSpeciesWithNoCallOnlyLooksAndTwoRoundsCallTwice() {
        PairAct act = new PairAct(new Script(1, 20, 200, 60, 10, 5, 0, 2));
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
        assertEquals(0, answers);
    }

    private static PairAct inTheAct() {
        PairAct act = new PairAct(MEETING);
        act.tick(1.4, 0, true);
        assertEquals(Cue.FIRST_CLIP, act.tick(1.4, 0, true));
        return act;
    }
}
```


**Where it is called.** A new behaviour in the SOCIAL rung of F2.18 and in the D861 walk of F2.22. `WALK` sets a walk target for each of the two, `TURN` and `HOLD` set the look target, `FIRST_CLIP` and `ANSWER_CLIP` start the clip and the sound.

---

## A7. Young cross deep water on a parent's back

**What the player sees.** A Triceratops wades into a deep river. Its calf swims to its side, hops up and lies on its back. The two cross, and 1 to 5 seconds after the parent is on land the calf stands beside it.

**What the player does not see.** The calf does not climb: it hops up in one step, as a mob does into a boat. It stands or idles on the back.

**Why it beats the plan.** Today a young that tires or cannot get up a bank is left behind, and "what the herd does then is not built" (backlog, limits of F2.2; D1199). For water this is an answer that looks good.

- **Package:** F2.22, or a part of F2.18. **Rows:** RA76, RA77, RB104 to RB106.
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

**What the player sees.** In a jungle park a wild parrot flies down, lands on the back of a grazing Brachiosaurus or Triceratops, sits there for 20 to 40 seconds and flies off to the side. When the giant walks off, lies down or is hit, the bird goes up at once.

**Why it beats the plan.** The plan has nothing that lives with the dinosaurs. The parrots are in the game already, so this needs no art. Re-Animal asks a player's client to measure the back; Nublar has the trunk of each species as data on the server, so no message is needed.

- **Package:** F2.8 (backs), or on its own. **Rows:** RA109 to RA111, RA114, RB73 to RB75, RC59 to RC62, RC69.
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
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/PerchOnGiantGoal.java
package net.dumbcode.projectnublar.entity.dinosaur.ai;

import java.util.EnumSet;
import java.util.List;
import net.dumbcode.projectnublar.api.dinosaur.BodySpine;
import net.dumbcode.projectnublar.entity.dinosaur.BodyMass;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.HerbivoreDinosaur;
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

## A9. Wet animals shake dry

**What the player sees.** A raptor climbs out of the river, takes a few steps, stops, and shakes its whole body. With F2.14 drops fly off.

**Why it beats the plan.** The shake clips are in the mod and play by chance today, at any time. Tied to water, they mean something. The plan dries the wet skin in 20 to 60 seconds (F2.16); the shake can end it at once.

- **Package:** F2.3; drops and the end of the wet skin in F2.14 and F2.16. **Rows:** RA121 (effects from the clip).
- **Clips:** `shakebody` for Tyrannosaurus (50 ticks), Velociraptor (39) and Dilophosaurus (39). `headshake` for Triceratops (60), `shakehead` for Brachiosaurus (81). The Gallimimus has no shake clip and does nothing.
- **State:** `WetShake` for each animal, on the server, not saved. The clip goes out as a one-shot, like the watch of the sentry (`Dinosaur.ONE_SHOT`).
- **Steps:** 40 ticks in water make the animal wet. 20 to 60 ticks after it is on land it shakes at its first calm stop. After 300 ticks on land it is dry and does not shake.
- **Start values:** all guesses.
- **Config:** `behaviour.idle.shake_after_water` (true).
- **Cost:** a few compares per tick for each animal, no search.
- **GameTest:** a raptor that swam 60 ticks plays the shake once within 100 ticks on land, and a Gallimimus plays nothing.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/animation/WetShake.java
package net.dumbcode.projectnublar.entity.dinosaur.animation;

/**
 * When an animal shakes itself dry. In game a Velociraptor that climbs out of a river walks a few
 * steps, stops, and shakes its whole body once.
 *
 * <p>The animal must have been in water for a while, so a puddle on its way starts nothing. It
 * shakes only when it stands and is calm. A chase or a long walk makes it forget the shake. One
 * object per animal, server thread only. Free of the game, and it allocates nothing.
 */
public final class WetShake {
    /** An animal that was in water this long gets wet. */
    static final int WET_TICKS = 40;

    /** The shortest time on land before the shake. */
    static final int LEAST_DRIP_TICKS = 20;

    /** The longest time before it is this many ticks more, so a herd does not shake as one. */
    static final int MORE_DRIP_TICKS = 40;

    /** After this time on land the wind has dried the animal, and it does not shake. */
    static final int DRY_TICKS = 300;

    private int waterTicks;
    private boolean isWet;
    private long shakeTime;
    private long dryTime;

    /**
     * Notes where the animal is and returns whether it shakes now. Call it once per server tick.
     *
     * @param isInWater whether the animal wades or swims
     * @param isFree whether it stands, is calm and plays no other clip
     * @param now the game time
     * @param roll a random number, 0 or more and less than 1, read when the animal leaves the water
     * @return true in one tick for each time in the water at most
     */
    public boolean tick(boolean isInWater, boolean isFree, long now, double roll) {
        if (isInWater) {
            this.waterTicks++;
            this.isWet |= this.waterTicks >= WET_TICKS;
            return false;
        }
        if (this.waterTicks > 0) {
            this.waterTicks = 0;
            this.shakeTime = now + LEAST_DRIP_TICKS + (long) (roll * (MORE_DRIP_TICKS + 1));
            this.dryTime = now + DRY_TICKS;
        }
        if (!this.isWet) {
            return false;
        }
        if (now >= this.dryTime) {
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

import org.junit.jupiter.api.Test;

/** When an animal shakes itself dry. */
class WetShakeTest {
    private static final long NEVER = -1;

    @Test
    void anAnimalFromTheRiverShakesOnceWhenItStands() {
        WetShake shake = new WetShake();
        swim(shake, 100);

        assertEquals(120, firstShake(shake, 100, 400, 100, 0));
        assertEquals(NEVER, firstShake(shake, 401, 900, 401, 0), "once only");
    }

    @Test
    void aHerdDoesNotShakeAsOne() {
        WetShake shake = new WetShake();
        swim(shake, 100);

        assertEquals(160, firstShake(shake, 100, 400, 100, 0.999));
    }

    @Test
    void aPuddleStartsNothing() {
        WetShake shake = new WetShake();
        swim(shake, WetShake.WET_TICKS - 1);

        assertEquals(NEVER, firstShake(shake, 39, 400, 39, 0));
    }

    @Test
    void anAnimalThatWalksOnShakesAtItsFirstStop() {
        WetShake shake = new WetShake();
        swim(shake, 100);

        assertEquals(250, firstShake(shake, 100, 600, 250, 0));
    }

    @Test
    void afterALongWalkItIsDry() {
        WetShake shake = new WetShake();
        swim(shake, 100);

        assertEquals(NEVER, firstShake(shake, 100, 900, 100 + WetShake.DRY_TICKS, 0));
    }

    private static void swim(WetShake shake, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            shake.tick(true, true, tick, 0);
        }
    }

    /** The first shake on land, for an animal that stands from {@code standsAt} on. */
    private static long firstShake(
            WetShake shake, long from, long until, long standsAt, double roll) {
        for (long now = from; now <= until; now++) {
            if (shake.tick(false, now >= standsAt, now, roll)) {
                return now;
            }
        }
        return NEVER;
    }
}
```


**Where it is called.** `DinoOneShots.serverTick`, after the sentry check:

```java
if (this.wetShake.tick(isInWater(), mayShake(), now, this.dinosaur.getRandom().nextDouble())) {
    start(OneShotAction.SHAKE);
}
```

`isInWater()` is `waterMode()` WADE or SWIM. `mayShake()` is `sentryAllowed()` without its herd test. `OneShotAction` gets `SHAKE(AnimationChoice.SHAKE)` before `SENTRY`; its `lengthTicks` switch returns 0 for an unknown file. `AnimationChoice` gets `SHAKE(Loop.HOLD, "shakebody", "headshake", "head_shake", "shakehead")`.

---

## Decisions for the lead

Only what a player notices. Each has a recommended answer.

| # | Question | Recommended |
| --- | --- | --- |
| 1 | A3: which species stand in shallow water for pleasure? | All but the Velociraptor. The Dilophosaurus most often |
| 2 | A4: the tail of the Brachiosaurus swings to its right side only, because the clip does. Is the left flank a safe side until it turns? | Answered 2026-12-28: safe until the artist has made a swing to the left; then both sides are dangerous |
| 3 | A7: do young ride on a parent's back in deep water, and in which species? | Yes, Brachiosaurus and Triceratops. The hunters' young swim |
| 4 | A8: do wild parrots land on calm plant eaters, at most 3 on one? | Yes, on by default, with a switch |
