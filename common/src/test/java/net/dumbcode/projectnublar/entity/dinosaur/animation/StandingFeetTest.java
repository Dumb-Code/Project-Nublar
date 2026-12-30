package net.dumbcode.projectnublar.entity.dinosaur.animation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.AnimationProcessor;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.LoopType;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationPoint;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.animation.state.ControllerState;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BoneAnimation;
import com.geckolib.cache.animation.Keyframe;
import com.geckolib.cache.animation.KeyframeStack;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.GeoQuad;
import com.geckolib.cache.model.GeoVertex;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.cache.model.cuboid.GeoCube;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.loading.definition.animation.ActorAnimations;
import com.geckolib.loading.definition.geometry.Geometry;
import com.geckolib.loading.math.MathParser;
import com.geckolib.loading.math.value.Constant;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.util.RenderUtil;
import com.google.gson.Gson;
import com.mojang.blaze3d.vertex.PoseStack;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.DoubleStream;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.MassRules;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesGait;
import net.dumbcode.projectnublar.entity.dinosaur.BareDinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.GaitMix;
import net.dumbcode.projectnublar.entity.dinosaur.GaitNumbers;
import net.dumbcode.projectnublar.entity.dinosaur.animation.RestartableAnimationController.HandOver;
import net.dumbcode.projectnublar.entity.dinosaur.animation.WalkLegs.Leg;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The way of each foot over the ground when an adult of each species stops, stands and starts, from
 * the model and clip files: real GeckoLib controllers, put together as {@link DinoAnimator} does,
 * and the bones as the game draws them.
 */
class StandingFeetTest {
    /** The ticks after which something cuts the blend of a start. */
    private static final int[] CUTS = {1, 4, 8, 12};

    /** The adults: render scale, walk in blocks per tick, and the ticks from rest to it. */
    private static final List<Adult> ADULTS =
            List.of(
                    new Adult("velociraptor", 0.6, 0.11, 6),
                    new Adult("gallimimus", 1, 0.14, 6),
                    new Adult("dilophosaurus", 0.84, 0.115, 8),
                    new Adult("tyrannosaurus_rex", 1, 0.11, 20),
                    new Adult("triceratops", 1.32, 0.07, 20),
                    new Adult("brachiosaurus", 1.51, 0.065, 30),
                    new Adult("parasaurolophus", 1.731, 0.09, 20));

    /** The most that a foot comes up in a quiet step, in pixels of the model. */
    private static final double MOST_LIFT_PIXELS = 4.5;

    /** The stops of a species are spread over its walk cycle. */
    private static final int STOPS = 12;

    @BeforeAll
    static void startTheRegistries() {
        TestBootstrap.ensure();
    }

    /**
     * With no stance the feet slide by 0.7 to 2.3 blocks in a stop, all feet of the animal
     * together, and by 0.9 to 2.2 in a start. No species may keep more than two fifths of it in a
     * stop. In a start the walk comes in softly, and its feet go with the ground a little later: a
     * species may keep half, and a small one, whose steps are quicker, 0.6.
     */
    @Test
    void theFeetStayWhereTheyAreWhenAnAnimalStopsAndWalksOn() {
        for (Adult adult : ADULTS) {
            Slides before = slides(adult, false);
            Slides after = slides(adult, true);
            String numbers = adult.species + ": before " + before + ", after " + after;
            assertTrue(before.stop > 0.6, numbers);
            assertTrue(after.stop < 0.4 * before.stop, numbers);
            double most = adult.scale < 1 ? 0.6 : 0.5;
            assertTrue(after.start < most * before.start, numbers);
        }
    }

    /**
     * An animal that stands on takes one step with each leg, and then stands as it does with no
     * stance. The feet slide by less than a third of what they slid in a blend to that pose. The
     * step is quiet: a foot comes up by some pixels only and goes straight to its place, and the
     * body does not move for it.
     */
    @Test
    void theLegsGoBackToTheDefaultPoseInQuietSteps() {
        List<Adult> adults = new ArrayList<>(ADULTS);
        adults.add(new Adult("tyrannosaurus_rex_male", 1, 0.11, 20));
        for (Adult adult : adults) {
            Slides before = slides(adult, false);
            Return back = wayBack(adult);
            String numbers = adult.species + ": blend " + before.stop + ", steps " + back;
            double pixel = adult.scale / 16;
            // One tick of the blend of the stop is in it.
            assertTrue(back.standing < 0.1, numbers);
            assertTrue(back.slide < before.stop / 3, numbers);
            assertTrue(back.lowestLift > pixel, numbers);
            assertTrue(back.highestLift() < MOST_LIFT_PIXELS * pixel, numbers);
            assertTrue(back.offTheLine < 3 * pixel, numbers);
            assertEquals(0, back.bodyWay, 0.0001, numbers);
            assertEquals(0, back.farthestFromDefault, 0.001, numbers);
        }
    }

    static Return wayBack(Adult adult) {
        double standing = 0;
        double slide = 0;
        double worst = 0;
        double[] feet = new double[Rig.of(adult.species).feet.size()];
        double[] lifts = new double[feet.length];
        double lowestLift = Double.MAX_VALUE;
        double offTheLine = 0;
        double bodyWay = 0;
        double gap = 0;
        Walk rest = new Walk(adult, false);
        rest.standStill();
        rest.play(0, 1);
        for (int stop = 0; stop < STOPS; stop++) {
            Walk walk = new Walk(adult, true);
            int stopTick = walk.walkAndStop(stop);
            walk.standStill();
            // The blend of the stop, and the time for which the animal stands as it stopped.
            walk.play(0, Walk.SETTLE_TICKS - 1);
            standing = Math.max(standing, walk.slideSince(stopTick + 10));
            int begin = walk.tick;
            List<Vector3f> from = walk.lastFeet;
            walk.clearFeet();
            for (int tick = 0; tick < 200; tick++) {
                walk.play(0, 1);
                for (int foot = 0; foot < feet.length; foot++) {
                    Vector3f place = walk.lastFeet.get(foot);
                    double off = offTheLine(from.get(foot), rest.lastFeet.get(foot), place);
                    offTheLine = Math.max(offTheLine, off);
                }
            }
            double way = walk.slideSince(begin);
            slide += way / STOPS;
            worst = Math.max(worst, way);
            bodyWay = Math.max(bodyWay, walk.bodyWay);
            for (int foot = 0; foot < feet.length; foot++) {
                feet[foot] += walk.footSlides[foot] / STOPS;
                lifts[foot] = Math.max(lifts[foot], walk.footLifts[foot]);
                lowestLift = Math.min(lowestLift, walk.footLifts[foot]);
                double left = walk.lastFeet.get(foot).distance(rest.lastFeet.get(foot));
                gap = Math.max(gap, left);
            }
        }
        return new Return(
                standing, slide, worst, feet, lowestLift, lifts, offTheLine, bodyWay, gap);
    }

    /** How far a foot is over the ground from the straight way between two places. */
    private static double offTheLine(Vector3f from, Vector3f to, Vector3f place) {
        double wayX = to.x - from.x;
        double wayZ = to.z - from.z;
        double length = Math.max(1.0E-6, wayX * wayX + wayZ * wayZ);
        double share = ((place.x - from.x) * wayX + (place.z - from.z) * wayZ) / length;
        double onWay = Math.clamp(share, 0, 1);
        return Math.hypot(place.x - from.x - onWay * wayX, place.z - from.z - onWay * wayZ);
    }

    /**
     * Blocks, for the way from the stance to the default pose.
     *
     * @param standing the slide of all feet before it
     * @param slide the slide of all feet, in the mean of all stops
     * @param worst the slide of all feet in the worst stop
     * @param feet the slide of each foot, in the mean of all stops
     * @param lowestLift how high the foot goes that is lifted least
     * @param lifts how high each foot goes, in the highest of all stops
     * @param offTheLine how far a foot is at most from the straight way to its place
     * @param bodyWay how far a bone of the body is from its default pose, in pixels and radians
     * @param farthestFromDefault how far a foot is from its place in the default pose at the end
     */
    record Return(
            double standing,
            double slide,
            double worst,
            double[] feet,
            double lowestLift,
            double[] lifts,
            double offTheLine,
            double bodyWay,
            double farthestFromDefault) {
        double highestLift() {
            return Arrays.stream(this.lifts).max().orElseThrow();
        }

        @Override
        public String toString() {
            return "slide %.2f, worst stop %.2f, per foot %s, lift %.2f to %s, "
                            .formatted(
                                    this.slide,
                                    this.worst,
                                    two(this.feet),
                                    this.lowestLift,
                                    two(this.lifts))
                    + "off the line %.2f, body %.4f, at the end %.4f off, before %.3f"
                            .formatted(
                                    this.offTheLine,
                                    this.bodyWay,
                                    this.farthestFromDefault,
                                    this.standing);
        }

        private static List<String> two(double[] numbers) {
            return Arrays.stream(numbers).mapToObj("%.2f"::formatted).toList();
        }
    }

