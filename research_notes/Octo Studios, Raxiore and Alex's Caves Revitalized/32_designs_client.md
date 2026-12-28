# Designs: client, animation and effects (B1 to B6)

Six designs from the ledger `22_ledger_client_effects_clips.md`, strongest first. All code here is Nublar's own; the other mods gave only the idea and the measured numbers. The Java blocks were compiled against the mod and their unit tests ran; nothing ran in the game. The vanilla names were read in the 26.2 sources, the GeckoLib calls in Nublar's own classes.

| Design | What the player sees | Package |
|---|---|---|
| B1 | The tail of a walking T. rex, Velociraptor and Triceratops swings as a wave, in time with the legs | F2.11 |
| B2 | A walking animal bends its body into a turn, and its tail rolls | F2.11 (the lean is an idea, D337) |
| B3 | A T. rex bows its whole body to look down at the player | F2.11 |
| B4 | The shake of the screen tells where the giant stands | F2.14 (a longer shake is an idea, D324) |
| B5 | Any food fits the jaw that carries it | not worth building |
| B6 | A fast swipe leaves a round arc, not a polygon | F2.14 |

B1, B2 and B3 are proposals for F2.11, which has no code yet. They are new motion made by code, so the lead sees them in a playtest before they stay.

Rules for all of them:

- They are layers of the runner of F2.11 and have no rules of their own for that. The state steps on the client tick and a frame only reads it. The runner starts a layer at rest when the animal comes into view, after a move of more than 16 blocks in a tick and after a pause of more than 10 ticks (D397). It then calls the `reset()` of B1 and B2.
- A frame takes its part of the tick from the render state (`state.getPartialTick()`), not from the age of the animal. When the game is frozen the age has no fraction.
- They end at 32 blocks with the other layers (backlog 6090), and at death (audit 90).
- No design needs a new clip, a shader, a library or a synced value.
- Angles are in degrees of the clip files: `+x` looks down, `+y` turns the front to the animal's right and a tail tip to its left, `+z` leans to the left. GeckoLib negates x and y on load, so `ThroatBones` negates them too.
- The hips of the T. rex, Velociraptor, Dilophosaurus, Gallimimus and Triceratops do not carry the legs: in the model files the thighs hang on the root. So a small turn of the hips moves no foot. Only the front legs of the Brachiosaurus hang on its hips. B2 and B3 leave its hips alone.
- All layers of a frame are summed first. Then the runner holds each joint once inside its bend budget and keeps the body out of the ground (F2.9, backlog 5689). A layer never limits itself, or two of them pass the budget together. That table does not exist yet; the numbers here stay inside what the artist's own poses use (10 degrees per tail joint).

## B1. The tail of a walking giant swings with its legs

**What the player sees.** The tail of a walking T. rex runs as a slow wave: the root moves first, the tip last and widest. It swings to the side of the leg that goes back. When the animal stops, the wave dies out in half a second.

**Why it is better than the plan.** F2.11 has a tail that lags behind turns. On a straight walk that tail is still. Measured on the clip files, the whole tail of Nublar's T. rex swings 5.3 degrees sideways per step, that of the Velociraptor 4.7 and that of the Triceratops 0. The Raxiores T. rex swings 82. The Dilophosaurus (16), Gallimimus (45) and Brachiosaurus (83) already swing in their clips, so they get nothing from this design.

**Package and rows.** Proposal for F2.11, a new line beside "Tail lag". AN1, AN2, AN3, AN15.

**How it works**

- State: one `WalkTail` per animal, client only, a field of `DinoAnimator`. Nothing is saved or sent.
- Client tick: the animator gives it the gait phase and the pace of the legs. From F2.10 on this is the one shared phase of its gait clock, which the footfalls use too. Until then it is the place of the walk clip. The wave follows the legs and never jumps: when the clip changes from walk to run, it catches up over some ticks.
- Frame: joint `i` of `n` turns by `tip × share(i) × cos(leg angle + 50° − i × lag)`. Leg angle 0 is where the swing of the left thigh, taken as one smooth wave, is farthest back.
- The wave stops when the animal stands, turns on the spot, swims, dies or plays an action (bite, eat, drink).
- The breathing sway keeps its up and down. Its sideways part (2 degrees per joint) fades out as the wave fades in, so the tail has one beat.

**Start values and their source**

| Value | T. rex | Velociraptor | Triceratops | Source |
|---|---|---|---|---|
| Swing of the last joint, walk | ±10° | ±8° | ±8° | T. rex: the artist's turn pose uses 10° per joint. Raxiores: a range of 52° at the last joint. The other two are guesses |
| Swing of the last joint, run | ±7° | ±6° | ±6° | guess: the tail is stiffer in a run |
| Swing of the left thigh farthest back, walk | 176° of the clip | 181° | 295° | the base wave of the thigh keys in Nublar's clips (T. rex female 179, male 173) |
| The same, run | 358° | 180° | 320° | the same |
| Delay per joint | 45° | 30° | 45° | Alioramus walk of Raxiores: 45° each. Velociraptor: guess, its tail is stiff |
| Share per joint | 0.25, 0.37, 0.63, 1 | same | same | Raxiores T. rex: 13, 19, 33, 52 |

The farthest key of the thigh itself lies up to 44° beside the base wave (Velociraptor walk 224°, T. rex walk 206°), because a leg goes forward faster than back. The wave of the tail is smooth, so it follows the base wave.

With these numbers the tail tip of the model moves to each side by 0.72 blocks (T. rex), 0.67 (Velociraptor) and 0.26 (Triceratops), worked out from the joints of the model files.

The numbers of a species stay in code, beside those of `WalkLegs`. A test checks the thigh phases against the clip files, so a new clip that moves them fails the build.

**Cost at 100 animals.** At most 400 cosines per frame, only for walking animals within 32 blocks. A still tail and the species without a wave return before the first one. Not measured; the breathing sway takes 12 per animal today. No objects per frame.

**Tests.** The unit tests below, and one client GameTest: a T. rex that walks straight for 100 ticks moves its tail tip at least 0.3 blocks to each side of its middle, and its feet do not slide more than before. A Triceratops moves it at least 0.1.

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
+        if (strength <= 0 || walk.strength(partialTick) <= 0) {
+            return;
+        }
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
+        float partialTick = state.getPartialTick();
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
 * the animal. A leg angle is the way through one stride. It is 0 where the swing of the left thigh,
 * taken as one smooth wave, is farthest back. The farthest key of a walk clip lies up to 44 degrees
 * beside that, because a leg goes forward faster than back.
 *
 * @param walkDegrees how far the last joint swings to each side in a walk
 * @param runDegrees the same in a run
 * @param walkBack where the swing of the left thigh is farthest back in the walk clip, 0 to 360
 * @param runBack the same in the run clip
 * @param lagDegrees how much later each joint swings than the one before it
 */
