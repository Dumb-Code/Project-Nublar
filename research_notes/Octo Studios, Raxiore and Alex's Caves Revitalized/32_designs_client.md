# Designs: client, animation and effects (B1 to B6)

Six designs from the ledger `22_ledger_client_effects_clips.md`, strongest first. All code here is Nublar's own; the other mods gave only the idea and the measured numbers. The Java blocks were compiled and tested in a scratch copy of the mod; nothing ran in the game. The vanilla names were read in the 26.2 sources, the GeckoLib calls in Nublar's own classes.

| Design | What the player sees | Package |
|---|---|---|
| B1 | The tail of a walking T. rex, Velociraptor and Triceratops swings as a wave, in time with the legs | F2.11 |
| B2 | A walking animal bends its body into a turn, and its tail rolls; a small lean is ready | F2.11 (lean: D337) |
| B3 | A T. rex bows its whole body to look down at the player | F2.11 |
| B4 | A roar shakes the screen as long as it is loud, and the shake tells where the giant stands | F2.14 |
| B5 | Any food fits the jaw that carries it | F2.13 (D760) |
| B6 | A fast swipe leaves a round arc, not a polygon | F2.14 |

Rules for all of them:

- They follow the layer rules of F2.11 (backlog 6035 and 6036): state steps on the client tick, a frame only reads it, and a layer starts at rest when the animal comes into view, after a move of more than 16 blocks in a tick and after a pause of more than 10 ticks.
- They end at 32 blocks with the other layers (backlog 6090), and at death (audit 90).
- No design needs a new clip, a shader, a library or a synced value.
- Angles are in degrees of the clip files: `+x` looks down, `+y` turns the front to the animal's right and a tail tip to its left, `+z` leans to the left. GeckoLib negates x and y on load, so `ThroatBones` negates them too.
- The hips of the T. rex, Velociraptor, Dilophosaurus, Gallimimus and Triceratops do not carry the legs: in the model files the thighs hang on the root. So a small turn of the hips moves no foot. Only the front legs of the Brachiosaurus hang on its hips. B2 and B3 leave its hips alone.
- Parts of the body bend no more than the bend budget of F2.9 (backlog 5689). That table does not exist yet. Until then the limit is what the artist's own poses use: 10 degrees per tail joint and 5 degrees of lean.

## B1. The tail of a walking giant swings with its legs

**What the player sees.** The tail of a walking T. rex runs as a slow wave: the root moves first, the tip last and widest. It swings to the side of the leg that pushes back. When the animal stops, the wave dies out in half a second.

**Why it is better than the plan.** F2.11 has a tail that lags behind turns. On a straight walk that tail is still. Measured on the clip files, the whole tail of Nublar's T. rex swings 5.3 degrees sideways per step, that of the Velociraptor 4.7 and that of the Triceratops 0. The Raxiores T. rex swings 82. The Dilophosaurus (16), Gallimimus (45) and Brachiosaurus (83) already swing in their clips, so they get nothing from this design.

**Package and rows.** F2.11, a new line beside "Tail lag". AN1, AN2, AN3, AN15.

**How it works**

- State: one `WalkTail` per animal, client only, a field of `DinoAnimator`. Nothing is saved or sent.
- Client tick: the animator gives it the place of the walk clip and the pace of the legs. The wave follows the legs and never jumps: when the clip changes from walk to run, it catches up over some ticks.
- Frame: joint `i` of `n` turns by `tip × share(i) × cos(leg angle + 50° − i × lag)`. Leg angle 0 is the moment when the left thigh is farthest back.
- The wave stops when the animal stands, turns on the spot, swims, dies or plays an action (bite, eat, drink).
- The breathing sway keeps its up and down. Its sideways part (2 degrees per joint) fades out as the wave fades in, so the tail has one beat.

**Start values and their source**

| Value | T. rex | Velociraptor | Triceratops | Source |
|---|---|---|---|---|
| Swing of the last joint, walk | ±10° | ±8° | ±8° | T. rex: the artist's turn pose uses 10° per joint. Raxiores: a range of 52° at the last joint. The other two are guesses |
| Swing of the last joint, run | ±7° | ±6° | ±6° | guess: the tail is stiffer in a run |
| Left thigh farthest back, walk | 176° of the clip | 181° | 295° | measured on Nublar's clips (T. rex female 179, male 173) |
| Left thigh farthest back, run | 358° | 180° | 320° | measured |
| Delay per joint | 45° | 30° | 45° | Alioramus walk of Raxiores: 45° each. Velociraptor: guess, its tail is stiff |
| Share per joint | 0.25, 0.37, 0.63, 1 | same | same | Raxiores T. rex: 13, 19, 33, 52 |

Species data: `look.tail_wave` with `walk_degrees`, `run_degrees` and `lag_degrees`, optional, no wave without it. The thigh phases stay in code beside those of `WalkLegs`, because a test checks them against the files.

**Cost at 100 animals.** At most 400 cosines per frame, only within 32 blocks. Not measured; the breathing sway takes 12 per animal today. No objects per frame.

**Tests.** The unit tests below, and one client GameTest: a T. rex that walks straight for 100 ticks moves its tail tip at least 0.3 blocks to each side, and its feet do not slide more than before.

**Calls from existing classes**

- `J/entity/dinosaur/animation/DinoAnimator.java`: a field and one call at the end of `clientTick()`, after `followHeldState()`:

```diff
+    /** The swing of the tail with the legs. The renderer reads it. */
+    private final WalkTail walkTail = new WalkTail();
+
+    /** Returns the swing of the tail with the legs, for the renderer. */
+    public WalkTail walkTail() {
+        return this.walkTail;
+    }
+
+    /** Moves the tail wave on by one client tick. */
+    private void followTail() {
+        TailWave wave = TailWave.of(EntityType.getKey(this.dinosaur.getType()).getPath());
+        AnimationPoint shown =
+                this.movementController == null
+                        ? null
+                        : this.movementController.getCurrentAnimationPoint();
+        boolean isWalking = this.gait.moving() && !floats() && !this.clips.isPlaying()
+                && !this.dinosaur.isDeadOrDying();
+        if (wave == null || !isWalking || shown == null || shown.animation().length() <= 0) {
+            this.walkTail.rests();
+            return;
+        }
+        double length = shown.animation().length();
+        double phase = this.movementController.clipTime() / length;
+        double rate = this.legClock.rate();
+        boolean isRun = this.gait.gait() == MovementGait.Gait.RUN;
+        double degrees = 360 * rate / (length * AnimationChoice.TICKS_PER_SECOND);
+        this.walkTail.walks(wave, phase, isRun, degrees, Math.min(1, rate));
+    }
```

- `J/entity/dinosaur/Dinosaur.java`: `walkTail()` that returns the one of its animator.
- `J/client/renderer/ThroatBones.java`: `of(model)` also collects `tail1`, `tail2` and so on into a list `tail`, until a number is missing. A new method adds the wave, and `sway` takes the share of its sideways part:

```diff
+    /** Adds the swing of a walk to the tail. No allocation of its own. */
+    void wave(BoneSnapshots snapshots, WalkTail walk, float partialTick, float strength) {
+        for (int i = 0; i < this.tail.size(); i++) {
+            double yaw = walk.yawDegrees(i, this.tail.size(), partialTick) * strength;
+            add(snapshots.get(this.tail.get(i)), 0, (float) -Math.toRadians(yaw));
+        }
+    }
```

- `J/client/renderer/DinosaurRenderer.java`: a ticket `WALK_TAIL` that `addPose` fills with `animal.walkTail()`, and in `adjust`, after the sway:

```diff
-        bones.throats().sway(snapshots, seconds, strength);
+        WalkTail walk = renderPassInfo.getGeckolibData(WALK_TAIL);
+        float partialTick = state.ageInTicks - (float) Math.floor(state.ageInTicks);
+        float still = 1 - (float) walk.strength(partialTick);
+        bones.throats().sway(snapshots, seconds, strength, still);
+        bones.throats().wave(snapshots, walk, partialTick, strength);
```

The pose threads may read the ticket: the client tick changes the object only between frames, and the frame waits for its pose work.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/animation/TailWave.java
package net.dumbcode.projectnublar.entity.dinosaur.animation;

import java.util.Map;
import org.jetbrains.annotations.Nullable;

/**
 * How the tail of a species swings while it walks: as a wave from the root to the tip, sideways,
 * once for each stride. In game the tail goes to the side of the hind leg that pushes back.
 *
 * <p>Pure: angles only, in degrees of the clip files. A positive turn takes the tip to the left of
 * the animal. A leg angle is the way through one stride, 0 when the left thigh is farthest back.
 *
 * @param walkDegrees how far the last joint swings to each side in a walk
 * @param runDegrees the same in a run
 * @param walkBack where the left thigh is farthest back in the walk clip, 0 to 360
 * @param runBack the same in the run clip
 * @param lagDegrees how much later each joint swings than the one before it
 */
public record TailWave(
        double walkDegrees, double runDegrees, double walkBack, double runBack, double lagDegrees) {
    private static final double FULL_TURN = 360;

    /** The first joint swings this much before the leg is farthest back. */
    private static final double LEAD_DEGREES = 50;

    /** By registry id. The clips of the other species swing the tail themselves. */
    private static final Map<String, TailWave> BY_SPECIES =
            Map.of(
                    "tyrannosaurus_rex", new TailWave(10, 7, 176, 358, 45),
                    "velociraptor", new TailWave(8, 6, 181, 180, 30),
                    "triceratops", new TailWave(8, 6, 295, 320, 45));

    /**
     * Returns the wave of a species, or null when its clips already swing the tail.
     *
     * @param species the path of the registry id
     */
    public static @Nullable TailWave of(String species) {
        return BY_SPECIES.get(species);
    }

    /**
     * Returns where the legs are in their stride, in degrees.
     *
     * @param clipPhase the place in the clip, 0 at its start and 1 at its end
     * @param isRun whether it is the run clip
     */
    public double legAngle(double clipPhase, boolean isRun) {
        return FULL_TURN * clipPhase - (isRun ? this.runBack : this.walkBack);
    }

    /** Returns how far the last joint swings to each side, in degrees. */
    public double tipDegrees(boolean isRun) {
        return isRun ? this.runDegrees : this.walkDegrees;
    }

    /**
     * Returns the sideways turn of one tail joint.
     *
     * @param joint the number of the joint, 0 at the root of the tail
     * @param joints how many joints the tail has, 1 or more
     * @param legAngle the place of the legs in their stride, in degrees
     * @param tipDegrees how far the last joint swings to each side
     */
    public double yawDegrees(int joint, int joints, double legAngle, double tipDegrees) {
        double late = legAngle + LEAD_DEGREES - joint * this.lagDegrees;
        return tipDegrees * share(joint, joints) * Math.cos(Math.toRadians(late));
    }

    /**
     * Returns how much of the swing of the last joint another joint makes, 0 to 1. The numbers are
     * those of a tail with 4 joints; a longer one takes the values in between.
     */
    static double share(int joint, int joints) {
        if (joints <= 1) {
            return 1;
        }
        double place = 3.0 * joint / (joints - 1);
        if (place <= 1) {
            return between(0.25, 0.37, place);
        }
        return place <= 2 ? between(0.37, 0.63, place - 1) : between(0.63, 1, place - 2);
    }

    /** Returns the short way round of an angle, from -180 to 180. */
    static double shortWay(double degrees) {
        return Math.IEEEremainder(degrees, FULL_TURN);
    }

    private static double between(double from, double to, double part) {
        return from + (to - from) * part;
    }
}
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/animation/WalkTail.java
package net.dumbcode.projectnublar.entity.dinosaur.animation;