    /**
     * The legs move smoothly: in the stop and on the way back the speed of a foot and of a leg bone
     * changes from one frame to the next by a small part of what it does in the walk clip itself.
     */
    @Test
    void theSpeedOfALegHasNoCorner() {
        for (Adult adult : ADULTS) {
            double stopFoot = 0;
            double stopBone = 0;
            double backFoot = 0;
            double backBone = 0;
            for (int stop = 0; stop < STOPS; stop++) {
                Motion ofStop = new Walk(adult, true).stopMotion(stop);
                stopFoot += ofStop.footJerk() / STOPS;
                stopBone += ofStop.boneJerk() / STOPS;
                Walk walk = new Walk(adult, true);
                walk.standStill();
                walk.walkAndStop(stop);
                walk.play(0, 45);
                Motion ofWayBack = walk.measure();
                walk.play(0, 110);
                backFoot += ofWayBack.footJerk() / STOPS;
                backBone += ofWayBack.boneJerk() / STOPS;
            }
            String numbers =
                    "%s: stop %.2f and %.0f, way back %.2f and %.0f"
                            .formatted(adult.species, stopFoot, stopBone, backFoot, backBone);
            // The Tyrannosaurus lifts its toes early in its walk, so a foot comes down from higher:
            // 0.48.
            // The Parasaurolophus has the largest scale, so its feet go farther: 0.54, 46 and 0.38.
            boolean isLarge = adult.species.equals("parasaurolophus");
            double mostOfStop =
                    switch (adult.species) {
                        case "parasaurolophus" -> 0.58;
                        case "tyrannosaurus_rex" -> 0.5;
                        default -> 0.45;
                    };
            assertTrue(stopFoot < mostOfStop, numbers);
            assertTrue(stopBone < (isLarge ? 50 : 40), numbers);
            assertTrue(backFoot < (isLarge ? 0.4 : 0.35), numbers);
            assertTrue(backBone < 25, numbers);
        }
    }

    /** The adults with the models of their own. */
    private static List<Adult> adultsOfAllModels() {
        List<Adult> adults = new ArrayList<>(ADULTS);
        adults.add(new Adult("tyrannosaurus_rex_male", 1, 0.11, 20));
        adults.add(new Adult("velociraptor_sorna", 0.6, 0.11, 6));
        adults.add(new Adult("brachiosaurus_sorna", 1.61, 0.065, 30));
        return adults;
    }

    /** The shares of the run clip at which the legs of these tests stop. */
    private static final double[] STOP_SHARES = {0, 0.25, 0.5, 0.75, 1};

    /** The ticks in which each foot is put down and the body settles: 0.45 seconds, and one. */
    private static final int SETTLED_TICKS = 10;

    /**
     * An animal whose legs stop in the middle of a pace between walk and run. A foot that is on the
     * ground there stays in its place, also when the body has settled, within half a pixel.
     */
    @Test
    void fromAMixedPoseEachFootOnTheGroundStays() {
        for (Adult adult : adultsOfAllModels()) {
            for (double share : adult.stopShares()) {
                for (int stop = 0; stop < STOPS; stop++) {
                    Walk walk = Walk.asInTheGame(adult);
                    walk.standStill();
                    walk.stopAtShare(share, stop);
                    List<Vector3f> places = walk.lastFeet;
                    boolean[] onGround = walk.feetOnGround();
                    String when = "%s, share %.2f, stop %d".formatted(adult.species, share, stop);
                    for (int tick = 1; tick <= SETTLED_TICKS; tick++) {
                        walk.play(0, 1);
                        for (int foot = 0; foot < onGround.length; foot++) {
                            double way = walk.lastFeet.get(foot).distance(places.get(foot));
                            double pixels = way * 16 / adult.scale;
                            assertTrue(
                                    !onGround[foot] || pixels < 0.5,
                                    when + ", tick " + tick + ": " + pixels + " pixels off");
                        }
                    }
                }
            }
        }
    }

    /**
     * A foot that is in the air when the legs stop comes down to the height that the feet on the
     * ground have in that pose. It goes less than half of a stride over the ground for that.
     */
    @Test
    void aFootInTheAirIsPutDownBelowItsPlace() {
        for (Adult adult : adultsOfAllModels()) {
            for (double share : adult.stopShares()) {
                StopsInTheAir stops = stopsInTheAir(adult, share);
                String numbers = "%s, share %.2f: %s".formatted(adult.species, share, stops);
                assertTrue(stops.count > 0, numbers);
                // The feet on the ground do not meet each height of the pose in so few stops.
                assertTrue(stops.highestAfter < stops.highestOnGround + 1.5, numbers);
                assertTrue(stops.farthestWay < 0.5 * stops.stride, numbers);
            }
        }
    }

    private static StopsInTheAir stopsInTheAir(Adult adult, double share) {
        double pixel = adult.scale / 16;
        double floor = Rig.of(adult.species).floor(adult.scale);
        int count = 0;
        double highestAfter = 0;
        double highestOnGround = 0;
        double farthestWay = 0;
        double front = Double.MAX_VALUE;
        double back = -Double.MAX_VALUE;
        for (int stop = 0; stop < STOPS; stop++) {
            Walk walk = Walk.asInTheGame(adult);
            walk.standStill();
            walk.stopAtShare(share, stop);
            List<Vector3f> places = walk.lastFeet;
            boolean[] onGround = walk.feetOnGround();
            walk.play(0, SETTLED_TICKS);
            for (int foot = 0; foot < onGround.length; foot++) {
                Vector3f from = places.get(foot);
                Vector3f to = walk.lastFeet.get(foot);
                front = Math.min(front, from.z);
                back = Math.max(back, from.z);
                double height = Math.abs(to.y - floor) / pixel;
                if (onGround[foot]) {
                    highestOnGround = Math.max(highestOnGround, height);
                } else {
                    count++;
                    highestAfter = Math.max(highestAfter, height);
                    double way = Math.hypot(to.x - from.x, to.z - from.z) / pixel;
                    farthestWay = Math.max(farthestWay, way);
                }
            }
        }
        double stride = (back - front) / pixel;
        return new StopsInTheAir(count, highestAfter, highestOnGround, farthestWay, stride);
    }

    /**
     * The feet that are in the air when the legs stop at one share of the run clip, in pixels.
     *
     * @param count how many there are in all stops
     * @param highestAfter how far one of them is from the ground at most when it is put down
     * @param highestOnGround the same for the feet that are on the ground in a stop
     * @param farthestWay the farthest way of one of them over the ground
     * @param stride from the foot farthest in front to the one farthest behind
     */
    private record StopsInTheAir(
            int count,
            double highestAfter,
            double highestOnGround,
            double farthestWay,
            double stride) {}

    /** Its species has no time to settle, and neither has the Brachiosaurus. */
    @Test
    void aTriceratopsNeverTakesItsLegsBackByItself() {
        for (Adult adult : ADULTS.subList(4, 6)) {
            for (int stop = 0; stop < STOPS; stop++) {
                Walk walk = Walk.asInTheGame(adult);
                walk.standStill();
                walk.walkAndStop(stop);
                walk.play(0, SETTLED_TICKS);
                List<Vector3f> places = walk.lastFeet;
                walk.play(0, 20 * 60);
                String when = adult.species + ", stop " + stop;
                assertEquals(places, walk.lastFeet, when);
                assertTrue(walk.farthestFromRest() > 1, when);
            }
        }
    }

    /**
     * The legs stand still for the time that the species file gives, to the tick, and move in the
     * next one. No animal waits longer than another one of its species.
     */
    @Test
    void aTyrannosaurusBeginsAfter1Point5SecondsExactly() {
        Map<String, Integer> ticks =
                Map.of(
                        "tyrannosaurus_rex", 30,
                        "gallimimus", 20,
                        "dilophosaurus", 16,
                        "velociraptor", 14);
        for (Adult adult : ADULTS.subList(0, 4)) {
            for (int stop = 0; stop < STOPS; stop++) {
                Walk walk = Walk.asInTheGame(adult);
                walk.standStill();
                walk.framesPerTick = 1;
                walk.walkAndStop(stop);
                // The last frame of the walk shows the first moment of the stand.
                walk.play(0, SETTLED_TICKS);
                List<Vector3f> places = walk.lastFeet;
                int stoodTicks = SETTLED_TICKS;
                while (walk.lastFeet.equals(places) && stoodTicks < 100) {
                    walk.play(0, 1);
                    stoodTicks++;
                }
                String when = adult.species + ", stop " + stop;
                assertEquals(ticks.get(adult.species) + 1, stoodTicks, when);
            }
        }
    }

    /**
     * The whole clips of the files, with their arms, necks and tails. Only a clip that moves the
     * legs or the body below them ends the stance; an arm of a biped does not.
     */
    @Test
    void theClipsOfAStandingAnimalKeepTheStance() {
        Map<String, List<String>> clips =
                Map.of(
                        "velociraptor", List.of("sniffair", "attack1", "roar", "startled"),
                        "gallimimus", List.of("attack1", "startled"),
                        "dilophosaurus", List.of("sniffair", "attack1", "call"),
                        "tyrannosaurus_rex", List.of("sniffair", "eat2", "attack1", "call"),
                        "tyrannosaurus_rex_male", List.of("attack1"),
                        "triceratops", List.of("call", "attack1", "attack2"),
                        "brachiosaurus", List.of("eat1", "call"),
                        "parasaurolophus", List.of("shakehead"));
        clips.forEach((species, names) -> {
            assertTrue(keepsStance(species, "misc.idle"), species);
            for (String name : names) {
                assertTrue(keepsStance(species, name), species + ": " + name);
            }
        });
        assertFalse(keepsStance("velociraptor", "rest"));
        assertFalse(keepsStance("brachiosaurus", "sniffground"));
    }

