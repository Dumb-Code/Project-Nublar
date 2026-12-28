# CO: combat, wounds, hunting and riding (from Raxiores Of Raxiore and Sauramax)

Eight designs. Each number is a start value that you tune in game. "Theirs" means the value of the mod, "own" means a value that we chose.

- **Rows** XB are from `11_ror_procedures_carnivores.md`, SM from `13_sauramax.md`. The verdict of each row is in `26_ledger_combat_carnivores.md`.
- **Check of the code.** All classes were compiled and tested in a scratch copy of the mod. Nothing was run in the game.
- **Blocks marked `text` or `diff`** show a place in a present class, or in a class that a package will bring. They are not whole files, and a name that a package brings is only an example.
- **No design needs a new clip, a new library or a shader.** No design has a grab, a hold or a block, because no such clip exists.

| Title | Package | Default |
|---|---|---|
| CO1 A deep wound bleeds and leaves a trail | F2.16 | on |
| CO2 Carnivores judge a fight by who would fall first | F2.19, F2.21 | on (lead, 2026-12-28) |
| CO3 The pause between two strikes follows the fight | F2.21 | on (lead, 2026-12-28) |
| CO4 A clever hunter learns to which side you dodge | none: an idea | not built |
| CO5 It turns on the one who hurts it most | F2.21 | on |
| CO6 A longer run-up makes the ram hit harder | F2.21, R05 | on |
| CO7 A ridden dinosaur has a tap and a hold on one key | R05 | on |
| CO8 A calm animal watches what moves (part of the F2.3 look) | none: an idea | not built |

Build order: CO2 with the prey pick (F2.19); CO5 and CO6 with their F2.21 tasks; CO1 after the D707 wounds; CO3 after the circling (D529) and the marked attacks of F2.7; CO7 with R05.

---

## CO1 A deep wound bleeds and leaves a trail

**What the player sees.** A Tyrannosaurus bites a Triceratops into the same part of the body for the fourth time, and the wound opens: blood drips. If it runs, it loses more blood and leaves spots on the grass. If it can lie down in peace, the wound closes and it lives. You can follow the spots to a hurt animal that ran into the woods.

**Why it beats the plan.** The plan has wounds that slow an animal (D707) and no bleeding at all, so a hurt animal has no choice to make and you have nothing to follow. Here one state gives the choice, the trail and the reason to rest.

**Package.** F2.16 (state, drips), F2.14 (spots on the ground). The spots are for the player only: the lead ruled out a hunter that follows them (2026-12-28, scope), and the plan has no scent trails in the Beta.
**Source rows.** SM39, SM40, SM42, SM43, SM89, XB123, XB129, XB186, LC2, LC125, LA11.

**State**

| Field | Where | Saved | Synced |
|---|---|---|---|
| `units` (open wound, 0 to 1,200) | `Bleeding` | yes, key `bleed_units` | no |
| `nextPulse` (game time) | `Bleeding` | no | no |
| `BLEED_LEVEL` byte 0 to 3 | `Dinosaur` | no | yes, only when it changes |

**Steps**

1. When a D707 slot (head, leg or tail) of an adult becomes a wound, it also opens 400 units. The two are not the same: the D707 wound makes the animal slow or weak for 2,400 ticks, and the open wound bleeds and closes much sooner. A young animal gets no D707 wound, so it does not bleed. The three slots together hold at most 1,200. So bleeding has no rule of its own for a deep hit: 25 % of the full health lost on one part within 600 ticks opens it, for each size of animal.
2. Every 40 ticks one pulse runs. It takes units and health by what the animal does:

| Activity | Units per tick | Health per pulse | One wound closes in | One wound costs |
|---|---|---|---|---|
| lies | 8 | 0 | 2 pulses (80 ticks) | 0 |
| stands | 2 | 0.25 % | 5 pulses (200 ticks) | 1.25 % |
| walks | 2 | 0.5 % | 5 pulses (200 ticks) | 2.5 % |
| runs | 1 | 1 % | 10 pulses (400 ticks) | 10 % |

3. The health falls with `setHealth`. A real hit would play the flinch and would make vanilla ignore an equal bite for 10 ticks.
4. The natural heal goes on. It gives 1 health in 240 to 386 ticks (`health_regen_ticks_per_half_heart` of the six species), and an adult Triceratops that runs loses 14 in 400 ticks.
5. An animal with an open wound lies down when it has no target and nobody hit it in the last 5 seconds. It gets up when the wound has closed.
6. The time to the next pulse is not saved. After a load it starts new at 40 ticks, so a reload never takes health.

Source of the values: theirs is 600 clot units per hit at 3 per tick (200 ticks standing), blood loss 2, 3 and 4 for still, walk and run. Ours keeps the 200 ticks and makes the gap between run and stand larger, because a dinosaur here has only its health. The four times faster close at rest is theirs too (13 against 3 per tick); with pulses of 40 ticks a wound closes in 80 ticks in place of 200. The line for a wound is D707's. By vanilla's armour rule a Tyrannosaurus bite takes 8.7 % of a Triceratops and 4.9 % of a Brachiosaurus, so a line for a single hit would let only small animals bleed.

**Keys** (`SpeciesCoreConfig`, new section `wounds`): `bleeding` (true) and `bleeding_kills` (true). With `bleeding` off no wound opens and an open one closes at once. With `bleeding_kills` off a pulse leaves 1 health.

**Decided and not decided.** The lead decided that wounds bleed and can kill, that running costs the most, that lying down closes a wound, that one costs up to 10 % and three up to 30 %, and that no hunter follows the blood. The rates for standing and walking and the spots on the ground are start values of this design.

**Client.** The level picks the drip rate: a drop each 20, 10 or 5 ticks at the wound section of the animal, with the "Blood drip particle" of the Art list (row is missing now, so use the vanilla `BlockParticleOption` of redstone block as stand-in). The trail on the ground is flat marks of the F2.14 footprint system, under the same limit of 2,000 marks (D407). `WalkDrops` lays them by way and not by time, so a slow and a fast animal leave the same trail: one mark per 4, 2.5 or 1.5 blocks at level 1, 2 or 3. They are marks and not particles, because vanilla shows no new particle more than 32 blocks from the camera, and the trail matters most when the animal is out of sight. A client that does not track the animal lays no marks.

