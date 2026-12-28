# Designs: creatures and AI (G1 to G8)

Source: `08_acr_creatures_ai.md` (Alex's Caves Revitalized). Ledger: `27_ledger_acr_creatures.md`.

- `J/` = `common/src/main/java/net/dumbcode/projectnublar/`. `D/` = `J/entity/dinosaur/`. "Backlog" = `docs/plan/engineering-backlog.md`.
- **Checked:** all Java blocks were compiled and their tests run in a scratch copy of the mod. Nothing was run in the game. All start values need a playtest.
- **Not here:** turning feel, tail motion and bite timing (other agents).
- No design needs a new clip, a new texture or a new library.

| | What the player gets | Package |
| --- | --- | --- |
| G1 | A Triceratops charge that you can beat with a step aside or a wall | F2.21, F2.7 |
| G2 | A raptor leap that lands when its clip lands | F2.19 |
| G3 | Egg raiders | F2.13, F2.22 |
| G4 | Morning sun and noon shade | F2.12, F2.3 |
| G5 | "Today it fancies chicken" | F2.23, R03 |
| G6 | Animals find shade, an ambush or a nest place also in a crowded pen | F2.12, F2.19, F2.22 |
| G7 | Far hunters cost a third of the path searches | F2.19 |
| G8 | Dinosaurs listen to music | F2.18, F2.21, F4.3 |

---

## G1. The Triceratops charge

**What the player sees.** It turns to you, roars, lowers its head (`ramwindup`, 2 s) and runs. For most of the wind-up it still follows you. In the last 0.4 s its heading locks. Now a step aside works, as late as 4 blocks before the horns, at a walk. It thunders past, runs on for some blocks, brakes and turns. If you stand in front of a wall and step aside, it hits the wall and stands dazed for 2 s.

**Why it beats the plan.** The plan (F2.21, backlog line 8045) has the 6-block start, the 2 degrees per tick, the overshoot and the daze. This design changes three things:

1. **No path search in the run.** The plan refreshes the path every 4 to 8 ticks for 7 to 9 s, up to 45 searches per charge. With 2 degrees per tick the animal cannot follow most of those paths. Here the run follows its heading: 0 searches.
2. **A clear wall test.** Two moves in a row that touch a block and get less than 20 % of the wanted way ahead. A shoulder that brushes a tree does not daze it.
3. **The charge is a move operation**, like the reverse and the jump that are built. So herd steering, path walking and the stuck ladder stay out of the way with no new flags.

**A fault in the numbers of the plan.** The Triceratops runs 4.0 blocks per second (`species/triceratops.json:83`). A player walks 4.3 and sprints 5.6 (both numbers are in D969). A charge at the plain run never reaches a player who just walks away. D969 changed the hunters for this reason, not the Triceratops. See decision G1-a.

**Rows:** CA95, CA98 to CA104, CA112, CA118, CA302.

**State**

| Value | Kind |
| --- | --- |
| Phase, heading, speed, struck bodies | Server only, not saved. A reload ends the charge |
| Charge cooldown (game time of its end) | Saved with the attack cooldowns of F2.7 |
| Clip | Synced as the one-shot of F2.5: WARN = `ramwindup`, RUN = `ram`, STUN = `headshake` |

D992 asks to save which bodies were hit. With a charge that ends on a reload this is not needed.

**Steps per tick:** `ChargeMove.motion` asks if the ground at the braking distance is safe, then `ChargeRun.tick` gives phase, heading and speed. `Dinosaur.travel` moves the body. `ChargeMove.afterMove` hits what the front touches and gives the real move to `ChargeRun.afterMove`.

| Config key (`ai.charge.*`) | Start | Source |
| --- | --- | --- |
| `speed_factor` | 1.6 (6.4 blocks per second) | guess, decision G1-a |
| `steer_deg_per_tick` | 2 | plan, audit 143. The mod has 2.5 |
| cone | 45 degrees | CA99 |
| no steer inside | 3 blocks from the tips of the horns | the plan has 2 (audit 143). At 6.4 blocks per second a player who walks aside at 4 blocks is then still hit; with 3 he is missed by 0.4 blocks, which is the plan's own test. The horns reach 3.46 blocks ahead of the middle of an adult (`nose_reach`, `species/triceratops.json`), so a distance from the middle would come too late |
| aim | 15 degrees or 15 ticks | plan |
| heading lock | 8 ticks before the run | guess |
| `longest_run_ticks` | 160 | plan (7 to 9 s) |
| `overshoot_blocks` | 10 | plan, audit 234 |
| wall | 2 moves below 20 % | CA102 |
| `stun_ticks` | 40 | plan, audit 767 |
| cooldown | 400 ticks | CA103 |

**Cost at 100 animals.** Only a charging animal costs anything: one look at the ground under its footprint and one entity search per tick. Ten charges at once are below the cost of one long path search per tick (estimate, not measured).

**Where it is called**

- `MoveOperation`: add `CHARGE`. `BodyOperations.isOpen`: `case REVERSE, CHARGE, POUNCE -> true`.
- `Dinosaur.setCharging` becomes public, and `ChargeFlag` goes (its own comment says so). `BodyBreaks` then breaks logs, and `BodyFit` and `BlockFilter` read `isCharging()` as they do now.
- The Triceratops attack behaviour of F2.21 calls `ChargeMove.tryStart(...)` when the target is 6 blocks or more away and in sight. It keeps running while `phase()` is not `DONE` (own `shouldKeepRunning`, `noTimeout`). Its `stop` calls `cancel()`.
- `noseBlocks` is `nose_reach` of the species data × the size ratio, so the hit comes when the horns touch (D992) and not 2 blocks later.
- CO6 (`36_designs_combat.md`) needs the place where the run began: `ChargeMove` keeps it when the phase turns to RUN.
- `Strike` is the attack of F2.7 with the ram's damage and push. It spares the herd and the young (audit 198).
- R05: the second press of the attack key calls `cancel()`.
- A bluff (D528) uses the same class with a limit: `cancel()` at `attack_reach` + 2 blocks.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/social/ChargeRun.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

/**
 * The course of one charge, from the first look at the target to the end of the run. It knows no
 * level and no entity: the caller gives it the way to the target and what the last move did, and
 * reads the heading and the speed of the next move. One object is one charge.
 *
 * <p>The run searches no path. It follows its heading, which it bends a little toward a target that
 * is still in front of it. So a step aside in the last moment beats the charge. Angles are in
 * degrees, 0 is south and 90 is west, as for {@code Entity.getYRot}. Distances are in blocks.
 */
public final class ChargeRun {
    /** What the animal does now. */
    public enum Phase {
        /** It stands and turns to the target. */
        AIM,
        /** It stands and warns. It still follows the target, until its heading locks. */
        WARN,
        /** It runs. */
        RUN,
        /** It slows down: it missed, the way is not safe, or it was called off. */
        BRAKE,
        /** It ran into a wall and stands dazed. */
        STUN,
        /** The charge is over. */
        DONE
    }

    /**
     * The values of one charge, for one animal at its present size.
     *
     * @param topSpeed the speed of the run, in blocks per tick
     * @param rampTicks the ticks from standing to that speed, 1 or more
     * @param brakeTicks the ticks from that speed to standing, 1 or more
     * @param longestRunTicks the ticks after which a run ends
     * @param steerDegrees the most that a run bends in one tick
     * @param overshootBlocks how far it runs on after the target is beside or behind it
     * @param stunTicks how long a run into a wall dazes it
     * @param noseBlocks how far the tips of the horns are in front of its middle
     */
    public record Rules(
            double topSpeed,
            int rampTicks,
            int brakeTicks,
            int longestRunTicks,
            double steerDegrees,
            double overshootBlocks,
            int stunTicks,
            double noseBlocks) {
        /** Checks the values. */
        public Rules {
            if (!(topSpeed > 0) || rampTicks < 1 || brakeTicks < 1) {
                throw new IllegalArgumentException("a charge needs a speed and ticks to reach it");
            }
        }
    }

    /** The aim ends when the target is this near to straight ahead, in degrees. */
    static final double AIMED_DEGREES = 15;

    /** The aim ends after so many ticks, also when the target is still at the side. */
    static final int LONGEST_AIM_TICKS = 15;

    /** The length of the {@code ramwindup} clip, 2 s. */
    static final int WARN_TICKS = 40;

    /** So long before the run the heading locks. A target that moves now is not followed. */
    static final int LOCK_TICKS = 8;

    /** A target farther from straight ahead than this has got away: the run no longer bends. */
    static final double CONE_DEGREES = 45;

    /** With the horns nearer than this to the target the run does not bend. */
    static final double STRAIGHT_BLOCKS = 3;

    /** Below this share of the wanted way ahead, a move that touched a block counts as stopped. */
    static final double STOPPED_SHARE = 0.2;

    /** So many stopped moves in a row are a wall. One is a shoulder that brushes a tree. */
    static final int WALL_MOVES = 2;

    /** Slower than this share of its top speed, a wall only ends the run. */
    static final double STUN_SHARE = 0.5;

    private static final double FULL_TURN = 360;
    private static final double HALF_TURN = 180;

    private final Rules rules;
    private Phase phase = Phase.AIM;
    private int phaseTicks;
    private double heading;
    private double speed;
    private double blocksPastTarget;
    private int stoppedMoves;

    /**
     * Starts a charge with the aim.
     *
     * @param rules the values
     * @param bodyDegrees where the body points now
     */
    public ChargeRun(Rules rules, double bodyDegrees) {
        this.rules = rules;
        this.heading = bodyDegrees;
    }

    /**
     * Goes on by one tick. Call it before the move of the tick.
     *
     * @param toTargetX the way from the animal to the target along x
     * @param toTargetZ the way from the animal to the target along z
     * @param turnDegrees the most that this animal turns on the spot in one tick
     * @param isWaySafe whether the ground ahead holds the animal and has no danger
     * @return the phase of this tick
     */
    public Phase tick(double toTargetX, double toTargetZ, double turnDegrees, boolean isWaySafe) {
        this.phaseTicks++;
        switch (this.phase) {
            case AIM -> this.aim(degreesTo(toTargetX, toTargetZ), turnDegrees);
            case WARN -> this.warn(degreesTo(toTargetX, toTargetZ), turnDegrees);
            case RUN -> this.run(toTargetX, toTargetZ, isWaySafe);
            case BRAKE -> this.brake();
            case STUN -> {
                if (this.phaseTicks >= this.rules.stunTicks()) {
                    this.enter(Phase.DONE);
                }
            }
            case DONE -> { }
        }
        return this.phase;
    }

    /**
     * Looks at what the move of this tick did. Only a run asks for it.
     *
     * @param movedX how far the body really moved along x
     * @param movedZ how far the body really moved along z
     * @param touchedBlock whether a block at the side stopped a part of the move
     */
    public void afterMove(double movedX, double movedZ, boolean touchedBlock) {
        if (this.phase != Phase.RUN) {
            return;
        }
        double ahead = movedX * this.directionX() + movedZ * this.directionZ();
        boolean isStopped = touchedBlock && ahead < this.speed * STOPPED_SHARE;
        this.stoppedMoves = isStopped ? this.stoppedMoves + 1 : 0;
        if (this.stoppedMoves < WALL_MOVES) {
            return;
        }
        boolean isHard = this.speed >= this.rules.topSpeed() * STUN_SHARE;
        this.speed = 0;
        this.enter(isHard && this.rules.stunTicks() > 0 ? Phase.STUN : Phase.DONE);
    }

    /** Calls the charge off: a run brakes, and an animal that still stands does nothing more. */
    public void cancel() {
        if (this.phase == Phase.RUN) {
            this.enter(Phase.BRAKE);
        } else if (this.phase == Phase.AIM || this.phase == Phase.WARN) {
            this.enter(Phase.DONE);
        }
    }

    /** Returns what the animal does now. */
    public Phase phase() {
        return this.phase;
    }

    /** Returns where the body points and runs, in degrees. */
    public double headingDegrees() {
        return this.heading;
    }

    /** Returns the wanted speed of this tick, in blocks per tick, 0 while the animal stands. */
    public double speed() {
        return this.speed;
    }

    /** Returns the part of a step of one block along the heading that goes along x. */
    public double directionX() {
        return -Math.sin(Math.toRadians(this.heading));
    }

    /** Returns the part of a step of one block along the heading that goes along z. */
    public double directionZ() {
        return Math.cos(Math.toRadians(this.heading));
    }

    /** Returns the blocks that the animal needs to stand again from its speed now. */
    public double brakingBlocks() {
        double perTick = this.rules.topSpeed() / this.rules.brakeTicks();
        return this.speed * this.speed / (2 * perTick);
    }

    private void aim(double wanted, double turnDegrees) {
        this.heading += limit(offset(this.heading, wanted), turnDegrees);
        boolean isAimed = Math.abs(offset(this.heading, wanted)) <= AIMED_DEGREES;
        if (isAimed || this.phaseTicks >= LONGEST_AIM_TICKS) {
            this.enter(Phase.WARN);
        }
    }

    private void warn(double wanted, double turnDegrees) {
        if (this.phaseTicks <= WARN_TICKS - LOCK_TICKS) {
            this.heading += limit(offset(this.heading, wanted), turnDegrees);
        }
        if (this.phaseTicks >= WARN_TICKS) {
            this.enter(Phase.RUN);
        }
    }

    private void run(double toTargetX, double toTargetZ, boolean isWaySafe) {
        double ahead = toTargetX * this.directionX() + toTargetZ * this.directionZ();
        // Counted from the last tick in which the target was in front.
        this.blocksPastTarget = ahead > 0 ? 0 : this.blocksPastTarget + this.speed;
        if (!isWaySafe
                || this.phaseTicks > this.rules.longestRunTicks()
                || this.blocksPastTarget > this.rules.overshootBlocks()) {
            this.enter(Phase.BRAKE);
            this.brake();
            return;
        }
        double fromHorns = Math.hypot(toTargetX, toTargetZ) - this.rules.noseBlocks();
        double side = offset(this.heading, degreesTo(toTargetX, toTargetZ));
        if (fromHorns > STRAIGHT_BLOCKS && Math.abs(side) <= CONE_DEGREES) {
            this.heading += limit(side, this.rules.steerDegrees());
        }
        double gain = this.rules.topSpeed() / this.rules.rampTicks();
        this.speed = Math.min(this.rules.topSpeed(), this.speed + gain);
    }

    private void brake() {
        this.speed -= this.rules.topSpeed() / this.rules.brakeTicks();
        if (this.speed <= 0) {
            this.speed = 0;
            this.enter(Phase.DONE);
        }
    }

    private void enter(Phase next) {
        this.phase = next;
        this.phaseTicks = 0;
        this.stoppedMoves = 0;
    }

    private static double degreesTo(double x, double z) {
        return Math.toDegrees(Math.atan2(-x, z));
    }

    /** Returns the shortest turn from one direction to another, -180 to 180. */
    private static double offset(double from, double to) {
        double turn = (to - from) % FULL_TURN;
        if (turn > HALF_TURN) {
            return turn - FULL_TURN;
        }
        return turn < -HALF_TURN ? turn + FULL_TURN : turn;
    }

    private static double limit(double turn, double most) {
        return Math.max(-most, Math.min(most, turn));
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/social/ChargeRunTest.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.ChargeRun.Phase;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.ChargeRun.Rules;
import org.junit.jupiter.api.Test;

/** One charge along south (z), with a target that the test moves. */
class ChargeRunTest {
    private static final double TOP_SPEED = 0.32;
    private static final double STEER = 2;
    private static final double TURN = 10;
    private static final double EXACT = 1.0E-9;
    private static final double NOSE = 3.46;
    private static final double HALF_WIDTHS = 1.45 + 0.3;
    private static final Rules RULES = new Rules(TOP_SPEED, 20, 13, 160, STEER, 10, 40, NOSE);

    /** Aims and warns at a target straight ahead, and stops at the first tick of the run. */
    private static ChargeRun running() {
        ChargeRun charge = new ChargeRun(RULES, 0);
        for (int tick = 0; charge.phase() != Phase.RUN; tick++) {
            assertTrue(tick < 100, "the run starts");
            charge.tick(0, 12, TURN, true);
        }
        return charge;
    }

    @Test
    void theWarningLastsAsLongAsItsClip() {
        ChargeRun charge = new ChargeRun(RULES, 0);
        int ticks = 0;
        while (charge.phase() != Phase.RUN) {
            charge.tick(0, 12, TURN, true);
            ticks++;
        }
        assertEquals(1 + ChargeRun.WARN_TICKS, ticks);
    }

    @Test
    void aTargetThatMovesAfterTheLockIsNotFollowed() {
        ChargeRun charge = new ChargeRun(RULES, 0);
        for (int tick = 0; tick < 1 + ChargeRun.WARN_TICKS - ChargeRun.LOCK_TICKS; tick++) {
            charge.tick(0, 12, TURN, true);
        }
        for (int tick = 0; tick < ChargeRun.LOCK_TICKS; tick++) {
            charge.tick(12, 0, TURN, true);
        }
        assertEquals(Phase.RUN, charge.phase());
        assertEquals(0, charge.headingDegrees(), EXACT);
    }

    @Test
    void aRunBendsByItsLimitAndNotTowardATargetAtItsSide() {
        ChargeRun charge = running();
        charge.tick(-5, 10, TURN, true);
        assertEquals(STEER, charge.headingDegrees(), EXACT);
        charge.tick(-10, 1, TURN, true);
        assertEquals(STEER, charge.headingDegrees(), EXACT);
    }

    @Test
    void withTheHornsNearTheTargetTheRunIsStraight() {
        ChargeRun charge = running();
        charge.tick(-1, NOSE + 2.7, TURN, true);
        assertEquals(0, charge.headingDegrees(), EXACT);
    }

    @Test
    void aPlayerWhoWalksAsideFourBlocksBeforeTheHornsIsMissed() {
        ChargeRun charge = running();
        double x = 0;
        double z = 0;
        double targetX = 0;
        double targetZ = 25;
        double nearest = Double.POSITIVE_INFINITY;
        for (int tick = 0; tick < 160; tick++) {
            if (targetZ - z - NOSE < 4) {
                targetX = Math.max(-3, targetX - 0.216);
            }
            charge.tick(targetX - x, targetZ - z, TURN, true);
            x += charge.speed() * charge.directionX();
            z += charge.speed() * charge.directionZ();
            double ahead = (targetX - x) * charge.directionX()
                    + (targetZ - z) * charge.directionZ();
            if (Math.abs(ahead) <= NOSE) {
                double side = Math.abs((targetX - x) * charge.directionZ()
                        - (targetZ - z) * charge.directionX());
                nearest = Math.min(nearest, side);
            }
        }
        assertTrue(nearest > HALF_WIDTHS, "it passes at " + nearest + " blocks");
    }

    @Test
    void aMissedRunBrakesAfterTheOvershoot() {
        ChargeRun charge = running();
        double x = 0;
        double z = 0;
        double targetZ = 12;
        while (charge.phase() == Phase.RUN || charge.phase() == Phase.BRAKE) {
            // The target steps aside when the animal is 2 blocks away.
            double targetX = targetZ - z > 2 ? 0 : 3;
            charge.tick(targetX - x, targetZ - z, TURN, true);
            double stepX = charge.speed() * charge.directionX();
            double stepZ = charge.speed() * charge.directionZ();
            x += stepX;
            z += stepZ;
            charge.afterMove(stepX, stepZ, false);
        }
        double past = z - targetZ;
        assertEquals(Phase.DONE, charge.phase());
        assertTrue(past > 10 && past < 13, past + " blocks past the target");
    }

    @Test
    void aWallDazesAndABrushedTreeDoesNot() {
        ChargeRun charge = running();
        for (int tick = 0; tick < 20; tick++) {
            charge.tick(0, 12, TURN, true);
            charge.afterMove(0, charge.speed(), false);
        }
        charge.afterMove(0, 0, true);
        charge.afterMove(0, charge.speed() * 0.8, true);
        charge.afterMove(0, 0, true);
        assertEquals(Phase.RUN, charge.phase());
        charge.afterMove(0, 0, true);
        assertEquals(Phase.STUN, charge.phase());
        for (int tick = 0; tick < 40; tick++) {
            charge.tick(0, 12, TURN, true);
        }
        assertEquals(Phase.DONE, charge.phase());
    }

    @Test
    void anUnsafeWayBrakesAtOnce() {
        ChargeRun charge = running();
        for (int tick = 0; tick < 20; tick++) {
            charge.tick(0, 12, TURN, true);
        }
        double before = charge.speed();
        assertEquals(Phase.BRAKE, charge.tick(0, 12, TURN, false));
        assertTrue(charge.speed() < before);
    }
}
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/social/ChargeMove.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.dumbcode.projectnublar.entity.dinosaur.BlockFilter;
import net.dumbcode.projectnublar.entity.dinosaur.BodyMass;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ThinCover;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.ChargeRun.Phase;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A charge as a move of the body (F2.21). {@link ChargeRun} says where and how fast, and this class
 * asks the level: is there ground ahead, did a wall stop the body, and whom do the horns touch.
 *
 * <p>Cost: in each tick of the run one look at the ground ahead and one search for entities in the
 * box of the front. No path search. Server thread only.
 */
public final class ChargeMove implements BodyMove {
    /** What a charge does to a body that the horns touch. Each body comes once per charge. */
    @FunctionalInterface
    public interface Strike {
        /** Hits a victim: damage, push and sound. */
        void hit(Dinosaur animal, LivingEntity victim);
    }

    /** Two boxes that only touch do not overlap. In blocks. */
    private static final double TOUCH = 1.0E-7;

    private final ChargeRun run;
    private final LivingEntity target;
    private final double turnDegrees;
    private final double noseBlocks;
    private final Strike strike;
    private final IntSet struck = new IntOpenHashSet();
    private Vec3 before;
    private double fallSpeed;

    private ChargeMove(
            Dinosaur animal,
            LivingEntity target,
            ChargeRun.Rules rules,
            double turnDegrees,
            double noseBlocks,
            Strike strike) {
        this.run = new ChargeRun(rules, animal.yBodyRot);
        this.target = target;
        this.turnDegrees = turnDegrees;
        this.noseBlocks = noseBlocks;
        this.strike = strike;
        this.before = animal.position();
    }

    /**
     * Starts a charge if the body is free for it.
     *
     * @param animal the animal, on the server
     * @param target whom it charges
     * @param speedFactor the speed of the charge as a share of the animal's own run
     * @param limits the time of the run, its bend, its overshoot and the daze, from the config
     * @param turnDegrees the most that the animal turns on the spot in one tick
     * @param noseBlocks how far its horns reach in front of its middle at its size now
     * @param strike what a touch of the horns does
     * @return the charge, or null when another move has the body
     */
    public static @Nullable ChargeMove tryStart(
            Dinosaur animal,
            LivingEntity target,
            double speedFactor,
            Limits limits,
            double turnDegrees,
            double noseBlocks,
            Strike strike) {
        if (!(animal.getMoveControl() instanceof HerdMoveControl control)
                || control.moveOperation() != MoveOperation.NONE
                || !animal.onGround()) {
            return null;
        }
        ChargeRun.Rules rules =
                new ChargeRun.Rules(
                        animal.runBlocksPerTick() * speedFactor,
                        BodyMass.accelerationTicks(animal),
                        BodyMass.brakingTicks(animal),
                        limits.longestRunTicks(),
                        limits.steerDegrees(),
                        limits.overshootBlocks(),
                        limits.stunTicks(),
                        noseBlocks);
        ChargeMove move = new ChargeMove(animal, target, rules, turnDegrees, noseBlocks, strike);
        animal.getNavigation().stop();
        return control.request(MoveOperation.CHARGE, move) ? move : null;
    }

    /**
     * The config values of a charge.
     *
     * @param longestRunTicks the ticks after which a run ends
     * @param steerDegrees the most that a run bends in one tick
     * @param overshootBlocks how far it runs on past the target
     * @param stunTicks how long a wall dazes the animal
     */
    public record Limits(
            int longestRunTicks, double steerDegrees, double overshootBlocks, int stunTicks) {}

    /** Returns what the charge does now, for the clip and the sound. */
    public Phase phase() {
        return this.run.phase();
    }

    /** Calls the charge off. */
    public void cancel() {
        this.run.cancel();
    }

    @Override
    public @Nullable Vec3 motion(Dinosaur animal) {
        this.before = animal.position();
        if (!this.target.isAlive() || this.target.level() != animal.level()) {
            this.run.cancel();
        }
        Vec3 way = this.target.position().subtract(animal.position());
        boolean isWaySafe = this.run.phase() != Phase.RUN || this.isWaySafe(animal);
        Phase phase = this.run.tick(way.x, way.z, this.turnDegrees, isWaySafe);
        animal.setCharging(phase == Phase.RUN);
        if (phase == Phase.DONE) {
            animal.setDeltaMovement(0, ReverseMove.nextFallSpeed(animal, 0), 0);
            return null;
        }
        float heading = (float) this.run.headingDegrees();
        animal.setYRot(heading);
        animal.setYBodyRot(heading);
        this.fallSpeed = ReverseMove.nextFallSpeed(animal, this.fallSpeed);
        double speed = this.run.speed();
        return new Vec3(
                this.run.directionX() * speed, this.fallSpeed, this.run.directionZ() * speed);
    }

    @Override
    public boolean afterMove(Dinosaur animal) {
        if (animal.verticalCollisionBelow) {
            this.fallSpeed = 0;
        }
        if (this.run.phase() == Phase.RUN) {
            Vec3 moved = animal.position().subtract(this.before);
            this.strikeFront(animal, moved);
            this.run.afterMove(moved.x, moved.z, animal.horizontalCollision);
        }
        return true;
    }

    /**
     * Whether the body stands on safe ground where it would stop if it braked now. A rise ahead is
     * no danger: the body steps up or runs into it.
     */
    private boolean isWaySafe(Dinosaur animal) {
        double reach = this.run.brakingBlocks() + this.run.speed();
        AABB ahead =
                animal.getBoundingBox()
                        .move(this.run.directionX() * reach, 0, this.run.directionZ() * reach);
        BlockFilter filter = animal.blockFilter();
        if (BlockReads.touchesHazard(animal.level(), ahead, filter)) {
            return false;
        }
        return BlockReads.fullSupport(animal.level(), ahead, filter)
                || !BlockReads.isFreeFor(
                        animal.level(),
                        animal,
                        ahead.deflate(TOUCH),
                        ThinCover.readAsAir(animal),
                        filter);
    }

    /** Hits each new body that the front, up to the tips of the horns, met on the last move. */
    private void strikeFront(Dinosaur animal, Vec3 moved) {
        AABB body = animal.bodyBoxInWorld();
        double half = (body.maxX - body.minX) / 2;
        double ahead = Math.max(half, this.noseBlocks - half);
        AABB front =
                body.move(this.run.directionX() * ahead, 0, this.run.directionZ() * ahead)
                        .expandTowards(moved.reverse());
        for (Entity other : animal.level().getEntities(animal, front, ChargeMove::canBeStruck)) {
            if (this.struck.add(other.getId())) {
                this.strike.hit(animal, (LivingEntity) other);
            }
        }
    }

    private static boolean canBeStruck(Entity entity) {
        return entity instanceof LivingEntity && entity.isAlive() && !entity.isSpectator();
    }
}
```

**GameTests:** a pig that stands is hit once, also when the run goes through it for several ticks. A pig that walks 3 blocks aside when the horns are 4 blocks away is not hit. A stone wall 2 high dazes for 40 ticks. One log beside the shoulder does not. A cliff 4 deep stops it before the edge.

**Decisions**

- **G1-a. How fast is the charge?** Recommended: 1.6 × its run, so 6.4 blocks per second. That beats a sprint (5.6) by a little, and stepping aside stays the answer. At 1.0 nobody is ever hit who walks.
- A horn that breaks in a crash is part of H5 (`38_designs_herbivores.md`).

---

## G2. The raptor leap

**What the player sees.** The raptor crouches into its `pounce` clip, leaves the ground when the clip does and lands on its prey when the clip lands. With a longer flight it clears a vanilla fence. If you run sideways, it aims a little ahead of you, but not all the way, so a turn in the last moment saves you.

**Why it beats the plan.** The plan (audit 99) takes the arc from vanilla `LongJumpUtil.calculateJumpVectorForAngle`.

1. **It would fall short.** That helper leaves air drag out. Vanilla's own callers switch the drag off for the flight (`setDiscardFriction(true)` in `LongJumpToRandomPos`, `LongJumpMidJump` and the breeze's `LongJump`). The plan does not name this. By a tick-by-tick calculation, an 8-block leap at 45 degrees lands after 4.2 blocks with drag, and after 7.8 without it.
2. **It would not fit the clip.** The helper picks an angle, and the angle sets the flight time: 11 to 21 ticks for 8 blocks. The clip is in the air for 9 ticks: the feet leave the ground at tick 16 and are down again at tick 24 to 25 (measured from the clip and the model). Here the time comes from the clip, and the arc follows.
3. **Nublar already flies plans.** `JumpFlight` takes a body along a list of boxes, and `JumpEdge.isWayFree` tests such a list against blocks and powered fences. The leap uses both.

**Rows:** CA236, CA237, CA238, CA269, CA302, CA323.

**Formula.** With `n` flight ticks, height difference `dy` and gravity `g` = 0.08: first rise = `dy / n + g (n − 1) / 2`. Feet after tick `t` = first rise × `t` − `g t (t − 1) / 2`. The top of the arc is 0.8 blocks for `n` = 9, 1.2 for 11 and 1.7 for 13, which clears a vanilla fence. Level step = way ÷ `n`, at most 0.8 blocks per tick.

| Value | Start | Source |
| --- | --- | --- |
| Flight ticks | 9, then 11, 13, 15 | the `pounce` clip; the others play it at 0.82, 0.69 and 0.6 × speed. 8 blocks need 11 ticks |
| Take-off tick | 16 | the clip, measured |
| Height of the clip's own `root` bone | not above 0 while the clip plays | the clip lifts the whole body by 27 pixels (about 1 block at the raptor's size). The arc gives the height, so without this rule the raptor flies twice as high and slides at the landing |
| Lead | 80 % of the prey's way, at most 2 blocks | guess |
| Level limit | 0.8 blocks per tick | CA237 |
| Range | 3 to min(8, spring distance) | plan, F2.19 |

**State.** The arc lives in the behaviour, server only, not saved. The clip is a one-shot with its speed.

**Cost at 100 animals.** Per leap at most 4 arcs, each with one block loop over the boxes. No path search. A raptor asks once before the clip and once at the take-off tick.

**Where it is called**

- `MoveOperation`: add `POUNCE` (with G1).
- The pounce behaviour of F2.19, `start`: `PounceStart.plan(...)`. With no arc it does not start, and the raptor runs in and bites. Clip speed = `arc.clipSpeed()`.
- At tick 16 ÷ clip speed: `plan(...)` again, because the prey has moved, then `fly(...)`. With no arc now, the behaviour stops and the raptor runs on.
- Client: a code bone layer (F2.11) sets the height of `root` to min(height, 0) while `pounce` plays. The clip file stays as the artist made it.
- After the flight: the bite of the plan, if the prey is in reach. A miss gives the recover ticks of F2.7 (audit 360).

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/action/PounceArc.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action;

import org.jspecify.annotations.Nullable;

/**
 * The arc of a pounce, tick by tick. The length of the flight comes from the clip, not from the
 * distance: the body leaves the ground and lands when the animation does. The arc then has the one
 * launch speed that ends at the target after that many ticks. There is no air drag in it, because
 * the move operation takes the body from place to place and vanilla's physics do not run.
 *
 * <p>All places are offsets from the feet at the launch, in blocks.
 *
 * @param stepX how far the body goes along x in each tick
 * @param firstRise how far it goes up in the first tick
 * @param stepZ how far it goes along z in each tick
 * @param ticks the ticks from the launch to the landing
 */
public record PounceArc(double stepX, double firstRise, double stepZ, int ticks) {
    /** What gravity takes from the rise in each tick, as for a vanilla mob. */
    static final double GRAVITY = 0.08;

    /** From the take-off of the clip {@code pounce} (tick 16) to its landing (tick 25). */
    static final int CLIP_FLIGHT_TICKS = 9;

    /** The flight times to try, best first. The clip plays a little faster or slower for them. */
    private static final int[] FLIGHT_TICKS = {CLIP_FLIGHT_TICKS, 11, 13, 15};

    /** The highest level speed, in blocks per tick. A faster body looks shot, not leaping. */
    static final double FASTEST_STEP = 0.8;

    /** So much of the way of a moving target is led. All of it would hit each time. */
    static final double LEAD_SHARE = 0.8;

    /** The aim is at most this far ahead of the target. */
    static final double LONGEST_LEAD_BLOCKS = 2;

    /** Tests the way of the body along an arc. */
    @FunctionalInterface
    public interface WayTest {
        /** Returns whether nothing is in the way of the body from the launch to the landing. */
        boolean isFree(PounceArc arc);
    }

    /**
     * Where the target is and how it moves.
     *
     * @param x the way to it along x
     * @param y how much higher its feet are
     * @param z the way to it along z
     * @param movesX its own move along x in one tick
     * @param movesZ its own move along z in one tick
     */
    public record Target(double x, double y, double z, double movesX, double movesZ) {}

    /**
     * Returns the first arc with a free way, or null when none has one. It asks for at most four
     * ways.
     *
     * @param target the target
     * @param highestRise how far up this animal can land, in blocks
     * @param way the test of the way
     */
    public static @Nullable PounceArc find(Target target, double highestRise, WayTest way) {
        if (target.y() > highestRise) {
            return null;
        }
        for (int ticks : FLIGHT_TICKS) {
            PounceArc arc = to(target, ticks);
            if (arc.levelSpeed() <= FASTEST_STEP && way.isFree(arc)) {
                return arc;
            }
        }
        return null;
    }

    /** Returns the arc that ends at a target, with its lead, after a flight of some ticks. */
    static PounceArc to(Target target, int ticks) {
        double lead = LEAD_SHARE * ticks;
        double leadX = target.movesX() * lead;
        double leadZ = target.movesZ() * lead;
        double length = Math.hypot(leadX, leadZ);
        double share = length > LONGEST_LEAD_BLOCKS ? LONGEST_LEAD_BLOCKS / length : 1;
        // The rises of the ticks are v, v - g, v - 2g and so on, and their sum is the height.
        double firstRise = target.y() / ticks + GRAVITY * (ticks - 1) / 2;
        return new PounceArc(
                (target.x() + leadX * share) / ticks,
                firstRise,
                (target.z() + leadZ * share) / ticks,
                ticks);
    }

    /** Returns the level speed, in blocks per tick. */
    public double levelSpeed() {
        return Math.hypot(this.stepX, this.stepZ);
    }

    /** Returns where the body is along x, a number of ticks after the launch. */
    public double x(int tick) {
        return this.stepX * tick;
    }

    /** Returns how high the feet are, a number of ticks after the launch. */
    public double y(int tick) {
        return this.firstRise * tick - GRAVITY * tick * (tick - 1) / 2;
    }

    /** Returns where the body is along z, a number of ticks after the launch. */
    public double z(int tick) {
        return this.stepZ * tick;
    }

    /** Returns how fast the clip plays, so that its landing is the landing of the arc. */
    public float clipSpeed() {
        return (float) CLIP_FLIGHT_TICKS / this.ticks;
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/action/PounceArcTest.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action.PounceArc.Target;
import org.junit.jupiter.api.Test;

/** The arc of a pounce, with no level. */
class PounceArcTest {
    private static final double EXACT = 1.0E-9;
    private static final double RISE = 2;

    @Test
    void theArcEndsAtTheFeetOfAStandingTarget() {
        for (double height : new double[] {-3, 0, 1, 2}) {
            PounceArc arc = PounceArc.find(new Target(5, height, -6, 0, 0), RISE, _ -> true);
            assertNotNull(arc, "height " + height);
            assertEquals(5, arc.x(arc.ticks()), EXACT);
            assertEquals(height, arc.y(arc.ticks()), EXACT);
            assertEquals(-6, arc.z(arc.ticks()), EXACT);
        }
    }

    @Test
    void aLeapOfSevenBlocksTakesTheTimeOfTheClipAndALongerOneSlowsTheClip() {
        PounceArc seven = PounceArc.find(new Target(7, 0, 0, 0, 0), RISE, _ -> true);
        assertNotNull(seven);
        assertEquals(PounceArc.CLIP_FLIGHT_TICKS, seven.ticks());
        assertEquals(1, seven.clipSpeed());
        PounceArc eight = PounceArc.find(new Target(8, 0, 0, 0, 0), RISE, _ -> true);
        assertNotNull(eight);
        assertEquals(11, eight.ticks());
        assertEquals(9F / 11, eight.clipSpeed());
    }

    @Test
    void theThirteenTickArcClearsAFence() {
        PounceArc arc = PounceArc.to(new Target(6, 0, 0, 0, 0), 13);
        double top = 0;
        for (int tick = 0; tick <= arc.ticks(); tick++) {
            top = Math.max(top, arc.y(tick));
        }
        assertTrue(top > 1.5 && top < 1.9, "a leap over a fence, not a flight: " + top);
    }

    @Test
    void theLeadIsAShareOfTheWayAndHasALimit() {
        PounceArc slow = PounceArc.to(new Target(5, 0, 0, 0, 0.1), 13);
        assertEquals(0.1 * 13 * PounceArc.LEAD_SHARE, slow.z(13), EXACT);
        PounceArc fast = PounceArc.to(new Target(5, 0, 0, 0, 0.43), 13);
        assertEquals(PounceArc.LONGEST_LEAD_BLOCKS, fast.z(13), EXACT);
    }

    @Test
    void aBlockedArcTakesTheNextFlightTime() {
        PounceArc arc =
                PounceArc.find(new Target(5, 0, 0, 0, 0), RISE, tried -> tried.ticks() == 15);
        assertNotNull(arc);
        assertEquals(15, arc.ticks());
    }

    @Test
    void aTargetTooHighTooFarOrBehindAWallGetsNoPounce() {
        assertNull(PounceArc.find(new Target(3, 2.5, 0, 0, 0), RISE, _ -> true));
        assertNull(PounceArc.find(new Target(14, 0, 0, 0, 0), RISE, _ -> true));
        assertNull(PounceArc.find(new Target(5, 0, 0, 0, 0), RISE, _ -> false));
    }
}
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/util/LeapWay.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.BlockFilter;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.AABB;

/** Opens the flight test of a path jump ({@link JumpEdge}) to other leaps, such as a pounce. */
public final class LeapWay {
    private LeapWay() {
        throw new AssertionError("no instances");
    }

    /**
     * Returns whether a body can fly a plan: no block and no fence is in its way, and it passes no
     * powered fence within a block.
     *
     * @param level the blocks to read, all in loaded chunks
     * @param plan the box of the body at the launch and after each tick
     * @param filter what blocks are for the body
     */
    public static boolean isFree(BlockGetter level, List<AABB> plan, BlockFilter filter) {
        return JumpEdge.isWayFree(level, FenceJump.IN_WORLD, plan, filter);
    }
}
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/action/PounceStart.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.BlockReads;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdMoveControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.JumpFlight;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.MoveOperation;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.LeapWay;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Starts the leap of a pounce (F2.19): the arc, the test of its way, and the flight. */
public final class PounceStart {
    private PounceStart() {
        throw new AssertionError("no instances");
    }

    /**
     * Returns the arc to a target when the whole way of the body and its landing are free now, else
     * null. Call it before the clip starts, and once more at its take-off tick.
     *
     * @param animal the animal, on the server
     * @param target whom it leaps at
     * @param highestRise how far up this animal can land, in blocks
     */
    public static @Nullable PounceArc plan(
            Dinosaur animal, LivingEntity target, double highestRise) {
        Vec3 way = target.position().subtract(animal.position());
        double level = way.horizontalDistance();
        double gap = (target.getBbWidth() + animal.getBbWidth()) / 2;
        if (level <= gap) {
            return null;
        }
        // It lands against the target, not in it.
        double share = (level - gap) / level;
        Vec3 step = target.getKnownSpeed();
        PounceArc.Target aim =
                new PounceArc.Target(way.x * share, way.y, way.z * share, step.x, step.z);
        return PounceArc.find(aim, highestRise, arc -> isWayFree(animal, arc));
    }

    /**
     * Starts the flight along an arc.
     *
     * @return whether the body flies now
     */
    public static boolean fly(Dinosaur animal, PounceArc arc) {
        return animal.getMoveControl() instanceof HerdMoveControl control
                && control.moveOperation() == MoveOperation.NONE
                && control.request(MoveOperation.POUNCE, new JumpFlight(boxes(animal, arc)));
    }

    private static boolean isWayFree(Dinosaur animal, PounceArc arc) {
        List<AABB> boxes = boxes(animal, arc);
        return LeapWay.isFree(animal.level(), boxes, animal.blockFilter())
                && BlockReads.fullSupport(animal.level(), boxes.getLast(), animal.blockFilter());
    }

    private static List<AABB> boxes(Dinosaur animal, PounceArc arc) {
        AABB body = animal.getBoundingBox();
        List<AABB> boxes = new ArrayList<>(arc.ticks() + 1);
        for (int tick = 0; tick <= arc.ticks(); tick++) {
            boxes.add(body.move(arc.x(tick), arc.y(tick), arc.z(tick)));
        }
        return boxes;
    }
}
```

**GameTests:** a standing cow 7 blocks away is bitten once. A cow behind a vanilla fence is reached. A cow behind a powered fence or under a roof 2 high gives no leap. The feet of the raptor are at each tick within 0.01 blocks of the arc.

**Decisions:** none.

---

## G3. Egg raiders

**What the player sees.** A nest or an egg with nobody near it is not safe. A Gallimimus comes, looks around, takes the egg in its mouth and runs. The parents scream and chase it. With an egg in its mouth it runs 4.5 blocks per second: a sprint (5.6) catches it. Hit it once, and the egg falls down whole. If it gets 60 blocks away, or runs for a minute, it eats the egg.

**Why it beats the plan.** The plan has guards at the nest (F2.22), but nothing that wants the eggs. The plan lets an animal eat only an egg that lies on the ground as an item (D167). A raider gives the guards, a fence round the nest and an Incubator a purpose, with no rule text.

**Rows:** CA129 to CA132, CA138, CA140.

**Who.** Species data key `diet.raids_eggs`: true for the Gallimimus (D167 plans eggs for its diet; the diet file has wheat and apple today), the Velociraptor and the Dilophosaurus. Never an egg of its own species or herd. Only an adult that is hungry (below 75 %).

**Steps**

1. Every 100 ticks (own phase, `SensorSpread`), a hungry raider with no nearer food asks for `PlacedEggEntity` within 24 blocks, and takes the nearest that it sees. Eggs are entities, so this is one entity search and no block scan. A nest of F2.22 answers through the same step, with one egg of its clutch.
2. `EggRaid.dares(...)` with the nearest awake guard of the egg: an adult of the egg's species within 24 blocks.
3. It walks there. At the egg it takes it: the egg entity goes, and its stack and the ticks left to hatch are kept.
4. It runs at `carrySpeed`, at most 4.5 blocks per second. Free runs are 8.6 (Gallimimus), 7.5 and 6.3, so nobody on foot would ever catch it. It goes in legs of 24 to 4 blocks away from the nest (`DefaultRandomPos.getPosAway`). Each leg is one path search.
5. `EggRaid.next(...)` each tick: run on, eat, or drop.
6. A drop places the egg again with the ticks that were left. The death of the raider drops it as well.

**State**

| Value | Kind |
| --- | --- |
| Egg stack, ticks left, nest position, game time of the start | Saved on the raider, one record |
| Item in the mouth | Synced and drawn by the carried piece of D760 at the mouth point |
| Next search | Not saved |

**Two small changes in Nublar's code:** `PlacedEggEntity.place(...)` needs an overload with the hatch ticks, because today it always starts the full time. And the parents get the thief as their target through the rule for a hurt young (F2.22).

**Clips.** Run, look around, `eat1`. The Gallimimus has no eat clip; it uses what F2.13 gives it for its other meals.

**Cost at 100 animals.** At most one entity search per tick for 100 hungry raiders, and a path search per leg inside the budget of 4 per tick.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/need/EggRaid.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.need;

/**
 * The rules of an egg raid: whether an animal dares to take an egg, how it runs off with it, and
 * when it eats it. Pure: the behaviour gives the distances and the times.
 */
public final class EggRaid {
    /** What a raider does with its egg now. */
    public enum Step {
        /** It runs on, away from the nest. */
        RUN,
        /** It is far enough away, or has run long enough: it eats the egg. */
        EAT,
        /** It lost its nerve or cannot go on: the egg falls to the ground whole. */
        DROP
    }

    /** A raider looks for an egg this far away, in blocks. */
    public static final int SEARCH_BLOCKS = 24;

    /** It eats the egg this far from the nest, in blocks. */
    static final double SAFE_BLOCKS = 60;

    /** A raider that has run for so long eats the egg where it is. */
    static final int LONGEST_RUN_TICKS = 1_200;

    /** So long it stands after the last leg failed before it gives up. */
    static final int STUCK_TICKS = 100;

    /** With an egg in its mouth it runs slower than a player sprints (0.28 blocks per tick). */
    static final double CARRY_BLOCKS_PER_TICK = 0.225;

    private static final double SHORTEST_LEG_BLOCKS = 4;
    private static final double LONGEST_LEG_BLOCKS = 24;

    /** A guard this near to its egg can always reach the raider in time. */
    private static final double GUARDED_BLOCKS = 6;

    /** A raider wants to be at the egg in this share of the time that a guard needs. */
    private static final double HEAD_START = 0.6;

    private EggRaid() {
        throw new AssertionError("no instances");
    }

    /**
     * Returns whether a raider dares to go for an egg: it must be there well before the nearest
     * animal that would defend it.
     *
     * @param raiderBlocks the way of the raider to the egg
     * @param raiderSpeed its run, in blocks per tick
     * @param guardBlocks the way of the nearest awake guard to the egg; infinite for none
     * @param guardSpeed the run of that guard, in blocks per tick; not read for none
     */
    public static boolean dares(
            double raiderBlocks, double raiderSpeed, double guardBlocks, double guardSpeed) {
        if (guardBlocks == Double.POSITIVE_INFINITY) {
            return true;
        }
        if (guardBlocks < GUARDED_BLOCKS) {
            return false;
        }
        return raiderBlocks / raiderSpeed < HEAD_START * guardBlocks / guardSpeed;
    }

    /**
     * Returns how fast a raider runs with an egg, in blocks per tick.
     *
     * @param runSpeed its run with nothing in its mouth
     */
    public static double carrySpeed(double runSpeed) {
        return Math.min(runSpeed, CARRY_BLOCKS_PER_TICK);
    }

    /**
     * Returns how far the next leg of the run goes, in blocks. The legs get shorter near the end,
     * so the raider does not run far past the place where it feels safe.
     *
     * @param blocksFromNest how far it is from the nest now
     */
    public static double nextLegBlocks(double blocksFromNest) {
        double left = Math.ceil(SAFE_BLOCKS - blocksFromNest);
        return Math.clamp(left, SHORTEST_LEG_BLOCKS, LONGEST_LEG_BLOCKS);
    }

    /**
     * Returns what a raider with an egg does now.
     *
     * @param blocksFromNest how far it is from the nest
     * @param runTicks the ticks since it took the egg
     * @param stuckTicks the ticks since it last had a way on, 0 while it has one
     * @param isHurt whether something hurt it since it took the egg
     */
    public static Step next(
            double blocksFromNest, int runTicks, int stuckTicks, boolean isHurt) {
        if (isHurt) {
            return Step.DROP;
        }
        if (blocksFromNest >= SAFE_BLOCKS || runTicks >= LONGEST_RUN_TICKS) {
            return Step.EAT;
        }
        return stuckTicks >= STUCK_TICKS ? Step.DROP : Step.RUN;
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/need/EggRaidTest.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.need;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.need.EggRaid.Step;
import org.junit.jupiter.api.Test;

/** Whether an animal dares to take an egg, and what it does with it. */
class EggRaidTest {
    private static final double FAST = 0.43;
    private static final double SLOW = 0.2;

    @Test
    void anEggWithNoGuardIsFree() {
        assertTrue(EggRaid.dares(24, FAST, Double.POSITIVE_INFINITY, 0));
    }

    @Test
    void aGuardAtTheNestIsNeverRobbed() {
        assertFalse(EggRaid.dares(1, FAST, 5, SLOW));
    }

    @Test
    void aFastRaiderRobsASlowGuardThatWentAway() {
        assertTrue(EggRaid.dares(10, FAST, 12, SLOW));
        assertFalse(EggRaid.dares(10, FAST, 12, FAST));
    }

    @Test
    void aSprintCatchesAThief() {
        assertTrue(EggRaid.carrySpeed(FAST) < 0.28);
        assertEquals(SLOW, EggRaid.carrySpeed(SLOW));
    }

    @Test
    void theLegsAreLongFirstAndShortAtTheEnd() {
        assertEquals(24, EggRaid.nextLegBlocks(0));
        assertEquals(10, EggRaid.nextLegBlocks(50));
        assertEquals(4, EggRaid.nextLegBlocks(59));
    }

    @Test
    void aRaiderEatsFarAwayOrLate() {
        assertEquals(Step.RUN, EggRaid.next(30, 200, 0, false));
        assertEquals(Step.EAT, EggRaid.next(60, 200, 0, false));
        assertEquals(Step.EAT, EggRaid.next(30, 1_200, 0, false));
    }

    @Test
    void aRaiderThatIsHurtOrStuckDropsTheEgg() {
        assertEquals(Step.DROP, EggRaid.next(70, 200, 0, true));
        assertEquals(Step.DROP, EggRaid.next(30, 200, 100, false));
    }
}
```

**GameTests:** a hungry Gallimimus takes an egg with no guard and has it at 60 blocks. With a Triceratops 4 blocks from its egg nothing happens. A hit drops one egg with the same genome and the same ticks left. A reload while it runs keeps the egg. `mobGriefing` off: no raid.

**Decisions**

- **G3-a. May a raider take an egg that a player placed?** Recommended: yes, also in a park. It is the player's mistake to leave it in the open. Eggs in an Incubator are never touched.
- **G3-b. Which species raid?** Recommended: Gallimimus, Velociraptor and Dilophosaurus.

---

## G4. Morning sun and noon shade

**What the player sees.** After sunrise calm animals walk out from under the trees and lie down in the light, not all on one spot. In a jungle, a savanna or a desert they look for shade at noon. After a while they get up and go on. In rain they do not bother.

**Why it beats the plan.** The plan picks a bed for the night (D738), and nothing gives the day a shape. It also gives the player a reason to build a roof or plant trees in a hot pen.

**Rows:** CA185, CA186, CA187, CA189.

**Rules**

- An idle act in the pool of F2.3, for adults and young with their parent. Conditions: calm, no need in the urgent band, no journey, not tired enough to sleep.
- Sun is a spot with `level.canSeeSky(pos)` and no water. Shade is a spot with no sky and at least 2 blocks of air above the body.
- Spots: 16 candidates within 16 blocks, sorted by `DayComfort.cost`, tried through G6 with 4 looks and 1 path per try.
- It lies down with the clips `rest` and `restidle`, side to the sun (body yaw 0 or 180: the sun goes from east to west).
- Length: 600 to 1,200 ticks, then it gets up. Once per wish and day (`DayComfort.keyOf`).
- Effect: it rests, so stamina comes back as in any rest. A wet animal dries faster in the sun already (D368). No new bar and no new bonus.
- When an animal finds no shade at noon in a hot biome, the hover line of F2.17 may say "Looks for shade". No stress from it in Beta.

**State.** The key of the last wish: saved (one long). Everything else is not saved.

**Cost at 100 animals.** 16 sky tests per animal and wish, and at most 1 path per try with 40 ticks between tries.

**Called from:** the idle pool of F2.3, as one entry whose start condition is `wishAt(level.getOverworldClockTime(), level.isRaining(), biome.getBaseTemperature()) != NONE`. `HerdNeeds.java:96` reads the same clock.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/need/DayComfort.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.need;

/**
 * When a calm animal wants sun and when it wants shade, and which of two spots it likes better.
 * Pure: the caller reads the clock, the weather and the biome.
 */
public final class DayComfort {
    /** What an animal looks for in this part of the day. */
    public enum Wish {
        /** Nothing: it goes on as before. */
        NONE,
        /** A place under the open sky, to warm up. */
        SUN,
        /** A place under leaves or a roof, to cool down. */
        SHADE
    }

    private static final int DAY_TICKS = 24_000;

    /** Sunrise. The night has cooled the animal. */
    private static final int SUN_FROM = 0;

    private static final int SUN_TO = 3_000;

    /** An hour before noon to three hours after it. */
    private static final int SHADE_FROM = 5_000;

    private static final int SHADE_TO = 9_000;

    /** Biomes from here on are hot at noon: jungle 0.95, savanna and desert 2.0. */
    private static final float HOT_BIOME = 0.95F;

    /** In a desert the morning is warm enough. */
    private static final float NO_SUN_BIOME = 1.5F;

    private static final double BLOCKS_PER_FREE_SIDE = 1.5;

    private DayComfort() {
        throw new AssertionError("no instances");
    }

    /**
     * Returns what a calm animal looks for now.
     *
     * @param dayTime the overworld clock; any day, only the time of day counts
     * @param isRaining whether it rains in the level
     * @param biomeTemperature the base temperature of the biome
     */
    public static Wish wishAt(long dayTime, boolean isRaining, float biomeTemperature) {
        if (isRaining) {
            return Wish.NONE;
        }
        int time = Math.floorMod(dayTime, DAY_TICKS);
        if (time >= SUN_FROM && time < SUN_TO && biomeTemperature < NO_SUN_BIOME) {
            return Wish.SUN;
        }
        if (time >= SHADE_FROM && time < SHADE_TO && biomeTemperature >= HOT_BIOME) {
            return Wish.SHADE;
        }
        return Wish.NONE;
    }

    /**
     * Returns a number for one wish on one day, so that an animal lies down once for it. The sun
     * and the shade of one day have different numbers.
     */
    public static long keyOf(long dayTime, Wish wish) {
        return Math.floorDiv(dayTime, DAY_TICKS) * 2L + (wish == Wish.SHADE ? 1 : 0);
    }

    /**
     * Returns how far away a spot seems, in blocks: its distance, less a bonus for free sides. The
     * lowest is the best.
     *
     * @param distanceBlocks the distance
     * @param freeSides how many of the 4 sides have nobody lying there, 0 to 4
     */
    public static double cost(double distanceBlocks, int freeSides) {
        return distanceBlocks - BLOCKS_PER_FREE_SIDE * freeSides;
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/need/DayComfortTest.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.need;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.need.DayComfort.Wish;
import org.junit.jupiter.api.Test;

/** The wish for sun and shade over a day. */
class DayComfortTest {
    private static final long DAY = 24_000;
    private static final float PLAINS = 0.8F;
    private static final float JUNGLE = 0.95F;
    private static final float DESERT = 2;

    @Test
    void theMorningIsForSunAndAHotNoonForShade() {
        assertEquals(Wish.SUN, DayComfort.wishAt(1_000, false, PLAINS));
        assertEquals(Wish.SUN, DayComfort.wishAt(1_000, false, JUNGLE));
        assertEquals(Wish.SHADE, DayComfort.wishAt(6_000, false, JUNGLE));
        assertEquals(Wish.NONE, DayComfort.wishAt(6_000, false, PLAINS));
    }

    @Test
    void aDesertMorningIsWarmEnough() {
        assertEquals(Wish.NONE, DayComfort.wishAt(1_000, false, DESERT));
        assertEquals(Wish.SHADE, DayComfort.wishAt(6_000, false, DESERT));
    }

    @Test
    void rainAndNightGiveNoWish() {
        assertEquals(Wish.NONE, DayComfort.wishAt(1_000, true, PLAINS));
        assertEquals(Wish.NONE, DayComfort.wishAt(18_000, false, DESERT));
    }

    @Test
    void everyDayIsTheSame() {
        assertEquals(
                DayComfort.wishAt(6_000, false, JUNGLE),
                DayComfort.wishAt(6_000 + 41 * DAY, false, JUNGLE));
    }

    @Test
    void eachWishOfEachDayHasItsOwnKey() {
        long sun = DayComfort.keyOf(1_000, Wish.SUN);
        assertEquals(sun, DayComfort.keyOf(2_900, Wish.SUN));
        assertNotEquals(sun, DayComfort.keyOf(6_000, Wish.SHADE));
        assertNotEquals(sun, DayComfort.keyOf(DAY + 1_000, Wish.SUN));
    }

    @Test
    void aFreeSpotALittleFartherIsBetterThanACrowdedOne() {
        assertTrue(DayComfort.cost(8, 4) < DayComfort.cost(4, 1));
        assertTrue(DayComfort.cost(20, 4) > DayComfort.cost(4, 1));
    }
}
```

**Decisions**

- **G4-a. Is it only a look, or does missing shade cost something?** Recommended: only a look in Beta. Stress for a hot pen with no shade is a second step after the balance playtest.

---

## G5. Today it fancies something

**What the player sees.** Look at an animal and the box may say "Today it fancies chicken". Feed it that and it takes it at once, and the feeding counts double. Tomorrow it is something else, or nothing. The raptor beside it wants something different.

**Why it beats the plan.** The plan gives each species one favourite for ever (D708: chicken for the Velociraptor). After the first day a player carries one stack of one food. A wish makes a visit to the pens worthwhile and gives the kitchen, the farm and the herd a use. The mod asks for foods one by one, but only after a fight with the player; here it is care.

**Rows:** CA67, CA68.

**Rules**

- `DailyWish.indexFor(uuid, day, foods, 2)`: about every second day has a wish. `foods` is the diet, sorted by item id, so all sides agree. The day number is the overworld clock ÷ 24,000.
- The wish holds until it is fed by hand once. Then the day has no wish left (one saved long: the day).
- Value: twice the hand-feed value of D805 (fear −20, familiarity +10) in Beta, and twice the trust of D286 in R03. It does not stack with the favourite (1.5 ×) or the treat (2 ×): the highest counts. The 2,400-tick wait and the hunger gate stay, so nobody gets faster than the daily limit allows.
- Food in a feeder does not fulfil it.
- With today's diets the wish picks from 8 meats or from wheat and apple. It gets better with each food of F2.13.

**State.** The day of the last wish that was fulfilled: saved. The wish itself is computed on the server and goes to the client inside the hover answer of F2.17.

**Cost at 100 animals.** None per tick. One hash when somebody looks at an animal or feeds it.

**Called from:** the reason line of F2.17 (D715), with the lowest rank, and the hand-feed step of F2.23.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/need/DailyWish.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.need;

/**
 * The food that an animal fancies today. It comes from the id of the animal and the number of the
 * day alone, so nothing is saved or sent, and it is the same after a restart. Pure.
 */
public final class DailyWish {
    /** The value of {@link #indexFor} for a day with no wish. */
    public static final int NONE = -1;

    private static final long DAY_SALT = 0x9E37_79B9_7F4A_7C15L;
    private static final int SHARE_BITS = 32;

    private DailyWish() {
        throw new AssertionError("no instances");
    }

    /**
     * Returns the place of the wished food in the list of the foods that the animal eats, or
     * {@link #NONE}. A day never has the food of the day before it when there are two foods or
     * more.
     *
     * @param idMost the upper half of the animal's UUID
     * @param idLeast the lower half of the animal's UUID
     * @param day the number of the day
     * @param foods how many foods it eats, in an order that does not change
     * @param daysPerWish on average one day in so many has a wish; 1 for each day
     */
    public static int indexFor(long idMost, long idLeast, long day, int foods, int daysPerWish) {
        if (foods <= 0 || daysPerWish <= 0) {
            return NONE;
        }
        long seed = mix(idMost ^ mix(idLeast));
        if (Long.remainderUnsigned(mix(seed + day * DAY_SALT), daysPerWish) != 0) {
            return NONE;
        }
        if (foods == 1) {
            return 0;
        }
        // From day to day the place moves on by 1 to foods - 1, so it always changes.
        long start = Long.remainderUnsigned(seed, foods);
        long step = 1 + Long.remainderUnsigned(seed >>> SHARE_BITS, foods - 1L);
        return (int) Math.floorMod(start + day % foods * step, (long) foods);
    }

    /** Spreads the bits of a number, so that near numbers give far results (SplitMix64). */
    private static long mix(long value) {
        long mixed = (value ^ (value >>> 30)) * 0xBF58_476D_1CE4_E5B9L;
        mixed = (mixed ^ (mixed >>> 27)) * 0x94D0_49BB_1331_11EBL;
        return mixed ^ (mixed >>> 31);
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/need/DailyWishTest.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.need;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

/** The food of the day. */
class DailyWishTest {
    private static final int FOODS = 8;

    @Test
    void theSameAnimalAndDayGiveTheSameFood() {
        assertEquals(
                DailyWish.indexFor(5, 6, 100, FOODS, 1), DailyWish.indexFor(5, 6, 100, FOODS, 1));
    }

    @Test
    void twoDaysInARowNeverHaveTheSameFood() {
        Random ids = new Random(1);
        for (int animal = 0; animal < 200; animal++) {
            long most = ids.nextLong();
            long least = ids.nextLong();
            for (int foods = 2; foods <= FOODS; foods++) {
                for (long day = 0; day < 40; day++) {
                    int today = DailyWish.indexFor(most, least, day, foods, 1);
                    assertTrue(today >= 0 && today < foods, "food " + today);
                    assertNotEquals(today, DailyWish.indexFor(most, least, day + 1, foods, 1));
                }
            }
        }
    }

    @Test
    void aHerdWishesForDifferentFoods() {
        int[] counts = new int[FOODS];
        Random ids = new Random(2);
        for (int animal = 0; animal < 800; animal++) {
            counts[DailyWish.indexFor(ids.nextLong(), ids.nextLong(), 7, FOODS, 1)]++;
        }
        for (int count : counts) {
            assertTrue(count > 60 && count < 145, count + " of 800");
        }
    }

    @Test
    void aboutOneDayInThreeHasAWish() {
        int wishes = 0;
        for (long day = 0; day < 3_000; day++) {
            wishes += DailyWish.indexFor(8, 9, day, FOODS, 3) == DailyWish.NONE ? 0 : 1;
        }
        assertTrue(wishes > 850 && wishes < 1_150, wishes + " of 3000 days");
    }

    @Test
    void anAnimalWithNoFoodHasNoWish() {
        assertEquals(DailyWish.NONE, DailyWish.indexFor(1, 2, 3, 0, 1));
    }
}
```

**Decisions**

- **G5-a. In or out, and is the wish shown at once?** Recommended: in, shown in the hover box to everybody. A hidden wish would be a guessing game with 8 meats.

---

## G6. The search that goes on where it stopped

**What the player sees.** In a crowded or walled pen an animal finds its shade or its nest place after a few tries, also when the nearest 8 spots are bad.

**Why it beats the plan.** The nest search (audit 813) looks at 8 spots, then waits 1,200 ticks and starts from nothing. If the 8 are bad, the next 8 may be the same. This cursor sorts the candidates once, tries a few, and the next try goes on behind them. Work per try has a fixed limit, and no spot is asked twice. The bed keeps its own rule: it looks once per sleep window (D738).

**Rows:** CA89, CA172, CA187.

| User | Candidates | Looks | Paths | Short wait | Long wait | Kept |
| --- | --- | --- | --- | --- | --- | --- |
| Shade and sun (G4) | 16 within 16 blocks | 4 | 1 | 40 | 1,200 | 200 |
| Nest (F2.22) | 32 within 24 blocks | 8 | 1 | 1,200 (audit 813: at most 9 spots in 1,200 ticks) | 1,200 | 6,000 |
| Ambush place (F2.19) | 16 in front of the prey | 4 | 1 | 20 | 200 | 60 |

Start values: 160 to 200 ticks and "30 to 50 between tries" are CA187's; the rest are guesses. The caller also calls `clear()` when the animal is more than 4 blocks from where it collected (CA187).

**State.** One object per animal and kind of place, server only, not saved.

**Cost at 100 animals.** With all 100 searching for shade at noon: 100 × 1 path per 40 ticks = 2.5 per tick, inside the budget of 4 (`ai.path_budget_per_tick`). A path that the budget refuses is no answer: the caller must then return without `next`, so it asks `SearchControl` first.

**Called from:** `checkExtraStartConditions` of each of these behaviours: `isDue`, then `needsPlaces` and `fill`, then `next`.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/SpotCursor.java
package net.dumbcode.projectnublar.entity.dinosaur.ai;

import java.util.function.LongPredicate;

/**
 * A search for a place that goes on where it stopped. The caller collects the possible places once,
 * the best first. Each try then looks at a few of them and asks for even fewer paths, and the next
 * try goes on behind the last one. So a hard search costs the same per try as an easy one, and no
 * place is tried twice.
 *
 * <p>A place is a packed block position ({@code BlockPos.asLong}). One object belongs to one animal
 * and one kind of place. The server thread only.
 */
public final class SpotCursor {
    /** The result of {@link #next} when this try found no place. No block has this position. */
    public static final long NOT_FOUND = Long.MAX_VALUE;

    private final int looksPerTry;
    private final int pathsPerTry;
    private final int shortWaitTicks;
    private final int longWaitTicks;

    private long[] places = new long[0];
    private int count;
    private int index;
    private long nextTryTime = Long.MIN_VALUE;
    private long staleTime = Long.MIN_VALUE;

    /**
     * Makes a search with no places yet.
     *
     * @param looksPerTry the places that one try looks at, 1 or more
     * @param pathsPerTry the paths that one try asks for, 1 or more
     * @param shortWaitTicks the wait after a try while places are left
     * @param longWaitTicks the wait after the last place
     */
    public SpotCursor(int looksPerTry, int pathsPerTry, int shortWaitTicks, int longWaitTicks) {
        if (looksPerTry < 1 || pathsPerTry < 1) {
            throw new IllegalArgumentException("a try looks at one place or more");
        }
        this.looksPerTry = looksPerTry;
        this.pathsPerTry = pathsPerTry;
        this.shortWaitTicks = shortWaitTicks;
        this.longWaitTicks = longWaitTicks;
    }

    /** Returns whether the next try may run now. */
    public boolean isDue(long gameTime) {
        return gameTime >= this.nextTryTime;
    }

    /** Returns whether the caller has to collect the places again before the next try. */
    public boolean needsPlaces(long gameTime) {
        return this.index >= this.count || gameTime >= this.staleTime;
    }

    /**
     * Takes new places and starts with the first of them.
     *
     * @param sorted the places, the best first; the cursor keeps this array
     * @param amount how many of them count
     * @param gameTime the time now
     * @param keepTicks after so many ticks the places are too old
     */
    public void fill(long[] sorted, int amount, long gameTime, int keepTicks) {
        this.places = sorted;
        this.count = amount;
        this.index = 0;
        this.staleTime = gameTime + keepTicks;
    }

    /**
     * Makes one try and sets the time of the next one.
     *
     * @param gameTime the time now
     * @param isGood the cheap test of a place: free, dry, not taken
     * @param hasPath the expensive test: a path that reaches the place
     * @return the place, or {@link #NOT_FOUND}
     */
    public long next(long gameTime, LongPredicate isGood, LongPredicate hasPath) {
        int looksLeft = this.looksPerTry;
        int pathsLeft = this.pathsPerTry;
        while (this.index < this.count && looksLeft > 0 && pathsLeft > 0) {
            long place = this.places[this.index++];
            looksLeft--;
            if (!isGood.test(place)) {
                continue;
            }
            pathsLeft--;
            if (hasPath.test(place)) {
                this.nextTryTime = gameTime + this.shortWaitTicks;
                return place;
            }
        }
        boolean isAtTheEnd = this.index >= this.count;
        this.nextTryTime = gameTime + (isAtTheEnd ? this.longWaitTicks : this.shortWaitTicks);
        return NOT_FOUND;
    }

    /** Forgets the places, for example when the animal has moved away from where it looked. */
    public void clear() {
        this.count = 0;
        this.index = 0;
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/entity/dinosaur/ai/SpotCursorTest.java
package net.dumbcode.projectnublar.entity.dinosaur.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;

/** A search over the places 0 to 39, with 8 looks and 2 paths per try. */
class SpotCursorTest {
    private static final int PLACES = 40;

    private static SpotCursor filled() {
        SpotCursor cursor = new SpotCursor(8, 2, 20, 600);
        cursor.fill(LongStream.range(0, PLACES).toArray(), PLACES, 0, 200);
        return cursor;
    }

    @Test
    void theNextTryGoesOnWhereTheLastOneStopped() {
        SpotCursor cursor = filled();
        List<Long> looked = new ArrayList<>();
        for (int tryNumber = 0; tryNumber < 5; tryNumber++) {
            long found =
                    cursor.next(
                            tryNumber * 20L,
                            place -> {
                                looked.add(place);
                                return false;
                            },
                            _ -> true);
            assertEquals(SpotCursor.NOT_FOUND, found);
        }
        assertEquals(LongStream.range(0, PLACES).boxed().toList(), looked);
    }

    @Test
    void oneTryAsksForNoMoreThanItsPaths() {
        SpotCursor cursor = filled();
        List<Long> paths = new ArrayList<>();
        cursor.next(
                0,
                _ -> true,
                place -> {
                    paths.add(place);
                    return false;
                });
        assertEquals(List.of(0L, 1L), paths);
        assertEquals(2, cursor.next(20, _ -> true, _ -> true));
    }

    @Test
    void theWaitIsShortWhilePlacesAreLeftAndLongAtTheEnd() {
        SpotCursor cursor = filled();
        for (int tryNumber = 0; tryNumber < 4; tryNumber++) {
            cursor.next(tryNumber * 20L, _ -> false, _ -> false);
            assertTrue(cursor.isDue(tryNumber * 20L + 20));
        }
        cursor.next(80, _ -> false, _ -> false);
        assertFalse(cursor.isDue(679));
        assertTrue(cursor.isDue(680));
        assertTrue(cursor.needsPlaces(680));
    }

    @Test
    void oldPlacesAreCollectedAgain() {
        SpotCursor cursor = filled();
        assertFalse(cursor.needsPlaces(199));
        assertTrue(cursor.needsPlaces(200));
        cursor.clear();
        assertTrue(cursor.needsPlaces(0));
    }
}
```

**Decisions:** none.

---

## G7. A far hunter plans less often

**What the player sees.** Nothing changes in a chase. A big hunt no longer makes the rest of the park stand still while it waits for paths.

**Why it beats what we have.** `ChaseWalk` uses the library's rule: a new path when the prey is more than 2 blocks from the place of the last plan, at any distance. A Gallimimus at 8.6 blocks per second does that 4 times per second. So one far raptor asks for 4 searches per second, and 20 hunters ask for the whole budget (4 per tick = 80 per second). At 24 blocks a path end that is 6 blocks off changes the first steps by 14 degrees at most.

**Rows:** CA165, CA172, CA258.

**Numbers** (test `aFarHunterPlansAThirdAsOftenAsANearOne`): at 4 blocks 40 plans in 10 s as today, at 24 blocks 14 or fewer. The allowed drift is a quarter of the distance, at least 2 and at most 6 blocks. After a plan it waits 5 ticks, or 20 after one that does not reach the prey.

**State.** One object in `ChaseWalk`, not saved.

**Called from:** `D/ai/behavior/action/ChaseWalk.java`. The library's `tick` keeps the old path when `attemptNewPath` returns false (checked in its bytecode), as it does today for a refused search. Three changes:

1. A field `private final ChasePace pace = new ChasePace();`, and `this.pace.reset();` in `start`.
2. At the top of `attemptNewPath`:

   ```java
   BlockPos goal = walk.getTarget().currentBlockPosition();
   boolean mayWait =
           !hasReached
                   && !this.plansOn
                   && this.path != null
                   && !this.path.isDone()
                   && this.lastTargetPos != null
                   && follows(animal, animal.getTarget());
   if (mayWait
           && this.pace.keepsPath(
                   animal.level().getGameTime(),
                   goal.distSqr(animal.blockPosition()),
                   goal.distSqr(this.lastTargetPos))) {
       return false;
   }
   ```

   After the refused test: `this.pace.notePlan(animal.level().getGameTime(), found != null && found.canReach());`
3. `planOn` (the last 2 blocks of the path) sets the field `plansOn` to true around its call, so the end of a chase stays as sharp as it is now.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/action/ChasePace.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action;

/**
 * How often a hunter plans its way again while its prey runs. Far away a small change of the end of
 * the path does not matter yet, so the hunter waits longer. Near its prey it plans as before. Pure:
 * one object belongs to one walk.
 */
public final class ChasePace {
    /** At this distance and nearer the library's own rule is right: more than 2 blocks of drift. */
    private static final double LEAST_DRIFT_BLOCKS = 2;

    /** A path that ends farther beside the prey than this looks wrong. */
    private static final double MOST_DRIFT_BLOCKS = 6;

    /** The end of the path may be off by this share of the distance: 14 degrees to the side. */
    private static final double DRIFT_SHARE = 0.25;

    /** The least time between two plans, after a plan that reaches the prey. */
    private static final int WAIT_TICKS = 5;

    /** The same after a plan that does not reach it. */
    private static final int FAILED_WAIT_TICKS = 20;

    private long nextPlanTime = Long.MIN_VALUE;

    /**
     * Notes a plan.
     *
     * @param gameTime the time now
     * @param reaches whether the path reaches the prey
     */
    public void notePlan(long gameTime, boolean reaches) {
        this.nextPlanTime = gameTime + (reaches ? WAIT_TICKS : FAILED_WAIT_TICKS);
    }

    /** Forgets the last plan, at the start of a walk. */
    public void reset() {
        this.nextPlanTime = Long.MIN_VALUE;
    }

    /**
     * Returns whether the path that the hunter has is still good enough.
     *
     * @param gameTime the time now
     * @param toPreySqr the square of its distance to the prey now
     * @param driftSqr the square of the way of the prey since the last plan
     */
    public boolean keepsPath(long gameTime, double toPreySqr, double driftSqr) {
        if (gameTime < this.nextPlanTime) {
            return true;
        }
        double drift = allowedDrift(Math.sqrt(toPreySqr));
        return driftSqr <= drift * drift;
    }

    /** Returns how far the prey may move before the hunter plans again, in blocks. */
    static double allowedDrift(double toPreyBlocks) {
        return Math.clamp(toPreyBlocks * DRIFT_SHARE, LEAST_DRIFT_BLOCKS, MOST_DRIFT_BLOCKS);
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/action/ChasePaceTest.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** How often a hunter plans while a Gallimimus runs at 8.6 blocks per second. */
class ChasePaceTest {
    private static final double PREY_STEP = 0.43;
    private static final int TEN_SECONDS = 200;

    /** Counts the plans in ten seconds, with the prey always at the same distance. */
    private static int plansAt(double distance) {
        ChasePace pace = new ChasePace();
        int plans = 0;
        double drift = 0;
        for (int tick = 0; tick < TEN_SECONDS; tick++) {
            drift += PREY_STEP;
            if (!pace.keepsPath(tick, distance * distance, drift * drift)) {
                pace.notePlan(tick, true);
                plans++;
                drift = 0;
            }
        }
        return plans;
    }

    @Test
    void aFarHunterPlansAThirdAsOftenAsANearOne() {
        assertEquals(40, plansAt(4));
        assertTrue(plansAt(24) <= 14, plansAt(24) + " plans at 24 blocks");
    }

    @Test
    void nearThePreyTheOldLimitStays() {
        assertEquals(2, ChasePace.allowedDrift(3));
        assertEquals(4, ChasePace.allowedDrift(16));
        assertEquals(6, ChasePace.allowedDrift(60));
    }

    @Test
    void aFailedPlanWaitsLonger() {
        ChasePace pace = new ChasePace();
        pace.notePlan(100, false);
        assertTrue(pace.keepsPath(119, 9, 400));
        assertFalse(pace.keepsPath(120, 9, 400));
        pace.reset();
        assertFalse(pace.keepsPath(0, 9, 400));
    }
}
```

**GameTest:** the hunts that exist must pass unchanged. A new one counts the searches (`SearchCount`) of a raptor that starts 24 blocks behind a running sheep: fewer than with the pace off, and the same catch.

**Decisions:** none.

---

## G8. Dinosaurs listen to music

**What the player sees.** Put a record in a jukebox beside the pen. Heads turn. Some animals walk up to the fence, stand and listen, and now and then one calls back. After a minute they have heard enough. Later the car radio does the same (F4.3).

**Why it beats the plan.** The plan has no answer to music. The mod makes its animals dance and searches chunks for jukeboxes. Nublar has no dance clip and makes none, and it needs no search: vanilla sends the game event `JUKEBOX_PLAY` every 20 ticks within 10 blocks, and `JUKEBOX_STOP_PLAY` at the end (`JukeboxSongPlayer`).

**Rows:** CA28, CA29, CA30.

**Rules**

- The plain game-event listener of F2.21 hears it. For these two events it writes no noise into the danger memory (D713).
- Only a calm, awake animal with no urgent need. A need, a threat or a journey ends it at once.
- Acts: LOOK (40 ticks), COME (to 5 blocks, by its own path; where the path ends, as at a fence, it stops and listens there), LISTEN with its idle clips, CALL every 300 ticks with the ambient call of F2.18 (clips `speak`, `call` or `calling`).
- In a herd at most 3 members come closer. The others look (the limit of D730 for food).
- It has enough after 1,200 ticks and minds no music for 6,000.

**State.** One `MusicMood` per animal that ever heard music, server only, not saved. The place of the music comes from the event.

**Cost at 100 animals.** One event per second for each jukebox, to the listeners in 10 blocks. No search, no tick work for an animal that hears nothing.

**Called from:** `hear` and `stop` in the listener of F2.21. `next` in one idle behaviour of F2.3.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/social/MusicMood.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

/**
 * What an animal does while it hears music: it looks, comes closer, listens and now and then calls
 * back. After a while it has heard enough and minds the music no more for some time. Pure, one
 * object per animal, not saved.
 */
public final class MusicMood {
    /** What the animal does about the music now. */
    public enum Act {
        /** Nothing: it hears none, or has heard enough. */
        IGNORE,
        /** It turns its head to the music. */
        LOOK,
        /** It walks closer. */
        COME,
        /** It stands and listens. */
        LISTEN,
        /** It calls back, once, and then listens on. */
        CALL
    }

    /** Vanilla tells of a playing jukebox every 20 ticks. After this time it is silent. */
    static final int SILENT_TICKS = 30;

    static final int LOOK_TICKS = 40;

    /** It stops this near to the music, in blocks. */
    static final double NEAR_BLOCKS = 5;

    /** The ticks between two calls. */
    static final int CALL_GAP_TICKS = 300;

    /** After so long it has heard enough. */
    static final int ENOUGH_TICKS = 1_200;

    /** And for so long it minds no music. */
    static final int BORED_TICKS = 6_000;

    private static final long NEVER = Long.MIN_VALUE / 2;

    private long lastHeard = NEVER;
    private long start = NEVER;
    private long lastCall = NEVER;
    private long boredUntil = NEVER;

    /** Notes that music was heard. */
    public void hear(long gameTime) {
        if (gameTime < this.boredUntil) {
            return;
        }
        if (gameTime - this.lastHeard > SILENT_TICKS) {
            this.start = gameTime;
            this.lastCall = gameTime;
        }
        this.lastHeard = gameTime;
    }

    /** Notes that the music stopped. */
    public void stop() {
        this.lastHeard = NEVER;
    }

    /**
     * Returns what the animal does in this tick.
     *
     * @param gameTime the time now
     * @param blocksToMusic its distance to the music
     * @param hasWay whether it can still come nearer; false once its walk ended, as at a fence
     */
    public Act next(long gameTime, double blocksToMusic, boolean hasWay) {
        if (gameTime - this.lastHeard > SILENT_TICKS) {
            return Act.IGNORE;
        }
        long heardFor = gameTime - this.start;
        if (heardFor >= ENOUGH_TICKS) {
            this.boredUntil = gameTime + BORED_TICKS;
            this.lastHeard = NEVER;
            return Act.IGNORE;
        }
        if (heardFor < LOOK_TICKS) {
            return Act.LOOK;
        }
        if (blocksToMusic > NEAR_BLOCKS && hasWay) {
            return Act.COME;
        }
        if (gameTime - this.lastCall >= CALL_GAP_TICKS) {
            this.lastCall = gameTime;
            return Act.CALL;
        }
        return Act.LISTEN;
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/social/MusicMoodTest.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.MusicMood.Act;
import org.junit.jupiter.api.Test;

/** An animal beside a jukebox that tells of itself every 20 ticks, as vanilla's does. */
class MusicMoodTest {
    private static final long START = 50_000;

    /** Plays from the start for some ticks and returns the act of the last one. */
    private static Act actAfter(MusicMood mood, int ticks, double blocks) {
        Act act = Act.IGNORE;
        for (int tick = 0; tick <= ticks; tick++) {
            if (tick % 20 == 0) {
                mood.hear(START + tick);
            }
            act = mood.next(START + tick, blocks, true);
        }
        return act;
    }

    @Test
    void itLooksThenComesThenListens() {
        assertEquals(Act.LOOK, actAfter(new MusicMood(), 10, 9));
        assertEquals(Act.COME, actAfter(new MusicMood(), 60, 9));
        assertEquals(Act.LISTEN, actAfter(new MusicMood(), 60, 4));
    }

    @Test
    void anAnimalStoppedByAFenceListensThere() {
        MusicMood mood = new MusicMood();
        actAfter(mood, 60, 9);
        assertEquals(Act.LISTEN, mood.next(START + 61, 9, false));
    }

    @Test
    void itCallsBackOnceInEachGap() {
        MusicMood mood = new MusicMood();
        assertEquals(Act.CALL, actAfter(mood, MusicMood.CALL_GAP_TICKS, 4));
        assertEquals(Act.LISTEN, mood.next(START + MusicMood.CALL_GAP_TICKS + 1, 4, true));
    }

    @Test
    void silenceEndsIt() {
        MusicMood mood = new MusicMood();
        mood.hear(START);
        assertEquals(Act.LOOK, mood.next(START + MusicMood.SILENT_TICKS, 4, true));
        assertEquals(Act.IGNORE, mood.next(START + MusicMood.SILENT_TICKS + 1, 4, true));
        mood.hear(START + 100);
        mood.stop();
        assertEquals(Act.IGNORE, mood.next(START + 101, 4, true));
    }

    @Test
    void itHasEnoughAfterAMinuteAndComesBackLater() {
        MusicMood mood = new MusicMood();
        assertEquals(Act.IGNORE, actAfter(mood, MusicMood.ENOUGH_TICKS, 4));
        long bored = START + MusicMood.ENOUGH_TICKS + 20;
        mood.hear(bored);
        assertEquals(Act.IGNORE, mood.next(bored, 4, true));
        long later = bored + MusicMood.BORED_TICKS;
        mood.hear(later);
        assertEquals(Act.LOOK, mood.next(later, 4, true));
    }

    @Test
    void anAnimalThatHeardNothingDoesNothing() {
        assertEquals(Act.IGNORE, new MusicMood().next(0, 4, true));
    }
}
```

**Decisions**

- **G8-a. In or out?** Recommended: in, as described. It is small, vanilla parrots do the like, and it needs no art.

---

## Two notes for texts that are already in the plan

**The roar needs one search, not 48 (F2.21, audit 115; rows CA32, CA54, CA404).** The plan searches a box of 60 × 20 × 60 every 5 ticks. The T. rex clip `roar` lasts 12.06 s = 241 ticks, `roar_2` 3.92 s.
- One search when the sound starts. Each mob found gets "afraid of this roar until": end of the loud part + 30 ticks. It flees on its own from then on.
- One second search at half of the clip, only for `roar`, for mobs that walked in.
- The player sees the same.

**Crumbs of the real food (F2.14; rows CA38, CA152).** The plan has "plant bits" and blood drips. Vanilla's item particle (`ItemParticleOption` with `ParticleTypes.ITEM`) shows bits of the item that is eaten: beef, wheat or an apple.
- On the bite marker of the eat clip: 6 for a small and 12 for a large animal, from the mouth point (D339), spread 0.18 × 0.14 × 0.18 blocks × size.
- Made on the client from the marker and the synced food item, so it sends nothing more. Off with the particle setting "Minimal".
- Grass and leaves that are no item keep the plant bits of the plan.

## All decisions for the lead

| | Question | Recommended |
| --- | --- | --- |
| G1-a | How fast is the Triceratops charge? Its run (4.0) is slower than a walking player (4.3) | 1.6 × its run = 6.4 blocks per second |
| G3-a | May raiders take eggs that players placed? | Yes, outside an Incubator |
| G3-b | Which species raid eggs? | Gallimimus, Velociraptor, Dilophosaurus |
| G4-a | Does missing shade cost anything? | No in Beta, only a look |
| G5-a | A daily food wish, shown in the hover box? | Yes, double value once per wish |
| G8-a | Do dinosaurs react to music? | Yes, look, come and call; no dance |
