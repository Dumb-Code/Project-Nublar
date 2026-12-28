# Designs: movement, eyes, water and world generation (MV1 to MV8)

Sources: `10_ror_entities_client.md` (XA) and `09_acr_client_world_data.md` (CB). All code here is written from the mechanism and the numbers, not from the mods' text. Vanilla calls were checked in the unpacked 26.2 sources. All Java blocks were compiled and their tests run in a scratch copy of the mod. The turn numbers of MV1 were checked with a Python model. Nothing ran in the game.

Not designed here, because another agent has them: the tail wave while walking, and the turn poses with lean and tail roll.

"Start value" means a number for the first playtest. A number with no other source is a guess and is marked so.

| Design | Title | Package | Switch |
|---|---|---|---|
| MV1 | A giant's turn gathers and dies away like its walk | F2.2 | `movement.turn_build_up_by_weight`, off until the lead decides (D965) |
| MV2 | Feet step as far as the turn carries them | F2.2 / F2.11 | none |
| MV3 | The water trembles before the T. rex arrives | F2.14 | `client.water_tremor`, on |
| MV4 | It follows you with its eyes before it turns its head | F2.11 | `client.eye_glance`, off until the lead decides (D745) |
| MV5 | Chunks generate faster: fossils look for a cave wall from near to far | F1.1 / BH.1 | none, same fossils |
| MV6 | Fossil formations: some land is rich in one animal | F1.1 | `fossils.formation_strength` 1 = off until the lead decides (D542) |
| MV7 | A herd on one hill reads the ground once | F2.9 | none |
| MV8 | No stop at a small bend in a lane | F2.2 | none |

---

## MV1. A giant's turn gathers and dies away like its walk

**What the player sees.** A Brachiosaurus or Tyrannosaurus that starts to turn swings round slowly at first, reaches its full turn after half a second or more, and comes to rest softly. When it changes its mind it first stops the old turn, then begins the other one. A Velociraptor stays as quick as now.

**Why it beats the plan.** F2.2 has the turning circle and the slow turn on the spot. It has no rule for how fast the turn itself builds up. Today every species reaches its top turn in 5 ticks (`MassRules.turnSpeedUp`, a fifth of the top turn per tick), but a Brachiosaurus needs 30 ticks to reach its walk. A change of side drops the old rate to 0 in one tick (`TurnEasing.yawStep`: "a previous rate the other way counts as 0"), so 20 tonnes flip from left to right between two ticks.

**Lead decision:** D965 gives every species the same build-up, in proportion to its top turn. Until he answers, `rampTicks` is 5 for all. Rules 3 and 4 do not touch D965.

**Package:** F2.2. **Rows:** XA1, XA2, XA3, XA4, XA16.

**State.** Server only, not saved, not synced: `turnRate` and `turnRateIn` exist in `Dinosaur`. Clients keep the eased yaw that they get.

**Rule.**
1. Ramp `R` = half the animal's own acceleration ticks, held in 5 to 15. From the weight classes: light and medium 5 (as today), heavy 10, titanic 15. A hunting or running animal keeps 5, so no chase gets slower.
2. Speed-up per tick = allowed turn / R. The brake uses the same number: `sqrt(2 * speedUp * degreesLeft)`, as today.
3. A rate the other way is first braked, twice as fast as it built up. An adult Brachiosaurus swings on by at most about 9 degrees at today's rate, and about 4 at the lead's slower one.
4. The time limit of a turn (`TurnGate.HALF_TURN_TICKS` = 85) becomes 1.1 times the animal's own slowest half turn. A Brachiosaurus that turns while it walks its smallest curve (radius 3.1 blocks) makes 1.2 degrees per tick, so half a turn takes 150 ticks; on the spot at the lowest Agility it takes about 113. After 85 ticks the turn counts as one with no end, although it goes on as it must. Three classes read the number: `TurnGate`, `ProgressMonitor.java:55` and `CrowdRelief.java:106`.

**Half turn times.** A half turn at rate `w` takes `180 / w + R` ticks (model: within 2 ticks). So a wished time `T` gives `w = 180 / (T - R)`. The lead's calm half turns are in an uncommitted draft (known from project memory, not from the plan): T. rex 4 s, Triceratops 6 s, Brachiosaurus 9 to 10 s, Gallimimus 2.5 s, Velociraptor 1.4 s, Dilophosaurus 2.7 s. They give 2.57, 1.64, 1.03, 4.0, 7.8 and 3.67 degrees per tick. `rateForHalfTurn` does this sum when that draft is in the plan.

**Cost at 100 animals.** Some sums per yaw change. No measurable cost.

**Config.** None new. The ramp follows `body.acceleration_ticks` of the species data.

**Called from.** `Dinosaur.setYRot` (replaces the call of the three-argument `TurnEasing.yawStep`, which stays for its tests) and `TurnGate.isTurning`:

```text
// Dinosaur.setYRot, in place of the present assignment of turnRate
double allowed = this.allowedTurnDegrees();
boolean isHurried = this.getTarget() != null || this.turnCircle().isRunning();
int ramp = TurnInertia.rampTicks(BodyMass.accelerationTicks(this), isHurried);
this.turnRate = TurnInertia.yawStep(
        Mth.wrapDegrees(yRot - this.turnYawIn), this.turnRateIn, allowed, ramp);

// TurnGate: the field turnLimitTicks is set in pass() when turnTicks is 0
this.turnLimitTicks = TurnInertia.turnLimitTicks(
        circle.slowRate(), degreesPerTick(circle.walkSpeed() / circle.leastRadius()),
        TurnInertia.rampTicks(BodyMass.accelerationTicks(this.dinosaur), false));
// isTurning(): turnTicks > 0 && turnTicks <= turnLimitTicks
// ProgressMonitor and CrowdRelief ask the TurnGate of their animal in place of the constant
```

A swimmer keeps the present step: its allowed turn is its top rate and `isHurried` can be set for it (start value).

**Honest limits.** The turn intent and the leg steps start at 0.5 degrees per tick (`TURN_STEP_DEGREES`). A Brachiosaurus at 1.03 degrees per tick is below that for its first 7 ticks and turns about 2 degrees on still feet. Lower both constants to 0.25 with this change.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/api/dinosaur/TurnInertia.java
package net.dumbcode.projectnublar.api.dinosaur;