**Cost at 100 animals.** An animal with no wound costs one compare per tick. One that bleeds adds one pulse per 40 ticks. One byte is synced when the level changes.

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

    /** Where the server spares a bleeding animal, a pulse leaves this much health. */
    private static final float SPARED_HEALTH = 1;

    /** Above this many units the client draws the highest level. */
    private static final int HEAVY_UNITS = 800;

    private BleedRules() {
        throw new AssertionError();
    }

    /** What the animal does while it bleeds. */
    public enum Activity {
        /** It lies, asleep or awake. One wound closes in 80 ticks and takes no health. */
        LYING(8, 0),
        /** It stands. One wound closes in 200 ticks. */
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
     * Returns the health after a pulse.
     *
     * @param health the health before it
     * @param loss the health that the pulse takes
     * @param mayKill whether an animal may bleed to death; if not, the pulse leaves 1 health
     */
    public static float healthAfter(float health, float loss, boolean mayKill) {
        float left = health - loss;
        return mayKill ? left : Math.max(left, Math.min(health, SPARED_HEALTH));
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
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/Bleeding.java
package net.dumbcode.projectnublar.entity.dinosaur;

import com.mojang.serialization.Codec;
import java.util.function.BooleanSupplier;
import net.dumbcode.projectnublar.api.dinosaur.BleedRules;

/**
 * The open wounds of one dinosaur on the server: the units of {@link BleedRules}, which are saved.
 * An animal that does not bleed costs one compare per tick.
 */
public final class Bleeding {
    private static final String UNITS_KEY = "bleed_units";

    private final Dinosaur animal;
    private final BooleanSupplier isOn;
    private final BooleanSupplier mayKill;
    private int units;
    private long nextPulse;

    /**
     * Makes the wounds of an animal that has none.
     *
     * @param animal the animal
     * @param isOn the server's switch {@code wounds.bleeding}
     * @param mayKill the server's switch {@code wounds.bleeding_kills}
     */
    Bleeding(Dinosaur animal, BooleanSupplier isOn, BooleanSupplier mayKill) {
        this.animal = animal;
        this.isOn = isOn;
        this.mayKill = mayKill;
    }

    /** Returns whether a wound is open. */
    public boolean isOpen() {
        return this.units > 0;
    }

    /**
     * Returns whether the animal should lie down until its wound has closed: a wound is open, it
     * has no target, and nobody hit it in the last 5 seconds. Vanilla keeps the last attacker for
     * so long.
     */
    public boolean wantsRest() {
        return this.isOpen()
                && this.animal.getTarget() == null
                && this.animal.getLastHurtByMob() == null;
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
        if (!this.isOn.getAsBoolean()) {
            this.units = 0;
            return;
        }
        long now = this.animal.level().getGameTime();
        if (now < this.nextPulse) {
            return;
        }
        this.nextPulse = now + BleedRules.PULSE_TICKS;
        BleedRules.Activity activity = this.activity();
        this.units = activity.unitsAfterPulse(this.units);
        this.lose(activity.healthLoss(this.animal.getMaxHealth()));
    }

    /** Loads the units. The time to the next pulse starts new, so a reload never takes health. */
    void read(NublarSaveContainer save) {
        this.units = save.get(UNITS_KEY, Codec.INT).orElse(0);
        this.nextPulse = this.animal.level().getGameTime() + BleedRules.PULSE_TICKS;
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
        float left =
                BleedRules.healthAfter(
                        this.animal.getHealth(), health, this.mayKill.getAsBoolean());
        this.animal.setHealth(left);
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
    void aWoundClosesSoonestForAnAnimalThatLiesAndLastForARunner() {
        assertEquals(80, ticksToClose(BleedRules.Activity.LYING));
        assertEquals(200, ticksToClose(BleedRules.Activity.STANDING));
        assertEquals(200, ticksToClose(BleedRules.Activity.WALKING));
        assertEquals(400, ticksToClose(BleedRules.Activity.RUNNING));
    }

    @Test
    void whereBleedingDoesNotKillAPulseLeavesOneHealth() {
        assertEquals(-0.5F, BleedRules.healthAfter(1, 1.5F, true));
        assertEquals(1, BleedRules.healthAfter(2, 1.5F, false));
        assertEquals(8.5F, BleedRules.healthAfter(10, 1.5F, false));
        assertEquals(0.4F, BleedRules.healthAfter(0.4F, 1.5F, false), "a pulse never heals");
    }

    @Test
    void theDrawnLevelRisesWithTheUnits() {
        assertEquals(0, BleedRules.drawnLevel(0));
        assertEquals(1, BleedRules.drawnLevel(1));
        assertEquals(2, BleedRules.drawnLevel(401));
        assertEquals(3, BleedRules.drawnLevel(1_200));
    }

    private static double healthLostToOneWound(BleedRules.Activity activity) {
        int pulses = ticksToClose(activity) / BleedRules.PULSE_TICKS;
        return pulses * activity.healthLoss(MAX_HEALTH);
    }

    private static int ticksToClose(BleedRules.Activity activity) {
        int units = BleedRules.UNITS_PER_WOUND;
        int ticks = 0;
        while (units > 0) {
            units = activity.unitsAfterPulse(units);
            ticks += BleedRules.PULSE_TICKS;
            assertTrue(ticks < 40_000, "the wound never closes");
        }
        return ticks;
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
 * <p>Call {@link #advance} once per client tick, then read each drop. Call {@link #stop} in a tick
 * in which the animal leaves no drops: its wound closed, or it is in water or in the air. One
 * object per animal, with no object per drop. Client thread only.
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

    /** The part of the way to the next drop that is done, 0 to 1. */
    private double wayDone;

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
            wayDone = 0.0;
            return 0;
        }
        firstDropAt = (1.0 - wayDone) * spacing;
        double ways = wayDone + moved / spacing;
        int due = (int) ways;
        wayDone = ways - due;
        return Math.min(due, MOST_PER_TICK);
    }

    /** Ends the trail. The next one starts where the animal is then, with no drop on the way. */
    public void stop() {
        started = false;
        wayDone = 0.0;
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
        assertEquals(20, dropsOver31Blocks(0.05));
        assertEquals(20, dropsOver31Blocks(0.6));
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
    void aWoundThatGetsWorseLeavesNoDropBehindAnAnimalThatStands() {
        WalkDrops drops = new WalkDrops();
        drops.advance(0.0, 64.0, 0.0, 4.0);
        assertEquals(0, drops.advance(3.0, 64.0, 0.0, 4.0));
        assertEquals(0, drops.advance(3.0, 64.0, 0.0, 2.5));
        assertEquals(1, drops.advance(4.0, 64.0, 0.0, 2.5));
        assertEquals(3.625, drops.x(0), CLOSE, "a quarter of 2.5 blocks farther on");
    }

    @Test
    void theWayThroughWaterHasNoDrops() {
        WalkDrops drops = new WalkDrops();
        drops.advance(0.0, 64.0, 0.0, SPACING);
        drops.stop();
        assertEquals(0, drops.advance(6.0, 64.0, 0.0, SPACING));
        assertEquals(1, drops.advance(7.5, 64.0, 0.0, SPACING));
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

    private static int dropsOver31Blocks(double speed) {
        WalkDrops drops = new WalkDrops();
        int count = 0;
        int ticks = (int) Math.round(31.0 / speed);
        for (int tick = 0; tick <= ticks; tick++) {
            count += drops.advance(0.0, 64.0, tick * speed, SPACING);
        }
        return count;
    }
}
```

**Call places in `Dinosaur.java`**

```text
client tick:      if BLEED_LEVEL is above 0 and the animal stands on the ground and not in water:
                      int marks = drops.advance(getX(), getY(), getZ(), spacing of the level);
                      one flat F2.14 mark at drops.x(i), drops.y(i), drops.z(i) for each
                  else drops.stop();

field:            private final Bleeding bleeding = new Bleeding(this,
                          () -> NublarConfig.species().bleeding(),
                          () -> NublarConfig.species().bleedingKills());
                  public Bleeding bleeding() { return this.bleeding; }

F2.16, where a D707 slot becomes a wound:
                  this.bleeding.onWound();

tick, in the last server block (not dead):
                  this.bleeding.tick();
                  this.entityData.set(BLEED_LEVEL, this.bleeding.drawnLevel());

save and load:    this.bleeding.write(this.saveContainer);  this.bleeding.read(this.saveContainer);
```

A rest starts and ends in three places, and all three ask `Bleeding.wantsRest()`. With only the first one, an animal with full stamina would never lie down, or would get up at once.

```diff
 HerdNeeds.needsAllowRest (the gate of the journey):
-        if (dinosaur.isWaterTired()) {
+        if (dinosaur.isWaterTired() || dinosaur.bleeding().wantsRest()) {

 Rest.checkExtraStartConditions (the start; a starving animal keeps its own line above it):
-        return (tired || sleeps) && ...
+        return (tired || sleeps || dinosaur.bleeding().wantsRest()) && ...

 Rest.tick (the end at full stamina):
-        if (!dinosaur.getSpeciesData().inSleepWindow(...) && ...
+        if (!dinosaur.bleeding().wantsRest() && !dinosaur.getSpeciesData().inSleepWindow(...) && ...
```

`SynchedEntityData.set` sends nothing when the value is the same.

**Tests in the game.** (1) A Triceratops with full stamina and one new leg wound lies down when nobody hit it for 5 seconds, loses no more health and gets up after the wound closed. (2) The same animal on a run of 400 ticks loses 10 %. (3) A load 1 tick after a pulse keeps the units. The next pulse comes 40 ticks after the load and not at once. (4) A pulse plays no flinch, and a bite in the same tick still hurts. (5) With `bleeding_kills` off a runner with 2 health ends at 1. With `bleeding` off a new wound costs nothing.

---

## CO2 Carnivores judge a fight by who would fall first

**What the player sees.** A raptor attacks you when you hold nothing, and it leaves you alone when you draw an iron sword. Two raptors come anyway. Three raptors leave a T. rex alone, and four may try. A T. rex is not afraid of a fat, harmless animal. A dull animal is at times wrong: it starts a fight that it loses, or it lets a prey go that it could have had.

**Why it beats the plan.** The present score adds health, armour, damage and speed with fixed weights (`DinoNeedsUtils.getThreatScore`). It counts armour, but as points in a sum: a player in full diamond has 76 and a raptor 72, so they are nearly equal. And 100 health with no weapon counts like a great fighter. The new score has a meaning: of two fighters, the stronger one is still alive at the end.

**Package.** F2.19 (prey pick, pack threat) and F2.21 (stand or run).
**Source rows.** XB144, XB158, XB159, XB165.

**Formula.** strength against a foe = √(health ÷ share of the foe's blow that the armour lets through × damage per second). Vanilla's armour stops less of a heavy blow, so the blow of the real foe counts and not a usual one.

| A lone raptor against | Own strength | Foe | Danger (foe ÷ own) |
|---|---|---|---|
| Player, bare hands | 12.8 | 6.3 | 0.50 |
| Player, iron sword | 12.1 | 13.9 | 1.15 |
| Player, full iron and iron sword | 12.1 | 18.5 | 1.53 |
| Player, full diamond with sword | 12.0 | 28.3 | 2.35 |
| Cow | 12.9 | 2.2 | 0.17 |
| Polar bear | 12.1 | 13.4 | 1.11 |
| Triceratops | 12.0 | 38.9 | 3.24 |
| T. rex | 12.0 | 42.7 | 3.55 |

Against a T. rex three raptors together have 36 and four have 48. A T. rex has 39.9 against the 34.6 of a Triceratops, and 40.4 against the 44.2 of a Brachiosaurus. The values are calculated for healthy adults with the stats of now, where each dinosaur strikes once in 40 ticks.

Source: theirs compares hits to kill (own health ÷ their attack − their health ÷ own attack) and has no armour and no strike rate. Ours adds both with vanilla's own armour rule.

**It can be wrong.** A judgement of 1 is always right, and one of 0 takes a foe for up to 40 % stronger or weaker (start value). The judgement is the middle of the intelligence rating ÷ 10: Velociraptor 0.7, so up to 12 % off; T. rex 0.35, up to 26 %; Triceratops 0.15, up to 34 %. The error comes from the two UUIDs. So one animal always makes the same mistake about the same foe, nothing is saved, and a hunt does not end in the tick after it started. When F2.3 has the one rating reader (D726), `Fighters` reads the judgement there.

**One calculation for all.** The pick of a prey, the test in each tick of a running hunt (D1086: "by the same comparison as at the start of the hunt") and the stand-or-run test of H2 (`38_designs_herbivores.md`) all call `Fighters`. So a hunter that picks a prey does not drop it at once. When you draw a sword that makes you the stronger one, a lone raptor that hunts you breaks off, as D1086 has it for a wound.

**Groups.** Both rules are the plan's. A hunting pack counts the grown members inside the leader's follow range, at most 4 times the leader (`FightStrength.ofPack`). A prey of a species that stands counts its own strength and that of each grown mate within 8 blocks (audit 592).

**State.** None. **Key.** None: the lead decided it, and with two scores the hunt and the fight could disagree again.

**What moves with it.** The factor 10 for a starving hunter (`STARVING_RISK`) goes with audit 233: a starving one hunts up to the ratio of D722. A lone raptor usually no longer hunts a polar bear or a tame wolf (health 40, damage 4: strength 12.6). The GameTests that hold present scores need new values and fixed UUIDs: `TargetGameTests` (the threats of 76, 64, 54 and 170) and `PreyGameTests`. When CO3 is built, `DINOSAUR_STRIKES` becomes 20 ÷ (20 ticks of the strike + the pause of the species).
**Cost at 100 animals.** Two times five attribute reads and two square roots per scored target, at the same places as now.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/api/dinosaur/FightStrength.java
package net.dumbcode.projectnublar.api.dinosaur;

/**
 * How strong a fighter is against one foe, from the time that the fight takes. Of two fighters, the
 * one with the larger strength is the one that is still alive at the end: the ratio of the squares
 * of the two strengths is the ratio of the times in which each kills the other. The hunt and the
 * fight both ask this one calculation.
 *
 * <p>An animal with much health and no weapon is weak here, and an armed player is strong.
 */
public final class FightStrength {
    /** Vanilla lets an equal blow hurt only every 10 ticks. */
    static final double MOST_STRIKES_PER_SECOND = 2;

    /** An animal that cannot attack still kicks a little, so nothing has a strength of 0. */
    static final double LEAST_DAMAGE_PER_SECOND = 0.5;

    /** A hunting pack counts at most as so many times its leader (F2.19, pack threat). */
    static final double MOST_LEADERS = 4;

    /** An animal with no judgement at all takes a foe for up to so much stronger or weaker. */
    static final double MOST_ERROR = 0.4;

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

    /**
     * Returns the strength of a fighter against a foe: the root of its health behind its armour
     * times its damage. Armour stops less of a heavy blow, so the blow of the foe counts.
     */
    public static double of(Fighter fighter, Fighter foe) {
        double strikes = Math.min(MOST_STRIKES_PER_SECOND, fighter.strikesPerSecond());
        double perSecond = Math.max(LEAST_DAMAGE_PER_SECOND, fighter.damage() * strikes);
        double taken = 1 - armourShare(fighter.armour(), fighter.toughness(), foe.damage());
        return Math.sqrt(Math.max(0, fighter.health()) / taken * perSecond);
    }

    /**
     * Returns the strength of a hunting pack.
     *
     * @param sum the strengths of its grown members inside the leader's follow range, added up
     * @param leader the strength of the leader alone
     */
    public static double ofPack(double sum, double leader) {
        return Math.min(sum, leader * MOST_LEADERS);
    }

    /**
     * Returns the strength that an animal takes a foe to have. A clever one is nearly right. A dull
     * one is at times far off, to either side.
     *
     * @param strength the true strength of the foe
     * @param judgement how well the animal judges, 0 to 1
     * @param roll the error of this animal about this foe, 0 to 1; the same one through a whole
     *     hunt or fight, or the animal changes its mind for no reason
     */
    public static double believed(double strength, double judgement, double roll) {
        double most = MOST_ERROR * (1 - Math.clamp(judgement, 0.0, 1.0));
        return strength * (1 + most * (2 * roll - 1));
    }

    /** The share of a blow that the armour takes away, 0 to 0.8. */
    static double armourShare(double armour, double toughness, double blow) {
        double worn = armour - blow / (BASE_TOUGHNESS + toughness / TOUGHNESS_DIVIDER);
        double held = Math.min(MOST_ARMOUR, Math.max(worn, armour * LEAST_ARMOUR_SHARE));
        return held / ARMOUR_DIVIDER;
    }
}
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/util/Fighters.java
package net.dumbcode.projectnublar.util;

import net.dumbcode.projectnublar.api.dinosaur.FightStrength;
import net.dumbcode.projectnublar.api.dinosaur.FightStrength.Fighter;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

/**
 * Reads the {@link FightStrength} of living entities from their attributes. It takes a few
 * attribute reads and no search, so tick code may call it.
 */
public final class Fighters {
    /** A dinosaur strikes once in 40 ticks: 20 to the damage and 20 to the next start. */
    private static final double DINOSAUR_STRIKES = 0.5;

    /** A vanilla mob strikes once in 20 ticks. */
    private static final double MOB_STRIKES = 1;

    private static final double HIGHEST_INTELLIGENCE = 10;

    /** The bits of a hash that make the roll of a misjudgement. */
    private static final int ROLL_BITS = 24;

    private Fighters() {
        throw new AssertionError();
    }

    /**
     * Returns the strength of an entity against a foe, at the health of now. The weapon in the hand
     * of a player counts, because the hunter sees it.
     */
    public static double strengthOf(LivingEntity entity, LivingEntity foe) {
        return FightStrength.of(fighter(entity), fighter(foe));
    }

    /**
     * Returns the strength that a dinosaur takes a foe to have. It makes the same mistake about the
     * same foe each time, so a hunt does not end in the tick after it started.
     */
    public static double believedStrength(LivingEntity foe, Dinosaur judge) {
        SpeciesData.Behaviour behaviour = judge.getSpeciesData().behaviour();
        double rating = (behaviour.intelligenceRatingMin() + behaviour.intelligenceRatingMax()) / 2;
        int hash = judge.getUUID().hashCode() ^ foe.getUUID().hashCode();
        double roll = (hash >>> (Integer.SIZE - ROLL_BITS)) / (double) (1 << ROLL_BITS);
        return FightStrength.believed(
                strengthOf(foe, judge), rating / HIGHEST_INTELLIGENCE, roll);
    }

    private static Fighter fighter(LivingEntity entity) {
        boolean canStrike = entity.getAttribute(Attributes.ATTACK_DAMAGE) != null;
        return new Fighter(
                entity.getHealth(),
                entity.getArmorValue(),
                entity.getAttributeValue(Attributes.ARMOR_TOUGHNESS),
                canStrike ? entity.getAttributeValue(Attributes.ATTACK_DAMAGE) : 0,
                strikesPerSecond(entity));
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

import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.FightStrength.Fighter;
import net.minecraft.core.Holder;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Who is stronger, held against fights that are played blow by blow with vanilla's armour rule. */
class FightStrengthTest {
    private static final double TOLERANCE = 0.05;
    private static final double TICKS_PER_SECOND = 20;

    /** Today each dinosaur strikes once in 40 ticks. */
    private static final double TODAY = 0.5;

    private static final double RAPTOR_JUDGEMENT = 0.7;

    private static final Fighter RAPTOR = new Fighter(35, 4, 0, 8, TODAY);
    private static final Fighter TYRANNOSAURUS = new Fighter(155, 12, 0, 16, TODAY);
    private static final Fighter TRICERATOPS = new Fighter(140, 14, 0, 13, TODAY);
    private static final Fighter FIST = new Fighter(20, 0, 0, 1, 4);
    private static final Fighter IRON_SWORD = new Fighter(20, 0, 0, 6, 1.6);
    private static final Fighter FULL_IRON = new Fighter(20, 15, 0, 6, 1.6);
    private static final Fighter FULL_DIAMOND = new Fighter(20, 20, 8, 7, 1.6);

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void theStrongerOneIsAliveAtTheEndOfAPlayedFight() {
        Fighter[][] fights = {
            {TYRANNOSAURUS, RAPTOR},
            {TYRANNOSAURUS, TRICERATOPS},
            {TYRANNOSAURUS, FULL_DIAMOND},
            {RAPTOR, FIST},
            {IRON_SWORD, RAPTOR},
            {FULL_IRON, RAPTOR},
            {FULL_DIAMOND, RAPTOR}
        };
        for (Fighter[] fight : fights) {
            Fighter winner = fight[0];
            Fighter loser = fight[1];
            assertTrue(danger(winner, loser) < 1, winner + " against " + loser);
            assertTrue(ticksToKill(winner, loser) < ticksToKill(loser, winner),
                    winner + " does not win against " + loser);
        }
    }

    @Test
    void theStrengthsOfTheTable() {
        assertEquals(12.0, FightStrength.of(RAPTOR, TYRANNOSAURUS), TOLERANCE);
        assertEquals(42.7, FightStrength.of(TYRANNOSAURUS, RAPTOR), TOLERANCE);
        assertEquals(0.50, danger(RAPTOR, FIST), 0.01);
        assertEquals(1.15, danger(RAPTOR, IRON_SWORD), 0.01);
        assertEquals(2.35, danger(RAPTOR, FULL_DIAMOND), 0.01);
    }

    @Test
    void threeRaptorsLeaveATyrannosaurusAloneAndFourMayTry() {
        double one = FightStrength.of(RAPTOR, TYRANNOSAURUS);
        double foe = FightStrength.of(TYRANNOSAURUS, RAPTOR);
        // Also a raptor that misjudges as far as a raptor can.
        double weakest = FightStrength.believed(foe, RAPTOR_JUDGEMENT, 0);
        double strongest = FightStrength.believed(foe, RAPTOR_JUDGEMENT, 1);
        assertTrue(FightStrength.ofPack(3 * one, one) < weakest);
        assertTrue(FightStrength.ofPack(4 * one, one) > strongest);
    }

    @Test
    void aPackCountsAtMostAsFourLeaders() {
        assertEquals(36, FightStrength.ofPack(36, 12));
        assertEquals(48, FightStrength.ofPack(72, 12));
    }

    @Test
    void healthWithNoWeaponIsNoStrength() {
        Fighter toughPig = new Fighter(200, 0, 0, 0, 1);
        assertTrue(danger(RAPTOR, toughPig) < 1);
    }

    @Test
    void aDullAnimalMisjudgesAndACleverOneDoesNot() {
        assertEquals(10, FightStrength.believed(10, 1, 0));
        assertEquals(6, FightStrength.believed(10, 0, 0), 1e-9);
        assertEquals(14, FightStrength.believed(10, 0, 1), 1e-9);
        assertEquals(10, FightStrength.believed(10, 0, 0.5), 1e-9);
    }

    @Test
    void theArmourShareIsThatOfVanilla() {
        for (Fighter worn : new Fighter[] {RAPTOR, TYRANNOSAURUS, FULL_IRON, FULL_DIAMOND}) {
            for (int blow = 1; blow <= 30; blow++) {
                double ours =
                        1 - FightStrength.armourShare(worn.armour(), worn.toughness(), blow);
                assertEquals(damageTaken(worn, blow) / blow, ours, 1e-5);
            }
        }
    }

    /** How dangerous the foe is: above 1 it wins. */
    private static double danger(Fighter own, Fighter foe) {
        return FightStrength.of(foe, own) / FightStrength.of(own, foe);
    }

    /** The ticks from the first blow to the death of the victim, blow by blow. */
    private static double ticksToKill(Fighter attacker, Fighter victim) {
        double health = victim.health();
        double ticks = 0;
        for (int blow = 0; blow < 10_000; blow++) {
            health -= damageTaken(victim, (float) attacker.damage());
            if (health <= 0) {
                return ticks;
            }
            ticks += Math.max(10, TICKS_PER_SECOND / attacker.strikesPerSecond());
        }
        throw new AssertionError("nobody falls");
    }

    private static float damageTaken(Fighter victim, float blow) {
        DamageSource source = new DamageSource(Holder.direct(new DamageType("test", 0)));
        // Vanilla reads the victim only for a blow with a weapon item.
        return CombatRules.getDamageAfterAbsorb(
                null, blow, source, (float) victim.armour(), (float) victim.toughness());
    }
}
```

**Call place**

```diff
 CarnivoreDinosaur.isStrongEnoughFor (83). canTarget asks it at the pick, mayHuntOn in each tick:
-        return DinoNeedsUtils.getThreatScore(this) * risk >= DinoNeedsUtils.getThreatScore(target);
+        return Fighters.strengthOf(this, target) * risk >= Fighters.believedStrength(target, this);

 DinoNeedsUtils.getHuntTargetValue(huntTarget) gets the hunter as its second argument:
-        double multiplyerFromRisk = 100.0D / (double) DinoNeedsUtils.getThreatScore(huntTarget);
+        double multiplyerFromRisk = 100.0D / Fighters.believedStrength(huntTarget, hunter);

 DinoNeedsUtils.getThreatScore goes, with its open note on the group size.
```

**Tests in the game.** The hunters have a hunger of 50 %, so they want to hunt and do not starve. (1) A lone raptor sees only a player in full iron with an iron sword. Today it hunts him (his score is 65.5 and its own 71.8). Now it does not. (2) A lone raptor hunts a player with bare hands. He draws a diamond sword and wears full iron: the hunt ends. (3) Four raptors may hunt a T. rex, three may not.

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
| it hits, or it is hit with no stop | impatience gone, caution −25 ticks | back to 40 step by step |

No pause is shorter than 10 ticks or longer than 140 (0.5 to 7 seconds), for each species and mood. So a pause always ends before a fight with no hit does (200 ticks, D769).

Source: ±30 % and +50 to +120 are theirs. The step of 40 ticks is own (theirs: 80): a fight with no hit ends after 200 ticks (D769), and all four steps must fit into it. The most caution (100 ticks) is own.

**Where the pause begins.** At the recover tick of the attack (audit 360: 6 ticks after the hit of a bite, 16 after a tail whip or a stomp). F2.5 and F2.7 own the hit tick and the recover tick, and this design moves neither. The pause is also the length of the circling arc (D529), in place of 20 to 60 ticks.

**In a pack** the bites on one target stay 20 ticks apart (audit 870). A member whose pause is over waits for the next free place in that row.

**Keys.** Species data `behaviour.strike_pause_ticks`: 40, and 80 for the Brachiosaurus (start values). No switch: the lead decided that the pause follows the fight.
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

    /** The shortest pause, whatever the mood: half a second. */
    public static final int LEAST_PAUSE_TICKS = 10;

    /** The longest pause, whatever the mood: 7 seconds. */
    public static final int MOST_PAUSE_TICKS = 140;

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
     * before: 10, 30 and 60 % of the pause, down to a quarter of it. The answer is never below
     * {@link #LEAST_PAUSE_TICKS} and never above {@link #MOST_PAUSE_TICKS}.
     *
     * @param speciesPauseTicks the usual pause of the species
     * @param roll a random number, 0 to 1
     */
    public int pauseTicks(int speciesPauseTicks, double roll) {
        double usual = speciesPauseTicks * (1 - SPREAD + 2 * SPREAD * roll);
        int growing = this.quietSteps * (this.quietSteps + 1) / 2;
        double share = Math.max(LEAST_PAUSE_SHARE, 1 - EAGER_PER_STEP * growing);
        int pause = (int) Math.round((usual + this.cautionTicks) * share);
        return Math.clamp(pause, LEAST_PAUSE_TICKS, MOST_PAUSE_TICKS);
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
    private static final int BRACHIOSAURUS_PAUSE = 80;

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

    @Test
    void noPauseIsLongerThanSevenSeconds() {
        FightTempo careful = FightTempo.START.afterStopped(1);
        assertEquals(100, careful.cautionTicks());
        assertEquals(140, careful.pauseTicks(BRACHIOSAURUS_PAUSE, 1));
    }
}
```

**Call place**

```text
the attack behaviour of F2.7, at the recover tick; until then BiteAttack in
Dinosaur.getFightingBehaviours (3065), which strikes a fixed 20 ticks after its start:
        .attackInterval((animal, target) -> animal.tempo().pauseTicks(
                animal.strikePauseTicks(), animal.getRandom().nextDouble()))

its own hit that took health:                              tempo = tempo.afterHit()
Dinosaur.actuallyHurt, after super, when health was lost:
        the blow stopped its strike (audit 100):           tempo = tempo.afterStopped(roll)
        else:                                              tempo = tempo.afterHit()
F2.21 fight behaviour, every 40 ticks since the last hit:  tempo = tempo.afterQuietStep()
```

`attackInterval(ToIntBiFunction)` is SmartBrainLib's own hook; it is asked once when the strike ends.

**Tests in the game.** With a target in reach that is never hit (a player in a boat behind a fence), every gap is 10 to 52 ticks, and the fight ends 200 ticks after its start (D769). The gaps have a random part, so this test does not ask that each one is shorter than the one before; the unit test holds each step with a fixed roll. After a stopped strike the next one comes 78 to 140 ticks later. An arrow that takes health and stops nothing ends the impatience: after 160 quiet ticks and one arrow the next gap is 28 ticks or more.

---

## CO4 A clever hunter learns to which side you dodge

**An idea: in no package.**

**Open faults (Codex, confirmed):**

- The aim is set in one tick at the turn lock, up to 20° to the side. F2.7 lets head and body turn only at the animal's own turn rate until the lock (audit 199), so the aim must be reached before it.
- The lean uses the half-width of the strike as one number. F2.7 gives each attack its own area from the bake (D991), so the aim must be tested against that area.
- The unit test shows the limit of the angle only. It has no strike that hits or misses a player who moves, and `dodgesToLearn` has no limit on its loop.

**What the player sees.** A raptor swings its claws. You step to the left and it misses. You do it again and the claws land where you step. Now you must change sides or step back. A Triceratops needs six dodges to learn the same, so the old trick works on it for a long time.

**Why it beats the plan.** F2.7 makes a strike fair: the turn locks before the hit, so you can step aside (audit 199). It also makes it a trick that works for ever, against each species. The intelligence rating is already in the species data and gets a visible use here. The mod does this with a counter move, for which we have no clip; the side of the dodge needs none.

**It would need** the turn lock of F2.7 and the fight of F2.21.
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

**What the player sees.** A T. rex fights your Triceratops. You shoot it in the back: one arrow does nothing, but at the third quick one it leaves the Triceratops and comes for you, if the horns did not hurt it more. Slow shots never do it. When you stop, it goes back to the horns that hurt more. You can pull a hunter off an animal that you want to save, and it costs you something.

**Why it beats the plan.** F2.21 says when an animal fights and when it runs, but not which of several attackers it takes. With no rule the first one keeps its attention for ever, and a player can shoot it in peace.

**Package.** F2.21.
**Source rows.** XB130, XB157, XB166.

**State.** `AttackerLedger`: four attackers, their harm and the time of it. Server only, not saved. Made at the first hit of a fight, dropped with the fight.

**Steps.** Each accepted hit adds its damage. Harm halves every 100 ticks. Another attacker takes over when its harm is more than 1.5 times that of the opponent of now, and at most every 40 ticks. An opponent that did little counts as 5 % of the animal's full health. So a scratch never turns it: a Tyrannosaurus (155 health) needs more than 11.6. A full arrow does 6 to 10 damage and takes 3.8 to 7.2 after its armour, 5.4 on average. Three of them, one per second, count for 14.2 with the fading. This is for fights. A running hunt keeps its prey by the rule of BD-3.

Source: theirs is a chance of damage × factor per hit, at most once in 15 to 30 ticks. Ours has no roll, so the same fight gives the same answer and an arrow does not turn a giant by luck.

**The lead has not decided this rule.** It fills a gap of F2.21.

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
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;

/** When an animal in a fight turns to another attacker. */
class AttackerLedgerTest {
    private static final UUID RAPTOR = new UUID(0, 1);
    private static final UUID PLAYER = new UUID(0, 2);
    /** An adult Tyrannosaurus. */
    private static final double FULL_HEALTH = 155;
    /** What a full arrow takes from it on average, after its armour. */
    private static final double ARROW = 5.4;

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
    void theThirdQuickArrowTurnsAGiantAndSlowArrowsNeverDo() {
        AttackerLedger quick = new AttackerLedger();
        quick.hurtBy(PLAYER, ARROW, 0);
        quick.hurtBy(PLAYER, ARROW, 20);
        assertNull(quick.betterOpponent(RAPTOR, FULL_HEALTH, 20));
        quick.hurtBy(PLAYER, ARROW, 40);
        assertEquals(PLAYER, quick.betterOpponent(RAPTOR, FULL_HEALTH, 40));

        AttackerLedger slow = new AttackerLedger();
        for (int now = 0; now <= 1_000; now += 100) {
            slow.hurtBy(PLAYER, ARROW, now);
            assertNull(slow.betterOpponent(RAPTOR, FULL_HEALTH, now), "at " + now);
        }
    }

    @Test
    void aSecondBlowCountsForMoreWhenItComesSoon() {
        // 6.4 again after 20 ticks makes 12.0, after 39 ticks 11.3. The line is 11.6.
        assertEquals(PLAYER, answerToTwoBlows(6.4, 20));
        assertNull(answerToTwoBlows(6.4, 39));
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

    private static @Nullable UUID answerToTwoBlows(double damage, int ticksBetween) {
        AttackerLedger ledger = new AttackerLedger();
        ledger.hurtBy(PLAYER, damage, 0);
        ledger.hurtBy(PLAYER, damage, ticksBetween);
        return ledger.betterOpponent(RAPTOR, FULL_HEALTH, ticksBetween);
    }
}
```

**Call place**

```text
Dinosaur.actuallyHurt, after super (health lost > 0, attacker is a LivingEntity):
        this.attackers().hurtBy(attacker.getUUID(), healthLost, now);
F2.21 fight decision, every 20 ticks (D523) and after a hit:
        UUID next = this.attackers().betterOpponent(targetId, this.getMaxHealth(), now);
        // level.getEntity(next); may this animal fight it -> set ATTACK_TARGET and switched(now);
        // else forget(next)
```

"May this animal fight it" is the whole target test of an F2.21 fight and not `isValidTarget` alone, which knows only the range, the world and the game mode. The fight test also asks for the switch `targeting.wild_target_players` (D488), for a player who is really on the server (audit 574), and for no member of its own group or family.

**Tests in the game.** A T. rex with a Triceratops as target takes blows of 5.4 from a player at ticks 0, 20 and 40 while the Triceratops does nothing: it stays after the second one and turns to him after the third. With 100 ticks between the blows it never turns. With `targeting.wild_target_players` off it never turns.

---

## CO6 A longer run-up makes the ram hit harder

**What the player sees.** A Triceratops that starts 6 blocks away pushes you over. One that comes from 16 blocks away throws you across the pen. So you do not run away in a line: you stay near it, behind a rock, or make it brake. As a rider you look for a long way before you strike.

**Why it beats the plan.** D992 has a least way of 6 blocks, a lane and a stun at a wall. Each ram hits the same. With the factor, distance is a choice for you, for the animal and for the rider.

**Package.** F2.21 (ram), R05 (ridden ram).
**Source rows.** XB137, XB138, XB140, XB142, XB215 (their fault: the charge is lost after the first of several hits; ours is read once per ram).

**State.** None of its own. `ChargeMove` of G1 (`37_designs_creatures.md`) keeps and saves the place where the run began.

**Formula.** factor = 0.75 + 0.75 × clamp((way − 6) ÷ 10, 0, 1)

The way goes from the place where the run began to the body that the horns touch. For a target that stands still this is its distance at the start, so what you see is what you get. The blocks that the body moved would be too few: the horns of an adult reach 3.85 blocks ahead, and a target 6 blocks away is touched after about 2 blocks of run.

| Way | Factor | Damage of an adult Triceratops (13) | Knockback at 1.5 base |
|---|---|---|---|
| 6 blocks and less | 0.75 | 9.8 | 1.1 |
| 11 blocks | 1.125 | 14.6 | 1.7 |
| 16 blocks and more | 1.5 | 19.5 | 2.25 |

The lead decided the two ends (2026-12-28). Theirs is up to 5 times the damage after 10 seconds of running, which kills a player in one hit. The speed at the touch does not count, because the way already says it. A charge that brakes hits nobody: in G1 only the RUN phase strikes.

**Keys.** None; constants. **Cost.** One formula per ram.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/api/dinosaur/RunUpRules.java
package net.dumbcode.projectnublar.api.dinosaur;

/**
 * How hard a ram hits after its run-up: one from far away hits twice as hard as one from near. The
 * same factor works on the damage and on the push.
 */
public final class RunUpRules {
    /** A ram from this near or nearer has the least force. */
    public static final double LEAST_WAY_BLOCKS = 6;

    /** From this far on a ram does not get harder. */
    public static final double FULL_WAY_BLOCKS = 16;

    private static final double LEAST_FACTOR = 0.75;
    private static final double MOST_FACTOR = 1.5;

    private RunUpRules() {
        throw new AssertionError();
    }

    /**
     * Returns the factor on the damage and the push of a ram, 0.75 to 1.5.
     *
     * @param wayBlocks the way from where the run began to the body that the horns touch, in blocks
     */
    public static double factor(double wayBlocks) {
        double share =
                Math.clamp(
                        (wayBlocks - LEAST_WAY_BLOCKS) / (FULL_WAY_BLOCKS - LEAST_WAY_BLOCKS),
                        0.0,
                        1.0);
        return LEAST_FACTOR + (MOST_FACTOR - LEAST_FACTOR) * share;
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/api/dinosaur/RunUpRulesTest.java
package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The ram of an adult Triceratops at a target that is so many blocks away at the start. */
class RunUpRulesTest {
    private static final double DAMAGE = 13;
    private static final double TOLERANCE = 1e-9;

    @Test
    void aRamFromSixteenBlocksHitsTwiceAsHardAsOneFromSix() {
        assertEquals(9.75, DAMAGE * RunUpRules.factor(6), TOLERANCE);
        assertEquals(14.625, DAMAGE * RunUpRules.factor(11), TOLERANCE);
        assertEquals(19.5, DAMAGE * RunUpRules.factor(16), TOLERANCE);
    }

    @Test
    void nearerIsNotWeakerAndFartherIsNotHarder() {
        assertEquals(0.75, RunUpRules.factor(2), TOLERANCE);
        assertEquals(1.5, RunUpRules.factor(40), TOLERANCE);
    }
}
```

**Call place**

```text
the ChargeMove.Strike of the ram (F2.21), hit(animal, victim, charge):
        double way = victim.position().subtract(charge.runStart()).horizontalDistance();
        double factor = RunUpRules.factor(way);
        // damage x factor, then knockback x factor
```

**Tests in the game.** Two targets with no armour stand 6 and 16 blocks away, from middle to middle, when the charge starts. The first loses 9.75 health and the second 19.5.

---

## CO7 A ridden dinosaur has a tap and a hold on one key

**What the player sees.** You ride a Triceratops. A click makes a quick blow with the horns. Hold the button: it lowers its head, and after 2 seconds it charges. Click again and it stops. A line on the screen shows "Ram [hold Attack]" only when a ram is possible, with the key that you set. By the pond the use key says "Drink", by a fern it says "Eat". A click that comes a moment too early still counts.

**Why it beats the plan.** R05 has rules for speed, seat and trust and says that it has no full design yet. This gives the controls, all with clips that exist and with two keys that each player knows. It is a proposal: the lead has not decided the attacks from the saddle or the use key at the mouth.

**Package.** R05 (Release 1).
**Source rows.** XB8, XB9, XB11, XB12, XB39, XB107, XB135, XB136, XB154, SM59.

| Species | Attack, tap | Attack, hold | Use key at the mouth |
|---|---|---|---|
| Triceratops | `attack1` or `attack2` | `ramwindup`, then `ram` (CO6 gives the force) | `eat1`, `drink` |
| Brachiosaurus | `tailwhip` | `Stomp` | `eatingtall2` or `eat1`, `drink` |
| Gallimimus | `attack1` | none | `drink` |

**State.** One `MountKey` per ridden animal on the server, not saved, cleared when the rider changes. The client sends the key only when it goes up or down (two small packets per press), and only while it rides. It counts presses as `VehicleKeys.ActionKey` does, so a click between two ticks is not lost. The server takes a packet only from the controlling passenger of the animal that he sits on, and hands it to the key at once and not once per tick.

**Values.** Tap up to 5 ticks, early press kept for 10 ticks (both theirs). A hold is over when the wind-up clip is: `ramwindup` has 40 ticks. Letting go before that changes nothing. So the clip and the key cannot disagree.

**Rules.** The two keys work the animal only while the main hand is empty. With a weapon or a bow in it a click hits or shoots from the saddle, as the plan has it (audits 329 and 390). One press gives one move (theirs sets the counter to zero, and so does ours). A press while the wind-up or the ram runs calls it off (`ChargeMove.cancel()`, G1), and makes no other move. An animal that bolts (D-rules of R05) clears the key. `MouthUse` offers only what the animal wants: food or water below 90 % of its bar, the lower one first.

**Hint line.** It reads like the lines of the vehicles. `KeyList` is private to `client/vehicle`: its method `line(String, KeyMapping)`, which writes the live key name, moves to a small public class that both use.

**The game's own click.** `Minecraft.handleKeybinds` also uses these two keys, to hit and to use what is under the crosshair. While a rider with an empty main hand steers, Nublar must take both clicks before the game does. Test it on both loaders: one click on a block beside the mount makes one move, breaks nothing and opens nothing.

**Cost.** One rider per animal, a few compares per tick. The mouth test runs every 5 ticks for the ridden animal only.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/api/dinosaur/MountKey.java
package net.dumbcode.projectnublar.api.dinosaur;

/**
 * One key of a rider that gives two moves: a tap and a hold. A tap that comes while the animal is
 * busy is kept for a moment and made as soon as it is free, so no press is lost. Each press gives
 * one move at most. A press while a strong move winds up or runs calls that move off.
 *
 * <p>The server owns it. The packets of the client call {@link #press} and {@link #release} in the
 * order in which they come, so a press that goes down and up between two ticks still counts. The
 * tick of the ridden animal calls {@link #tick}. Not thread-safe.
 */
public final class MountKey {
    /** A press of up to this many ticks is a tap. */
    static final int TAP_TICKS = 5;

    /** So long a tap waits for a busy animal. */
    static final int KEPT_TICKS = 10;

    /** Whether the last press has not made a move yet. */
    private boolean isPending;

    private boolean isDown;
    private int heldTicks;
    private int keptTicks;

    /** Makes a key that is up. */
    public MountKey() {}

    /** What the key asks for in one tick. */
    public enum Move {
        /** Nothing. */
        NONE,
        /** The quick move. */
        TAP,
        /** The strong move winds up, and goes off at the end of its wind-up clip. */
        HOLD,
        /** The strong move that winds up or runs ends now. */
        CALL_OFF
    }

    /** The key went down. */
    public void press() {
        this.isPending = true;
        this.isDown = true;
        this.heldTicks = 0;
    }

    /** The key went up. */
    public void release() {
        this.isDown = false;
    }

    /**
     * Takes one tick.
     *
     * @param isFree whether the animal can start a move now
     * @param mayCallOff whether a strong move winds up or runs that can still be called off
     * @return the move to make now
     */
    public Move tick(boolean isFree, boolean mayCallOff) {
        if (this.isPending) {
            if (mayCallOff) {
                this.clear();
                return Move.CALL_OFF;
            }
            if (!this.isDown) {
                this.isPending = false;
                this.keptTicks = this.heldTicks <= TAP_TICKS ? KEPT_TICKS : 0;
            } else {
                this.heldTicks++;
                if (this.heldTicks > TAP_TICKS && isFree) {
                    this.clear();
                    return Move.HOLD;
                }
            }
        }
        return this.keptTap(isFree);
    }

    /** Forgets all presses: the rider got off or changed, or the animal bolts. */
    public void clear() {
        this.isPending = false;
        this.heldTicks = 0;
        this.keptTicks = 0;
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

/** The tap, the hold, the kept tap and the call-off of a rider's key. */
class MountKeyTest {
    private final MountKey key = new MountKey();

    @Test
    void aShortPressIsOneTap() {
        key.press();
        expectWhileFree(5, Move.NONE);
        key.release();
        expectWhileFree(1, Move.TAP);
        expectWhileFree(20, Move.NONE);
    }

    @Test
    void aClickBetweenTwoTicksIsATapToo() {
        key.press();
        key.release();
        expectWhileFree(1, Move.TAP);
        expectWhileFree(1, Move.NONE);
    }

    @Test
    void aLongPressIsOneHoldAndNoTap() {
        key.press();
        expectWhileFree(5, Move.NONE);
        expectWhileFree(1, Move.HOLD);
        expectWhileFree(20, Move.NONE);
        key.release();
        expectWhileFree(20, Move.NONE);
    }

    @Test
    void theNextPressCallsAStrongMoveOffAndMakesNoOther() {
        key.press();
        expectWhileFree(5, Move.NONE);
        expectWhileFree(1, Move.HOLD);
        key.release();
        assertEquals(Move.NONE, key.tick(false, true));
        key.press();
        assertEquals(Move.CALL_OFF, key.tick(false, true));
        key.release();
        expectWhileFree(20, Move.NONE);
    }

    @Test
    void aTapWaitsForABusyAnimalButNotForEver() {
        tapWhileBusy(9);
        expectWhileFree(1, Move.TAP);

        tapWhileBusy(10);
        expectWhileFree(1, Move.NONE);
    }

    @Test
    void aHoldOnABusyAnimalStartsWhenItIsFree() {
        key.press();
        for (int i = 0; i < 12; i++) {
            assertEquals(Move.NONE, key.tick(false, false));
        }
        expectWhileFree(1, Move.HOLD);
    }

    @Test
    void aClearedKeyMakesNoMove() {
        key.press();
        expectWhileFree(1, Move.NONE);
        key.clear();
        key.release();
        expectWhileFree(1, Move.NONE);
    }

    private void tapWhileBusy(int busyTicks) {
        key.press();
        key.release();
        for (int i = 0; i < busyTicks; i++) {
            assertEquals(Move.NONE, key.tick(false, false));
        }
    }

    private void expectWhileFree(int ticks, Move expected) {
        for (int i = 0; i < ticks; i++) {
            assertEquals(expected, key.tick(true, false));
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
R05 packet of the attack key, on the server thread, from the controlling passenger:
        if (isDown) { mount.attackKey().press(); } else { mount.attackKey().release(); }

R05 ride tick on the server:
        switch (this.attackKey.tick(this.mayStartStrike(), this.mayCallOff())) {
            case TAP -> this.startStrike(quickStrike());
            case HOLD -> this.startStrongMove();      // wind-up clip, then the ram by itself
            case CALL_OFF -> this.callOffStrongMove();
            case NONE -> { }
        }
```

**Tests in the game.** A press of 3 ticks in the middle of a strike gives one more strike when it ends. A press and a release in the same tick give one strike. A press of 20 ticks gives one ram and no blow, 40 ticks after the wind-up began. A second press in the wind-up ends it, and nothing charges. A packet from a passenger who does not steer does nothing.

---

## CO8 A calm animal watches what moves

**An idea: in no package.**

**Open faults (Codex, confirmed):**

- The F2.3 idle pool already has this act, for a mate or a still player within 8 blocks and for 45 to 90 ticks. This design changes its range to 16 blocks and its length to 150 ticks, so it must change the act and not add one.
- Vanilla works out the sight line of `NEAREST_VISIBLE_LIVING_ENTITIES` when it is asked, and the test goes through the list each time. So score all bodies first and ask for the sight of the best one only. In a crowd of 100 the other order costs up to 9,900 sight lines.
- `DinosaurLookAtTarget` (43-55) goes on when a wall comes between. The look must end when `EntityTracker.isVisibleBy` says no.

**What the player sees.** You walk along the fence, and the head of the Brachiosaurus follows you for some seconds. Then a calf runs past and it looks at the calf. An animal that sees you is not a statue.

**Why it beats the plan.** The idle pool of F2.3 looks at a mate, or at a player who stands still within 8 blocks, for 45 to 90 ticks. A visitor who walks by, the usual case in a park, gets no look at all.

**It would need** the idle look of F2.3, drawn by the head look of F2.11.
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
| 1 | CO1: may an animal die from a wound that still bleeds? | Answered 2026-12-28: yes. A lying animal never does. One wound costs a runner up to 10 %, and three open wounds (the limit) up to 30 % |
| 2 | CO1: may a hunter follow the blood of its own prey (adds to D712)? | Answered 2026-12-28: no, scope |
| 3 | CO2: new strength in place of the present score (D963)? | Answered 2026-12-28: who would fall first, and it can be wrong |
| 4 | CO3: a pause that follows the fight, in place of 20 to 60 (D529)? | Answered 2026-12-28: it follows the fight, 0.5 to 7 seconds |
| 5 | CO4 (idea): may a clever animal aim at your usual side? | Yes, at most 20° and never beside one who stands still |
| 6 | CO6: may a long ram hit twice as hard as a short one? | Answered 2026-12-28: yes |
| 7 | CO8 (idea): may a calm animal look at a walking player from 16 blocks? | Yes |
| 8 | XB181: does a rider feel the steps of his own animal at a quarter (D489 gives him all)? | Yes, a quarter |
| 9 | XB164: does a hurt wild animal need fewer dart points (F4.5)? | Yes: at 30 % health or less, 70 % of the points |
| 10 | SM34: does a strike cost stamina (F2.7)? | Yes: 3 % for a bite, 8 % for a heavy strike |

## Changes that the plan would need (proposals only; no plan file was changed)

- F2.15 event list: add "attack snarl" at the start and "bite hit" at the hit (see fault N1 in the ledger).
- F2.16: CO1, started by the D707 wound. F2.19: CO2, which takes the place of "the threat score that the code has" in D963. F2.21: CO3, which changes the length in D529, CO5 and CO6. R05: CO7 and decision 8.
- CO4 and CO8 are ideas and change nothing now.
