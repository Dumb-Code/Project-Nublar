# CO: combat, wounds, hunting and riding (from Raxiores Of Raxiore and Sauramax)

Eight designs. Each number is a start value that you tune in game. "Theirs" means the value of the mod, "own" means a value that we chose.

- **Rows** XB are from `11_ror_procedures_carnivores.md`, SM from `13_sauramax.md`. The verdict of each row is in `26_ledger_combat_carnivores.md`.
- **Check of the code.** All classes were compiled and tested in a scratch copy of the mod. Nothing was run in the game.
- **Blocks marked `text`** show a place in a present class, or in a class that a package will bring. They are not whole files, and a name that a package brings is only an example.
- **No design needs a new clip, a new library or a shader.** No design has a grab, a hold or a block, because no such clip exists.

| Title | Package | Default |
|---|---|---|
| CO1 A deep wound bleeds and leaves a trail | F2.16, F2.19 | on; hunters follow it: off until the lead says yes |
| CO2 Carnivores judge a fight by who would fall first | F2.19, F2.21 | off (D963 names the present score) |
| CO3 The pause between two strikes follows the fight | F2.21 | off (D529 has fixed limits) |
| CO4 A clever hunter learns to which side you dodge | F2.7, F2.21 | on |
| CO5 It turns on the one who hurts it most | F2.21 | on |
| CO6 A longer run-up makes the ram hit harder | F2.21, R05 | on |
| CO7 A ridden dinosaur has a tap and a hold on one key | R05 | on |
| CO8 A calm animal watches what moves (part of the F2.3 look) | F2.3, F2.11 | on |

Build order: CO5, CO6 and CO4 with their F2.7 and F2.21 tasks; CO1 after the D707 wounds; CO3 after the circling (D529); CO8 any time after F2.3; CO2 with the prey pick (F2.19); CO7 with R05.

---

## CO1 A deep wound bleeds and leaves a trail

**What the player sees.** A Tyrannosaurus bites a Triceratops into the same part of the body for the fourth time, and the wound opens: blood drips. If it runs, it loses more blood and leaves spots on the grass. If it can lie down in peace, the wound closes and it lives. You can follow the spots to a hurt animal that ran into the woods. So can the raptor that bit it.

**Why it beats the plan.** The plan has wounds that slow an animal (D707) and a hunter that searches the last seen spot (D712). It has no bleeding at all, so a hurt animal has no choice to make and you have nothing to follow. Here one state gives the choice, the trail and the reason to rest.

**Package.** F2.16 (state, drips), F2.14 (spots on the ground), F2.19 (the hunter follows).
**Source rows.** SM39, SM40, SM42, SM43, SM89, XB123, XB129, XB186, LC2, LC125, LA11.

**State**

| Field | Where | Saved | Synced |
|---|---|---|---|
| `units` (open wound, 0 to 1,200) | `Bleeding` | yes, key `bleed_units` | no |
| `nextPulse` (game time) | `Bleeding` | no | no |
| 24 spots | `BloodTrail` | no | no |
| `BLEED_LEVEL` byte 0 to 3 | `Dinosaur` | no | yes, only when it changes |

**Steps**

1. When a D707 slot (head, leg or tail) becomes a wound, it opens 400 units. The three slots together hold at most 1,200. So bleeding has no rule of its own for a deep hit: 25 % of the full health lost on one part within 600 ticks opens it, for each size of animal.
2. Every 40 ticks one pulse runs. It takes units and health by what the animal does:

| Activity | Units per tick | Health per pulse | One wound closes in | One wound costs |
|---|---|---|---|---|
| lies | 8 | 0 | 2 pulses (80 ticks) | 0 |
| stands | 2 | 0.25 % | 5 pulses (200 ticks) | 1.25 % |
| walks | 2 | 0.5 % | 5 pulses (200 ticks) | 2.5 % |
| runs | 1 | 1 % | 10 pulses (400 ticks) | 10 % |

3. The health falls with `setHealth`. A real hit would play the flinch and would make vanilla ignore an equal bite for 10 ticks.
4. While a wound is open the animal does not heal, as D771 does for a hungry one. The heal timer starts new when the wound is closed.
5. The animal leaves a spot each 3 blocks. The server keeps the last 24 (72 blocks) for the hunter.
6. A hunter that lost its own prey goes from the last seen spot to the next spot that it can see within 16 blocks. It ends when no newer spot is in sight. Another hunter does not follow, so no crowd comes.

Source of the values: theirs is 600 clot units per hit at 3 per tick (200 ticks standing), blood loss 2, 3 and 4 for still, walk and run. Ours keeps the 200 ticks and makes the gap between run and stand larger, because a dinosaur here has only its health. The four times faster close at rest is theirs (13 against 3 per tick). The line for a wound is D707's. By vanilla's armour rule a Tyrannosaurus bite takes 8.7 % of a Triceratops and 4.9 % of a Brachiosaurus, so a line for a single hit would let only small animals bleed.

**Keys** (`SpeciesCoreConfig`, new section `wounds`): `bleeding` (true), `bleeding_kills` (true), `hunters_follow_blood` (false).

**Client.** The level picks the drip rate: a drop each 20, 10 or 5 ticks at the wound section of the animal, with the "Blood drip particle" of the Art list (row is missing now, so use the vanilla `BlockParticleOption` of redstone block as stand-in). The trail on the ground is flat marks of the F2.14 footprint system, under the same limit of 2,000 marks (D407). `WalkDrops` lays them by way and not by time, so a slow and a fast animal leave the same trail: one mark per 4, 2.5 or 1.5 blocks at level 1, 2 or 3. They are marks and not particles, because vanilla shows no new particle more than 32 blocks from the camera, and the trail matters most when the animal is out of sight. A client that does not track the animal lays no marks.

**Cost at 100 animals.** An animal with no wound costs one compare per tick. One that bleeds adds one distance test per tick and one pulse per 40 ticks. The 24 spots take less than 1 kB per animal. A hunter that searches reads 24 spots, once per spot it reaches. One byte is synced when the level changes.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/api/dinosaur/BleedRules.java
package net.dumbcode.projectnublar.api.dinosaur;

/**
 * How a deep wound bleeds. An open wound holds clot units. They run out with time, faster for an
 * animal that lies down and slower for one that runs, and until then the animal loses health in
 * pulses. So a hurt animal chooses: run and bleed, or lie down and heal.
 *
 * <p>All numbers are start values, tuned in game.
 */
public final class BleedRules {
    /** The ticks between two pulses. */
    public static final int PULSE_TICKS = 40;

    /** The units that one new wound opens: 200 ticks for an animal that stands. */
    public static final int UNITS_PER_WOUND = 400;

    /** The most units of one animal: a wound of the head, of a leg and of the tail (D707). */
    public static final int MOST_UNITS = 1_200;

    /** Above this many units the client draws the highest level. */
    private static final int HEAVY_UNITS = 800;

    private BleedRules() {
        throw new AssertionError();
    }

    /** What the animal does while it bleeds. */
    public enum Activity {
        /** It lies, asleep or awake. The wound closes four times as fast and takes no health. */
        LYING(8, 0),
        /** It stands. */
        STANDING(2, 0.0025),
        /** It walks. */
        WALKING(2, 0.005),
        /** It runs. The wound closes half as fast and takes the most health. */
        RUNNING(1, 0.01);

        private final int unitsPerTick;
        private final double healthSharePerPulse;

        Activity(int unitsPerTick, double healthSharePerPulse) {
            this.unitsPerTick = unitsPerTick;
            this.healthSharePerPulse = healthSharePerPulse;
        }

        /**
         * Returns the units that are left after one pulse.
         *
         * @param units the units before the pulse
         */
        public int unitsAfterPulse(int units) {
            return Math.max(0, units - this.unitsPerTick * PULSE_TICKS);
        }

        /**
         * Returns the health that one pulse takes.
         *
         * @param maxHealth the maximum health of the animal
         */
        public float healthLoss(float maxHealth) {
            return (float) (maxHealth * this.healthSharePerPulse);
        }
    }

    /**
     * Returns the units after a part of the body got a new wound (D707).
     *
     * @param units the units before it
     */
    public static int unitsAfterWound(int units) {
        return Math.min(MOST_UNITS, units + UNITS_PER_WOUND);
    }

    /**
     * Returns the level that a client draws: 0 none, 1 drips, 2 more drips, 3 a steady run.
     *
     * @param units the units of the animal now
     */
    public static byte drawnLevel(int units) {
        if (units <= 0) {
            return 0;
        }
        if (units <= UNITS_PER_WOUND) {
            return 1;
        }
        return (byte) (units <= HEAVY_UNITS ? 2 : 3);
    }
}
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/api/dinosaur/BloodTrail.java
package net.dumbcode.projectnublar.api.dinosaur;

import java.util.Arrays;

/**
 * The last places where one bleeding animal lost blood, oldest first out. A hunter that lost
 * sight of its prey follows them from spot to spot. It holds plain numbers, no entity. Not saved.
 *
 * <p>Not thread-safe.
 */
public final class BloodTrail {
    /** The most spots that one animal keeps. */
    public static final int SPOTS = 24;

    /** The least way between two spots, in blocks. With all spots the trail is 72 blocks long. */
    public static final double SPACING_BLOCKS = 3;

    /** A hunter reads a spot for this many ticks. */
    public static final int FRESH_TICKS = 2_400;

    /** The answer when there is no spot. */
    public static final int NONE = -1;

    private static final int AXES = 3;
    private static final long EMPTY = Long.MIN_VALUE;

    private final double[] places = new double[SPOTS * AXES];
    private final long[] times = new long[SPOTS];
    private int newest = NONE;

    /** Makes a trail with no spot. */
    public BloodTrail() {
        Arrays.fill(this.times, EMPTY);
    }

    /**
     * Leaves a spot, unless the last one is nearer than {@link #SPACING_BLOCKS}.
     *
     * @param now the game time
     * @return whether there is a new spot
     */
    public boolean leave(double x, double y, double z, long now) {
        if (this.newest != NONE
                && this.distanceSquared(this.newest, x, y, z) < SPACING_BLOCKS * SPACING_BLOCKS) {
            return false;
        }
        int slot = (this.newest + 1) % SPOTS;
        this.places[slot * AXES] = x;
        this.places[slot * AXES + 1] = y;
        this.places[slot * AXES + 2] = z;
        this.times[slot] = now;
        this.newest = slot;
        return true;
    }