/**
 * How the turn of an animal builds up and dies away by its weight. A heavy animal needs longer to
 * reach its full turn, and it ends the old turn before it begins one to the other side. Pure
 * arithmetic, no state.
 */
public final class TurnInertia {
    /** The shortest build-up of a turn, in ticks: that of every species before. */
    public static final int LEAST_RAMP_TICKS = 5;

    /** The longest build-up of a turn, in ticks (start value). */
    public static final int MOST_RAMP_TICKS = 15;

    /** A turn builds up in this part of the time in which the animal reaches its speed. */
    private static final int RAMP_DIVISOR = 2;

    /** A turn to the wrong side ends so many times faster than it built up (start value). */
    private static final double WRONG_WAY_BRAKE = 2;

    private static final double HALF_TURN_DEGREES = 180;

    /** A turn may last so much longer than the sum says before it counts as one with no end. */
    private static final double LIMIT_MARGIN = 1.1;

    private TurnInertia() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns how long a turn takes to reach its full rate.
     *
     * @param accelerationTicks the ticks in which the animal reaches its speed
     * @param isHurried whether it hunts or runs: then it turns as quickly as it can
     * @return the build-up in ticks, 5 to 15
     */
    public static int rampTicks(int accelerationTicks, boolean isHurried) {
        return isHurried
                ? LEAST_RAMP_TICKS
                : Math.clamp(accelerationTicks / RAMP_DIVISOR, LEAST_RAMP_TICKS, MOST_RAMP_TICKS);
    }

    /**
     * Returns the signed yaw change of this tick. It speeds up and brakes evenly, never passes the
     * wanted yaw, and brings a turn to the wrong side to 0 before it turns back.
     *
     * @param delta the rest of the turn in degrees, wrapped to -180 to 180
     * @param previousRate the signed change of the last tick, 0 from rest
     * @param allowed the most that the animal turns in this tick, in degrees, above 0
     * @param rampTicks the ticks from rest to {@code allowed}, 1 or more
     * @return the change in degrees
     */
    public static float yawStep(float delta, float previousRate, double allowed, int rampTicks) {
        if (delta == 0F) {
            return 0F;
        }
        double speedUp = allowed / rampTicks;
        double before = Math.abs(previousRate);
        boolean isOtherWay = previousRate != 0F && previousRate > 0F != delta > 0F;
        double brake = WRONG_WAY_BRAKE * speedUp;
        if (isOtherWay && before > brake) {
            return (float) Math.copySign(before - brake, previousRate);
        }
        double left = Math.abs(delta);
        double from = isOtherWay ? 0 : before;
        double braked = Math.sqrt(2 * speedUp * left);
        double rate = Math.min(Math.min(allowed, braked), from + speedUp);
        return (float) Math.copySign(Math.min(rate, left), delta);
    }

    /**
     * Returns the full turn rate that gives a half turn from rest to rest in a wished time.
     *
     * @param halfTurnTicks the wished time in ticks, more than {@code rampTicks}
     * @param rampTicks the build-up of the turn in ticks
     * @return the rate in degrees per tick
     * @throws IllegalArgumentException if the time is no longer than the build-up
     */
    public static double rateForHalfTurn(int halfTurnTicks, int rampTicks) {
        if (halfTurnTicks <= rampTicks) {
            throw new IllegalArgumentException(
                    "No half turn in %d ticks with a build-up of %d"
                            .formatted(halfTurnTicks, rampTicks));
        }
        return HALF_TURN_DEGREES / (halfTurnTicks - rampTicks);
    }

