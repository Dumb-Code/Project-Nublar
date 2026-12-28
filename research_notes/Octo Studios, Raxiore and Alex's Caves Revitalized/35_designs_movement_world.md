# Designs: movement, eyes, water and world generation (MV1 to MV8)

Sources: `10_ror_entities_client.md` (XA) and `09_acr_client_world_data.md` (CB). All code here is written from the mechanism and the numbers, not from the mods' text. Vanilla calls were checked in the unpacked 26.2 sources. All Java blocks were compiled against the mod and their tests ran. Nothing ran in the game.

Not designed here, because another agent has them: the tail wave while walking, and the turn poses with lean and tail roll.

"Start value" means a number for the first playtest. A number with no other source is a guess and is marked so.

| Design | Title | Package | Switch |
|---|---|---|---|
| MV1 | A giant ends its old turn before it begins the new one | F2.2 | none; the slower build-up is an idea (D965) |
| MV2 | Feet step as far as the turn carries them | F2.11 | none |
| MV3 | The water trembles before the T. rex arrives | F2.14 | the water budget of F2.14, 0 = off |
| MV4 | It follows you with its eyes before it turns its head | idea | `client.eye_glance`, off (D745) |
| MV5 | Chunks generate faster: fossils look for a cave wall from near to far | F1.1 / BH.1 | none, same fossils |
| MV6 | Fossil formations: some land is rich in one animal | idea | `fossils.formation_strength` 1 = off (D542) |
| MV7 | One ground table for a herd | not worth building | - |
| MV8 | No stop at a small bend in a lane | F2.2, waits for the lead | not built until he answers |

---

## MV1. A giant ends its old turn before it begins the new one

**What the player sees.** A Brachiosaurus that turns left and changes its mind first stops the left turn and then swings right. Today 20 tonnes flip from left to right between two ticks.

**Why it beats the plan.** F2.2 has the turning circle, the slow turn on the spot and the build-up of a turn (D965). A change of side has no rule: `TurnEasing.yawStep` counts the old rate as 0 in one tick.

**Package:** F2.2. **Rows:** XA1, XA4, XA16.

**State.** None new: `turnRate` and `turnRateIn` exist in `Dinosaur`. Server only. Clients keep the eased yaw that they get.

**Rule.** A rate the other way is first braked, twice as fast as it built up (start value), and is never above the turn that the animal may make in this tick. So a runner whose circle gets wider in the same tick stays on that circle (D1100, D1111). The time of the build-up and the top turn stay those of D965.

At today's turns the body swings on by about 2 degrees for a Brachiosaurus and 8 for a running Velociraptor, and the new turn begins 2 ticks later. So a player who jumps to the other side of a raptor gains those 2 ticks.

**Cost.** One comparison per yaw change.

**Called from.** `Dinosaur.setYRot`, as today, so nothing else changes:

```diff
 // common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/social/TurnEasing.java
+    /** A turn to the wrong side ends so many times faster than a turn builds up (start value). */
+    private static final float WRONG_WAY_BRAKE = 2F;
 // yawStep
-        float base = Math.signum(previousRate) == sign ? Math.abs(previousRate) : 0F;
         float speedUp = MassRules.turnSpeedUp(maxTurn);
+        float base = Math.abs(previousRate);
+        if (previousRate * sign < 0F) {
+            float left = base - WRONG_WAY_BRAKE * speedUp;
+            if (left > 0F) {
+                return -sign * Math.min(left, (float) maxTurn);
+            }
+            base = 0F;
+        }
 // TurnEasingTest.aTurnTheOtherWayStartsFromRest becomes aTurnTheOtherWayFirstBrakes
-        assertEquals(ADULT_RAMP, TurnEasing.yawStep(30F, -10F, ADULT), EPSILON);
+        assertEquals(2F * ADULT_RAMP - 10F, TurnEasing.yawStep(30F, -10F, ADULT), EPSILON);
```

The other tests of `TurnEasing`, `TurnCircle`, `BendBrake`, `TurnWalkTest` and the body control pass with it.

**The charge of a Triceratops (G1) does not go through this rule.** Its body, its way and its horns need one heading, so the charge sets that heading and the yaw follows it. A charge that moves along one line while the body eases to it would hit beside its horns.

```java
// file: common/src/test/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/social/TurnReversalTest.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** An animal that changes its mind ends the old turn before it begins the new one. */
class TurnReversalTest {
    private static final float DELTA = 0.001F;

    @Test
    void theOldTurnRunsDownBeforeTheNewOneBegins() {
        float rate = 10F;
        for (float expected : new float[] {6F, 2F, -2F, -4F}) {
            rate = TurnEasing.yawStep(-90F, rate, 10);
            assertEquals(expected, rate, DELTA);
        }
    }

    /** The circle of a runner gets wider in one tick, while it still turns the other way. */
    @Test
    void theOldTurnIsNeverFasterThanTheAnimalMayTurnNow() {
        float rate = 10F;
        for (int tick = 0; tick < 10; tick++) {
            rate = TurnEasing.yawStep(-90F, rate, 2);
            assertTrue(Math.abs(rate) <= 2 + DELTA, "tick " + tick + ": " + rate);
        }
        assertTrue(rate < 0, "it turns back, not " + rate);
    }

    @Test
    void theNewTurnEndsAtItsYaw() {
        float left = -30F;
        float rate = 2.4F;
        for (int tick = 0; tick < 60 && left != 0F; tick++) {
            rate = TurnEasing.yawStep(left, rate, 2.4);
            left -= rate;
            assertTrue(left <= DELTA, "it passes its yaw by " + left);
        }
        assertEquals(0F, left, DELTA);
    }
}
```

**GameTest.** An adult Brachiosaurus in a left turn gets a goal on its right: the yaw rate goes through 0 and never changes by more than two fifths of its top turn in a tick.

### Idea: the turn of a heavy animal builds up more slowly

**What the player would see.** A Brachiosaurus reaches its full turn after about 15 ticks in place of 5, and comes to rest as softly. A Velociraptor stays as quick as now.

**Lead decision:** D965 gives every species the same build-up, in proportion to its top turn, so this is off.

**Rule.** `MassRules.turnSpeedUp` divides the top turn by 5. In its place: half of the animal's own acceleration ticks, held in 5 to 15 (light and medium 5, heavy 10, titanic 15). An animal with a target, or for which `Dinosaur.isRunning()` holds, keeps 5, so no chase gets slower.

**Open faults (Codex, confirmed):**
- D965 keeps the build-up of 5 ticks for all. So 5 stays the default in the code until the lead changes it.
- The turn stays below 0.5 degrees per tick for some ticks, where the feet stand still. Lowering that line would make the legs step for the rounding of the yaw on the client (0.47 degrees per tick, `DinoBodyRotationControl.followsYaw`) and break the pinned feet of F2.11. It needs a sign of a real turn, not a lower line.

A half turn on the spot would also take 5 to 10 ticks longer. That causes no false "stuck": the stuck check waits longer than that (read in the code).

---

## MV2. Feet step as far as the turn carries them

**What the player sees.** An animal that turns on the spot takes small steps while the turn starts, normal steps in the middle and small steps at the end. Its planted feet skate less while the body swings over them.

**Why it beats the plan.** Today `DinoAnimator.stepRate()` plays the walk clip at three quarters of the walk for each turn, however fast the body turns. An adult Tyrannosaurus turns about 137 degrees in one cycle of its legs, a Brachiosaurus about 200. So each planted foot is dragged round by 70 to 100 degrees. At the start and the end of a turn the legs march at full pace while the body hardly moves. F2.9 will plant the feet by leg placement near the camera; this rule also serves the far animals and gives F2.9 the right number of steps.

**Package:** F2.11, beside the standing turn (D346). **Rows:** XA34, XA42, XA43, CB149, CB150.

**State.** Client only: one smoothed number per animal on its `DinoAnimator`.

**Rule.** `rate = degrees of the body per tick * ticks of the clip / 90`, inside the leg rate limits of the animal. The degrees are smoothed: each tick 30 % of the new value. One leg cycle carries the body 90 degrees, 45 for each foot of a biped (start value).

The limits are those that the walk has. Today that is `MovementGait.MIN_ANIMATION_SPEED` to `MAX_ANIMATION_SPEED` (0.01 to 2). With F2.10 it is `gait.min_rate` (0.2) to `gait.max_rate` (2, and up to 3.5 for a hatchling).

| Adult | Turn on the spot | Walk clip | Rate today | New rate |
|---|---|---|---|---|
| Tyrannosaurus | 2.41 degrees per tick | 33.4 ticks | 0.59 | 0.89 |
| Brachiosaurus | 2.37 | 80.8 | 0.96 | 2 (it asks for 2.13) |

So the Brachiosaurus reaches its limit and turns 96 degrees per cycle. If its legs look hurried, slow the turn, not the legs.

**Cost at 100 animals.** Three multiplications per tick.

**Called from.** `DinoAnimator.followTurn()`, and delete `STEP_TURN_PACE` and `stepRate()`. `legRate(...)` stays: below 0.5 degrees per tick the feet stand.

```text
if (this.turn != TurnIntent.NONE) {
    this.stepping = true;
    this.turnPace.follow(Mth.degreesDifferenceAbs(this.dinosaur.yBodyRotO, this.dinosaur.yBodyRot));
    this.stepRate = this.turnPace.rate(this.clips.walkClip().cycleTicks(),
            MovementGait.MIN_ANIMATION_SPEED, MovementGait.MAX_ANIMATION_SPEED);
    return;
}
this.turnPace.rest();
// then the present test that ends the stepping
```

**Honest limits.** The walk clip swings the feet fore and aft, not round the body. The number of steps is right, but each foot still slides a little until F2.9 plants it. A real side step needs a clip that only the artist makes; this design does not need it.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/animation/TurnPace.java
package net.dumbcode.projectnublar.entity.dinosaur.animation;

/**
 * The pace of the legs while the animal turns where it stands: the walk clip goes as far as the
 * body turns, so a slow turn has slow steps. Client thread only.
 */
final class TurnPace {
    /** One cycle of the legs carries the body so far round, in degrees (start value). */
    static final double DEGREES_PER_CYCLE = 90;

    /** Each tick the pace takes over this share of the new turn (start value). */
    private static final double FOLLOW = 0.3;

    private double degreesPerTick;
    private boolean isTurning;