    static boolean keepsStance(String species, String name) {
        WalkLegs legs = legsOf(species);
        Animation clip = Objects.requireNonNull(Rig.of(species).wholeClips.get(name), name);
        return legs.canStandIn(AnimationPoint.createFor(clip, null, LoopType.LOOP, 0));
    }

    /** A hit or a rest cuts the way back: the legs blend out from where they are. */
    @Test
    void noFootJumpsWhenAnActionCutsTheWayBack() {
        for (Adult adult : ADULTS) {
            double usual = farthestStepIntoAction(adult, 20);
            for (int ticks = 62; ticks < 250; ticks += 11) {
                double farthest = farthestStepIntoAction(adult, ticks);
                String numbers = adult.species + " after " + ticks + " ticks: " + farthest;
                assertTrue(farthest < 1.2 * usual + 0.02, numbers + ", usual " + usual);
            }
        }
    }

    /**
     * Before its first walk, and after it stood for a while, an animal has its legs in the default
     * pose. Its walk begins in the phase of the table with some legs in the air, and those are
     * lifted. The way that every foot goes under one pixel is less than from the first frame of the
     * clip, also that of a foot which the clip swings so low.
     */
    @Test
    void noFootDragsMoreThanBeforeInAStartFromTheDefaultPose() {
        for (Adult adult : ADULTS) {
            Start before = new Walk(adult, false).startFromDefault();
            Start after = new Walk(adult, true).startFromDefault();
            String numbers = adult.species + ": before " + before + ", after " + after;
            Drags most = adult.mostOfOldStart();
            assertTrue(after.inTheBlend < most.first * before.inTheBlend, numbers);
            assertTrue(after.whole < most.whole * before.whole, numbers);
            // The limit of the way back to the default pose.
            assertTrue(after.highest < 0.25, numbers);
            assertTrue(after.farthestInOneFrame < adult.mostInOneFrame(), numbers);
        }
    }

    /**
     * The whole body goes softly into the walk: in no tick of a start do its bones turn more, all
     * together, than in the steady walk, or a fifth more: the soft blend is the quickest in its
     * middle. With a blend of 5 ticks it was twice as much for a Tyrannosaurus and a Brachiosaurus.
     */
    @Test
    void theBodyGoesSoftlyIntoTheWalk() {
        for (Adult adult : ADULTS) {
            Walk walk = new Walk(adult, true);
            walk.play(0, 12);
            walk.fastestPose = 0;
            walk.play(adult.pace, 20);
            double start = walk.fastestPose;
            walk.play(adult.pace, 40);
            walk.fastestPose = 0;
            walk.play(adult.pace, 60);
            double steady = walk.fastestPose;
            assertTrue(start < 1.2 * steady, adult.species + ": " + start + " of " + steady);
        }
    }

    /** The same after a stop, when the legs still stand as the last walk left them. */
    @Test
    void theBodyGoesSoftlyOnFromTheHeldStance() {
        for (Adult adult : ADULTS) {
            double start = 0;
            double steady = 0;
            for (int stop = 0; stop < STOPS; stop++) {
                Walk walk = new Walk(adult, true);
                walk.walkAndStop(stop);
                walk.play(0, 30);
                walk.fastestPose = 0;
                walk.play(adult.pace, 20);
                start = Math.max(start, walk.fastestPose);
                walk.play(adult.pace, 40);
                walk.fastestPose = 0;
                walk.play(adult.pace, 60);
                steady = Math.max(steady, walk.fastestPose);
            }
            assertTrue(start < 1.3 * steady, adult.species + ": " + start + " of " + steady);
        }
    }

    /**
     * An animal in a crowd makes one short step after the other, and each cuts the blend of the
     * last one. The old pose is made of numbers then: a pose that asks the one before it would cost
     * more with each step.
     */
    @Test
    void manyShortStepsKeepTheOldPoseAsNumbers() {
        for (Adult adult : ADULTS) {
            Walk walk = new Walk(adult, true);
            walk.standStill();
            walk.play(0, 12);
            for (int step = 1; step <= 12; step++) {
                walk.creep(8);
                // The legs stand from the third tick on, and the next step cuts their blend.
                walk.play(0, 4);
                assertEquals(0, walk.askingKeys, adult.species + ", step " + step);
            }
            assertTrue(walk.numberKeys > 0, adult.species);
        }
    }

    /**
     * A chase that begins inside the soft start: the run clip comes in while the legs still blend.
     * No foot goes farther in a frame than in the run itself. Those of the Brachiosaurus go a
     * quarter farther: its walk and its run are two gaits, so its legs change their order.
     */
    @Test
    void noFootJumpsWhenTheRunBeginsInTheBlend() {
        for (Adult adult : ADULTS) {
            for (int ticks : CUTS) {
                for (boolean isFromDefault : new boolean[] {true, false}) {
                    Walk walk = startedWalk(adult, isFromDefault, ticks);
                    if (!walk.mixesItsRun()) {
                        continue;
                    }
                    double run = walk.numbers.runClipSpeed() / 20;
                    walk.play(run, 40);
                    double start = walk.farthestStep;
                    walk.play(run, 80);
                    walk.farthestStep = 0;
                    walk.play(run, 40);
                    String numbers = adult.species + " after " + ticks + ": " + start;
                    double steady = walk.farthestStep;
                    double most = adult.species.equals("brachiosaurus") ? 1.3 : 1.1;
                    assertTrue(start < most * steady, numbers + ", in the run " + steady);
                }
            }
        }
    }

    /** A drink that begins inside the soft start. It bends the legs of all seven species. */
    @Test
    void noFootJumpsWhenAnActionBeginsInTheBlend() {
        for (Adult adult : ADULTS) {
            for (int ticks : CUTS) {
                for (boolean isFromDefault : new boolean[] {true, false}) {
                    Walk walk = startedWalk(adult, isFromDefault, ticks);
                    walk.act("drink");
                    walk.actsOnTheWay = true;
                    walk.play(adult.pace, 1);
                    String numbers = adult.species + " after " + ticks + ": " + walk.farthestStep;
                    assertTrue(walk.farthestStep < adult.mostInOneFrame(), numbers);
                }
            }
        }
    }

    /** The lift of a start is for a walk alone: an action has its own legs. */
    @Test
    void noLiftPlaysUnderAnAction() {
        for (Adult adult : ADULTS) {
            Walk alone = startedWalk(adult, true, 3);
            assertTrue(alone.stanceController.isAnimatingBones(), adult.species);
            alone.act("attack1");
            alone.actsOnTheWay = true;
            alone.play(adult.pace, DinoAnimator.WALK_START_TICKS + 1);
            assertFalse(alone.stanceController.isAnimatingBones(), adult.species + ", cut");

            Walk walk = new Walk(adult, true);
            walk.play(0, 12);
            walk.act("attack1");
            walk.actsOnTheWay = true;
            for (int tick = 0; tick < DinoAnimator.WALK_START_TICKS; tick++) {
                walk.play(adult.pace, 1);
                assertFalse(walk.stanceController.isAnimatingBones(), adult.species);
            }
        }
    }

    /** The legs of the species of a model: a model of its own has those of its species. */
    private static WalkLegs legsOf(String model) {
        String species = model.replace("_male", "").replace("_sorna", "");
        return Objects.requireNonNull(WalkLegs.of(model, species));
    }

    /** The run clip that the game plays for a species: not each file calls it "run". */
    private static String runOf(String species) {
        for (int i = 0; i < AnimationChoice.RUN.size(); i++) {
            String name = AnimationChoice.RUN.name(i);
            if (Rig.of(species).clips.containsKey(name)) {
                return name;
            }
        }
        throw new IllegalArgumentException(species + " has no run clip");
    }

    /** An animal that walks for some ticks, from the default pose or from the held stance. */
    private static Walk startedWalk(Adult adult, boolean isFromDefault, int ticks) {
        Walk walk = new Walk(adult, true);
        if (isFromDefault) {
            walk.play(0, 12);
        } else {
            walk.walkAndStop(5);
            walk.play(0, 30);
        }
        walk.play(adult.pace, ticks);
        walk.farthestStep = 0;
        return walk;
    }