    /**
     * Returns how long an animal may turn before its turn counts as one with no end.
     *
     * @param spotRate its turn on the spot, in degrees per tick, above 0
     * @param curveRate its turn while it walks its smallest curve, in degrees per tick, above 0
     * @param rampTicks the build-up of the turn in ticks
     * @return a tenth more than the ticks of its slowest half turn
     */
    public static int turnLimitTicks(double spotRate, double curveRate, int rampTicks) {
        double rate = Math.min(spotRate, curveRate);
        return (int) Math.ceil(LIMIT_MARGIN * (HALF_TURN_DEGREES / rate + rampTicks));
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/api/dinosaur/TurnInertiaTest.java
package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TurnInertiaTest {
    private static final double BRACHIOSAURUS = 2.37;

    @Test
    void aHeavyAnimalBuildsItsTurnUpLongerAndAHuntDoesNot() {
        assertEquals(5, TurnInertia.rampTicks(6, false));
        assertEquals(5, TurnInertia.rampTicks(8, false));
        assertEquals(10, TurnInertia.rampTicks(20, false));
        assertEquals(15, TurnInertia.rampTicks(30, false));
        assertEquals(15, TurnInertia.rampTicks(400, false));
        assertEquals(5, TurnInertia.rampTicks(30, true));
    }

    @Test
    void theShortBuildUpGivesTheTurnOfBefore() {
        float[] expected = {2F, 4F, 6F, 8F, 6.325F, 3.675F};
        float left = 30F;
        float rate = 0F;
        for (float step : expected) {
            rate = TurnInertia.yawStep(left, rate, 10, 5);
            assertEquals(step, rate, 0.001F);
            left -= rate;
        }
        assertEquals(0F, left, 0.001F);
    }

    @Test
    void aTurnNeverPassesTheWantedYawAndNeverJumps() {
        float left = 90F;
        float rate = 0F;
        double most = BRACHIOSAURUS / 15 + 0.001;
        while (left > 0.0001F) {
            float next = TurnInertia.yawStep(left, rate, BRACHIOSAURUS, 15);
            assertTrue(next > 0 && next <= left, "a step of " + next + " with " + left + " left");
            assertTrue(next - rate <= most, "it jumps from " + rate + " to " + next);
            rate = next;
            left -= next;
        }
    }

    @Test
    void aTurnToTheOtherSideFirstEndsTheOldOne() {
        float rate = 2.4F;
        for (int tick = 0; tick < 5; tick++) {
            float next = TurnInertia.yawStep(-90F, rate, 2.4, 12);
            assertEquals(rate - 0.4F, next, 0.001F);
            rate = next;
        }
        for (int tick = 0; tick < 2; tick++) {
            rate = TurnInertia.yawStep(-90F, rate, 2.4, 12);
        }
        assertTrue(rate < 0, "it turns back now, not " + rate);
    }

    @Test
    void theHalfTurnTakesTheWishedTime() {
        assertHalfTurn(80, 10);
        assertHalfTurn(120, 10);
        assertHalfTurn(190, 15);
        assertHalfTurn(28, 5);
        assertThrows(IllegalArgumentException.class, () -> TurnInertia.rateForHalfTurn(5, 5));
    }

    @Test
    void theLimitIsLongerThanTheHalfTurnOfTheSlowestAnimal() {
        int onTheSpot = TurnInertia.turnLimitTicks(1.66, 5, 15);
        assertTrue(onTheSpot > ticksOfHalfTurn(1.66, 15), "limit " + onTheSpot);
        assertTrue(onTheSpot < 150, "limit " + onTheSpot);
        int inACurve = TurnInertia.turnLimitTicks(BRACHIOSAURUS, 1.2, 15);
        assertTrue(inACurve > ticksOfHalfTurn(1.2, 15), "limit " + inACurve);
    }

    private static void assertHalfTurn(int wished, int ramp) {
        int ticks = ticksOfHalfTurn(TurnInertia.rateForHalfTurn(wished, ramp), ramp);
        assertEquals(wished, ticks, 3, "ticks of the half turn");
    }

    private static int ticksOfHalfTurn(double rate, int ramp) {
        float left = 180F;
        float step = 0F;
        int ticks = 0;
        while (left > 0.0001F && ticks < 1000) {
            step = TurnInertia.yawStep(left, step, rate, ramp);
            left -= step;
            ticks++;
        }
        return ticks;
    }
}
```

**GameTest.** An adult Brachiosaurus turns 180 degrees: the yaw changes by no more than a fifteenth of its rate from tick to tick, and `isTurning` holds to the end, also at Agility -100.

---

## MV2. Feet step as far as the turn carries them

**What the player sees.** An animal that turns on the spot takes small steps while the turn starts, normal steps in the middle and small steps at the end. Its planted feet no longer skate round while the body swings over them.

**Why it beats the plan.** Today `DinoAnimator.stepRate()` plays the walk clip at three quarters of the walk for each turn, however fast the body turns. An adult Tyrannosaurus turns about 137 degrees in one cycle of its legs (2.41 per tick, 57 ticks), a Brachiosaurus about 200. So each planted foot is dragged round by 70 to 100 degrees. At the start and the end of a turn the legs march at full pace while the body hardly moves. F2.9 will plant the feet by leg placement near the camera; this rule also serves the far animals and gives F2.9 the right number of steps.

**Package:** F2.2 (pace), then F2.11. **Rows:** XA34, XA42, XA43, CB149, CB150.

**State.** Client only: one smoothed number per animal on its `DinoAnimator`.

**Rule.** `rate = degrees of the body per tick * ticks of the clip / 90`, held in 0.25 to 2. The degrees are smoothed: each tick 30 % of the new value. One leg cycle carries the body 90 degrees, 45 for each foot of a biped (start value). At the lead's half turn times (from memory, see MV1) the rate is near 1: T. rex 0.95, Triceratops 1.09, Brachiosaurus 0.92, Dilophosaurus 1.09, Gallimimus 1.67, Velociraptor 2 (the limit).

At today's turn rates the Tyrannosaurus and the Brachiosaurus step faster than now. If that looks hurried, slow the turn (MV1), not the legs.

**Cost at 100 animals.** Three multiplications per tick.

**Called from.** `DinoAnimator.followTurn()`: replace `this.stepRate = stepRate()` by the block below, and delete `STEP_TURN_PACE` and `stepRate()`. `legRate(...)` and its test stay.

```text
float bodyTurn = Mth.degreesDifferenceAbs(this.dinosaur.yBodyRotO, this.dinosaur.yBodyRot);
if (this.turn != TurnIntent.NONE) {
    this.stepping = true;
    this.turnPace.follow(bodyTurn);
    this.stepRate = this.turnPace.rate(this.clips.walkClip().cycleTicks());
} else {
    this.turnPace.rest();
    // then the present test that ends the stepping
}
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

    /** The slowest and the fastest pace of the steps, as a rate of the clip (start values). */
    static final double SLOWEST = 0.25;

    static final double FASTEST = 2;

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
     * Returns the rate at which the walk clip steps through the turn.
     *
     * @param cycleTicks the length of the clip in ticks; 0 or less when it is not known
     * @return the rate, 0.25 to 2; 1 for a clip with no known length
     */
    double rate(int cycleTicks) {
        if (cycleTicks <= 0) {
            return 1;
        }
        return Math.clamp(
                this.degreesPerTick * cycleTicks / DEGREES_PER_CYCLE, SLOWEST, FASTEST);
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/entity/dinosaur/animation/TurnPaceTest.java
package net.dumbcode.projectnublar.entity.dinosaur.animation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TurnPaceTest {
    @Test
    void oneCycleOfTheLegsCarriesTheBodyNinetyDegrees() {
        TurnPace pace = new TurnPace();
        double turned = 0;
        double cycles = 0;
        for (int tick = 0; tick < 40; tick++) {
            pace.follow(3);
            turned += 3;
            cycles += pace.rate(30) / 30;
        }
        assertEquals(TurnPace.DEGREES_PER_CYCLE, turned / cycles, 0.01);
    }

    @Test
    void theStepsGetSlowerWithTheTurnAndDoNotJump() {
        TurnPace pace = new TurnPace();
        pace.follow(3);
        double before = pace.rate(30);
        for (int tick = 0; tick < 20; tick++) {
            pace.follow(0.5);
            double now = pace.rate(30);
            assertTrue(now <= before, "faster in a slower turn");
            assertTrue(before - now <= 0.31, "it jumps from " + before + " to " + now);
            before = now;
        }
        assertEquals(TurnPace.SLOWEST, before, 0.0001);
    }

    @Test
    void theRateHasLimits() {
        TurnPace pace = new TurnPace();
        pace.follow(30);
        assertEquals(TurnPace.FASTEST, pace.rate(40));
        assertEquals(1, pace.rate(0), "a clip with no known length");
    }

    @Test
    void anewTurnForgetsTheLastOne() {
        TurnPace pace = new TurnPace();
        pace.follow(6);
        pace.rest();
        pace.follow(1.5);
        assertEquals(0.5, pace.rate(30), 0.0001);
    }
}
```

---

## MV3. The water trembles before the T. rex arrives

**What the player sees.** A player stands beside a cauldron of water or a pond. Small rings start on the water, stop, and start again, in time with steps that he cannot hear yet. Then the ground shakes and the Tyrannosaurus walks out of the trees. An adult Triceratops and an adult Brachiosaurus do the same.

**Why it beats the plan.** The feature spec ("Water ripples near large animals": yes for T. rex, Triceratops, Brachiosaurus) and the art list ("Ripples when a large dinosaur is near water", F2.14) promise it, but F2.14 only has rules for a body part that crosses the water (D339). No rule exists for footfalls beside water. The first weak rings show at about 27 blocks and the step sound at 20, so they are a real warning.

**Package:** F2.14. **Rows:** CB152, CB205, XA68, XA144 (its fault avoided: nothing is spawned per frame).

**State.** Client only, nothing saved, no packet.

**Rule.**
1. **Footfall.** Each client tick the leg clock says how far the walk clip goes. A foot lands when the clip passes its landing phase, which `WalkLegs.Step.lands` already has for all six species. So no clip needs a footstep key, and dust and step sounds (D340, D358) can use the same moment in place of a random one.
2. **Wave.** A footfall of an adult of the three species within 32 blocks of the camera starts one ring. It runs out at 1.6 blocks per tick (guess: it reads as "just after the step").
3. **Strength** at distance `d`: `(1 - d / 32)^2`. Below 0.02, which is beyond about 27 blocks, nothing shows.
4. **Water near the camera.** Still water with air above and water cauldrons within 8 blocks sideways, 3 below and 2 above. The list is read again every 20 ticks and only when a ring needs it: about 1,700 block reads per second at most, and none with no giant near.
5. **Sprites.** They come out of the shared F2.14 water budget of 16 per tick, nearest first, together with splashes and wakes. A cauldron always answers within about 13 blocks, and at 24 blocks to about one step in five.
6. Until the ripple sprite of the art list exists, vanilla's fishing wake is used.

**A line of the plan that must change.** F2.14 says that a ring starts "only when" a part of the body crosses the surface. It needs the second case: the step of a giant beside the water.

**Config.** `client.water_tremor` (on). Range and speed are constants.

**Cost at 100 animals.** One phase test per walking animal and tick (4 subtractions). A ring costs one pass over the cell list (at most 320 cells are kept) per tick for at most 21 ticks, and at most 8 rings live.

**Called from.** `DinoAnimator.clientTick()` after `this.legClock.tick(legRate())`, and in `movement(...)` after `followLegs` to line the phase up with the drawn clip. Client start: `FootfallHook.listener = WaterTremor::landed` beside `VehicleClientInit.init()`; `WaterTremor.clientTick(minecraft)` at the end of the client tick beside `WorkLoops.clientTick` on both loaders. `landingPhases` is made once per model in `followModel()` from `WalkLegs.of(...)`, in the order of `Leg.values()`.

```text
// DinoAnimator.clientTick
int cycle = clips.walkClip().cycleTicks();
if (legsMove() && cycle > 0) {
    int feet = this.footfalls.landed(this.legClock.at(0), this.legClock.at(1), cycle, this.landingPhases);
    if (feet != 0) {
        FootfallHook.listener.landed(this.dinosaur, feet);
    }
}
// DinoAnimator.movement, when a frame draws the walk; phase = clipTime / clip length, as Stance does
this.footfalls.align(phase, this.legClock.at(state.renderState().getPartialTick()), cycle);
```

**Honest limits.** The phases are measured for the walk clips. In a run the number of footfalls is right, but the moment can be off by a part of a step until the run clips are measured with the tool of `StandingFeetTest`. An animal that no frame draws keeps its own count, so its rings come at the right pace.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/animation/Footfalls.java
package net.dumbcode.projectnublar.entity.dinosaur.animation;

/**
 * Tells in which tick a foot of a walking animal lands. It counts with the clock of the legs, so it
 * also works for an animal that no frame draws, and it needs no key in a clip. Client thread only.
 */
final class Footfalls {
    /** How far the drawn clip is ahead of the clock, as a part of the clip. */
    private double offset;

    /**
     * Lines the count up with the clip that a frame shows. Call it on each frame of the walk.
     *
     * @param shownPhase the place in the clip, 0 to 1
     * @param clockTicks the clock of the legs on that frame, in ticks of the clip
     * @param cycleTicks the length of the clip in ticks, above 0
     */
    void align(double shownPhase, double clockTicks, int cycleTicks) {
        this.offset = shownPhase - clockTicks / cycleTicks;
    }

    /**
     * Returns the feet that land between two times of the clock.
     *
     * @param fromTicks the clock at the start of the tick, in ticks of the clip
     * @param toTicks the clock at the end of the tick, not below {@code fromTicks}
     * @param cycleTicks the length of the clip in ticks, above 0
     * @param lands the phase in which each foot lands, 0 to 1, at most 32 feet
     * @return one bit for each foot that lands, by its place in {@code lands}
     */
    int landed(double fromTicks, double toTicks, int cycleTicks, double[] lands) {
        double from = this.offset + fromTicks / cycleTicks;
        double to = this.offset + toTicks / cycleTicks;
        int feet = 0;
        for (int foot = 0; foot < lands.length; foot++) {
            if (Math.floor(to - lands[foot]) > Math.floor(from - lands[foot])) {
                feet |= 1 << foot;
            }
        }
        return feet;
    }
}
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/animation/FootfallHook.java
package net.dumbcode.projectnublar.entity.dinosaur.animation;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;

/**
 * Who hears the footfalls of the dinosaurs on the client. The client sets the listener when it
 * starts, so this package names no client class. On a dedicated server nothing calls it.
 */
public final class FootfallHook {
    /** What happens when feet land. Set once at the start, then used on the client thread. */
    public static Listener listener = (animal, feet) -> {};

    private FootfallHook() {
        throw new AssertionError("No instances");
    }

    /** Takes the footfalls of one tick. */
    @FunctionalInterface
    public interface Listener {
        /**
         * One or more feet of an animal land in this tick.
         *
         * @param animal the animal, on the client
         * @param feet one bit for each foot
         */
        void landed(Dinosaur animal, int feet);
    }
}
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/client/particle/TremorWave.java
package net.dumbcode.projectnublar.client.particle;

/**
 * One ring that a heavy footfall sends out over the ground. Water that it reaches trembles.
 *
 * @param x the place of the footfall along x
 * @param y its height
 * @param z its place along z
 * @param startTick the client tick in which the foot landed
 */
record TremorWave(double x, double y, double z, long startTick) {
    /** Water further than this from the foot stays still, in blocks (start value). */
    static final double RANGE_BLOCKS = 32;

    /** How fast the ring runs out, in blocks per tick (guess). */
    static final double BLOCKS_PER_TICK = 1.6;

    /** A weaker tremble is not worth a sprite. */
    static final double WEAKEST = 0.02;

    /** Returns the distance of a place from the footfall, in blocks. */
    double distanceTo(double toX, double toY, double toZ) {
        double dx = toX - this.x;
        double dy = toY - this.y;
        double dz = toZ - this.z;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    /** Returns whether the ring crosses a distance in this tick. */
    boolean reaches(double distance, long tick) {
        double outer = (tick - this.startTick + 1) * BLOCKS_PER_TICK;
        return distance <= outer && distance > outer - BLOCKS_PER_TICK;
    }

    /** Returns whether the ring has left its range. */
    boolean isOver(long tick) {
        return (tick - this.startTick) * BLOCKS_PER_TICK > RANGE_BLOCKS;
    }

    /** Returns how much water trembles at a distance: 1 at the foot, 0 from the range on. */
    static double strength(double distance) {
        double near = Math.max(0, 1 - distance / RANGE_BLOCKS);
        double strength = near * near;
        return strength < WEAKEST ? 0 : strength;
    }
}
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/client/particle/WaterTremor.java
package net.dumbcode.projectnublar.client.particle;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Iterator;
import java.util.Set;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;

/**
 * The rings on still water and in water cauldrons near the player when a giant steps. Client thread
 * only. With no giant near it reads no block.
 */
public final class WaterTremor {
    /** The species whose footfalls the water shows (feature spec, "Water ripples"). */
    private static final Set<String> GIANTS =
            Set.of("tyrannosaurus_rex", "triceratops", "brachiosaurus");

    private static final int CELL_RADIUS = 8;
    private static final int CELLS_BELOW = 3;
    private static final int CELLS_ABOVE = 2;
    /** Room for one full layer of water, 17 by 17 cells. */
    private static final int MOST_CELLS = 320;
    private static final int MOST_WAVES = 8;
    private static final int CELL_LIFE_TICKS = 20;

    /** The water sprites of one tick over all animals (F2.14). */
    private static final int MOST_SPRITES = 16;

    /** A cell of open water answers with this share of the strength as its chance. */
    private static final double OPEN_WATER_CHANCE = 0.5;

    /** A cauldron is one cell alone, so it answers more surely. */
    private static final double CAULDRON_CHANCE = 3;

    /** Room for a sprite inside the walls of a cauldron, in blocks. */
    private static final double CAULDRON_SPREAD = 0.5;

    private static final double LIFT = 0.02;

    private static final ArrayDeque<TremorWave> WAVES = new ArrayDeque<>(MOST_WAVES);
    private static final long[] CELLS = new long[MOST_CELLS];
    private static final double[] SURFACES = new double[MOST_CELLS];
    private static final boolean[] CAULDRONS = new boolean[MOST_CELLS];

    private static int cellCount;
    private static long cellsTick;
    private static long tick;

    private WaterTremor() {
        throw new AssertionError("No instances");
    }

    /**
     * Starts a ring for the footfall of a giant near the camera. {@code FootfallHook} calls it.
     *
     * @param animal the animal whose feet land
     * @param feet one bit for each foot; two feet in one tick make one ring
     */
    public static void landed(Dinosaur animal, int feet) {
        if (feet == 0
                || !animal.isAdult()
                || !GIANTS.contains(EntityType.getKey(animal.getType()).getPath())) {
            return;
        }
        Vec3 camera = Minecraft.getInstance().gameRenderer.mainCamera().position();
        double reach = TremorWave.RANGE_BLOCKS + CELL_RADIUS;
        if (animal.distanceToSqr(camera) > reach * reach) {
            return;
        }
        if (WAVES.size() == MOST_WAVES) {
            WAVES.removeFirst();
        }
        WAVES.addLast(new TremorWave(animal.getX(), animal.getY(), animal.getZ(), tick));
    }

    /**
     * Runs at the end of each client tick.
     *
     * @param minecraft the game
     */
    public static void clientTick(Minecraft minecraft) {
        ClientLevel level = minecraft.level;
        if (level == null) {
            WAVES.clear();
            cellCount = 0;
            return;
        }
        if (minecraft.isPaused()) {
            return;
        }
        if (!WAVES.isEmpty()) {
            if (cellCount == 0 || tick - cellsTick >= CELL_LIFE_TICKS) {
                findCells(level, minecraft.gameRenderer.mainCamera().position());
            }
            runWaves(level);
        }
        tick++;
    }

    private static void runWaves(ClientLevel level) {
        int sprites = MOST_SPRITES;
        for (Iterator<TremorWave> waves = WAVES.iterator(); waves.hasNext(); ) {
            TremorWave wave = waves.next();
            if (wave.isOver(tick)) {
                waves.remove();
                continue;
            }
            for (int cell = 0; cell < cellCount && sprites > 0; cell++) {
                if (tremble(level, wave, cell)) {
                    sprites--;
                }
            }
        }
    }

    /** Draws a small ring on one cell when the wave crosses it now, and returns whether it did. */
    private static boolean tremble(ClientLevel level, TremorWave wave, int cell) {
        double x = BlockPos.getX(CELLS[cell]) + 0.5;
        double z = BlockPos.getZ(CELLS[cell]) + 0.5;
        double distance = wave.distanceTo(x, SURFACES[cell], z);
        if (!wave.reaches(distance, tick)) {
            return false;
        }
        boolean isCauldron = CAULDRONS[cell];
        double chance =
                TremorWave.strength(distance) * (isCauldron ? CAULDRON_CHANCE : OPEN_WATER_CHANCE);
        if (level.getRandom().nextDouble() >= chance) {
            return false;
        }
        double spread = isCauldron ? CAULDRON_SPREAD : 1;
        double toX = x + (level.getRandom().nextDouble() - 0.5) * spread;
        double toZ = z + (level.getRandom().nextDouble() - 0.5) * spread;
        level.addParticle(ParticleTypes.FISHING, toX, SURFACES[cell] + LIFT, toZ, 0, 0, 0);
        return true;
    }

    private static void findCells(ClientLevel level, Vec3 camera) {
        cellCount = 0;
        cellsTick = tick;
        Arrays.fill(CAULDRONS, false);
        BlockPos centre = BlockPos.containing(camera);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dy = CELLS_ABOVE; dy >= -CELLS_BELOW; dy--) {
            for (int dx = -CELL_RADIUS; dx <= CELL_RADIUS; dx++) {
                for (int dz = -CELL_RADIUS; dz <= CELL_RADIUS; dz++) {
                    if (cellCount == MOST_CELLS) {
                        return;
                    }
                    pos.setWithOffset(centre, dx, dy, dz);
                    addCell(level, pos);
                }
            }
        }
    }

    private static void addCell(ClientLevel level, BlockPos.MutableBlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.is(Blocks.WATER_CAULDRON)) {
            // Vanilla fills a cauldron to 6 pixels and 3 more for each level.
            double height = (6 + 3 * state.getValue(LayeredCauldronBlock.LEVEL)) / 16.0;
            keep(pos, height, true);
            return;
        }
        FluidState fluid = state.getFluidState();
        if (fluid.is(FluidTags.WATER) && fluid.isSource()) {
            double height = fluid.getOwnHeight();
            pos.setY(pos.getY() + 1);
            boolean isOpen = level.getBlockState(pos).isAir();
            pos.setY(pos.getY() - 1);
            if (isOpen) {
                keep(pos, height, false);
            }
        }
    }

    private static void keep(BlockPos pos, double height, boolean isCauldron) {
        CELLS[cellCount] = pos.asLong();
        SURFACES[cellCount] = pos.getY() + height;
        CAULDRONS[cellCount] = isCauldron;
        cellCount++;
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/entity/dinosaur/animation/FootfallsTest.java
package net.dumbcode.projectnublar.entity.dinosaur.animation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class FootfallsTest {
    /** The landing phases of the left and the right foot of the Tyrannosaurus walk. */
    private static final double[] TYRANNOSAURUS = {0.948, 0.453};

    @Test
    void eachFootLandsOnceInEachCycle() {
        for (double rate : new double[] {0.3, 1, 1.7}) {
            Footfalls footfalls = new Footfalls();
            int left = 0;
            int right = 0;
            int ticks = (int) Math.round(10 * 40 / rate);
            for (int tick = 0; tick < ticks; tick++) {
                int feet = footfalls.landed(tick * rate, (tick + 1) * rate, 40, TYRANNOSAURUS);
                left += feet & 1;
                right += feet >> 1 & 1;
            }
            assertEquals(10, left, "left at rate " + rate);
            assertEquals(10, right, "right at rate " + rate);
        }
    }

    @Test
    void aStandingAnimalHasNoFootfall() {
        assertEquals(0, new Footfalls().landed(38, 38, 40, TYRANNOSAURUS));
    }

    @Test
    void theDrawnClipMovesTheMomentOfTheLanding() {
        Footfalls footfalls = new Footfalls();
        // The clock is at 0 while the frame shows the clip just before the left foot lands.
        footfalls.align(0.93, 0, 40);
        assertEquals(1, footfalls.landed(0, 1, 40, TYRANNOSAURUS));
        assertEquals(0, footfalls.landed(1, 2, 40, TYRANNOSAURUS));
    }

    @Test
    void aFrameInTheMiddleOfATickMakesNoSecondFootfall() {
        Footfalls footfalls = new Footfalls();
        int count = 0;
        for (int tick = 0; tick < 40; tick++) {
            count += footfalls.landed(tick, tick + 1, 40, TYRANNOSAURUS) & 1;
            footfalls.align((tick + 0.5) / 40, tick + 0.5, 40);
        }
        assertEquals(1, count);
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/client/particle/TremorWaveTest.java
package net.dumbcode.projectnublar.client.particle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TremorWaveTest {
    private static final TremorWave WAVE = new TremorWave(0, 64, 0, 100);

    @Test
    void theRingCrossesEachPlaceOnceAndTheNearOneFirst() {
        assertEquals(1, crossings(5));
        assertEquals(1, crossings(31.5));
        assertTrue(WAVE.reaches(1, 100));
        assertFalse(WAVE.reaches(20, 100));
        assertTrue(WAVE.reaches(20, 112));
    }

    @Test
    void theTrembleGetsWeakerWithTheDistance() {
        assertEquals(1, TremorWave.strength(0));
        assertEquals(0.25, TremorWave.strength(16), 0.0001);
        assertEquals(0, TremorWave.strength(30));
        assertEquals(0, TremorWave.strength(100));
    }

    @Test
    void theRingEndsAtItsRange() {
        assertFalse(WAVE.isOver(120));
        assertTrue(WAVE.isOver(121));
    }

    private static int crossings(double distance) {
        int count = 0;
        for (long tick = WAVE.startTick(); !WAVE.isOver(tick); tick++) {
            count += WAVE.reaches(distance, tick) ? 1 : 0;
        }
        return count;
    }
}
```

**Client GameTest.** A water cauldron, an adult T. rex that walks past at 12 blocks: at least one wake sprite over the cauldron in 200 ticks. A Gallimimus on the same way: none.

---

## MV4. It follows you with its eyes before it turns its head

**What the player sees.** A resting or slow animal within 16 blocks moves its pupils toward a player who walks past. The head look of F2.11 waits until the player leaves the side of its view: until then only the eyes move.

**Why it beats the plan.** F2.11 has "head goes first" and blinking (D745). Moving pupils wait because no model has a pupil bone. This needs no bone and no new art: the pupil is one or two dark columns in an eye of 4 to 5 columns, so code can move it by one texel in the existing eye picture. It is a small effect. At more than 16 blocks a texel cannot be seen, so nothing is drawn there.

**Lead decision:** D745 says that moving pupils wait. Until he answers, `client.eye_glance` stays off.

**Package:** F2.11. **Rows:** CB193, CB155.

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
        assertArrayEquals(
                new int[] {0, 0, I, P, 0}, PupilShift.shift(layer, 7, 1, 1, 5, 1, 1));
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

**Why it beats the plan.** `AirSeek.find` reads the whole chunk and depth band for each vein that seeks a cave wall: 18 x 18 x (band + 2) positions, 12,000 to 17,000 for the Tyrannosaurus and Dilophosaurus bands. 47 % of the veins seek. Each read goes through the structure guard and the world generation region. The mod's own `NearestBlock` (used by the animals) already skips sections by their palette and stops when nothing nearer can come. This is the same idea for world generation.

**Package:** F1.1, measured in BH.1. **Rows:** CB28, CB31, CB77.

**State.** None. Same result, bit for bit: ties still go to the first air in the old scan order, then to the first direction.

**Steps.**
1. Cut the search shell into its chunk sections. Skip a section whose palette holds no air (`LevelChunkSection.maybeHas`). Most stone sections end here with no block read.
2. Sort the parts by the nearest distance that a site of the part can have. Stop at the first part that is further than the best site.
3. Inside a part, skip a position whose six neighbours are all further than the best site: the nearest neighbour has the squared distance `d2 - 2 * max(|dx|, |dy|, |dz|) + 1`.

**Measured in Java** (both versions of the class, 200 made-up worlds for each of 12 settings, the same site in all 2,400 searches). Time for one search, today against new:

| Band | Air 6.6 % | Middle | Most air |
|---|---|---|---|
| 10 layers | 31.0 to 9.7 µs | - | 25.4 to 1.0 µs |
| 53 layers | 134 to 19.1 µs | 120.6 to 9.7 µs | 115.8 to 3.5 µs |

With air in the band the new search is 3 to 33 times faster. The test reads a plain array. In the game each read costs more (structure guard, chunk region), and the search is one part of making a chunk. So the gain for a whole chunk is not known: profile it with a fixed seed in BH.1 before a number goes in a changelog.

**Called from.** `AirSeek.find` keeps its signature. `AmberOreFeature.LevelGround` gets one method, and `StructureGuard.heldChunk` becomes package-private:

```text
// AmberOreFeature.LevelGround
@Override
public boolean mayHoldAir(int sectionX, int sectionY, int sectionZ) {
    var chunk = StructureGuard.heldChunk(level, sectionX, sectionZ, ChunkStatus.EMPTY);
    if (chunk == null) {
        return false; // The guard blocks every read there, so no air is found in it.
    }
    int index = chunk.getSectionIndexFromSectionY(sectionY);
    return index >= 0 && index < chunk.getSectionsCount()
            && chunk.getSection(index).maybeHas(BlockState::isAir);
}
```

In `AirSeekTest.theSearchReadsEachPositionOnce` the last line becomes `assertTrue(read.size() <= 18 * 18 * (area.getYSpan() + 2))`. All other tests stay.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/worldgen/AirSeek.java
package net.dumbcode.projectnublar.worldgen;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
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
         * three numbers are section coordinates.
         */
        default boolean mayHoldAir(int sectionX, int sectionY, int sectionZ) {
            return true;
        }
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
            boolean isBetter =
                    distance < nearest || distance == nearest && airIndex < bestAir;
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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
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
            var caves = new Caves(caves(random, area));
            assertEquals(
                    fullScan(caves, area, origin),
                    AirSeek.find(caves, area, origin),
                    "round " + round);
        }
    }