    /**
     * Returns the next spot for a hunter: the oldest one that is newer than the spot it comes from,
     * fresh, and in its sight range.
     *
     * @param after the time of the spot that the hunter comes from, or the time it lost sight
     * @param rangeBlocks how far the hunter sees a spot
     * @param now the game time
     * @return the slot of the spot, for {@link #x}, {@link #y}, {@link #z} and {@link #time}, or
     *     {@link #NONE}
     */
    public int nextAfter(
            long after, double x, double y, double z, double rangeBlocks, long now) {
        int best = NONE;
        for (int slot = 0; slot < SPOTS; slot++) {
            long time = this.times[slot];
            if (time == EMPTY || time <= after || now - time > FRESH_TICKS) {
                continue;
            }
            boolean isOlder = best == NONE || time < this.times[best];
            if (isOlder && this.distanceSquared(slot, x, y, z) <= rangeBlocks * rangeBlocks) {
                best = slot;
            }
        }
        return best;
    }

    /** Returns the x of a spot. */
    public double x(int slot) {
        return this.places[slot * AXES];
    }

    /** Returns the y of a spot. */
    public double y(int slot) {
        return this.places[slot * AXES + 1];
    }

    /** Returns the z of a spot. */
    public double z(int slot) {
        return this.places[slot * AXES + 2];
    }

    /** Returns the game time of a spot. */
    public long time(int slot) {
        return this.times[slot];
    }

    private double distanceSquared(int slot, double x, double y, double z) {
        double dx = this.x(slot) - x;
        double dy = this.y(slot) - y;
        double dz = this.z(slot) - z;
        return dx * dx + dy * dy + dz * dz;
    }
}
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/Bleeding.java
package net.dumbcode.projectnublar.entity.dinosaur;

import com.mojang.serialization.Codec;
import net.dumbcode.projectnublar.api.dinosaur.BleedRules;
import net.dumbcode.projectnublar.api.dinosaur.BloodTrail;

/**
 * The open wounds of one dinosaur on the server: the units of {@link BleedRules}, which are saved,
 * and the {@link BloodTrail} that it leaves, which is not. An animal that does not bleed costs one
 * compare per tick.
 */
public final class Bleeding {
    private static final String UNITS_KEY = "bleed_units";

    private final Dinosaur animal;
    private final BloodTrail trail = new BloodTrail();
    private int units;
    private long nextPulse;

    Bleeding(Dinosaur animal) {
        this.animal = animal;
    }

    /** Returns the spots of blood that this animal left. */
    public BloodTrail trail() {
        return this.trail;
    }

    /** Returns whether a wound is open. */
    public boolean isOpen() {
        return this.units > 0;
    }

    /** Returns the level that the clients draw, 0 to 3. */
    byte drawnLevel() {
        return BleedRules.drawnLevel(this.units);
    }

    /** Call it when a part of the body gets a new wound (D707). */
    void onWound() {
        if (!this.isOpen()) {
            this.nextPulse = this.animal.level().getGameTime() + BleedRules.PULSE_TICKS;
        }
        this.units = BleedRules.unitsAfterWound(this.units);
    }

    /** Call it once a server tick for a living animal, after it moved. */
    void tick() {
        if (this.units <= 0) {
            return;
        }
        long now = this.animal.level().getGameTime();
        this.trail.leave(this.animal.getX(), this.animal.getY(), this.animal.getZ(), now);
        if (now < this.nextPulse) {
            return;
        }
        this.nextPulse = now + BleedRules.PULSE_TICKS;
        BleedRules.Activity activity = this.activity();
        this.units = activity.unitsAfterPulse(this.units);
        this.lose(activity.healthLoss(this.animal.getMaxHealth()));
    }

    /** Loads the units. */
    void read(NublarSaveContainer save) {
        this.units = save.get(UNITS_KEY, Codec.INT).orElse(0);
    }

    /** Saves the units, or no key with no open wound. */
    void write(NublarSaveContainer save) {
        save.put(UNITS_KEY, Codec.INT, this.units > 0 ? this.units : null);
    }

    private BleedRules.Activity activity() {
        if (DinoBodyRotationControl.isDown(this.animal)) {
            return BleedRules.Activity.LYING;
        }
        if (this.animal.isRunning()) {
            return BleedRules.Activity.RUNNING;
        }
        double dx = this.animal.getX() - this.animal.xo;
        double dz = this.animal.getZ() - this.animal.zo;
        boolean isMoving = dx * dx + dz * dz > 1.0E-4;
        return isMoving ? BleedRules.Activity.WALKING : BleedRules.Activity.STANDING;
    }