    /**
     * What the feet do in a start, in blocks.
     *
     * @param inTheBlend the way of all feet under one pixel in the ticks of the blend and one more
     * @param whole the same in 14 ticks
     * @param feet the same for each foot
     * @param highest how high a foot goes in the ticks of the lift
     * @param farthestInOneFrame the farthest way of a foot in one frame
     */
    record Start(
            double inTheBlend,
            double whole,
            List<Double> feet,
            double highest,
            double farthestInOneFrame) {
        @Override
        public String toString() {
            return ("%.2f in the blend, %.2f in 14 ticks, per foot %s, "
                            + "highest %.2f, in one frame %.2f")
                    .formatted(
                            this.inTheBlend,
                            this.whole,
                            this.feet.stream().map("%.2f"::formatted).toList(),
                            this.highest,
                            this.farthestInOneFrame);
        }
    }

    /** A walk that starts while the legs go back: they go on from where they are. */
    @Test
    void noFootJumpsWhenAWalkStartsWhileTheLegsGoBack() {
        for (Adult adult : ADULTS) {
            for (int ticks = 62; ticks < 200; ticks += 9) {
                double farthest = farthestStepInTheReturn(adult, ticks);
                String numbers = adult.species + " after " + ticks + " ticks: " + farthest;
                assertTrue(farthest < adult.mostInOneFrame(), numbers);
            }
        }
    }

    static double farthestStepInTheReturn(Adult adult, int ticks) {
        double farthest = 0;
        for (int stop = 0; stop < STOPS; stop++) {
            Walk walk = new Walk(adult, true);
            walk.walkAndStop(stop);
            walk.play(0, ticks);
            walk.farthestStep = 0;
            walk.play(adult.pace, 7);
            farthest = Math.max(farthest, walk.farthestStep);
        }
        return farthest;
    }

    /**
     * A short slow step that starts 1 to 4 ticks after a stop, and one that starts so soon after
     * the last one: the old walk still blends out.
     */
    @Test
    void noFootJumpsWhenTheLegsStepOnBeforeTheLastWalkIsGone() {
        for (Adult adult : ADULTS) {
            for (int ticks = 1; ticks <= 4; ticks++) {
                for (boolean isAfterCreep : new boolean[] {false, true}) {
                    double farthest = farthestStepIntoCreep(adult, isAfterCreep, ticks);
                    String numbers =
                            "%s, %d ticks after a %s: %.3f"
                                    .formatted(
                                            adult.species,
                                            ticks,
                                            isAfterCreep ? "creep" : "walk",
                                            farthest);
                    assertTrue(farthest < adult.mostInOneFrame(), numbers);
                }
            }
        }
    }

    /** Short walks from the default pose, also those that end while the walk still blends in. */
    @Test
    void noFootJumpsWhenAShortWalkFromTheDefaultPoseEnds() {
        for (Adult adult : ADULTS) {
            for (int ticks = 1; ticks <= 15; ticks++) {
                Walk walk = new Walk(adult, true);
                walk.play(0, 12);
                walk.farthestStep = 0;
                walk.creep(ticks);
                walk.play(0, 12);
                String numbers = adult.species + " after " + ticks + ": " + walk.farthestStep;
                assertTrue(walk.farthestStep < adult.mostInOneFrame(), numbers);
            }
        }
    }

    /** The farthest way of a foot in one frame when a short slow step starts, of all stops. */
    static double farthestStepIntoCreep(Adult adult, boolean isAfterCreep, int ticks) {
        double farthest = 0;
        for (int stop = 0; stop < STOPS; stop++) {
            Walk walk = new Walk(adult, true);
            if (isAfterCreep) {
                walk.play(0, 12);
                walk.creep(10 + 3 * stop);
            } else {
                walk.walkAndStop(stop);
            }
            walk.play(0, ticks);
            walk.farthestStep = 0;
            walk.creep(8);
            farthest = Math.max(farthest, walk.farthestStep);
        }
        return farthest;
    }

    /** Each clip that lifts a leg is there, also in the files of the male Tyrannosaurus. */
    @Test
    void everySpeciesHasTheClipsThatLiftItsLegs() {
        List<String> all = new ArrayList<>(ADULTS.stream().map(Adult::species).toList());
        all.add("tyrannosaurus_rex_male");
        for (String species : all) {
            WalkLegs legs = legsOf(species);
            for (WalkLegs.Step step : legs.steps().values()) {
                String clip = step.lift().clip();
                assertTrue(Rig.of(species).clips.containsKey(clip), species + ": " + clip);
            }
        }
    }

    /** The male Tyrannosaurus has clip files of its own, and the same legs. */
    @Test
    void theTableHoldsForTheMaleTyrannosaurus() {
        Adult male = new Adult("tyrannosaurus_rex_male", 1, 0.11, 20);
        double before = slides(male, false).stop;
        assertTrue(slides(male, true).stop < before / 3, "before " + before);
    }

    /** An animal that comes into view stands in its default pose: only its idle clip moves it. */
    @Test
    void anAnimalThatComesIntoViewDoesNotShiftItsFeet() {
        for (Adult adult : ADULTS) {
            Walk walk = new Walk(adult, true);
            Walk alone = new Walk(adult, false);
            walk.play(0, 10);
            alone.play(0, 10);
            double idle = alone.slideSince(0);
            double slide = walk.slideSince(0);
            assertTrue(slide <= 2.1 * idle, adult.species + ": " + slide + ", idle " + idle);
        }
    }

    /**
     * Every foot of a standing animal is on the ground, in whatever phase its walk ended and in
     * every clip that an animal plays while it stands. A clip that moves the legs too far for that
     * ends the stance, and may be as far off as it is alone. After three seconds the legs step back
     * one by one, and such a foot may go as high as in any quiet step.
     */
    @Test
    void noFootStandsInTheAirOrInTheGroundInAnyClip() {
        for (Adult adult : ADULTS) {
            for (String clip : clipsWhileStanding(adult)) {
                Heights alone = heights(new Walk(adult, false), clip, 0);
                double most = Math.max(0.25, Math.max(alone.standing, alone.stepping) + 0.05);
                double mostInStep = Math.max(most, MOST_LIFT_PIXELS * adult.scale / 16);
                for (int i = 0; i < STOPS; i++) {
                    Heights heights = heights(new Walk(adult, true), clip, i);
                    String numbers =
                            "%s, %s after stop %d: %s, alone %s"
                                    .formatted(adult.species, clip, i, heights, alone);
                    assertTrue(heights.standing < most, numbers);
                    assertTrue(heights.stepping < mostInStep, numbers);
                }
            }
        }
    }

    private static Set<String> clipsWhileStanding(Adult adult) {
        Set<String> names = new TreeSet<>();
        EnumSet<AnimationChoice> moving =
                EnumSet.of(AnimationChoice.WALK, AnimationChoice.RUN, AnimationChoice.SWIM);
        for (AnimationChoice choice : EnumSet.complementOf(moving)) {
            for (int i = 0; i < choice.size(); i++) {
                if (Rig.of(adult.species).clips.containsKey(choice.name(i))) {
                    names.add(choice.name(i));
                }
            }
        }
        return names;
    }

    private static Heights heights(Walk walk, String clip, int stop) {
        walk.walkAndStop(stop);
        walk.play(0, 10);
        walk.act(clip);
        walk.play(0, 8);
        walk.farthestFromGround = 0;
        walk.play(0, 40);
        double standing = walk.farthestFromGround;
        walk.farthestFromGround = 0;
        walk.play(0, 40);
        return new Heights(standing, walk.farthestFromGround);
    }

    /**
     * How far a foot is from the ground, in blocks.
     *
     * @param standing before the first leg steps back to the default pose
     * @param stepping while the legs do that
     */
    private record Heights(double standing, double stepping) {}

    /** These clips leave the legs alone: the animal eats, bites or calls in the stride it has. */
    @Test
    void anActionThatDoesNotMoveTheLegsKeepsTheStance() {
        Map<String, List<String>> actions =
                Map.of(
                        "velociraptor", List.of("attack1", "roar", "startled"),
                        "gallimimus", List.of("attack1", "startled"),
                        "dilophosaurus", List.of("attack1", "call"),
                        "tyrannosaurus_rex", List.of("eat2", "attack1", "call"),
                        "triceratops", List.of("call", "attack1", "attack2"),
                        "brachiosaurus", List.of("eat1", "call"),
                        "parasaurolophus", List.of("shakehead"));
        for (Adult adult : ADULTS) {
            for (String action : actions.get(adult.species)) {
                double alone = slideInAction(adult, false, action);
                double slide = slideInAction(adult, true, action);
                String numbers = adult.species + ", " + action + ": " + slide + ", alone " + alone;
                // The idle clip of a Brachiosaurus has keys on its legs, and goes in and out here.
                assertTrue(slide < 2.1 * alone + 0.1, numbers);
            }
        }
    }

    /**
     * The slide from the start of an action to some time after its end, in the mean of all stops.
     */
    private static double slideInAction(Adult adult, boolean keepsStance, String action) {
        double slide = 0;
        for (int stop = 0; stop < STOPS; stop++) {
            slide += slideInAction(new Walk(adult, keepsStance), stop, action) / STOPS;
        }
        return slide;
    }

    private static double slideInAction(Walk walk, int stop, String action) {
        walk.walkAndStop(stop);
        walk.play(0, 10);
        int begin = walk.tick;
        walk.act(action);
        walk.play(0, 20);
        walk.act("misc.idle");
        walk.play(0, 20);
        return walk.slideSince(begin);
    }