    @Test
    void aSectionWithNoAirIsNotRead() {
        var origin = new BlockPos(8, 8, 8);
        var area = AirSeek.area(origin, 0, 47);
        var caves = new Caves(Set.of(new BlockPos(8, 40, 8)));
        assertEquals(new BlockPos(8, 39, 8), AirSeek.find(caves, area, origin));
        assertTrue(caves.reads <= 16 * 16 * 16, "it read " + caves.reads + " positions");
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
        private final Set<SectionPos> sections = new HashSet<>();
        private int reads;

        Caves(Set<BlockPos> air) {
            this.air = air;
            for (var pos : air) {
                sections.add(SectionPos.of(pos));
            }
        }

        @Override
        public boolean isCaveAir(BlockPos pos) {
            reads++;
            return air.contains(pos);
        }

        @Override
        public boolean isSite(BlockPos pos) {
            // Some stone is no host, so the nearest wall is not always a site.
            return !air.contains(pos) && Math.floorMod(pos.hashCode(), 7) != 0;
        }

        @Override
        public boolean mayHoldAir(int sectionX, int sectionY, int sectionZ) {
            return sections.contains(SectionPos.of(sectionX, sectionY, sectionZ));
        }
    }
}
```

---

## MV6. Fossil formations: some land is rich in one animal

**What the player sees.** One valley gives mostly Triceratops fossils, the next hills mostly Tyrannosaurus. A player who needs one species looks for its land, marks it on his map and comes back. Two players on a server find different animals and have a reason to trade.

**Why it beats the plan.** Today each vein picks a species of its period with equal chance (D542), so all land of one biome group is the same and more digging in any place gives the same mix. Digsites (F4.1) are single places; this makes the ordinary ores a reason to travel.

**Lead decision:** D542 says equal chance. Until he answers, the strength is 1 and nothing changes: with 1 the pick draws the same random number as today, so seeds keep their fossils.

**Package:** F1.1. **Rows:** XA102, CB53, CB70, CB82.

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

## MV7. A herd on one hill reads the ground once

**What the player sees.** A herd on a slope keeps its feet on the ground at the same frame rate as on flat land.

**Why it beats the plan.** F2.9 reads 5 points of ground per foot (D381) for each animal near the camera. 20 Triceratops that graze together read the same block columns again and again. Alex's Caves Revitalized keeps the last answer per foot; one shared table does the same for all animals, needs no object per foot and also knows flat ground.

**Package:** F2.9. **Rows:** CB170, CB173, XA163.

**State.** Client only: one table of 4,096 places, about 64 KB, for the level of the client. Cleared when the level changes.

**Rule.** The table keeps the collision shapes of a column, not one height. So each of the 5 points of a foot (D381) still gets its own exact height, also on the two halves of a stair. The key is the column and a height band of 4 blocks, so a bridge and the ground under it have two answers. An answer holds for 10 ticks (start value): a broken block under a foot is seen after half a second at most. Two columns that share a place in the table only cost one more read.

**Cost at 100 animals.** 20 near animals with 4 feet and 5 points: 400 look-ups per solve. The table turns most of the block reads into one array read. The real share must be measured in BH.1 with a herd of 20 on a slope.

**Called from.** The ground sampler of F2.9 (`sample(level, x, z, nearY)`), in place of its direct block reads; `clear()` from the client's level change.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/client/renderer/detail/GroundTable.java
package net.dumbcode.projectnublar.client.renderer.detail;

import java.util.Arrays;

/**
 * The ground that the feet of all near animals asked for in the last ticks. Animals on the same
 * ground share one read of its blocks. Client thread only.
 *
 * @param <T> what a column holds: the collision shapes near one height, from which each point of a
 *     foot takes its own exact height
 */
public final class GroundTable<T> {
    /** How long an answer holds, in ticks (start value). */
    static final int LIFE_TICKS = 10;

    private static final int PLACES = 4096;
    private static final int BAND_SHIFT = 2;
    private static final long NO_KEY = Long.MIN_VALUE;

    private final long[] keys = new long[PLACES];
    private final long[] ticks = new long[PLACES];
    private final Object[] grounds = new Object[PLACES];

    /** Creates an empty table. */
    public GroundTable() {
        clear();
    }

    /**
     * Reads the ground from the blocks of the level.
     *
     * @param <T> what a column holds
     */
    @FunctionalInterface
    public interface Reader<T> {
        /**
         * Returns the ground in one column.
         *
         * @param x the block column along x
         * @param z the block column along z
         * @param nearY the height near which the foot is, in whole blocks
         */
        T read(int x, int z, int nearY);
    }

    /**
     * Returns the ground in a column, from the table when it is there.
     *
     * @param x the block column along x
     * @param z the block column along z
     * @param nearY the height near which the foot is, in whole blocks
     * @param tick the client tick
     * @param reader reads the blocks when the table has no answer
     */
    @SuppressWarnings("unchecked") // Only this method writes the array, and it writes a T.
    public T ground(int x, int z, int nearY, long tick, Reader<T> reader) {
        long key = key(x, z, nearY >> BAND_SHIFT);
        int place = place(key);
        if (this.keys[place] != key || tick - this.ticks[place] >= LIFE_TICKS) {
            this.grounds[place] = reader.read(x, z, nearY);
            this.keys[place] = key;
            this.ticks[place] = tick;
        }
        return (T) this.grounds[place];
    }

    /** Forgets every answer. Call it when the client gets another level. */
    public void clear() {
        Arrays.fill(this.keys, NO_KEY);
        Arrays.fill(this.grounds, null);
    }

    /** 26 bits for each column and 12 for the height band: no two columns of a world are equal. */
    private static long key(int x, int z, int band) {
        return (x & 0x3FFFFFFL) << 38 | (z & 0x3FFFFFFL) << 12 | band & 0xFFFL;
    }

    private static int place(long key) {
        long mixed = key * 0x9E3779B97F4A7C15L;
        return (int) (mixed >>> 52);
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/client/renderer/detail/GroundTableTest.java
package net.dumbcode.projectnublar.client.renderer.detail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GroundTableTest {
    private int reads;

    private Double slope(int x, int z, int nearY) {
        this.reads++;
        return 64 + x * 0.5 + z * 0.25;
    }

    @Test
    void aHerdOnTheSameGroundReadsItOnce() {
        GroundTable<Double> table = new GroundTable<>();
        for (int animal = 0; animal < 20; animal++) {
            assertEquals(69, table.ground(8, 4, 64, 100, this::slope));
        }
        assertEquals(1, this.reads);
    }

    @Test
    void anAnswerIsReadAgainAfterItsTime() {
        GroundTable<Double> table = new GroundTable<>();
        table.ground(8, 4, 64, 100, this::slope);
        table.ground(8, 4, 64, 109, this::slope);
        assertEquals(1, this.reads);
        table.ground(8, 4, 64, 110, this::slope);
        assertEquals(2, this.reads);
    }

    @Test
    void everyColumnGetsItsOwnAnswer() {
        GroundTable<Double> table = new GroundTable<>();
        for (int x = -60; x < 60; x++) {
            for (int z = -60; z < 60; z++) {
                assertEquals(
                        64 + x * 0.5 + z * 0.25, table.ground(x, z, 64, 100, this::slope));
            }
        }
    }

    @Test
    void aBridgeAndTheGroundUnderItHaveTwoAnswers() {
        GroundTable<Double> table = new GroundTable<>();
        assertEquals(80, table.ground(0, 0, 80, 100, (x, z, y) -> (double) y));
        assertEquals(64, table.ground(0, 0, 64, 100, (x, z, y) -> (double) y));
    }
}
```