    /**
     * Takes the turn of this tick. The first tick of a turn counts in full.
     *
     * @param bodyTurn how far the drawn body turned in this tick, in degrees, 0 or more
     */
    void follow(double bodyTurn) {
        this.degreesPerTick =
                this.isTurning
                        ? this.degreesPerTick + FOLLOW * (bodyTurn - this.degreesPerTick)
                        : bodyTurn;
        this.isTurning = true;
    }

    /** The animal does not turn on the spot: the next turn begins anew. */
    void rest() {
        this.isTurning = false;
        this.degreesPerTick = 0;
    }

    /**
     * Returns the rate at which the walk clip steps through the turn. Past a limit the legs do not
     * keep up with the body, and the feet slide for the rest.
     *
     * @param cycleTicks the length of the clip in ticks; 0 or less when it is not known
     * @param slowest the lowest leg rate of the animal
     * @param fastest its highest leg rate, which is more for a young one
     * @return the rate; 1 for a clip with no known length
     */
    double rate(int cycleTicks, double slowest, double fastest) {
        if (cycleTicks <= 0) {
            return 1;
        }
        return Math.clamp(this.degreesPerTick * cycleTicks / DEGREES_PER_CYCLE, slowest, fastest);
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/entity/dinosaur/animation/TurnPaceTest.java
package net.dumbcode.projectnublar.entity.dinosaur.animation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.TurnEasing;
import org.junit.jupiter.api.Test;

/** The legs of an animal that turns where it stands go as far as its body turns. */
class TurnPaceTest {
    /** The walk clip of the Tyrannosaurus, and its turn on the spot. */
    private static final int CYCLE_TICKS = 33;

    private static final double TOP_TURN = 2.41;
    private static final double SLOWEST = 0.01;
    private static final double FASTEST = 2;

    /** With its slow start and its slow end, as the server turns the animal. */
    @Test
    void aWholeTurnTakesOneCycleForEachNinetyDegrees() {
        TurnPace pace = new TurnPace();
        float left = 180F;
        float step = 0F;
        double cycles = 0;
        while (left > 0.01F) {
            step = TurnEasing.yawStep(left, step, TOP_TURN);
            left -= step;
            pace.follow(step);
            cycles += pace.rate(CYCLE_TICKS, SLOWEST, FASTEST) / CYCLE_TICKS;
        }
        assertEquals(2, cycles, 0.1);
    }

    @Test
    void theStepsGetSlowerWithTheTurnAndDoNotJump() {
        TurnPace pace = new TurnPace();
        pace.follow(3);
        double before = pace.rate(30, SLOWEST, FASTEST);
        for (int tick = 0; tick < 20; tick++) {
            pace.follow(0.5);
            double now = pace.rate(30, SLOWEST, FASTEST);
            assertTrue(now <= before, "faster in a slower turn");
            assertTrue(before - now <= 0.31, "it jumps from " + before + " to " + now);
            before = now;
        }
        assertEquals(1 / 6.0, before, 0.01);
    }

    /** A Brachiosaurus asks for more than an adult may step. A hatchling may step faster. */
    @Test
    void theLegsKeepTheLimitsOfTheAnimal() {
        TurnPace pace = new TurnPace();
        pace.follow(12);
        assertEquals(FASTEST, pace.rate(80, SLOWEST, FASTEST));
        assertEquals(3.5, pace.rate(80, 0.2, 3.5));
        pace.rest();
        pace.follow(0);
        assertEquals(0.2, pace.rate(80, 0.2, 3.5));
        assertEquals(1, pace.rate(0, SLOWEST, FASTEST), "a clip with no known length");
    }

    @Test
    void aNewTurnForgetsTheLastOne() {
        TurnPace pace = new TurnPace();
        pace.follow(6);
        pace.rest();
        pace.follow(1.5);
        assertEquals(0.5, pace.rate(30, SLOWEST, FASTEST), 0.0001);
    }
}
```

---

## MV3. The water trembles before the T. rex arrives

**What the player sees.** A player stands beside a cauldron of water or a pond. Small rings start on the water, stop, and start again, in time with steps that he cannot hear yet. Then the ground shakes and the Tyrannosaurus walks out of the trees. An adult Triceratops and an adult Brachiosaurus do the same.

**Why it beats the plan.** The feature spec ("Water ripples near large animals": yes for T. rex, Triceratops, Brachiosaurus) and the art list ("Ripples when a large dinosaur is near water", F2.14) promise it, but F2.14 only has rules for a body part that crosses the water (D339). No rule exists for footfalls beside water. The first weak rings show at about 27 blocks and the step sound at 20, so they are a real warning.

**Lead decision (2026-12-28):** the steps reach 32 blocks, and the first weak rings show at about 27.

**Package:** F2.14. **Rows:** CB152, CB205, XA68, XA144 (its fault avoided: nothing is spawned per frame).

**What the plan has already, and this design only uses:**
- **The footfall.** The gait clock of F2.10 starts each footstep key once, for the walk and the run, in view or not, forward and backward, and the key names the foot (D409, D993). Dust, prints, the step sound (F2.15) and the shake (B4) hang on that one event. The rings do too. This design has no clock of its own.
- **The water budget.** `effects.water_spray_budget` (16 per tick, nearest first, the rest dropped, 0 = none) holds for all water sprites together. F2.14 has the rule and no code yet; `WaterBudget` below is that code, and splashes, wakes and foam ask it too.
- **The ring sprite.** It lies flat and takes the water colour of the biome (audits 96 and 117).

**State.** Client only, nothing saved, no packet.

**Rule.**
1. **Wave.** A footfall of a living, grown animal of the three species that stands on the ground starts one ring at the foot. A swimmer starts none. The ring runs out at 1.6 blocks per tick (guess: it reads as "just after the step").
2. **Strength** at distance `d`: `(1 - d / 32)^2`. Below 0.02, which is beyond about 27 blocks, nothing shows.
3. **At most 8 rings run at once.** In a herd those stay whose feet landed nearest to the camera.
4. **Water near the camera.** Still water with air above, and water cauldrons, within 8 blocks sideways, 3 below and 2 above. Water under a lily pad, a block or the top half of a slab does not count. The blocks are read only while a ring runs, and at most once every 20 ticks, also when there is no water.
5. **Sprites.** A cell answers by chance: half of the strength for open water, three times the strength for a cauldron. So a cauldron always answers within about 13 blocks, and at 24 blocks to about one step in five. Just before the sprite the cell is read again, so no ring shows where the water was taken away or covered.
6. **Another level.** The rings and the water are forgotten when the client gets another level.

**A line of the plan that must change.** F2.14 says that a ring starts "only when" a part of the body crosses the surface. It needs the second case: the step of a giant beside the water.

**Config.** None new. The budget at 0 switches it off, and so does the effect switch of a species (D436).

**Cost at 100 animals.** While a giant steps near the player: at most about 2,000 block reads per second (17 x 17 x 6 cells and the block above each water), dry or wet. For each of at most 320 cells and 8 rings per tick one squared distance and two comparisons; only a cell that the ring crosses takes a square root. With no giant near: nothing.

**Called from.**

```text
// the footfall event of F2.10 and F2.15, where the step sound starts
WaterTremor.client().footfall(animal, footPlace, cameraPlace);

// at the end of each client tick, beside WorkLoops.clientTick on both loaders
if (minecraft.level != null && !minecraft.isPaused()) {
    Vec3 camera = minecraft.gameRenderer.mainCamera().position();
    WaterTremor.client().clientTick(minecraft.level, camera, WaterBudget.client());
    // last of all water effects of the tick:
    WaterBudget.client().drawAll((particle, x, y, z) ->
            minecraft.level.addParticle(particle, x, y, z, 0, 0, 0));
}

// where SkinReload.levelLeft() is called: AFTER_CLIENT_LEVEL_CHANGE on Fabric,
// LevelEvent.Unload of a client level on NeoForge
WaterTremor.client().clear();
WaterBudget.client().clear();
```

**Honest limits.** `RING` is vanilla's fishing wake. It faces the camera and has no biome colour, so it is a stand-in for tests and not for a release. The ring particle of F2.14 takes its place. Until F2.10 has the footstep keys of a clip, no ring shows for it.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/client/particle/TremorWave.java
package net.dumbcode.projectnublar.client.particle;

/**
 * One ring that a heavy footfall sends out over the ground. Water that it reaches trembles.
 *
 * @param x the place of the foot along x
 * @param y its height
 * @param z its place along z
 * @param startTick the client tick in which the foot landed
 */
record TremorWave(double x, double y, double z, long startTick) {
    /** Water further than this from the foot stays still, in blocks (lead, 2026-12-28). */
    static final double RANGE_BLOCKS = 32;

    /** How fast the ring runs out, in blocks per tick (guess). */
    static final double BLOCKS_PER_TICK = 1.6;

    /** A weaker tremble is not worth a sprite. The first weak rings show at about 27 blocks. */
    static final double WEAKEST = 0.02;

    /** Returns the square of the distance of a place from the foot, in blocks. */
    double distanceToSqr(double toX, double toY, double toZ) {
        double dx = toX - this.x;
        double dy = toY - this.y;
        double dz = toZ - this.z;
        return dx * dx + dy * dy + dz * dz;
    }

    /** Returns whether the ring crosses a place in this tick, by the square of its distance. */
    boolean reaches(double distanceSqr, long tick) {
        double inner = (tick - this.startTick) * BLOCKS_PER_TICK;
        double outer = inner + BLOCKS_PER_TICK;
        return distanceSqr > inner * inner && distanceSqr <= outer * outer;
    }

    /** Returns whether the ring has left its range. */
    boolean isOver(long tick) {
        return (tick - this.startTick) * BLOCKS_PER_TICK > RANGE_BLOCKS;
    }

    /** Returns how much water trembles at a distance: 1 at the foot, 0 where nothing shows. */
    static double strength(double distance) {
        double near = Math.max(0, 1 - distance / RANGE_BLOCKS);
        double strength = near * near;
        return strength < WEAKEST ? 0 : strength;
    }
}
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/client/particle/WaterCells.java
package net.dumbcode.projectnublar.client.particle;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

/**
 * The open water near the camera: still water and water cauldrons with air above. It reads the
 * blocks once a second at most, also when it finds no water. Client thread only.
 */
final class WaterCells {
    /** What {@link #surfaceOf} gives for a block with no open water. */
    static final double NO_WATER = Double.NaN;

    /** The blocks are read again after this time, in ticks. */
    static final int LIFE_TICKS = 20;

    private static final int RADIUS = 8;
    private static final int BELOW = 3;
    private static final int ABOVE = 2;

    /** Room for one full layer of water, 17 by 17 cells. */
    private static final int MOST_CELLS = 320;

    private static final long NEVER = Long.MIN_VALUE;

    private final long[] places = new long[MOST_CELLS];
    private final double[] surfaces = new double[MOST_CELLS];
    private int count;
    private long readTick = NEVER;

    /** Forgets the water, for another level. */
    void clear() {
        this.count = 0;
        this.readTick = NEVER;
    }

    /** Reads the water round the camera when the last reading is too old, whatever it found. */
    void refresh(BlockGetter level, BlockPos camera, long tick) {
        if (this.readTick != NEVER && tick - this.readTick < LIFE_TICKS) {
            return;
        }
        this.readTick = tick;
        this.count = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dy = ABOVE; dy >= -BELOW; dy--) {
            for (int dx = -RADIUS; dx <= RADIUS; dx++) {
                for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                    pos.setWithOffset(camera, dx, dy, dz);
                    double surface = surfaceOf(level, pos);
                    if (!Double.isNaN(surface) && this.count < MOST_CELLS) {
                        this.places[this.count] = pos.asLong();
                        this.surfaces[this.count] = surface;
                        this.count++;
                    }
                }
            }
        }
    }

    /** Returns how many cells with open water there are. */
    int count() {
        return this.count;
    }

    /** Returns the packed position of a cell. */
    long place(int cell) {
        return this.places[cell];
    }

    /** Returns the height of the water in a cell, in the world. */
    double surface(int cell) {
        return this.surfaces[cell];
    }

    /**
     * Returns the height of the open water in a block, in the world, or {@link #NO_WATER}. Water
     * under a block, and water in a block whose own shape covers it, is not open.
     *
     * @param pos the block
     */
    static double surfaceOf(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        double height = waterHeight(state);
        if (height == 0
                || !level.getBlockState(pos.above()).isAir()
                || !isCauldron(state)
                        && state.getCollisionShape(level, pos).max(Direction.Axis.Y) >= height) {
            return NO_WATER;
        }
        return pos.getY() + height;
    }

    /** Returns whether a block is a cauldron with water. */
    static boolean isCauldron(BlockState state) {
        return state.is(Blocks.WATER_CAULDRON);
    }

    /** The height of the still water in a block above its floor, 0 for none. */
    private static double waterHeight(BlockState state) {
        if (isCauldron(state)) {
            // Vanilla fills a cauldron to 6 pixels and 3 more for each level.
            return (6 + 3 * state.getValue(LayeredCauldronBlock.LEVEL)) / 16.0;
        }
        FluidState fluid = state.getFluidState();
        return fluid.isSourceOfType(Fluids.WATER) ? fluid.getOwnHeight() : 0;
    }
}
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/client/particle/WaterBudget.java
package net.dumbcode.projectnublar.client.particle;

import net.minecraft.core.particles.ParticleOptions;

/**
 * The one budget of all water sprites of a client tick (F2.14): rings, splashes, wakes, foam and
 * bubbles ask here. At the end of the tick the ones nearest to the camera are drawn, and the rest
 * is dropped and never queued. Client thread only.
 */
public final class WaterBudget {
    /** The default of {@code effects.water_spray_budget}. */
    static final int DEFAULT_SPRITES = 16;

    private static final WaterBudget CLIENT = new WaterBudget(DEFAULT_SPRITES);

    /** The nearest sprites of this tick, nearest first; the places past {@link #count} are free. */
    private final Sprite[] sprites;

    private int count;

    /**
     * Creates an empty budget.
     *
     * @param mostSprites how many sprites a tick draws at most; 0 draws no water sprite
     */
    WaterBudget(int mostSprites) {
        this.sprites = new Sprite[mostSprites];
        for (int i = 0; i < mostSprites; i++) {
            this.sprites[i] = new Sprite();
        }
    }

    /** Returns the budget of this client. */
    public static WaterBudget client() {
        return CLIENT;
    }

    /** One wish for a sprite. Its object is used again. */
    private static final class Sprite {
        private ParticleOptions particle;
        private double x;
        private double y;
        private double z;
        private double distanceSqr;
    }

    /** Draws one sprite. */
    @FunctionalInterface
    public interface Sink {
        /** Draws a particle at a place in the world. */
        void draw(ParticleOptions particle, double x, double y, double z);
    }

    /**
     * Asks for a sprite in this tick.
     *
     * @param particle what to draw
     * @param x the place in the world
     * @param y the same, up
     * @param z the same
     * @param distanceSqr the square of its distance to the camera, in blocks
     */
    public void ask(ParticleOptions particle, double x, double y, double z, double distanceSqr) {
        int place = this.count;
        while (place > 0 && this.sprites[place - 1].distanceSqr > distanceSqr) {
            place--;
        }
        if (place == this.sprites.length) {
            return;
        }
        int last = Math.min(this.count, this.sprites.length - 1);
        Sprite sprite = this.sprites[last];
        System.arraycopy(this.sprites, place, this.sprites, place + 1, last - place);
        this.sprites[place] = sprite;
        this.count = last + 1;
        sprite.particle = particle;
        sprite.x = x;
        sprite.y = y;
        sprite.z = z;
        sprite.distanceSqr = distanceSqr;
    }

    /** Draws the sprites of this tick, nearest first, and begins the next tick with none. */
    public void drawAll(Sink sink) {
        for (int i = 0; i < this.count; i++) {
            Sprite sprite = this.sprites[i];
            sink.draw(sprite.particle, sprite.x, sprite.y, sprite.z);
        }
        clear();
    }

    /** Drops every wish. */
    public void clear() {
        this.count = 0;
    }
}
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/client/particle/WaterTremor.java
package net.dumbcode.projectnublar.client.particle;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;

/**
 * The rings on still water and in water cauldrons near the player when a giant steps. Client thread
 * only. With no giant near it reads no block.
 */
public final class WaterTremor {
    /** At most so many rings run at once: those whose feet landed nearest to the camera. */
    static final int MOST_WAVES = 8;

    /** The species whose footfalls the water shows (feature spec, "Water ripples"). */
    private static final Set<String> GIANTS =
            Set.of("tyrannosaurus_rex", "triceratops", "brachiosaurus");

    /** A foot further than this from the camera reaches no water that is looked at, in blocks. */
    private static final double FARTHEST_FOOT_BLOCKS = 40;

    /** A cell of open water answers with this share of the strength as its chance. */
    private static final double OPEN_WATER_CHANCE = 0.5;

    /** A cauldron is one cell alone, so it answers more surely. */
    private static final double CAULDRON_CHANCE = 3;

    /** Room for a sprite inside the walls of a cauldron, in blocks. */
    private static final double CAULDRON_SPREAD = 0.5;

    private static final double LIFT = 0.02;

    /** A stand-in for tests, which faces the camera. The ring particle of F2.14 takes its place. */
    private static final ParticleOptions RING = ParticleTypes.FISHING;

    private static final WaterTremor CLIENT = new WaterTremor();

    private final List<TremorWave> waves = new ArrayList<>(MOST_WAVES);
    private final WaterCells cells = new WaterCells();
    private long tick;

    private WaterTremor() {}

    /** Returns the rings of this client. */
    public static WaterTremor client() {
        return CLIENT;
    }

    /**
     * Starts a ring for the footfall of a giant near the camera.
     *
     * @param animal the animal whose foot lands
     * @param foot where the foot lands
     * @param camera where the camera is
     */
    public void footfall(Dinosaur animal, Vec3 foot, Vec3 camera) {
        if (!animal.isAlive()
                || !animal.onGround()
                || !animal.isAdult()
                || foot.distanceToSqr(camera) > FARTHEST_FOOT_BLOCKS * FARTHEST_FOOT_BLOCKS
                || !GIANTS.contains(EntityType.getKey(animal.getType()).getPath())) {
            return;
        }
        keepNearest(this.waves, new TremorWave(foot.x, foot.y, foot.z, this.tick), camera);
    }

    /** Adds a wave. With no place free it takes that of the farthest one, or is dropped. */
    static void keepNearest(List<TremorWave> waves, TremorWave wave, Vec3 camera) {
        if (waves.size() < MOST_WAVES) {
            waves.add(wave);
            return;
        }
        int farthest = 0;
        for (int i = 1; i < waves.size(); i++) {
            if (toCameraSqr(waves.get(i), camera) > toCameraSqr(waves.get(farthest), camera)) {
                farthest = i;
            }
        }
        if (toCameraSqr(wave, camera) < toCameraSqr(waves.get(farthest), camera)) {
            waves.set(farthest, wave);
        }
    }

    private static double toCameraSqr(TremorWave wave, Vec3 camera) {
        return wave.distanceToSqr(camera.x, camera.y, camera.z);
    }

    /**
     * Runs once in each client tick in which the game is not paused, after the animals moved.
     *
     * @param level the level of the player
     * @param camera where the camera is
     * @param budget takes the sprites
     */
    public void clientTick(ClientLevel level, Vec3 camera, WaterBudget budget) {
        long now = this.tick;
        this.waves.removeIf(wave -> wave.isOver(now));
        if (!this.waves.isEmpty()) {
            this.cells.refresh(level, BlockPos.containing(camera), now);
            for (int cell = 0; cell < this.cells.count(); cell++) {
                for (int i = 0; i < this.waves.size(); i++) {
                    tremble(level, camera, budget, this.waves.get(i), cell);
                }
            }
        }
        this.tick++;
    }

    /** Forgets the rings and the water, for another level. */
    public void clear() {
        this.waves.clear();
        this.cells.clear();
    }

    /** Asks for a small ring on one cell when the wave crosses it now. */
    private void tremble(
            ClientLevel level, Vec3 camera, WaterBudget budget, TremorWave wave, int cell) {
        long place = this.cells.place(cell);
        double x = BlockPos.getX(place) + 0.5;
        double y = this.cells.surface(cell);
        double z = BlockPos.getZ(place) + 0.5;
        double distanceSqr = wave.distanceToSqr(x, y, z);
        if (!wave.reaches(distanceSqr, this.tick)) {
            return;
        }
        double strength = TremorWave.strength(Math.sqrt(distanceSqr));
        RandomSource random = level.getRandom();
        double roll = random.nextDouble();
        if (roll >= strength * CAULDRON_CHANCE) {
            return;
        }
        // The water can be gone or covered since the cells were read.
        BlockPos pos = BlockPos.of(place);
        boolean isCauldron = WaterCells.isCauldron(level.getBlockState(pos));
        if (!isCauldron && roll >= strength * OPEN_WATER_CHANCE
                || WaterCells.surfaceOf(level, pos) != y) {
            return;
        }
        double spread = isCauldron ? CAULDRON_SPREAD : 1;
        double toX = x + (random.nextDouble() - 0.5) * spread;
        double toZ = z + (random.nextDouble() - 0.5) * spread;
        budget.ask(RING, toX, y + LIFT, toZ, camera.distanceToSqr(toX, y, toZ));
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/client/particle/TremorWaveTest.java
package net.dumbcode.projectnublar.client.particle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class TremorWaveTest {
    private static final TremorWave WAVE = new TremorWave(0, 64, 0, 100);

    @Test
    void theRingCrossesEachPlaceOnceAndTheNearOneFirst() {
        assertEquals(1, crossings(5));
        assertEquals(1, crossings(27));
        assertTrue(WAVE.reaches(1, 100));
        assertFalse(WAVE.reaches(20 * 20, 100));
        assertTrue(WAVE.reaches(20 * 20, 112));
    }

    /** The lead's choice: the first weak rings show at about 27 blocks, before the step sounds. */
    @Test
    void theFirstWeakRingsShowAtTwentySevenBlocks() {
        assertEquals(1, TremorWave.strength(0));
        assertEquals(0.25, TremorWave.strength(16), 0.0001);
        assertTrue(TremorWave.strength(27) > 0);
        assertEquals(0, TremorWave.strength(28));
    }

    @Test
    void theRingEndsAtItsRange() {
        assertFalse(WAVE.isOver(120));
        assertTrue(WAVE.isOver(121));
    }

    /** Eight far animals of a herd step first, then the one beside the player, then a far one. */
    @Test
    void aHerdKeepsTheNearestSteps() {
        List<TremorWave> waves = new ArrayList<>();
        for (int i = 0; i < WaterTremor.MOST_WAVES; i++) {
            WaterTremor.keepNearest(waves, new TremorWave(20 + i, 64, 0, i), Vec3.ZERO);
        }
        TremorWave near = new TremorWave(3, 64, 0, 9);
        WaterTremor.keepNearest(waves, near, Vec3.ZERO);
        WaterTremor.keepNearest(waves, new TremorWave(31, 64, 0, 10), Vec3.ZERO);
        assertEquals(WaterTremor.MOST_WAVES, waves.size());
        assertTrue(waves.contains(near));
        assertTrue(waves.stream().allMatch(wave -> wave.x() < 27), "the farthest one goes");
    }

    private static int crossings(double distance) {
        int count = 0;
        for (long tick = WAVE.startTick(); !WAVE.isOver(tick); tick++) {
            count += WAVE.reaches(distance * distance, tick) ? 1 : 0;
        }
        return count;
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/client/particle/WaterCellsTest.java
package net.dumbcode.projectnublar.client.particle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.material.FluidState;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Which water near the player can show a ring, and how often the blocks are read for it. */
class WaterCellsTest {
    private static final BlockPos CAMERA = new BlockPos(0, 65, 0);
    private static final BlockPos POND = new BlockPos(3, 63, 0);

    private final Land land = new Land();
    private final WaterCells cells = new WaterCells();

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /** 17 by 17 columns and 6 layers, once a second and not in each tick. */
    @Test
    void dryLandIsReadOnceASecondToo() {
        for (int tick = 0; tick < 100; tick++) {
            this.cells.refresh(this.land, CAMERA, tick);
        }
        assertEquals(0, this.cells.count());
        assertEquals(5 * 17 * 17 * 6, this.land.reads);
    }

    @Test
    void aPondAndACauldronAreFound() {
        this.land.blocks.put(POND, Blocks.WATER.defaultBlockState());
        BlockPos cauldron = new BlockPos(-2, 64, 1);
        this.land.blocks.put(
                cauldron,
                Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
        this.cells.refresh(this.land, CAMERA, 0);
        assertEquals(2, this.cells.count());
        assertEquals(64 + 15 / 16.0, WaterCells.surfaceOf(this.land, cauldron), 1.0E-6);
        assertEquals(63 + 8 / 9.0, WaterCells.surfaceOf(this.land, POND), 1.0E-6);
    }

    @Test
    void coveredWaterIsNotOpen() {
        this.land.blocks.put(POND, Blocks.WATER.defaultBlockState());
        this.land.blocks.put(POND.above(), Blocks.LILY_PAD.defaultBlockState());
        assertTrue(Double.isNaN(WaterCells.surfaceOf(this.land, POND)), "under a lily pad");

        this.land.blocks.remove(POND.above());
        this.land.blocks.put(POND, slab(SlabType.TOP));
        assertTrue(Double.isNaN(WaterCells.surfaceOf(this.land, POND)), "under a slab top");
        this.land.blocks.put(POND, slab(SlabType.BOTTOM));
        assertEquals(63 + 8 / 9.0, WaterCells.surfaceOf(this.land, POND), 1.0E-6);
    }

    @Test
    void anotherLevelIsReadAtOnce() {
        this.land.blocks.put(POND, Blocks.WATER.defaultBlockState());
        this.cells.refresh(this.land, CAMERA, 0);
        this.cells.clear();
        this.cells.refresh(new Land(), CAMERA, 1);
        assertEquals(0, this.cells.count());
    }

    private static BlockState slab(SlabType half) {
        return Blocks.STONE_SLAB
                .defaultBlockState()
                .setValue(SlabBlock.TYPE, half)
                .setValue(SlabBlock.WATERLOGGED, true);
    }

    /** Air, but for the blocks that a test puts there. It counts its reads. */
    private static final class Land implements BlockGetter {
        private final Map<BlockPos, BlockState> blocks = new HashMap<>();
        private int reads;

        @Override
        public BlockState getBlockState(BlockPos pos) {
            this.reads++;
            return this.blocks.getOrDefault(pos, Blocks.AIR.defaultBlockState());
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return getBlockState(pos).getFluidState();
        }

        @Override
        public @Nullable BlockEntity getBlockEntity(BlockPos pos) {
            return null;
        }

        @Override
        public int getHeight() {
            return 384;
        }

        @Override
        public int getMinY() {
            return -64;
        }
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/client/particle/WaterBudgetTest.java
package net.dumbcode.projectnublar.client.particle;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.core.particles.ParticleTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** All water effects of a tick share one number of sprites, and the nearest ones win. */
class WaterBudgetTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void theNearestSpritesAreDrawnWhateverAskedFirst() {
        WaterBudget budget = new WaterBudget(3);
        for (double distance : new double[] {9, 4, 7, 1, 8, 2}) {
            ask(budget, distance);
        }
        assertEquals(List.of(1.0, 2.0, 4.0), draw(budget));
        assertEquals(List.of(), draw(budget), "nothing waits for the next tick");
    }

    @Test
    void aBudgetOfNoneDrawsNothing() {
        WaterBudget budget = new WaterBudget(0);
        ask(budget, 1);
        assertEquals(List.of(), draw(budget));
    }

    private static void ask(WaterBudget budget, double distance) {
        budget.ask(ParticleTypes.SPLASH, distance, 0, 0, distance * distance);
    }

    private static List<Double> draw(WaterBudget budget) {
        List<Double> drawn = new ArrayList<>();
        budget.drawAll((_, x, _, _) -> drawn.add(x));
        return drawn;
    }
}
```

**Client GameTests.** Both loaders:
- A water cauldron and an adult T. rex that walks past at 12 blocks: at least one ring in 200 ticks, inside the cauldron and at its water. A running T. rex: one ring per footfall at most. A Gallimimus on the same way, and a T. rex that swims: none.
- The cauldron is emptied while the T. rex walks: no ring after that tick. A slab over a pond: none.
- A wading Triceratops and the walking T. rex together: never more than 16 water sprites in a tick, and those of the nearer one first.
- The player goes to the Nether during a ring: no ring there.

---

## MV4. It follows you with its eyes before it turns its head

**Idea, in no package.**

**Open faults (Codex, confirmed):**
- "A resting animal" is wrong: rule 5 excludes rest. It is a standing or slow animal that is awake.
- It must follow the look target of the brain (`DinosaurLookAtTarget`, and CO8 in `36_designs_combat.md`), not the nearest player. Else the eyes and the head look at two things.
- The night shine keeps the pupils where the artist painted them (`EyeshineMask`, `DinoGlowLayer`). A moved pupil under it shows twice. Both need the same moved picture, or no glance while the eyes shine.
- With 100 animals in reach it is up to 100 more drawing passes. Not measured.

**What the player sees.** A resting or slow animal within 16 blocks moves its pupils toward a player who walks past. The head look of F2.11 waits until the player leaves the side of its view: until then only the eyes move.

**Why it beats the plan.** F2.11 has "head goes first" and blinking (D745). Moving pupils wait because no model has a pupil bone. This needs no bone and no new art: the pupil is one or two dark columns in an eye of 4 to 5 columns, so code can move it by one texel in the existing eye picture. It is a small effect. At more than 16 blocks a texel cannot be seen, so nothing is drawn there.

**Lead decision:** D745 says that moving pupils wait. Until he answers, `client.eye_glance` stays off.

**Would belong to:** F2.11. **Rows:** CB193, CB155.

**State.** Client only: one glance value per animal. Per skin: one extra texture part for "toward the nose" and one for "toward the tail", made once like the eyelids (one mask per frame at most).

**Rule.**
1. The bearing of the nearest player from the head, relative to the drawn head yaw. The eyes look straight aside, at 90 degrees. A player more than 30 degrees ahead of that (a bearing under 60) draws the pupil one texel toward the nose, one more than 30 behind it (over 120) toward the tail. It comes back within 18 degrees of straight aside (start values).
2. A pupil moves only when a coloured texel stays on both sides of it. So the pupil of the T. rex (columns 1 and 2 of 0 to 4) moves only one way, and an eye that is too narrow never moves.
3. The highlight stays where the artist painted it.
4. While the glance alone reaches the player (a bearing of 60 to 120 degrees, and 30 more on each side), the head look of F2.11 does not start for him. A target of CO8 (`36_designs_combat.md`) goes through the same order: eyes first, then the head.
5. Never at rest, in death, with closed lids, or with a pigment condition: the eye colours of those are in the baked skin.

**Drawing.** As `DinoEyelidLayer`: a masked pass on the few eye bones, order 1, only while the pupils are not in the middle. The picture must take its iris colour from the same source as the baked skin (`EyeshineMask.isIris` marks the texels, `BakeLayer.movesTo` gives the colour shift).

**Which way is "forward" in the picture.** The face knows: compare `z` of the corners (u0, v0) and (u1, v0) of the `ModelSurface.Face` under the eye. The animal looks toward -z, so the smaller `z` is the nose side.

**Cost at 100 animals.** One extra masked pass over 1 to 4 small bones for each animal within 16 blocks that glances. Measure with 10 near animals before it goes on by default.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/client/renderer/mask/PupilShift.java
package net.dumbcode.projectnublar.client.renderer.mask;

import java.util.Arrays;

/**
 * Moves the painted pupils of an eyes layer by one texel, so that a model with no pupil bone can
 * glance aside. The iris takes the place that a pupil leaves. A pupil moves only when some iris
 * stays on both sides of it, and a highlight never moves. Pure.
 */
public final class PupilShift {
    /** A painted texel is pupil when its brightest channel is no higher than this. */
    private static final int PUPIL_MAX = 44;

    /** A painted texel is highlight when its darkest channel is no lower than this. */
    private static final int HIGHLIGHT_MIN = 220;

    private static final int CHANNEL = 0xFF;

    private PupilShift() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the texels that change when every pupil of a region moves by one column.
     *
     * @param argb the texels of the eyes layer as ARGB, row by row
     * @param width the width of the layer in texels
     * @param left the first column of the region of one eye
     * @param top its first row
     * @param columns how many columns the region has
     * @param rows how many rows the region has
     * @param step 1 to move toward higher columns, -1 toward lower ones
     * @return a picture of the region, row by row: the new colour of each changed texel, else 0
     */
    public static int[] shift(
            int[] argb, int width, int left, int top, int columns, int rows, int step) {
        int[] changed = new int[columns * rows];
        int[] row = new int[columns];
        for (int r = 0; r < rows; r++) {
            System.arraycopy(argb, (top + r) * width + left, row, 0, columns);
            shiftRow(row, step, changed, r * columns);
        }
        return changed;
    }

    /**
     * Returns whether a picture of {@link #shift} changes anything.
     *
     * @param changed the picture
     * @return whether one texel or more is painted
     */
    public static boolean isMoved(int[] changed) {
        return Arrays.stream(changed).anyMatch(texel -> texel != 0);
    }

    private static void shiftRow(int[] row, int step, int[] changed, int offset) {
        int first = -1;
        int last = -1;
        for (int column = 0; column < row.length; column++) {
            if (isPupil(row[column])) {
                first = first < 0 ? column : first;
                last = column;
            }
        }
        if (first < 0) {
            return;
        }
        int front = step > 0 ? last : first;
        int back = step > 0 ? first : last;
        // The texel that the pupil takes, and the one that must stay in front of it.
        if (!isIris(row, front + step) || !isIris(row, front + 2 * step)) {
            return;
        }
        changed[offset + front + step] = row[front];
        changed[offset + back] = row[front + step];
    }

    private static boolean isIris(int[] row, int column) {
        return column >= 0
                && column < row.length
                && row[column] >>> 24 >= SparseLayer.MIN_ALPHA
                && !isPupil(row[column])
                && darkest(row[column]) < HIGHLIGHT_MIN;
    }

    private static boolean isPupil(int argb) {
        return argb >>> 24 >= SparseLayer.MIN_ALPHA
                && Math.max(argb >> 16 & CHANNEL, Math.max(argb >> 8 & CHANNEL, argb & CHANNEL))
                        <= PUPIL_MAX;
    }

    private static int darkest(int argb) {
        return Math.min(argb >> 16 & CHANNEL, Math.min(argb >> 8 & CHANNEL, argb & CHANNEL));
    }
}
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/client/renderer/detail/EyeGlance.java
package net.dumbcode.projectnublar.client.renderer.detail;

/**
 * Where an animal with eyes at the sides of its head points its pupils: toward the nose, to the
 * middle or toward the tail. It holds a glance a little longer than it needs to start one, so the
 * pupils do not flicker. Pure.
 */
public enum EyeGlance {
    /** The pupils are as the artist painted them. */
    MIDDLE,
    /** The pupils are one texel nearer to the nose. */
    FORWARD,
    /** The pupils are one texel nearer to the tail. */
    BACKWARD;

    /** The eye of an animal looks straight aside, in degrees from the way of its head. */
    private static final double ASIDE = 90;

    /** So far from straight aside a glance begins, in degrees (start value). */
    private static final double BEGINS = 30;

    /** And so near to it the glance ends, in degrees (start value). */
    private static final double ENDS = 18;

    /** Beyond this many blocks a texel of an eye cannot be seen (start value). */
    private static final double FARTHEST_BLOCKS = 16;

    /**
     * Returns the next glance.
     *
     * @param before the glance of the last tick
     * @param bearing the way to the player from the way of the head, 0 ahead to 180 behind
     * @param distance how far the player is, in blocks
     * @return the glance of this tick
     */
    public static EyeGlance next(EyeGlance before, double bearing, double distance) {
        if (distance > FARTHEST_BLOCKS) {
            return MIDDLE;
        }
        double ahead = ASIDE - bearing;
        if (ahead > (before == FORWARD ? ENDS : BEGINS)) {
            return FORWARD;
        }
        return -ahead > (before == BACKWARD ? ENDS : BEGINS) ? BACKWARD : MIDDLE;
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/client/renderer/mask/PupilShiftTest.java
package net.dumbcode.projectnublar.client.renderer.mask;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PupilShiftTest {
    private static final int I = 0xFFC08020;
    private static final int P = 0xFF101010;
    private static final int H = 0xFFFFFFFF;

    @Test
    void thePupilMovesAndTheIrisFillsItsPlace() {
        assertArrayEquals(new int[] {0, I, 0, P, 0}, move(1, I, P, P, I, I));
        assertArrayEquals(new int[] {0, 0, I, P, 0}, move(1, I, I, P, I, I));
        assertArrayEquals(new int[] {0, P, I, 0, 0}, move(-1, I, I, P, I, I));
    }

    @Test
    void someIrisStaysInFrontOfThePupil() {
        assertFalse(PupilShift.isMoved(move(-1, I, P, P, I, I)));
        assertFalse(PupilShift.isMoved(move(1, I, I, P, I)));
        assertFalse(PupilShift.isMoved(move(1, I, P, I, 0, 0)), "clear texels are no iris");
    }

    @Test
    void theHighlightStays() {
        assertFalse(PupilShift.isMoved(move(1, I, P, H, I, I)));
        assertTrue(PupilShift.isMoved(move(-1, I, I, P, H, I)));
    }

    @Test
    void onlyTheRegionOfTheEyeIsRead() {
        int[] layer = {
            P, P, P, P, P, P, P,
            P, I, I, P, I, I, P,
        };
        assertArrayEquals(new int[] {0, 0, I, P, 0}, PupilShift.shift(layer, 7, 1, 1, 5, 1, 1));
    }

    private static int[] move(int step, int... row) {
        return PupilShift.shift(row, row.length, 0, 0, row.length, 1, step);
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/client/renderer/detail/EyeGlanceTest.java
package net.dumbcode.projectnublar.client.renderer.detail;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class EyeGlanceTest {
    @Test
    void theEyesFollowAPlayerFromTheNoseToTheTail() {
        EyeGlance glance = EyeGlance.MIDDLE;
        glance = EyeGlance.next(glance, 40, 6);
        assertEquals(EyeGlance.FORWARD, glance);
        glance = EyeGlance.next(glance, 90, 6);
        assertEquals(EyeGlance.MIDDLE, glance);
        glance = EyeGlance.next(glance, 140, 6);
        assertEquals(EyeGlance.BACKWARD, glance);
    }

    @Test
    void aGlanceDoesNotFlickerAtItsEdge() {
        assertEquals(EyeGlance.MIDDLE, EyeGlance.next(EyeGlance.MIDDLE, 65, 6));
        assertEquals(EyeGlance.FORWARD, EyeGlance.next(EyeGlance.FORWARD, 65, 6));
        assertEquals(EyeGlance.MIDDLE, EyeGlance.next(EyeGlance.FORWARD, 75, 6));
    }

    @Test
    void aFarPlayerGetsNoGlance() {
        assertEquals(EyeGlance.MIDDLE, EyeGlance.next(EyeGlance.FORWARD, 40, 17));
    }
}
```

---

## MV5. Chunks generate faster: fossils look for a cave wall from near to far

**What the player sees.** New land with fossils appears a little sooner and with fewer hitches while he drives or flies. The fossils lie in exactly the same places as before for the same seed.

**Why it beats the plan.** `AirSeek.find` reads the whole chunk and depth band for each vein that seeks a cave wall: 18 x 18 x (band + 2) positions, 12,000 to 17,000 for the Tyrannosaurus and Dilophosaurus bands. 47 % of the veins seek. Each read goes through the structure guard and the world generation region. In solid rock it reads all of that and finds nothing.

**Package:** F1.1, measured in BH.1. **Rows:** CB28, CB31, CB77.

**State.** None. Same result, bit for bit: ties still go to the first air in the old scan order, then to the first direction.

**Steps.**
1. Cut the search shell into its chunk sections. Skip a section that holds no air. Vanilla keeps the count of the blocks that are not air (`LevelChunkSection.nonEmptyBlockCount`), so this is one comparison.
2. Sort the parts by the nearest distance that a site of the part can have. Stop at the first part that is further than the best site.
3. Inside a part, skip a position whose six neighbours are all further than the best site: the nearest neighbour has the squared distance `d2 - 2 * max(|dx|, |dy|, |dz|) + 1`.

**The palette does not work here.** `NearestBlock` skips sections by their palette (`maybeHas`), and that is right for loaded chunks. A chunk that is being made is another case: each section begins as air, and its palette keeps the air entry after stone has replaced every block. Checked with the real class: with up to 15 kinds of blocks a full section still answers "may hold air". So it skips nothing, and the count is needed.

**Measured in Java** with real chunk sections and the real structure guard, in made-up rock with round caves; 40 worlds for each row, best of 30 runs, the same site from both versions. Time and block reads for one search. The lookup of the chunk for each section (`heldChunk`) is not in these times:

| Band | Caves in the 9 chunks | Today | With the palette | New |
|---|---|---|---|---|
| 23 layers | none | 120 µs, 8,100 reads | 76 µs, 8,100 | 0.4 µs, 0 |
| 23 layers | 8 | 118 µs, 8,100 | 84 µs, 6,354 | 23 µs, 1,658 |
| 53 layers | none | 261 µs, 17,820 | 229 µs, 17,820 | 0.2 µs, 0 |
| 53 layers | 8 | 263 µs, 17,820 | 131 µs, 9,454 | 36 µs, 2,393 |
| 53 layers | 30 | 272 µs, 17,820 | 74 µs, 4,783 | 47 µs, 2,833 |

So one search is about 3 to 7 times faster beside many caves (the smallest gain: 23 layers with 30 caves, 123 to 36 µs), and almost free in solid rock. The search is one part of making a chunk. The gain for a whole chunk is not known: profile it with a fixed seed in BH.1 before a number goes in a changelog.

**Called from.** `AirSeek.find` keeps its signature. Both ore features search through `AmberOreFeature.LevelGround`, which gets one method. `StructureGuard.heldChunk` becomes package-private. The count is private in vanilla, so both access files get a line:

```diff
 // common/src/main/java/net/dumbcode/projectnublar/worldgen/AmberOreFeature.java
+import net.minecraft.world.level.chunk.status.ChunkStatus;
 // record LevelGround, after isSite
+        @Override
+        public boolean mayHoldAir(int sectionX, int sectionY, int sectionZ) {
+            var chunk = StructureGuard.heldChunk(level, sectionX, sectionZ, ChunkStatus.EMPTY);
+            if (chunk == null) {
+                // The guard counts such a chunk as a structure, so it has no cave air.
+                return false;
+            }
+            int section = chunk.getSectionIndexFromSectionY(sectionY);
+            return section >= 0 && section < chunk.getSectionsCount()
+                    && AirSeek.holdsAir(chunk.getSection(section));
+        }
 // common/src/main/java/net/dumbcode/projectnublar/worldgen/StructureGuard.java
-    private static @Nullable ChunkAccess heldChunk(
+    static @Nullable ChunkAccess heldChunk(
 // common/src/main/resources/projectnublar.accesswidener
+accessible field net/minecraft/world/level/chunk/LevelChunkSection nonEmptyBlockCount S
 // common/src/main/resources/META-INF/accesstransformer.cfg
+public net.minecraft.world.level.chunk.LevelChunkSection nonEmptyBlockCount
 // AirSeekTest.theSearchReadsEachPositionOnce: the reads stay single and inside the shell
-        assertEquals(18 * 18 * (area.getYSpan() + 2), read.size());
+        assertTrue(read.size() <= 18 * 18 * (area.getYSpan() + 2));
```

All other tests stay. The GameTests `aVeinThatSeeksAirTouchesAirAndKeepsItsSize` and `aVeinSeeksAirOnlyInItsOwnBiomeGroup` run through this method on real chunks: the first one fails when it wrongly skips a section with a cave. For BH.1 add one count: the fossils and amber of a fixed seed are the same before and after (`FossilWorldCountClientGameTest` counts them already).

```java
// file: common/src/main/java/net/dumbcode/projectnublar/worldgen/AirSeek.java
package net.dumbcode.projectnublar.worldgen;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

/**
 * Finds the nearest cave wall in a vein's chunk and depth band (D591). Cave air just beyond the
 * band or chunk can expose a site on its edge. Open sky never exposes a site.
 *
 * <p>The search goes from near to far, section by section, and skips each section with no air. It
 * ends when nothing nearer can come. One worldgen worker makes one search, uses it and drops it.
 */
public final class AirSeek {
    private static final int LAST_IN_CHUNK = SectionPos.SECTION_SIZE - 1;
    private static final Direction[] FACES = Direction.values();
    private static final Comparator<Part> NEAR_TO_FAR = Comparator.comparingLong(Part::distanceSqr);

    private final Ground ground;
    private final BoundingBox area;
    private final BoundingBox shell;
    private final BlockPos origin;
    private final BlockPos.MutableBlockPos air = new BlockPos.MutableBlockPos();
    private final BlockPos.MutableBlockPos neighbor = new BlockPos.MutableBlockPos();
    private final BlockPos.MutableBlockPos best = new BlockPos.MutableBlockPos();

    /** The squared distance of {@link #best}, and the place of its air in the scan of the shell. */
    private long nearest = Long.MAX_VALUE;

    private long bestAir;

    private AirSeek(Ground ground, BoundingBox area, BlockPos origin) {
        this.ground = ground;
        this.area = area;
        this.shell = area.inflatedBy(1);
        this.origin = origin;
    }

    /** World reads for one search. Positions are reused and must not be retained. */
    interface Ground {
        /** Whether the position holds air below its column's surface inside the build height. */
        boolean isCaveAir(BlockPos pos);

        /** Whether the vein may start at the position inside the search area. */
        boolean isSite(BlockPos pos);

        /**
         * Whether a chunk section can hold cave air. False skips it with no read of its blocks. The
         * three numbers are section coordinates. A wrong true costs time and changes no result.
         */
        default boolean mayHoldAir(int sectionX, int sectionY, int sectionZ) {
            return true;
        }
    }

    /**
     * Whether a section holds any air, by the count of its blocks that vanilla keeps. Its palette
     * cannot tell: a section begins as air, and the palette keeps that entry when stone has
     * replaced every block.
     */
    static boolean holdsAir(LevelChunkSection section) {
        return section.nonEmptyBlockCount < SectionPos.SECTION_BLOCK_COUNT;
    }

    /**
     * Returns all columns of the chunk containing {@code origin} from {@code minY} through {@code
     * maxY}, both included.
     *
     * @throws IllegalArgumentException if {@code minY} is above {@code maxY}
     */
    public static BoundingBox area(BlockPos origin, int minY, int maxY) {
        if (minY > maxY) {
            throw new IllegalArgumentException("No layer from y " + minY + " to " + maxY);
        }
        int chunkMinX =
                SectionPos.sectionToBlockCoord(SectionPos.blockToSectionCoord(origin.getX()));
        int chunkMinZ =
                SectionPos.sectionToBlockCoord(SectionPos.blockToSectionCoord(origin.getZ()));
        return new BoundingBox(
                chunkMinX,
                minY,
                chunkMinZ,
                chunkMinX + LAST_IN_CHUNK,
                maxY,
                chunkMinZ + LAST_IN_CHUNK);
    }

    /**
     * Returns the site nearest to {@code origin} by squared distance, or null if none touches cave
     * air. Ties keep the first site in the air scan (x fastest, then y, then z), then in direction
     * order, whatever the order in which the sections are read.
     */
    static @Nullable BlockPos find(Ground ground, BoundingBox area, BlockPos origin) {
        var search = new AirSeek(ground, area, origin);
        for (var part : search.parts()) {
            // A part at the same distance can hold the first of two equally near sites.
            if (part.distanceSqr() > search.nearest) {
                break;
            }
            search.read(part.box());
        }
        return search.nearest == Long.MAX_VALUE ? null : search.best.immutable();
    }

    /** Returns the parts of the shell that can hold air, one for each section, near to far. */
    private List<Part> parts() {
        var parts = new ArrayList<Part>();
        for (int z = SectionPos.blockToSectionCoord(shell.minZ());
                z <= SectionPos.blockToSectionCoord(shell.maxZ());
                z++) {
            for (int y = SectionPos.blockToSectionCoord(shell.minY());
                    y <= SectionPos.blockToSectionCoord(shell.maxY());
                    y++) {
                for (int x = SectionPos.blockToSectionCoord(shell.minX());
                        x <= SectionPos.blockToSectionCoord(shell.maxX());
                        x++) {
                    if (ground.mayHoldAir(x, y, z)) {
                        parts.add(partOf(x, y, z));
                    }
                }
            }
        }
        parts.sort(NEAR_TO_FAR);
        return parts;
    }

    private Part partOf(int sectionX, int sectionY, int sectionZ) {
        int blockX = SectionPos.sectionToBlockCoord(sectionX);
        int blockY = SectionPos.sectionToBlockCoord(sectionY);
        int blockZ = SectionPos.sectionToBlockCoord(sectionZ);
        var box =
                new BoundingBox(
                        Math.max(shell.minX(), blockX),
                        Math.max(shell.minY(), blockY),
                        Math.max(shell.minZ(), blockZ),
                        Math.min(shell.maxX(), blockX + LAST_IN_CHUNK),
                        Math.min(shell.maxY(), blockY + LAST_IN_CHUNK),
                        Math.min(shell.maxZ(), blockZ + LAST_IN_CHUNK));
        // A site lies in the area, at most one block outside the part that holds its air.
        long dx = gap(origin.getX(), box.minX(), box.maxX(), area.minX(), area.maxX());
        long dy = gap(origin.getY(), box.minY(), box.maxY(), area.minY(), area.maxY());
        long dz = gap(origin.getZ(), box.minZ(), box.maxZ(), area.minZ(), area.maxZ());
        return new Part(box, dx * dx + dy * dy + dz * dz);
    }

    /** Returns how far a coordinate is from the nearest place that a site of a part can have. */
    private static long gap(int from, int partMin, int partMax, int areaMin, int areaMax) {
        int lowest = Math.max(partMin - 1, areaMin);
        int highest = Math.min(partMax + 1, areaMax);
        if (from < lowest) {
            return (long) lowest - from;
        }
        return Math.max(0L, (long) from - highest);
    }

    private void read(BoundingBox box) {
        for (int z = box.minZ(); z <= box.maxZ(); z++) {
            for (int y = box.minY(); y <= box.maxY(); y++) {
                for (int x = box.minX(); x <= box.maxX(); x++) {
                    if (canBeNearer(x, y, z) && ground.isCaveAir(air.set(x, y, z))) {
                        offerWalls(x, y, z);
                    }
                }
            }
        }
    }

    /** Whether one of the six neighbours of a position is no further than the best site. */
    private boolean canBeNearer(int x, int y, int z) {
        long dx = Math.abs((long) x - origin.getX());
        long dy = Math.abs((long) y - origin.getY());
        long dz = Math.abs((long) z - origin.getZ());
        long longest = Math.max(dx, Math.max(dy, dz));
        return dx * dx + dy * dy + dz * dz - 2 * longest + 1 <= nearest;
    }

    private void offerWalls(int x, int y, int z) {
        long airIndex = scanIndex(x, y, z);
        for (var face : FACES) {
            neighbor.setWithOffset(air, face);
            long dx = (long) neighbor.getX() - origin.getX();
            long dy = (long) neighbor.getY() - origin.getY();
            long dz = (long) neighbor.getZ() - origin.getZ();
            long distance = dx * dx + dy * dy + dz * dz;
            boolean isBetter = distance < nearest || distance == nearest && airIndex < bestAir;
            if (isBetter && area.isInside(neighbor) && ground.isSite(neighbor)) {
                best.set(neighbor);
                nearest = distance;
                bestAir = airIndex;
            }
        }
    }

    /** The place of a position in a scan of the shell: x fastest, then y, then z. */
    private long scanIndex(int x, int y, int z) {
        long row = (long) (z - shell.minZ()) * shell.getYSpan() + (y - shell.minY());
        return row * shell.getXSpan() + (x - shell.minX());
    }

    /** The positions of one section in the shell, and how near a site beside them can be. */
    private record Part(BoundingBox box, long distanceSqr) {}
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/worldgen/AirSeekOrderTest.java
package net.dumbcode.projectnublar.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.chunk.Strategy;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;

/** The search from near to far gives the site that a scan of the whole band gives. */
class AirSeekOrderTest {
    private static final int CAVES = 60;

    @Test
    void theNearToFarSearchFindsTheSiteOfTheFullScan() {
        var random = new Random(20_261_227L);
        for (int round = 0; round < CAVES; round++) {
            int minY = random.nextInt(60) - 60;
            int layers = 10 + random.nextInt(44);
            var origin =
                    new BlockPos(
                            random.nextInt(16) - 16,
                            minY + random.nextInt(layers),
                            random.nextInt(16));
            var area = AirSeek.area(origin, minY, minY + layers - 1);
            var air = caves(random, area);
            var caves = new Caves(air, true);
            var site = fullScan(caves, area, origin);
            assertEquals(site, AirSeek.find(caves, area, origin), "round " + round);
            // A ground that cannot tell which sections are solid gives the same site.
            assertEquals(site, AirSeek.find(new Caves(air, false), area, origin), "round " + round);
        }
    }

    @Test
    void onlyTheSectionsWithAirAreRead() {
        var origin = new BlockPos(8, 8, 8);
        var area = AirSeek.area(origin, 0, 47);
        var air = new BlockPos(8, 40, 8);
        var caves = new Caves(Set.of(air), true);
        assertEquals(air.below(), AirSeek.find(caves, area, origin));
        assertEquals(Set.of(SectionPos.of(air)), caves.readSections);

        var solid = new Caves(Set.of(), true);
        assertNull(AirSeek.find(solid, area, origin));
        assertEquals(0, solid.reads, "solid rock costs no read");
    }

    /** Also when no section can be skipped: a cave beside the vein ends the search at once. */
    @Test
    void aNearCaveEndsTheSearch() {
        var origin = new BlockPos(8, 24, 8);
        var area = AirSeek.area(origin, 0, 47);
        var air = origin.above(2);
        var caves = new Caves(Set.of(air), false);
        assertEquals(origin.above(), AirSeek.find(caves, area, origin));
        assertTrue(
                caves.reads < SectionPos.SECTION_BLOCK_COUNT,
                "it read " + caves.reads + " positions");
    }

    @Test
    void theCountOfASectionTellsSolidRockAndThePaletteDoesNot() {
        TestBootstrap.ensure();
        var blocks =
                new PalettedContainer<>(
                        Blocks.AIR.defaultBlockState(),
                        Strategy.createForBlockStates(Block.BLOCK_STATE_REGISTRY));
        var section = new LevelChunkSection(blocks, null);
        assertTrue(AirSeek.holdsAir(section));
        for (int i = 0; i < SectionPos.SECTION_BLOCK_COUNT; i++) {
            section.setBlockState(
                    i & 15, i >> 8, i >> 4 & 15, Blocks.STONE.defaultBlockState(), false);
        }
        assertFalse(AirSeek.holdsAir(section));
        assertTrue(section.maybeHas(BlockState::isAir), "the palette can tell now: use it");
        section.setBlockState(3, 4, 5, Blocks.AIR.defaultBlockState(), false);
        assertTrue(AirSeek.holdsAir(section));
    }

    private static Set<BlockPos> caves(Random random, BoundingBox area) {
        var air = new HashSet<BlockPos>();
        int count = random.nextInt(4);
        for (int cave = 0; cave < count; cave++) {
            int radius = 1 + random.nextInt(4);
            var centre =
                    new BlockPos(
                            area.minX() - 3 + random.nextInt(22),
                            area.minY() - 2 + random.nextInt(area.getYSpan() + 4),
                            area.minZ() - 3 + random.nextInt(22));
            var reach = new BlockPos(radius, radius, radius);
            for (var pos : BlockPos.betweenClosed(centre.subtract(reach), centre.offset(reach))) {
                if (pos.distSqr(centre) <= radius * radius && random.nextInt(20) > 0) {
                    air.add(pos.immutable());
                }
            }
        }
        return air;
    }

    private static @Nullable BlockPos fullScan(Caves caves, BoundingBox area, BlockPos origin) {
        var shell = area.inflatedBy(1);
        BlockPos best = null;
        double nearest = Double.POSITIVE_INFINITY;
        for (var air :
                BlockPos.betweenClosed(
                        shell.minX(),
                        shell.minY(),
                        shell.minZ(),
                        shell.maxX(),
                        shell.maxY(),
                        shell.maxZ())) {
            if (!caves.air.contains(air)) {
                continue;
            }
            for (var face : Direction.values()) {
                var site = air.relative(face);
                double distance = site.distSqr(origin);
                if (distance < nearest && area.isInside(site) && caves.isSite(site)) {
                    best = site.immutable();
                    nearest = distance;
                }
            }
        }
        return best;
    }

    private static final class Caves implements AirSeek.Ground {
        private final Set<BlockPos> air;
        private final boolean knowsSolidRock;
        private final Set<SectionPos> sections = new HashSet<>();
        private final Set<SectionPos> readSections = new HashSet<>();
        private int reads;

        /**
         * @param knowsSolidRock whether it can tell that a section holds no air
         */
        Caves(Set<BlockPos> air, boolean knowsSolidRock) {
            this.air = air;
            this.knowsSolidRock = knowsSolidRock;
            for (var pos : air) {
                sections.add(SectionPos.of(pos));
            }
        }

        @Override
        public boolean isCaveAir(BlockPos pos) {
            reads++;
            readSections.add(SectionPos.of(pos));
            return air.contains(pos);
        }

        @Override
        public boolean isSite(BlockPos pos) {
            // Some stone is no host, so the nearest wall is not always a site.
            return !air.contains(pos) && Math.floorMod(pos.hashCode(), 7) != 0;
        }

        @Override
        public boolean mayHoldAir(int sectionX, int sectionY, int sectionZ) {
            return !knowsSolidRock
                    || sections.contains(SectionPos.of(sectionX, sectionY, sectionZ));
        }
    }
}
```

---

## MV6. Fossil formations: some land is rich in one animal

**Idea, in no package.**

**Open faults (Codex, confirmed):**
- Nine cells are not always enough. Near a corner of a cell the centre of a cell two steps away can be the nearest one, so a small wedge of land gets the wrong formation. 25 cells are right, or 9 cells with centres kept away from the cell edges.
- The number of the period is missing in the call: `pick` must get `FossilFormation.numberFor(formation, period)`. Without it the favoured species of two periods hang together.
- With the strength at 1, `FossilFormation.at` still runs. Ask the strength first, and skip all of it.
- `VeinPick.roll` has callers and tests with the present parameters. Keep that method and add a second one.
- The test walks one line. Compare a field of places near cell corners with a search of 25 cells.

**What the player sees.** One valley gives mostly Triceratops fossils, the next hills mostly Tyrannosaurus. A player who needs one species looks for its land, marks it on his map and comes back. Two players on a server find different animals and have a reason to trade.

**Why it beats the plan.** Today each vein picks a species of its period with equal chance (D542), so all land of one biome group is the same and more digging in any place gives the same mix. Digsites (F4.1) are single places; this makes the ordinary ores a reason to travel.

**Lead decision:** D542 says equal chance. Until he answers, the strength is 1 and nothing changes: with 1 the pick draws the same random number as today, so seeds keep their fossils.

**Would belong to:** F1.1. **Rows:** XA102, CB53, CB70, CB82.

**State.** None: the formation of a place comes from the world seed and the position. Nothing is saved, and a changed species list only changes land that is not generated yet.

**Rule.** The world is cut into cells of 256 blocks (start value). Each cell has one centre at a random place in it. A place belongs to the nearest centre, so formations have natural borders. A formation has one favoured number for each period; the species with that number (modulo the count of species that fit there) has 3 times the weight of the others (start value). The number of veins stays almost the same, and which animal is in them changes. In a biome that a species likes less or more than the others the number moves with it, because `FossilRarity.veinChance` asks the picked species: a Gallimimus formation gives about 25 % more Cretaceous veins along rivers. With four Cretaceous species the favoured one gets 50 % of the veins of that period and the others 17 % each.

**Config.** Server file `fossils.formation_strength`: 1 (off) to 10. `fossils.formation_blocks`: 64 to 2,048, start 256.

**Cost.** Nine small hashes for each vein. Not measurable beside one block write.

**Called from.** `VeinPick.roll` gets two more parameters; `FossilFeature.tryVein` gives them from `level.getSeed()` and `origin`:

```text
// VeinPick.pickSpecies, in place of random.nextInt(count)
int remaining = strength == 1
        ? random.nextInt(count)
        : FossilFormation.pick(count, formation, strength, random.nextDouble());

// FossilFeature.tryVein
long formation = FossilFormation.at(level.getSeed(), origin.getX(), origin.getZ(), blocks);
```

Use `FossilFormation.numberFor(formation, period)` for the number of one period. JEI and any odds display must say "average of all land" when the strength is above 1 (`FossilRarity.speciesShare` stays the average).

```java
// file: common/src/main/java/net/dumbcode/projectnublar/api/fossil/FossilFormation.java
package net.dumbcode.projectnublar.api.fossil;

/**
 * The fossil formations of a world: pieces of land in which one species of each period is found
 * more often. A formation is a pure function of the world seed and the place, so nothing is saved.
 * Stateless and thread-safe.
 */
public final class FossilFormation {
    private static final long CELL_X = 0x9E3779B97F4A7C15L;
    private static final long CELL_Z = 0xC2B2AE3D27D4EB4FL;
    private static final double UNIT = 0x1.0p-53;

    private FossilFormation() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the formation of a place: that of the nearest centre. Each square cell of the world
     * has one centre, somewhere in it.
     *
     * @param seed the world seed
     * @param x the place along x, in blocks
     * @param z the place along z, in blocks
     * @param cellBlocks the side of a cell in blocks, 1 or more
     * @return a number that is the same in the whole formation
     */
    public static long at(long seed, int x, int z, int cellBlocks) {
        int cellX = Math.floorDiv(x, cellBlocks);
        int cellZ = Math.floorDiv(z, cellBlocks);
        long formation = 0;
        double nearest = Double.POSITIVE_INFINITY;
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                long cell = mix(seed ^ (cellX + dx) * CELL_X ^ (cellZ + dz) * CELL_Z);
                double fromX = (cellX + dx + unit(mix(cell + 1))) * cellBlocks - x;
                double fromZ = (cellZ + dz + unit(mix(cell + 2))) * cellBlocks - z;
                double distance = fromX * fromX + fromZ * fromZ;
                if (distance < nearest) {
                    nearest = distance;
                    formation = cell;
                }
            }
        }
        return formation;
    }

    /**
     * Returns the number of a formation for one period, so the favoured species of two periods do
     * not depend on each other.
     *
     * @param formation the formation, from {@link #at}
     * @param period the name of the period
     * @return the number to give to {@link #pick}
     */
    public static long numberFor(long formation, String period) {
        return mix(formation ^ period.hashCode());
    }

    /**
     * Picks one of the species that fit a place. All have the weight 1, but for the favoured one.
     *
     * @param count how many species fit, 1 or more
     * @param number the number of the formation for the period
     * @param strength the weight of the favoured species, 1 or more; with 1 all are equal
     * @param roll a random number from 0 up to, but not including, 1
     * @return the place of the picked species in the list, 0 to {@code count - 1}
     */
    public static int pick(int count, long number, double strength, double roll) {
        int favoured = (int) Long.remainderUnsigned(number, count);
        double left = roll * (count - 1 + strength);
        if (left < strength) {
            return favoured;
        }
        int other = Math.min((int) (left - strength), count - 2);
        return other < favoured ? other : other + 1;
    }

    private static double unit(long hash) {
        return (hash >>> 11) * UNIT;
    }

    /** Spreads the bits of a number, so near numbers give results with nothing in common. */
    private static long mix(long value) {
        long mixed = (value ^ value >>> 30) * 0xBF58476D1CE4E5B9L;
        mixed = (mixed ^ mixed >>> 27) * 0x94D049BB133111EBL;
        return mixed ^ mixed >>> 31;
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/api/fossil/FossilFormationTest.java
package net.dumbcode.projectnublar.api.fossil;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import org.junit.jupiter.api.Test;

class FossilFormationTest {
    private static final long SEED = 20_261_227L;
    private static final int CELL = 256;

    @Test
    void aFormationIsOnePieceOfLandOfTheWishedSize() {
        var formations = new HashSet<Long>();
        int changes = 0;
        long before = FossilFormation.at(SEED, -8 * CELL, 40, CELL);
        for (int x = -8 * CELL; x < 8 * CELL; x += 8) {
            long now = FossilFormation.at(SEED, x, 40, CELL);
            changes += now == before ? 0 : 1;
            formations.add(now);
            before = now;
        }
        assertTrue(changes >= 8 && changes <= 32, changes + " borders on 16 cells");
        assertEquals(changes + 1, formations.size(), "a formation comes twice on one line");
    }

    @Test
    void theFavouredSpeciesHasItsWeightAndTheOthersAreEqual() {
        int[] counts = new int[4];
        int rolls = 60_000;
        for (int i = 0; i < rolls; i++) {
            counts[FossilFormation.pick(4, 2, 3, (i + 0.5) / rolls)]++;
        }
        assertEquals(rolls / 2, counts[2], 2);
        assertEquals(rolls / 6, counts[0], 2);
        assertEquals(rolls / 6, counts[1], 2);
        assertEquals(rolls / 6, counts[3], 2);
    }

    @Test
    void eachSpeciesIsFavouredSomewhere() {
        int[] favoured = new int[4];
        for (int cell = 0; cell < 400; cell++) {
            long formation = FossilFormation.at(SEED, cell * 1024, cell * 512, CELL);
            long number = FossilFormation.numberFor(formation, "cretaceous");
            favoured[FossilFormation.pick(4, number, 3, 0)]++;
        }
        for (int count : favoured) {
            assertTrue(count > 60 && count < 140, "favoured in " + count + " of 400 places");
        }
    }

    @Test
    void oneSpeciesAloneIsAlwaysPicked() {
        assertEquals(0, FossilFormation.pick(1, 77, 3, 0));
        assertEquals(0, FossilFormation.pick(1, -5, 1, 0.999_999));
    }
}
```

---

## MV7. One ground table for a herd: not worth building

Alex's Caves Revitalized keeps the last ground answer per foot (CB170, CB173, XA163). One table for all animals looks like the next step: 20 Triceratops with four feet and five points (D381) ask 400 times per solve. It does not earn its place now, for three reasons. F2.9 already keeps the samples of each animal for 10 ticks and solves a still animal no more than that, so the table saves only the reads that two animals share, and animals that keep their spacing stand on different columns. A shared answer has to hold for every height, every species (leaves and powder snow carry one animal and not another) and moving blocks, so the simple table gives wrong floors. And it needs about 80 KB with no measured gain. When BH.1 shows the ground reads of F2.9 high in the profile of a herd on a slope, measure first how often two animals ask for one column in the same 10 ticks.

---

## MV8. No stop at a small bend in a lane

**Lead decision:** the plan says "In tight ground a dinosaur stops, turns, then walks" (F2.2), and `TurnGateTest` holds that line at 15 degrees. This changes it, so it is not built until he answers.

**What the player would see.** A large dinosaur in a forest or a fenced lane goes on at nearly its full walk through a gentle bend. It stops and steps round only for a real corner. Today it stops at each bend above 15 degrees when the ground is tight and it has room to turn.

**Why it could beat the plan.** `TurnGate.decide` uses one number, 15 degrees, for "stop" and for "go on". So a path with a 20 degree bend every few blocks makes it stop, turn and start again, and a heavy animal needs up to 30 ticks for each start. Two numbers end that. The gain is small where a path follows the block grid: its corners are 45 degrees, and there the animal still stops.

**Package:** F2.2. **Rows:** XA10, XA34.

**State.** None new: `TurnGate.verdict()` of the last tick is there.

**Rule.** In tight ground with room and no danger ahead the animal stops for more than 35 degrees (start value). Up to that it walks on through the bend at the share that the gate already has (`walkingTurnShare`: 0.92 at 35 degrees). Once it steps round, it goes on to 15 degrees, as now. An edge, water or a hazard ahead stops it at 15, as now. A wall on the curve still makes it turn on the spot (`onClosedCurve` runs after this), so it does not rub along a fence.

**Cost.** None.

**Called from.** `TurnGate.decide`, in place of `if (hasRoom) return STEP_TURN`; `pass` gives `this.verdict == Verdict.STEP_TURN` as the new last argument. `BendBrake.isTurnOnTheSpot` (it reads `HerdMoveControl.TURN_DEGREES`) must use the same `TurnPause.STOPS_FOR`, else the animal brakes for a stop that does not come. `TurnGateTest.inTightGroundWithRoomItStepsThroughTheTurn` moves from 15.1 to 35.1 degrees, with one new case each for a danger ahead and for an animal that already steps. An animal beside an edge keeps the present brake.

```text
if (hasRoom) {
    return TurnPause.isNeeded(degreesLeft, isDangerAhead, wasStepping)
            ? Verdict.STEP_TURN : Verdict.WALK_SLOWER;
}
```

**GameTest.** An adult Triceratops walks a lane 4 blocks wide with bends of 25 degrees: its ground speed never falls to 0 between start and end, and it touches no fence. The same lane with a 90 degree corner: it stops once.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/social/TurnPause.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

/**
 * Whether an animal in tight ground stops for a turn. It walks on through a small bend. Once it has
 * stopped, it turns to the end, so it does not stop and start in turns. Pure.
 */
final class TurnPause {
    /** An animal stops for more than this, in degrees (start value). */
    static final double STOPS_FOR = 35;

    /** A stopped animal walks on from this on, in degrees. */
    static final double GOES_ON_AT = 15;

    private TurnPause() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns whether the animal turns where it stands.
     *
     * @param degreesLeft how much of the turn is left, 0 to 180
     * @param isDangerAhead whether it would go on over an edge or into a hazard
     * @param wasStepping whether it turned where it stood in the last tick
     */
    static boolean isNeeded(double degreesLeft, boolean isDangerAhead, boolean wasStepping) {
        return degreesLeft > (isDangerAhead || wasStepping ? GOES_ON_AT : STOPS_FOR);
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/social/TurnPauseTest.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TurnPauseTest {
    @Test
    void aSmallBendDoesNotStopTheAnimal() {
        assertFalse(TurnPause.isNeeded(25, false, false));
        assertTrue(TurnPause.isNeeded(60, false, false));
    }

    @Test
    void aStoppedAnimalTurnsToTheEnd() {
        assertTrue(TurnPause.isNeeded(25, false, true));
        assertFalse(TurnPause.isNeeded(15, false, true));
    }

    @Test
    void anEdgeAheadStopsItAtASmallBend() {
        assertTrue(TurnPause.isNeeded(20, true, false));
    }
}
```

---

## Decisions for the lead (only what a player notices)

| Question | Recommended | Keep until answered |
|---|---|---|
| Does a large animal walk on through a bend of up to 35 degrees in a narrow lane, in place of a stop (F2.2)? | Yes. A real corner still stops it | it stops |
| Does the turn of a heavy animal build up over 10 to 15 ticks in place of 5 (D965 has one rule for all)? | Later, with the feet of F2.9 | off |
| May the pupils move now, by one texel, with no new art (D745 says they wait)? | Yes, within 16 blocks | off |
| Shall land have a favoured fossil species (D542 says equal chance)? | Yes, 3 times as often, in pieces of about 256 blocks | off (strength 1) |