    /** Lying down and dying move the legs far: the stance is gone in the clip. */
    @Test
    void anActionThatMovesTheLegsEndsTheStance() {
        for (Adult adult : List.of(ADULTS.get(0), ADULTS.get(3), ADULTS.get(4), ADULTS.get(5))) {
            Walk stands = new Walk(adult, true);
            Walk alone = new Walk(adult, false);
            for (Walk walk : List.of(stands, alone)) {
                walk.walkAndStop(5);
                walk.play(0, 10);
                walk.act("rest");
                walk.play(0, 10);
            }
            for (int i = 0; i < alone.lastFeet.size(); i++) {
                float gap = alone.lastFeet.get(i).distance(stands.lastFeet.get(i));
                assertEquals(0, gap, 0.001, adult.species);
            }
        }
    }

    /**
     * An action soon after a stop, and a walk soon after an action: the blend turns round where it
     * is, and no foot jumps. After a stop the walk and the stance both blend out, so the legs may
     * go twice as fast as with whole blends.
     */
    @Test
    void noFootJumpsWhenABlendTurnsRound() {
        for (Adult adult : ADULTS) {
            double wholeAction = farthestStepIntoAction(adult, 20);
            double wholeWalk = farthestStepIntoWalk(adult, 20);
            for (int ticks = 1; ticks <= 4; ticks++) {
                String when = adult.species + " after " + ticks + " ticks: ";
                double action = farthestStepIntoAction(adult, ticks);
                assertTrue(action < 2.1 * wholeAction, when + "an action, " + action);
                double walk = farthestStepIntoWalk(adult, ticks);
                assertTrue(walk < wholeWalk + 0.07, when + "a walk, " + walk);
                double back = farthestStepInShortAction(adult, ticks);
                assertTrue(back < 1.5 * wholeAction, when + "the end of an action, " + back);
            }
        }
    }

    /**
     * A drink soon after a stop, at 20 frames per second. The legs still blend to rest and the
     * stance still adds to them, and the drink moves the feet, which an idle does not. A foot that
     * began at rest there would turn by up to 95 degrees in that frame.
     */
    @Test
    void noBoneJumpsWhenADrinkCutsTheStop() {
        for (Adult adult : ADULTS) {
            for (int stop = 0; stop < STOPS; stop++) {
                for (int ticks = 1; ticks <= 4; ticks++) {
                    Walk walk = new Walk(adult, true);
                    walk.framesPerTick = 1;
                    walk.walkAndStop(stop);
                    walk.play(0, ticks);
                    Map<String, BoneSnapshot> last = Objects.requireNonNull(walk.lastPose);
                    walk.act("drink");
                    walk.play(0, 1);
                    for (Map.Entry<String, BoneSnapshot> bone : walk.lastPose.entrySet()) {
                        double turn = degreesBetween(last.get(bone.getKey()), bone.getValue());
                        String when = adult.species + " after " + ticks + " ticks: ";
                        assertTrue(turn < 15, when + bone.getKey() + " turns " + turn);
                    }
                }
            }
        }
    }

    private static double degreesBetween(BoneSnapshot one, BoneSnapshot other) {
        double dot = Math.abs(rotationOf(one).dot(rotationOf(other)));
        return Math.toDegrees(2 * Math.acos(Math.min(1, dot)));
    }

    private static Quaternionf rotationOf(BoneSnapshot bone) {
        return new Quaternionf().rotationZYX(bone.getRotZ(), bone.getRotY(), bone.getRotX());
    }

    /** The farthest way of a foot in one frame, of all stops. */
    static double farthestStepIntoAction(Adult adult, int ticksAfterStop) {
        double farthest = 0;
        for (int stop = 0; stop < STOPS; stop++) {
            Walk walk = new Walk(adult, true);
            walk.walkAndStop(stop);
            walk.play(0, ticksAfterStop);
            walk.farthestStep = 0;
            walk.act(Rig.BENT);
            walk.play(0, 10);
            farthest = Math.max(farthest, walk.farthestStep);
        }
        return farthest;
    }

    private static double farthestStepInShortAction(Adult adult, int ticks) {
        double farthest = 0;
        for (int stop = 0; stop < STOPS; stop++) {
            Walk walk = new Walk(adult, true);
            walk.walkAndStop(stop);
            walk.play(0, 10);
            walk.farthestStep = 0;
            walk.act(Rig.BENT);
            walk.play(0, ticks);
            walk.act("misc.idle");
            walk.play(0, 10);
            farthest = Math.max(farthest, walk.farthestStep);
        }
        return farthest;
    }

    static double farthestStepIntoWalk(Adult adult, int ticksAfterAction) {
        double farthest = 0;
        for (int stop = 0; stop < STOPS; stop++) {
            Walk walk = new Walk(adult, true);
            walk.walkAndStop(stop);
            walk.play(0, 10);
            walk.act(Rig.BENT);
            walk.play(0, 10);
            walk.act("misc.idle");
            walk.play(0, ticksAfterAction);
            walk.farthestStep = 0;
            walk.play(adult.pace, 7);
            farthest = Math.max(farthest, walk.farthestStep);
        }
        return farthest;
    }

    @Test
    void everyFootOfAModelBelongsToALegOfTheTable() {
        for (Adult adult : ADULTS) {
            WalkLegs legs = legsOf(adult.species);
            List<Leg> feet =
                    Rig.of(adult.species).feet.stream()
                            .map(foot -> Leg.ofBone(foot.name()))
                            .toList();
            assertEquals(legs.steps().keySet(), Set.copyOf(feet), adult.species);
        }
    }

    static Slides slides(Adult adult, boolean keepsStance) {
        double stop = 0;
        double worstStop = 0;
        double start = 0;
        for (int i = 0; i < STOPS; i++) {
            Walk walk = new Walk(adult, keepsStance);
            int stopTick = walk.walkAndStop(i);
            walk.play(0, 30);
            double slide = walk.slideInStopFrom(stopTick);
            stop += slide / STOPS;
            worstStop = Math.max(worstStop, slide);
            start += walk.start().inTheBlend / STOPS;
        }
        return new Slides(stop, worstStop, start);
    }

    /**
     * Blocks over the ground, all feet of the animal together.
     *
     * @param stop in the mean of all stops
     * @param worstStop in the worst stop
     * @param start in the mean of the starts after them
     */
    record Slides(double stop, double worstStop, double start) {
        @Override
        public String toString() {
            return "stop %.2f, worst stop %.2f, next start %.2f"
                    .formatted(this.stop, this.worstStop, this.start);
        }
    }

    /**
     * The way of all feet under one pixel in a start: a share of the start with no stance.
     *
     * @param first in the first 6 ticks
     * @param whole in 14 ticks
     */
    record Drags(double first, double whole) {}

    record Adult(String species, double scale, double pace, int startTicks) {
        /** On four legs the Parasaurolophus shows no run (D1238). */
        double[] stopShares() {
            return this.species.equals("parasaurolophus") ? new double[] {0} : STOP_SHARES;
        }

        /** The most that a start from the default pose may keep of the old one. */
        Drags mostOfOldStart() {
            return switch (this.species) {
                case "velociraptor" -> new Drags(0.2, 0.4);
                case "gallimimus" -> new Drags(0.25, 0.7);
                case "dilophosaurus" -> new Drags(0.28, 0.97);
                case "tyrannosaurus_rex" -> new Drags(0.15, 0.3);
                case "triceratops" -> new Drags(0.26, 0.4);
                case "brachiosaurus" -> new Drags(0.24, 0.55);
                case "parasaurolophus" -> new Drags(0.32, 0.98);
                default -> throw new IllegalArgumentException(this.species);
            };
        }

        /** The farthest that a foot may go in one frame of a blend into a walk, in blocks. */
        double mostInOneFrame() {
            return switch (this.species) {
                case "velociraptor", "triceratops" -> 0.21;
                case "gallimimus" -> 0.23;
                case "dilophosaurus" -> 0.19;
                case "tyrannosaurus_rex" -> 0.25;
                case "brachiosaurus" -> 0.3;
                case "parasaurolophus" -> 0.21;
                default -> throw new IllegalArgumentException(this.species);
            };
        }
    }

    /** One animal, tick by tick and frame by frame. */
    static final class Walk implements GeoAnimatable {
        private static final RawAnimation GAIT = RawAnimation.begin().thenLoop(MixedGait.CLIP);

        /** How long the animals of most tests stand as their walk left them, in ticks. */
        private static final int SETTLE_TICKS = 60;

        private static final int FRAMES_PER_TICK = 2;

        /** The frames that this animal draws in a tick. */
        private int framesPerTick = FRAMES_PER_TICK;

        /** What moves on each frame, or {@code null} when nobody asks. */
        private @Nullable Motion motion;

        /** The motion from the last tick of the walk on, when {@link #measuresStop}. */
        private @Nullable Motion stopMotion;

        private boolean measuresStop;

        /** Whether its main controller plays while its legs move. */
        private boolean actsOnTheWay;