---

## MV8. No stop at a small bend in a lane

**What the player sees.** A large dinosaur in a forest or a fenced lane goes on at nearly its full walk through a gentle bend. It stops and steps round only for a real corner. Today it stops at each bend above 15 degrees when the ground is tight and it has room to turn.

**Why it beats the plan.** `TurnGate.decide` uses one number, 15 degrees, for "stop" and for "go on". So a path with a 20 degree bend every few blocks makes it stop, turn and start again, and a heavy animal needs up to 30 ticks for each start. Two numbers end that.

**Package:** F2.2. **Rows:** XA10, XA34.

**State.** None new: `TurnGate.verdict()` of the last tick is there.

**Rule.** In tight ground with room and no danger ahead the animal stops for more than 35 degrees (start value). Up to that it walks on through the bend at the share that the gate already has (`walkingTurnShare`: 0.92 at 35 degrees). Once it steps round, it goes on to 15 degrees, as now. An edge, water or a hazard ahead stops it at 15, as now. A wall on the curve still makes it turn on the spot (`onClosedCurve` runs after this), so it does not rub along a fence.

**Cost.** None.

**Called from.** `TurnGate.decide`, in place of `if (hasRoom) return STEP_TURN`; `pass` gives `this.verdict == Verdict.STEP_TURN` as the new last argument. `BendBrake.isTurnOnTheSpot` must use the same `TurnPause.STOPS_FOR` in tight ground, else the animal brakes for a stop that does not come.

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
| Does the turn of a heavy animal build up over 10 to 15 ticks in place of 5 (D965 has one rule for all)? | Yes. Hunting and running animals keep the quick turn | off |
| How far away does a giant's step move water? | A range of 32 blocks: the first weak rings show at about 27, before the step sound (20 blocks) | nothing decided yet; 32 is the start value of MV3 |
| May the pupils move now, by one texel, with no new art (D745 says they wait)? | Yes, within 16 blocks | off |
| Shall land have a favoured fossil species (D542 says equal chance)? | Yes, 3 times as often, in pieces of about 256 blocks | off (strength 1) |
