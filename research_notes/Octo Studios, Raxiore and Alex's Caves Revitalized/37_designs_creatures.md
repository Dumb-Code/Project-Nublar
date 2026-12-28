# Designs: creatures and AI (G1 to G8)

Source: `08_acr_creatures_ai.md` (Alex's Caves Revitalized). Ledger: `27_ledger_acr_creatures.md`.

- `J/` = `common/src/main/java/net/dumbcode/projectnublar/`. `D/` = `J/entity/dinosaur/`. "Backlog" = `docs/plan/engineering-backlog.md`.
- **Checked:** all Java blocks were compiled and their tests run in a scratch copy of the mod. Nothing was run in the game. All start values need a playtest.
- **Not here:** turning feel, tail motion and bite timing (other agents).
- No design needs a new clip, a new texture or a new library.
- **Ideas in no package:** G3, G4, G5 and G8. Their open faults stand under each heading.

| | What the player gets | Package |
| --- | --- | --- |
| G1 | A Triceratops charge that you can beat with a step aside or a wall | F2.21, F2.7 |
| G2 | A raptor leap that lands when its clip lands | F2.19 |
| G3 | Egg raiders | Idea (near F2.13, F2.22) |
| G4 | Morning sun and noon shade | Idea (near F2.12, F2.3) |
| G5 | "Today it fancies chicken" | Idea (near F2.23, R03) |
| G6 | Animals find a nest place or an ambush also in a crowded pen | F2.22, F2.19 |
| G7 | Far hunters ask for less than half of the path searches | F2.19 |
| G8 | Dinosaurs listen to music | Idea (near F2.18, F2.21, F4.3) |

---

## G1. The Triceratops charge

**What the player sees.** It roars, turns to you, lowers its head (`ramwindup`, 2 s) and runs. For most of the wind-up it still follows you. In the last 0.4 s its heading locks. Now a step aside works, as late as 4 blocks before the horns, at a walk. It hurts you when its horns touch you, and only then: beside its frill or behind a wall you are safe. If it misses, it thunders past, runs on for at most 10 blocks, brakes and turns. If you stand in front of a wall and step aside, it hits the wall and stands dazed for 2 s.

Sometimes it only bluffs (D528): it runs at you, stops short and roars again. A bluff hurts nobody and breaks nothing.

**What the plan has, and what is new.** The plan (F2.21, backlog lines 8045 and 8046) has the 6-block start, the 2 degrees per tick, the hit at the touch of the horns (D992), the overshoot, the bluff and the daze. New here:

1. **No path search in the run.** The plan refreshes the path every 4 to 8 ticks for 7 to 9 s. That is 17 to 45 searches in a full run, and fewer in a short one. With 2 degrees per tick the animal cannot follow most of those paths. Here the run follows its heading: 0 searches.
2. **A clear wall test.** Two moves in a row that touch a block and get less than 20 % of the wanted way ahead. A shoulder that brushes a tree does not daze it.
3. **The charge is a move operation**, like the reverse and the jump that are built. So herd steering, path walking and the stuck ladder stay out of the way with no new flags.

**The speed (lead, 2026-12-28): 6.4 blocks per second.** The Triceratops runs 4.0 (`species/triceratops.json:83`). A player walks 4.3 and sprints 5.6 (D969). A charge at the plain run never reaches a player who just walks away.

**Rows:** CA95, CA98 to CA104, CA112, CA118, CA302.

**The horns.** The plan lets the bake make a contact box round the horns for the ram (backlog line 5289). `HornBox` is that box, and it turns with the animal. Measured on the in-game model in the clip `ram`, over all ticks, for an adult, in blocks from the middle of its feet:

| | Horns | For comparison |
| --- | --- | --- |
| Ahead | 2.04 to 3.85 | the movement box ends at 0.73, `nose_reach` in the rest pose is 3.46 |
| To each side | 0.57 | the frill reaches 1.26 |
| Height | 0.55 to 2.32 | the frill reaches 3.51 |

Until the bake exists these five numbers are the start values. Each tick of the run tests the way of this box since the last tick. The movement box stops at a wall, but the horns are drawn up to 3 blocks through it. So a line from the chest to the touched body must be free of solid blocks, or there is no hit.

**State**

| Value | Kind |
| --- | --- |
| The run: phase, heading, speed, way, start, the last seen place of the target, the struck bodies by UUID (`ChargeMove.Saved`) | Server only. Saved while it runs, brakes or stands dazed, so no body is hit twice after a reload (D992) |
| An animal that aims or winds up | Not saved. It has struck nobody and starts anew |
| Charge cooldown (game time of its end) | Saved with the attack cooldowns of F2.7 |
| Clip | The synced pose state of F2.5: clip, start tick and loop flag, set at each change of the phase |

| Phase | Clip |
| --- | --- |
| WARN | `ramwindup`, 40 ticks |
| RUN | `ram` as a loop: it lasts 0.958 s and the run up to 8 s. A bluff loops the run clip |
| STUN | `headshake`. It lasts 60 ticks and the daze 40, so it blends out at tick 40 |

After a reload the run goes on, but with no target: it runs straight to the place where it saw the target last, and past it.

**Steps per tick:** `ChargeMove.motion` notes where the target is while the animal sees it, and asks if the ground ahead is safe. `ChargeRun.tick` gives phase, wanted heading and speed. The body turns by its own eased turn (`Dinosaur.setYRot`), and the run and the horns take the heading that the body has then. So the drawn animal, its move and its hit all point the same way. `Dinosaur.travel` moves the body. `ChargeMove.afterMove` hits what the horns touched and gives the real move to `ChargeRun.afterMove`.

**Safe ground** (`ChargeWay`): three lines, before each front foot and the middle, as far as one more tick and the braking go (2.4 blocks at full speed). Fire, lava, powder snow, a fence with power and a drop deeper than the animal's own limit (`getMaxFallDistance`, 3 to 6 blocks) make it brake. A drop of 2 blocks, a dead fence and a wall do not. Unloaded land ahead makes it brake too.

| Config key (`ai.charge.*`) | Start | Source |
| --- | --- | --- |
| `speed_factor` | 1.6 (6.4 blocks per second) | lead, 2026-12-28. A bluff uses it too (start value) |
| `steer_deg_per_tick` | 2 | plan, audit 143 |
| cone | 45 degrees | CA99 |
| no steer inside | 3 blocks before the tips of the horns | lead, 2026-12-28. A player who walks aside when the horns are 4 blocks away is missed by about 1 block (calculated) |
| aim | 15 degrees or 15 ticks | plan |
| heading lock | 8 ticks before the run | guess |
| `longest_run_ticks` | 160 | plan (7 to 9 s) |
| `overshoot_blocks` | 10, and the braking after it | plan, audit 234. A run that has passed its target never turns to it again |
| wall | 2 moves below 20 % | CA102 |
| `stun_ticks` | 40 | plan, audit 767 |
| cooldown | 400 ticks | CA103 |
| bluff | the horns stop `attack_reach` + 2 blocks before the target | plan, D528 |

**Cost at 100 animals.** Only a charging animal costs anything: per tick one look ahead (90 block reads on flat ground, counted in a test), one line of sight, one entity search in the box of the horns, and one block line per body in it. The gain against the path searches is not measured.

**Where it is called**

- `MoveOperation`: add `CHARGE`. `BodyOperations.isOpen`: `case REVERSE, CHARGE, POUNCE -> true`.
- `Dinosaur.setCharging` becomes public, and `ChargeFlag` goes (its own comment says so). The six calls `ChargeFlag.setForTest(x, true)` in `LeafBreakGameTests` become `x.setCharging(true)`, and its import goes. `BodyBreaks` then breaks logs, and `BodyFit` and `BlockFilter` read `isCharging()` as they do now. A bluff never sets it.
- Stamina: a move operation gives no forward input, so today it would cost none. `HerdMoveControl.isSelfPropelled` gets this at its top, for the charge and for the leap of G2:

```diff
     public boolean isSelfPropelled() {
+        MoveOperation owner = moveOperation();
+        if (owner == MoveOperation.CHARGE || owner == MoveOperation.POUNCE) {
+            Vec3 moved = this.mob.getDeltaMovement();
+            return GroundSpeed.moving(moved.x, moved.z);
+        }
         boolean intends = this.mob.getNavigation().isInProgress() || hasWanted() || isSteering()
```

- The Triceratops attack behaviour of F2.21 calls `ChargeMove.tryStart(animal, target, spec)` when the target is 6 blocks or more away and in sight. It keeps running while `phase()` is not `DONE` (own `shouldKeepRunning`, `noTimeout`). Its `stop` calls `cancel()`. With a null answer, as under a strong slowness effect, it picks another attack.
- `Spec.bluffStopBlocks` is 0 for the ram and `attack_reach` + 2 for a bluff. A bluff has no wind-up: the warning display ran before it.
- `Strike` is the attack of F2.7 with the ram's damage and push. It spares the herd and the young (audit 198). A shield that stops the hit counts as a hit: the body is noted first.
- The run-up for CO6 (`36_designs_combat.md`): `Strike.hit` gets the charge. `runStart()` is where the run began, `blocksRun()` the way really run, `speed()` and `topSpeed()` the speed at the touch and the full speed of this charge.
- Save (F2.21), with the running charge in one field of the animal. On the first server tick after the load it calls `ChargeMove.resume`:

```text
save:  output.storeNullable("charge", ChargeMove.Saved.CODEC, charge == null ? null : charge.saved());
load:  this.savedCharge = input.read("charge", ChargeMove.Saved.CODEC).orElse(null);
```

- What takes the body away ends the charge with `stop(animal)`: the tranquilizer sleep (C2, `33_designs_systems.md`) and death. A sleeper runs no control tick, so the charge would go on when it wakes.
- R05: the second press of the attack key calls `cancel()`.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/social/ChargeRun.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.StringRepresentable;

/**
 * The course of one charge or bluff, from the first look at the target to the end of the run. It
 * knows no level and no entity: the caller gives it the way to the target and what the last move
 * did, and reads the heading and the speed of the next move. One object is one charge.
 *
 * <p>The run searches no path. It follows its heading, which it bends a little toward a target that
 * is still in front of it. So a step aside in the last moment beats the charge. Angles are in
 * degrees, 0 is south and 90 is west, as for {@code Entity.getYRot}. Distances are in blocks.
 */
public final class ChargeRun {
    /** What the animal does now. */
    public enum Phase implements StringRepresentable {
        /** It stands and turns to the target. */
        AIM("aim"),
        /** It stands and lowers its head. It still follows the target, until its heading locks. */
        WARN("warn"),
        /** It runs. */
        RUN("run"),
        /** It slows down: it missed, it bluffed, the way is not safe, or it was called off. */
        BRAKE("brake"),
        /** It ran into a wall and stands dazed. */
        STUN("stun"),
        /** The charge is over. */
        DONE("done");

        private final String id;

        Phase(String id) {
            this.id = id;
        }

        @Override
        public String getSerializedName() {
            return this.id;
        }
    }

    /**
     * The values of one charge, for one animal at its present size.
     *
     * @param topSpeed the speed of the run, in blocks per tick
     * @param rampTicks the ticks from standing to that speed, 1 or more
     * @param brakeTicks the ticks from that speed to standing, 1 or more
     * @param longestRunTicks the ticks after which a run ends
     * @param steerDegrees the most that a run bends in one tick
     * @param overshootBlocks how far it runs on after it has passed the target
     * @param stunTicks how long a run into a wall dazes it
     * @param noseBlocks how far the tips of the horns are in front of its middle
     * @param bluffStopBlocks 0 for a charge; for a bluff, how far before the target its horns stop
     */
    public record Rules(
            double topSpeed,
            int rampTicks,
            int brakeTicks,
            int longestRunTicks,
            double steerDegrees,
            double overshootBlocks,
            int stunTicks,
            double noseBlocks,
            double bluffStopBlocks) {
        /**
         * Checks the values.
         *
         * @throws IllegalArgumentException if the speed is not above 0 or a time is below 1 tick
         */
        public Rules {
            if (!(topSpeed > 0) || rampTicks < 1 || brakeTicks < 1) {
                throw new IllegalArgumentException(
                        "no charge: " + topSpeed + ", " + rampTicks + ", " + brakeTicks);
            }
        }

        /** Returns whether the animal only bluffs: it gives no warning and stops short. */
        public boolean isBluff() {
            return this.bluffStopBlocks > 0;
        }
    }

    /**
     * How far a charge has come, for the save.
     *
     * @param phase what the animal does
     * @param phaseTicks since when, in ticks
     * @param heading where the body points, in degrees
     * @param speed its speed, in blocks per tick
     * @param blocksRun how far it has run, with no braking
     * @param isMissed whether it has passed the target
     * @param blocksPast how far it has run since then
     */
    public record State(
            Phase phase,
            int phaseTicks,
            double heading,
            double speed,
            double blocksRun,
            boolean isMissed,
            double blocksPast) {
        /** The form in a save. */
        public static final Codec<State> CODEC =
                RecordCodecBuilder.create(
                        instance ->
                                instance.group(
                                                StringRepresentable.fromEnum(Phase::values)
                                                        .fieldOf("phase")
                                                        .forGetter(State::phase),
                                                Codec.INT
                                                        .fieldOf("phase_ticks")
                                                        .forGetter(State::phaseTicks),
                                                Codec.DOUBLE
                                                        .fieldOf("heading")
                                                        .forGetter(State::heading),
                                                Codec.DOUBLE
                                                        .fieldOf("speed")
                                                        .forGetter(State::speed),
                                                Codec.DOUBLE
                                                        .fieldOf("blocks_run")
                                                        .forGetter(State::blocksRun),
                                                Codec.BOOL
                                                        .fieldOf("missed")
                                                        .forGetter(State::isMissed),
                                                Codec.DOUBLE
                                                        .fieldOf("blocks_past")
                                                        .forGetter(State::blocksPast))
                                        .apply(instance, State::new));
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

    private static final double FULL_TURN = 360;
    private static final double HALF_TURN = 180;

    private final Rules rules;
    private Phase phase = Phase.AIM;
    private int phaseTicks;
    private double heading;
    private double wantedHeading;
    private double speed;
    private double blocksRun;
    private boolean isMissed;
    private double blocksPast;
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
        this.wantedHeading = bodyDegrees;
    }

    /**
     * Goes on with a charge from a save.
     *
     * @param rules the values
     * @param state how far it had come
     */
    public ChargeRun(Rules rules, State state) {
        this(rules, state.heading());
        this.phase = state.phase();
        this.phaseTicks = state.phaseTicks();
        this.speed = state.speed();
        this.blocksRun = state.blocksRun();
        this.isMissed = state.isMissed();
        this.blocksPast = state.blocksPast();
    }

    /** Returns how far the charge has come, for the save. */
    public State state() {
        return new State(
                this.phase,
                this.phaseTicks,
                this.heading,
                this.speed,
                this.blocksRun,
                this.isMissed,
                this.blocksPast);
    }

    /**
     * Goes on by one tick. Call it before the move of the tick, then turn the body toward {@link
     * #wantedDegrees} and tell {@link #turnedTo} where it points.
     *
     * @param toTargetX the way from the animal to the target along x
     * @param toTargetZ the way from the animal to the target along z
     * @param isWaySafe whether the ground ahead holds the animal and has no danger
     * @return the phase of this tick
     */
    public Phase tick(double toTargetX, double toTargetZ, boolean isWaySafe) {
        this.phaseTicks++;
        this.wantedHeading = this.heading;
        switch (this.phase) {
            case AIM -> this.aim(degreesTo(toTargetX, toTargetZ));
            case WARN -> this.warn(degreesTo(toTargetX, toTargetZ));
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

    /** Returns where the body has to turn in this tick, in degrees. */
    public double wantedDegrees() {
        return this.wantedHeading;
    }

    /**
     * Takes the direction in which the body really points after its turn of this tick. The move and
     * the horns follow this one, so what a player sees is what hits.
     */
    public void turnedTo(double degrees) {
        this.heading = degrees;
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
        this.blocksRun += Math.max(0, ahead);
        boolean isStopped = touchedBlock && ahead < this.speed * STOPPED_SHARE;
        this.stoppedMoves = isStopped ? this.stoppedMoves + 1 : 0;
        if (this.stoppedMoves >= WALL_MOVES) {
            this.speed = 0;
            this.enter(this.rules.isBluff() ? Phase.DONE : Phase.STUN);
        }
    }

    /** Calls the charge off: a run brakes, and an animal that still stands does nothing more. */
    public void cancel() {
        if (this.phase == Phase.RUN) {
            this.enter(Phase.BRAKE);
        } else if (this.phase == Phase.AIM || this.phase == Phase.WARN) {
            this.enter(Phase.DONE);
        }
    }

    /** Ends the charge now, with no braking. */
    public void end() {
        this.speed = 0;
        this.enter(Phase.DONE);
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

    /** Returns the full speed of this charge, in blocks per tick. */
    public double topSpeed() {
        return this.rules.topSpeed();
    }

    /** Returns how far the animal has really run in this charge, in blocks, with no braking. */
    public double blocksRun() {
        return this.blocksRun;
    }

    /** Returns the part of a step of one block along the heading that goes along x. */
    public double directionX() {
        return -Math.sin(Math.toRadians(this.heading));
    }

    /** Returns the part of a step of one block along the heading that goes along z. */
    public double directionZ() {
        return Math.cos(Math.toRadians(this.heading));
    }

    /** Returns how far the animal still goes when it runs one more tick and then brakes. */
    public double stoppingBlocks() {
        double next = this.nextSpeed();
        double lostPerTick = this.rules.topSpeed() / this.rules.brakeTicks();
        return next + next * next / (2 * lostPerTick);
    }

    private double nextSpeed() {
        double gain = this.rules.topSpeed() / this.rules.rampTicks();
        return Math.min(this.rules.topSpeed(), this.speed + gain);
    }

    private void aim(double target) {
        boolean isAimed = Math.abs(offset(this.heading, target)) <= AIMED_DEGREES;
        if (isAimed || this.phaseTicks > LONGEST_AIM_TICKS) {
            this.enter(this.rules.isBluff() ? Phase.RUN : Phase.WARN);
        }
        this.wantedHeading = target;
    }

    private void warn(double target) {
        if (this.phaseTicks <= WARN_TICKS - LOCK_TICKS) {
            this.wantedHeading = target;
        }
        if (this.phaseTicks >= WARN_TICKS) {
            this.enter(Phase.RUN);
        }
    }

    private void run(double toTargetX, double toTargetZ, boolean isWaySafe) {
        double ahead = toTargetX * this.directionX() + toTargetZ * this.directionZ();
        // A run that has passed its target never turns to it again.
        this.isMissed |= ahead <= 0;
        if (this.isMissed) {
            this.blocksPast += this.speed;
        }
        double hornsToTarget = ahead - this.rules.noseBlocks();
        boolean isBluffOver =
                this.rules.isBluff()
                        && hornsToTarget - this.rules.bluffStopBlocks() < this.stoppingBlocks();
        if (!isWaySafe
                || isBluffOver
                || this.phaseTicks > this.rules.longestRunTicks()
                || this.blocksPast > this.rules.overshootBlocks()) {
            this.enter(Phase.BRAKE);
            this.brake();
            return;
        }
        double side = offset(this.heading, degreesTo(toTargetX, toTargetZ));
        if (!this.isMissed && hornsToTarget > STRAIGHT_BLOCKS && Math.abs(side) <= CONE_DEGREES) {
            this.wantedHeading = this.heading + limit(side, this.rules.steerDegrees());
        }
        this.speed = this.nextSpeed();
    }

    private void brake() {
        this.speed -= this.rules.topSpeed() / this.rules.brakeTicks();
        if (this.speed <= 0) {
            this.end();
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.ChargeRun.Phase;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.ChargeRun.Rules;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.ChargeRun.State;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** One charge along south (z), with a target that the test moves. */
class ChargeRunTest {
    private static final double TOP_SPEED = 0.32;
    private static final double STEER = 2;
    private static final double TURN = 10;
    private static final double EXACT = 1.0E-9;
    private static final HornBox HORNS = new HornBox(2.04, 3.85, 0.57, 0.55, 2.32);
    private static final double NOSE = HORNS.front();
    private static final double BLUFF_STOP = 5;
    private static final double WALK_STEP = 0.216;
    private static final Rules RULES = rules(0);
    private static final Rules BLUFF = rules(BLUFF_STOP);

    private static Rules rules(double bluffStop) {
        return new Rules(TOP_SPEED, 20, 13, 160, STEER, 10, 40, NOSE, bluffStop);
    }

    /** One tick of an animal that turns by at most {@link #TURN} degrees. */
    private static Phase step(ChargeRun charge, double x, double z, boolean isWaySafe) {
        Phase phase = charge.tick(x, z, isWaySafe);
        double turn = charge.wantedDegrees() - charge.headingDegrees();
        charge.turnedTo(charge.headingDegrees() + Math.clamp(turn, -TURN, TURN));
        return phase;
    }

    /** Aims and warns at a target straight ahead, and stops at the first tick of the run. */
    private static ChargeRun running(Rules rules) {
        ChargeRun charge = new ChargeRun(rules, 0);
        for (int tick = 0; charge.phase() != Phase.RUN; tick++) {
            assertTrue(tick < 100, "the run starts");
            step(charge, 0, 12, true);
        }
        return charge;
    }

    /** An animal on open ground: where it is, and how its horns meet a player. */
    private static final class Runner {
        private final ChargeRun charge;
        private Vec3 place = Vec3.ZERO;
        private boolean isHit;

        Runner(ChargeRun charge) {
            this.charge = charge;
        }

        void goAt(Vec3 player) {
            Vec3 way = player.subtract(this.place);
            Phase phase = step(this.charge, way.x, way.z, true);
            Vec3 direction =
                    new Vec3(this.charge.directionX(), 0, this.charge.directionZ());
            Vec3 before = this.place;
            this.place = before.add(direction.scale(this.charge.speed()));
            AABB body = new AABB(player, player).inflate(0.3, 0, 0.3).expandTowards(0, 1.8, 0);
            this.isHit |=
                    phase == Phase.RUN && HORNS.touches(body, before, this.place, direction);
            Vec3 moved = this.place.subtract(before);
            this.charge.afterMove(moved.x, moved.z, false);
        }
    }

    @Test
    void theWarningLastsAsLongAsItsClipAndABluffHasNone() {
        ChargeRun charge = new ChargeRun(RULES, 0);
        int ticks = 0;
        while (charge.phase() != Phase.RUN) {
            step(charge, 0, 12, true);
            ticks++;
        }
        assertEquals(1 + ChargeRun.WARN_TICKS, ticks);
        assertEquals(Phase.RUN, step(new ChargeRun(BLUFF, 0), 0, 12, true));
    }

    @Test
    void itTurnsToATargetBehindItForFifteenTicksAtMost() {
        ChargeRun charge = new ChargeRun(RULES, 0);
        for (int tick = 0; tick < 6; tick++) {
            assertEquals(Phase.AIM, step(charge, -12, 0, true));
        }
        assertEquals(60, charge.headingDegrees(), EXACT);
        ChargeRun stuck = new ChargeRun(RULES, 0);
        for (int tick = 0; tick < ChargeRun.LONGEST_AIM_TICKS; tick++) {
            // Something holds the body: it never turns.
            assertEquals(Phase.AIM, stuck.tick(-12, 0, true));
        }
        assertEquals(Phase.WARN, stuck.tick(-12, 0, true));
    }

    @Test
    void aTargetThatMovesAfterTheLockIsNotFollowed() {
        ChargeRun charge = new ChargeRun(RULES, 0);
        for (int tick = 0; tick < 1 + ChargeRun.WARN_TICKS - ChargeRun.LOCK_TICKS; tick++) {
            step(charge, 0, 12, true);
        }
        for (int tick = 0; tick < ChargeRun.LOCK_TICKS; tick++) {
            step(charge, 12, 0, true);
        }
        assertEquals(Phase.RUN, charge.phase());
        assertEquals(0, charge.headingDegrees(), EXACT);
    }

    @Test
    void aRunBendsByItsLimitAndNotTowardATargetAtItsSide() {
        ChargeRun charge = running(RULES);
        step(charge, -5, 10, true);
        assertEquals(STEER, charge.headingDegrees(), EXACT);
        step(charge, -10, 1, true);
        assertEquals(STEER, charge.headingDegrees(), EXACT);
    }

    @Test
    void withTheHornsNearTheTargetTheRunIsStraight() {
        ChargeRun charge = running(RULES);
        step(charge, -1, NOSE + 2.9, true);
        assertEquals(0, charge.headingDegrees(), EXACT);
        step(charge, -1, NOSE + 3.1, true);
        assertTrue(charge.headingDegrees() > 0);
    }

    @Test
    void aPlayerWhoWalksAsideFourBlocksBeforeTheHornsIsMissedAndOneWhoStandsIsHit() {
        Runner atWalker = new Runner(running(RULES));
        Runner atStander = new Runner(running(RULES));
        Vec3 stander = new Vec3(0, 0, 25);
        Vec3 walker = stander;
        for (int tick = 0; tick < 160; tick++) {
            if (walker.z - atWalker.place.z - NOSE < 4) {
                walker = new Vec3(Math.max(-3, walker.x - WALK_STEP), 0, walker.z);
            }
            atWalker.goAt(walker);
            atStander.goAt(stander);
        }
        assertTrue(atWalker.place.z > walker.z, "it runs past the player");
        assertFalse(atWalker.isHit);
        assertTrue(atStander.isHit);
    }

    @Test
    void aMissedRunEndsTenBlocksPastThePlaceAndItsBraking() {
        Runner runner = new Runner(running(RULES));
        double missedAt = 12;
        while (runner.charge.phase() != Phase.DONE) {
            // The player steps aside before the animal, and is before it again after the miss. That
            // starts no second try.
            boolean isPast = runner.place.z > missedAt + 1;
            double aside = runner.place.z < missedAt - 2 ? 0 : 3;
            runner.goAt(new Vec3(aside, 0, isPast ? runner.place.z + 8 : missedAt));
        }
        double past = runner.place.z - missedAt;
        assertTrue(past > 10 && past < 13, past + " blocks past the player");
        double braking = runner.place.z - runner.charge.blocksRun();
        assertTrue(braking > 1 && braking < 3, "all but the braking counts as run: " + braking);
    }

    @Test
    void aWallDazesAndABrushedTreeDoesNot() {
        ChargeRun charge = running(RULES);
        for (int tick = 0; tick < 20; tick++) {
            step(charge, 0, 12, true);
            charge.afterMove(0, charge.speed(), false);
        }
        charge.afterMove(0, 0, true);
        charge.afterMove(0, charge.speed() * 0.8, true);
        charge.afterMove(0, 0, true);
        assertEquals(Phase.RUN, charge.phase());
        charge.afterMove(0, 0, true);
        assertEquals(Phase.STUN, charge.phase());
        for (int tick = 0; tick < 39; tick++) {
            assertEquals(Phase.STUN, step(charge, 0, 12, true));
        }
        assertEquals(Phase.DONE, step(charge, 0, 12, true));
    }

    @Test
    void aBluffStopsShortOfThePlayer() {
        Runner runner = new Runner(running(BLUFF));
        Vec3 player = new Vec3(0, 0, 20);
        while (runner.charge.phase() != Phase.DONE) {
            runner.goAt(player);
        }
        double gap = player.z - runner.place.z - NOSE;
        assertTrue(gap >= BLUFF_STOP && gap < BLUFF_STOP + 1, "it stops " + gap + " before");
        assertFalse(runner.isHit);
    }

    @Test
    void anUnsafeWayBrakesAtOnceAndStopsWithinWhatItLookedAt() {
        ChargeRun charge = running(RULES);
        for (int tick = 0; tick < 40; tick++) {
            step(charge, 0, 60, true);
        }
        double looked = charge.stoppingBlocks();
        // It was still safe in this tick, so it runs one more.
        step(charge, 0, 60, true);
        double gone = charge.speed();
        assertEquals(Phase.BRAKE, step(charge, 0, 60, false));
        while (charge.phase() == Phase.BRAKE) {
            gone += charge.speed();
            step(charge, 0, 60, true);
        }
        assertTrue(gone <= looked, gone + " of " + looked);
        assertTrue(looked < 3, "it looks no farther than it needs: " + looked);
    }

    @Test
    void aRunFromASaveGoesOnAsBefore() {
        ChargeRun charge = running(RULES);
        for (int tick = 0; tick < 30; tick++) {
            step(charge, -1, 12, true);
            charge.afterMove(0, charge.speed(), false);
        }
        State saved =
                State.CODEC
                        .encodeStart(JsonOps.INSTANCE, charge.state())
                        .flatMap(json -> State.CODEC.parse(JsonOps.INSTANCE, json))
                        .getOrThrow();
        ChargeRun loaded = new ChargeRun(RULES, saved);
        for (int tick = 0; tick < 200; tick++) {
            assertEquals(step(charge, 0, -tick, true), step(loaded, 0, -tick, true));
            assertEquals(charge.state(), loaded.state());
        }
        assertEquals(Phase.DONE, loaded.phase());
    }
}
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/social/HornBox.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The space that the horns fill while an animal rams (D992): a box that turns with the animal. All
 * values are in blocks from the middle of its feet.
 *
 * @param back where the horns begin, ahead of the middle
 * @param front where their tips are, ahead of the middle
 * @param halfWidth how far they reach to each side
 * @param bottom the height of their lowest point
 * @param top the height of their highest point
 */
public record HornBox(double back, double front, double halfWidth, double bottom, double top) {
    /** Returns the box for an animal of a size ratio, from that of an adult. */
    public HornBox scaled(double ratio) {
        return new HornBox(
                this.back * ratio,
                this.front * ratio,
                this.halfWidth * ratio,
                this.bottom * ratio,
                this.top * ratio);
    }

    /**
     * Returns the straight box round the way of the horns in one move, for the search of bodies.
     *
     * @param before the feet of the animal before the move
     * @param after its feet after the move
     * @param direction where it points, level, of length 1
     */
    public AABB bounds(Vec3 before, Vec3 after, Vec3 direction) {
        double half = this.halfLength(before, after, direction);
        Vec3 middle = this.middle(half, after, direction);
        double alongX = Math.abs(direction.x);
        double alongZ = Math.abs(direction.z);
        double reachX = half * alongX + this.halfWidth * alongZ;
        double reachZ = half * alongZ + this.halfWidth * alongX;
        return new AABB(
                middle.x - reachX,
                Math.min(before.y, after.y) + this.bottom,
                middle.z - reachZ,
                middle.x + reachX,
                Math.max(before.y, after.y) + this.top,
                middle.z + reachZ);
    }

    /**
     * Returns whether the horns touched a body on their way in one move. The parameters are those
     * of {@link #bounds}.
     *
     * @param body the box of the body
     */
    public boolean touches(AABB body, Vec3 before, Vec3 after, Vec3 direction) {
        if (!body.intersects(this.bounds(before, after, direction))) {
            return false;
        }
        // The straight box has corners that the turned one has not. So ask the turned sides too.
        double half = this.halfLength(before, after, direction);
        Vec3 way = body.getCenter().subtract(this.middle(half, after, direction));
        double alongX = Math.abs(direction.x);
        double alongZ = Math.abs(direction.z);
        double bodyX = body.getXsize() / 2;
        double bodyZ = body.getZsize() / 2;
        double ahead = Math.abs(way.x * direction.x + way.z * direction.z);
        double aside = Math.abs(way.x * direction.z - way.z * direction.x);
        return ahead < half + bodyX * alongX + bodyZ * alongZ
                && aside < this.halfWidth + bodyX * alongZ + bodyZ * alongX;
    }

    /** Half the length of the way of the horns: their own length and what the animal moved. */
    private double halfLength(Vec3 before, Vec3 after, Vec3 direction) {
        Vec3 moved = after.subtract(before);
        double ahead = moved.x * direction.x + moved.z * direction.z;
        return (this.front - this.back + Math.max(0, ahead)) / 2;
    }

    private Vec3 middle(double halfLength, Vec3 after, Vec3 direction) {
        return after.add(direction.scale(this.front - halfLength));
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/social/HornBoxTest.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** The horns of an adult Triceratops in the clip {@code ram}, against a player. */
class HornBoxTest {
    private static final HornBox HORNS = new HornBox(2.04, 3.85, 0.57, 0.55, 2.32);
    private static final Vec3 START = new Vec3(100, 64, -200);

    /** The box of a player, so far ahead of the animal and beside its line. */
    private static AABB player(Vec3 direction, double ahead, double aside, double up) {
        Vec3 side = new Vec3(direction.z, 0, -direction.x);
        Vec3 feet = START.add(direction.scale(ahead)).add(side.scale(aside)).add(0, up, 0);
        return new AABB(
                feet.x - 0.3, feet.y, feet.z - 0.3, feet.x + 0.3, feet.y + 1.8, feet.z + 0.3);
    }

    private static Vec3 direction(double degrees) {
        double angle = Math.toRadians(degrees);
        return new Vec3(-Math.sin(angle), 0, Math.cos(angle));
    }

    @Test
    void theHornsTouchWhatIsBeforeThemAndNotWhatStandsBesideTheFrill() {
        for (double degrees : new double[] {0, 90, 180, -90}) {
            Vec3 ahead = direction(degrees);
            assertTrue(HORNS.touches(player(ahead, 4.1, 0, 0), START, START, ahead), "tips");
            assertFalse(HORNS.touches(player(ahead, 4.2, 0, 0), START, START, ahead), "before");
            assertTrue(HORNS.touches(player(ahead, 3, 0.85, 0), START, START, ahead), "side");
            // The frill reaches 1.26 blocks to the side, the horns 0.57.
            assertFalse(HORNS.touches(player(ahead, 3, 0.9, 0), START, START, ahead), "frill");
            assertFalse(HORNS.touches(player(ahead, 1, 0, 0), START, START, ahead), "chest");
        }
    }

    @Test
    void onASlantTheCornersOfTheStraightBoxDoNotHit() {
        Vec3 ahead = direction(45);
        AABB beside = player(ahead, 3, 1.1, 0);
        assertTrue(HORNS.bounds(START, START, ahead).intersects(beside));
        assertFalse(HORNS.touches(beside, START, START, ahead));
        assertTrue(HORNS.touches(player(ahead, 3, 0.9, 0), START, START, ahead));
    }

    @Test
    void aBodyOverTheHornsIsNotTouched() {
        Vec3 ahead = direction(0);
        assertTrue(HORNS.touches(player(ahead, 3, 0, 2.2), START, START, ahead));
        assertFalse(HORNS.touches(player(ahead, 3, 0, 2.4), START, START, ahead));
    }

    @Test
    void aFastMoveTouchesWhatLayBetweenItsTwoEnds() {
        Vec3 ahead = direction(0);
        Vec3 after = START.add(0, 0, 4);
        AABB passed = player(ahead, 5, 0, 0);
        assertFalse(HORNS.touches(passed, START, START, ahead));
        assertFalse(HORNS.touches(passed, after, after, ahead));
        assertTrue(HORNS.touches(passed, START, after, ahead));
    }

    @Test
    void aYoungAnimalHasSmallHorns() {
        assertEquals(1.925, HORNS.scaled(0.5).front(), 1.0E-9);
        Vec3 ahead = direction(0);
        assertFalse(HORNS.scaled(0.5).touches(player(ahead, 3, 0, 0), START, START, ahead));
    }
}
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/social/ChargeWay.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import net.dumbcode.projectnublar.entity.dinosaur.BlockFilter;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.JumpRules;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.NodeEvaluator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * What a charge asks about the blocks: is the ground ahead of the front feet safe, and is a solid
 * block between the animal and a body that its horns touch. All blocks that it reads must lie in
 * loaded chunks.
 */
final class ChargeWay {
    /** The feet look at the ground in steps of this length, in blocks. */
    private static final double STEP_BLOCKS = 0.5;

    /** Two heights this close are equal. In blocks. */
    private static final double SAME_HEIGHT = 1.0E-4;

    /** A column that no foot may come into: a danger, or a drop that is too deep. */
    private static final double DANGER = Double.NEGATIVE_INFINITY;

    /** A column that stops the body. It runs into it, so what lies behind does not matter. */
    private static final double WALL = Double.POSITIVE_INFINITY;

    private ChargeWay() {
        throw new AssertionError("no instances");
    }

    /**
     * The body that runs.
     *
     * @param halfWidth half the width of its movement box, in blocks
     * @param height the height of that box, in blocks
     * @param step the rise that it steps up, in blocks
     * @param mostDrop the deepest drop that it goes down, in blocks
     * @param filter what blocks are for it
     */
    record Runner(
            double halfWidth, double height, double step, double mostDrop, BlockFilter filter) {
        static Runner of(Dinosaur animal) {
            return new Runner(
                    animal.getBbWidth() / 2,
                    animal.getBbHeight(),
                    animal.maxUpStep(),
                    animal.getMaxFallDistance(),
                    animal.blockFilter());
        }
    }

    /** Returns whether an area lies in loaded chunks. It loads none. */
    static boolean isLoaded(Level level, AABB area) {
        return level.hasChunksAt(
                BlockPos.containing(area.minX, area.minY, area.minZ),
                BlockPos.containing(area.maxX, area.maxY, area.maxZ));
    }

    /**
     * Returns whether the front of a body stays on safe ground on a straight way. It looks along
     * three lines: before each front foot and before the middle. Fire, lava, powder snow, a fence
     * with power and a drop deeper than the limit are dangers. A wall is none.
     *
     * @param level the blocks
     * @param runner the body
     * @param feet the middle of its feet
     * @param direction where it runs, level, of length 1
     * @param blocks how far it looks ahead of its front
     */
    static boolean isSafe(
            BlockGetter level, Runner runner, Vec3 feet, Vec3 direction, double blocks) {
        Vec3 front = feet.add(direction.scale(runner.halfWidth()));
        Vec3 aside = new Vec3(direction.z, 0, -direction.x).scale(runner.halfWidth());
        return isLineSafe(level, runner, front.add(aside), direction, blocks)
                && isLineSafe(level, runner, front, direction, blocks)
                && isLineSafe(level, runner, front.subtract(aside), direction, blocks);
    }

    private static boolean isLineSafe(
            BlockGetter level, Runner runner, Vec3 foot, Vec3 direction, double blocks) {
        BlockPos.MutableBlockPos cell = new BlockPos.MutableBlockPos();
        int steps = Mth.ceil(blocks / STEP_BLOCKS);
        double feetY = foot.y;
        for (int step = 0; step <= steps; step++) {
            double way = Math.min(blocks, step * STEP_BLOCKS);
            Vec3 place = foot.add(direction.scale(way));
            cell.set(Mth.floor(place.x), 0, Mth.floor(place.z));
            double ground = groundIn(level, runner, cell, feetY);
            if (ground == DANGER) {
                return false;
            }
            if (ground == WALL) {
                return true;
            }
            feetY = ground;
        }
        return true;
    }

    /** The height of the ground in the column of a cell, or {@link #DANGER} or {@link #WALL}. */
    private static double groundIn(
            BlockGetter level, Runner runner, BlockPos.MutableBlockPos cell, double feetY) {
        int lowest = Mth.floor(feetY - runner.mostDrop() - SAME_HEIGHT);
        for (int y = Mth.floor(feetY + runner.height() - SAME_HEIGHT); y >= lowest; y--) {
            BlockState state = level.getBlockState(cell.setY(y));
            if (state.isAir()) {
                continue;
            }
            if (NodeEvaluator.isBurningBlock(state)
                    || state.is(Blocks.POWDER_SNOW)
                    || JumpRules.isPoweredFence(level, cell)) {
                return DANGER;
            }
            double top =
                    BlockReads.groundTop(
                            level, cell, state, runner.filter(), CollisionContext.empty());
            if (Double.isNaN(top)) {
                continue;
            }
            if (top > feetY + runner.step() + SAME_HEIGHT) {
                return WALL;
            }
            return top >= feetY - runner.mostDrop() - SAME_HEIGHT ? top : DANGER;
        }
        return DANGER;
    }

    /**
     * Returns whether no solid block lies on a line. A block that the body goes through does not
     * count.
     *
     * @param level the blocks
     * @param from the start of the line, inside the body
     * @param to its end
     * @param filter what blocks are for the body
     */
    static boolean isLineFree(BlockGetter level, Vec3 from, Vec3 to, BlockFilter filter) {
        return BlockGetter.<Boolean, BlockGetter>traverseBlocks(
                from,
                to,
                level,
                (blocks, pos) -> {
                    BlockState state = blocks.getBlockState(pos);
                    boolean isHit =
                            BlockReads.shape(blocks, pos, state, filter).clip(from, to, pos)
                                    != null;
                    return isHit ? Boolean.FALSE : null;
                },
                _ -> Boolean.TRUE);
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/social/ChargeWayTest.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.entity.dinosaur.BlockFilter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The ground before an adult Triceratops that runs south over a stone floor. */
class ChargeWayTest {
    private static final ChargeWay.Runner RUNNER =
            new ChargeWay.Runner(0.725, 2.81, 1, 3, BlockFilter.VANILLA);
    private static final Vec3 FEET = new Vec3(0.5, 1, 0.5);
    private static final Vec3 SOUTH = new Vec3(0, 0, 1);

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /** A floor from z -2 to 12, with its top at y 1. From a row on it lies deeper. */
    private static World floor(int dropFromZ, int dropBlocks) {
        World world = new World();
        for (int x = -3; x <= 3; x++) {
            for (int z = -2; z <= 12; z++) {
                world.set(x, z < dropFromZ ? 0 : -dropBlocks, z, Blocks.STONE);
            }
        }
        return world;
    }

    private static boolean isSafe(World world, double blocks) {
        return ChargeWay.isSafe(world, RUNNER, FEET, SOUTH, blocks);
    }

    @Test
    void itRunsDownADropOfItsLimitAndNotADeeperOne() {
        assertTrue(isSafe(floor(3, 2), 3));
        assertTrue(isSafe(floor(3, 3), 3));
        assertFalse(isSafe(floor(3, 4), 3));
        assertTrue(isSafe(floor(6, 4), 3), "the edge is farther than it looks");
    }

    @Test
    void aHoleOrLavaBeforeOneFootIsEnoughAlsoWhenTheGroundBehindItIsSafe() {
        World hole = floor(20, 0);
        hole.set(1, 0, 2, Blocks.AIR);
        assertFalse(isSafe(hole, 3));
        World lava = floor(20, 0);
        lava.set(-1, 0, 2, Blocks.LAVA);
        assertFalse(isSafe(lava, 3));
        World beside = floor(20, 0);
        beside.set(2, 0, 2, Blocks.LAVA);
        assertTrue(isSafe(beside, 3), "no foot comes there");
    }

    @Test
    void aWallAFenceAndAStepAreNoDanger() {
        for (Block block : new Block[] {Blocks.STONE, Blocks.OAK_FENCE}) {
            // Behind it the ground ends, but the animal never comes there.
            World world = floor(4, 9);
            for (int x = -3; x <= 3; x++) {
                world.set(x, 1, 3, block);
                world.set(x, 2, 3, block);
            }
            assertTrue(isSafe(world, 5), block.toString());
        }
        World step = floor(20, 0);
        for (int x = -3; x <= 3; x++) {
            step.set(x, 1, 2, Blocks.STONE);
        }
        assertTrue(isSafe(step, 3));
        assertFalse(isSafe(floor(4, 9), 5), "with no wall the same edge is a danger");
    }

    @Test
    void aBlockOnTheLineGuardsWhatIsBehindIt() {
        World world = floor(20, 0);
        Vec3 chest = FEET.add(0, 1.4, 0);
        Vec3 victim = new Vec3(0.5, 2.4, 3.8);
        assertTrue(ChargeWay.isLineFree(world, chest, victim, BlockFilter.VANILLA));
        world.set(0, 2, 2, Blocks.GLASS_PANE);
        assertFalse(ChargeWay.isLineFree(world, chest, victim, BlockFilter.VANILLA));
        world.set(0, 2, 2, Blocks.SHORT_GRASS);
        assertTrue(ChargeWay.isLineFree(world, chest, victim, BlockFilter.VANILLA));
    }

    @Test
    void aLookAheadReadsFewBlocks() {
        World world = floor(20, 0);
        assertTrue(isSafe(world, 2.4));
        assertTrue(world.blockReads <= 100, world.blockReads + " reads");
    }

    /** A small world; every other place is air. */
    private static final class World implements BlockGetter {
        private final Map<BlockPos, BlockState> states = new HashMap<>();
        private int blockReads;

        void set(int x, int y, int z, Block block) {
            this.states.put(new BlockPos(x, y, z), block.defaultBlockState());
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            this.blockReads++;
            return this.states.getOrDefault(pos.immutable(), Blocks.AIR.defaultBlockState());
        }

        @Override
        public @Nullable BlockEntity getBlockEntity(BlockPos pos) {
            return null;
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return this.getBlockState(pos).getFluidState();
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
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/social/ChargeMove.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.entity.dinosaur.BodyMass;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.PartEntity;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.ChargeRun.Phase;
import net.minecraft.core.UUIDUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A charge or a bluff as a move of the body (F2.21). {@link ChargeRun} says where and how fast, and
 * this class asks the level: is the ground ahead safe, did a wall stop the body, and whom do the
 * horns touch. A bluff hurts nobody and breaks no log.
 *
 * <p>Cost: in each tick of the run one look at the ground ahead, one line of sight and one search
 * for entities in the box of the horns. No path search. Server thread only.
 */
public final class ChargeMove implements BodyMove {
    /** What a charge does to a body that the horns touch. Each body comes once per charge. */
    @FunctionalInterface
    public interface Strike {
        /**
         * Hits a victim: damage, push and sound.
         *
         * @param animal the animal that charges
         * @param victim whom the horns touch
         * @param charge the charge, with its run-up and its speed at the touch
         */
        void hit(Dinosaur animal, LivingEntity victim, ChargeMove charge);
    }

    /**
     * The config values of a charge.
     *
     * @param speedFactor the speed of the run as a share of the animal's own run
     * @param longestRunTicks the ticks after which a run ends
     * @param steerDegrees the most that a run bends in one tick
     * @param overshootBlocks how far it runs on past the target
     * @param stunTicks how long a wall dazes the animal
     */
    public record Limits(
            double speedFactor,
            int longestRunTicks,
            double steerDegrees,
            double overshootBlocks,
            int stunTicks) {}

    /**
     * What one charge is.
     *
     * @param limits the config values
     * @param adultHorns the space of the horns of an adult in the clip of the run
     * @param bluffStopBlocks 0 for a charge; for a bluff, how far before the target its horns stop
     * @param strike what a touch of the horns does; a bluff never asks it
     */
    public record Spec(
            Limits limits, HornBox adultHorns, double bluffStopBlocks, Strike strike) {}

    /**
     * A run in a save. The bodies that it has struck stay struck after a reload (D992).
     *
     * @param run how far it has come
     * @param isBluff whether it only bluffs
     * @param runStart where the run began
     * @param aim where the target was seen last
     * @param struck the bodies that it has struck
     */
    public record Saved(
            ChargeRun.State run, boolean isBluff, Vec3 runStart, Vec3 aim, List<UUID> struck) {
        /** The form in a save. */
        public static final Codec<Saved> CODEC =
                RecordCodecBuilder.create(
                        instance ->
                                instance.group(
                                                ChargeRun.State.CODEC
                                                        .fieldOf("run")
                                                        .forGetter(Saved::run),
                                                Codec.BOOL
                                                        .fieldOf("bluff")
                                                        .forGetter(Saved::isBluff),
                                                Vec3.CODEC
                                                        .fieldOf("run_start")
                                                        .forGetter(Saved::runStart),
                                                Vec3.CODEC.fieldOf("aim").forGetter(Saved::aim),
                                                UUIDUtil.CODEC
                                                        .listOf()
                                                        .fieldOf("struck")
                                                        .forGetter(Saved::struck))
                                        .apply(instance, Saved::new));

        /** Keeps its own copy of the list. */
        public Saved {
            struck = List.copyOf(struck);
        }
    }

    /** A shorter move is none, in blocks. */
    private static final double STILL = 1.0E-5;

    private final Spec spec;
    private final HornBox horns;
    private final ChargeRun run;
    private final Set<UUID> struck = new HashSet<>();

    /** Whom it charges; null when it has lost the target, and after a reload. */
    private @Nullable LivingEntity target;

    /** Where the target was seen last. */
    private Vec3 aim;

    private Vec3 runStart;
    private Vec3 before;
    private double fallSpeed;

    private ChargeMove(Dinosaur animal, Spec spec, HornBox horns, ChargeRun run, Vec3 aim) {
        this.spec = spec;
        this.horns = horns;
        this.run = run;
        this.aim = aim;
        this.before = animal.position();
        this.runStart = this.before;
    }

    // The start and the end.

    /**
     * Starts a charge if the body is free for it.
     *
     * @param animal the animal, on the server
     * @param target whom it charges
     * @param spec what the charge is
     * @return the charge, or null when another move has the body, or the animal cannot walk now, as
     *     with a strong slowness effect
     */
    public static @Nullable ChargeMove tryStart(Dinosaur animal, LivingEntity target, Spec spec) {
        HornBox horns = hornsOf(animal, spec);
        if (horns == null || !animal.onGround()) {
            return null;
        }
        animal.turnFromBody();
        ChargeRun run = new ChargeRun(rulesFor(animal, spec, horns), animal.getYRot());
        ChargeMove move = new ChargeMove(animal, spec, horns, run, target.position());
        move.target = target;
        return move.takeBody(animal) ? move : null;
    }

    /**
     * Goes on with a run from a save. It has no target any more: it runs on to the place where it
     * saw the target last, and past it.
     *
     * @param animal the animal, on the server
     * @param saved the run
     * @param spec what the charge is
     * @return the charge, or null as for {@link #tryStart}
     */
    public static @Nullable ChargeMove resume(Dinosaur animal, Saved saved, Spec spec) {
        HornBox horns = hornsOf(animal, spec);
        if (horns == null) {
            return null;
        }
        ChargeRun run = new ChargeRun(rulesFor(animal, spec, horns), saved.run());
        ChargeMove move = new ChargeMove(animal, spec, horns, run, saved.aim());
        move.runStart = saved.runStart();
        move.struck.addAll(saved.struck());
        return move.takeBody(animal) ? move : null;
    }

    /** The horns at the size of an animal; null when it has no size yet or cannot walk. */
    private static @Nullable HornBox hornsOf(Dinosaur animal, Spec spec) {
        double ratio = BodyMass.sizeRatio(animal);
        boolean canRun =
                topSpeed(animal, spec) >= GroundSpeed.MIN_WALK_BLOCKS_PER_TICK && ratio > 0;
        return canRun ? spec.adultHorns().scaled(ratio) : null;
    }

    private static double topSpeed(Dinosaur animal, Spec spec) {
        return animal.runBlocksPerTick() * spec.limits().speedFactor();
    }

    private static ChargeRun.Rules rulesFor(Dinosaur animal, Spec spec, HornBox horns) {
        Limits limits = spec.limits();
        return new ChargeRun.Rules(
                topSpeed(animal, spec),
                BodyMass.accelerationTicks(animal),
                BodyMass.brakingTicks(animal),
                limits.longestRunTicks(),
                limits.steerDegrees(),
                limits.overshootBlocks(),
                limits.stunTicks(),
                horns.front(),
                spec.bluffStopBlocks());
    }

    private boolean takeBody(Dinosaur animal) {
        if (!(animal.getMoveControl() instanceof HerdMoveControl control)
                || control.moveOperation() != MoveOperation.NONE
                || !control.request(MoveOperation.CHARGE, this)) {
            return false;
        }
        animal.getNavigation().stop();
        return true;
    }

    /** Calls the charge off: a run brakes. */
    public void cancel() {
        this.run.cancel();
    }

    /** Ends the charge at once, when something takes the body: sleep or death. */
    public void stop(Dinosaur animal) {
        this.run.end();
        animal.setCharging(false);
        if (animal.getMoveControl() instanceof HerdMoveControl control) {
            control.end(MoveOperation.CHARGE);
        }
        stand(animal);
    }

    /** With no pull down a body loses the ground for a tick, and in it no path can be planned. */
    private static void stand(Dinosaur animal) {
        animal.setDeltaMovement(0, ReverseMove.nextFallSpeed(animal, 0), 0);
    }

    // What others read.

    /** Returns what the charge does now, for the clip and the sound. */
    public Phase phase() {
        return this.run.phase();
    }

    /** Returns where the run began; the place of the animal before that. */
    public Vec3 runStart() {
        return this.runStart;
    }

    /** Returns how far the animal has really run in this charge, in blocks. */
    public double blocksRun() {
        return this.run.blocksRun();
    }

    /** Returns the speed of the run now, in blocks per tick. */
    public double speed() {
        return this.run.speed();
    }

    /** Returns the full speed of this charge, in blocks per tick. */
    public double topSpeed() {
        return this.run.topSpeed();
    }

    /**
     * Returns the run for the save, or null when there is none: an animal that has only aimed has
     * struck nobody, and it starts anew after the reload.
     */
    public @Nullable Saved saved() {
        return switch (this.run.phase()) {
            case AIM, WARN, DONE -> null;
            case RUN, BRAKE, STUN ->
                    new Saved(
                            this.run.state(),
                            this.isBluff(),
                            this.runStart,
                            this.aim,
                            List.copyOf(this.struck));
        };
    }

    private boolean isBluff() {
        return this.spec.bluffStopBlocks() > 0;
    }

    // The charge, tick by tick.

    @Override
    public @Nullable Vec3 motion(Dinosaur animal) {
        this.before = animal.position();
        this.lookAtTarget(animal);
        boolean wasRunning = this.run.phase() == Phase.RUN;
        Vec3 way = this.aim.subtract(this.before);
        Phase phase = this.run.tick(way.x, way.z, !wasRunning || this.isWaySafe(animal));
        boolean isRunning = phase == Phase.RUN;
        if (isRunning && !wasRunning) {
            this.runStart = this.before;
        }
        animal.setCharging(isRunning && !this.isBluff());
        if (phase == Phase.DONE) {
            stand(animal);
            return null;
        }

        // The body turns no faster than it can. The run and the horns go where it points then.
        animal.setYRot((float) this.run.wantedDegrees());
        this.run.turnedTo(animal.getYRot());
        animal.setYBodyRot(animal.getYRot());
        this.fallSpeed = ReverseMove.nextFallSpeed(animal, this.fallSpeed);
        return this.direction().scale(this.run.speed()).add(0, this.fallSpeed, 0);
    }

    @Override
    public boolean afterMove(Dinosaur animal) {
        if (animal.verticalCollisionBelow) {
            this.fallSpeed = 0;
        }
        if (this.run.phase() == Phase.RUN) {
            Vec3 moved = animal.position().subtract(this.before);
            if (!this.isBluff() && moved.dot(this.direction()) > STILL) {
                this.strikeWithHorns(animal);
            }
            this.run.afterMove(moved.x, moved.z, animal.horizontalCollision);
        }
        return true;
    }

    private Vec3 direction() {
        return new Vec3(this.run.directionX(), 0, this.run.directionZ());
    }

    /**
     * Notes where the target is while the animal sees it. The charge is off when the target is
     * dead, gone or out of its follow range.
     */
    private void lookAtTarget(Dinosaur animal) {
        if (this.target == null) {
            return;
        }
        double range = animal.getAttributeValue(Attributes.FOLLOW_RANGE);
        if (!this.target.isAlive()
                || this.target.level() != animal.level()
                || animal.distanceToSqr(this.target) > range * range) {
            this.target = null;
            this.cancel();
        } else if (animal.getSensing().hasLineOfSight(this.target)) {
            this.aim = this.target.position();
        }
    }

    /** Whether the animal can run one more tick and still stops on safe, loaded ground. */
    private boolean isWaySafe(Dinosaur animal) {
        double ahead = this.run.stoppingBlocks();
        Vec3 reach = this.direction().scale(this.horns.front() + ahead);
        return ChargeWay.isLoaded(
                        animal.level(), animal.getBoundingBox().expandTowards(reach))
                && ChargeWay.isSafe(
                        animal.level(),
                        ChargeWay.Runner.of(animal),
                        animal.position(),
                        this.direction(),
                        ahead);
    }

    /** Hits each new body that the horns met on the last move, unless a solid block guards it. */
    private void strikeWithHorns(Dinosaur animal) {
        Vec3 feet = animal.position();
        Vec3 direction = this.direction();
        // The body ends at a wall, but the horns are drawn through it. So the line to the body that
        // they touch begins in the chest.
        Vec3 chest = feet.add(0, (this.horns.bottom() + this.horns.top()) / 2, 0);
        AABB bounds = this.horns.bounds(this.before, feet, direction);
        for (Entity touched : animal.level().getEntities(animal, bounds)) {
            LivingEntity victim = bodyOf(touched);
            if (victim != null
                    && victim != animal
                    && !this.struck.contains(victim.getUUID())
                    && this.horns.touches(
                            touched.getBoundingBox(), this.before, feet, direction)
                    && ChargeWay.isLineFree(
                            animal.level(),
                            chest,
                            nearestPoint(touched.getBoundingBox(), chest),
                            animal.blockFilter())) {
                this.struck.add(victim.getUUID());
                this.spec.strike().hit(animal, victim, this);
            }
        }
    }

    /** The living body that an entity is or is a part of; null for none that can be struck. */
    private static @Nullable LivingEntity bodyOf(Entity touched) {
        Entity body = touched instanceof PartEntity part ? part.getParent() : touched;
        return body instanceof LivingEntity living && living.isAlive() && !living.isSpectator()
                ? living
                : null;
    }

    private static Vec3 nearestPoint(AABB box, Vec3 to) {
        return new Vec3(
                Mth.clamp(to.x, box.minX, box.maxX),
                Mth.clamp(to.y, box.minY, box.maxY),
                Mth.clamp(to.z, box.minZ, box.maxZ));
    }
}
```

**GameTests**

- Three pigs: two stand at different places in the lane, and one beside the frill, 1 block from the line. The first two lose health once each, in the tick in which the horns touch them. The third loses none.
- A pig behind a wall 2 high and one block thick, 1 block behind it: no damage, and 40 ticks of daze. One log beside the shoulder gives no daze.
- A pig that walks 3 blocks aside when the horns are 4 blocks away is not hurt. A pig that stands in the same scene is.
- A reload after the first hit: the run goes on, and the pig that was hit is not hit again.
- In each tick of the run `getYRot`, `yBodyRot` and the way of the body differ by less than 0.1 degrees.
- A bluff at a pig: it stops `attack_reach` + 2 blocks or more before it, hurts nobody and breaks no log. A charge on the same way breaks the log.
- A drop 10 deep under one front foot, lava and a live fence stop it before the edge. It runs down a drop of 2 blocks. A dead fence dazes it as a wall does.
- Slowness that brings its speed to 0: no charge starts and nothing is thrown.
- 100 ticks of charges cost stamina as 100 ticks of running do.

**Decisions**

- **G1-a. How fast is the charge?** Answered (lead, 2026-12-28): 6.4 blocks per second, 1.6 × its run.
- A horn that breaks in a crash is part of H5 (`38_designs_herbivores.md`).

---

## G2. The raptor leap

**What the player sees.** The raptor crouches into its `pounce` clip, leaves the ground when the clip does and lands on its prey when the clip lands. With a longer flight it clears a vanilla fence. If you run sideways, it aims a little ahead of you, but not all the way, so a turn in the last moment saves you.

**Why it beats the plan.** The plan (audit 99) takes the arc from vanilla `LongJumpUtil.calculateJumpVectorForAngle`.

1. **It falls short unless the drag is off.** That helper leaves air drag out. Vanilla's own callers switch the drag off for the flight (`setDiscardFriction(true)` in `LongJumpToRandomPos`, `LongJumpMidJump` and the breeze's `LongJump`). The plan does not name this. By a tick-by-tick calculation, an 8-block leap at 45 degrees lands after 4.2 blocks with drag, and after 7.8 without it.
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
| Range | 3 to min(8, spring distance), tested at the plan and at the take-off | plan, F2.19 |
| Landing | at most 3 blocks lower (`BodyFit.MAX_DROP`, as a path jump), ground under the whole body, no water, fire or fence there | the rules of the path jump |

**State.** The arc lives in the behaviour, server only, not saved. The clip is a one-shot with its speed, synced once at its start. So the flight time never changes after that: at the take-off only the direction and the length of the leap are worked out again.

**Cost at 100 animals.** Per leap at most 4 arcs before the clip and 1 at the take-off, each with one block loop over the boxes. No path search. An arc that is too fast, too high or too deep reads no block.

**Where it is called**

- `MoveOperation`: add `POUNCE` (with G1).
- The pounce behaviour of F2.19 starts only on a model whose `pounce` clip is Done. `start`: `PounceStart.plan(...)` with the longest leap min(8, spring distance). With no arc it does not start, and the raptor runs in and bites. Clip speed = `arc.clipSpeed()`.
- The take-off is at start + the GeckoLib blend + 16 ÷ clip speed, as for each event of F2.5. Then `planTakeOff(...)` with the same flight time, because the prey has moved, and `fly(...)`. With no arc now, the behaviour stops and the raptor runs on.
- The classes lie in `ai.util`, beside `JumpEdge`, whose flight test they use. `ArchitectureTest` allows no new dependency from `ai.behavior.action` to there, so the behaviour asks through two short methods of `Dinosaur`, as `rollsOffLand()` does.
- Falling asleep in the leap (C2) ends it: `control.end(MoveOperation.POUNCE)`. Vanilla's physics finish the fall.
- Stamina: with the change of `isSelfPropelled` in G1 the leap costs as a run does.
- Client: a code bone layer (F2.11) sets the height of `root` to min(height, 0) while `pounce` plays. The clip file stays as the artist made it.
- After the flight: the bite of the plan, by the hit test of F2.7, if the prey is in reach. The arc ends against the prey, or at most 2 blocks ahead of one that runs. A miss gives the recover ticks of F2.7 (audit 360).

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/util/PounceArc.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.BodyFit;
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
        for (int ticks : FLIGHT_TICKS) {
            PounceArc arc = findWithTicks(target, highestRise, ticks, way);
            if (arc != null) {
                return arc;
            }
        }
        return null;
    }

    /**
     * Returns the arc with one flight time, or null when its way is not free or it is too fast, too
     * high or too deep. It goes down no farther than the landing of a path jump.
     *
     * @param target the target
     * @param highestRise how far up this animal can land, in blocks
     * @param ticks the flight time
     * @param way the test of the way
     */
    public static @Nullable PounceArc findWithTicks(
            Target target, double highestRise, int ticks, WayTest way) {
        if (target.y() > highestRise || target.y() < -BodyFit.MAX_DROP) {
            return null;
        }
        PounceArc arc = to(target, ticks);
        return arc.levelSpeed() <= FASTEST_STEP && way.isFree(arc) ? arc : null;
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
// file: common/src/test/java/net/dumbcode/projectnublar/entity/dinosaur/ai/util/PounceArcTest.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.entity.dinosaur.ai.util.PounceArc.Target;
import org.junit.jupiter.api.Test;

/** The arc of a pounce, with no level. */
class PounceArcTest {
    private static final double EXACT = 1.0E-9;
    private static final double RISE = 2;
    private static final double RAPTOR_HALF_WIDTH = 0.67 / 2;
    private static final double FENCE_HALF_WIDTH = 0.125;
    private static final double FENCE_HEIGHT = 1.5;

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

    /** The feet of the body over a fence, from the tick before its front comes there. */
    private static double lowestOverFence(PounceArc arc, double fenceX) {
        double reach = RAPTOR_HALF_WIDTH + FENCE_HALF_WIDTH;
        double lowest = Double.POSITIVE_INFINITY;
        for (int tick = 1; tick <= arc.ticks(); tick++) {
            boolean isOver =
                    arc.x(tick) > fenceX - reach && arc.x(tick - 1) < fenceX + reach;
            if (isOver) {
                lowest = Math.min(lowest, Math.min(arc.y(tick - 1), arc.y(tick)));
            }
        }
        return lowest;
    }

    @Test
    void theThirteenTickArcTakesTheWholeBodyOverAFenceAndTheClipsOwnDoesNot() {
        Target target = new Target(6, 0, 0, 0, 0);
        assertTrue(lowestOverFence(PounceArc.to(target, 13), 3) > FENCE_HEIGHT);
        assertTrue(lowestOverFence(PounceArc.to(target, 9), 3) < FENCE_HEIGHT);
    }

    @Test
    void theArcAtTheTakeOffKeepsTheFlightTimeOfTheClip() {
        PounceArc planned = PounceArc.find(new Target(8, 0, 0, 0, 0), RISE, _ -> true);
        assertNotNull(planned);
        // The prey has come nearer. Nine ticks would do now, but the clip plays for eleven.
        PounceArc takeOff =
                PounceArc.findWithTicks(
                        new Target(5, 0, 0, 0, 0), RISE, planned.ticks(), _ -> true);
        assertNotNull(takeOff);
        assertEquals(planned.clipSpeed(), takeOff.clipSpeed());
        assertEquals(5, takeOff.x(planned.ticks()), EXACT);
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
    void aTargetTooHighTooDeepTooFarOrBehindAWallGetsNoPounce() {
        assertNull(PounceArc.find(new Target(3, 2.5, 0, 0, 0), RISE, _ -> true));
        assertNull(PounceArc.find(new Target(3, -3.5, 0, 0, 0), RISE, _ -> true));
        assertNull(PounceArc.find(new Target(14, 0, 0, 0, 0), RISE, _ -> true));
        assertNull(PounceArc.find(new Target(5, 0, 0, 0, 0), RISE, _ -> false));
    }
}
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/util/PounceStart.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.BlockFilter;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.BlockReads;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdMoveControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.JumpFlight;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.MoveOperation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Starts the leap of a pounce (F2.19): the arc, the test of its way, and the flight. */
public final class PounceStart {
    /** A leap at a nearer target is a bite, in blocks. */
    private static final double SHORTEST_BLOCKS = 3;

    private PounceStart() {
        throw new AssertionError("no instances");
    }

    /**
     * Returns the arc to a target when the target is in range and the whole way of the body and its
     * landing are free now, else null. Call it before the clip starts.
     *
     * @param animal the animal, on the server
     * @param target whom it leaps at
     * @param longestBlocks the longest leap: 8 blocks, or the spring distance when that is less
     * @param highestRise how far up this animal can land, in blocks
     */
    public static @Nullable PounceArc plan(
            Dinosaur animal, LivingEntity target, double longestBlocks, double highestRise) {
        PounceArc.Target aim = aimAt(animal, target, longestBlocks);
        return aim == null ? null : PounceArc.find(aim, highestRise, arc -> isFree(animal, arc));
    }

    /**
     * Returns the arc at the take-off tick, when the target has moved on: with the same flight time
     * as before, because the clip already plays at the speed for it. Null as for {@link #plan}.
     *
     * @param planned the arc of {@link #plan}
     */
    public static @Nullable PounceArc planTakeOff(
            Dinosaur animal,
            LivingEntity target,
            double longestBlocks,
            double highestRise,
            PounceArc planned) {
        PounceArc.Target aim = aimAt(animal, target, longestBlocks);
        return aim == null
                ? null
                : PounceArc.findWithTicks(
                        aim, highestRise, planned.ticks(), arc -> isFree(animal, arc));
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

    /** Where the body lands: against the target, not in it. Null for a target out of range. */
    private static PounceArc.@Nullable Target aimAt(
            Dinosaur animal, LivingEntity target, double longestBlocks) {
        Vec3 way = target.position().subtract(animal.position());
        double level = way.horizontalDistance();
        double gap = (target.getBbWidth() + animal.getBbWidth()) / 2;
        if (level < Math.max(SHORTEST_BLOCKS, gap) || level > longestBlocks) {
            return null;
        }
        double share = (level - gap) / level;
        Vec3 step = target.getKnownSpeed();
        return new PounceArc.Target(way.x * share, way.y, way.z * share, step.x, step.z);
    }

    private static boolean isFree(Dinosaur animal, PounceArc arc) {
        List<AABB> boxes = boxes(animal, arc);
        AABB landing = boxes.getLast();
        // The flight test looks one block round the way for a powered fence.
        AABB area = boxes.getFirst().minmax(landing).inflate(1);
        if (!PathFollow.isLoaded(animal.level(), area.minX, area.minZ, area.maxX, area.maxZ)) {
            return false;
        }
        BlockFilter filter = animal.blockFilter();
        return JumpEdge.isWayFree(animal.level(), FenceJump.IN_WORLD, boxes, filter)
                && BlockReads.fullSupport(animal.level(), landing, filter)
                && !BlockReads.touchesHazard(animal.level(), landing, filter);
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

**GameTests:** a standing cow 7 blocks away is bitten once. A cow behind a vanilla fence is reached. A cow behind a powered fence, under a roof 2 high, behind a wall, 2 or 9 blocks away, at the edge of a hole or on a ledge 4 lower gives no leap. The feet of the raptor are at each tick within 0.01 blocks of the arc. A cow that walks during the crouch: the raptor lands in the tick in which its clip lands.

**Decisions:** none.

---

## G3. Egg raiders

**Open faults (Codex, confirmed):**

- Only the stack and the ticks left are kept. The hatch also reads the entity id of the egg (its rolls), the player who placed it and its origin, so another animal can come out. The raider must carry the whole saved egg.
- An egg from a nest has its own clock (3 days of the growth clock, F2.22) and the ids of its parents. A dropped nest egg must go on with both, not as a lab egg.
- `PlacedEggEntity.place` can refuse, as in a wall. Then the egg is lost. The raider must keep it until the placing worked, and it must not take a broken shell.
- `DefaultRandomPos.getPosAway` only limits each axis. A leg can be much shorter than 4 blocks.
- `SensorSpread` leaves the first scan on the first tick, so 100 raiders that load together all search in that tick.
- The GameTest asks for the egg in the mouth at 60 blocks, but there the raider eats it. Test 59 blocks with the egg and 60 without.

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

**Open faults (Codex, confirmed):**

- `level.isRaining()` is true for the whole level. In a desert, where no rain falls, animals would find no sun or shade either. Ask the precipitation of the biome.
- The Triceratops clip `restidle` is empty (0 keys), so it has nothing to play while it lies. Hold the end of `rest`.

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

**Open faults (Codex, confirmed):**

- The doubled value is one more balance rule on top of D805.
- A diet file may hold a food with the value 0 or less (`DietReloadListener` only asks for a finite number), and one that no player can get. Take them out before the pick.
- With 8 foods and a step of 2, 4 or 6 an animal wishes for only 2 or 4 of them, for ever. The step must share no divisor with the number of foods.
- The first test compares the method with itself, so a constant answer passes it.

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

**What the player sees.** In a crowded or walled pen an animal finds its nest place after a few tries, also when the nearest 8 spots are bad. The same search serves the ambush, and the shade if the lead picks G4.

**Why it beats the plan.** The nest search (audit 813) looks at 8 spots, then waits 1,200 ticks and starts from nothing. If the 8 are bad, the next 8 may be the same. This cursor sorts the candidates once, tries a few, and the next try goes on behind them. Work per try has a fixed limit, and no spot is asked twice. A path that the budget refuses is no answer: the cursor stays on that spot and asks again in the next tick. The bed keeps its own rule: it looks once per sleep window (D738).

**Rows:** CA89, CA172, CA187.

| User | Candidates | Looks | Paths | Short wait | Long wait |
| --- | --- | --- | --- | --- | --- |
| Nest (F2.22) | the pair's own nest first, then 32 within 24 blocks | 8 | 2 | 1,200 (audit 813: at most 8 spots nearby in 1,200 ticks) | 1,200 |
| Ambush place (F2.19) | the plan's 4 points, 4 to 8 blocks from the water or the feeder (BD-37) | 4 | 1 | 20 | none: the animal takes the cover of the plan |
| Shade and sun (idea G4) | 16 within 16 blocks | 4 | 1 | 40 | 1,200 |

The ambush keeps its one deadline of 600 to 1,200 ticks for the search and the walk. 2 paths per try and "30 to 50 between tries" are CA187's; the other waits are guesses.

The places have no age. `isGood` tests each one again right before it is used, so a list never goes stale by itself, and a slow search comes to its last place. The caller calls `clear()` when the animal is more than 4 blocks from where it collected (CA187), and for an ambush when the stand point has moved more than 3.

**State.** One object per animal and kind of place, server only, not saved.

**Cost at 100 animals.** With 100 females at a bad place: 200 paths in 1,200 ticks, 0.17 per tick, inside the budget of 4 (`ai.path_budget_per_tick`). When many ask in one tick, the budget refuses the rest and they ask again one tick later.

**Called from:** `checkExtraStartConditions` of each of these behaviours: `isDue`, then `needsPlaces` and `fill`, then `next`. `pathTo` asks the navigation and then `SearchControl`: `REFUSED` when the search was refused, `PATH` when the path reaches the place, else `FAILED`.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/SpotCursor.java
package net.dumbcode.projectnublar.entity.dinosaur.ai;

import java.util.function.LongFunction;
import java.util.function.LongPredicate;

/**
 * A search for a place that goes on where it stopped. The caller collects the possible places once,
 * the best first. Each try then looks at a few of them and asks for even fewer paths, and the next
 * try goes on behind the last one. So a hard search costs the same per try as an easy one, and no
 * place is tried twice. A path that the budget refuses is no answer: the next try, one tick later,
 * asks for the same place again.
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
    public boolean needsPlaces() {
        return this.index >= this.count;
    }

    /**
     * Takes new places and starts with the first of them.
     *
     * @param sorted the places, the best first; the cursor keeps this array
     * @param amount how many of them count
     */
    public void fill(long[] sorted, int amount) {
        this.places = sorted;
        this.count = amount;
        this.index = 0;
    }

    /**
     * Makes one try and sets the time of the next one.
     *
     * @param gameTime the time now
     * @param isGood the cheap test of a place now: free, dry, not taken
     * @param pathTo asks for a path to the place: {@link SearchResult#PATH} when it reaches it,
     *     {@link SearchResult#FAILED} when it does not
     * @return the place, or {@link #NOT_FOUND}
     */
    public long next(
            long gameTime, LongPredicate isGood, LongFunction<SearchResult> pathTo) {
        int looksLeft = this.looksPerTry;
        int pathsLeft = this.pathsPerTry;
        while (this.index < this.count && looksLeft > 0 && pathsLeft > 0) {
            long place = this.places[this.index];
            if (isGood.test(place)) {
                SearchResult answer = pathTo.apply(place);
                if (answer == SearchResult.REFUSED) {
                    this.nextTryTime = gameTime + 1;
                    return NOT_FOUND;
                }
                pathsLeft--;
                if (answer == SearchResult.PATH) {
                    this.index++;
                    this.nextTryTime = gameTime + this.shortWaitTicks;
                    return place;
                }
            }
            this.index++;
            looksLeft--;
        }
        boolean isAtTheEnd = this.index >= this.count;
        this.nextTryTime = gameTime + (isAtTheEnd ? this.longWaitTicks : this.shortWaitTicks);
        return NOT_FOUND;
    }

    /** Forgets the places, when the animal has moved away from where it collected them. */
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
        cursor.fill(LongStream.range(0, PLACES).toArray(), PLACES);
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
                            _ -> SearchResult.PATH);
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
                    return SearchResult.FAILED;
                });
        assertEquals(List.of(0L, 1L), paths);
        assertEquals(2, cursor.next(20, _ -> true, _ -> SearchResult.PATH));
    }

    @Test
    void theWaitIsShortWhilePlacesAreLeftAndLongAtTheEnd() {
        SpotCursor cursor = filled();
        for (int tryNumber = 0; tryNumber < 4; tryNumber++) {
            cursor.next(tryNumber * 20L, _ -> false, _ -> SearchResult.PATH);
            assertTrue(cursor.isDue(tryNumber * 20L + 20));
        }
        cursor.next(80, _ -> false, _ -> SearchResult.PATH);
        assertFalse(cursor.isDue(679));
        assertTrue(cursor.isDue(680));
        assertTrue(cursor.needsPlaces());
    }

    @Test
    void clearedPlacesAreCollectedAgain() {
        SpotCursor cursor = filled();
        assertFalse(cursor.needsPlaces());
        cursor.clear();
        assertTrue(cursor.needsPlaces());
    }

    @Test
    void aPlaceWhosePathTheBudgetRefusesIsAskedAgainInTheNextTick() {
        SpotCursor cursor = filled();
        assertEquals(
                SpotCursor.NOT_FOUND, cursor.next(0, _ -> true, _ -> SearchResult.REFUSED));
        assertTrue(cursor.isDue(1));
        assertEquals(0, cursor.next(1, _ -> true, _ -> SearchResult.PATH));
    }

    @Test
    void aSlowSearchComesToItsLastPlace() {
        SpotCursor cursor = new SpotCursor(4, 1, 40, 1_200);
        cursor.fill(LongStream.range(0, 16).toArray(), 16);
        long time = 0;
        for (int tryNumber = 0; tryNumber < 15; tryNumber++) {
            cursor.next(time, _ -> true, _ -> SearchResult.FAILED);
            time += 40;
        }
        assertEquals(15, cursor.next(time, _ -> true, _ -> SearchResult.PATH));
    }
}
```

**Decisions:** none.

---

## G7. A far hunter plans less often

**What the player sees.** Nothing changes in a chase. A big hunt no longer makes the rest of the park stand still while it waits for paths.

**Why it beats what we have.** `ChaseWalk` uses the library's rule: a new path when the block of the prey is more than 2 blocks from that of the last plan, at any distance. A Gallimimus at 8.6 blocks per second does that 3 times per second. So one far raptor asks for 3 searches per second, and 28 hunters ask for the whole budget (4 per tick = 80 per second). At 24 blocks a path end that is 6 blocks off changes the first steps by 14 degrees at most.

There is a second waste. When the way to the prey ends early, as at the foot of a pillar, the hunter comes to its end, the library's walk stops with no wait (`MoveToWalkTarget.stop`, read in the bytecode), and the next brain tick searches again for the same place.

**Rows:** CA165, CA172, CA258.

**Numbers** (calculated from the rule, with a prey that runs in a line; test `aFarHunterPlansLessThanHalfAsOftenAsANearOne`): at 4 blocks 28 plans in 10 s as today, at 24 blocks 12. The allowed drift is a quarter of the distance, at least 2 and at most 6 blocks. After a plan it waits 5 ticks, or 20 after one that does not reach the prey. A prey that has moved more than 6 blocks, or a new prey, ends each wait. Detours, refusals and the last 2 blocks of a path are not in these numbers: the GameTest below counts the real searches.

**State.** One object in `ChaseWalk`, not saved. It needs no reset: a new prey is far from the last goal.

**Fairness.** A refused search waits in the line of its animal, as today (`SearchControl`). G7 adds no second queue.

**Called from:** `D/ai/behavior/action/ChaseWalk.java`. The library's `tick` keeps the old path when `attemptNewPath` returns false, as it does today for a refused search. The speed is set again also when the path stays, so a stalker starts to run at once.

```diff
@@ -50,6 +50,12 @@
 
     private int turnTicks;
 
+    /** When a hunter plans its way again. */
+    private final ChasePace pace = new ChasePace();
+
+    /** A hunter plans the next path before it comes to the end of this one ({@link #planOn}). */
+    private boolean isPlanningOn;
+
     /**
      * The other place whose search was refused, or null for none. The next try takes the same one,
      * because a new place would lose the turn of the old one.
@@ -117,10 +123,15 @@
     @Override
     protected boolean attemptNewPath(Dinosaur animal, WalkTarget walk, boolean hasReached) {
         BlockPos goal = walk.getTarget().currentBlockPosition();
+        if (!hasReached && this.waitsWithPlan(animal, walk, goal)) {
+            return false;
+        }
         Path found = animal.getNavigation().createPath(goal, 0);
         if (SearchControl.isRefused(animal)) {
             return false;
         }
+        this.pace.notePlan(
+                animal.level().getGameTime(), goal, found != null && found.canReach());
         this.speedModifier = walk.getSpeedModifier();
         if (hasReached || (found != null && found.canReach())) {
             BrainUtil.clearMemory(animal, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);
@@ -137,6 +148,27 @@
         return this.findDetour(animal, walk, goal);
     }
 
+    /**
+     * Whether a hunter needs no new path yet: the one that it walks on still leads near enough to
+     * its prey, or there was no way to this place a moment ago ({@link ChasePace}).
+     */
+    private boolean waitsWithPlan(Dinosaur animal, WalkTarget walk, BlockPos goal) {
+        if (this.isPlanningOn || !follows(animal, animal.getTarget())) {
+            return false;
+        }
+        long now = animal.level().getGameTime();
+        if (this.path == null || this.path.isDone()) {
+            return this.pace.hasJustFailed(now, goal);
+        }
+        if (!this.pace.keepsPath(now, goal.distSqr(animal.blockPosition()), goal)) {
+            return false;
+        }
+        // The library sets the speed only with a new path. A stalker starts to run on the old one.
+        this.speedModifier = walk.getSpeedModifier();
+        animal.getNavigation().setSpeedModifier(this.speedModifier);
+        return true;
+    }
+
     /** With no path at all, the library walks to some place on the way to the target. */
     private boolean findDetour(Dinosaur animal, WalkTarget walk, BlockPos goal) {
         Vec3 place = this.detourWalk == walk ? this.detour : null;
@@ -176,7 +208,10 @@
         if (place.equals(this.lastTargetPos) || this.hasReachedTarget(animal, walk)) {
             return;
         }
-        if (this.attemptNewPath(animal, walk, false)) {
+        this.isPlanningOn = true;
+        boolean hasPath = this.attemptNewPath(animal, walk, false);
+        this.isPlanningOn = false;
+        if (hasPath) {
             this.lastTargetPos = place;
             this.startOnNewPath(animal, this.path);
         }
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/action/ChasePace.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action;

import net.minecraft.core.BlockPos;
import org.jspecify.annotations.Nullable;

/**
 * How often a hunter plans its way again while its prey runs. Far away a small change of the end of
 * the path does not matter yet, so the hunter waits longer. Near its prey it plans as before. And
 * when no way leads to the prey, it does not ask for the same place again at once. One object
 * belongs to one walk. The server thread only.
 */
final class ChasePace {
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

    /** The goal of the last plan, null before the first one. */
    private @Nullable BlockPos planned;

    private boolean isReached;
    private long nextPlanTime = Long.MIN_VALUE;

    /**
     * Notes a plan. A search that was refused is none.
     *
     * @param gameTime the time now
     * @param goal the goal of the plan
     * @param reaches whether the path reaches it
     */
    void notePlan(long gameTime, BlockPos goal, boolean reaches) {
        this.planned = goal.immutable();
        this.isReached = reaches;
        this.nextPlanTime = gameTime + (reaches ? WAIT_TICKS : FAILED_WAIT_TICKS);
    }

    /**
     * Returns whether the path that the hunter walks on is still good enough.
     *
     * @param gameTime the time now
     * @param toPreySqr the square of its distance to the prey now
     * @param goal where the prey is now
     */
    boolean keepsPath(long gameTime, double toPreySqr, BlockPos goal) {
        double drift =
                gameTime < this.nextPlanTime
                        ? MOST_DRIFT_BLOCKS
                        : allowedDrift(Math.sqrt(toPreySqr));
        return this.isNearPlanned(goal, drift);
    }

    /**
     * Returns whether the last plan to about this place did not reach it, a moment ago. A hunter
     * with no path left then waits with its next search.
     */
    boolean hasJustFailed(long gameTime, BlockPos goal) {
        return !this.isReached
                && gameTime < this.nextPlanTime
                && this.isNearPlanned(goal, LEAST_DRIFT_BLOCKS);
    }

    private boolean isNearPlanned(BlockPos goal, double blocks) {
        return this.planned != null && goal.distSqr(this.planned) <= blocks * blocks;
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

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

/** How often a hunter plans while a Gallimimus runs in a line at 8.6 blocks per second. */
class ChasePaceTest {
    private static final double PREY_STEP = 0.43;
    private static final int TEN_SECONDS = 200;

    /** Counts the plans in ten seconds, with the prey always at the same distance. */
    private static int plansAt(double distance) {
        ChasePace pace = new ChasePace();
        pace.notePlan(0, BlockPos.ZERO, true);
        int plans = 0;
        for (int tick = 1; tick <= TEN_SECONDS; tick++) {
            BlockPos prey = BlockPos.containing(tick * PREY_STEP, 0, 0);
            if (!pace.keepsPath(tick, distance * distance, prey)) {
                pace.notePlan(tick, prey, true);
                plans++;
            }
        }
        return plans;
    }

    @Test
    void aFarHunterPlansLessThanHalfAsOftenAsANearOne() {
        assertEquals(28, plansAt(4));
        assertEquals(12, plansAt(24));
    }

    @Test
    void nearThePreyTheOldLimitStays() {
        assertEquals(2, ChasePace.allowedDrift(3));
        assertEquals(4, ChasePace.allowedDrift(16));
        assertEquals(6, ChasePace.allowedDrift(60));
    }

    @Test
    void aNewPreyFarFromTheOldOneIsPlannedAtOnce() {
        ChasePace pace = new ChasePace();
        assertFalse(pace.keepsPath(0, 100, BlockPos.ZERO), "the first plan");
        pace.notePlan(0, BlockPos.ZERO, true);
        assertTrue(pace.keepsPath(1, 100, new BlockPos(5, 0, 0)));
        assertFalse(pace.keepsPath(1, 100, new BlockPos(9, 0, 0)));
    }

    @Test
    void aPlaceWithNoWayIsNotAskedAgainForASecond() {
        ChasePace pace = new ChasePace();
        pace.notePlan(100, BlockPos.ZERO, false);
        assertTrue(pace.hasJustFailed(119, new BlockPos(1, 0, 0)));
        assertFalse(pace.hasJustFailed(119, new BlockPos(3, 0, 0)), "the prey has moved");
        assertFalse(pace.hasJustFailed(120, BlockPos.ZERO));
        pace.notePlan(120, BlockPos.ZERO, true);
        assertFalse(pace.hasJustFailed(121, BlockPos.ZERO), "there is a way now");
    }
}
```

**GameTests:** the hunts that exist must pass unchanged. New:

- A raptor that starts 24 blocks behind a running sheep, once with the pace and once without. `SearchCount` gives at least 1 search and fewer than without the pace. The raptor catches the sheep in both, and not more than 20 ticks later.
- A stalking raptor whose walk target gets the sprint speed while its path stays: it runs in the next tick.
- A sheep on a pillar 4 high: at most 1 search per 20 ticks after the first path that does not reach it. The hunt ends at the same time as today.

**Decisions:** none.

---

## G8. Dinosaurs listen to music

**Open faults (Codex, confirmed):**

- `stop()` knows no source. With two jukeboxes, the end of one silences the other one for up to a second, and the act starts again.
- All animals that hear the same start call back in the same tick. The gap needs a part from the entity id.
- The test for the calls looks at one gap only, and none looks at two sources.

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

**The roar needs 4 searches, not 16 (F2.21, audit 115; rows CA32, CA54, CA404).** The plan searches a box of 60 × 20 × 60 every 5 ticks. The Tyrannosaurus warns with `roar_2` (3.92 s, 79 ticks), so that is about 16 searches per warning.

- One search when the sound starts, then one every 20 ticks while it lasts: 4 for `roar_2`. A mob that walks in later is found within a second.
- Each mob that is found gets "afraid of this roar until": end of the roar + 30 ticks. It flees on its own from then on. The next search skips it, so no flight path is made twice.
- The long `roar` (12.06 s, 242 ticks) is for fights over rank and rare moments (audit 882). There it is 13 searches instead of about 49.
- The player sees the same, but for a mob that walks in: it runs up to a second later.

**Crumbs of the real food (F2.14; rows CA38, CA152).** The plan has "plant bits" and blood drips. Vanilla's item particle (`ItemParticleOption` with `ParticleTypes.ITEM`) shows bits of the item that is eaten: beef, wheat or an apple.
- On the bite marker of the eat clip: 6 for a small and 12 for a large animal, from the mouth point (D339), spread 0.18 × 0.14 × 0.18 blocks × size.
- Made on the client from the marker and the synced food item, so it sends nothing more. Off with the particle setting "Minimal".
- Grass and leaves that are no item keep the plant bits of the plan.

## All decisions for the lead

G1-a is answered: the charge runs 6.4 blocks per second (lead, 2026-12-28). The questions below come up only if the lead picks the idea.

| | Question | Recommended |
| --- | --- | --- |
| G3-a | May raiders take eggs that players placed? | Yes, outside an Incubator |
| G3-b | Which species raid eggs? | Gallimimus, Velociraptor, Dilophosaurus |
| G4-a | Does missing shade cost anything? | No in Beta, only a look |
| G5-a | A daily food wish, shown in the hover box? | Yes, double value once per wish |
| G8-a | Do dinosaurs react to music? | Yes, look, come and call; no dance |