        /**
         * The keys of the poses from which the legs and the main clip blended: those that ask
         * another pose, and those that are plain numbers.
         */
        private int askingKeys;

        private int numberKeys;

        /** The part of the motion that friction leaves. */
        private static final double KEPT = 0.546;

        private final Adult adult;
        private final Rig rig;
        private final WalkLegs walkLegs;
        private final boolean keepsStance;
        private final Stance stance;
        private final GaitMix.Numbers numbers;
        private final GaitMix.Phase phase = new GaitMix.Phase();
        private final MixedGait gait;
        private final RestartableAnimationController<Walk> movementController;
        private final RestartableAnimationController<Walk> mainController =
                new RestartableAnimationController<>("main", 5, this::main);
        private final StanceController<Walk> stanceController =
                new StanceController<>("stance", 5, this::stance);

        private RawAnimation action = RawAnimation.begin().thenLoop("misc.idle");
        private double speed;
        private double wanted;
        private double place;
        private int tick;
        private float partialTick;
        private List<Vector3f> lastFeet;
        private double lastPlace;
        private final List<Double> slidesPerTick = new ArrayList<>();

        /** The pose at the start of the last tick. */
        private @Nullable Map<String, BoneSnapshot> lastPose;

        /** The most that all bones together turned in one tick, in degrees. */
        private double fastestPose;

        /** The farthest way of a foot on the model in one frame, in blocks. */
        private double farthestStep;

        /** The way over the ground and the greatest height of each foot, in blocks. */
        private final double[] footSlides;

        private final double[] footLifts;

        /**
         * As {@link #footSlides}, with every foot under one pixel, also in a low swing of the clip.
         */
        private final double[] footDrags;

        /** The farthest that a bone of the body is from its default pose, in pixels and radians. */
        private double bodyWay;

        /** The height of a foot over or under the ground, in blocks. */
        private double farthestFromGround;

        /**
         * @param keepsStance whether it has a stance; without, it stands with its legs side by side
         *     and its walk begins at the first frame of the clip and blends in over 5 ticks
         */
        Walk(Adult adult, boolean keepsStance) {
            this(adult, keepsStance, keepsStance ? SETTLE_TICKS : 1);
        }

        /** An animal whose legs go back when the file of its species says so. */
        static Walk asInTheGame(Adult adult) {
            return new Walk(adult, true, gaitOf(adult, null).settleTicks());
        }

        private Walk(Adult adult, boolean keepsStance, int settleTicks) {
            this.adult = adult;
            this.rig = Rig.of(adult.species);
            this.footSlides = new double[this.rig.feet.size()];
            this.footLifts = new double[this.rig.feet.size()];
            this.footDrags = new double[this.rig.feet.size()];
            this.walkLegs = legsOf(adult.species);
            this.keepsStance = keepsStance;
            this.stance = new Stance(keepsStance ? this.walkLegs : null);
            GaitMix.Numbers real = gaitOf(adult, keepsStance ? this.walkLegs : null);
            this.numbers =
                    new GaitMix.Numbers(
                            real.walkClipSpeed(),
                            real.runClipSpeed(),
                            real.walkCycle(),
                            real.runCycle(),
                            real.walkTicks(),
                            real.runTicks(),
                            real.runShift(),
                            real.legShifts(),
                            real.startPhase(),
                            settleTicks,
                            real.returnTicks());
            this.gait =
                    new MixedGait(
                            this.rig.clips.get("move.walk"),
                            this.mixesItsRun() ? this.rig.clips.get(runOf(adult.species)) : null,
                            this.numbers,
                            this.phase);
            this.movementController =
                    new RestartableAnimationController<>(
                            "movement", 5, this::movement, keepsStance);
        }

        /** Whether its walk goes over into its run: not that of an animal that runs on two legs. */
        boolean mixesItsRun() {
            return Double.isFinite(this.numbers.runClipSpeed());
        }

        private static GaitMix.Numbers gaitOf(Adult adult, @Nullable WalkLegs legs) {
            SpeciesGait gait = GaitNumbersTest.gaitsByModel().get(adult.species);
            if (gait.uprightWalk().isEmpty()) {
                return GaitNumbers.of(gait, 1, legs);
            }
            // It runs on two legs, and here it goes on four.
            BareDinosaur animal = BareDinosaur.make();
            animal.model = Constants.modLoc(adult.species);
            animal.species = legs == null ? null : adult.species;
            animal.skins = SkinSets.of(GaitNumbersTest.species(adult.species)).getFirst();
            return new GaitNumbers().of(animal);
        }

        /** The first start, after the animal stood for a while. */
        Start startFromDefault() {
            play(0, 12);
            return start();
        }

        /** A start on this tick. */
        Start start() {
            clearFeet();
            this.farthestStep = 0;
            play(this.adult.pace, 6);
            double inTheBlend = Arrays.stream(this.footDrags).sum();
            play(this.adult.pace, 2);
            double highest = Arrays.stream(this.footLifts).max().orElseThrow();
            play(this.adult.pace, 6);
            List<Double> feet = Arrays.stream(this.footDrags).boxed().toList();
            double whole = Arrays.stream(this.footDrags).sum();
            return new Start(inTheBlend, whole, feet, highest, this.farthestStep);
        }

        /**
         * Stands, walks and stops, up to the tick in which the walk clip ends.
         *
         * @param stop where in the walk cycle it stops, 0 to {@link #STOPS} - 1
         * @return that tick
         */
        int walkAndStop(int stop) {
            play(0, 12);
            double cycle = this.numbers.walkCycle() / this.adult.pace;
            int steadyTicks = (int) Math.round(cycle * (1 + (double) stop / STOPS));
            play(this.adult.pace, this.adult.startTicks + steadyTicks);
            while (legsMove()) {
                if (this.measuresStop) {
                    this.stopMotion = measure();
                }
                play(0, 1);
            }
            return this.tick - 1;
        }

        /** Plays a clip that moves no foot: the idle clip of a Brachiosaurus does. */
        void standStill() {
            act(Rig.STILL);
        }

        /** Walks and stops, and returns the motion from the last tick of the walk to the stance. */
        Motion stopMotion(int stop) {
            standStill();
            this.measuresStop = true;
            walkAndStop(stop);
            play(0, 20);
            return Objects.requireNonNull(this.stopMotion);
        }

        /** Draws 60 frames per second and measures the motion of the legs from now on. */
        Motion measure() {
            this.framesPerTick = Motion.FRAMES_PER_SECOND / 20;
            this.motion = new Motion(this.walkLegs.steps().keySet());
            return this.motion;
        }

        /** Counts the way and the height of each foot from now on. */
        void clearFeet() {
            Arrays.fill(this.footSlides, 0);
            Arrays.fill(this.footLifts, 0);
            Arrays.fill(this.footDrags, 0);
            this.bodyWay = 0;
        }

        /** Plays another clip of the main controller. */
        void act(String clip) {
            this.action = RawAnimation.begin().thenLoop(clip);
        }

        /** As in {@link DinoAnimator}. */
        private boolean legsMove() {
            return this.phase.isWalking();
        }

        /**
         * Walks at a pace that shows a share of the run clip, and stops at once, as at a wall. The
         * last frame is the first one in which the legs stand: it still shows the step of the stop.
         *
         * @param stop where in the step cycle it stops, 0 to {@link #STOPS} - 1
         */
        void stopAtShare(double share, int stop) {
            this.speed = speedAt(share) / 20;
            for (int tick = 0; tick < 60; tick++) {
                playTick();
            }
            double end = Math.ceil(this.phase.pointAt(1)) + (double) stop / STOPS;
            while (this.phase.pointAt(1) < end) {
                playTick();
            }
            this.speed = 0;
            this.framesPerTick = 1;
            do {
                playTick();
            } while (legsMove());
            assertEquals(share, this.phase.shareAt(0), 0.01);
        }

        /** The speed at which the run clip has a share, in blocks per second. */
        private double speedAt(double share) {
            double from = 0.9 * this.numbers.walkClipSpeed();
            double to = this.numbers.runClipSpeed();
            for (int half = 0; half < 50 && share > 0; half++) {
                double middle = (from + to) / 2;
                double walk = this.numbers.walkClipSpeed();
                double shown = MassRules.runClipShare(middle, walk, this.numbers.runClipSpeed());
                from = shown < share ? middle : from;
                to = shown < share ? to : middle;
            }
            return from;
        }

        /** The farthest that a foot is from its place in the default pose, in pixels. */
        double farthestFromRest() {
            Walk rest = new Walk(this.adult, false);
            rest.standStill();
            rest.play(0, 1);
            double farthest = 0;
            for (int foot = 0; foot < this.lastFeet.size(); foot++) {
                double way = this.lastFeet.get(foot).distance(rest.lastFeet.get(foot));
                farthest = Math.max(farthest, way * 16 / this.adult.scale);
            }
            return farthest;
        }

        /** Whether the walk has each foot on the ground in the step of the last frame. */
        boolean[] feetOnGround() {
            boolean[] onGround = new boolean[this.rig.feet.size()];
            for (int foot = 0; foot < onGround.length; foot++) {
                onGround[foot] = isOnGround(Leg.ofBone(this.rig.feet.get(foot).name()));
            }
            return onGround;
        }