import org.jetbrains.annotations.Nullable;

/**
 * The swing of the tail of one animal while it walks ({@link TailWave}). The client tick moves it
 * on, and a frame only reads it. The wave follows the legs of the walk clip. Where the clip jumps,
 * as in a change from a walk to a run, the wave catches up over some ticks.
 *
 * <p>Client only. Nothing is saved or sent.
 */
public final class WalkTail {
    /** The part of its way behind the legs that the wave makes up in a tick (start value). */
    private static final double CATCH_UP = 0.3;

    /** How much of the wave comes or goes in a tick: all of it in half a second (start value). */
    private static final double FADE_PER_TICK = 0.1;

    /** The part of a change of width that a tick makes (start value). */
    private static final double WIDEN = 0.2;

    /** The wave slows down by this factor in each tick after the last step (start value). */
    private static final double SLOW_DOWN = 0.85;

    private @Nullable TailWave wave;
    private double angle;
    private double anglePerTick;
    private double tip;
    private double tipBefore;
    private double strength;
    private double strengthBefore;

    /** Creates the still tail of an animal that has not walked. */
    public WalkTail() {}

    /**
     * Moves the wave on by one client tick of a walk or a run.
     *
     * @param wave the wave of the species
     * @param clipPhase the place in the clip now, 0 at its start and 1 at its end
     * @param isRun whether the run clip plays
     * @param degreesPerTick how far the legs go in this tick, 360 for a whole stride
     * @param wanted how much of the wave shows at this pace, 0 to 1
     */
    public void walks(
            TailWave wave, double clipPhase, boolean isRun, double degreesPerTick, double wanted) {
        double legs = wave.legAngle(clipPhase, isRun);
        double goal = wave.tipDegrees(isRun);
        if (this.wave != wave || this.strength == 0) {
            this.angle = legs;
            this.tip = goal;
            this.tipBefore = goal;
        } else {
            this.angle += this.anglePerTick;
            this.tipBefore = this.tip;
            this.tip += (goal - this.tip) * WIDEN;
        }
        this.wave = wave;
        double behind = TailWave.shortWay(legs - this.angle);
        this.anglePerTick = degreesPerTick + CATCH_UP * behind;
        fadeTo(Math.clamp(wanted, 0.0, 1.0));
    }

    /** Moves the wave on by one client tick with no walk: it slows down and dies out. */
    public void rests() {
        this.angle += this.anglePerTick;
        this.anglePerTick *= SLOW_DOWN;
        this.tipBefore = this.tip;
        fadeTo(0);
    }

    private void fadeTo(double wanted) {
        this.strengthBefore = this.strength;
        double change = Math.clamp(wanted - this.strength, -FADE_PER_TICK, FADE_PER_TICK);
        this.strength += change;
    }

    /** Puts the tail at rest at once, for an animal that comes into view or was moved far. */
    public void reset() {
        this.wave = null;
        this.anglePerTick = 0;
        this.strength = 0;
        this.strengthBefore = 0;
    }

    /**
     * Returns how much of the wave shows, 0 to 1.
     *
     * @param partialTick the part of the tick that is over, 0 to 1
     */
    public double strength(float partialTick) {
        return this.strengthBefore + (this.strength - this.strengthBefore) * partialTick;
    }