    /**
     * Takes health with no hit: a hit would make the animal flinch, and vanilla would refuse the
     * next bite for 10 ticks.
     */
    private void lose(float health) {
        if (health <= 0) {
            return;
        }
        this.animal.setHealth(this.animal.getHealth() - health);
        if (this.animal.getHealth() <= 0) {
            // As dieOfNeed does. The kill counts for a player who hurt it in the last 5 seconds.
            this.animal.die(this.animal.damageSources().generic());
        }
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/api/dinosaur/BleedRulesTest.java
package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** What one deep wound costs an animal that runs, stands or lies. */
class BleedRulesTest {
    private static final float MAX_HEALTH = 100;
    private static final double TOLERANCE = 1e-4;

    @Test
    void eachNewWoundBleedsAndThreeAreTheMost() {
        assertEquals(400, BleedRules.unitsAfterWound(0));
        assertEquals(800, BleedRules.unitsAfterWound(400));
        assertEquals(1_200, BleedRules.unitsAfterWound(1_100));
    }

    @Test
    void aRunnerLosesTenPercentOfOneWoundAndASleeperNothing() {
        assertEquals(10.0, healthLostToOneWound(BleedRules.Activity.RUNNING), TOLERANCE);
        assertEquals(2.5, healthLostToOneWound(BleedRules.Activity.WALKING), TOLERANCE);
        assertEquals(1.25, healthLostToOneWound(BleedRules.Activity.STANDING), TOLERANCE);
        assertEquals(0.0, healthLostToOneWound(BleedRules.Activity.LYING), TOLERANCE);
    }

    @Test
    void aWoundClosesFourTimesAsFastForAnAnimalThatLies() {
        assertEquals(80, BleedRules.Activity.LYING.unitsAfterPulse(400));
        assertEquals(320, BleedRules.Activity.STANDING.unitsAfterPulse(400));
        assertEquals(0, BleedRules.Activity.LYING.unitsAfterPulse(80));
    }

    @Test
    void theDrawnLevelRisesWithTheUnits() {
        assertEquals(0, BleedRules.drawnLevel(0));
        assertEquals(1, BleedRules.drawnLevel(1));
        assertEquals(2, BleedRules.drawnLevel(401));
        assertEquals(3, BleedRules.drawnLevel(1_200));
    }

    private static double healthLostToOneWound(BleedRules.Activity activity) {
        int units = BleedRules.UNITS_PER_WOUND;
        double lost = 0;
        int pulses = 0;
        while (units > 0) {
            units = activity.unitsAfterPulse(units);
            lost += activity.healthLoss(MAX_HEALTH);
            pulses++;
            assertTrue(pulses < 1_000, "the wound never closes");
        }
        return lost;
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/api/dinosaur/BloodTrailTest.java
package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The spots that a bleeding animal leaves and how a hunter follows them. */
class BloodTrailTest {
    private static final double SIGHT_BLOCKS = 8;

    @Test
    void spotsStandThreeBlocksApart() {
        BloodTrail trail = new BloodTrail();
        assertTrue(trail.leave(0, 64, 0, 10));
        assertFalse(trail.leave(2.9, 64, 0, 20));
        assertTrue(trail.leave(3, 64, 0, 30));
    }

    @Test
    void aHunterGoesFromSpotToSpotToTheNewest() {
        BloodTrail trail = straightTrail(10);
        double x = 0;
        long after = -1;
        int steps = 0;
        for (int slot = trail.nextAfter(after, x, 64, 0, SIGHT_BLOCKS, 100);
                slot != BloodTrail.NONE;
                slot = trail.nextAfter(after, x, 64, 0, SIGHT_BLOCKS, 100)) {
            assertEquals(steps * 3.0, trail.x(slot));
            x = trail.x(slot);
            after = trail.time(slot);
            steps++;
        }
        assertEquals(10, steps);
        assertEquals(27.0, x);
    }

    @Test
    void aSpotOutOfSightOrTooOldIsNotRead() {
        BloodTrail trail = straightTrail(1);
        assertEquals(BloodTrail.NONE, trail.nextAfter(-1, 8.1, 64, 0, SIGHT_BLOCKS, 100));
        assertNotEquals(BloodTrail.NONE, trail.nextAfter(-1, 8, 64, 0, SIGHT_BLOCKS, 100));
        assertEquals(BloodTrail.NONE, trail.nextAfter(-1, 0, 64, 0, SIGHT_BLOCKS, 2_401));
    }

    @Test
    void theOldestSpotGoesFirst() {
        BloodTrail trail = straightTrail(BloodTrail.SPOTS + 1);
        int slot = trail.nextAfter(-1, 0, 64, 0, SIGHT_BLOCKS, 100);
        assertEquals(3.0, trail.x(slot));
    }

    private static BloodTrail straightTrail(int spots) {
        BloodTrail trail = new BloodTrail();
        for (int i = 0; i < spots; i++) {
            trail.leave(i * 3.0, 64, 0, i);
        }
        return trail;
    }
}
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/client/particle/WalkDrops.java
package net.dumbcode.projectnublar.client.particle;

/**
 * Spreads the blood drops of one wounded animal along the way that it walks: one drop for each
 * stretch of way, not for each time step. A slow animal and a fast one leave the same trail, and
 * one that stands leaves no more drops. The drops of a tick lie on the line that the animal moved,
 * so a sprint shows no gap.
 *
 * <p>Call {@link #advance} once per client tick, then read each drop. One object per animal, with
 * no object per drop. Client thread only.
 */
public final class WalkDrops {
    /** The most drops of one tick. */
    public static final int MOST_PER_TICK = 4;

    /** A move in blocks in one tick above which the animal did not walk. */
    public static final double JUMP = 8.0;

    private double lastX;
    private double lastY;
    private double lastZ;
    private boolean started;
    private double sinceDrop;
    private double moved;
    private double firstDropAt;
    private double spacing = 1.0;
    private double stepX;
    private double stepY;
    private double stepZ;

    /**
     * Moves the animal on.
     *
     * @param x the x of the wounded leg's foot
     * @param y the y of the ground under it
     * @param z the z of the wounded leg's foot
     * @param spacing the way in blocks between two drops, above 0
     * @return the drops of this tick, 0 to {@value #MOST_PER_TICK}
     */
    public int advance(double x, double y, double z, double spacing) {
        this.spacing = spacing;
        stepX = started ? x - lastX : 0.0;
        stepY = started ? y - lastY : 0.0;
        stepZ = started ? z - lastZ : 0.0;
        lastX = x;
        lastY = y;
        lastZ = z;
        started = true;
        moved = Math.hypot(stepX, stepZ);
        if (moved > JUMP) {
            sinceDrop = 0.0;
            return 0;
        }
        firstDropAt = spacing - sinceDrop;
        sinceDrop += moved;
        int due = (int) (sinceDrop / spacing);
        sinceDrop -= due * spacing;
        return Math.min(due, MOST_PER_TICK);
    }

    /**
     * Returns the x of a drop of the last {@link #advance}.
     *
     * @param index the drop, 0 to the returned count less 1
     */
    public double x(int index) {
        return lastX - stepX * behind(index);
    }

    /**
     * Returns the y of a drop of the last {@link #advance}.
     *
     * @param index the drop, 0 to the returned count less 1
     */
    public double y(int index) {
        return lastY - stepY * behind(index);
    }

    /**
     * Returns the z of a drop of the last {@link #advance}.
     *
     * @param index the drop, 0 to the returned count less 1
     */
    public double z(int index) {
        return lastZ - stepZ * behind(index);
    }

    /** The part of the tick's move that lies ahead of a drop. */
    private double behind(int index) {
        return moved == 0.0 ? 0.0 : 1.0 - (firstDropAt + index * spacing) / moved;
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/client/particle/WalkDropsTest.java
package net.dumbcode.projectnublar.client.particle;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The blood drops of a wounded animal along its way. */
class WalkDropsTest {
    private static final double CLOSE = 1.0E-6;
    private static final double SPACING = 1.5;

    @Test
    void aSlowAndAFastAnimalLeaveTheSameNumberOfDrops() {
        assertEquals(20, dropsOver30Blocks(0.05));
        assertEquals(20, dropsOver30Blocks(0.6));
    }

    @Test
    void anAnimalThatStandsLeavesNothingMore() {
        WalkDrops drops = new WalkDrops();
        for (int tick = 0; tick < 200; tick++) {
            assertEquals(0, drops.advance(5.0, 64.0, 5.0, SPACING));
        }
    }

    @Test
    void theDropsOfOneTickLieOnTheWay() {
        WalkDrops drops = new WalkDrops();
        drops.advance(0.0, 64.0, 0.0, SPACING);
        assertEquals(2, drops.advance(4.0, 66.0, 0.0, SPACING));
        assertEquals(1.5, drops.x(0), CLOSE);
        assertEquals(64.75, drops.y(0), CLOSE);
        assertEquals(3.0, drops.x(1), CLOSE);
        assertEquals(0.0, drops.z(1), CLOSE);
    }

    @Test
    void theWayLeftOverCountsForTheNextDrop() {
        WalkDrops drops = new WalkDrops();
        drops.advance(0.0, 64.0, 0.0, SPACING);
        assertEquals(0, drops.advance(1.0, 64.0, 0.0, SPACING));
        assertEquals(1, drops.advance(2.0, 64.0, 0.0, SPACING));
        assertEquals(1.5, drops.x(0), CLOSE);
    }

    @Test
    void aTeleportLeavesNoDrops() {
        WalkDrops drops = new WalkDrops();
        drops.advance(0.0, 64.0, 0.0, SPACING);
        assertEquals(0, drops.advance(500.0, 64.0, 0.0, SPACING));
        assertEquals(0, drops.advance(501.0, 64.0, 0.0, SPACING));
    }

    @Test
    void aTickNeverGivesMoreThanFourDrops() {
        WalkDrops drops = new WalkDrops();
        drops.advance(0.0, 64.0, 0.0, SPACING);
        assertEquals(WalkDrops.MOST_PER_TICK, drops.advance(8.0, 64.0, 0.0, 0.5));
    }

    private static int dropsOver30Blocks(double speed) {
        WalkDrops drops = new WalkDrops();
        int count = 0;
        int ticks = (int) Math.round(30.02 / speed);
        for (int tick = 0; tick <= ticks; tick++) {
            count += drops.advance(0.0, 64.0, tick * speed, SPACING);
        }
        return count;
    }
}
```

**Call places in `Dinosaur.java`**

```text
client tick, with BLEED_LEVEL above 0, on the ground and not in water:
                  int marks = drops.advance(getX(), getY(), getZ(), spacing of the level);
                  one flat F2.14 mark at drops.x(i), drops.y(i), drops.z(i) for each

field:            private final Bleeding bleeding = new Bleeding(this);
                  public Bleeding bleeding() { return this.bleeding; }

F2.16, where a D707 slot becomes a wound:
                  this.bleeding.onWound();

tick (3089):      this.nextRegenGameTime = this.bleeding.isOpen()
                          ? GenomeEffects.REGEN_NOT_SET
                          : GenomeEffects.tickRegen(this, this.nextRegenGameTime);

tick, in the last server block (not dead):
                  this.bleeding.tick();
                  this.entityData.set(BLEED_LEVEL, this.bleeding.drawnLevel());

save and load:    this.bleeding.write(this.saveContainer);  this.bleeding.read(this.saveContainer);

HerdNeeds.needsAllowRest: a bleeding animal with no threat near may always rest (as isWaterTired).
F2.19 lost prey (D712), after the look at the last seen spot:
                  int spot = prey.bleeding().trail().nextAfter(lastSpotTime, x, y, z, 16, now);
```

`SynchedEntityData.set` sends nothing when the value is the same.

**Tests in the game.** (1) A Triceratops with one new leg wound loses no more health while it lies, and heals after the wound closes. (2) The same animal on a run of 400 ticks loses 10 % more. (3) A raptor whose prey ran round a wall ends at the prey through the spots, with the key on, and searches the last seen spot with the key off. (4) Save and load in the middle keep the units. (5) A pulse plays no flinch, and a bite in the same tick still hurts.

---

## CO2 Carnivores judge a fight by who would fall first

**What the player sees.** A raptor attacks you when you hold nothing, and it thinks twice when you draw an iron sword. Two raptors come anyway. A T. rex is not afraid of a fat, harmless animal. A player in full diamond armour makes even a T. rex look for other prey when it is hurt.

**Why it beats the plan.** The present score adds health, armour, damage and speed with fixed weights (`DinoNeedsUtils.getThreatScore`). So 100 health with no weapon counts like a great fighter, and speed makes an animal "strong". The new score has a meaning: of two fighters, the stronger one is still alive at the end. The F2.19 sum for packs works with it as it is.

**Package.** F2.19 (prey pick, pack threat) and F2.21 (stand or run).
**Source rows.** XB144, XB158, XB159, XB165.

**Formula.** strength = √(health ÷ share of damage that armour lets through × damage per second)

| Fighter | Strength | Fighter | Strength |
|---|---|---|---|
| Brachiosaurus | 48.7 | Player, full diamond with sword | 28.3 |
| T. rex | 42.7 | Player, iron sword | 13.9 |
| Triceratops | 38.9 | Player, bare hands | 6.3 |
| Velociraptor | 12.0 | Polar bear | 13.4 |
| Dilophosaurus | 11.1 | Cow | 2.2 |
| Gallimimus | 7.8 | | |

Four raptors together (48.0) are stronger than a T. rex, three (36.0) are not. The values are for adults with the stats of now.

Source: theirs compares hits to kill (own health ÷ their attack − their health ÷ own attack) and has no armour and no strike rate. Ours adds both with vanilla's own armour rule.

**State.** None. It reads attributes, as the present score does.
**Key.** `needs.threat_by_fight_time` (false). D963 says "by the threat score that the code has", so the lead decides.
**Where it counts.** Only when a hunter picks its prey, and in the stand-or-run test of H2 (`38_designs_herbivores.md`), which has a ratio of 2 and does not change its mind at once. Not in the test that runs in each tick of a hunt (D1086, `Dinosaur.java:2443-2452`): a stone sword in the hand gives 12.6 against the 12.0 of a lone raptor, so to select it would end the hunt in that tick. CO2 and H2 share one switch.
**What moves with it.** The factor 10 for a starving hunter (`STARVING_RISK`) goes with D722 in any case. The tests that hold present scores need the new values when the key turns on. `getHuntTargetValue` divides the food by the threat and only compares one prey with another, so it needs no new constant; the order of the prey can change.
**Cost at 100 animals.** A few attribute reads and one square root per scored target, at the same places as now.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/api/dinosaur/FightStrength.java
package net.dumbcode.projectnublar.api.dinosaur;

/**
 * How strong a fighter is, from the time that a fight takes. Of two fighters, the one with the
 * larger strength is the one that is still alive at the end: the ratio of the squares of two
 * strengths is the ratio of the times in which each kills the other. Strengths of a pack add up.
 *
 * <p>An animal with much health and no weapon is weak here, and an armed player is strong.
 */
public final class FightStrength {
    /** The blow that the armour is judged by: about a sword, a bite or a horn. */
    static final double USUAL_BLOW = 8;

    /** Vanilla lets an equal blow hurt only every 10 ticks. */
    static final double MOST_STRIKES_PER_SECOND = 2;

    /** An animal that cannot attack still kicks a little, so nothing has a strength of 0. */
    static final double LEAST_DAMAGE_PER_SECOND = 0.5;

    // Vanilla's armour rule, CombatRules.getDamageAfterAbsorb.
    private static final double MOST_ARMOUR = 20;
    private static final double ARMOUR_DIVIDER = 25;
    private static final double LEAST_ARMOUR_SHARE = 0.2;
    private static final double BASE_TOUGHNESS = 2;
    private static final double TOUGHNESS_DIVIDER = 4;

    private FightStrength() {
        throw new AssertionError();
    }

    /**
     * What the strength reads of one fighter.
     *
     * @param health its health now
     * @param armour its armour points
     * @param toughness its armour toughness
     * @param damage the damage of one blow
     * @param strikesPerSecond how often it strikes
     */
    public record Fighter(
            double health,
            double armour,
            double toughness,
            double damage,
            double strikesPerSecond) {}

    /** Returns the strength of a fighter: the root of its health behind armour times its damage. */
    public static double of(Fighter fighter) {
        double strikes = Math.min(MOST_STRIKES_PER_SECOND, fighter.strikesPerSecond());
        double perSecond = Math.max(LEAST_DAMAGE_PER_SECOND, fighter.damage() * strikes);
        double taken = 1 - armourShare(fighter.armour(), fighter.toughness());
        return Math.sqrt(Math.max(0, fighter.health()) / taken * perSecond);
    }

    /** The share of a usual blow that the armour takes away, 0 to 0.8. */
    static double armourShare(double armour, double toughness) {
        double worn = armour - USUAL_BLOW / (BASE_TOUGHNESS + toughness / TOUGHNESS_DIVIDER);
        double held = Math.min(MOST_ARMOUR, Math.max(worn, armour * LEAST_ARMOUR_SHARE));
        return held / ARMOUR_DIVIDER;
    }
}
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/util/Fighters.java
package net.dumbcode.projectnublar.util;

import net.dumbcode.projectnublar.api.dinosaur.FightStrength;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

/** Reads the {@link FightStrength} of a living entity from its attributes. */
public final class Fighters {
    /** A dinosaur strikes once in 40 ticks: 20 to the damage and 20 to the next start. */
    private static final double DINOSAUR_STRIKES = 0.5;

    /** A vanilla mob strikes once in 20 ticks. */
    private static final double MOB_STRIKES = 1;

    private Fighters() {
        throw new AssertionError();
    }

    /**
     * Returns the strength of an entity at its health of now. The weapon in the hand of a player
     * counts, because the hunter sees it. It reads attributes only, so tick code may call it.
     */
    public static float strengthOf(LivingEntity entity) {
        boolean canStrike = entity.getAttribute(Attributes.ATTACK_DAMAGE) != null;
        double damage = canStrike ? entity.getAttributeValue(Attributes.ATTACK_DAMAGE) : 0;
        return (float)
                FightStrength.of(
                        new FightStrength.Fighter(
                                entity.getHealth(),
                                entity.getArmorValue(),
                                entity.getAttributeValue(Attributes.ARMOR_TOUGHNESS),
                                damage,
                                strikesPerSecond(entity)));
    }

    private static double strikesPerSecond(LivingEntity entity) {
        if (entity instanceof Player) {
            return entity.getAttributeValue(Attributes.ATTACK_SPEED);
        }
        return entity instanceof Dinosaur ? DINOSAUR_STRIKES : MOB_STRIKES;
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/api/dinosaur/FightStrengthTest.java
package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The strengths of the adults of the six species and of what they meet. */
class FightStrengthTest {
    private static final double TOLERANCE = 0.05;
    private static final double RAPTOR = dinosaur(35, 4, 8);
    private static final double TYRANNOSAURUS = dinosaur(155, 12, 16);
    private static final double IRON_SWORD_PLAYER = player(0, 0, 6, 1.6);

    @Test
    void theSixAdults() {
        assertEquals(42.7, TYRANNOSAURUS, TOLERANCE);
        assertEquals(48.7, dinosaur(300, 10, 12), TOLERANCE, "Brachiosaurus");
        assertEquals(38.9, dinosaur(140, 14, 13), TOLERANCE, "Triceratops");
        assertEquals(12.0, RAPTOR, TOLERANCE);
        assertEquals(11.1, dinosaur(40, 3, 6), TOLERANCE, "Dilophosaurus");
        assertEquals(7.8, dinosaur(40, 2, 3), TOLERANCE, "Gallimimus");
    }

    @Test
    void fourRaptorsAreStrongerThanATyrannosaurusAndThreeAreNot() {
        assertTrue(3 * RAPTOR < TYRANNOSAURUS);
        assertTrue(4 * RAPTOR > TYRANNOSAURUS);
    }

    @Test
    void oneRaptorFearsASwordAndNotAFist() {
        assertTrue(RAPTOR > player(0, 0, 1, 4), "a fist");
        assertTrue(RAPTOR < IRON_SWORD_PLAYER, "an iron sword");
        assertTrue(2 * RAPTOR > IRON_SWORD_PLAYER, "two raptors");
    }

    @Test
    void healthWithNoWeaponIsNoStrength() {
        double toughPig = strength(200, 0, 0, 0, 1);
        assertEquals(10.0, toughPig, TOLERANCE);
        assertTrue(toughPig < RAPTOR);
    }

    @Test
    void theRatioIsThatOfTheTimesToKill() {
        double times = secondsToKill(155, 12, 13) / secondsToKill(140, 14, 16);
        double ratio = TYRANNOSAURUS / dinosaur(140, 14, 13);
        assertEquals(times, ratio * ratio, 1e-9);
    }

    @Test
    void theArmourShareFollowsVanilla() {
        assertEquals(0.032, FightStrength.armourShare(4, 0), 1e-9);
        assertEquals(0.72, FightStrength.armourShare(20, 8), 1e-9);
        assertEquals(0.0, FightStrength.armourShare(0, 0), 1e-9);
    }

    /** The time in which blows of a damage, twice in 4 seconds, kill a body of this health. */
    private static double secondsToKill(double health, double armour, double damage) {
        double taken = 1 - FightStrength.armourShare(armour, 0);
        return health / (damage * taken * 0.5);
    }

    private static double dinosaur(double health, double armour, double damage) {
        return strength(health, armour, 0, damage, 0.5);
    }

    private static double player(double armour, double toughness, double damage, double strikes) {
        return strength(20, armour, toughness, damage, strikes);
    }

    private static double strength(
            double health, double armour, double toughness, double damage, double strikes) {
        return FightStrength.of(
                new FightStrength.Fighter(health, armour, toughness, damage, strikes));
    }
}
```

**Call place**

```text
The pick of a new prey (F2.19) and StandOrRun (F2.21), in place of getThreatScore:
        if (NublarConfig.species().threatByFightTime()) {
            return Fighters.strengthOf(entity);
        }
```

**Tests in the game.** A fed raptor picks a cow and not a player with an iron sword at equal distance. Four raptors with the key on may hunt a T. rex, three may not.

---

## CO3 The pause between two strikes follows the fight

**What the player sees.** You cannot count the time between two bites. Stop a bite with a heavy blow, and the animal holds back for a few seconds: your moment to run. But if you only stand there and stare, it gets bolder and attacks sooner and sooner.

**Why it beats the plan.** Today each dinosaur strikes every 40 ticks (`BiteAttack(20)` plus 20 ticks, `Dinosaur.java:3065`). The plan circles 20 to 60 ticks between strikes (D529), which is random but does not react to you. A stopped strike (audit 100) has no effect on the next one.

**Package.** F2.21.
**Source rows.** XB83, XB94, XB99, XB133, XB146, XB157, XB162, XB163, XB219 (their fault: caution grows for ever; ours stops at 100 ticks).

**State.** One `FightTempo` per fight, server only, not saved. It starts new with each attack target.

**Steps and values** (species pause 40 ticks, middle roll)

| Event | Effect | Next pause |
|---|---|---|
| start of the fight | ±30 % | 28 to 52 |
| 40 ticks with no hit, 1, 2, 3, 4 times | −10, −30, −60, −75 % | 36, 28, 16, 10 |
| a blow stopped its strike | +50 to 100 ticks, at most 100 in all | 90 to 140 |
| it hits, or is hit with no stop | impatience gone, caution −25 ticks | back to 40 step by step |

Source: ±30 % and +50 to +120 are theirs. The step of 40 ticks is own (theirs: 80): a fight with no hit ends after 200 ticks (D769), and all four steps must fit into it. The limits (10 and 100 ticks) are own.

**Keys.** Species data `behaviour.strike_pause_ticks` (T. rex 60, Triceratops 60, Brachiosaurus 80, Velociraptor 30, Dilophosaurus 40, Gallimimus 40; own) and the switch `combat.tempo_follows_fight` (false until the lead agrees, because D529 fixes 20 to 60 ticks).
**Cost at 100 animals.** One small record per event of a fight, nothing per tick.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/api/dinosaur/FightTempo.java
package net.dumbcode.projectnublar.api.dinosaur;

/**
 * The mood of one fighter that sets the pause before its next strike. A blow that stops its attack
 * makes it careful. A stand-off with no hit makes it impatient. And no two pauses are equal, so a
 * player cannot count them.
 *
 * @param cautionTicks the ticks that it waits longer, 0 to {@link #MOST_CAUTION_TICKS}
 * @param quietSteps how many steps of {@link #QUIET_STEP_TICKS} passed since the last hit
 */
public record FightTempo(int cautionTicks, int quietSteps) {
    /** The mood at the start of a fight. */
    public static final FightTempo START = new FightTempo(0, 0);

    /** With no hit for this long, the fighter gets one step more impatient. */
    public static final int QUIET_STEP_TICKS = 40;

    /** The most ticks that caution adds. */
    public static final int MOST_CAUTION_TICKS = 100;

    /** The shortest pause, whatever the mood. */
    public static final int LEAST_PAUSE_TICKS = 10;

    private static final int CAUTION_PER_STOP_TICKS = 50;
    private static final int CAUTION_LOST_PER_HIT_TICKS = 25;
    private static final int MOST_QUIET_STEPS = 4;
    private static final double EAGER_PER_STEP = 0.1;
    private static final double LEAST_PAUSE_SHARE = 0.25;
    private static final double SPREAD = 0.3;

    /** Returns the mood after the fighter hit its opponent or was hit with no stop. */
    public FightTempo afterHit() {
        return new FightTempo(Math.max(0, this.cautionTicks - CAUTION_LOST_PER_HIT_TICKS), 0);
    }

    /**
     * Returns the mood after a blow stopped its attack.
     *
     * @param roll a random number, 0 to 1
     */
    public FightTempo afterStopped(double roll) {
        int more = (int) Math.round(CAUTION_PER_STOP_TICKS * (1 + roll));
        return new FightTempo(Math.min(MOST_CAUTION_TICKS, this.cautionTicks + more), 0);
    }

    /** Returns the mood after one more step of time with no hit. */
    public FightTempo afterQuietStep() {
        return new FightTempo(this.cautionTicks, Math.min(MOST_QUIET_STEPS, this.quietSteps + 1));
    }

    /**
     * Returns the ticks before the next strike. Each quiet step takes away more than the one
     * before: 10, 30 and 60 % of the pause, down to a quarter of it.
     *
     * @param speciesPauseTicks the usual pause of the species
     * @param roll a random number, 0 to 1
     */
    public int pauseTicks(int speciesPauseTicks, double roll) {
        double usual = speciesPauseTicks * (1 - SPREAD + 2 * SPREAD * roll);
        int growing = this.quietSteps * (this.quietSteps + 1) / 2;
        double share = Math.max(LEAST_PAUSE_SHARE, 1 - EAGER_PER_STEP * growing);
        return Math.max(LEAST_PAUSE_TICKS, (int) Math.round((usual + this.cautionTicks) * share));
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/api/dinosaur/FightTempoTest.java
package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The pause between two strikes and how the fight changes it. */
class FightTempoTest {
    private static final int PAUSE = 40;

    @Test
    void thePauseVariesByThirtyPercent() {
        assertEquals(28, FightTempo.START.pauseTicks(PAUSE, 0));
        assertEquals(40, FightTempo.START.pauseTicks(PAUSE, 0.5));
        assertEquals(52, FightTempo.START.pauseTicks(PAUSE, 1));
    }

    @Test
    void aStandOffMakesItImpatient() {
        FightTempo one = FightTempo.START.afterQuietStep();
        FightTempo two = one.afterQuietStep();
        FightTempo three = two.afterQuietStep();
        assertEquals(36, one.pauseTicks(PAUSE, 0.5));
        assertEquals(28, two.pauseTicks(PAUSE, 0.5));
        assertEquals(16, three.pauseTicks(PAUSE, 0.5));
        assertEquals(10, three.afterQuietStep().pauseTicks(PAUSE, 0.5));
        assertEquals(40, three.afterHit().pauseTicks(PAUSE, 0.5));
    }

    @Test
    void aStoppedAttackMakesItCarefulButNeverForGood() {
        FightTempo once = FightTempo.START.afterStopped(0);
        assertEquals(90, once.pauseTicks(PAUSE, 0.5));
        FightTempo often = once.afterStopped(1).afterStopped(1).afterStopped(1);
        assertEquals(140, often.pauseTicks(PAUSE, 0.5));
        assertEquals(115, often.afterHit().pauseTicks(PAUSE, 0.5));
    }

    @Test
    void noPauseIsShorterThanHalfASecond() {
        assertEquals(10, FightTempo.START.pauseTicks(1, 0));
    }
}
```

**Call place**

```text
Dinosaur.getFightingBehaviours (3065):
        new BiteAttack(20)
                .attackInterval((animal, target) -> animal.tempo().pauseTicks(
                        animal.strikePauseTicks(), animal.getRandom().nextDouble()))

BiteAttack.doDelayedAction, after a hit that hurt:      animal.setTempo(tempo.afterHit())
F2.7 stop of a strike by a heavy blow (audit 100):      animal.setTempo(tempo.afterStopped(roll))
F2.21 fight behaviour, every 40 ticks since the last hit: animal.setTempo(tempo.afterQuietStep())
```

`attackInterval(ToIntBiFunction)` is SmartBrainLib's own hook; it is asked once when the strike ends.

**Tests in the game.** With a target in reach that is never hit (a player in a boat behind a fence), the gaps get shorter over 160 ticks and stay at 10 ticks or more. At 200 ticks the fight ends (D769). After a stopped strike the next one comes 50 ticks later or more.

---

## CO4 A clever hunter learns to which side you dodge

**What the player sees.** A raptor swings its claws. You step to the left and it misses. You do it again and the claws land where you step. Now you must change sides or step back. A Triceratops needs six dodges to learn the same, so the old trick works on it for a long time.

**Why it beats the plan.** F2.7 makes a strike fair: the turn locks before the hit, so you can step aside (audit 199). It also makes it a trick that works for ever, against each species. The intelligence rating is already in the species data and gets a visible use here. The mod does this with a counter move, for which we have no clip; the side of the dodge needs none.

**Package.** F2.7 (turn lock) and F2.21.
**Source rows.** XB74, XB95, XB96, XB98, XB100, XB143.

**State.** One `DodgeMemory` (one number, −1 to 1) for the present attack target. Server only, not saved. It is cleared with a new target and 1,200 ticks after the last strike.

**Only claw and horn strikes.** They lock the turn 6 ticks before the hit (audit 199), and in that time a sprinting player at 2 blocks moves about 40° round the animal. A bite locks for 2 ticks only: he moves 16°, and the bite reaches 45° to each side. Nobody can step out of a bite sideways, so there is nothing to learn. The Tyrannosaurus only bites, so it learns nothing.

**Steps**

1. At the turn lock of a strike with a lock of 6 ticks or more, note the bearing to the target. At the hit tick, take the difference.
2. lean += (side − lean) × 0.05 × intelligence (at most 0.5). Less than 10° counts as "stood still" (side 0).
3. At the next turn lock, aim beside the target by lean × min(20°, half of the half-width of the strike), when |lean| is 0.35 or more.

| Species (middle intelligence) | Learns after | Aim after 2 equal dodges, strike 90° wide |
|---|---|---|
| Velociraptor (8.05) | 1 dodge | 12.9° |
| Triceratops (1.5) | 6 dodges | none yet |

A player who stands still is always hit: the aim never leaves half of the half-width. All values are own; theirs learns the rhythm and not the side.

**Keys.** `combat.learns_dodges` (true). The intelligence comes from the species data (`behaviour` intelligence rating) with the gene.
**Cost at 100 animals.** Two angle computations per strike.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/api/dinosaur/DodgeMemory.java
package net.dumbcode.projectnublar.api.dinosaur;

/**
 * What a fighter has learned about the side to which its opponent steps out of a strike. A clever
 * species learns it after one or two dodges and then aims a little to that side. An opponent who
 * changes sides, or stands still, makes it unlearn.
 *
 * @param lean the learned side: -1 always to smaller yaw, 1 always to larger yaw, 0 unknown
 */
public record DodgeMemory(double lean) {
    /** Nothing learned. */
    public static final DodgeMemory NONE = new DodgeMemory(0);

    /** The most that a fighter aims to the side, in degrees. */
    public static final double MOST_AIM_DEGREES = 20;

    /** A strike that locks its turn later than this gives nobody the time to step out of it. */
    public static final int LEAST_LOCK_TICKS = 6;

    private static final double LEARN_PER_POINT = 0.05;
    private static final double MOST_LEARN = 0.5;
    private static final double STOOD_DEGREES = 10;
    private static final double LEAST_LEAN = 0.35;
    private static final double SAFE_SHARE = 0.5;

    /**
     * Returns the memory after one strike.
     *
     * @param movedDegrees how far the bearing to the opponent turned from the turn lock to the hit,
     *     as a wrapped angle; the sign gives the side
     * @param intelligence the intelligence rating of the fighter, 0 to 10
     */
    public DodgeMemory after(double movedDegrees, double intelligence) {
        double learn = Math.clamp(intelligence * LEARN_PER_POINT, 0, MOST_LEARN);
        double side = Math.abs(movedDegrees) < STOOD_DEGREES ? 0 : Math.signum(movedDegrees);
        return new DodgeMemory(this.lean + (side - this.lean) * learn);
    }

    /**
     * Returns how far beside the opponent the fighter aims when its turn locks, in degrees. It is
     * never more than half of the half-width of the strike, so one who stands still is always hit.
     *
     * @param halfWidthDegrees half of the angle of the hit area of this strike
     */
    public double aimDegrees(double halfWidthDegrees) {
        if (Math.abs(this.lean) < LEAST_LEAN) {
            return 0;
        }
        return this.lean * Math.min(MOST_AIM_DEGREES, halfWidthDegrees * SAFE_SHARE);
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/api/dinosaur/DodgeMemoryTest.java
package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** How fast each species learns a dodge, and what it does with it. */
class DodgeMemoryTest {
    private static final double RAPTOR = 8.05;
    private static final double TRICERATOPS = 1.5;
    private static final double HALF_WIDTH = 45;
    private static final double TOLERANCE = 0.01;

    @Test
    void aRaptorLearnsAtOnceAndATriceratopsAfterSixDodges() {
        assertEquals(1, dodgesToLearn(RAPTOR));
        assertEquals(6, dodgesToLearn(TRICERATOPS));
    }

    @Test
    void itAimsToTheSideOfTheDodge() {
        DodgeMemory right = DodgeMemory.NONE.after(30, RAPTOR).after(30, RAPTOR);
        DodgeMemory left = DodgeMemory.NONE.after(-30, RAPTOR).after(-30, RAPTOR);
        assertEquals(12.86, right.aimDegrees(HALF_WIDTH), TOLERANCE);
        assertEquals(-12.86, left.aimDegrees(HALF_WIDTH), TOLERANCE);
    }

    @Test
    void aChangeOfSideConfusesIt() {
        DodgeMemory memory = DodgeMemory.NONE.after(30, RAPTOR).after(-30, RAPTOR);
        assertEquals(0.0, memory.aimDegrees(HALF_WIDTH), TOLERANCE);
    }

    @Test
    void oneWhoStandsStillIsAlwaysHit() {
        DodgeMemory memory = DodgeMemory.NONE;
        for (int i = 0; i < 100; i++) {
            memory = memory.after(90, RAPTOR);
            assertTrue(Math.abs(memory.aimDegrees(15)) <= 7.5);
            assertTrue(Math.abs(memory.aimDegrees(HALF_WIDTH)) <= 20);
        }
    }

    private static int dodgesToLearn(double intelligence) {
        DodgeMemory memory = DodgeMemory.NONE;
        int dodges = 0;
        while (memory.aimDegrees(HALF_WIDTH) == 0) {
            memory = memory.after(30, intelligence);
            dodges++;
        }
        return dodges;
    }
}
```

**Call place** (F2.7 brings the turn lock; until then the place is the start of `BiteAttack`)

```text
at the turn lock, only if strike.lockTicks() >= DodgeMemory.LEAST_LOCK_TICKS:
                   float bearing = bearingTo(target);
                   animal.lockStrikeYaw(bearing + (float) memory.aimDegrees(strike.halfWidthDegrees()));
                   this.lockedBearing = bearing;
at the hit tick:   double moved = Mth.wrapDegrees(bearingTo(target) - this.lockedBearing);
                   memory = memory.after(moved, animal.intelligence());
```

**Tests in the game.** A target that is moved 2 blocks to the same side at each turn lock: the first raptor strike misses, a later one hits. The same with changed sides: no aim to the side.

---

## CO5 It turns on the one who hurts it most

**What the player sees.** A T. rex fights your Triceratops. You shoot it in the back: one arrow does nothing, but at the second quick one it leaves the Triceratops and comes for you, if the horns did not hurt it more. When you stop, it goes back to the horns that hurt more. You can pull a hunter off an animal that you want to save, and it costs you something.

**Why it beats the plan.** F2.21 says when an animal fights and when it runs, but not which of several attackers it takes. With no rule the first one keeps its attention for ever, and a player can shoot it in peace.

**Package.** F2.21.
**Source rows.** XB130, XB157, XB166.

**State.** `AttackerLedger`: four attackers, their harm and the time of it. Server only, not saved. Made at the first hit of a fight, dropped with the fight.

**Steps.** Each accepted hit adds its damage. Harm halves every 100 ticks. Another attacker takes over when its harm is more than 1.5 times that of the opponent of now, and at most every 40 ticks. An opponent that did little counts as 5 % of the animal's full health. So a scratch never turns it: a Tyrannosaurus (155 health) needs more than 11.6, and a full arrow takes 6.3 after its armour. This is for fights. A running hunt keeps its prey by the rule of BD-3.

Source: theirs is a chance of damage × factor per hit, at most once in 15 to 30 ticks. Ours has no roll, so the same fight gives the same answer and an arrow does not turn a giant by luck.

**It does not change:** a hunt that runs, the prey choice of a pack (the leader decides, BD-3), the server switch for players as targets (D488), Peaceful (D733), and an animal that runs away.

**Keys.** None; the three numbers are constants.
**Cost at 100 animals.** Four rows per hit. No search and nothing per tick.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/api/dinosaur/AttackerLedger.java
package net.dumbcode.projectnublar.api.dinosaur;

import java.util.UUID;
import org.jetbrains.annotations.Nullable;

/**
 * Who hurt an animal how much in the last seconds. In a fight against more than one opponent it
 * says when to turn to another: when that one now hurts clearly more than the opponent of the
 * moment. The harm halves every {@link #HALF_LIFE_TICKS}. Not saved. Not thread-safe.
 */
public final class AttackerLedger {
    /** So many attackers are remembered; the one with the least harm goes first. */
    static final int ROWS = 4;

    /** In this time the harm of an attacker counts for half. */
    static final int HALF_LIFE_TICKS = 100;

    /** Another attacker must have done this many times the harm of the opponent of now. */
    static final double SWITCH_FACTOR = 1.5;

    /** An opponent that did less harm than this share of the full health counts as if it did it. */
    static final double LEAST_HARM_SHARE = 0.05;

    /** So long an animal keeps an opponent before it turns to another. */
    static final int KEEP_TICKS = 40;

    private final @Nullable UUID[] attackers = new UUID[ROWS];
    private final double[] harms = new double[ROWS];
    private final long[] times = new long[ROWS];
    private long lastSwitch = Long.MIN_VALUE / 2;

    /** Makes a ledger with no attacker. */
    public AttackerLedger() {}

    /**
     * Writes down one hit.
     *
     * @param attacker the entity that made it
     * @param damage the health that it took
     * @param now the game time
     */
    public void hurtBy(UUID attacker, double damage, long now) {
        int row = this.rowOf(attacker);
        if (row < 0) {
            row = this.leastRow(now);
            this.attackers[row] = attacker;
            this.harms[row] = 0;
        }
        this.harms[row] = this.harmNow(row, now) + damage;
        this.times[row] = now;
    }

    /**
     * Returns the attacker to turn to, or null to keep the opponent of now. The caller tests that
     * the answer is still a valid target, and calls {@link #forget} for one that is not.
     *
     * @param opponent the opponent of now, or null for none
     * @param maxHealth the full health of the animal
     * @param now the game time
     */
    public @Nullable UUID betterOpponent(@Nullable UUID opponent, double maxHealth, long now) {
        if (now - this.lastSwitch < KEEP_TICKS) {
            return null;
        }
        int worst = 0;
        for (int row = 1; row < ROWS; row++) {
            if (this.harmNow(row, now) > this.harmNow(worst, now)) {
                worst = row;
            }
        }
        UUID attacker = this.attackers[worst];
        if (attacker == null || attacker.equals(opponent)) {
            return null;
        }
        int own = opponent == null ? -1 : this.rowOf(opponent);
        double least = opponent == null ? 0 : maxHealth * LEAST_HARM_SHARE;
        double ownHarm = Math.max(least, own < 0 ? 0 : this.harmNow(own, now));
        return this.harmNow(worst, now) > ownHarm * SWITCH_FACTOR ? attacker : null;
    }

    /** Notes that the animal turned to another opponent at this game time. */
    public void switched(long now) {
        this.lastSwitch = now;
    }

    /** Takes an attacker out: it died, left or is no valid target. */
    public void forget(UUID attacker) {
        int row = this.rowOf(attacker);
        if (row >= 0) {
            this.attackers[row] = null;
            this.harms[row] = 0;
        }
    }

    private int rowOf(UUID attacker) {
        for (int row = 0; row < ROWS; row++) {
            if (attacker.equals(this.attackers[row])) {
                return row;
            }
        }
        return -1;
    }

    private int leastRow(long now) {
        int least = 0;
        for (int row = 1; row < ROWS; row++) {
            if (this.harmNow(row, now) < this.harmNow(least, now)) {
                least = row;
            }
        }
        return least;
    }

    private double harmNow(int row, long now) {
        double halvings = (double) (now - this.times[row]) / HALF_LIFE_TICKS;
        return this.harms[row] * Math.pow(0.5, halvings);
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/api/dinosaur/AttackerLedgerTest.java
package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.UUID;
import org.junit.jupiter.api.Test;

/** When an animal in a fight turns to another attacker. */
class AttackerLedgerTest {
    private static final UUID RAPTOR = new UUID(0, 1);
    private static final UUID PLAYER = new UUID(0, 2);
    /** An adult Tyrannosaurus. */
    private static final double FULL_HEALTH = 155;

    @Test
    void itTurnsToTheOneThatHurtsClearlyMore() {
        AttackerLedger ledger = new AttackerLedger();
        ledger.hurtBy(RAPTOR, 8, 0);
        ledger.hurtBy(PLAYER, 11, 0);
        assertNull(ledger.betterOpponent(RAPTOR, FULL_HEALTH, 0), "11 is less than 1.5 x 8");
        ledger.hurtBy(PLAYER, 2, 0);
        assertEquals(PLAYER, ledger.betterOpponent(RAPTOR, FULL_HEALTH, 0));
    }

    @Test
    void oneArrowDoesNotTurnAGiantAndTheSecondDoes() {
        AttackerLedger ledger = new AttackerLedger();
        ledger.hurtBy(PLAYER, 6.3, 0);
        assertNull(ledger.betterOpponent(RAPTOR, FULL_HEALTH, 0));
        ledger.hurtBy(PLAYER, 6.3, 0);
        assertEquals(PLAYER, ledger.betterOpponent(RAPTOR, FULL_HEALTH, 0));
    }

    @Test
    void oldHarmFades() {
        AttackerLedger ledger = new AttackerLedger();
        ledger.hurtBy(PLAYER, 20, 0);
        ledger.hurtBy(RAPTOR, 8, 100);
        assertNull(ledger.betterOpponent(RAPTOR, FULL_HEALTH, 100), "20 counts for 10 after 100 ticks");
    }

    @Test
    void itKeepsAnOpponentForTwoSeconds() {
        AttackerLedger ledger = new AttackerLedger();
        ledger.switched(0);
        ledger.hurtBy(PLAYER, 20, 1);
        assertNull(ledger.betterOpponent(RAPTOR, FULL_HEALTH, 39));
        assertEquals(PLAYER, ledger.betterOpponent(RAPTOR, FULL_HEALTH, 40));
    }

    @Test
    void aForgottenAttackerIsNoAnswerAndTheLeastHarmGoesFirst() {
        AttackerLedger ledger = new AttackerLedger();
        ledger.hurtBy(PLAYER, 1, 0);
        for (int i = 10; i < 14; i++) {
            ledger.hurtBy(new UUID(0, i), i, 0);
        }
        assertEquals(new UUID(0, 13), ledger.betterOpponent(PLAYER, FULL_HEALTH, 0));
        for (int i = 10; i < 14; i++) {
            ledger.forget(new UUID(0, i));
        }
        assertNull(ledger.betterOpponent(null, FULL_HEALTH, 0), "the player's row went to a harder attacker");
    }
}
```

**Call place**

```text
Dinosaur.actuallyHurt, after super (health lost > 0, attacker is a LivingEntity):
        this.attackers().hurtBy(attacker.getUUID(), healthLost, now);
F2.21 fight decision, every 20 ticks (D523) and after a hit:
        UUID next = this.attackers().betterOpponent(targetId, this.getMaxHealth(), now);
        // level.getEntity(next); valid by isValidTarget -> set ATTACK_TARGET and switched(now); else forget(next)
```

**Tests in the game.** A T. rex with a Triceratops as target gets two full arrows within 40 ticks while the Triceratops does nothing: it turns to the player. With one arrow it stays, with or without a horn hit.

---

## CO6 A longer run-up makes the ram hit harder

**What the player sees.** A Triceratops that starts 6 blocks away pushes you over. One that comes from 16 blocks away throws you across the pen. So you do not run away in a line: you stay near it, behind a rock, or make it brake. As a rider you look for a long way before you strike.

**Why it beats the plan.** D992 has a least way of 6 blocks, a lane and a stun at a wall. Each ram hits the same. With the factor, distance is a choice for you, for the animal and for the rider.

**Package.** F2.21 (ram), R05 (ridden ram).
**Source rows.** XB137, XB138, XB140, XB142, XB215 (their fault: the charge is lost after the first of several hits; ours is read once per ram).

**State.** The point where the straight run began, in the ram behaviour. Not saved, not synced.

**Formula.** factor = max(0.5, (0.75 + 0.75 × clamp((way − 6) ÷ 10, 0, 1)) × speed at the touch ÷ run speed)

| Way | Factor | Damage of an adult Triceratops (13) | Knockback at 1.5 base |
|---|---|---|---|
| 6 blocks | 0.75 | 9.8 | 1.1 |
| 11 blocks | 1.125 | 14.6 | 1.7 |
| 16 blocks and more | 1.5 | 19.5 | 2.25 |

Theirs is up to 5 times the damage after 10 seconds of running. That kills a player in one hit, so ours ends at twice the short ram. The 16 blocks are own.

**Keys.** None; constants. **Cost.** One formula per ram.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/api/dinosaur/RunUpRules.java
package net.dumbcode.projectnublar.api.dinosaur;

/**
 * How hard a ram hits after its run-up: a long straight run at full speed hits twice as hard as a
 * short one. The same factor works on the damage and on the push. All numbers are start values.
 */
public final class RunUpRules {
    /** The shortest run-up, at which a ram may start. */
    public static final double LEAST_RUN_BLOCKS = 6;

    /** From this run-up on a ram does not get harder. */
    public static final double FULL_RUN_BLOCKS = 16;

    private static final double LEAST_FACTOR = 0.75;
    private static final double MOST_FACTOR = 1.5;
    private static final double FLOOR = 0.5;

    private RunUpRules() {
        throw new AssertionError();
    }

    /**
     * Returns the factor on the damage and the push of a ram, 0.5 to 1.5.
     *
     * @param runBlocks the way of the run since the last bend or stop, in blocks
     * @param speed the ground speed at the touch, in blocks per tick
     * @param runSpeed the full run speed of this animal, in blocks per tick
     */
    public static double factor(double runBlocks, double speed, double runSpeed) {
        double share =
                Math.clamp(
                        (runBlocks - LEAST_RUN_BLOCKS) / (FULL_RUN_BLOCKS - LEAST_RUN_BLOCKS),
                        0,
                        1);
        double byWay = LEAST_FACTOR + (MOST_FACTOR - LEAST_FACTOR) * share;
        double bySpeed = runSpeed <= 0 ? 0 : Math.clamp(speed / runSpeed, 0, 1);
        return Math.max(FLOOR, byWay * bySpeed);
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/api/dinosaur/RunUpRulesTest.java
package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The ram of an adult Triceratops, which runs 4.0 blocks per second. */
class RunUpRulesTest {
    private static final double RUN_SPEED = 0.2;
    private static final double TOLERANCE = 1e-9;

    @Test
    void aLongRunHitsTwiceAsHardAsAShortOne() {
        assertEquals(0.75, RunUpRules.factor(6, RUN_SPEED, RUN_SPEED), TOLERANCE);
        assertEquals(1.125, RunUpRules.factor(11, RUN_SPEED, RUN_SPEED), TOLERANCE);
        assertEquals(1.5, RunUpRules.factor(16, RUN_SPEED, RUN_SPEED), TOLERANCE);
        assertEquals(1.5, RunUpRules.factor(40, RUN_SPEED, RUN_SPEED), TOLERANCE);
    }

    @Test
    void aBrakingAnimalHitsLess() {
        assertEquals(0.75, RunUpRules.factor(16, RUN_SPEED / 2, RUN_SPEED), TOLERANCE);
        assertEquals(0.5, RunUpRules.factor(16, 0, RUN_SPEED), TOLERANCE);
        assertEquals(0.5, RunUpRules.factor(16, 1, 0), TOLERANCE);
    }
}
```

**Call place**

```text
F2.21 ram, at the first contact:
        double way = this.runStart.distanceTo(animal.position());
        double speed = animal.position().subtract(animal.oldPosition()).horizontalDistance();
        double factor = RunUpRules.factor(way, speed, animal.runBlocksPerTick());
        // damage x factor, then knockback x factor
```

**Tests in the game.** A ram over 6 and one over 16 blocks at a target with no armour: the second takes twice the health.

---

## CO7 A ridden dinosaur has a tap and a hold on one key

**What the player sees.** You ride a Triceratops. A click makes a quick blow with the horns. Hold the button: it lowers its head, and when you let go it charges. A line on the screen shows "Ram [hold Attack]" only when a ram is possible, with the key that you set. By the pond the use key says "Drink", by a fern it says "Eat". A click that comes a moment too early still counts.

**Why it beats the plan.** R05 has rules for speed, seat and trust and says that it has no full design yet. This gives the controls, all with clips that exist and with two keys that each player knows.

**Package.** R05 (Release 1).
**Source rows.** XB8, XB9, XB11, XB12, XB39, XB107, XB135, XB136, XB154, SM59.

| Species | Attack, tap | Attack, hold and let go | Use key at the mouth |
|---|---|---|---|
| Triceratops | `attack1` or `attack2` | `ramwindup`, then `ram` (CO6 gives the force) | `eat1`, `drink` |
| Brachiosaurus | `tailwhip` | `Stomp` | `eatingtall2` or `eat1`, `drink` |
| Gallimimus | `attack1` | none | `drink` |

**State.** One `MountKey` per rider on the server, not saved. The client sends the key only when it goes up or down (two small packets per press), and only while it rides.

**Values.** Tap up to 5 ticks, early press kept for 10 ticks (both theirs). The hold ends itself with the clip.

**Rules.** The two keys work the animal only while the main hand is empty. With a weapon or a bow in it a click hits or shoots from the saddle, as the plan has it (audits 329 and 390). One press gives one move (theirs sets the counter to zero, and so does ours). A second tap ends a call. An animal that bolts (D-rules of R05) clears the key. `MouthUse` offers only what the animal wants: food or water below 90 % of its bar, the lower one first.

**Hint line.** Draw it with the present list of the vehicles (`client/vehicle/KeyList.java`), which already shows the live key name.

**Cost.** One rider per animal, a few compares per tick. The mouth test runs every 5 ticks for the ridden animal only.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/api/dinosaur/MountKey.java
package net.dumbcode.projectnublar.api.dinosaur;

/**
 * One key of a rider that gives two moves: a tap and a hold. A tap that comes while the animal is
 * busy is kept for a moment and made as soon as it is free, so no press is lost. Each press gives
 * one move at most. The server runs it, once per tick, from the key state that the client sends.
 * Not thread-safe.
 */
public final class MountKey {
    /** A press of up to this many ticks is a tap. */
    static final int TAP_TICKS = 5;

    /** So long a tap waits for a busy animal. */
    static final int KEPT_TICKS = 10;

    private int heldTicks;
    private int keptTicks;
    private boolean isHolding;

    /** Makes a key that is up. */
    public MountKey() {}

    /** What the key asks for in one tick. */
    public enum Move {
        /** Nothing. */
        NONE,
        /** The quick move. */
        TAP,
        /** The strong move winds up. */
        HOLD_START,
        /** The key went up after a hold: the strong move goes off. */
        HOLD_END
    }

    /**
     * Takes the key state of one tick.
     *
     * @param isDown whether the key is down
     * @param isFree whether the animal can start a move now
     * @return the move to make now
     */
    public Move tick(boolean isDown, boolean isFree) {
        if (isDown) {
            this.heldTicks++;
            if (!this.isHolding && this.heldTicks > TAP_TICKS && isFree) {
                this.isHolding = true;
                this.keptTicks = 0;
                return Move.HOLD_START;
            }
        } else {
            boolean wasTap = this.heldTicks > 0 && this.heldTicks <= TAP_TICKS;
            boolean wasHold = this.isHolding;
            this.heldTicks = 0;
            this.isHolding = false;
            if (wasHold) {
                return Move.HOLD_END;
            }
            if (wasTap) {
                this.keptTicks = KEPT_TICKS;
            }
        }
        return this.keptTap(isFree);
    }

    /** Forgets all presses: the rider got off, or the animal bolts. */
    public void clear() {
        this.heldTicks = 0;
        this.keptTicks = 0;
        this.isHolding = false;
    }

    private Move keptTap(boolean isFree) {
        if (this.keptTicks == 0) {
            return Move.NONE;
        }
        if (isFree) {
            this.keptTicks = 0;
            return Move.TAP;
        }
        this.keptTicks--;
        return Move.NONE;
    }
}
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/api/dinosaur/MouthUse.java
package net.dumbcode.projectnublar.api.dinosaur;

/** What the use key of a rider does now, by what lies at the mouth of the animal. */
public enum MouthUse {
    /** Nothing in reach, or the animal wants nothing of it. No hint shows. */
    NONE,
    /** Food of its diet is in reach. */
    EAT,
    /** Water is in reach. */
    DRINK;

    /** Above this share of a bar the animal does not want more. */
    private static final double FULL_ABOVE = 0.9;

    /**
     * Returns the use for the need that is lower, among those that the place can meet.
     *
     * @param hasFood whether food of its diet is in reach of the mouth
     * @param hunger the hunger bar, 0 empty to 1 full
     * @param hasWater whether water is in reach of the mouth
     * @param thirst the thirst bar, 0 empty to 1 full
     */
    public static MouthUse pick(boolean hasFood, double hunger, boolean hasWater, double thirst) {
        boolean mayEat = hasFood && hunger <= FULL_ABOVE;
        boolean mayDrink = hasWater && thirst <= FULL_ABOVE;
        if (mayEat && mayDrink) {
            return hunger < thirst ? EAT : DRINK;
        }
        if (mayEat) {
            return EAT;
        }
        return mayDrink ? DRINK : NONE;
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/api/dinosaur/MountKeyTest.java
package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.dumbcode.projectnublar.api.dinosaur.MountKey.Move;
import org.junit.jupiter.api.Test;

/** The tap, the hold and the kept tap of a rider's key. */
class MountKeyTest {
    @Test
    void aShortPressIsOneTap() {
        MountKey key = new MountKey();
        press(key, 5, Move.NONE);
        assertEquals(Move.TAP, key.tick(false, true));
        assertEquals(Move.NONE, key.tick(false, true));
    }

    @Test
    void aLongPressIsOneHold() {
        MountKey key = new MountKey();
        press(key, 5, Move.NONE);
        assertEquals(Move.HOLD_START, key.tick(true, true));
        press(key, 20, Move.NONE);
        assertEquals(Move.HOLD_END, key.tick(false, true));
        assertEquals(Move.NONE, key.tick(false, true));
    }

    @Test
    void aTapWaitsForABusyAnimalButNotForEver() {
        MountKey key = new MountKey();
        key.tick(true, false);
        for (int i = 0; i < 9; i++) {
            assertEquals(Move.NONE, key.tick(false, false));
        }
        assertEquals(Move.TAP, key.tick(false, true));

        key.tick(true, false);
        for (int i = 0; i < 10; i++) {
            assertEquals(Move.NONE, key.tick(false, false));
        }
        assertEquals(Move.NONE, key.tick(false, true));
    }

    @Test
    void aHoldOnABusyAnimalStartsWhenItIsFree() {
        MountKey key = new MountKey();
        for (int i = 0; i < 12; i++) {
            assertEquals(Move.NONE, key.tick(true, false));
        }
        assertEquals(Move.HOLD_START, key.tick(true, true));
    }

    @Test
    void aClearedKeyMakesNoMove() {
        MountKey key = new MountKey();
        key.tick(true, true);
        key.clear();
        assertEquals(Move.NONE, key.tick(false, true));
    }

    private static void press(MountKey key, int ticks, Move expected) {
        for (int i = 0; i < ticks; i++) {
            assertEquals(expected, key.tick(true, true));
        }
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/api/dinosaur/MouthUseTest.java
package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** What a rider's use key does at a bush by a pond. */
class MouthUseTest {
    @Test
    void theLowerNeedComesFirst() {
        assertEquals(MouthUse.EAT, MouthUse.pick(true, 0.3, true, 0.6));
        assertEquals(MouthUse.DRINK, MouthUse.pick(true, 0.6, true, 0.3));
    }

    @Test
    void aFullAnimalTakesNothing() {
        assertEquals(MouthUse.DRINK, MouthUse.pick(true, 0.95, true, 0.8));
        assertEquals(MouthUse.NONE, MouthUse.pick(true, 0.95, false, 0.1));
    }
}
```

**Call place**

```text
R05 ride tick on the server:
        switch (this.attackKey.tick(this.isAttackDown, this.mayStartStrike())) {
            case TAP -> this.startStrike(quickStrike());
            case HOLD_START -> this.startWindUp();
            case HOLD_END -> this.releaseStrike();
            case NONE -> { }
        }
```

**Tests in the game.** A press of 3 ticks in the middle of a strike gives one more strike when it ends. A press of 20 ticks gives one ram and no blow.

---

## CO8 A calm animal watches what moves

**What the player sees.** You walk along the fence, and the head of the Brachiosaurus follows you for some seconds. Then a calf runs past and it looks at the calf. An animal that sees you is not a statue.

**Why it beats the plan.** The idle pool of F2.3 looks at a mate, or at a player who stands still within 8 blocks, for 45 to 90 ticks. A visitor who walks by, the usual case in a park, gets no look at all.

**Package.** F2.3 (idle look), drawn by the head look of F2.11.
**Source rows.** XB40, XB160.

**State.** None. The act "Look at a mate, or a still player within 8 blocks" of the F2.3 idle pool stays the only one that starts such a look, with its weight of 2. This design gives it two answers: whom to look at (the best score among the bodies that the sensor lists and sees) and for how long. The act sets vanilla's `LOOK_TARGET` for that time, and the present `DinosaurLookAtTarget` turns the head. A new herd member (D732) still comes first.

**Formula.** score = (1 − distance ÷ 16) × (0.25 + 0.75 × min(1, speed ÷ 0.2)) × (1 + min(2, height ÷ own height) ÷ 2) ÷ 2

| Sight, by a T. rex of 4 blocks height | Score | Look |
|---|---|---|
| player walks by at 8 blocks (0.2 per tick) | 0.31 | 77 ticks |
| player stands at 8 blocks | 0.08 | none (line is 0.1) |
| player stands at 4 blocks | 0.11 | 57 ticks |
| T. rex walks at 8 blocks (0.11 per tick) | 0.25 | 71 ticks |

The range of 16 blocks is theirs. The weight of movement is own.

**Keys.** None. **Cost at 100 animals.** No timer and no new behaviour. Each look goes once over the list that the sensor already holds and asks for one sight line.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/api/dinosaur/WatchRules.java
package net.dumbcode.projectnublar.api.dinosaur;

/**
 * Which of the bodies around it a calm animal looks at: near before far, moving before still, and
 * large before small. All numbers are start values.
 */
public final class WatchRules {
    /** How far a calm animal looks for something to watch, in blocks. */
    public static final double RANGE_BLOCKS = 16;

    /** Below this score nothing is worth a look. */
    public static final double LEAST_SCORE = 0.1;

    private static final double STILL_SHARE = 0.25;
    private static final double FAST_BLOCKS_PER_TICK = 0.2;
    private static final double MOST_SIZE = 2;
    private static final int LEAST_TICKS = 45;
    private static final int MORE_TICKS = 105;

    private WatchRules() {
        throw new AssertionError();
    }

    /**
     * Returns how much a body draws the look, 0 to 1.
     *
     * @param distanceBlocks the distance to it
     * @param blocksPerTick its ground speed
     * @param sizeRatio its height as a share of the height of the watcher
     */
    public static double score(double distanceBlocks, double blocksPerTick, double sizeRatio) {
        double near = Math.max(0, 1 - distanceBlocks / RANGE_BLOCKS);
        double moves = Math.min(1, blocksPerTick / FAST_BLOCKS_PER_TICK);
        double large = Math.min(MOST_SIZE, sizeRatio) / MOST_SIZE;
        return near * (STILL_SHARE + (1 - STILL_SHARE) * moves) * (1 + large) / 2;
    }

    /**
     * Returns how long the look lasts: 45 ticks for a dull sight, 150 for the best one.
     *
     * @param score the score of the body
     */
    public static int lookTicks(double score) {
        return LEAST_TICKS + (int) Math.round(MORE_TICKS * Math.clamp(score, 0, 1));
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/api/dinosaur/WatchRulesTest.java
package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** What draws the look of a calm animal. */
class WatchRulesTest {
    private static final double TOLERANCE = 1e-9;

    @Test
    void aWalkerDrawsMoreThanOneWhoStands() {
        double walker = WatchRules.score(8, 0.2, 0.5);
        double stander = WatchRules.score(8, 0, 0.5);
        assertEquals(4.0, walker / stander, TOLERANCE);
    }

    @Test
    void nothingOutOfRangeCounts() {
        assertEquals(0.0, WatchRules.score(16, 1, 2), TOLERANCE);
        assertEquals(1.0, WatchRules.score(0, 1, 2), TOLERANCE);
    }

    @Test
    void aChickenAcrossThePenIsNotWorthALook() {
        assertTrue(WatchRules.score(12, 0, 0.2) < WatchRules.LEAST_SCORE);
        assertTrue(WatchRules.score(12, 0.2, 0.45) > WatchRules.LEAST_SCORE, "a walking player");
    }

    @Test
    void aBetterSightHoldsTheLookLonger() {
        assertEquals(45, WatchRules.lookTicks(0));
        assertEquals(150, WatchRules.lookTicks(1));
    }
}
```

**Call place**

```text
F2.3 idle pool, act "Look at ...", at its start:
        best = the body of NEAREST_LIVING_ENTITIES with the highest
               WatchRules.score(distance, body.getKnownSpeed().horizontalDistance(),
                       body.getBbHeight() / animal.getBbHeight()), at least LEAST_SCORE,
               no spectator, and in NEAREST_VISIBLE_LIVING_ENTITIES
        set LOOK_TARGET to it for WatchRules.lookTicks(score); with no such body the act drops out
```

**Tests in the game.** A player who walks at 8 blocks from an idle Triceratops gets a look within 500 ticks. A lying, sleeping, eating or hunting animal does not look. Behind a wall there is no look.

---

## Decisions for the lead

| # | Question | Recommended |
|---|---|---|
| 1 | CO1: may an animal die from a wound that still bleeds? | Yes. A lying animal never does. One wound costs a runner 10 %, and three open wounds (the limit) cost it 30 % |
| 2 | CO1: may a hunter follow the blood of its own prey (adds to D712)? | Yes, only that hunter and only what it sees within 16 blocks |
| 3 | CO2: new strength in place of the present score (D963)? | Yes, after a playtest with the key on |
| 4 | CO3: a pause that follows the fight (never under 10 ticks), in place of 20 to 60 (D529)? | Yes, with the key off until F2.21 is built |
| 5 | CO4: may a clever animal aim at your usual side? | Yes, at most 20° and never beside one who stands still |
| 6 | CO6: may a long ram hit twice as hard as a short one? | Yes |
| 7 | CO8: may a calm animal look at a walking player from 16 blocks? | Yes |
| 8 | XB181: does a rider feel the steps of his own animal at a quarter (D489 gives him all)? | Yes, a quarter |
| 9 | XB164: does a hurt wild animal need fewer dart points (F4.5)? | Yes: at 30 % health or less, 70 % of the points |
| 10 | SM34: does a strike cost stamina (F2.7)? | Yes: 3 % for a bite, 8 % for a heavy strike |

## Changes that the plan would need (proposals only; no plan file was changed)

- F2.15 event list: add "attack snarl" at the start and "bite hit" at the hit (see fault N1 in the ledger).
- F2.16: CO1, started by the D707 wound. F2.19: CO1 step 6, CO2. F2.21: CO3, CO4, CO5, CO6. F2.3: CO8. R05: CO7 and decision 8.