        /** Goes slowly for some ticks, and then the body stops at once. */
        void creep(int ticks) {
            this.speed = 0.1 * this.numbers.walkClipSpeed() / 20;
            for (int tick = 0; tick < ticks; tick++) {
                playTick();
            }
            this.speed = 0;
        }

        /** Goes to a speed as the speed step does, and then the friction works on it. */
        void play(double pace, int ticks) {
            double step = this.adult.pace / this.adult.startTicks;
            for (int i = 0; i < ticks; i++) {
                this.wanted =
                        this.wanted < pace
                                ? Math.min(pace, this.wanted + step)
                                : Math.max(pace, this.wanted - 1.5 * step);
                this.speed = KEPT * this.speed + (1 - KEPT) * this.wanted;
                // Vanilla takes a slower motion for none.
                if (this.wanted == 0 && this.speed * KEPT < 0.003) {
                    this.speed = 0;
                }
                playTick();
            }
        }

        private void playTick() {
            this.phase.tick(this.speed, 20 * this.speed, this.numbers);
            double slide = 0;
            for (int i = 0; i < this.framesPerTick; i++) {
                float partialTick = (float) i / this.framesPerTick;
                double drawn = this.place + this.speed * partialTick;
                this.partialTick = partialTick;
                Map<String, BoneSnapshot> pose =
                        draw(new FrameState(this.tick + (double) partialTick));
                if (i == 0) {
                    this.fastestPose = Math.max(this.fastestPose, turnSinceLastTick(pose));
                }
                List<Vector3f> feet = this.rig.feet(pose, this.adult.scale);
                if (this.motion != null) {
                    this.motion.add(feet, pose, drawn);
                }
                if (this.lastFeet != null) {
                    slide += slide(feet, drawn);
                }
                for (int foot = 0; foot < feet.size(); foot++) {
                    double height = feet.get(foot).y - this.rig.floor(this.adult.scale);
                    this.farthestFromGround = Math.max(this.farthestFromGround, Math.abs(height));
                    this.footLifts[foot] = Math.max(this.footLifts[foot], height);
                    if (this.lastFeet != null) {
                        double step = feet.get(foot).distance(this.lastFeet.get(foot));
                        this.farthestStep = Math.max(this.farthestStep, step);
                    }
                }
                this.lastFeet = feet;
                this.lastPlace = drawn;
            }
            this.slidesPerTick.add(slide);
            this.place += this.speed;
            this.tick++;
        }

        private double turnSinceLastTick(Map<String, BoneSnapshot> pose) {
            Map<String, BoneSnapshot> last = this.lastPose;
            this.lastPose = pose;
            if (last == null) {
                return 0;
            }
            double turn = 0;
            for (Map.Entry<String, BoneSnapshot> bone : pose.entrySet()) {
                BoneSnapshot from = last.get(bone.getKey());
                BoneSnapshot to = bone.getValue();
                double x = to.getRotX() - from.getRotX();
                double y = to.getRotY() - from.getRotY();
                double z = to.getRotZ() - from.getRotZ();
                turn += Math.toDegrees(Math.sqrt(x * x + y * y + z * z));
            }
            return turn;
        }

        /**
         * The way over the ground of the feet that are on it, since the last frame. A foot that the
         * walk swings to the front is in a step, however low the clip lifts it.
         */
        private double slide(List<Vector3f> feet, double drawn) {
            double highest = this.rig.floor(this.adult.scale) + this.adult.scale / 16;
            double way = 0;
            for (int i = 0; i < feet.size(); i++) {
                Vector3f from = this.lastFeet.get(i);
                Vector3f to = feet.get(i);
                if (from.y < highest && to.y < highest) {
                    // The model looks to the negative z.
                    double step =
                            Math.hypot(to.x - from.x, drawn - this.lastPlace - (to.z - from.z));
                    this.footDrags[i] += step;
                    if (!swings(this.rig.feet.get(i))) {
                        this.footSlides[i] += step;
                        way += step;
                    }
                }
            }
            return way;
        }

        private boolean swings(GeoBone foot) {
            return legsMove() && !isOnGround(Leg.ofBone(foot.name()));
        }

        /** Whether the walk has a foot on the ground in the step of this frame. */
        private boolean isOnGround(Leg leg) {
            double ahead = this.phase.shareAt(this.partialTick) * this.gait.legShift(leg);
            double point = this.phase.pointAt(this.partialTick) + ahead;
            return this.walkLegs.steps().get(leg).isOnGround(point);
        }

        /**
         * The slide in the ticks in which a foot is put down and the body settles, and one more.
         */
        double slideInStopFrom(int first) {
            return this.slidesPerTick.subList(first, first + 10).stream()
                    .mapToDouble(slide -> slide)
                    .sum();
        }

        double slideSince(int first) {
            return this.slidesPerTick.subList(first, this.tick).stream()
                    .mapToDouble(slide -> slide)
                    .sum();
        }

        private Map<String, BoneSnapshot> draw(GeoRenderState frame) {
            Map<String, BoneSnapshot> bones = new HashMap<>();
            this.rig.bones.forEach((name, bone) -> bones.put(name, BoneSnapshot.create(bone)));
            for (AnimationController<Walk> controller :
                    List.of(this.movementController, this.mainController, this.stanceController)) {
                ControllerState state =
                        controller.extractControllerState(
                                this, frame, null, null, this.rig.clipsOfWalk);
                if (state != null) {
                    if (controller != this.stanceController) {
                        countKeys(state.prevAnimationPoint());
                    }
                    AnimationProcessor.createBoneSnapshots(
                            state, name -> Optional.ofNullable(bones.get(name)));
                }
            }
            for (String name : this.walkLegs.bodyBones()) {
                BoneSnapshot bone = bones.get(name);
                BoneSnapshot rest = BoneSnapshot.create(this.rig.bones.get(name));
                double turn =
                        Math.abs(bone.getRotX() - rest.getRotX())
                                + Math.abs(bone.getRotY() - rest.getRotY())
                                + Math.abs(bone.getRotZ() - rest.getRotZ());
                double way =
                        Math.abs(bone.getTranslateX())
                                + Math.abs(bone.getTranslateY())
                                + Math.abs(bone.getTranslateZ());
                this.bodyWay = Math.max(this.bodyWay, turn + way);
            }
            return bones;
        }

        private void countKeys(@Nullable AnimationPoint oldPose) {
            if (oldPose == null) {
                return;
            }
            for (BoneAnimation bone : oldPose.animation().boneAnimations()) {
                for (KeyframeStack keys :
                        List.of(bone.rotationKeyFrames(), bone.positionKeyFrames())) {
                    for (Keyframe[] axis :
                            List.of(keys.xKeyframes(), keys.yKeyframes(), keys.zKeyframes())) {
                        for (Keyframe key : axis) {
                            // A key from a clip file is GeckoLib's own and asks no pose, and one of
                            // the mix asks the two clips.
                            Class<?> kind = key.startValue().getClass();
                            if (kind == Constant.class) {
                                this.numberKeys++;
                            } else if (!kind.getName().startsWith("com.geckolib.")
                                    && !kind.getName().contains("MixedGait")) {
                                this.askingKeys++;
                            }
                        }
                    }
                }
            }
        }

        // The three handlers, as in DinoAnimator.

        private PlayState movement(AnimationTest<Walk> test) {
            double point = this.phase.pointAt(this.partialTick);
            if (!legsMove()) {
                double share = this.phase.shareAt(this.partialTick);
                this.stance.stops(point, share, this.movementController.easedInShare());
                return DinoAnimator.blendToRest(test);
            }
            this.stance.walks(point);
            this.movementController.setTransitionTicks(
                    this.keepsStance && this.movementController.isAtRest()
                            ? this.stance.blendTicks()
                            : DinoAnimator.MOVEMENT_TRANSITION_TICKS);
            return DinoAnimator.playGait(test, GAIT, this.mainController);
        }

        private PlayState main(AnimationTest<Walk> test) {
            return legsMove() && !this.actsOnTheWay
                    ? DinoAnimator.stopController(test)
                    : DinoAnimator.playMain(
                            test, this.action, this.movementController, HandOver.SHARED_BONES);
        }

        private PlayState stance(AnimationTest<Walk> test) {
            return this.stance.play(
                    this.stanceController,
                    this.gait,
                    this.numbers.settleTicks(),
                    !legsMove(),
                    this.mainController);
        }

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}