    /**
     * Returns the sideways turn of one tail joint in this frame, in degrees of the clip files.
     *
     * @param joint the number of the joint, 0 at the root of the tail
     * @param joints how many joints the tail has
     * @param partialTick the part of the tick that is over, 0 to 1
     */
    public double yawDegrees(int joint, int joints, float partialTick) {
        double shown = strength(partialTick);
        if (this.wave == null || shown == 0) {
            return 0;
        }
        double now = this.angle + this.anglePerTick * partialTick;
        double width = this.tipBefore + (this.tip - this.tipBefore) * partialTick;
        return shown * this.wave.yawDegrees(joint, joints, now, width);
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/entity/dinosaur/animation/TailWaveTest.java
package net.dumbcode.projectnublar.entity.dinosaur.animation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

/** The tail wave runs from the root to the tip, in time with the legs of the shipped clips. */
class TailWaveTest {
    private static final double DELTA = 1.0E-9;
    private static final int SAMPLES = 360;

    /** The two T. rex files differ by 6 degrees, and the test reads the keys without curves. */
    private static final double PHASE_DELTA = 12;

    @Test
    void theThighIsFarthestBackWhereTheNumbersSay() throws IOException {
        assertBack("tyrannosaurus_rex", "tyrannosaurus_rex", "run");
        assertBack("tyrannosaurus_rex_male", "tyrannosaurus_rex", "run");
        assertBack("velociraptor", "velociraptor", "run");
        assertBack("velociraptor_sorna", "velociraptor", "run");
        assertBack("triceratops", "triceratops", "Sprint ");
    }

    @Test
    void theTailGoesToTheSideOfTheLegThatPushesBack() {
        TailWave wave = waveOf("tyrannosaurus_rex");
        assertTrue(sum(wave, 0) > 0, "left leg back: tip to the left");
        assertTrue(sum(wave, 180) < 0, "right leg back: tip to the right");
        assertEquals(-sum(wave, 30), sum(wave, 210), DELTA);
    }

    @Test
    void eachJointSwingsLaterAndWiderThanTheOneBefore() {
        TailWave wave = waveOf("tyrannosaurus_rex");
        for (int joint = 0; joint < 4; joint++) {
            double peak = joint * wave.lagDegrees() - 50;
            double most = 10 * TailWave.share(joint, 4);
            assertEquals(most, wave.yawDegrees(joint, 4, peak, 10), DELTA);
            if (joint > 0) {
                assertTrue(TailWave.share(joint, 4) > TailWave.share(joint - 1, 4));
            }
        }
        assertEquals(1, TailWave.share(4, 5), DELTA);
        assertEquals(1, TailWave.share(0, 1), DELTA);
    }

    @Test
    void aSpeciesWhoseClipsSwingTheTailGetsNoWave() {
        assertNull(TailWave.of("gallimimus"));
        assertNull(TailWave.of("brachiosaurus"));
        assertNull(TailWave.of("dilophosaurus"));
    }

    @Test
    void anAngleTakesTheShortWayRound() {
        assertEquals(-10, TailWave.shortWay(350), DELTA);
        assertEquals(10, TailWave.shortWay(-350), DELTA);
        assertEquals(20, TailWave.shortWay(740), DELTA);
    }

    private static TailWave waveOf(String species) {
        TailWave wave = TailWave.of(species);
        assertNotNull(wave, species);
        return wave;
    }

    private static double sum(TailWave wave, double legAngle) {
        double sum = 0;
        for (int joint = 0; joint < 4; joint++) {
            sum += wave.yawDegrees(joint, 4, legAngle, 10);
        }
        return sum;
    }

    private static void assertBack(String file, String species, String runClip) throws IOException {
        TailWave wave = waveOf(species);
        JsonObject clips = clipsOf(file);
        assertPhase(file + " walk", wave.walkBack(), backOf(clips, "move.walk"));
        assertPhase(file + " run", wave.runBack(), backOf(clips, runClip));
    }

    private static void assertPhase(String clip, double expected, double measured) {
        double off = Math.abs(TailWave.shortWay(measured - expected));
        assertTrue(off <= PHASE_DELTA, clip + ": measured " + measured + ", not " + expected);
    }

    private static JsonObject clipsOf(String file) throws IOException {
        String path =
                "/assets/projectnublar/geckolib/animations/entity/" + file + ".animation.json";
        try (InputStream stream = TailWaveTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, path);
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8))
                    .getAsJsonObject()
                    .getAsJsonObject("animations");
        }
    }

    /** Returns the phase of the first harmonic of the left thigh's swing, in degrees. */
    private static double backOf(JsonObject clips, String name) {
        JsonObject clip = clips.getAsJsonObject(name);
        double length = clip.get("animation_length").getAsDouble();
        TreeMap<Double, Double> keys = new TreeMap<>();
        JsonObject turns =
                clip.getAsJsonObject("bones")
                        .getAsJsonObject("thighLeft")
                        .getAsJsonObject("rotation");
        for (Map.Entry<String, JsonElement> key : turns.entrySet()) {
            keys.put(Double.valueOf(key.getKey()), pitchOf(key.getValue()));
        }

        double sine = 0;
        double cosine = 0;
        for (int i = 0; i < SAMPLES; i++) {
            double angle = 2 * Math.PI * i / SAMPLES;
            double pitch = at(keys, length * i / SAMPLES);
            sine += pitch * Math.sin(angle);
            cosine += pitch * Math.cos(angle);
        }
        return Math.toDegrees(Math.atan2(sine, cosine));
    }

    private static double pitchOf(JsonElement key) {
        JsonObject value = key.getAsJsonObject();
        JsonObject held = value.has("post") ? value.getAsJsonObject("post") : value;
        return held.getAsJsonArray("vector").get(0).getAsDouble();
    }

    private static double at(TreeMap<Double, Double> keys, double time) {
        Map.Entry<Double, Double> before = keys.floorEntry(time);
        Map.Entry<Double, Double> after = keys.ceilingEntry(time);
        if (before == null) {
            return after.getValue();
        }
        if (after == null || after.getKey().equals(before.getKey())) {
            return before.getValue();
        }
        double part = (time - before.getKey()) / (after.getKey() - before.getKey());
        return before.getValue() + (after.getValue() - before.getValue()) * part;
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/entity/dinosaur/animation/WalkTailTest.java
package net.dumbcode.projectnublar.entity.dinosaur.animation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The tail follows the legs, never jumps, and comes to rest after a walk. */
class WalkTailTest {
    private static final double DELTA = 1.0E-6;
    private static final double PER_TICK = 10;

    /** A turn of one joint between two frames that a player would see as a jerk, in degrees. */
    private static final double JERK = 4;

    private final TailWave wave = new TailWave(10, 7, 0, 180, 45);
    private final WalkTail tail = new WalkTail();

    @Test
    void theTailOfAWalkerFollowsItsLegs() {
        for (int tick = 0; tick < 60; tick++) {
            walk(tick, false);
        }
        double legs = 59 * PER_TICK;
        assertEquals(1, this.tail.strength(1), DELTA);
        for (int joint = 0; joint < 4; joint++) {
            double wanted = this.wave.yawDegrees(joint, 4, legs, 10);
            assertEquals(wanted, this.tail.yawDegrees(joint, 4, 0), 0.01);
        }
    }

    @Test
    void oneTickEndsWhereTheNextOneBegins() {
        for (int tick = 0; tick < 80; tick++) {
            double end = this.tail.yawDegrees(3, 4, 1);
            walk(tick, tick >= 40);
            assertEquals(end, this.tail.yawDegrees(3, 4, 0), DELTA, "tick " + tick);
        }
    }

    @Test
    void aChangeToARunDoesNotWhipTheTail() {
        double before = 0;
        for (int tick = 0; tick < 80; tick++) {
            walk(tick, tick >= 40);
            for (float part = 0; part < 1; part += 0.25F) {
                double now = this.tail.yawDegrees(3, 4, part);
                assertTrue(Math.abs(now - before) < JERK, "tick " + tick);
                before = now;
            }
        }
    }

    @Test
    void theWaveDiesOutAfterTheLastStep() {
        for (int tick = 0; tick < 40; tick++) {
            walk(tick, false);
        }
        for (int tick = 0; tick < 11; tick++) {
            this.tail.rests();
        }
        assertEquals(0, this.tail.strength(1), DELTA);
        assertEquals(0, this.tail.yawDegrees(3, 4, 1), DELTA);
    }

    @Test
    void anAnimalThatNeverWalkedHoldsItsTailStill() {
        this.tail.rests();
        assertEquals(0, this.tail.yawDegrees(3, 4, 0.5F), DELTA);

        walk(0, false);
        this.tail.reset();
        assertEquals(0, this.tail.yawDegrees(3, 4, 0.5F), DELTA);
    }

    private void walk(int tick, boolean isRun) {
        this.tail.walks(this.wave, tick * PER_TICK / 360, isRun, PER_TICK, 1);
    }
}
```

**Lead decision.** None. The width of the swing is set in the playtest.

## B2. A walking animal bends into its turn, and its tail rolls

**What the player sees.** A T. rex that walks a curve turns its chest and neck into it first. Its tail follows on the outside, and rolls a little as it swings, so it droops like a heavy tail and not like a door. In a fast run the body can lean into the curve by a few degrees (lead decision).

**Why it is better than the plan.** The turn poses `turn_left` and `turn_right` show only in a turn on the spot, and only the T. rex and the Velociraptor have them. In a walking turn the body stays straight. F2.11 moves the head and the tail, but nothing moves the chest between them, and the tail only yaws.

**Package and rows.** F2.11, between "Head look" and "Tail lag". AN4, AN5, RC35. The lean is D337.

**How it works**

- State: one `TurnBend` per animal, client only. Two damped springs, for the bend and for the lean. Nothing is saved or sent.
- Client tick: `bend goal = body turn in this tick ÷ full turn`, from -1 (left) to 1 (right), 0 while the animal turns on the spot, because the artist's turn pose shows there.
- `lean goal = atan(speed × turn ÷ gravity)`, the angle at which a runner does not tip over, with vanilla's gravity of 0.08 blocks per tick², times a share, up to a limit.
- Frame: the chest bone turns by `trunk × bend`, the hips roll by the lean, the head rolls back by 0.8 of it, and each tail joint rolls by a share of the sideways turn that B1 and the tail lag gave it.

**Start values and their source**

| Species | Chest bones (first one that the model has) | Trunk | Full turn per tick | Tail roll share | Lean limit |
|---|---|---|---|---|---|
| T. rex | `shoulders` | 8° | 3° | 0.25 | 5° |
| Velociraptor | `shoulders` | 10° | 8° | 0.25 | 5° |
| Dilophosaurus | `shoulders` | 8° | 6° | 0.25 | 5° |
| Gallimimus | `chest` | 6° | 8° | 0.25 | 5° |
| Triceratops | `shoulder` | 4° | 4° | 0.4 | 3° |
| Brachiosaurus | `shoulder1`, `shoulder` | 3° | 2° | 0.25 | 0° |

Source: the artist's turn pose has 10° at the shoulders, 5° of lean and a tail roll of 2.5° for 10° of turn (0.25). Raxiores rolls the Triceratops tail by 67° for 175° in sum (0.38). The rest are guesses. The first run of the values is a playtest. Species data block `look.turn_bend`, same names.

The tail lag and the turn pose must not fight: the artist's pose curls the tail into the turn (fault N1). When the tail lag of F2.11 comes in, take `tail` out of `TurnPoseController.BODY_BONES` (`DinoAnimator.java:817`).

**Cost at 100 animals.** Two exponentials and one arc tangent per animal and client tick, no objects. Not measured.

**Tests.** The unit tests below. Client GameTest: a T. rex that walks a circle has its chest turned to the inside, and the drawn feet stay within 1 pixel of the same walk without this layer.

**Calls from existing classes**

- `DinoAnimator.clientTick()`, after `followTurn()`:

```diff
+        float turn = Mth.wrapDegrees(this.dinosaur.yBodyRot - this.dinosaur.yBodyRotO);
+        boolean isShown = this.gait.moving() && this.turn == TurnIntent.NONE && !floats()
+                && !this.clips.isPlaying() && !this.dinosaur.isDeadOrDying();
+        this.turnBend.tick(isShown ? turn : 0, isShown ? groundSpeed : 0);
```

- `ThroatBones`: a method `bend(snapshots, turnBend, partialTick, strength)` that adds the chest yaw with `turn(...)`, so the throat follows the neck. The roll goes on with `pose.setRotZ(pose.getRotZ() + ...)`. Roll keeps its sign from file to model.
- `DinosaurRenderer.adjust`, after the wave of B1. The tail roll comes last, when all sideways turns of the tail are known.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/animation/TurnBend.java
package net.dumbcode.projectnublar.entity.dinosaur.animation;

import java.util.Objects;

/**
 * How the body of one animal bends while it walks or runs a curve: the chest turns into the curve,
 * and the body leans to the inside. The client tick moves it on, and a frame only reads it.
 *
 * <p>Angles are in degrees of the clip files: a positive yaw turns the chest to the right of the
 * animal, and a positive roll leans the body to its left. Client only. Nothing is saved or sent.
 */
public final class TurnBend {
    /** Vanilla's gravity, in blocks per tick and tick. */
    private static final double GRAVITY = 0.08;

    /** The head gives back this part of the lean, so the eyes stay level (start value). */
    private static final double HEAD_LEVEL = 0.8;

    /** No tail joint rolls more than this by code, in degrees (start value). */
    private static final double MOST_TAIL_ROLL = 12;

    private final Shape shape;
    private double bend;
    private double bendBefore;
    private double bendSpeed;
    private double lean;
    private double leanBefore;
    private double leanSpeed;

    /**
     * Creates the straight body of an animal.
     *
     * @param shape the numbers of its species
     */
    public TurnBend(Shape shape) {
        this.shape = Objects.requireNonNull(shape, "shape");
    }

    /**
     * The numbers of a species.
     *
     * @param trunkDegrees how far the chest turns in a full turn
     * @param fullTurnDegrees the turn of the body in one tick that counts as a full turn, above 0
     * @param leanShare the part of the natural lean that shows, 0 for none
     * @param mostLeanDegrees the farthest lean
     * @param tailRollShare how much a tail joint rolls for each degree of its sideways turn
     * @param followTicks how long the body needs for most of the way into a turn, above 0
     */
    public record Shape(
            double trunkDegrees,
            double fullTurnDegrees,
            double leanShare,
            double mostLeanDegrees,
            double tailRollShare,
            double followTicks) {
        /** Checks the two numbers that the bend divides by. */
        public Shape {
            if (!(fullTurnDegrees > 0) || !(followTicks > 0)) {
                throw new IllegalArgumentException(
                        "A full turn and the follow time must be above 0: "
                                + fullTurnDegrees
                                + ", "
                                + followTicks);
            }
        }
    }

    /**
     * Moves the bend on by one client tick.
     *
     * @param turnDegrees how far the body turned in this tick, more than 0 to the right
     * @param speed the ground speed of the animal, in blocks per tick
     */
    public void tick(double turnDegrees, double speed) {
        double goal = Math.clamp(turnDegrees / this.shape.fullTurnDegrees, -1.0, 1.0);
        double natural =
                Math.toDegrees(Math.atan(speed * Math.toRadians(turnDegrees) / GRAVITY))
                        * this.shape.leanShare;
        double most = this.shape.mostLeanDegrees;
        double leanGoal = Math.clamp(natural, -most, most);

        // A spring with no overshoot, solved exactly for one tick.
        double pace = 2 / this.shape.followTicks;
        double fade = Math.exp(-pace);
        double away = this.bend - goal;
        double push = this.bendSpeed + pace * away;
        this.bendBefore = this.bend;
        this.bend = goal + (away + push) * fade;
        this.bendSpeed = (this.bendSpeed - pace * push) * fade;

        double leanAway = this.lean - leanGoal;
        double leanPush = this.leanSpeed + pace * leanAway;
        this.leanBefore = this.lean;
        this.lean = leanGoal + (leanAway + leanPush) * fade;
        this.leanSpeed = (this.leanSpeed - pace * leanPush) * fade;
    }

    /** Straightens the body at once, for an animal that comes into view or was moved far. */
    public void reset() {
        this.bend = 0;
        this.bendBefore = 0;
        this.bendSpeed = 0;
        this.lean = 0;
        this.leanBefore = 0;
        this.leanSpeed = 0;
    }

    /**
     * Returns the turn of the chest, in degrees.
     *
     * @param partialTick the part of the tick that is over, 0 to 1
     */
    public double trunkYaw(float partialTick) {
        double shown = this.bendBefore + (this.bend - this.bendBefore) * partialTick;
        return this.shape.trunkDegrees * shown;
    }

    /** Returns the roll of the hips, in degrees: below 0 in a turn to the right. */
    public double hipsRoll(float partialTick) {
        return -(this.leanBefore + (this.lean - this.leanBefore) * partialTick);
    }

    /** Returns the roll that keeps the head nearly level while the hips roll, in degrees. */
    public double headRoll(float partialTick) {
        return -HEAD_LEVEL * hipsRoll(partialTick);
    }

    /**
     * Returns the roll of a tail joint. It goes with its sideways turn as in the turn poses of the
     * artist: a tip that goes to the left rolls the other way.
     *
     * @param yawDegrees the whole sideways turn that code gives the joint
     */
    public double tailRoll(double yawDegrees) {
        double roll = -this.shape.tailRollShare * yawDegrees;
        return Math.clamp(roll, -MOST_TAIL_ROLL, MOST_TAIL_ROLL);
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/entity/dinosaur/animation/TurnBendTest.java
package net.dumbcode.projectnublar.entity.dinosaur.animation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The body bends into a curve with no overshoot, leans inside, and straightens after it. */
class TurnBendTest {
    private static final double DELTA = 1.0E-3;

    private static final TurnBend.Shape REX = new TurnBend.Shape(8, 3, 0.5, 5, 0.25, 6);

    private final TurnBend bend = new TurnBend(REX);

    @Test
    void aRightTurnTakesTheChestRightAndLeansTheBodyRight() {
        turn(60, 3, 0.4);
        assertEquals(8, this.bend.trunkYaw(1), DELTA);
        assertEquals(-5, this.bend.hipsRoll(1), DELTA);
        assertEquals(4, this.bend.headRoll(1), DELTA);

        turn(120, -3, 0.4);
        assertEquals(-8, this.bend.trunkYaw(1), DELTA);
        assertEquals(5, this.bend.hipsRoll(1), DELTA);
    }

    @Test
    void theBodyNeverBendsPastItsGoal() {
        double before = 0;
        for (int tick = 0; tick < 60; tick++) {
            this.bend.tick(9, 0.4);
            double now = this.bend.trunkYaw(1);
            assertTrue(now >= before && now <= 8 + DELTA, "tick " + tick);
            before = now;
        }
    }

    @Test
    void aSlowWalkerLeansLessThanARunner() {
        turn(60, 1, 0.1);
        double walker = Math.abs(this.bend.hipsRoll(1));
        this.bend.reset();
        turn(60, 1, 0.4);
        double runner = Math.abs(this.bend.hipsRoll(1));
        assertTrue(walker > 0 && walker < runner, walker + " and " + runner);
    }

    @Test
    void theBodyIsStraightAgainAfterTheTurn() {
        turn(40, 3, 0.4);
        turn(60, 0, 0.4);
        assertEquals(0, this.bend.trunkYaw(0.5F), DELTA);
        assertEquals(0, this.bend.hipsRoll(0.5F), DELTA);
    }

    @Test
    void aTickEndsWhereTheNextOneBegins() {
        turn(3, 3, 0.4);
        double end = this.bend.trunkYaw(1);
        this.bend.tick(3, 0.4);
        assertEquals(end, this.bend.trunkYaw(0), 1.0E-12);
    }

    @Test
    void theTailRollsAsInThePoseOfTheArtist() {
        assertEquals(-2.5, this.bend.tailRoll(10), DELTA);
        assertEquals(2.5, this.bend.tailRoll(-10), DELTA);
        assertEquals(-12, this.bend.tailRoll(90), DELTA);
    }

    @Test
    void aSpeciesWithNoLeanStaysUpright() {
        TurnBend upright = new TurnBend(new TurnBend.Shape(3, 2, 0, 0, 0.25, 12));
        for (int tick = 0; tick < 40; tick++) {
            upright.tick(2, 0.3);
        }
        assertEquals(0, upright.hipsRoll(1), DELTA);
        assertThrows(
                IllegalArgumentException.class, () -> new TurnBend.Shape(3, 0, 0, 0, 0.25, 12));
    }

    private void turn(int ticks, double degrees, double speed) {
        for (int tick = 0; tick < ticks; tick++) {
            this.bend.tick(degrees, speed);
        }
    }
}
```

**Lead decision.** D337 keeps the lean out of the Beta until the leg IK works. In these models the hips do not carry the legs, so a lean of up to 5° slides no foot. Recommendation: allow the lean in the Beta with the limits of the table (0° for the Brachiosaurus). With `leanShare` 0 everything else of this design works without it.

## B3. A T. rex bows its whole body to look down at you

**What the player sees.** The player stands at the feet of a T. rex. It lowers its chest, its tail stays level behind it as a counterweight, and the head comes down to the player. When something stands high, it rears its chest up. Today and in the plan, only the neck would bend.

**Why it is better than the plan.** F2.11 gives the T. rex about 21 degrees of pitch over its whole neck. A player who stands near it needs more than that, so the animal would look over the player's head.

**Package and rows.** F2.11 "Head look". AN6, RC29.

**How it works**

- Pure function, no own state: the head look already eases the wanted pitch with its spring. The function shares this pitch between head, neck and trunk.
- The trunk starts to help when the wanted pitch is past half of what head and neck can do, and it takes over smoothly.
- The tail root turns back by the same angle as the hips, so the tail stays where it was and does not hit the ground or go up like a lever.
- It counts only while the animal stands or walks. In a run, in a clip with its own head and while it lies, the trunk share is 0 (weight of the head look layer).

**Start values and their source.** Raxiores tilts the T. rex by 7.5° both ways, with the tail back by 10° when it looks down.

| Species | Trunk down | Trunk up |
|---|---|---|
| T. rex | 7.5° (Raxiores) | 5° (guess: less, so the neck does not fold) |
| Velociraptor, Dilophosaurus, Gallimimus | 8° (guess) | 6° (guess) |
| Triceratops, Brachiosaurus | 0° | 0° |

The Triceratops stands on four legs that hang on the root, so a tilt of its body would leave the front legs behind. Species data: `look.trunk_down_degrees`, `look.trunk_up_degrees`.

**Cost at 100 animals.** A few multiplications per animal and client tick. One small record, which the JIT can drop.

**Call.** In the head look layer of F2.11, where the pitch from the spring goes to the weight curve of the neck: `LookShare share = LookShare.of(pitch, limits)`; `share.trunk()` goes to `hips`, `share.tail()` to `tail1`, `share.neck()` into the weight curve and `share.head()` to `head`. The vanilla head pitch limit (`getMaxHeadXRot`) becomes `limits.reach(true)`.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/animation/LookShare.java
package net.dumbcode.projectnublar.entity.dinosaur.animation;

/**
 * How the parts of a body share a look up or down. The head and the neck do the first half of what
 * they can alone. Then the trunk helps: in game a Tyrannosaurus bows to a player at its feet.
 *
 * <p>Pure. Angles are in degrees of the clip files: a positive pitch looks down.
 *
 * @param head the turn of the head
 * @param neck the turn of the whole neck, all joints together
 * @param trunk the turn of the hips, which carry the chest, the neck and the tail
 * @param tail the turn of the first tail joint, which keeps the tail level
 */
public record LookShare(double head, double neck, double trunk, double tail) {
    /** The trunk starts to help at this part of what the head and the neck can do. */
    private static final double TRUNK_STARTS = 0.5;

    /**
     * How far the parts of a species can turn, each 0 or more.
     *
     * @param head the head alone, up or down
     * @param neck the whole neck, up or down
     * @param trunkDown the hips when the animal looks down
     * @param trunkUp the hips when it looks up
     */
    public record Limits(double head, double neck, double trunkDown, double trunkUp) {
        /** Returns how far the animal can look with its whole body. */
        public double reach(boolean isDown) {
            return this.head + this.neck + (isDown ? this.trunkDown : this.trunkUp);
        }
    }

    /**
     * Shares a look between the parts. The turns of head, neck and trunk add up to the wanted pitch
     * as long as the body can reach it.
     *
     * @param pitch the wanted pitch, more than 0 for down
     * @param limits the limits of the species
     */
    public static LookShare of(double pitch, Limits limits) {
        boolean isDown = pitch > 0;
        double wanted = Math.min(Math.abs(pitch), limits.reach(isDown));
        double headAndNeck = limits.head + limits.neck;
        double trunkMost = isDown ? limits.trunkDown : limits.trunkUp;

        double trunk = trunkPart(wanted, headAndNeck, trunkMost);
        double rest = wanted - trunk;
        double head = headAndNeck > 0 ? rest * limits.head / headAndNeck : 0;
        double side = isDown ? 1 : -1;
        return new LookShare(side * head, side * (rest - head), side * trunk, -side * trunk);
    }

    private static double trunkPart(double wanted, double headAndNeck, double most) {
        double start = headAndNeck * TRUNK_STARTS;
        double way = headAndNeck + most - start;
        if (wanted <= start || most <= 0) {
            return 0;
        }
        double part = Math.min(1, (wanted - start) / way);
        double eased = part * part * (3 - 2 * part);
        // The head and the neck never have to do more than they can.
        return Math.max(most * eased, wanted - headAndNeck);
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/entity/dinosaur/animation/LookShareTest.java
package net.dumbcode.projectnublar.entity.dinosaur.animation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The whole body looks where the animal wants to look, and no part turns past its limit. */
class LookShareTest {
    private static final double DELTA = 1.0E-9;

    private static final LookShare.Limits REX = new LookShare.Limits(20, 21, 7.5, 5);

    @Test
    void aSmallLookMovesOnlyTheHeadAndTheNeck() {
        LookShare share = LookShare.of(15, REX);
        assertEquals(0, share.trunk(), DELTA);
        assertEquals(15, share.head() + share.neck(), DELTA);
        assertTrue(share.head() > 0 && share.neck() > 0);
    }

    @Test
    void aLookAtItsFeetBowsTheBodyAndKeepsTheTailLevel() {
        LookShare share = LookShare.of(REX.reach(true), REX);
        assertEquals(7.5, share.trunk(), DELTA);
        assertEquals(-7.5, share.tail(), DELTA);
        assertEquals(20, share.head(), DELTA);
        assertEquals(21, share.neck(), DELTA);
    }

    @Test
    void theAnimalRearsItsChestToLookUp() {
        LookShare share = LookShare.of(-90, REX);
        assertEquals(-5, share.trunk(), DELTA);
        assertEquals(5, share.tail(), DELTA);
        assertEquals(-20, share.head(), DELTA);
    }

    @Test
    void thePartsAddUpAndStayInsideTheirLimits() {
        double before = -1000;
        for (double pitch = -46; pitch <= 48.5; pitch += 0.25) {
            LookShare share = LookShare.of(pitch, REX);
            assertEquals(pitch, share.head() + share.neck() + share.trunk(), DELTA);
            assertTrue(Math.abs(share.head()) <= 20 + DELTA, "head at " + pitch);
            assertTrue(Math.abs(share.neck()) <= 21 + DELTA, "neck at " + pitch);
            assertTrue(share.trunk() >= before, "trunk goes back at " + pitch);
            before = share.trunk();
        }
    }

    @Test
    void aSpeciesWithAStiffTrunkUsesItsNeckAlone() {
        LookShare.Limits limits = new LookShare.Limits(15, 25, 0, 0);
        LookShare share = LookShare.of(60, limits);
        assertEquals(0, share.trunk(), DELTA);
        assertEquals(40, share.head() + share.neck(), DELTA);
        assertEquals(0, LookShare.of(0, limits).neck(), DELTA);
    }
}
```

**Lead decision.** None.

## B4. The shake lasts as long as the roar and tells where the giant stands

**What the player sees.** A Brachiosaurus walks past on the right, out of sight. Each step dips the view a little to the right. A T. rex roars behind a hill: the shake swells, holds while the roar is loud, and fades. If the T. rex stands beside the player the view rolls, and if it stands in front the view nods.

**Why it is better than the plan.** The rules of the plan stay (D324, D395, D396, D489, D490, D995, audits 37, 210, 351). Two things are missing there:

- The level "falls to 0 in about 1 second", but the `roar` clip of the T. rex lasts 12.06 s and `roar_2` 3.92 s. The screen would be still for most of the roar.
- The shake has no direction.

**Package and rows.** F2.14 "Screen shake rule". OL55 to OL65, OL71, OL74, OL75.

**How it works**

- State: one `ScreenShake` per client. It keeps the 8 newest roars and the 8 newest steps, one place for each animal: a new step of the same animal replaces its old one. Nothing is saved or sent.
- A roar gives `amount × (1 − d ÷ range)²`, times a swell of 6 ticks, a hold for its loud ticks and a fade of 20 ticks. The level is `tanh(sum)`, so it never passes 1. The view turns by level² × smooth noise.
- The noise is a sum of two sine waves of the running time. Its pace never changes, so it never jumps when the strength changes.
- A step gives one dip with a straight-line fall-off, at its deepest after 1.6 ticks and settled after 8. Part of the dip is a roll toward the animal.
- The sum of all goes through a soft limit: 4° of roll and 2.5° of tilt.
- The direction is kept as a direction in the world. The view may turn during a shake and the shake still points to the animal.

**Start values and their source**

| Value | Start | Source |
|---|---|---|
| Limits | 4° roll, 2.5° tilt | D395 |
| Roar amount | T. rex 1.5, Brachiosaurus 1.5, Triceratops 1.0 | guess; at the feet of a T. rex the level is 0.9 |
| Swell, fade | 6 and 20 ticks | Perception swells a warden roar in 10 ticks; fade from D324 |
| Loud ticks | from the `roar` marks of the clip, else 60 | guess for the 60 (Perception: 60) |
| Noise | 5.3 and 8.2 turns per second | Perception uses 5 to 15 |
| Step dip | Triceratops 1°, T. rex 1.3°, Brachiosaurus 2° | D490 (about 1° for a mid-size animal); the others are guesses |
| Ranges | steps 20 blocks; roars 96, 96, 64 | audit 210 |
| Share of the direction | 60 % | guess |

Config: `client.screen_shake` (F2.14) and vanilla's Distortion Effects (`Options.screenEffectScale()`, read in the 26.2 sources, line 1419).

**Cost at 100 animals.** At most 16 short sums per frame. No objects.

**Tests.** The unit tests below. The client test of audit 351 stays as planned.

**Calls from existing classes**

- The footstep and roar events of F2.14 call `ShakeView.step(...)` and `ShakeView.roar(...)` on the client. When the animal dies or its roar breaks off (audit 818), they call `ShakeView.endRoar(animal)`.
- The client tick of both loaders calls `ShakeView.tick()` while the game is not paused.
- `CameraMixin.projectnublar$moveWithVehicle` of both loaders (`fabric/` and `neoforge/`, at the TAIL of `alignWithEntity`), after `VehicleView.tilt(...)`:

```diff
         VehicleView.tilt(entity, rotation, forwards, up, left);
+        ShakeView.turn(rotation, forwards, up, left, yRot, partialTicks);
```

This is before the game works out what is in view (`Camera.update` calls `alignWithEntity` and then `prepareCullFrustum`), so nothing vanishes at the edge (audit 351). The hand draws in the space of the screen, so it stays still (D995).

```java
// file: common/src/main/java/net/dumbcode/projectnublar/client/effect/ScreenShake.java
package net.dumbcode.projectnublar.client.effect;

/**
 * The shake of the screen by large animals: short dips from their steps and a longer shake from
 * their roars. The view moves toward the animal, so the player feels where it stands.
 *
 * <p>Pure: numbers only, in degrees and ticks. One object per client, on the client thread. It
 * keeps the newest sources, one for each animal, and makes no object after its creation.
 */
public final class ScreenShake {
    /** The view never rolls more than this, in degrees (start value). */
    public static final double MOST_ROLL = 4;

    /** The view never tilts more than this, in degrees (start value). */
    public static final double MOST_TILT = 2.5;

    /** How many roars, and how many steps, count at one time. */
    private static final int PLACES = 8;

    private static final double SWELL_TICKS = 6;
    private static final double FADE_TICKS = 20;

    /** A dip is deepest after this time, and it is over after {@link #DIP_OVER_TICKS}. */
    private static final double DIP_TICKS = 1.6;

    private static final double DIP_OVER_TICKS = 10;

    /** How much of a shake goes by the direction of the animal, 0 to 1 (start value). */
    private static final double DIRECTION_SHARE = 0.6;

    /** The turns of the two waves of the noise in one tick. */
    private static final double SLOW_WAVE = 0.265;

    private static final double FAST_WAVE = 0.41;

    private final Source[] roars = newPlaces();
    private final Source[] steps = newPlaces();
    private long now;

    /** Creates a still screen. */
    public ScreenShake() {}

    /** One roar or step. Its place is used again for a later one. */
    private static final class Source {
        private int animal;
        private boolean isUsed;
        private double strength;
        private double directionX;
        private double directionZ;
        private long start;
        private double loudTicks;
    }

    private static Source[] newPlaces() {
        Source[] places = new Source[PLACES];
        for (int i = 0; i < places.length; i++) {
            places[i] = new Source();
        }
        return places;
    }

    /**
     * Adds a roar.
     *
     * @param animal the id of the animal; its last roar goes
     * @param amount the strength at the animal; about 1.5 for the largest
     * @param offsetX where the animal is, seen from the player, in blocks to the east
     * @param offsetZ the same in blocks to the south
     * @param distance how far away it is, in blocks
     * @param range past this distance the roar shakes nothing, in blocks
     * @param loudTicks how long the roar is loud, with its swell
     */
    public void roar(
            int animal,
            double amount,
            double offsetX,
            double offsetZ,
            double distance,
            double range,
            double loudTicks) {
        double near = near(distance, range);
        add(this.roars, animal, amount * near * near, offsetX, offsetZ, loudTicks);
    }

    /**
     * Adds a step, or a body that hits the ground.
     *
     * @param animal the id of the animal; its last step goes
     * @param degrees how far the view dips right beside the animal
     * @param offsetX where the animal is, seen from the player, in blocks to the east
     * @param offsetZ the same in blocks to the south
     * @param distance how far away it is, in blocks
     * @param range past this distance the step shakes nothing, in blocks
     */
    public void step(
            int animal,
            double degrees,
            double offsetX,
            double offsetZ,
            double distance,
            double range) {
        add(this.steps, animal, degrees * near(distance, range), offsetX, offsetZ, 0);
    }

    private static double near(double distance, double range) {
        return range > 0 ? Math.clamp(1 - distance / range, 0.0, 1.0) : 0;
    }

    private void add(
            Source[] places, int animal, double strength, double x, double z, double loudTicks) {
        if (!(strength > 0)) {
            return;
        }
        Source place = placeFor(places, animal);
        double length = Math.sqrt(x * x + z * z);
        place.animal = animal;
        place.isUsed = true;
        place.strength = strength;
        place.directionX = length > 0 ? x / length : 0;
        place.directionZ = length > 0 ? z / length : 0;
        place.start = this.now;
        place.loudTicks = loudTicks;
    }

    /** The place of the animal, else a free one, else the oldest. */
    private static Source placeFor(Source[] places, int animal) {
        Source best = places[0];
        for (Source place : places) {
            if (place.isUsed && place.animal == animal) {
                return place;
            }
            if (best.isUsed && (!place.isUsed || place.start < best.start)) {
                best = place;
            }
        }
        return best;
    }

    /**
     * Ends the roar of an animal early: it died, or a blow stopped it. The shake fades as at the
     * end of a whole roar.
     *
     * @param animal the id of the animal
     */
    public void endRoar(int animal) {
        for (Source roar : this.roars) {
            if (roar.isUsed && roar.animal == animal) {
                roar.loudTicks = Math.min(roar.loudTicks, this.now - roar.start);
            }
        }
    }

    /** Moves the time on by one client tick, and frees the places of what is over. */
    public void tick() {
        this.now++;
        for (int i = 0; i < PLACES; i++) {
            Source roar = this.roars[i];
            roar.isUsed &= this.now - roar.start < roar.loudTicks + FADE_TICKS;
            Source step = this.steps[i];
            step.isUsed &= this.now - step.start < DIP_OVER_TICKS;
        }
    }

    /** Makes the screen still at once, for another world. */
    public void clear() {
        for (int i = 0; i < PLACES; i++) {
            this.roars[i].isUsed = false;
            this.steps[i].isUsed = false;
        }
    }

    /** Returns whether anything shakes the screen now. */
    public boolean isStill() {
        for (int i = 0; i < PLACES; i++) {
            if (this.roars[i].isUsed || this.steps[i].isUsed) {
                return false;
            }
        }
        return true;
    }

    /**
     * Returns how far the view rolls, in degrees: more than 0 leans it to the right.
     *
     * @param viewYaw the yaw of the camera, in degrees
     * @param partialTick the part of the tick that is over, 0 to 1
     */
    public double roll(double viewYaw, double partialTick) {
        double yaw = Math.toRadians(viewYaw);
        double rightX = -Math.cos(yaw);
        double rightZ = -Math.sin(yaw);

        double dips = 0;
        for (Source step : this.steps) {
            if (step.isUsed) {
                double side = step.directionX * rightX + step.directionZ * rightZ;
                dips += DIRECTION_SHARE * side * dip(step, partialTick);
            }
        }
        double shake = roarShake(rightX, rightZ, partialTick, 0);
        return softly(MOST_ROLL * shake + dips, MOST_ROLL);
    }

    /**
     * Returns how far the view tilts, in degrees: more than 0 looks down.
     *
     * @param viewYaw the yaw of the camera, in degrees
     * @param partialTick the part of the tick that is over, 0 to 1
     */
    public double tilt(double viewYaw, double partialTick) {
        double yaw = Math.toRadians(viewYaw);
        double dips = 0;
        for (Source step : this.steps) {
            if (step.isUsed) {
                dips += dip(step, partialTick);
            }
        }
        double shake = roarShake(-Math.sin(yaw), Math.cos(yaw), partialTick, 0.37);
        return softly(MOST_TILT * shake + dips, MOST_TILT);
    }

    /** How far one step takes the view down now, in degrees: down fast, and back with no swing. */
    private double dip(Source step, double partialTick) {
        double time = (this.now - step.start + partialTick) / DIP_TICKS;
        return step.strength * time * Math.exp(1 - time);
    }

    /**
     * The noise of all roars on one axis of the view, -1 to 1.
     *
     * @param axisX the direction of the axis to the east: a roar from there moves it most
     * @param axisZ the same to the south
     * @param shift another number for each axis, so that they do not move together
     */
    private double roarShake(double axisX, double axisZ, double partialTick, double shift) {
        double sum = 0;
        double along = 0;
        for (Source roar : this.roars) {
            if (roar.isUsed) {
                double strength = roar.strength * loudness(roar, partialTick);
                sum += strength;
                along +=
                        strength * Math.abs(roar.directionX * axisX + roar.directionZ * axisZ);
            }
        }
        if (sum <= 0) {
            return 0;
        }
        double level = Math.tanh(sum);
        double share = 1 - DIRECTION_SHARE + DIRECTION_SHARE * along / sum;
        return level * level * share * noise(this.now + partialTick, shift);
    }

    private double loudness(Source roar, double partialTick) {
        double age = this.now - roar.start + partialTick;
        double swell = Math.min(1, age / SWELL_TICKS);
        double left = Math.clamp((roar.loudTicks + FADE_TICKS - age) / FADE_TICKS, 0.0, 1.0);
        return swell * swell * (3 - 2 * swell) * left;
    }

    /** A smooth wave that does not repeat in a visible way, -1 to 1. */
    private static double noise(double ticks, double shift) {
        double slow = Math.sin(2 * Math.PI * (SLOW_WAVE * ticks + shift));
        double fast = Math.sin(2 * Math.PI * (FAST_WAVE * ticks + 2 * shift));
        return 0.6 * slow + 0.4 * fast;
    }

    /** Eases a value toward a limit that it never passes. */
    private static double softly(double value, double most) {
        return most * Math.tanh(value / most);
    }
}
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/client/effect/ShakeView.java
package net.dumbcode.projectnublar.client.effect;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Lays the {@link ScreenShake} on the camera of the player. It turns only the picture: the player's
 * own yaw and pitch stay, so the aim does not move. Vanilla's Distortion Effects setting scales it.
 *
 * <p>Client thread only.
 */
public final class ShakeView {
    private static final ScreenShake SHAKE = new ScreenShake();

    private ShakeView() {
        throw new AssertionError("No ShakeView instances");
    }

    /** Moves the shake on by one client tick. A client with no world has a still screen. */
    public static void tick() {
        if (Minecraft.getInstance().level == null) {
            SHAKE.clear();
            return;
        }
        SHAKE.tick();
    }

    /**
     * A foot or a body of an animal hits the ground. Only a player on the ground feels it, or one
     * whose mount or vehicle stands on it.
     *
     * @param animal the animal
     * @param degrees how far the view dips right beside it
     * @param range past this distance nobody feels it, in blocks
     */
    public static void step(Entity animal, double degrees, double range) {
        Player player = Minecraft.getInstance().player;
        if (player == null || !player.getRootVehicle().onGround()) {
            return;
        }
        double x = animal.getX() - player.getX();
        double z = animal.getZ() - player.getZ();
        SHAKE.step(animal.getId(), degrees, x, z, player.distanceTo(animal), range);
    }

    /**
     * An animal roars.
     *
     * @param animal the animal
     * @param amount the strength at the animal
     * @param range past this distance nobody feels it, in blocks
     * @param loudTicks how long the roar is loud
     */
    public static void roar(Entity animal, double amount, double range, double loudTicks) {
        Player player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        double x = animal.getX() - player.getX();
        double z = animal.getZ() - player.getZ();
        double distance = player.distanceTo(animal);
        SHAKE.roar(animal.getId(), amount, x, z, distance, range, loudTicks);
    }

    /**
     * The roar of an animal broke off.
     *
     * @param animal the animal
     */
    public static void endRoar(Entity animal) {
        SHAKE.endRoar(animal.getId());
    }

    /**
     * Turns the camera by the shake of this frame. All four objects are those of the camera.
     *
     * @param rotation the rotation of the camera
     * @param forwards its direction ahead
     * @param up its direction up
     * @param left its direction to the left
     * @param viewYaw its yaw, in degrees
     * @param partialTick the part of the tick that is over, 0 to 1
     */
    public static void turn(
            Quaternionf rotation,
            Vector3f forwards,
            Vector3f up,
            Vector3f left,
            float viewYaw,
            float partialTick) {
        if (SHAKE.isStill()) {
            return;
        }
        double scale = Minecraft.getInstance().options.screenEffectScale().get();
        if (scale <= 0) {
            return;
        }
        double tilt = Math.toRadians(SHAKE.tilt(viewYaw, partialTick) * scale);
        double roll = Math.toRadians(SHAKE.roll(viewYaw, partialTick) * scale);
        rotation.rotateX((float) -tilt).rotateZ((float) -roll);
        forwards.set(0, 0, -1).rotate(rotation);
        up.set(0, 1, 0).rotate(rotation);
        left.set(-1, 0, 0).rotate(rotation);
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/client/effect/ScreenShakeTest.java
package net.dumbcode.projectnublar.client.effect;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The screen shakes as long as a roar is loud, never past its limits, and toward the animal. */
class ScreenShakeTest {
    private static final double DELTA = 1.0E-9;

    /** A view to the south, with the west on its right. */
    private static final double SOUTH = 0;

    private final ScreenShake shake = new ScreenShake();

    @Test
    void aRoarThatBreaksOffFadesAtOnce() {
        shake.roar(1, 1.5, 0, 5, 5, 64, 60);
        for (int tick = 0; tick < 10; tick++) {
            shake.tick();
        }
        shake.endRoar(1);
        for (int tick = 0; tick < 20; tick++) {
            assertFalse(shake.isStill());
            shake.tick();
        }
        assertTrue(shake.isStill());
    }

    @Test
    void aStepDipsTheViewOnceAndSettles() {
        this.shake.step(1, 1, 0, 1, 0, 20);
        assertEquals(0, this.shake.tilt(SOUTH, 0), DELTA);

        double deepest = 0;
        for (int tick = 0; tick < 8; tick++) {
            deepest = Math.max(deepest, this.shake.tilt(SOUTH, 0.6));
            assertTrue(this.shake.tilt(SOUTH, 0.6) >= 0, "the view swings back up");
            this.shake.tick();
        }
        assertTrue(deepest > 0.8 && deepest <= 1, "deepest " + deepest);
        assertTrue(this.shake.tilt(SOUTH, 0) < 0.15 * deepest);

        tick(2);
        assertTrue(this.shake.isStill());
    }

    @Test
    void theViewRollsTowardTheAnimal() {
        this.shake.step(1, 1, -5, 0, 5, 20);
        this.shake.tick();
        assertTrue(this.shake.roll(SOUTH, 0.5) > 0.1, "an animal on the right");
        assertTrue(this.shake.roll(SOUTH + 180, 0.5) < -0.1, "the player turned round");
        assertEquals(0, this.shake.roll(SOUTH + 90, 0.5), DELTA);
    }

    @Test
    void theRangesAreThoseOfTheSounds() {
        this.shake.step(1, 2, 20, 0, 20, 20);
        this.shake.roar(1, 1.5, 96, 0, 96, 96, 60);
        assertTrue(this.shake.isStill());

        this.shake.step(1, 2, 19, 0, 19, 20);
        assertFalse(this.shake.isStill());
        this.shake.clear();
        this.shake.roar(1, 1.5, 95, 0, 95, 96, 60);
        assertFalse(this.shake.isStill());
    }

    @Test
    void theShakeLastsAsLongAsTheRoarAndThenEnds() {
        this.shake.roar(1, 1.5, 0, 3, 3, 96, 60);
        double swelling = mostTilt(3);
        tick(3);
        double loud = mostTilt(50);
        assertTrue(swelling < loud / 2, swelling + " and " + loud);
        assertTrue(loud > 1);

        tick(27);
        assertTrue(this.shake.isStill());
        assertEquals(0, this.shake.tilt(SOUTH, 0.5), DELTA);
    }

    @Test
    void aHerdAndARoarStayInsideTheLimits() {
        for (int animal = 0; animal < 10; animal++) {
            this.shake.step(animal, 2, -1, 1, 0, 20);
            this.shake.roar(animal, 1.5, -1, 1, 0, 96, 60);
        }
        double most = 0;
        for (int tick = 0; tick < 90; tick++) {
            for (double part = 0; part < 1; part += 0.25) {
                double roll = this.shake.roll(SOUTH, part);
                double tilt = this.shake.tilt(SOUTH, part);
                assertTrue(Math.abs(roll) <= ScreenShake.MOST_ROLL, "roll " + roll);
                assertTrue(Math.abs(tilt) <= ScreenShake.MOST_TILT, "tilt " + tilt);
                most = Math.max(most, Math.abs(tilt));
            }
            this.shake.tick();
        }
        assertTrue(most > 1.5);
        assertTrue(this.shake.isStill());
    }

    @Test
    void aNewStepOfTheSameAnimalReplacesItsOldOne() {
        this.shake.step(1, 1, 0, 1, 0, 20);
        this.shake.step(1, 1, 0, 1, 0, 20);
        ScreenShake single = new ScreenShake();
        single.step(1, 1, 0, 1, 0, 20);
        assertEquals(single.tilt(SOUTH, 0.9), this.shake.tilt(SOUTH, 0.9), DELTA);
    }

    /** The view must not jump between two frames, also when a tick ends. */
    @Test
    void oneTickEndsWhereTheNextOneBegins() {
        this.shake.roar(1, 1.5, 1, 2, 3, 96, 20);
        for (int tick = 0; tick < 39; tick++) {
            double end = this.shake.roll(30, 1);
            this.shake.tick();
            assertEquals(end, this.shake.roll(30, 0), 1.0E-6, "tick " + tick);
        }
    }

    private void tick(int ticks) {
        for (int i = 0; i < ticks; i++) {
            this.shake.tick();
        }
    }

    private double mostTilt(int ticks) {
        double most = 0;
        for (int i = 0; i < ticks; i++) {
            for (double part = 0; part < 1; part += 0.25) {
                most = Math.max(most, Math.abs(this.shake.tilt(SOUTH, part)));
            }
            this.shake.tick();
        }
        return most;
    }
}
```

**Lead decision.** May the shake of a roar last as long as the roar is loud, in place of about 1 second (D324)? Recommendation: yes, with full strength for at most 60 ticks. A longer roar then fades while it goes on.

## B5. Any food fits the jaw that carries it

**What the player sees.** A T. rex carries a piece of meat that is as wide as its mouth. A Velociraptor carries the same item much smaller. A food from another mod fits as well.

**Why it is better than the plan.** D760 draws every carried piece at the fixed scale 0.5 (`food_carry.item_scale`). For a jaw of 0.65 blocks that is a crumb. For a jaw of a young Dilophosaurus it is wider than the head.

**Package and rows.** F2.13 (D760). RC43.

**How it works.** Vanilla 26.2 gives the box round the drawn item: `ItemStackRenderState.getModelBoundingBox()` (read in the sources, line 118). The scale is `mouth width × share ÷ longest side of that box`. The mouth width comes from the bake with the opening point (D500), times the size of the animal. Client only, no state, nothing saved.

**Start values and their source.** Share 1.2, so both ends of the piece stick out of the mouth a little (guess). Limits 0.15 and 2.5 (guess). Width of the head cubes, measured in the model files, in blocks at scale 1: T. rex 0.65, Velociraptor 0.40, Dilophosaurus 0.33, Triceratops 0.50, Brachiosaurus 0.33, Gallimimus 0.18. The config key becomes `food_carry.mouth_share` (1.2) in place of `food_carry.item_scale`.

**Cost.** One division per carrying animal and frame.

**Call.** In the food layer of F2.13, after `ItemModelResolver` filled the item state and before the item is submitted: `float scale = FoodFit.scale(box.getXsize(), box.getYsize(), box.getZsize(), mouthWidth, share);`

```java
// file: common/src/main/java/net/dumbcode/projectnublar/client/renderer/FoodFit.java
package net.dumbcode.projectnublar.client.renderer;

/**
 * The size at which an animal carries a piece of food: as wide as its mouth, whatever the item is.
 *
 * <p>Pure: lengths in blocks.
 */
public final class FoodFit {
    /** An item is never drawn smaller or larger than this (start values). */
    private static final double LEAST_SCALE = 0.15;

    private static final double MOST_SCALE = 2.5;

    private FoodFit() {
        throw new AssertionError("No FoodFit instances");
    }

    /**
     * Returns the scale of a carried item, or 0 for an item with nothing to draw.
     *
     * @param sizeX the size of the drawn item from side to side
     * @param sizeY its height
     * @param sizeZ its depth
     * @param mouthWidth the width of the mouth of this animal at its present size
     * @param mouthShare how long the longest side of the food is against the mouth; 1 for as wide
     */
    public static float scale(
            double sizeX, double sizeY, double sizeZ, double mouthWidth, double mouthShare) {
        double longest = Math.max(sizeX, Math.max(sizeY, sizeZ));
        if (!(longest > 0) || !(mouthWidth > 0)) {
            return 0;
        }
        double wanted = mouthWidth * mouthShare / longest;
        return (float) Math.clamp(wanted, LEAST_SCALE, MOST_SCALE);
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/client/renderer/FoodFitTest.java
package net.dumbcode.projectnublar.client.renderer;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Food of any size is as wide as the mouth that carries it. */
class FoodFitTest {
    private static final double DELTA = 1.0E-6;
    private static final double FLAT = 1 / 16.0;

    @Test
    void aFlatItemIsAsWideAsTheMouth() {
        assertEquals(0.65F, FoodFit.scale(1, 1, FLAT, 0.65, 1), DELTA);
        assertEquals(0.78F, FoodFit.scale(1, 1, FLAT, 0.65, 1.2), DELTA);
    }

    @Test
    void aLongItemOfAnotherModFitsToo() {
        double scale = FoodFit.scale(0.2, 3, 0.2, 0.6, 1);
        assertEquals(0.6, 3 * scale, DELTA);
    }

    @Test
    void theLimitsHold() {
        assertEquals(2.5F, FoodFit.scale(0.01, 0.01, 0.01, 0.65, 1), DELTA);
        assertEquals(0.15F, FoodFit.scale(1, 1, 1, 0.05, 1), DELTA);
    }

    @Test
    void anItemWithNoModelIsNotDrawn() {
        assertEquals(0, FoodFit.scale(0, 0, 0, 0.65, 1), DELTA);
        assertEquals(0, FoodFit.scale(1, 1, 1, 0, 1), DELTA);
        assertEquals(0, FoodFit.scale(Double.NaN, 1, 1, 0.65, 1), DELTA);
    }
}
```

**Lead decision.** None.

## B6. A swipe leaves one round arc

**What the player sees.** The tail of a Brachiosaurus or the claw of a Velociraptor cuts a pale arc in the air that is round, narrows to its end and fades. A slow and a fast computer show the same arc.

**Why it is better than the plan.** The plan has 6 points per trail and says that the arc is curved (audit 44), but not how. A tail tip that turns 90 degrees in 3 ticks gives 3 or 4 corners at 20 points a second. This design fills in the curve between the points.

**Package and rows.** F2.14 "Air trails" (audit 44, D335). OL40, OL42 to OL48, OL118, OL119, OL121. The same class can serve the dart of F4.5 (OL111) and the wing tips of the Pteranodon in R08 (OL115).

**How it works**

- State: one `ArcTrail` per running strike, client only. It exists from `air_trail_start` until its last point is too old, so the arc fades after the strike has ended. A new strike starts a new arc.
- Each drawn frame gives it the place of the tip in the world. It takes at most 3 places per tick, only when the tip moved far enough, and drops the oldest.
- A place counts for 6 ticks. Length is time, not a number of frames.
- The strip starts at the tip of this frame, not at the last place, so it never hangs behind a fast tail (audit 44). A move of more than 16 blocks since the last frame, or a frame after a pause, clears it.
- Drawing: a curve through the places (Catmull-Rom, one more point between each two), as one strip that faces the camera. Width and opacity fall with the age.

**Start values and their source.** 12 places, 3 per tick and 6 ticks: OctoLib takes 3 per tick at 5 ticks. Least way 0.15 × width: OctoLib. Width 0.25 blocks × size ratio: plan and OL121. `effects.air_trail_points` (6) becomes `effects.air_trail_ticks` (6).

**Cost.** At most 24 points and 23 quads per strike, no objects. Not drawn past 32 blocks.

**Call.** `DinosaurRenderer.submit`, in the trail layer of F2.14: `trail.add(...)` with the tip of the pose of this frame, then `int count = trail.curve(x, y, z, now, points)` with the same tip and one strip with a vanilla translucent render type. The array `points` belongs to the layer: `new double[ArcTrail.MOST_VALUES]`.

**No trail is drawn until the Air trails art is Done.** The class can be built and tested before.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/client/effect/ArcTrail.java
package net.dumbcode.projectnublar.client.effect;

/**
 * The way of a tail tip or a claw through the air in the last few ticks, as a smooth curve. In game
 * it is the pale arc behind a swipe.
 *
 * <p>Pure: places in the world and ticks. One object per strike, on the render thread. It makes no
 * object after its creation.
 */
public final class ArcTrail {
    /** How many places it keeps. */
    static final int PLACES = 12;

    /** The numbers of one point of {@link #curve}: x, y, z and the part of its life left. */
    public static final int VALUES_PER_POINT = 4;

    /** The length of an array that holds every curve. */
    public static final int MOST_VALUES = 2 * PLACES * VALUES_PER_POINT;

    /** At most 3 places in a tick, so a fast computer does not fill the trail with one tick. */
    private static final double LEAST_TICKS = 1 / 3.0;

    private final double[] placeX = new double[PLACES];
    private final double[] placeY = new double[PLACES];
    private final double[] placeZ = new double[PLACES];
    private final double[] time = new double[PLACES];
    private final double lifeTicks;
    private final double leastWay;
    private int oldest;
    private int count;

    /**
     * Creates the empty trail of a strike.
     *
     * @param lifeTicks how long a place counts, in ticks, above 0
     * @param leastWay a new place is at least this far from the last one, in blocks
     */
    public ArcTrail(double lifeTicks, double leastWay) {
        if (!(lifeTicks > 0)) {
            throw new IllegalArgumentException("A trail needs a life above 0: " + lifeTicks);
        }
        this.lifeTicks = lifeTicks;
        this.leastWay = leastWay;
    }

    /**
     * Notes where the tip is now. A tip that rests, or a frame right after the last one, adds
     * nothing.
     *
     * @param x the place of the tip in the world
     * @param y the same, up
     * @param z the same
     * @param now the time in ticks, with the part of this tick; it never goes back
     */
    public void add(double x, double y, double z, double now) {
        forget(now);
        if (this.count > 0) {
            int last = index(this.count - 1);
            double wayX = x - this.placeX[last];
            double wayY = y - this.placeY[last];
            double wayZ = z - this.placeZ[last];
            double way = wayX * wayX + wayY * wayY + wayZ * wayZ;
            if (now - this.time[last] < LEAST_TICKS || way < this.leastWay * this.leastWay) {
                return;
            }
        }
        if (this.count == PLACES) {
            dropOldest();
        }
        int free = index(this.count);
        this.placeX[free] = x;
        this.placeY[free] = y;
        this.placeZ[free] = z;
        this.time[free] = now;
        this.count++;
    }

    /** Forgets every place: the animal teleported, or was not drawn for a while. */
    public void clear() {
        this.count = 0;
    }

    /** Drops the places that are too old. */
    private void forget(double now) {
        while (this.count > 0 && now - this.time[this.oldest] >= this.lifeTicks) {
            dropOldest();
        }
    }

    private void dropOldest() {
        this.oldest = (this.oldest + 1) % PLACES;
        this.count--;
    }

    private int index(int place) {
        return (this.oldest + place) % PLACES;
    }

    /** Returns whether nothing is left to draw. A trail that never got a place is over too. */
    public boolean isOver(double now) {
        forget(now);
        return this.count == 0;
    }

    /**
     * Writes the curve from its oldest point to the tip of this frame. Between two places lies one more
     * point of a smooth curve through all of them.
     *
     * @param tipX where the tip is in this frame
     * @param tipY the same, up
     * @param tipZ the same
     * @param now the time in ticks, with the part of this tick
     * @param out gets {@link #VALUES_PER_POINT} numbers per point: x, y, z, and 1 for a new point
     *     down to 0 for one that fades out; at least {@link #MOST_VALUES} long
     * @return the number of points, 0 when there are fewer than 2 places
     */
    public int curve(double tipX, double tipY, double tipZ, double now, double[] out) {
        forget(now);
        if (this.count < 2) {
            return 0;
        }
        int points = 0;
        for (int place = 0; place < this.count; place++) {
            int at = index(place);
            double left = left(now, this.time[at]);
            write(out, points++, this.placeX[at], this.placeY[at], this.placeZ[at], left);
            if (place + 1 < this.count) {
                int next = index(place + 1);
                write(
                        out,
                        points++,
                        middle(this.placeX, place),
                        middle(this.placeY, place),
                        middle(this.placeZ, place),
                        (left + left(now, this.time[next])) / 2);
            }
        }
        // The tip of this frame is newer than the last place, but for the frame that added it.
        if (now > this.time[index(this.count - 1)]) {
            write(out, points++, tipX, tipY, tipZ, 1);
        }
        return points;
    }

    private double left(double now, double born) {
        return Math.clamp(1 - (now - born) / this.lifeTicks, 0.0, 1.0);
    }

    /** The middle of the Catmull-Rom curve between a place and the next one. */
    private double middle(double[] values, int place) {
        double from = values[index(place)];
        double to = values[index(place + 1)];
        // Past an end the curve goes on straight.
        double before = place > 0 ? values[index(place - 1)] : 2 * from - to;
        double after = place + 2 < this.count ? values[index(place + 2)] : 2 * to - from;
        return (9 * (from + to) - before - after) / 16;
    }

    private static void write(
            double[] out, int point, double x, double y, double z, double left) {
        int start = point * VALUES_PER_POINT;
        out[start] = x;
        out[start + 1] = y;
        out[start + 2] = z;
        out[start + 3] = left;
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/client/effect/ArcTrailTest.java
package net.dumbcode.projectnublar.client.effect;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The trail of a swipe is round, ends with the swipe and does not depend on the frame rate. */
class ArcTrailTest {
    private static final double DELTA = 1.0E-9;
    private static final double LIFE = 6;

    private final double[] out = new double[ArcTrail.MOST_VALUES];

    @Test
    void aSwipeOfFourPlacesIsRound() {
        ArcTrail trail = new ArcTrail(LIFE, 0.01);
        for (int tick = 0; tick < 4; tick++) {
            addOnCircle(trail, tick * 30, tick);
        }
        assertEquals(7, curve(trail, 3));

        // A straight line between two places 30 degrees apart would cut the circle by 0.034.
        for (int point = 0; point < 7; point++) {
            assertEquals(1, radius(point), point == 3 ? 0.002 : 0.02, "point " + point);
        }
    }

    @Test
    void theFrameRateDoesNotChangeTheLength() {
        ArcTrail slow = new ArcTrail(LIFE, 0.01);
        ArcTrail fast = new ArcTrail(LIFE, 0.01);
        for (int frame = 0; frame <= 9; frame++) {
            addOnCircle(slow, frame * 10, frame / 3.0 + 0.001 * frame);
        }
        for (int frame = 0; frame <= 900; frame++) {
            addOnCircle(fast, frame * 0.1, frame / 300.0);
        }
        assertEquals(19, curve(slow, 3.1));
        int points = curve(fast, 3.1);
        assertTrue(points >= 15 && points <= 19, "points " + points);
    }

    @Test
    void aRestingTipAddsNothing() {
        ArcTrail trail = new ArcTrail(LIFE, 0.05);
        trail.add(1, 2, 3, 0);
        trail.add(1, 2.01, 3, 1);
        assertEquals(0, curve(trail, 1));
        trail.add(1, 2.1, 3, 2);
        assertEquals(3, curve(trail, 2));
    }

    @Test
    void theTrailFadesOutAfterTheSwipe() {
        ArcTrail trail = new ArcTrail(LIFE, 0.01);
        trail.add(0, 0, 0, 0);
        trail.add(1, 0, 0, 1);
        assertEquals(3, curve(trail, 3));
        assertEquals(0.5, this.out[3], DELTA);
        assertEquals(0.5, this.out[4], DELTA);
        assertFalse(trail.isOver(6.5));
        assertTrue(trail.isOver(7));
    }

    @Test
    void aLongSwipeDropsItsOldestPlaces() {
        ArcTrail trail = new ArcTrail(100, 0.01);
        for (int tick = 0; tick < 50; tick++) {
            trail.add(tick, 0, 0, tick);
        }
        int points = curve(trail, 49);
        assertEquals(2 * ArcTrail.PLACES - 1, points);
        assertEquals(50 - ArcTrail.PLACES, this.out[0], DELTA);
        assertEquals(49, this.out[(points - 1) * ArcTrail.VALUES_PER_POINT], DELTA);
    }

    @Test
    void aTrailWithNoLifeIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> new ArcTrail(0, 0.1));
    }

    @Test
    void theStripStartsAtTheTipOfThisFrame() {
        ArcTrail trail = new ArcTrail(LIFE, 0.01);
        trail.add(0, 0, 0, 0);
        trail.add(1, 0, 0, 1);
        trail.add(1.9, 0, 0, 1.2);
        int points = trail.curve(1.9, 0, 0, 1.2, this.out);
        assertEquals(4, points);
        assertEquals(1.9, this.out[(points - 1) * ArcTrail.VALUES_PER_POINT], DELTA);
        assertEquals(1, this.out[points * ArcTrail.VALUES_PER_POINT - 1], DELTA);
    }

    @Test
    void aTeleportStartsANewTrail() {
        ArcTrail trail = new ArcTrail(LIFE, 0.01);
        trail.add(0, 0, 0, 0);
        trail.clear();
        trail.add(50, 0, 0, 1);
        trail.add(51, 0, 0, 2);
        assertEquals(3, trail.curve(51, 0, 0, 2, this.out));
        assertEquals(50, this.out[0], DELTA);
    }

    /** The points of the curve without the tip of the frame. */
    private int curve(ArcTrail trail, double now) {
        int points = trail.curve(1.0E6, 0, 0, now, this.out);
        boolean hasTip = points > 0 && this.out[(points - 1) * ArcTrail.VALUES_PER_POINT] == 1.0E6;
        return hasTip ? points - 1 : points;
    }

    private static void addOnCircle(ArcTrail trail, double degrees, double now) {
        double angle = Math.toRadians(degrees);
        trail.add(Math.cos(angle), 5, Math.sin(angle), now);
    }

    private double radius(int point) {
        int start = point * ArcTrail.VALUES_PER_POINT;
        return Math.hypot(this.out[start], this.out[start + 2]);
    }
}
```

**Lead decision.** None for the strikes. A faint streak behind the dart of F4.5, so that the player sees a miss in the dark, is a small new thing: recommendation yes, 5 ticks long and 0.05 blocks wide.

## Smaller points that need no design

- **Shadow at rest** (F2.4, RC52, fault N3): the shadow of a lying animal is as small as that of a standing one. Radius × 1.25, eased over 10 ticks.
- **Slots that take the held item** (F1.10, OL128): while the player holds a syringe or a tube on the cursor, light every slot that accepts it with the slot glow of D305 at half strength. Lead decision.
- **Coloured flash** (D491, RC1): the reason of the decision no longer holds. Nublar already lays coloured light on the ground with no shader (`J/client/vehicle/GroundLight.java:37`, the red shine of the brake lights). A flash of a fence short circuit could use the same picture. Lead decision; recommendation: reopen it, for the fence short circuit only, after the Beta.
- **Icons on Xaero's minimap** (BH.2, RC84): a few JSON files show the head of each species in place of a dot, with no dependency. It needs a yes, as the add-ons of D1053 did. Recommendation: yes, with BH.2.

## Questions for the lead

1. B2: may the body lean up to 5 degrees (Triceratops 3, Brachiosaurus 0) into a curve in the Beta, although D337 put the lean after it? Recommended: yes.
2. B4: may a roar shake the screen while it is loud, at most 60 ticks, in place of about 1 second (D324)? Recommended: yes.
3. Slots that accept the item on the cursor glow at half strength (OL128)? Recommended: yes, in F1.10.
4. A faint streak behind the dart of F4.5 (OL111)? Recommended: yes, 5 ticks long and 0.05 blocks wide.
5. D491: a coloured flash on the ground at a fence short circuit, made as the brake light shine is, with no shader? Recommended: after the Beta.
6. Head icons of the species for Xaero's minimap (RC84)? Recommended: yes, in BH.2.