public record TailWave(
        double walkDegrees, double runDegrees, double walkBack, double runBack, double lagDegrees) {
    private static final double FULL_TURN = 360;

    /** The first joint swings this much before the leg angle is 0. */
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
    void theSwingOfTheThighIsWhereTheNumbersSay() throws IOException {
        assertBack("tyrannosaurus_rex", "tyrannosaurus_rex", "run");
        assertBack("tyrannosaurus_rex_male", "tyrannosaurus_rex", "run");
        assertBack("velociraptor", "velociraptor", "run");
        assertBack("velociraptor_sorna", "velociraptor", "run");
        assertBack("triceratops", "triceratops", "Sprint ");
    }

    /** The whole tail, with the joints of the model in their places, and not the angles alone. */
    @Test
    void theTipGoesToTheSideOfTheLegThatPushesBack() throws IOException {
        TailWave wave = waveOf("tyrannosaurus_rex");
        double[] lengths = tailLengths("tyrannosaurus_rex");
        double most = 0;
        for (int angle = 0; angle < 360; angle++) {
            most = Math.max(most, tipToTheLeft(wave, lengths, angle));
        }
        assertTrue(most > 0.6 && most < 0.85, "the tip swings " + most + " blocks");
        assertTrue(tipToTheLeft(wave, lengths, 0) > 0.9 * most, "left leg back: tip to the left");
        assertTrue(tipToTheLeft(wave, lengths, 180) < -0.9 * most, "right leg back");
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

    /** Returns how far the tip is to the left of the animal, in blocks at model size. */
    private static double tipToTheLeft(TailWave wave, double[] lengths, double legAngle) {
        double turned = 0;
        double left = 0;
        for (int joint = 0; joint < lengths.length; joint++) {
            turned += wave.yawDegrees(joint, lengths.length, legAngle, wave.tipDegrees(false));
            left += lengths[joint] * Math.sin(Math.toRadians(turned));
        }
        return left / 16;
    }

    /** Returns the way from each tail joint to the next one, and to the end of the last cube. */
    private static double[] tailLengths(String file) throws IOException {
        JsonObject model =
                read("/assets/projectnublar/geckolib/models/entity/" + file + ".geo.json");
        double[] places = new double[5];
        JsonObject shape = model.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
        for (JsonElement element : shape.getAsJsonArray("bones")) {
            JsonObject bone = element.getAsJsonObject();
            String name = bone.get("name").getAsString();
            if (!name.matches("tail[1-4]")) {
                continue;
            }
            places[name.charAt(4) - '1'] = bone.getAsJsonArray("pivot").get(2).getAsDouble();
            for (JsonElement cube : bone.getAsJsonArray("cubes")) {
                JsonObject box = cube.getAsJsonObject();
                double end =
                        box.getAsJsonArray("origin").get(2).getAsDouble()
                                + box.getAsJsonArray("size").get(2).getAsDouble();
                places[4] = Math.max(places[4], end);
            }
        }
        double[] lengths = new double[4];
        for (int joint = 0; joint < 4; joint++) {
            lengths[joint] = places[joint + 1] - places[joint];
            assertTrue(lengths[joint] > 0, "tail" + (joint + 1));
        }
        return lengths;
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
        return read("/assets/projectnublar/geckolib/animations/entity/" + file + ".animation.json")
                .getAsJsonObject("animations");
    }

    private static JsonObject read(String path) throws IOException {
        try (InputStream stream = TailWaveTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, path);
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8))
                    .getAsJsonObject();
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

**What the player sees.** A T. rex that walks a curve turns its chest and neck into it first. Its tail follows on the outside, and rolls a little as it swings, so it droops like a heavy tail and not like a door.

**Why it is better than the plan.** The turn poses `turn_left` and `turn_right` show only in a turn on the spot, and only the T. rex and the Velociraptor have them. In a walking turn the body stays straight. F2.11 moves the head and the tail, but nothing moves the chest between them, and the tail only yaws.

**Package and rows.** Proposal for F2.11, between "Head look" and "Tail lag". AN4, AN5, RC35.

**How it works**

- State: one `TurnBend` per animal, client only. One damped spring. Nothing is saved or sent.
- Client tick: `bend goal = body turn in this tick ÷ full turn`, from -1 (left) to 1 (right), 0 while the animal turns on the spot, because the artist's turn pose shows there.
- Frame: the chest bone turns by `trunk × bend`, and each tail joint rolls by a share of the sideways turn that B1 and the tail lag gave it.

**Start values and their source**

| Species | Chest bones (first one that the model has) | Trunk | Full turn per tick | Tail roll share |
|---|---|---|---|---|
| T. rex | `shoulders` | 8° | 3° | 0.25 |
| Velociraptor | `shoulders` | 10° | 8° | 0.25 |
| Dilophosaurus | `shoulders` | 8° | 6° | 0.25 |
| Gallimimus | `chest` | 6° | 8° | 0.25 |
| Triceratops | `shoulder` | 4° | 4° | 0.4 |
| Brachiosaurus | `shoulder1`, `shoulder` | 3° | 2° | 0.25 |

Source: the artist's turn pose has 10° at the shoulders and a tail roll of 2.5° for 10° of turn (0.25). Raxiores rolls the Triceratops tail by 67° for 175° in sum (0.38). The rest are guesses for the playtest. The numbers stay in code, as those of B1.

The tail lag and the turn pose must not fight: the artist's pose curls the tail into the turn (fault N1). When the tail lag of F2.11 comes in, take `tail` out of `TurnPoseController.BODY_BONES` (`DinoAnimator.java:817`).

**Cost at 100 animals.** One exponential per animal and client tick, no objects. Not measured.

**Tests.** The unit tests below. Client GameTest: a T. rex that walks a circle has its chest turned to the inside, and the drawn feet stay within 1 pixel of the same walk without this layer.

**Calls from existing classes**

- `DinoAnimator.clientTick()`, after `followTurn()`:

```diff
+        float turn = Mth.wrapDegrees(this.dinosaur.yBodyRot - this.dinosaur.yBodyRotO);
+        boolean isShown = this.gait.moving() && this.turn == TurnIntent.NONE && !floats()
+                && !this.clips.isPlaying() && !this.dinosaur.isDeadOrDying();
+        this.turnBend.tick(isShown ? turn : 0);
```

- `ThroatBones`: a method `bend(snapshots, turnBend, partialTick, strength)` that adds the chest yaw with `turn(...)`, so the throat follows the neck. The roll goes on with `pose.setRotZ(pose.getRotZ() + ...)`. Roll keeps its sign from file to model.
- `DinosaurRenderer.adjust`, after the wave of B1. The tail roll comes last, when all sideways turns of the tail are known.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/animation/TurnBend.java
package net.dumbcode.projectnublar.entity.dinosaur.animation;

import java.util.Objects;

/**
 * How the body of one animal bends while it walks or runs a curve: the chest turns into the curve,
 * and the tail rolls as it swings. The client tick moves it on, and a frame only reads it.
 *
 * <p>Angles are in degrees of the clip files: a positive yaw turns the chest to the right of the
 * animal. Client only. Nothing is saved or sent.
 */
public final class TurnBend {
    /** No tail joint rolls more than this by code, in degrees (start value). */
    private static final double MOST_TAIL_ROLL = 12;

    private final Shape shape;
    private double bend;
    private double bendBefore;
    private double bendSpeed;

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
     * @param tailRollShare how much a tail joint rolls for each degree of its sideways turn
     * @param followTicks how long the body needs for most of the way into a turn, above 0
     */
    public record Shape(
            double trunkDegrees, double fullTurnDegrees, double tailRollShare, double followTicks) {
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
     */
    public void tick(double turnDegrees) {
        double goal = Math.clamp(turnDegrees / this.shape.fullTurnDegrees, -1.0, 1.0);

        // A spring with no overshoot, solved exactly for one tick.
        double pace = 2 / this.shape.followTicks;
        double fade = Math.exp(-pace);
        double away = this.bend - goal;
        double push = this.bendSpeed + pace * away;
        this.bendBefore = this.bend;
        this.bend = goal + (away + push) * fade;
        this.bendSpeed = (this.bendSpeed - pace * push) * fade;
    }

    /** Straightens the body at once, for an animal that comes into view or was moved far. */
    public void reset() {
        this.bend = 0;
        this.bendBefore = 0;
        this.bendSpeed = 0;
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

/** The body bends into a curve with no overshoot, and straightens after it. */
class TurnBendTest {
    private static final double DELTA = 1.0E-3;

    private static final TurnBend.Shape REX = new TurnBend.Shape(8, 3, 0.25, 6);

    private final TurnBend bend = new TurnBend(REX);

    @Test
    void theChestTurnsToTheInsideOfTheCurve() {
        turn(60, 3);
        assertEquals(8, this.bend.trunkYaw(1), DELTA);

        turn(120, -3);
        assertEquals(-8, this.bend.trunkYaw(1), DELTA);
    }

    @Test
    void theBodyNeverBendsPastItsGoal() {
        double before = 0;
        for (int tick = 0; tick < 60; tick++) {
            this.bend.tick(9);
            double now = this.bend.trunkYaw(1);
            assertTrue(now >= before && now <= 8 + DELTA, "tick " + tick);
            before = now;
        }
    }

    @Test
    void aWideCurveBendsTheBodyLess() {
        turn(60, 1);
        assertEquals(8 / 3.0, this.bend.trunkYaw(1), DELTA);
    }

    @Test
    void theBodyIsStraightAgainAfterTheTurn() {
        turn(40, 3);
        turn(60, 0);
        assertEquals(0, this.bend.trunkYaw(0.5F), DELTA);
    }

    @Test
    void aTickEndsWhereTheNextOneBegins() {
        turn(3, 3);
        double end = this.bend.trunkYaw(1);
        this.bend.tick(3);
        assertEquals(end, this.bend.trunkYaw(0), 1.0E-12);
    }

    @Test
    void theTailRollsAsInThePoseOfTheArtist() {
        assertEquals(-2.5, this.bend.tailRoll(10), DELTA);
        assertEquals(2.5, this.bend.tailRoll(-10), DELTA);
        assertEquals(-12, this.bend.tailRoll(90), DELTA);
    }

    @Test
    void anAnimalThatComesIntoViewIsStraight() {
        turn(40, 3);
        this.bend.reset();
        assertEquals(0, this.bend.trunkYaw(0), DELTA);
        assertEquals(0, this.bend.trunkYaw(1), DELTA);
        assertThrows(IllegalArgumentException.class, () -> new TurnBend.Shape(3, 0, 0.25, 12));
    }

    private void turn(int ticks, double degrees) {
        for (int tick = 0; tick < ticks; tick++) {
            this.bend.tick(degrees);
        }
    }
}
```

**Lead decision.** None. The width of the bend is set in the playtest.

### Idea: the body leans into the curve

**What the player would see.** A running animal leans to the inside of its curve by up to 5 degrees (Triceratops 3, Brachiosaurus 0), and its head stays level.

**Rule.** Lean = `atan(speed × turn ÷ gravity)` (turn in radians, gravity 0.08 blocks per tick²), times a share of 0.5, up to the limit, through the same spring. The hips roll by it, and the head rolls back by 0.8 of it.

**Open faults (Codex, confirmed):**
- D337 puts a lean after the Beta, and after the legs are placed by code (F2.9).

**Not checked:** whether a gap opens at the thigh when the hips roll and the legs do not, and how far the drawn body moves away from its hit parts.

## B3. A T. rex bows its whole body to look down at you

**What the player sees.** The player stands near the feet of a T. rex. It lowers its chest, its tail stays level behind it as a counterweight, and the head comes down toward the player. When something stands high, it rears its chest up. Today and in the plan, only the neck would bend.

**Why it is better than the plan.** F2.11 gives the T. rex about 21 degrees of pitch over its whole neck. A player who stands near it needs more than that, so the animal would look over the player's head. The bow adds 7.5 degrees and lowers the head by 0.41 blocks more (worked out from the joints of the model). It does not reach a player right under the jaw.

**Package and rows.** Proposal for F2.11 "Head look". AN6, RC29.

**How it works**

- Pure function, no own state. The head look first holds the wanted pitch between the farthest reach down and up of the species (`limits.reach(true)`, `limits.reach(false)`) and then eases it with its spring. So the spring never runs against a wall. The function shares the eased pitch between head, neck and trunk.
- The trunk starts to help when the wanted pitch is past half of what head and neck can do, and it takes over smoothly.
- The tail root turns back by the same angle as the hips, so the tail stays level. Its root sits behind the hips, so the whole tail goes up by 0.11 blocks in a full bow of the T. rex. Without the turn back its end would go up by 0.81.
- It counts only while the animal stands or walks. In a run, in a clip with its own head and while it lies, the trunk share is 0 (weight of the head look layer).

**Start values and their source.** Raxiores tilts the T. rex by 7.5° both ways, with the tail back by 10° when it looks down.

| Species | Trunk down | Trunk up |
|---|---|---|
| T. rex | 7.5° (Raxiores) | 5° (guess: less, so the neck does not fold) |
| Velociraptor, Dilophosaurus, Gallimimus | 8° (guess) | 6° (guess) |
| Triceratops, Brachiosaurus | 0° | 0° |

The Triceratops stands on four legs that hang on the root, so a tilt of its body would leave the front legs behind. The numbers stay in code, as those of B1.

**Cost at 100 animals.** A few multiplications per animal and client tick. One small record, which the JIT can drop.

**Call.** In the head look layer of F2.11, where the pitch from the spring goes to the weight curve of the neck: `LookShare share = LookShare.of(pitch, limits)`; `share.trunk()` goes to `hips`, `share.tail()` to `tail1`, `share.neck()` into the weight curve and `share.head()` to `head`. Leave `getMaxHeadXRot` alone: vanilla's `LookControl` uses it as the speed of the head on the server, not only as a limit.

The hit parts of the head follow the server's pose, which has no bow. The bow alone draws the head up to 0.41 blocks lower than its hit part. The plan has a limit for the tail only: 1 block between a part and the drawn tail (audit 885). Hold the head to the same 1 block, for the neck and the bow together.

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
 * @param tail the turn of the first tail joint, which keeps the tail level; its root still moves
 *     with the hips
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

    /** The joints of the Tyrannosaurus model from the side: height and place along the body. */
    private static final double[] HIPS = {43.7, -1.46};

    private static final double[] TAIL_ROOT = {50.59, 12.48};
    private static final double[] TAIL_END = {50.6, 98.6};
    private static final double[] HEAD = {53.35, -51.45};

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

    /** The hips and the tail root have different places, so equal angles are not enough. */
    @Test
    void aBowLowersTheHeadAndLeavesTheTailWhereItWas() {
        LookShare share = LookShare.of(REX.reach(true), REX);
        double[] head = turned(HEAD, HIPS, share.trunk());
        assertEquals(-0.41, (head[0] - HEAD[0]) / 16, 0.02, "the trunk alone, in blocks");

        double[] root = turned(TAIL_ROOT, HIPS, share.trunk());
        double[] end = turned(TAIL_END, HIPS, share.trunk());
        end = turned(end, root, share.tail());
        assertEquals(0.11, (end[0] - TAIL_END[0]) / 16, 0.02, "the whole tail goes up a little");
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

    /** Turns a place of the side view round a joint; a turn above 0 takes the front down. */
    private static double[] turned(double[] place, double[] joint, double degrees) {
        double angle = Math.toRadians(degrees);
        double up = place[0] - joint[0];
        double back = place[1] - joint[1];
        return new double[] {
            joint[0] + up * Math.cos(angle) + back * Math.sin(angle),
            joint[1] - up * Math.sin(angle) + back * Math.cos(angle)
        };
    }
}
```

**Lead decision.** None.

## B4. The shake of the screen tells where the giant stands

**What the player sees.** A Brachiosaurus walks past on the right, out of sight. Each step dips the view a little to the right. A T. rex roars: if it stands beside the player the view rolls, and if it stands in front or behind the view nods.

**Why it is better than the plan.** The rules of the plan stay (D324, D395, D396, D489, D490, D995, audits 37, 210, 351). One thing is missing there: the shake has no direction. The plan also has no rule for a herd whose steps and roars come together; here the strongest ones count.

**Package and rows.** F2.14 "Screen shake rule". OL55 to OL65, OL71, OL74, OL75.

**How it works**

- State: one `ScreenShake` per client. It keeps 8 roars and 8 steps, one place for each animal: a new step of the same animal replaces its old one. When all places are taken, a new one replaces the one with the least left, and is dropped if it is weaker than all. So a far herd never takes the place of a near giant. Nothing is saved or sent.
- A roar gives `amount × (1 − d ÷ range)²`, times a swell of 6 ticks and a fade of 20 ticks. That is the "about 1 second" of D324. The level is `tanh(sum)`, so it never passes 1. The view turns by level² × smooth noise.
- The noise is a sum of two sine waves of the running time. Its pace never changes, so it never jumps when the strength changes.
- A step gives one dip with a straight-line fall-off, at its deepest after 1.6 ticks and settled after 8. Part of the dip is a roll toward the animal. This roll is a proposal on top of D490, which has the dip only.
- The sum of all goes through a soft limit: 4° of roll and 2.5° of tilt.
- A roar that breaks off fades at once from the strength that it has, also in its swell.
- The noise of a roar swings to both sides. So a roar tells whether the animal is beside the player or in line with the view, but not on which side. The sound and the steps tell that.
- The direction is kept as a direction in the world. The view may turn during a shake and the shake still points to the animal.

**Start values and their source**

| Value | Start | Source |
|---|---|---|
| Limits | 4° roll, 2.5° tilt | D395 |
| Roar amount | T. rex 1.5, Brachiosaurus 1.5, Triceratops 1.0 | guess; at the feet of a T. rex the level is 0.9 |
| Swell, fade | 6 and 20 ticks | D324; the swell is a guess (Perception: 10 ticks for a warden roar) |
| Noise | 5.3 and 8.2 turns per second | Perception uses 5 to 15 |
| Step dip | Triceratops 1°, T. rex 1.3°, Brachiosaurus 2° | D490 (about 1° for a mid-size animal); the others are guesses |
| Ranges | steps 20 blocks; roars 96, 96, 64 | audit 210 |
| Share of the direction | 60 % | guess |

Config: `client.screen_shake` (F2.14) and vanilla's Distortion Effects (`Options.screenEffectScale()`, read in the 26.2 sources, line 1419).

**Cost at 100 animals.** Two passes per frame (roll and tilt) over at most 16 sources, with at most 16 exponentials for the dips. No objects. Not measured. With nothing that shakes: one check.

**Tests.** The unit tests below. The client test of audit 351 stays as planned.

**Calls from existing classes**

- The footfall event of F2.10 and F2.15 calls `ShakeView.step(animal, footPlace, degrees, range)`. So do a stomp, a ram, a landing and the fall of a body (D404).
- The roar calls `ShakeView.roar(animal, place, amount, range, ScreenShake.SWELL_TICKS)` when its sound starts for this player, with the delay of audit 818. It takes the id and the place of the sound, because a roar reaches 96 blocks and the client may not have that animal. When the sound breaks off, `ShakeView.endRoar(animal)`.
- The client tick of both loaders calls `ShakeView.tick()` while the game is not paused, beside `WorkLoops.clientTick`.
- Where `SkinReload.levelLeft()` is called, on both loaders: `ShakeView.clear()`. Entity ids begin again in another level.
- `CameraMixin.projectnublar$moveWithVehicle` of both loaders (`fabric/` and `neoforge/`, at the TAIL of `alignWithEntity`), after `VehicleView.tilt(...)`. `isShakeOn` is `client.screen_shake`:

```diff
         VehicleView.tilt(entity, rotation, forwards, up, left);
+        ShakeView.turn(rotation, forwards, up, left, yRot, partialTicks, isShakeOn);
```

This is before the game works out what is in view (`Camera.update` calls `alignWithEntity` and then `prepareCullFrustum`), so nothing vanishes at the edge (audit 351). The hand draws in the space of the screen, so it stays still (D995).

```java
// file: common/src/main/java/net/dumbcode/projectnublar/client/effect/ScreenShake.java
package net.dumbcode.projectnublar.client.effect;

import org.jetbrains.annotations.Nullable;

/**
 * The shake of the screen by large animals: short dips from their steps and a shake from their
 * roars. A step rolls the view toward the animal. A roar beside the player rolls the view, and one
 * in front or behind nods it.
 *
 * <p>Pure: numbers only, in degrees and ticks. One object per client, on the client thread. It
 * keeps the strongest sources, one for each animal, and makes no object after its creation.
 */
public final class ScreenShake {
    /** The view never rolls more than this, in degrees (start value). */
    public static final double MOST_ROLL = 4;

    /** The view never tilts more than this, in degrees (start value). */
    public static final double MOST_TILT = 2.5;

    /** How many roars, and how many steps, count at one time. */
    private static final int PLACES = 8;

    /**
     * A roar swells for this time and then falls to 0 in {@link #FADE_TICKS}. Give it as the loud
     * time of a roar that shakes for about a second, as D324 has it.
     */
    public static final int SWELL_TICKS = 6;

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

        /** The time after which nothing of it is left. */
        private double overTicks;

        /** What is left of its strength, in a straight line: the weakest one goes first. */
        private double left(long now) {
            return this.isUsed ? this.strength * (1 - (now - this.start) / this.overTicks) : 0;
        }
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
     * @param loudTicks how long the roar is loud, with its swell; {@link #SWELL_TICKS} or more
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
        double strength = amount * near * near;
        Source roar = placeFor(this.roars, animal, strength);
        if (roar != null) {
            fill(roar, animal, strength, offsetX, offsetZ);
            roar.loudTicks = loudTicks;
            roar.overTicks = loudTicks + FADE_TICKS;
        }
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
        double strength = degrees * near(distance, range);
        Source step = placeFor(this.steps, animal, strength);
        if (step != null) {
            fill(step, animal, strength, offsetX, offsetZ);
            step.overTicks = DIP_OVER_TICKS;
        }
    }

    private static double near(double distance, double range) {
        return range > 0 ? Math.clamp(1 - distance / range, 0.0, 1.0) : 0;
    }

    private void fill(Source place, int animal, double strength, double x, double z) {
        double length = Math.sqrt(x * x + z * z);
        place.animal = animal;
        place.isUsed = true;
        place.strength = strength;
        place.directionX = length > 0 ? x / length : 0;
        place.directionZ = length > 0 ? z / length : 0;
        place.start = this.now;
    }

    /**
     * The place of the animal, else that with the least left, which is a free one first. Null when
     * the new one is weaker than all, so a far herd never takes the place of a near giant.
     */
    private @Nullable Source placeFor(Source[] places, int animal, double strength) {
        if (!(strength > 0)) {
            return null;
        }
        Source weakest = places[0];
        for (Source place : places) {
            if (place.isUsed && place.animal == animal) {
                return place;
            }
            if (place.left(this.now) < weakest.left(this.now)) {
                weakest = place;
            }
        }
        return weakest.left(this.now) < strength ? weakest : null;
    }

    /**
     * Ends the roar of an animal early: it died, or a blow stopped it. The shake fades from the
     * strength that it has now, also when it still swells.
     *
     * @param animal the id of the animal
     */
    public void endRoar(int animal) {
        for (Source roar : this.roars) {
            if (roar.isUsed && roar.animal == animal && this.now - roar.start < roar.loudTicks) {
                // From here on it is a roar at the end of its swell, as loud as this one is now.
                roar.strength *= loudness(roar, 0);
                roar.start = this.now - SWELL_TICKS;
                roar.loudTicks = SWELL_TICKS;
                roar.overTicks = SWELL_TICKS + FADE_TICKS;
            }
        }
    }

    /** Moves the time on by one client tick, and frees the places of what is over. */
    public void tick() {
        this.now++;
        for (int i = 0; i < PLACES; i++) {
            Source roar = this.roars[i];
            roar.isUsed &= this.now - roar.start < roar.overTicks;
            Source step = this.steps[i];
            step.isUsed &= this.now - step.start < step.overTicks;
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
     * Returns how much the roars shake the screen now, 0 to 1, before direction and noise.
     *
     * @param partialTick the part of the tick that is over, 0 to 1
     */
    double level(double partialTick) {
        double sum = 0;
        for (Source roar : this.roars) {
            if (roar.isUsed) {
                sum += roar.strength * loudness(roar, partialTick);
            }
        }
        return Math.tanh(sum);
    }

    /**
     * The noise of all roars on one axis of the view, -1 to 1. It swings to both sides, so a roar
     * from the left and one from the right count alike.
     *
     * @param axisX the direction of the axis to the east: a roar from there moves it most
     * @param axisZ the same to the south
     * @param shift another number for each axis, so that they do not move together
     */
    private double roarShake(double axisX, double axisZ, double partialTick, double shift) {
        double level = level(partialTick);
        if (level <= 0) {
            return 0;
        }
        double sum = 0;
        double along = 0;
        for (Source roar : this.roars) {
            if (roar.isUsed) {
                double strength = roar.strength * loudness(roar, partialTick);
                sum += strength;
                along += strength * Math.abs(roar.directionX * axisX + roar.directionZ * axisZ);
            }
        }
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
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

    /** Moves the shake on by one client tick. */
    public static void tick() {
        SHAKE.tick();
    }

    /** Makes the screen still, when the client gets another level or none. */
    public static void clear() {
        SHAKE.clear();
    }

    /**
     * A foot or a body of an animal hits the ground: a step, a stomp, a ram, a landing or a fall.
     * Only a player on the ground feels it, or one whose mount or vehicle stands on it.
     *
     * @param animal the entity id of the animal
     * @param place where it hits the ground
     * @param degrees how far the view dips right beside it
     * @param range past this distance nobody feels it, in blocks
     */
    public static void step(int animal, Vec3 place, double degrees, double range) {
        Player player = Minecraft.getInstance().player;
        if (player == null || !player.getRootVehicle().onGround()) {
            return;
        }
        double x = place.x - player.getX();
        double z = place.z - player.getZ();
        double distance = Math.sqrt(player.distanceToSqr(place));
        SHAKE.step(animal, degrees, x, z, distance, range);
    }

    /**
     * The sound of a roar begins for this player. The client need not have the animal.
     *
     * @param animal the entity id of the animal, from the sound
     * @param place where the sound is
     * @param amount the strength at the animal
     * @param range past this distance nobody feels it, in blocks
     * @param loudTicks how long the roar is loud ({@link ScreenShake#SWELL_TICKS} for D324)
     */
    public static void roar(int animal, Vec3 place, double amount, double range, double loudTicks) {
        Player player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        double x = place.x - player.getX();
        double z = place.z - player.getZ();
        double distance = Math.sqrt(player.distanceToSqr(place));
        SHAKE.roar(animal, amount, x, z, distance, range, loudTicks);
    }

    /**
     * The sound of a roar breaks off for this player.
     *
     * @param animal the entity id of the animal, from the sound
     */
    public static void endRoar(int animal) {
        SHAKE.endRoar(animal);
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
     * @param isShakeOn the player's setting {@code client.screen_shake}
     */
    public static void turn(
            Quaternionf rotation,
            Vector3f forwards,
            Vector3f up,
            Vector3f left,
            float viewYaw,
            float partialTick,
            boolean isShakeOn) {
        if (!isShakeOn || SHAKE.isStill()) {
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

    /** Tick 2 is in the middle of the swell, where the roar is not at its loudest yet. */
    @Test
    void aRoarThatBreaksOffFadesAtOnce() {
        for (int brokenAt : new int[] {2, 10, 65}) {
            this.shake.roar(1, 1.5, 0, 5, 5, 64, 60);
            tick(brokenAt);
            double before = this.shake.level(0);
            this.shake.endRoar(1);
            assertEquals(before, this.shake.level(0), DELTA, "it jumps at " + brokenAt);
            for (int tick = 0; tick < 20 && !this.shake.isStill(); tick++) {
                assertTrue(this.shake.level(0.5) < before, "it grows after " + brokenAt);
                before = this.shake.level(0.5);
                this.shake.tick();
            }
            assertTrue(this.shake.isStill());
        }
    }

    /** With a sound that is no longer than its swell, the shake is over in about a second. */
    @Test
    void theRoarOfTheRuleOfTodayLastsAboutASecond() {
        this.shake.roar(1, 1.5, 0, 3, 3, 96, ScreenShake.SWELL_TICKS);
        assertTrue(mostTilt(10) > 1);
        tick(16);
        assertTrue(this.shake.isStill());
    }

    @Test
    void aRoarBesideThePlayerRollsTheViewAndOneInFrontNodsIt() {
        this.shake.roar(1, 1.5, -10, 0, 10, 96, 60);
        double roll = 0;
        double tilt = 0;
        for (int tick = 0; tick < 60; tick++) {
            roll = Math.max(roll, Math.abs(this.shake.roll(SOUTH, 0)) / ScreenShake.MOST_ROLL);
            tilt = Math.max(tilt, Math.abs(this.shake.tilt(SOUTH, 0)) / ScreenShake.MOST_TILT);
            this.shake.tick();
        }
        assertTrue(roll > 1.5 * tilt, "roll " + roll + ", tilt " + tilt);
    }

    /** A giant beside the player steps, then a far herd of thirty, then a second giant. */
    @Test
    void aFarHerdDoesNotDrownTheStepsOfNearGiants() {
        this.shake.step(98, 1, 0, 1, 0, 20);
        this.shake.tick();
        for (int animal = 0; animal < 30; animal++) {
            this.shake.step(animal, 0.1, 0, 19, 19, 20);
        }
        this.shake.step(99, 1, 0, 1, 0, 20);
        this.shake.tick();
        assertTrue(this.shake.tilt(SOUTH, 0.6) > 1.5, "one giant alone gives less than 1");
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

**Lead decision.** Does the view also roll toward a step, on top of the dip of D490? Recommendation: yes.

### Idea: the shake lasts as long as the roar is loud

**What the player would see.** The shake swells, holds while the roar is loud and then fades. The `roar` clip of the T. rex lasts 12.06 s and `roar_2` 3.92 s, so with D324 the screen is still for most of the roar.

**Rule.** `ShakeView.roar` gets the loud time in place of `SWELL_TICKS`, at most 60 ticks (guess; Perception has 60). The class can do it already.

**Open faults (Codex, confirmed):**
- D324 decides about 1 second. The longer time is a new decision, so the calls above keep the short one.

**Not known:** how long each roar is loud. The 60 ticks are not measured on a sound file, and no clip has a mark for it.

## B5. Any food fits the jaw that carries it: not worth building

The plan draws each carried piece at half size (`food_carry.item_scale` 0.5, D760). The idea was to divide the width of the mouth by the box of the drawn item, so that meat fits a T. rex and a Velociraptor alike (RC43). It does not earn its place. Vanilla's `ItemStackRenderState.getModelBoundingBox()` walks through all corners of the item and makes new objects, for each carrying animal in each frame, and a long thin item (a bone, a fish) comes out wrong, because its longest side is not the side in the mouth. Keep the one number of the plan. If the piece looks like a crumb in the jaw of a T. rex in the playtest, multiply that number by the size of the animal and the width of its mouth from the bake (D500). That needs no item box and no new class. Widths of the head cubes, measured in the model files at scale 1: T. rex 0.65 blocks, Triceratops 0.50, Velociraptor 0.40, Dilophosaurus 0.33, Brachiosaurus 0.33, Gallimimus 0.18.

## B6. A swipe leaves one round arc

**What the player sees.** The tail of a Brachiosaurus or the claw of a Velociraptor cuts a pale arc in the air that is round, narrows to its end and fades. A slow and a fast computer show the same arc.

**Why it is better than the plan.** The plan has 6 points per trail and says that the arc is curved (audit 44), but not how. A tail tip that turns 90 degrees in 3 ticks gives 3 or 4 corners at 20 points a second. This design fills in the curve between the points and keeps the 6 points.

**Package and rows.** F2.14 "Air trails" (audit 44, D335). OL40, OL42 to OL48, OL118, OL119, OL121. The same class can serve the dart of F4.5 (OL111) and the wing tips of the Pteranodon in R08 (OL115).

**How it works**

- State: one `ArcTrail` per running strike, client only. A new strike starts a new arc.
- Start and end are those of the plan (backlog 6924): the clip events `air_trail_start` and `air_trail_end`, else 4 ticks before the hit to 2 ticks after. Only strikes that the plan gives a trail have one, and the Brachiosaurus only its tail swing to the right and behind.
- While the strike runs, each drawn frame gives it the place of the tip in the world. It keeps 6 places, spread evenly over 6 ticks, so a slow and a fast computer keep the same length.
- The arc ends at the tip of this frame, not at the last kept place, so it never hangs behind a fast tail (audit 44).
- When the strike is over nobody adds a place. The arc stays in the air where it is and fades. It does not follow the limb back.
- A tip that moves more than 16 blocks between two frames starts a new arc (D397). Places older than 6 ticks are gone, so a pause leaves no streak.
- Drawing: a smooth curve through the places, with 4 straight pieces between each two, as one strip that faces the camera. It passes each place at the speed that the tip had there, so uneven frames make no loop. Width and opacity fall with the age.

**Start values and their source.** 6 places: `effects.air_trail_points`, as in the plan. 6 ticks: guess (OctoLib: 5). Least way 0.15 × width: OctoLib. Width 0.25 blocks × size ratio: plan and OL121.

**Cost.** At most 25 points and 24 quads per strike, no objects per frame. Not drawn past 32 blocks.

**Call.** In the trail layer of F2.14, in the function that draws, and not at the submit: other threads pose the body between the two (`PosedBody`), and GeckoLib's own listeners for the place of a bone do not hear of it.

1. `PosedBody` gets a package method that waits for the pose of its animal (`finish()`) and gives the place of a point of a bone, seen from the camera. Add the place of the camera of this frame to it.
2. While the strike runs: `trail.add(x, y, z, now)`.
3. `int count = trail.curve(now, points)`, then one strip with a vanilla translucent render type. All draws run on the render thread, so one array serves all strikes: `new double[ArcTrail.mostValues(places)]`.
4. `trail.isOver(now)` after the strike: drop it.

**No trail is drawn until the Air trails art is Done.** The class can be built and tested before.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/client/effect/ArcTrail.java
package net.dumbcode.projectnublar.client.effect;

/**
 * The way of a tail tip or a claw through the air in the last few ticks, as a smooth curve. In game
 * it is the pale arc behind a swipe. It ends at the tip while the strike runs. When the strike is
 * over nobody calls {@link #add} any more, and the arc fades where it is.
 *
 * <p>Pure: places in the world and ticks. One object per strike, on the render thread. It makes no
 * object after its creation.
 */
public final class ArcTrail {
    /** The numbers of one point of {@link #curve}: x, y, z and the part of its life left. */
    public static final int VALUES_PER_POINT = 4;

    /** The way between two places is drawn in so many straight pieces. */
    static final int PIECES = 4;

    /** A tip that moves further than this between two frames was teleported (D397), in blocks. */
    private static final double TELEPORT_BLOCKS = 16;

    private final int places;
    private final double lifeTicks;
    private final double ticksBetween;
    private final double leastWay;

    // The kept places in a ring, and behind it, in the slot tip, the tip of the last frame.
    private final double[] placeX;
    private final double[] placeY;
    private final double[] placeZ;
    private final double[] time;
    private final int tip;
    private int oldest;
    private int count;

    /**
     * Creates the empty trail of a strike.
     *
     * @param places how many places it keeps ({@code effects.air_trail_points}), 2 or more
     * @param lifeTicks how long a place counts, in ticks, above 0. The places are spread over this
     *     time, so a fast computer shows the same length as a slow one
     * @param leastWay a new place is at least this far from the last one, in blocks
     */
    public ArcTrail(int places, double lifeTicks, double leastWay) {
        if (places < 2 || !(lifeTicks > 0)) {
            throw new IllegalArgumentException(
                    "A trail needs 2 places and a life above 0: " + places + ", " + lifeTicks);
        }
        this.places = places;
        this.tip = places;
        this.lifeTicks = lifeTicks;
        // A little less than its share, so that a frame just before its time is not left out.
        this.ticksBetween = lifeTicks / (places + 0.5);
        this.leastWay = leastWay;
        this.placeX = new double[places + 1];
        this.placeY = new double[places + 1];
        this.placeZ = new double[places + 1];
        this.time = new double[places + 1];
    }

    /**
     * Returns the length of an array that holds every curve.
     *
     * @param places how many places the trail keeps
     */
    public static int mostValues(int places) {
        return (places * PIECES + 1) * VALUES_PER_POINT;
    }

    /**
     * Notes where the tip is in this frame. Call it on each frame of the strike. A tip that was
     * teleported starts a new trail.
     *
     * @param x the place of the tip in the world
     * @param y the same, up
     * @param z the same
     * @param now the time in ticks, with the part of this tick; it never goes back
     */
    public void add(double x, double y, double z, double now) {
        forget(now);
        if (this.count > 0 && wayFrom(this.tip, x, y, z) > TELEPORT_BLOCKS) {
            this.count = 0;
        }
        put(this.tip, x, y, z, now);
        if (this.count > 0) {
            int last = slotOf(this.count - 1);
            if (now - this.time[last] < this.ticksBetween
                    || wayFrom(last, x, y, z) < this.leastWay) {
                return;
            }
        }
        if (this.count == this.places) {
            dropOldest();
        }
        put((this.oldest + this.count) % this.places, x, y, z, now);
        this.count++;
    }

    private void put(int slot, double x, double y, double z, double now) {
        this.placeX[slot] = x;
        this.placeY[slot] = y;
        this.placeZ[slot] = z;
        this.time[slot] = now;
    }

    private double wayFrom(int slot, double x, double y, double z) {
        double wayX = x - this.placeX[slot];
        double wayY = y - this.placeY[slot];
        double wayZ = z - this.placeZ[slot];
        return Math.sqrt(wayX * wayX + wayY * wayY + wayZ * wayZ);
    }

    /** Drops the places that are too old. */
    private void forget(double now) {
        while (this.count > 0 && now - this.time[this.oldest] >= this.lifeTicks) {
            dropOldest();
        }
    }

    private void dropOldest() {
        this.oldest = (this.oldest + 1) % this.places;
        this.count--;
    }

    /** The slot of a knot of the curve: a kept place, or behind them the tip. */
    private int slotOf(int knot) {
        return knot < this.count ? (this.oldest + knot) % this.places : this.tip;
    }

    /** Returns whether nothing is left to draw. A trail that never got a place is over too. */
    public boolean isOver(double now) {
        forget(now);
        return this.count == 0;
    }

    /**
     * Writes the curve from its oldest place to the tip of the last frame of the strike.
     *
     * @param now the time in ticks, with the part of this tick
     * @param out gets {@link #VALUES_PER_POINT} numbers per point: x, y, z, and 1 for a new point
     *     down to 0 for one that fades out; at least {@link #mostValues} long
     * @return the number of points, 0 when there is nothing to draw
     */
    public int curve(double now, double[] out) {
        forget(now);
        if (this.count == 0) {
            return 0;
        }
        // The tip is newer than the last place, but for the frame that added it.
        boolean hasTip = this.time[this.tip] > this.time[slotOf(this.count - 1)];
        int knots = hasTip ? this.count + 1 : this.count;
        if (knots < 2) {
            return 0;
        }
        int points = 0;
        for (int knot = 0; knot + 1 < knots; knot++) {
            for (int piece = 0; piece < PIECES; piece++) {
                write(out, points++, knot, (double) piece / PIECES, knots, now);
            }
        }
        write(out, points++, knots - 2, 1, knots, now);
        return points;
    }

    private void write(double[] out, int point, int knot, double part, int knots, double now) {
        double from = this.time[slotOf(knot)];
        double born = from + part * (this.time[slotOf(knot + 1)] - from);
        int start = point * VALUES_PER_POINT;
        out[start] = at(this.placeX, knot, part, knots);
        out[start + 1] = at(this.placeY, knot, part, knots);
        out[start + 2] = at(this.placeZ, knot, part, knots);
        out[start + 3] = Math.clamp(1 - (now - born) / this.lifeTicks, 0.0, 1.0);
    }

    /**
     * A place on the smooth curve between a knot and the next one. The curve goes through each knot
     * at the speed that the tip had there, so a short way at the end makes no loop.
     */
    private double at(double[] values, int knot, double part, int knots) {
        int from = slotOf(knot);
        int to = slotOf(knot + 1);
        double ticks = this.time[to] - this.time[from];
        double square = part * part;
        double cube = square * part;
        double fromShare = 2 * cube - 3 * square + 1;
        return fromShare * values[from]
                + (1 - fromShare) * values[to]
                + (cube - 2 * square + part) * ticks * speedAt(values, knot, knots)
                + (cube - square) * ticks * speedAt(values, knot + 1, knots);
    }

    private double speedAt(double[] values, int knot, int knots) {
        int before = slotOf(Math.max(knot - 1, 0));
        int after = slotOf(Math.min(knot + 1, knots - 1));
        return (values[after] - values[before]) / (this.time[after] - this.time[before]);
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

/**
 * The trail of a swipe is round, stays where the strike ended, and looks alike on each computer.
 */
class ArcTrailTest {
    private static final double DELTA = 1.0E-9;
    private static final int PLACES = 6;
    private static final double LIFE = 6;

    /** A Brachiosaurus tail: a quarter turn in 3 ticks. */
    private static final double DEGREES_PER_TICK = 30;

    private final double[] out = new double[ArcTrail.mostValues(PLACES)];
    private final ArcTrail trail = new ArcTrail(PLACES, LIFE, 0.01);

    @Test
    void aFastSwipeHasNoCorner() {
        int points = swipe(this.trail, 20, 8);
        for (int point = 0; point < points; point++) {
            assertEquals(1, radius(point), 0.02, "point " + point);
        }
        for (int point = 1; point + 1 < points; point++) {
            double corner = heading(point) - heading(point - 1);
            assertTrue(Math.abs(Math.IEEEremainder(corner, 360)) < 12, "a corner of " + corner);
        }
    }

    /** Longer than the life of the trail, so that old places go. */
    @Test
    void theFrameRateDoesNotChangeTheLength() {
        for (int framesPerSecond : new int[] {20, 57, 60, 144, 300}) {
            ArcTrail own = new ArcTrail(PLACES, LIFE, 0.01);
            int points = swipe(own, framesPerSecond, 12);
            assertTrue(points <= PLACES * ArcTrail.PIECES + 1, "points " + points);
            double shown = (1 - this.out[3]) * LIFE;
            assertTrue(shown > 4.5 && shown < 6, framesPerSecond + " fps show " + shown);
            assertEquals(1, this.out[points * ArcTrail.VALUES_PER_POINT - 1], DELTA);
        }
    }

    /** The limb goes back after the strike, and the caller adds nothing more. */
    @Test
    void theArcStaysAndFadesWhereTheStrikeEnded() {
        int points = swipe(this.trail, 60, 6);
        double endX = this.out[(points - 1) * ArcTrail.VALUES_PER_POINT];
        double fresh = this.out[points * ArcTrail.VALUES_PER_POINT - 1];

        points = this.trail.curve(9, this.out);
        assertEquals(endX, this.out[(points - 1) * ArcTrail.VALUES_PER_POINT], DELTA);
        assertEquals(fresh - 0.5, this.out[points * ArcTrail.VALUES_PER_POINT - 1], 0.01);
        assertFalse(this.trail.isOver(9));
        assertTrue(this.trail.isOver(12));
        assertEquals(0, this.trail.curve(12, this.out));
    }

    @Test
    void aRestingTipAddsNoPlace() {
        ArcTrail slow = new ArcTrail(PLACES, LIFE, 0.05);
        for (int tick = 0; tick < 5; tick++) {
            slow.add(1, 2 + tick * 0.001, 3, tick);
        }
        assertEquals(ArcTrail.PIECES + 1, slow.curve(4, this.out), "one place and the tip");
    }

    /** Nobody clears the trail: it sees the jump itself. */
    @Test
    void aTeleportInMidSwingLeavesNoPointAtTheOldPlace() {
        swipe(this.trail, 60, 3);
        this.trail.add(50, 5, 0, 3.1);
        this.trail.add(51, 5, 0, 4.1);
        int points = this.trail.curve(4.1, this.out);
        assertTrue(points > 0);
        for (int point = 0; point < points; point++) {
            assertTrue(this.out[point * ArcTrail.VALUES_PER_POINT] >= 50, "point " + point);
        }
    }

    /** A place that is older than its life is gone, so a pause leaves no streak. */
    @Test
    void anAnimalThatWasNotDrawnStartsANewTrail() {
        swipe(this.trail, 60, 3);
        this.trail.add(2, 5, 0, 12);
        assertEquals(0, this.trail.curve(12, this.out));
    }

    @Test
    void aTrailWithNoLifeOrOnePlaceIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> new ArcTrail(PLACES, 0, 0.1));
        assertThrows(IllegalArgumentException.class, () -> new ArcTrail(1, LIFE, 0.1));
    }

    /** Swings the tip round for some ticks and returns the number of points at the end. */
    private int swipe(ArcTrail trail, int framesPerSecond, int ticks) {
        int frames = ticks * framesPerSecond / 20;
        for (int frame = 0; frame <= frames; frame++) {
            double now = frame * 20.0 / framesPerSecond;
            double angle = Math.toRadians(now * DEGREES_PER_TICK);
            trail.add(Math.cos(angle), 5, Math.sin(angle), now);
        }
        return trail.curve(frames * 20.0 / framesPerSecond, this.out);
    }

    private double radius(int point) {
        int start = point * ArcTrail.VALUES_PER_POINT;
        return Math.hypot(this.out[start], this.out[start + 2]);
    }

    /** The direction of the straight piece from a point to the next one, in degrees. */
    private double heading(int point) {
        int from = point * ArcTrail.VALUES_PER_POINT;
        int to = from + ArcTrail.VALUES_PER_POINT;
        return Math.toDegrees(
                Math.atan2(this.out[to + 2] - this.out[from + 2], this.out[to] - this.out[from]));
    }
}
```

**Lead decision.** None for the strikes. A faint streak behind the dart of F4.5, so that the player sees a miss in the dark, is a small new thing: recommendation yes, 5 ticks long and 0.05 blocks wide.

## Smaller points that need no design

- **Shadow at rest** (F2.4, RC52, fault N3): the shadow of a lying animal is as small as that of a standing one. Radius × 1.25 (guess), eased over 10 ticks.
- **Slot that takes the held item** (F1.10, OL128): while the player holds a syringe or a tube on the cursor, the one slot where it goes next glows, through the slot hint of D300 and D305. One glow at a time, as those decisions have it, and not every slot that accepts the item. Lead decision.
- **Coloured flash** (D491, RC1): the reason of the decision no longer holds. Nublar already lays coloured light on the ground with no shader (`J/client/vehicle/GroundLight.java:37`, the red shine of the brake lights). A flash of a fence short circuit could use the same picture. Lead decision; recommendation: reopen it, for the fence short circuit only, after the Beta.
- **Icons on Xaero's minimap** (BH.2, RC84): a few JSON files show the head of each species in place of a dot, with no dependency. It needs a yes, as the add-ons of D1053 did. Recommendation: yes, with BH.2.

## Questions for the lead

1. B1, B2, B3: may the walking tail swing with the legs, the chest turn into a curve and the T. rex bow, all by code in F2.11? Recommended: yes, each one after a look in the playtest.
2. B4: may the view also roll toward a step (D490 has a dip only)? Recommended: yes. A longer shake for a roar (D324) and a lean in curves (D337) stay as decided.
3. The slot where the item on the cursor goes next glows (OL128)? Recommended: yes, in F1.10.
4. A faint streak behind the dart of F4.5 (OL111)? Recommended: yes, 5 ticks long and 0.05 blocks wide.
5. D491: a coloured flash on the ground at a fence short circuit, made as the brake light shine is, with no shader? Recommended: after the Beta.
6. Head icons of the species for Xaero's minimap (RC84)? Recommended: yes, in BH.2.