        @Override
        public @Nullable AnimatableInstanceCache getAnimatableInstanceCache() {
            return null;
        }
    }

    /**
     * The way of the feet and the turn of the leg bones, frame by frame, at 60 frames per second.
     */
    static class Motion {
        static final int FRAMES_PER_SECOND = 60;

        private final Set<Leg> legs;
        private final List<double[]> places = new ArrayList<>();
        private final List<double[]> turns = new ArrayList<>();

        /**
         * @param legs the legs of the animal: the arms of a biped are none
         */
        Motion(Set<Leg> legs) {
            this.legs = legs;
        }

        void add(List<Vector3f> feet, Map<String, BoneSnapshot> pose, double drawn) {
            double[] place = new double[feet.size() * 3];
            for (int i = 0; i < feet.size(); i++) {
                Vector3f foot = feet.get(i);
                place[3 * i] = foot.x;
                place[3 * i + 1] = foot.y;
                place[3 * i + 2] = drawn - foot.z;
            }
            this.places.add(place);
            double[] turn =
                    pose.entrySet().stream()
                            .filter(bone -> this.legs.contains(Leg.ofBone(bone.getKey())))
                            .sorted(Map.Entry.comparingByKey())
                            .flatMapToDouble(bone ->
                                    DoubleStream.of(
                                            Math.toDegrees(bone.getValue().getRotX()),
                                            Math.toDegrees(bone.getValue().getRotY()),
                                            Math.toDegrees(bone.getValue().getRotZ())))
                            .toArray();
            this.turns.add(turn);
        }

        /** The largest change of the speed of a foot from one frame to the next, in blocks/s. */
        double footJerk() {
            return largestChangeOfSpeed(this.places);
        }

        /**
         * The largest change of the speed of a leg bone from one frame to the next, in degrees/s.
         */
        double boneJerk() {
            return largestChangeOfSpeed(this.turns);
        }

        private static double largestChangeOfSpeed(List<double[]> frames) {
            double largest = 0;
            for (int i = 2; i < frames.size(); i++) {
                double[] a = frames.get(i - 2);
                double[] b = frames.get(i - 1);
                double[] c = frames.get(i);
                for (int point = 0; point < a.length; point += 3) {
                    double change = 0;
                    for (int axis = point; axis < point + 3; axis++) {
                        double way = c[axis] - 2 * b[axis] + a[axis];
                        change += way * way;
                    }
                    largest = Math.max(largest, Math.sqrt(change));
                }
            }
            return largest * FRAMES_PER_SECOND;
        }
    }

    private record FrameState(double time) implements GeoRenderState {
        /** In the game GeckoLib gives each state its data. */
        @Override
        public Map<DataTicket<?>, Object> getDataMap() {
            return Map.of();
        }

        @Override
        public float getPartialTick() {
            return (float) (this.time - Math.floor(this.time));
        }

        @Override
        public double getAnimatableAge() {
            return this.time;
        }
    }

    /** The bones of a species and the bones of its legs in the clips. */
    static final class Rig {
        /** A clip that bends the legs, but no bone of the model: only the stance moves the feet. */
        static final String BENT = "bent";

        /** A clip that moves no bone. */
        static final String STILL = "still";

        private static final Map<String, Rig> RIGS = new HashMap<>();

        final Map<String, GeoBone> bones = new HashMap<>();

        /** The clips with the bones of the legs, the arms and the body below them. */
        private final Map<String, Animation> clips = new HashMap<>();

        /** The clips as they are in the file. */
        private final Map<String, Animation> wholeClips = new HashMap<>();

        final List<GeoBone> feet = new ArrayList<>();
        final GeoModel<Walk> clipsOfWalk;

        private Rig(String species) {
            Identifier id = Identifier.fromNamespaceAndPath("projectnublar", species);
            BakedGeoModel model =
                    read("models/entity/" + species + ".geo.json", Geometry.GSON, Geometry.class)
                            .bake(id);
            this.clipsOfWalk = new Clips(model, this.clips);
            Arrays.stream(model.topLevelBones()).forEach(this::add);
            WalkLegs legs = legsOf(species);
            String file = "animations/entity/" + species + ".animation.json";
            Map<String, Animation> baked =
                    read(file, ActorAnimations.GSON, ActorAnimations.class)
                            .bake(id, MathParser.create())
                            .animations();
            baked.forEach((name, clip) -> {
                this.wholeClips.put(name, clip);
                // The tail of a Brachiosaurus asks for a drawn animal.
                BoneAnimation[] legBones =
                        Arrays.stream(clip.boneAnimations())
                                .filter(bone ->
                                        legs.bodyBones().contains(bone.boneName())
                                                || Leg.ofBone(bone.boneName()) != null)
                                .toArray(BoneAnimation[]::new);
                this.clips.put(name, clipOf(name, clip.length(), clip.loopType(), legBones));
            });
            this.clips.put(BENT, clipOf(BENT, 1, LoopType.LOOP, bent()));
            this.clips.put(STILL, clipOf(STILL, 1, LoopType.LOOP, new BoneAnimation[0]));
        }

        private static Animation clipOf(
                String name, double length, LoopType loop, BoneAnimation[] bones) {
            return Animation.create(name, length, loop, bones, Animation.KeyframeMarkers.EMPTY);
        }

        /** One bone that the model does not have, bent by a right angle. */
        private static BoneAnimation[] bent() {
            Keyframe[] key = {new Keyframe(0, 0, new Constant(1.57), new Constant(1.57))};
            return new BoneAnimation[] {
                new BoneAnimation(
                        "thighLeftOfNoModel",
                        new KeyframeStack(key, key, key),
                        KeyframeStack.EMPTY,
                        KeyframeStack.EMPTY)
            };
        }

        static Rig of(String species) {
            return RIGS.computeIfAbsent(species, Rig::new);
        }

        private static <T> T read(String file, Gson gson, Class<T> type) {
            String path = "/assets/projectnublar/geckolib/" + file;
            try (Reader reader =
                    new InputStreamReader(
                            Objects.requireNonNull(
                                    StandingFeetTest.class.getResourceAsStream(path), path),
                            StandardCharsets.UTF_8)) {
                return gson.fromJson(reader, type);
            } catch (IOException failure) {
                throw new UncheckedIOException(failure);
            }
        }

        private void add(GeoBone bone) {
            this.bones.put(bone.name(), bone);
            if ((bone.name().startsWith("foot") || bone.name().startsWith("hand"))
                    && bone instanceof CuboidGeoBone foot
                    && foot.cubes.length > 0) {
                this.feet.add(bone);
            }
            Arrays.stream(bone.children()).forEach(this::add);
        }

        /** The height of the lowest foot when no clip plays. */
        float floor(double scale) {
            Map<String, BoneSnapshot> rest = new HashMap<>();
            this.bones.forEach((name, bone) -> rest.put(name, BoneSnapshot.create(bone)));
            return (float)
                    feet(rest, scale).stream().mapToDouble(foot -> foot.y).min().orElseThrow();
        }

        /** Returns the middle of each foot, at its lowest height, in blocks. */
        List<Vector3f> feet(Map<String, BoneSnapshot> pose, double scale) {
            pose.values().forEach(BoneSnapshot::apply);
            List<Vector3f> places = new ArrayList<>();
            for (GeoBone foot : this.feet) {
                PoseStack stack = new PoseStack();
                prepare(stack, foot);
                places.add(middle(stack, (CuboidGeoBone) foot).mul((float) scale));
            }
            pose.values().forEach(BoneSnapshot::cleanup);
            return places;
        }

        private static void prepare(PoseStack stack, GeoBone bone) {
            if (bone.parent() != null) {
                prepare(stack, bone.parent());
            }
            RenderUtil.prepMatrixForBone(stack, bone);
        }

        private static Vector3f middle(PoseStack stack, CuboidGeoBone foot) {
            float lowest = Float.POSITIVE_INFINITY;
            Vector3f sum = new Vector3f();
            int count = 0;
            for (GeoCube cube : foot.cubes) {
                stack.pushPose();
                cube.translateToPivotPoint(stack);
                cube.rotate(stack);
                cube.translateAwayFromPivotPoint(stack);
                for (GeoQuad quad : cube.quads()) {
                    if (quad == null) {
                        continue;
                    }
                    for (GeoVertex vertex : quad.vertices()) {
                        Vector3f corner =
                                stack.last()
                                        .pose()
                                        .transformPosition(
                                                vertex.posX(),
                                                vertex.posY(),
                                                vertex.posZ(),
                                                new Vector3f());
                        lowest = Math.min(lowest, corner.y);
                        sum.add(corner);
                        count++;
                    }
                }
                stack.popPose();
            }
            sum.div(count);
            return new Vector3f(sum.x, lowest, sum.z);
        }
    }

    private static final class Clips extends GeoModel<Walk> {
        private final BakedGeoModel bones;
        private final Map<String, Animation> clips;

        Clips(BakedGeoModel bones, Map<String, Animation> clips) {
            this.bones = bones;
            this.clips = clips;
        }

        @Override
        public @Nullable Identifier getModelResource(GeoRenderState renderState) {
            return null;
        }

        @Override
        public BakedGeoModel getBakedModel(@Nullable Identifier location) {
            return this.bones;
        }

        @Override
        public @Nullable Identifier getTextureResource(GeoRenderState renderState) {
            return null;
        }

        @Override
        public @Nullable Identifier getAnimationResource(Walk animatable) {
            return null;
        }

        @Override
        public @Nullable Animation getBakedAnimation(Walk animatable, String name) {
            return name.equals(MixedGait.CLIP) ? animatable.gait.clip() : this.clips.get(name);
        }
    }
}
